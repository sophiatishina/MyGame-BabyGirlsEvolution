package ee.taltech.examplegame.server.game.object;

import lombok.Getter;
import lombok.Setter;


import java.awt.Rectangle;

import static constant.Constants.ARENA_LOWER_BOUND_X;
import static constant.Constants.ARENA_LOWER_BOUND_Y;
import static constant.Constants.ARENA_UPPER_BOUND_X;
import static constant.Constants.ARENA_UPPER_BOUND_Y;
import static constant.Constants.HIT_COOLDOWN;

/**
 * Abstract base class representing any character in the game (players, enemies, etc.).
 * Common features for all characters:
 * - Position (x, y coordinates)
 * - Health
 * - Movement
 * - Damage system
 */
@Getter
@Setter
public abstract class Character implements CollisionTarget {

    private final int id;
    private float x;
    private float y;
    private int lives;
    private long lastTimeOfReceivingDamage;
    protected float velocityX = 0f;
    protected float velocityY = 0f;

    protected Character(int id, float x, float y, int lives) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.lives = lives;
    }

    /**
     * Decrease lives by 1 if hit by an enemy.
     * Implements a cooldown to prevent multiple rapid hits.
     */
    public void decreaseLives() {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastTimeOfReceivingDamage > HIT_COOLDOWN) {
            if (lives > 0) {
                lives -= 1;
            }
            lastTimeOfReceivingDamage = currentTime;
        }
    }


    @Override
    public abstract Rectangle getHitBox();

    @Override
    public abstract boolean acceptsBulletFrom(Bullet bullet);

    protected static float moveToward(float current, float target, float step) {
        if (Math.abs(target - current) <= step) {
            return target;
        }
        return current + Math.signum(target - current) * step;
    }
    protected void accelerateToward(float targetVx, float targetVy, float acceleration, float deceleration) {
        velocityX = moveToward(velocityX, targetVx, targetVx == 0 ? deceleration : acceleration);
        velocityY = moveToward(velocityY, targetVy, targetVy == 0 ? deceleration : acceleration);
    }
    protected float[] clampToArena(float nextX, float nextY) {
        return new float[]{
            Math.max(ARENA_LOWER_BOUND_X, Math.min(nextX, ARENA_UPPER_BOUND_X - getCurrentWidth())),
            Math.max(ARENA_LOWER_BOUND_Y, Math.min(nextY, ARENA_UPPER_BOUND_Y - getCurrentHeight()))
        };
    }
    protected abstract void applyVelocity();
    public abstract float getCurrentWidth();
    public abstract float getCurrentHeight();
}
