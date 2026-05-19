package ee.taltech.examplegame.server.game.object;

import ee.taltech.examplegame.server.game.HitBoxBuilder;
import ee.taltech.examplegame.server.game.HitBoxProfile;
import ee.taltech.examplegame.server.game.pathfinding.AStarPathfinder;
import ee.taltech.examplegame.server.game.pathfinding.AStarPathfinder.GridPoint;
import lombok.Getter;
import message.dto.Direction;
import message.dto.EnemyState;

import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.util.List;

import static constant.Constants.ARENA_LOWER_BOUND_X;
import static constant.Constants.ARENA_LOWER_BOUND_Y;
import static constant.Constants.ARENA_UPPER_BOUND_X;
import static constant.Constants.ARENA_UPPER_BOUND_Y;
import static constant.Constants.ENEMY_HEIGHT_IN_PIXELS;
import static constant.Constants.ENEMY_SHOOT_RANGE_IN_PIXELS;
import static constant.Constants.ENEMY_SHOOT_TIMEOUT_IN_MILLIS;
import static constant.Constants.ENEMY_SPEED;
import static constant.Constants.ENEMY_WIDTH_IN_PIXELS;
import static constant.Constants.ROOM_GARDEROBE;
import static constant.Constants.ROOM_MAIN_HALL;


/**
 * Server-side representation of an enemy in game.
 * Movement/player following happens here.
 */
@Getter
public class Enemy extends Character implements Stateful<EnemyState> {
    private static final int PATHFINDING_CELL_SIZE = 48;
    private static final float WAYPOINT_TOLERANCE_IN_PIXELS = 8f;
    private static final float MAP_SOURCE_WIDTH = 3840f;
    private static final float MAP_SOURCE_HEIGHT = 2160f;
    private static final float MAIN_HALL_SCALE = 0.42f;
    private static final float MAIN_HALL_TILED_WIDTH = 3840f;
    private static final float MAIN_HALL_TILED_HEIGHT = 2176f;
    private static final float SPAWN_SEARCH_STEP = 20f;
    private static final int SPAWN_SEARCH_RADIUS = 20;
    private Player targetPlayer;

    private static final List<Shape> STREET_SOLID_OBJECTS = List.of(
            createScaledRectangle(0, 0, 2520, 770),
            createScaledRectangle(2515, 0, 516, 487),
            createScaledRectangle(3030, 0, 807, 1056),
            createScaledRectangle(0, 1099, 1056, 502)
    );

    private static final List<Shape> GARDEROBE_SOLID_OBJECTS = List.of(
            createScaledRectangle(0f, -3.52714f, 2934.58f, 495.351f),
            createScaledRectangle(-14.1086f, 814.77f, 518.49f, 445.971f),
            createScaledRectangle(984.073f, 966.437f, 1435.55f, 33.296f),
            createScaledRectangle(3449.55f, 624.304f, 398.567f, 1232.52f)
    );

