package ee.taltech.examplegame.server.game.object;

import com.esotericsoftware.kryonet.Connection;
import ee.taltech.examplegame.server.game.GameInstance;
import ee.taltech.examplegame.server.game.HitBoxBuilder;
import ee.taltech.examplegame.server.game.HitBoxProfile;
import ee.taltech.examplegame.server.listener.PlayerMovementListener;
import ee.taltech.examplegame.server.listener.PlayerShootingListener;
import lombok.Getter;
import lombok.Setter;
import message.dto.Direction;
import message.dto.PlayerState;

import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Area;
import java.util.List;

import static constant.Constants.*;

@Getter
@Setter
public class Player extends Character {
    private static final float MAP_SOURCE_WIDTH = 3840f;
    private static final float MAP_SOURCE_HEIGHT = 2160f;
    private static final float MAIN_HALL_SCALE = 0.42f;

    // STREET COLLISIONS
    private static final List<Shape> STREET_SOLID_OBJECTS = List.of(
            createScaledRectangle(0, 0, 3840, 750),
            createScaledRectangle(0, 900, 1200, 1260),
            createScaledRectangle(3000, 1350, 520, 650)
    );

    // GARDEROBE COLLISIONS
    private static final List<Shape> GARDEROBE_SOLID_OBJECTS = List.of(
            // top wall
            createScaledRectangle(0, 0, 3840, 500),
            // left wall
            createScaledRectangle(0, 150, 120, 2010),
            // right wall below the club door opening
            createScaledRectangle(3750, 0, 120, 1210),
            // bottom-left cabinet/machine
            createScaledRectangle(120, 1740, 240, 240),
            // central table
            createScaledRectangle(1000, 900, 1300, 100)
    );

    // MAIN HALL COLLISIONS - Gradually adding furniture
    private static final List<Shape> MAIN_HALL_SOLID_OBJECTS = List.of(
            // Walls
            createScaledRectangle(0, 0, 3840, 150),       // Top wall
            createScaledRectangle(0, 2050, 3840, 110),    // Bottom wall
            createScaledRectangle(0, 0, 80, 2160),        // Left wall
            createScaledRectangle(3760, 0, 80, 2160),     // Right wall
            
            // Bar area (top center)
            createScaledRectangle(800, 200, 2240, 280)
    );

    // DOORS
    private static final Rectangle ENTRANCE_TRIGGER = createScaledRectangle(2500, 600, 220, 200);
    private static final Rectangle EXIT_TRIGGER = createScaledRectangle(0, 1800, 500, 400);
    private static final Rectangle MAIN_HALL_TRIGGER = createScaledRectangle(3030, 220, 520, 760);

    private static final long TELEPORT_COOLDOWN_MS = 750L;
    private static final float TELEPORT_SEARCH_STEP = 40f;
    private static final int TELEPORT_SEARCH_RADIUS = 16;

    private final Connection connection;
    private final PlayerMovementListener movementListener = new PlayerMovementListener(this);
    private final PlayerShootingListener shootingListener = new PlayerShootingListener(this);

    private final GameInstance game;
    private int roomId = ROOM_STREET;
    private int score = 0;

    private long lastTeleportTime = 0L;

    public Player(Connection connection, GameInstance game) {
        super(connection.getID(), 1100f, 250f, PLAYER_LIVES_COUNT);
        this.connection = connection;
        this.game = game;
        this.connection.addListener(movementListener);
        this.connection.addListener(shootingListener);
    }

    public void move(Direction direction) {
        if (direction == null || getLives() <= 0) return;

        float nextX = getX();
        float nextY = getY();
        float oldX = nextX;
        float oldY = nextY;

        switch (direction) {
            case UP -> nextY += PLAYER_SPEED;
            case DOWN -> nextY -= PLAYER_SPEED;
            case LEFT -> nextX -= PLAYER_SPEED;
            case RIGHT -> nextX += PLAYER_SPEED;
        }

        nextX = Math.max(ARENA_LOWER_BOUND_X, Math.min(nextX, ARENA_UPPER_BOUND_X - getCurrentWidth()));
        nextY = Math.max(ARENA_LOWER_BOUND_Y, Math.min(nextY, ARENA_UPPER_BOUND_Y - getCurrentHeight()));

        // ENTER GARDEROBE
        if (roomId == ROOM_STREET && entersEntrance(nextX, nextY)) {
            teleportToGarderobe();
            return;
        }

        if (roomId == ROOM_GARDEROBE && entersMainHall(nextX, nextY)) {
            teleportToMainHall();
            return;
        }

        // EXIT BACK TO STREET
        if (roomId == ROOM_GARDEROBE && entersExit(nextX, nextY)) {
            teleportToStreet();
            return;
        }

        // COLLISION CHECK
        if (collidesWithSolidObject(nextX, nextY) || collidesWithEnemy(nextX, nextY)) {
            nextX = oldX;
            nextY = oldY;
        }

        setX(nextX);
        setY(nextY);
    }

