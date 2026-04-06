package ee.taltech.examplegame.server.game.object;

import lombok.Getter;
import lombok.Setter;
import message.dto.Direction;

import java.awt.Rectangle;

import static constant.Constants.ARENA_LOWER_BOUND_X;
import static constant.Constants.ARENA_LOWER_BOUND_Y;
import static constant.Constants.ARENA_UPPER_BOUND_X;
import static constant.Constants.ARENA_UPPER_BOUND_Y;
import static constant.Constants.CHARACTER_HEIGHT_IN_PIXELS;
import static constant.Constants.CHARACTER_WIDTH_IN_PIXELS;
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
        // TODO 6 Lisa elude kaotamise funktsionaalsus
        if (currentTime - lastTimeOfReceivingDamage > HIT_COOLDOWN) {
            if (lives > 0) {
                lives -= 1;
            }
            lastTimeOfReceivingDamage = currentTime;
        }
    }

    /**
     * Moves the character in the specified direction within the arena bounds.
     *
     * @param direction The direction in which the player moves.
     */
    public void move(Direction direction, float movementSpeed) {
        if (direction == null) return;
        switch (direction) {
            case UP -> y += 1 * movementSpeed;
            case DOWN -> y -= 1 * movementSpeed;
            case LEFT -> x -= 1 * movementSpeed;
            case RIGHT -> x += 1 * movementSpeed;
        }

            // enforce arena bounds
        setX(Math.clamp(x, ARENA_LOWER_BOUND_X, ARENA_UPPER_BOUND_X - CHARACTER_WIDTH_IN_PIXELS));
        setY(Math.clamp(y, ARENA_LOWER_BOUND_Y, ARENA_UPPER_BOUND_Y - CHARACTER_HEIGHT_IN_PIXELS));

    }

    @Override
    public abstract Rectangle getHitBox();

    @Override
    public abstract boolean acceptsBulletFrom(Bullet bullet);
}
