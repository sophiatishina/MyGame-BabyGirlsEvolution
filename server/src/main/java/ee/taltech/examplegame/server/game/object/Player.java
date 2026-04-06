package ee.taltech.examplegame.server.game.object;

import com.esotericsoftware.kryonet.Connection;
import ee.taltech.examplegame.server.game.GameInstance;
import ee.taltech.examplegame.server.game.HitBoxBuilder;
import ee.taltech.examplegame.server.listener.PlayerMovementListener;
import ee.taltech.examplegame.server.listener.PlayerShootingListener;
import lombok.Getter;
import lombok.Setter;
import message.dto.Direction;
import message.dto.PlayerState;

import java.awt.Rectangle;
import java.util.List;

import static constant.Constants.*;

@Getter
@Setter
public class Player {
    private static final float MAP_SOURCE_WIDTH = 3840f;
    private static final float MAP_SOURCE_HEIGHT = 2160f;
    private static final float MAIN_HALL_SCALE = 0.42f;

    // STREET COLLISIONS
    private static final List<Rectangle> STREET_SOLID_OBJECTS = List.of(
            createScaledObstacle(0, 0, 3840, 750),
            createScaledObstacle(0, 900, 1200, 1260),
            createScaledObstacle(3000, 1350, 520, 650)
    );

    // GARDEROBE COLLISIONS
    private static final List<Rectangle> GARDEROBE_SOLID_OBJECTS = List.of(
            // top wall
            createScaledObstacle(0, 0, 3840, 500),
            // left wall
            createScaledObstacle(0, 150, 120, 2010),
            // right wall below the club door opening
            createScaledObstacle(3750, 0, 120, 1210),
            // bottom-left cabinet/machine
            createScaledObstacle(120, 1740, 240, 240),
            // central table
            createScaledObstacle(1000, 900, 1300, 100)
    );
    private static final List<Rectangle> MAIN_HALL_SOLID_OBJECTS = List.of(
            createScaledObstacle(0, 0, 855, 300),
            createScaledObstacle(855, 0, 800, 250),
            createScaledObstacle(1655, 0, 200, 200),
            createScaledObstacle(1855, 0, 500, 120)
    );

    // DOORS
    private static final Rectangle ENTRANCE_TRIGGER = createScaledObstacle(2500, 600, 220, 200);
    private static final Rectangle EXIT_TRIGGER = createScaledObstacle(0, 1800, 500, 400);
    private static final Rectangle MAIN_HALL_TRIGGER = createScaledObstacle(3030, 220, 520, 760);

    private static final long TELEPORT_COOLDOWN_MS = 750L;
    private static final float TELEPORT_SEARCH_STEP = 40f;
    private static final int TELEPORT_SEARCH_RADIUS = 8;

    private final Connection connection;
    private final PlayerMovementListener movementListener = new PlayerMovementListener(this);
    private final PlayerShootingListener shootingListener = new PlayerShootingListener(this);

    private final int id;
    private final GameInstance game;

    private float x = 1100f;
    private float y = 250f;
    private int lives = PLAYER_LIVES_COUNT;
    private int roomId = ROOM_STREET;

    private long lastTeleportTime = 0L;
    private long lastTimeOfReceivingDamage = 0L;

    public Player(Connection connection, GameInstance game) {
        this.connection = connection;
        this.id = connection.getID();
        this.game = game;
        this.connection.addListener(movementListener);
        this.connection.addListener(shootingListener);
    }

