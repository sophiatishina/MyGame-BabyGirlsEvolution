package ee.taltech.examplegame.server.game;

import ee.taltech.examplegame.server.game.object.Enemy;
import ee.taltech.examplegame.server.game.object.Player;

import java.awt.Rectangle;

import static constant.Constants.CHARACTER_HITBOX_INSET_X;
import static constant.Constants.CHARACTER_HITBOX_INSET_Y;
import static constant.Constants.ENEMY_HITBOX_INSET_X;
import static constant.Constants.ENEMY_HITBOX_INSET_Y;
import static constant.Constants.ENEMY_WIDTH_IN_PIXELS;
import static constant.Constants.ENEMY_HEIGHT_IN_PIXELS;
import static constant.Constants.PLAYER_HEIGHT_IN_PIXELS;
import static constant.Constants.PLAYER_WIDTH_IN_PIXELS;


public class HitBoxBuilder {

    private HitBoxBuilder() {
        // Private constructor to prevent instantiation of utility class
    }

    /**
     * Constructs a rectangular hitbox for an enemy based on their position.
     *
     * @param enemy The enemy to construct a hitbox for.
     * @return A Rectangle representing the enemy's hitbox.
     */
    public static Rectangle constructEnemyHitBox(Enemy enemy) {
        return constructEnemyHitBox(enemy.getX(), enemy.getY());
    }

    public static Rectangle constructEnemyHitBox(float x, float y) {
        return new Rectangle(
            Math.round(x + ENEMY_HITBOX_INSET_X),
            Math.round(y + ENEMY_HITBOX_INSET_Y),
            Math.round(ENEMY_WIDTH_IN_PIXELS - 2 * ENEMY_HITBOX_INSET_X),
            Math.round(ENEMY_HEIGHT_IN_PIXELS - 2 * ENEMY_HITBOX_INSET_Y)
        );
    }

    /**
     * Constructs a rectangular hitbox for a player based on their position.
     *
     * @param player The player to construct a hitbox for.
     * @return A Rectangle representing the player's hitbox.
     */
    public static Rectangle constructPlayerHitBox(Player player) {
        return constructPlayerHitBox(player.getX(), player.getY(), player.getCurrentWidth(), player.getCurrentHeight());
    }

    public static Rectangle constructPlayerHitBox(float x, float y) {
        return constructPlayerHitBox(x, y, PLAYER_WIDTH_IN_PIXELS, PLAYER_HEIGHT_IN_PIXELS);
    }

    public static Rectangle constructPlayerHitBox(float x, float y, float width, float height) {
        return new Rectangle(
            Math.round(x + CHARACTER_HITBOX_INSET_X),
            Math.round(y + CHARACTER_HITBOX_INSET_Y),
            Math.round(width - 2 * CHARACTER_HITBOX_INSET_X),
            Math.round(height - 2 * CHARACTER_HITBOX_INSET_Y)
        );
    }
}