    private static final List<Shape> MAIN_HALL_SOLID_OBJECTS = List.of(
            createTiledPolygon(698.374f, 1336.79f,
                    "0,0 151.667,134.031 624.304,-59.9614 451.474,-176.357"),

            createTiledPolygon(-3.52714f, 691.32f,
                    "0,0 405.621,-105.814 620.777,45.8529 712.483,17.6357 984.073,229.264 994.654,331.551 430.311,500.854 691.32,871.204 493.8,931.166 998.181,1488.45 3.52714,1484.93"),

            createTiledPolygon(0.0582464f, 406.691f,
                    "-14.1086,67.0157 1333.6,-216.86 1415.92,-158.285 1822.09,-290.732 2248.17,-309.358 2446.68,-257.997 2724.42,-275.117 2756.22,-385.053 2916.17,-366.427 2916.05,-246.068 2918.73,-181.588 3848.03,83.5814 3869.22,-410.892 -7.11253,-413.746"),

            createTiledPolygon(1149.85f, 1717.72f,
                    "0,0 811.243,-356.241 1290.93,-59.9614 1280.35,84.6514 574.924,433.839 1333.26,261.009 1506.09,162.249 1939.93,444.42 352.714,455.001 7.05428,169.303"),

            createTiledPolygon(1901.13f, 370.35f,
                    "49.38,-10.5814 243.373,-45.8529 465.583,49.38 613.723,-5.68434e-14 800.661,63.4886 476.164,155.194"),

            createTiledPolygon(2698.26f, 659.576f,
                    "56.4343,-21.1629 370.35,-134.031 589.033,-63.4886 257.481,56.4343"),

            createTiledPolygon(3569.47f, 663.103f,
                    "3.52714,24.69 -310.389,165.776 -84.6514,250.427 218.683,105.814"),

            createTiledPolygon(2730.01f, 892.367f,
                    "10.5814,70.5428 -342.133,211.629 -345.66,306.861 215.156,631.359 525.544,455.001 1111.05,723.064 1118.1,-7.05428 797.134,253.954 553.761,317.443"),

            createTiledPolygon(3103.89f, 1707.14f,
                    "0,0 218.683,-141.086 638.413,88.1786 451.474,222.21")
    );

    private static int idCounter = 1;
    private long lastShotTime;
    private final int roomId;
    private final AStarPathfinder pathfinder;
    private EnemyStateType state = EnemyStateType.IDLE;

    /**
     * Initializes a new enemy with x and y coordinates.
     * Also sets enemy's hp.
     */
    public Enemy(float x, float y, int lives, int roomId) {
        // Initialize the Character superclass with starting position and lives
        super(idCounter++, x, y, lives);
        this.roomId = roomId;
        this.pathfinder = new AStarPathfinder(
                ARENA_UPPER_BOUND_X,
                ARENA_UPPER_BOUND_Y,
                PATHFINDING_CELL_SIZE,
                (pathX, pathY) -> !collidesWithSolidObject(pathX, pathY)
        );
    }

    /**
     * Follow the player by calculating an A* path over the room collision grid.
     */
    public void follow(Player player) {
        this.targetPlayer = player;
        state = canShootAt(player) ? EnemyStateType.ATTACK : EnemyStateType.CHASE;

        List<GridPoint> path = pathfinder.findPath(getX(), getY(), player.getX(), player.getY());

        if (path.isEmpty()) {
            moveTowardWaypoint(player.getX(), player.getY());
            return;
        }

        GridPoint nextWaypoint = path.size() > 1 ? path.get(1) : path.getFirst();
        moveTowardWaypoint(nextWaypoint.worldX(PATHFINDING_CELL_SIZE), nextWaypoint.worldY(PATHFINDING_CELL_SIZE));
    }

    private void moveTowardWaypoint(float waypointX, float waypointY) {
        float targetVx = 0f;
        float targetVy = 0f;

        if (Math.abs(waypointX - getX()) > WAYPOINT_TOLERANCE_IN_PIXELS) {
            targetVx = waypointX > getX() ? ENEMY_SPEED : -ENEMY_SPEED;
        }

        if (Math.abs(waypointY - getY()) > WAYPOINT_TOLERANCE_IN_PIXELS) {
            targetVy = waypointY > getY() ? ENEMY_SPEED : -ENEMY_SPEED;
        }

        accelerateToward(targetVx, targetVy, ENEMY_SPEED, ENEMY_SPEED);
        applyVelocity();
    }

    public void waitForTarget() {
        targetPlayer = null;
        state = getLives() <= 0 ? EnemyStateType.DEAD : EnemyStateType.IDLE;
        accelerateToward(0f, 0f, ENEMY_SPEED, ENEMY_SPEED);
        applyVelocity();
    }

    public void markDead() {
        state = EnemyStateType.DEAD;
        accelerateToward(0f, 0f, ENEMY_SPEED, ENEMY_SPEED);
    }