    private boolean collidesWithSolidObject(float nextX, float nextY) {
        Rectangle playerHitBox = new Rectangle(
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

        return solids.stream().anyMatch(solid -> intersects(playerHitBox, solid));
    }

    private boolean collidesWithEnemy(float nextX, float nextY) {
        Rectangle playerHitBox = HitBoxBuilder.constructHitBox(nextX, nextY, getCurrentWidth(), getCurrentHeight(), HitBoxProfile.PLAYER);

        return game.getEnemies().stream()
            .filter(enemy -> enemy.getLives() > 0)
            .filter(enemy -> enemy.getRoomId() == roomId)
            .map(Enemy::getHitBox)
            .anyMatch(playerHitBox::intersects);
    }

    private boolean entersEntrance(float nextX, float nextY) {
        if (System.currentTimeMillis() - lastTeleportTime < TELEPORT_COOLDOWN_MS) return false;

        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight())
        );

        return playerHitBox.intersects(ENTRANCE_TRIGGER);
    }

    private boolean entersExit(float nextX, float nextY) {
        if (System.currentTimeMillis() - lastTeleportTime < TELEPORT_COOLDOWN_MS) return false;

        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight())
        );

        return playerHitBox.intersects(EXIT_TRIGGER);
    }

    private boolean entersMainHall(float nextX, float nextY) {
        if (System.currentTimeMillis() - lastTeleportTime < TELEPORT_COOLDOWN_MS) return false;

        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight())
        );

        return playerHitBox.intersects(MAIN_HALL_TRIGGER);
    }

    private void teleportToGarderobe() {
        lastTeleportTime = System.currentTimeMillis();
        roomId = ROOM_GARDEROBE;

        float[] safePosition = findSafeTeleportPosition(500f, 100f);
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

    private float[] findSafeTeleportPosition(float preferredX, float preferredY) {
        float clampedPreferredX = Math.max(ARENA_LOWER_BOUND_X, Math.min(preferredX, ARENA_UPPER_BOUND_X - getCurrentWidth()));
        float clampedPreferredY = Math.max(ARENA_LOWER_BOUND_Y, Math.min(preferredY, ARENA_UPPER_BOUND_Y - getCurrentHeight()));

        if (isSafePosition(clampedPreferredX, clampedPreferredY)) {
            return new float[]{clampedPreferredX, clampedPreferredY};
        }

        for (int radius = 1; radius <= TELEPORT_SEARCH_RADIUS; radius++) {
            for (int offsetX = -radius; offsetX <= radius; offsetX++) {
                for (int offsetY = -radius; offsetY <= radius; offsetY++) {
                    float candidateX = clampedPreferredX + offsetX * TELEPORT_SEARCH_STEP;
                    float candidateY = clampedPreferredY + offsetY * TELEPORT_SEARCH_STEP;

                    candidateX = Math.max(ARENA_LOWER_BOUND_X, Math.min(candidateX, ARENA_UPPER_BOUND_X - getCurrentWidth()));
                    candidateY = Math.max(ARENA_LOWER_BOUND_Y, Math.min(candidateY, ARENA_UPPER_BOUND_Y - getCurrentHeight()));

                    if (isSafePosition(candidateX, candidateY)) {
                        return new float[]{candidateX, candidateY};
                    }
                }
            }
        }

        return new float[]{clampedPreferredX, clampedPreferredY};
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
                Math.round(h * scaleY)
        );
    }

    private static boolean intersects(Rectangle hitBox, Shape solid) {
        Area intersectionArea = new Area(hitBox);
        intersectionArea.intersect(new Area(solid));
        return !intersectionArea.isEmpty();
    }


    public PlayerState getState() {
        PlayerState state = new PlayerState();
        state.setId(connection.getID());
        state.setX(getX());
        state.setY(getY());
        state.setLives(getLives());
        state.setRoomId(roomId);
        state.setScore(score);
        return state;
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
                roomId
        ));
    }

    public void dispose() {
        connection.removeListener(movementListener);
        connection.removeListener(shootingListener);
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
}
