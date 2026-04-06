package ee.taltech.examplegame.server.game.object;

import ee.taltech.examplegame.server.game.HitBoxBuilder;
import ee.taltech.examplegame.server.game.HitBoxProfile;
import lombok.Getter;
import message.dto.Direction;
import message.dto.EnemyState;

import java.awt.Rectangle;

import static constant.Constants.ARENA_LOWER_BOUND_X;
import static constant.Constants.ARENA_LOWER_BOUND_Y;
import static constant.Constants.ARENA_UPPER_BOUND_X;
import static constant.Constants.ARENA_UPPER_BOUND_Y;
import static constant.Constants.ENEMY_HEIGHT_IN_PIXELS;
import static constant.Constants.ENEMY_FOLLOW_TOLERANCE_IN_PIXELS;
import static constant.Constants.ENEMY_SHOOT_ALIGNMENT_THRESHOLD;
import static constant.Constants.ENEMY_SHOOT_RANGE_IN_PIXELS;
import static constant.Constants.ENEMY_SHOOT_TIMEOUT_IN_MILLIS;
import static constant.Constants.ENEMY_SPEED;
import static constant.Constants.ENEMY_WIDTH_IN_PIXELS;
import static constant.Constants.ROOM_MAIN_HALL;


/**
 * Server-side representation of an enemy in game.
 * Movement/player following happens here.
 */
@Getter
public class Enemy extends Character{
    private static final float MAIN_HALL_SCALE = 0.42f;

    private static int idCounter = 1;
    private long lastShotTime;
    private final int roomId;

    /**
     * Initializes a new enemy with x and y coordinates.
     * Also sets enemy's hp.
     */
    public Enemy(float x, float y, int lives, int roomId) {
        // Initialize the Character superclass with starting position and lives
        super(idCounter++, x, y, lives);
        this.roomId = roomId;
    }

    /**
     * Follow the player towards the correct direction.
     */
    public void follow(Player player) {
        float currentX = getX();
        float currentY = getY();
        float targetX = currentX;
        float targetY = currentY;

        if (Math.abs(player.getX() - currentX) > ENEMY_FOLLOW_TOLERANCE_IN_PIXELS) {
            targetX += player.getX() > currentX ? ENEMY_SPEED : -ENEMY_SPEED;
        }
        if (Math.abs(player.getY() - currentY) > ENEMY_FOLLOW_TOLERANCE_IN_PIXELS) {
            targetY += player.getY() > currentY ? ENEMY_SPEED : -ENEMY_SPEED;
        }

        targetX = Math.clamp(targetX, ARENA_LOWER_BOUND_X, ARENA_UPPER_BOUND_X - getCurrentWidth());
        targetY = Math.clamp(targetY, ARENA_LOWER_BOUND_Y, ARENA_UPPER_BOUND_Y - getCurrentHeight());

        Rectangle playerHitBox = player.getHitBox();
        if (!HitBoxBuilder.constructHitBox(targetX, targetY, getCurrentWidth(), getCurrentHeight(), HitBoxProfile.ENEMY).intersects(playerHitBox)) {
            setX(targetX);
            setY(targetY);
            return;
        }

        if (!HitBoxBuilder.constructHitBox(targetX, currentY, getCurrentWidth(), getCurrentHeight(), HitBoxProfile.ENEMY).intersects(playerHitBox)) {
            setX(targetX);
            return;
        }

        if (!HitBoxBuilder.constructHitBox(currentX, targetY, getCurrentWidth(), getCurrentHeight(), HitBoxProfile.ENEMY).intersects(playerHitBox)) {
            setY(targetY);
        }
    }

    public boolean canShootAt(Player player) {
        float enemyCenterX = getX() + getCurrentWidth() * 0.5f;
        float enemyCenterY = getY() + getCurrentHeight() * 0.5f;
        float playerCenterX = player.getX() + player.getCurrentWidth() * 0.5f;
        float playerCenterY = player.getY() + player.getCurrentHeight() * 0.5f;
        float dx = enemyCenterX - playerCenterX;
        float dy = enemyCenterY - playerCenterY;
        float distanceToPlayer = (float) Math.sqrt(dx * dx + dy * dy);

        if (distanceToPlayer > ENEMY_SHOOT_RANGE_IN_PIXELS) {
            return false;
        }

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


    /**
     * Returns the current state of the enemy, consisting of their position and remaining lives.
     */
    public EnemyState getState() {
        EnemyState enemyState = new EnemyState();
        enemyState.setId(getId());
        enemyState.setX(getX());
        enemyState.setY(getY());
        enemyState.setLives(getLives());
        enemyState.setRoomId(roomId);
        return enemyState;
    }
}