    @Override
    protected void applyVelocity() {
        float oldX = getX();
        float oldY = getY();
        float[] clamped = clampToArena(oldX + velocityX, oldY + velocityY);
        float nextX = clamped[0];
        float nextY = clamped[1];

        if (!canMoveTo(nextX, oldY)) {
            nextX = oldX;
            velocityX = 0f;
        }
        if (!canMoveTo(nextX, nextY)) {
            nextY = oldY;
            velocityY = 0f;
        }

        setX(nextX);
        setY(nextY);
    }

    private boolean canMoveTo(float nextX, float nextY) {
        Rectangle enemyHitBox = HitBoxBuilder.constructHitBox(nextX, nextY, getCurrentWidth(), getCurrentHeight(), HitBoxProfile.ENEMY);
        return !collidesWithTargetPlayer(enemyHitBox) && !collidesWithSolidObject(nextX, nextY);
    }

    private boolean collidesWithTargetPlayer(Rectangle nextEnemyHitBox) {
        if (targetPlayer == null || targetPlayer.getLives() <= 0 || targetPlayer.getRoomId() != roomId) {
            return false;
        }

        Rectangle targetHitBox = targetPlayer.getHitBox();
        if (!nextEnemyHitBox.intersects(targetHitBox)) {
            return false;
        }

        int currentOverlapArea = intersectionArea(getHitBox(), targetHitBox);
        if (currentOverlapArea == 0) {
            return true;
        }

        return intersectionArea(nextEnemyHitBox, targetHitBox) >= currentOverlapArea;
    }

    public float[] findSafeSpawnPosition(float preferredX, float preferredY) {
        float clampedX = Math.max(ARENA_LOWER_BOUND_X, Math.min(preferredX, ARENA_UPPER_BOUND_X - getCurrentWidth()));
        float clampedY = Math.max(ARENA_LOWER_BOUND_Y, Math.min(preferredY, ARENA_UPPER_BOUND_Y - getCurrentHeight()));

        if (!collidesWithSolidObject(clampedX, clampedY)) {
            return new float[]{clampedX, clampedY};
        }

        for (int radius = 1; radius <= SPAWN_SEARCH_RADIUS; radius++) {
            for (int offsetX = -radius; offsetX <= radius; offsetX++) {
                for (int offsetY = -radius; offsetY <= radius; offsetY++) {
                    float candidateX = clampedX + offsetX * SPAWN_SEARCH_STEP;
                    float candidateY = clampedY + offsetY * SPAWN_SEARCH_STEP;

                    candidateX = Math.max(ARENA_LOWER_BOUND_X, Math.min(candidateX, ARENA_UPPER_BOUND_X - getCurrentWidth()));
                    candidateY = Math.max(ARENA_LOWER_BOUND_Y, Math.min(candidateY, ARENA_UPPER_BOUND_Y - getCurrentHeight()));

                    if (!collidesWithSolidObject(candidateX, candidateY)) {
                        return new float[]{candidateX, candidateY};
                    }
                }
            }
        }

        return new float[]{clampedX, clampedY};
    }

