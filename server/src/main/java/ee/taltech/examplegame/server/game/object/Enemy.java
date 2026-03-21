package ee.taltech.examplegame.server.game.object;

import ee.taltech.examplegame.server.game.HitBoxBuilder;
import lombok.Getter;
import lombok.Setter;
import message.dto.Direction;
import message.dto.EnemyState;

import java.awt.Rectangle;

import static constant.Constants.ENEMY_HEIGHT_IN_PIXELS;
import static constant.Constants.ENEMY_SHOOT_ALIGNMENT_THRESHOLD;
import static constant.Constants.ENEMY_SHOOT_TIMEOUT_IN_MILLIS;
import static constant.Constants.ENEMY_SPEED;
import static constant.Constants.ENEMY_WIDTH_IN_PIXELS;
import static constant.Constants.PLAYER_HEIGHT_IN_PIXELS;
import static constant.Constants.PLAYER_WIDTH_IN_PIXELS;


/**
 * Server-side representation of an enemy in game.
 * Movement/player following happens here.
 */
@Getter
@Setter
public class Enemy extends Character{

    private int id;
    private static int idCounter = 1;
    // How close the enemy must be on an axis to be considered "aligned" with the player.
    // Stops the AI from overshooting and getting stuck.
    private static final float ALIGNMENT_THRESHOLD = 0.3f;
    private long lastShotTime;

    /**
     * Initializes a new enemy with x and y coordinates.
     * Also sets enemy's hp.
     */
    public Enemy(float x, float y, int lives) {
        // Initialize the Character superclass with starting position and lives
        super(x, y, lives);
        this.id = idCounter++;
    }

    /**
     * Follow the player towards the correct direction.
     */
    public void follow(Player player) {
        float currentX = getX();
        float currentY = getY();
        float xDistance = Math.abs(player.getX() - currentX);
        Direction direction;

        // Move horizontally first until aligned with player (within 0.3 units), then move vertically.
        // The threshold prevents overshooting and getting stuck. Adjust if ENEMY_SPEED changes.
        // TODO 4.1 Muuda liikumissuunad õigeks.
        if (xDistance > ALIGNMENT_THRESHOLD) {
            if (player.getX() > currentX) {
                direction = Direction.RIGHT;
            } else {
                direction = Direction.LEFT;
            }
        } else {
            if (player.getY() > currentY) {
                direction = Direction.UP;
            } else {
                direction = Direction.DOWN;
            }
        }

        float nextX = currentX;
        float nextY = currentY;
        switch (direction) {
            case UP -> nextY += ENEMY_SPEED;
            case DOWN -> nextY -= ENEMY_SPEED;
            case LEFT -> nextX -= ENEMY_SPEED;
            case RIGHT -> nextX += ENEMY_SPEED;
        }

        Rectangle nextEnemyHitBox = new Rectangle(
            Math.round(nextX),
            Math.round(nextY),
            (int) ENEMY_WIDTH_IN_PIXELS,
            (int) ENEMY_HEIGHT_IN_PIXELS
        );

        if (!nextEnemyHitBox.intersects(HitBoxBuilder.constructPlayerHitBox(player))) {
            move(direction, ENEMY_SPEED);
        }
    }

    public boolean canShootAt(Player player) {
        float enemyCenterX = getX() + ENEMY_WIDTH_IN_PIXELS * 0.5f;
        float enemyCenterY = getY() + ENEMY_HEIGHT_IN_PIXELS * 0.5f;
        float playerCenterX = player.getX() + PLAYER_WIDTH_IN_PIXELS * 0.5f;
        float playerCenterY = player.getY() + PLAYER_HEIGHT_IN_PIXELS * 0.5f;

        return Math.abs(enemyCenterX - playerCenterX) <= ENEMY_SHOOT_ALIGNMENT_THRESHOLD ||
            Math.abs(enemyCenterY - playerCenterY) <= ENEMY_SHOOT_ALIGNMENT_THRESHOLD;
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


    /**
     * Returns the current state of the enemy, consisting of their position and remaining lives.
     */
    public EnemyState getState() {
        EnemyState enemyState = new EnemyState();
        enemyState.setX(getX());
        enemyState.setY(getY());
        enemyState.setLives(getLives());
        return enemyState;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Enemy enemy = (Enemy) obj;
        return id == enemy.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}
