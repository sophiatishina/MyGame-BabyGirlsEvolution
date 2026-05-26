package ee.taltech.examplegame.server.game.object;

import com.esotericsoftware.kryonet.Connection;
import ee.taltech.examplegame.server.game.GameInstance;
import ee.taltech.examplegame.server.game.HitBoxBuilder;
import ee.taltech.examplegame.server.game.HitBoxProfile;
import ee.taltech.examplegame.server.listener.PlayerMovementListener;
import ee.taltech.examplegame.server.listener.PlayerShootingListener;
import ee.taltech.examplegame.server.listener.PlayerChatListener;
import lombok.Getter;
import lombok.Setter;
import message.dto.PlayerState;

import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.util.List;

import static constant.Constants.*;

@Getter
@Setter
public class Player extends Character implements Stateful<PlayerState> {
    private static final float MAP_SOURCE_WIDTH = 3840f;
    private static final float MAP_SOURCE_HEIGHT = 2160f;
    private static final float MAIN_HALL_SCALE = 0.42f;
    private static final float MAIN_HALL_SPEED_MULTIPLIER = 0.5f;

    // STREET COLLISIONS
    private static final List<Shape> STREET_SOLID_OBJECTS = List.of(
            createScaledRectangle(0, 0, 2520, 770),
            createScaledRectangle(2515, 0, 516, 487),
            createScaledRectangle(3030, 0, 807, 1056),
            createScaledRectangle(0, 1099, 1056, 502));

    // GARDEROBE COLLISIONS
    private static final List<Shape> GARDEROBE_SOLID_OBJECTS = List.of(
            createScaledRectangle(0f, -3.52714f, 2934.58f, 495.351f),
            createScaledRectangle(-14.1086f, 814.77f, 518.49f, 445.971f),
            createScaledRectangle(984.073f, 966.437f, 1435.55f, 33.296f),
            createScaledRectangle(3449.55f, 624.304f, 398.567f, 1232.52f));

