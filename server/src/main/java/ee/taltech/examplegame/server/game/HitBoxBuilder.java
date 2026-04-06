package ee.taltech.examplegame.server.game;

import ee.taltech.examplegame.server.game.object.Collidable;

import java.awt.Rectangle;


public class HitBoxBuilder {

    private HitBoxBuilder() {
        // Private constructor to prevent instantiation of utility class
    }

    /**
     * Constructs a hitbox for a collidable entity using its own dimensions and profile.
     */
    public static Rectangle constructHitBox(Collidable collidable, float width, float height, HitBoxProfile profile) {
        return constructHitBox(collidable.getX(), collidable.getY(), width, height, profile);
    }

    public static Rectangle constructHitBox(float x, float y, float width, float height, HitBoxProfile profile) {
        float insetX = profile.scaledInsetX(width);
        float insetY = profile.scaledInsetY(height);

        return new Rectangle(
            Math.round(x + insetX),
            Math.round(y + insetY),
            Math.round(width - 2 * insetX),
            Math.round(height - 2 * insetY)
        );
    }
}
