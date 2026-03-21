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

    // STREET COLLISIONS
    private static final List<Rectangle> STREET_SOLID_OBJECTS = List.of(
            createScaledObstacle(0, 0, 3840, 750),
            createScaledObstacle(0, 900, 1200, 1260),
            createScaledObstacle(3000, 1350, 520, 650)
    );

    // GARDEROBE COLLISIONS
    private static final List<Rectangle> GARDEROBE_SOLID_OBJECTS = List.of(
            createScaledObstacle(0, 0, 3840, 420),
            createScaledObstacle(0, 0, 420, 2160),
            createScaledObstacle(520, 420, 1600, 240),
            createScaledObstacle(750, 820, 1650, 260),
            createScaledObstacle(3500, 0, 1040, 820),
            createScaledObstacle(3500, 820, 640, 760)
    );

    // DOORS
    private static final Rectangle ENTRANCE_TRIGGER = createScaledObstacle(2500, 600, 220, 200);
    private static final Rectangle EXIT_TRIGGER = createScaledObstacle(0, 1800, 500, 400);

    private static final long TELEPORT_COOLDOWN_MS = 750L;

    private final Connection connection;
    private final PlayerMovementListener movementListener = new PlayerMovementListener(this);
    private final PlayerShootingListener shootingListener = new PlayerShootingListener(this);

    private final int id;
    private final GameInstance game;

    private float x = 1100f;
    private float y = 250f;
    private int lives = PLAYER_LIVES_COUNT;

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
        if (direction == null) return;

        float oldX = x;
        float oldY = y;

        switch (direction) {
            case UP -> y += PLAYER_SPEED;
            case DOWN -> y -= PLAYER_SPEED;
            case LEFT -> x -= PLAYER_SPEED;
            case RIGHT -> x += PLAYER_SPEED;
        }

        x = Math.max(ARENA_LOWER_BOUND_X, Math.min(x, ARENA_UPPER_BOUND_X - PLAYER_WIDTH_IN_PIXELS));
        y = Math.max(ARENA_LOWER_BOUND_Y, Math.min(y, ARENA_UPPER_BOUND_Y - PLAYER_HEIGHT_IN_PIXELS));

        // ENTER GARDEROBE
        if (!game.isInGarderobe() && entersEntrance(x, y)) {
            teleportToGarderobe();
            return;
        }

        // EXIT BACK TO STREET
        if (game.isInGarderobe() && entersExit(x, y)) {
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
                (int) PLAYER_WIDTH_IN_PIXELS,
                (int) PLAYER_HEIGHT_IN_PIXELS
        );

        List<Rectangle> solids = game.isInGarderobe()
                ? GARDEROBE_SOLID_OBJECTS
                : STREET_SOLID_OBJECTS;

        return solids.stream().anyMatch(playerHitBox::intersects);
    }

    private boolean collidesWithEnemy(float nextX, float nextY) {
        if (!game.isInGarderobe()) {
            return false;
        }

        Rectangle playerHitBox = new Rectangle(
            Math.round(nextX),
            Math.round(nextY),
            (int) PLAYER_WIDTH_IN_PIXELS,
            (int) PLAYER_HEIGHT_IN_PIXELS
        );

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
                (int) PLAYER_WIDTH_IN_PIXELS,
                (int) PLAYER_HEIGHT_IN_PIXELS
        );

        return playerHitBox.intersects(ENTRANCE_TRIGGER);
    }

    private boolean entersExit(float nextX, float nextY) {
        if (System.currentTimeMillis() - lastTeleportTime < TELEPORT_COOLDOWN_MS) return false;

        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                (int) PLAYER_WIDTH_IN_PIXELS,
                (int) PLAYER_HEIGHT_IN_PIXELS
        );

        return playerHitBox.intersects(EXIT_TRIGGER);
    }

    private void teleportToGarderobe() {
        lastTeleportTime = System.currentTimeMillis();
        game.setInGarderobe(true);

        x = 500f;
        y = 100f;

        System.out.println("Entered Garderobe");
    }

    private void teleportToStreet() {
        lastTeleportTime = System.currentTimeMillis();
        game.setInGarderobe(false);

        x = 1100f;
        y = 250f;

        System.out.println("Returned to Street");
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
        return state;
    }

    public void shoot(Direction direction) {
        game.addBullet(new Bullet(
                x + PLAYER_WIDTH_IN_PIXELS / 2,
                y + PLAYER_HEIGHT_IN_PIXELS / 2,
                direction,
                id,
                false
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
}