    public void move(Direction direction) {
        if (direction == null || lives <= 0) return;

        float oldX = x;
        float oldY = y;

        switch (direction) {
            case UP -> y += PLAYER_SPEED;
            case DOWN -> y -= PLAYER_SPEED;
            case LEFT -> x -= PLAYER_SPEED;
            case RIGHT -> x += PLAYER_SPEED;
        }

        x = Math.max(ARENA_LOWER_BOUND_X, Math.min(x, ARENA_UPPER_BOUND_X - getCurrentWidth()));
        y = Math.max(ARENA_LOWER_BOUND_Y, Math.min(y, ARENA_UPPER_BOUND_Y - getCurrentHeight()));

        // ENTER GARDEROBE
        if (roomId == ROOM_STREET && entersEntrance(x, y)) {
            teleportToGarderobe();
            return;
        }

        if (roomId == ROOM_GARDEROBE && entersMainHall(x, y)) {
            teleportToMainHall();
            return;
        }

        // EXIT BACK TO STREET
        if (roomId == ROOM_GARDEROBE && entersExit(x, y)) {
            teleportToStreet();
            return;
        }

        // COLLISION CHECK
        if (collidesWithSolidObject(x, y) || collidesWithEnemy(x, y)) {
            x = oldX;
            y = oldY;
        }
    }

    private boolean collidesWithSolidObject(float nextX, float nextY) {
        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight())
        );

        List<Rectangle> solids = switch (roomId) {
            case ROOM_GARDEROBE -> GARDEROBE_SOLID_OBJECTS;
            case ROOM_MAIN_HALL -> MAIN_HALL_SOLID_OBJECTS;
            default -> STREET_SOLID_OBJECTS;
        };

        return solids.stream().anyMatch(playerHitBox::intersects);
    }

    private boolean collidesWithEnemy(float nextX, float nextY) {
        if (roomId != ROOM_GARDEROBE) {
            return false;
        }

        Rectangle playerHitBox = HitBoxBuilder.constructPlayerHitBox(nextX, nextY, getCurrentWidth(), getCurrentHeight());

        return game.getEnemies().stream()
            .filter(enemy -> enemy.getLives() > 0)
            .map(HitBoxBuilder::constructEnemyHitBox)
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
        x = safePosition[0];
        y = safePosition[1];

        System.out.println("Entered Garderobe");
    }

    private void teleportToStreet() {
        lastTeleportTime = System.currentTimeMillis();
        roomId = ROOM_STREET;

        float[] safePosition = findSafeTeleportPosition(1100f, 250f);
        x = safePosition[0];
        y = safePosition[1];

        System.out.println("Returned to Street");
    }

    private void teleportToMainHall() {
        lastTeleportTime = System.currentTimeMillis();
        roomId = ROOM_MAIN_HALL;

        float[] safePosition = findSafeTeleportPosition(50f, 800f);
        x = safePosition[0];
        y = safePosition[1];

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

    private static Rectangle createScaledObstacle(float x, float y, float w, float h) {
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

    public PlayerState getState() {
        PlayerState state = new PlayerState();
        state.setId(connection.getID());
        state.setX(x);
        state.setY(y);
        state.setLives(lives);
        state.setRoomId(roomId);
        return state;
    }

    public void shoot(float targetX, float targetY) {
        if (lives <= 0) {
            return;
        }
        game.addBullet(new Bullet(
                x + getCurrentWidth() / 2,
                y + getCurrentHeight() / 2,
                targetX,
                targetY,
                id,
                false,
                roomId
        ));
    }

    public void decreaseLives() {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastTimeOfReceivingDamage > HIT_COOLDOWN && lives > 0) {
            lives--;
            lastTimeOfReceivingDamage = currentTime;
        }
    }

    public void dispose() {
        connection.removeListener(movementListener);
        connection.removeListener(shootingListener);
    }

    public boolean isInGarderobe() {
        return roomId == ROOM_GARDEROBE;
    }

    public float getCurrentWidth() {
        return roomId == ROOM_MAIN_HALL ? PLAYER_WIDTH_IN_PIXELS * MAIN_HALL_SCALE : PLAYER_WIDTH_IN_PIXELS;
    }

    public float getCurrentHeight() {
        return roomId == ROOM_MAIN_HALL ? PLAYER_HEIGHT_IN_PIXELS * MAIN_HALL_SCALE : PLAYER_HEIGHT_IN_PIXELS;
    }
}