    // MAIN HALL COLLISIONS FROM UPDATED TILED MAP
    private static final float MAIN_HALL_TILED_WIDTH = 3840f;
    private static final float MAIN_HALL_TILED_HEIGHT = 2176f;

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
                    "0,0 218.683,-141.086 638.413,88.1786 451.474,222.21"));

    // DOORS
    private static final Rectangle ENTRANCE_TRIGGER = createScaledRectangle(2650, 600, 100, 200);
    private static final Rectangle EXIT_TRIGGER = createScaledRectangle(0, 1800, 100, 200);
    private static final Rectangle MAIN_HALL_TRIGGER = createScaledRectangle(3250, 260, 100, 200);
    private static final Rectangle MAIN_HALL_TO_GARDEROBE_TRIGGER = new Rectangle(60, 700, 150, 200);

    private static final long TELEPORT_COOLDOWN_MS = 750L;
    private static final float TELEPORT_SEARCH_STEP = 40f;
    private static final int TELEPORT_SEARCH_RADIUS = 16;
    private static final float DOOR_SPAWN_OFFSET = 20f;
    private static final float MAIN_HALL_RETURN_OFFSET_X = DOOR_SPAWN_OFFSET * 6f;
    private static final float MAIN_HALL_RETURN_OFFSET_Y = DOOR_SPAWN_OFFSET * 2.5f;

    private final Connection connection;
    private final PlayerMovementListener movementListener = new PlayerMovementListener(this);
    private final PlayerShootingListener shootingListener = new PlayerShootingListener(this);
    private final PlayerChatListener chatListener;

    private final GameInstance game;
    private int roomId = ROOM_STREET;
    private int score = 0;
    private int money = 0;
    private boolean inputUp, inputDown, inputLeft, inputRight;
    private boolean vodkaBoostActive = false;
    private long vodkaBoostEndTime = 0L;
    private int bulletDamage = 1;

    private long lastTeleportTime = 0L;

    public Player(Connection connection, GameInstance game) {
        super(connection.getID(), 1100f, 250f, PLAYER_LIVES_COUNT);
        this.connection = connection;
        this.game = game;
        this.chatListener = new PlayerChatListener(game);
        this.connection.addListener(movementListener);
        this.connection.addListener(shootingListener);
        this.connection.addListener(chatListener);
    }

    public void setInput(boolean up, boolean down, boolean left, boolean right) {
        this.inputUp = up;
        this.inputDown = down;
        this.inputLeft = left;
        this.inputRight = right;
    }

    public void updatePhysics() {
        if (getLives() <= 0)
            return;

        float currentMovementSpeed = getCurrentMovementSpeed();
        float targetVx = 0f;
        float targetVy = 0f;
        if (inputUp)
            targetVy += currentMovementSpeed;
        if (inputDown)
            targetVy -= currentMovementSpeed;
        if (inputLeft)
            targetVx -= currentMovementSpeed;
        if (inputRight)
            targetVx += currentMovementSpeed;

        if (targetVx != 0 && targetVy != 0) {
            float len = (float) Math.sqrt(targetVx * targetVx + targetVy * targetVy);
            targetVx = targetVx / len * currentMovementSpeed;
            targetVy = targetVy / len * currentMovementSpeed;
        }

        accelerateToward(targetVx, targetVy, PLAYER_ACCELERATION, PLAYER_DECELERATION);
        applyVelocity();
    }

    @Override
    protected void applyVelocity() {
        float oldX = getX();
        float oldY = getY();
        float[] clamped = clampToArena(oldX + velocityX, oldY + velocityY);
        float nextX = clamped[0];
        float nextY = clamped[1];

        if (roomId == ROOM_STREET && entersEntrance(nextX, nextY)) {
            velocityX = 0f;
            velocityY = 0f;
            teleportToGarderobe();
            return;
        }
        if (roomId == ROOM_GARDEROBE && entersMainHall(nextX, nextY)) {
            velocityX = 0f;
            velocityY = 0f;
            teleportToMainHall();
            return;
        }
        if (roomId == ROOM_MAIN_HALL && entersMainHallBack(nextX, nextY)) {
            velocityX = 0f;
            velocityY = 0f;
            teleportToGarderobeFromMainHall();
            return;
        }
        if (roomId == ROOM_GARDEROBE && entersExit(nextX, nextY)) {
            velocityX = 0f;
            velocityY = 0f;
            teleportToStreet();
            return;
        }

        if (collidesWithSolidObject(nextX, oldY) || collidesWithEnemy(nextX, oldY)) {
            nextX = oldX;
            velocityX = 0f;
        }
        if (collidesWithSolidObject(nextX, nextY) || collidesWithEnemy(nextX, nextY)) {
            nextY = oldY;
            velocityY = 0f;
        }
        setX(nextX);
        setY(nextY);
    }

    private boolean collidesWithSolidObject(float nextX, float nextY) {
        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight()));
        List<Shape> solids;
        if (roomId == ROOM_MAIN_HALL) {
            solids = MAIN_HALL_SOLID_OBJECTS;
        } else {
            solids = roomId == ROOM_GARDEROBE ? GARDEROBE_SOLID_OBJECTS : STREET_SOLID_OBJECTS;
        }
        return solids.stream().anyMatch(solid -> intersects(playerHitBox, solid));
    }

    public void activateVodkaBoost() {
        bulletDamage = 2;

        new Thread(() -> {
            try {
                Thread.sleep(6000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            bulletDamage = 1;
        }).start();
    }

    public int getCurrentBulletDamage() {
        return bulletDamage;
    }

    private boolean collidesWithEnemy(float nextX, float nextY) {
        Rectangle currentPlayerHitBox = getHitBox();
        Rectangle nextPlayerHitBox = HitBoxBuilder.constructHitBox(nextX, nextY, getCurrentWidth(), getCurrentHeight(),
                HitBoxProfile.PLAYER);

        return game.getEnemies().stream()
                .filter(enemy -> enemy.getLives() > 0)
                .filter(enemy -> enemy.getRoomId() == roomId)
                .map(Enemy::getHitBox)
                .anyMatch(enemyHitBox -> blocksMovement(currentPlayerHitBox, nextPlayerHitBox, enemyHitBox));
    }

    private boolean blocksMovement(Rectangle currentHitBox, Rectangle nextHitBox, Rectangle obstacleHitBox) {
        if (!nextHitBox.intersects(obstacleHitBox)) {
            return false;
        }

        int currentOverlapArea = intersectionArea(currentHitBox, obstacleHitBox);
        if (currentOverlapArea == 0) {
            return true;
        }

        return intersectionArea(nextHitBox, obstacleHitBox) >= currentOverlapArea;
    }

    private boolean entersEntrance(float nextX, float nextY) {
        if (System.currentTimeMillis() - lastTeleportTime < TELEPORT_COOLDOWN_MS)
            return false;

        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight()));

        return playerHitBox.intersects(ENTRANCE_TRIGGER);
    }

    private boolean entersExit(float nextX, float nextY) {
        if (System.currentTimeMillis() - lastTeleportTime < TELEPORT_COOLDOWN_MS)
            return false;

        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight()));

        return playerHitBox.intersects(EXIT_TRIGGER);
    }

    private boolean entersMainHall(float nextX, float nextY) {
        if (System.currentTimeMillis() - lastTeleportTime < TELEPORT_COOLDOWN_MS)
            return false;

        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight()));

        return playerHitBox.intersects(MAIN_HALL_TRIGGER);
    }

    private boolean entersMainHallBack(float nextX, float nextY) {
        if (System.currentTimeMillis() - lastTeleportTime < TELEPORT_COOLDOWN_MS)
            return false;

        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight()));

        return playerHitBox.intersects(MAIN_HALL_TO_GARDEROBE_TRIGGER);
    }

    private void teleportToGarderobe() {
        lastTeleportTime = System.currentTimeMillis();
        roomId = ROOM_GARDEROBE;

        float[] safePosition = findSpawnNearExitTrigger();
        setX(safePosition[0]);
        setY(safePosition[1]);

        System.out.println("Entered Garderobe");
    }

    private void teleportToStreet() {
        lastTeleportTime = System.currentTimeMillis();
        roomId = ROOM_STREET;

        float[] safePosition = findSafeTeleportPosition(1100f, 250f);
        setX(safePosition[0]);
        setY(safePosition[1]);

        System.out.println("Returned to Street");
    }

    private void teleportToMainHall() {
        lastTeleportTime = System.currentTimeMillis();
        roomId = ROOM_MAIN_HALL;

        float[] safePosition = findSafeTeleportPosition(200f, 780f);
        setX(safePosition[0]);
        setY(safePosition[1]);

        System.out.println("Entered Main Hall");
    }

    private void teleportToGarderobeFromMainHall() {
        lastTeleportTime = System.currentTimeMillis();
        roomId = ROOM_GARDEROBE;

        float[] safePosition = findSpawnLeftOfMainHallTrigger();
        setX(safePosition[0]);
        setY(safePosition[1]);

        System.out.println("Returned to Garderobe from Main Hall");
    }

    public void heal(int amount) {
        if (amount <= 0 || getLives() <= 0) {
            return;
        }

        setLives(getLives() + amount);
    }

    private float[] findSafeTeleportPosition(float preferredX, float preferredY) {
        float clampedPreferredX = Math.max(ARENA_LOWER_BOUND_X,
                Math.min(preferredX, ARENA_UPPER_BOUND_X - getCurrentWidth()));
        float clampedPreferredY = Math.max(ARENA_LOWER_BOUND_Y,
                Math.min(preferredY, ARENA_UPPER_BOUND_Y - getCurrentHeight()));

        if (isSafePosition(clampedPreferredX, clampedPreferredY)) {
            return new float[] { clampedPreferredX, clampedPreferredY };
        }

        for (int radius = 1; radius <= TELEPORT_SEARCH_RADIUS; radius++) {
            for (int offsetX = -radius; offsetX <= radius; offsetX++) {
                for (int offsetY = -radius; offsetY <= radius; offsetY++) {
                    float candidateX = clampedPreferredX + offsetX * TELEPORT_SEARCH_STEP;
                    float candidateY = clampedPreferredY + offsetY * TELEPORT_SEARCH_STEP;

                    candidateX = Math.max(ARENA_LOWER_BOUND_X,
                            Math.min(candidateX, ARENA_UPPER_BOUND_X - getCurrentWidth()));
                    candidateY = Math.max(ARENA_LOWER_BOUND_Y,
                            Math.min(candidateY, ARENA_UPPER_BOUND_Y - getCurrentHeight()));

                    if (isSafePosition(candidateX, candidateY)) {
                        return new float[] { candidateX, candidateY };
                    }
                }
            }
        }

        return new float[] { clampedPreferredX, clampedPreferredY };
    }

    private float[] findSpawnNearExitTrigger() {
        float preferredX = EXIT_TRIGGER.x + (EXIT_TRIGGER.width - getCurrentWidth()) / 2f;
        float preferredY = EXIT_TRIGGER.y + EXIT_TRIGGER.height + DOOR_SPAWN_OFFSET;
        return findSafeTeleportPosition(preferredX, preferredY);
    }

    private float[] findSpawnLeftOfMainHallTrigger() {
        float preferredX = MAIN_HALL_TRIGGER.x - getCurrentWidth() - MAIN_HALL_RETURN_OFFSET_X;
        float preferredY = MAIN_HALL_TRIGGER.y - getCurrentHeight() - MAIN_HALL_RETURN_OFFSET_Y;
        return findSafeTeleportPosition(preferredX, preferredY);
    }

    private boolean isSafePosition(float nextX, float nextY) {
        return !collidesWithSolidObject(nextX, nextY) && !collidesWithEnemy(nextX, nextY);
    }

    private static Rectangle createScaledRectangle(float x, float y, float w, float h) {
        float scaleX = ARENA_UPPER_BOUND_X / MAP_SOURCE_WIDTH;
        float scaleY = ARENA_UPPER_BOUND_Y / MAP_SOURCE_HEIGHT;
        float convertedY = MAP_SOURCE_HEIGHT - y - h;

        return new Rectangle(
                Math.round(x * scaleX),
                Math.round(convertedY * scaleY),
                Math.round(w * scaleX),
                Math.round(h * scaleY));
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

    private static Shape createTiledPolygon(float objectX, float objectY, String points) {
        float scaleX = ARENA_UPPER_BOUND_X / MAIN_HALL_TILED_WIDTH;
        float scaleY = ARENA_UPPER_BOUND_Y / MAIN_HALL_TILED_HEIGHT;

        Path2D.Float path = new Path2D.Float();
        String[] vertices = points.split(" ");
        boolean first = true;

        for (String vertex : vertices) {
            if (vertex.isBlank())
                continue;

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

    @Override
    public PlayerState getState() {
        PlayerState state = new PlayerState();
        state.setId(connection.getID());
        state.setX(getX());
        state.setY(getY());
        state.setLives(getLives());
        state.setRoomId(roomId);
        state.setScore(score);
        state.setMoney(getMoney());
        return state;
    }

    public synchronized int getMoney() {
        return money;
    }

    public synchronized void addMoney(int amount) {
        money += amount;
    }

    public synchronized boolean spendMoney(int amount) {
        if (amount < 0 || money < amount) {
            return false;
        }

        money -= amount;
        return true;
    }

    public void addScore(int scoreDelta) {
        score += scoreDelta;
    }

    public void shoot(float targetX, float targetY) {
        if (getLives() <= 0) {
            return;
        }
        game.addBullet(new Bullet(
                getX() + getCurrentWidth() / 2,
                getY() + getCurrentHeight() / 2,
                targetX,
                targetY,
                getId(),
                false,
                roomId,
                getCurrentBulletDamage()));
    }

    public void dispose() {
        connection.removeListener(movementListener);
        connection.removeListener(shootingListener);
        connection.removeListener(chatListener);
    }

    public boolean isInGarderobe() {
        return roomId == ROOM_GARDEROBE;
    }

    @Override
    public Rectangle getHitBox() {
        return HitBoxBuilder.constructHitBox(this, getCurrentWidth(), getCurrentHeight(), HitBoxProfile.PLAYER);
    }

    @Override
    public boolean acceptsBulletFrom(Bullet bullet) {
        return bullet.isShotByEnemy();
    }

    public float getCurrentWidth() {
        return roomId == ROOM_MAIN_HALL ? PLAYER_WIDTH_IN_PIXELS * MAIN_HALL_SCALE : PLAYER_WIDTH_IN_PIXELS;
    }

    public float getCurrentHeight() {
        return roomId == ROOM_MAIN_HALL ? PLAYER_HEIGHT_IN_PIXELS * MAIN_HALL_SCALE : PLAYER_HEIGHT_IN_PIXELS;
    }

    private float getCurrentMovementSpeed() {
        float movementSpeed = PLAYER_MAX_SPEED * resolveLevelSpeed();
        return roomId == ROOM_MAIN_HALL ? movementSpeed * MAIN_HALL_SPEED_MULTIPLIER : movementSpeed;
    }

    private float resolveLevelSpeed() {
        if (score >= LEVEL_THREE_SCORE_THRESHOLD) {
            return LEVEL_THREE_SPEED_MULTIPLIER;
        }
        if (score >= LEVEL_TWO_SCORE_THRESHOLD) {
            return LEVEL_TWO_SPEED_MULTIPLIER;
        }
        return LEVEL_ONE_SPEED_MULTIPLIER;
    }
}