    private boolean collidesWithSolidObject(float nextX, float nextY) {
        Rectangle enemyHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight())
        );

        List<Shape> solids;
        if (roomId == ROOM_MAIN_HALL) {
            solids = MAIN_HALL_SOLID_OBJECTS;
        } else {
            solids = roomId == ROOM_GARDEROBE ? GARDEROBE_SOLID_OBJECTS : STREET_SOLID_OBJECTS;
        }

        return solids.stream().anyMatch(solid -> intersects(enemyHitBox, solid));
    }

    public boolean canShootAt(Player player) {
        float enemyCenterX = getX() + getCurrentWidth() * 0.5f;
        float enemyCenterY = getY() + getCurrentHeight() * 0.5f;
        float playerCenterX = player.getX() + player.getCurrentWidth() * 0.5f;
        float playerCenterY = player.getY() + player.getCurrentHeight() * 0.5f;
        float dx = enemyCenterX - playerCenterX;
        float dy = enemyCenterY - playerCenterY;
        float distanceToPlayer = (float) Math.sqrt(dx * dx + dy * dy);

        return distanceToPlayer <= ENEMY_SHOOT_RANGE_IN_PIXELS;
    }

    public Direction getShootingDirection(Player player) {
        float dx = player.getX() - getX();
        float dy = player.getY() - getY();

        if (Math.abs(dx) > Math.abs(dy)) {
            return dx >= 0 ? Direction.RIGHT : Direction.LEFT;
        }
        return dy >= 0 ? Direction.UP : Direction.DOWN;
    }

    public boolean canShootNow() {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastShotTime < ENEMY_SHOOT_TIMEOUT_IN_MILLIS) {
            return false;
        }

        lastShotTime = currentTime;
        return true;
    }

    public float getCurrentWidth() {
        return roomId == ROOM_MAIN_HALL ? ENEMY_WIDTH_IN_PIXELS * MAIN_HALL_SCALE : ENEMY_WIDTH_IN_PIXELS;
    }

    public float getCurrentHeight() {
        return roomId == ROOM_MAIN_HALL ? ENEMY_HEIGHT_IN_PIXELS * MAIN_HALL_SCALE : ENEMY_HEIGHT_IN_PIXELS;
    }

    @Override
    public Rectangle getHitBox() {
        return HitBoxBuilder.constructHitBox(this, getCurrentWidth(), getCurrentHeight(), HitBoxProfile.ENEMY);
    }

    @Override
    public boolean acceptsBulletFrom(Bullet bullet) {
        return !bullet.isShotByEnemy();
    }

    @Override
    public void decreaseLives() {
        if (getLives() > 0) {
            setLives(getLives() - 1);
        }
    }

    /**
     * Returns the current state of the enemy, consisting of their position and remaining lives.
     */
    @Override
    public EnemyState getState() {
        EnemyState enemyState = new EnemyState();
        enemyState.setId(getId());
        enemyState.setX(getX());
        enemyState.setY(getY());
        enemyState.setLives(getLives());
        enemyState.setRoomId(roomId);
        return enemyState;
    }

    private static Rectangle createScaledRectangle(float x, float y, float w, float h) {
        float scaleX = ARENA_UPPER_BOUND_X / MAP_SOURCE_WIDTH;
        float scaleY = ARENA_UPPER_BOUND_Y / MAP_SOURCE_HEIGHT;
        float convertedY = MAP_SOURCE_HEIGHT - y - h;

        return new Rectangle(
                Math.round(x * scaleX),
                Math.round(convertedY * scaleY),
                Math.round(w * scaleX),
                Math.round(h * scaleY)
        );
    }

    private static Shape createTiledPolygon(float objectX, float objectY, String points) {
        float scaleX = ARENA_UPPER_BOUND_X / MAIN_HALL_TILED_WIDTH;
        float scaleY = ARENA_UPPER_BOUND_Y / MAIN_HALL_TILED_HEIGHT;

        Path2D.Float path = new Path2D.Float();
        String[] vertices = points.split(" ");
        boolean first = true;

        for (String vertex : vertices) {
            if (vertex.isBlank()) continue;

            String[] xy = vertex.split(",");
            float localX = Float.parseFloat(xy[0]);
            float localY = Float.parseFloat(xy[1]);

            float worldX = (objectX + localX) * scaleX;
            float worldY = (MAIN_HALL_TILED_HEIGHT - (objectY + localY)) * scaleY;

            if (first) {
                path.moveTo(worldX, worldY);
                first = false;
            } else {
                path.lineTo(worldX, worldY);
            }
        }

        path.closePath();
        return new Area(path);
    }

    private static boolean intersects(Rectangle hitBox, Shape solid) {
        Area intersectionArea = new Area(hitBox);
        intersectionArea.intersect(new Area(solid));
        return !intersectionArea.isEmpty();
    }

    private static int intersectionArea(Rectangle first, Rectangle second) {
        Rectangle intersection = first.intersection(second);
        if (intersection.isEmpty()) {
            return 0;
        }
        return intersection.width * intersection.height;
    }
}
