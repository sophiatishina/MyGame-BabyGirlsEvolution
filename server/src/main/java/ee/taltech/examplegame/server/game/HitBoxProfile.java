package ee.taltech.examplegame.server.game;

import static constant.Constants.CHARACTER_HITBOX_INSET_X;
import static constant.Constants.CHARACTER_HITBOX_INSET_Y;
import static constant.Constants.ENEMY_HITBOX_INSET_X;
import static constant.Constants.ENEMY_HITBOX_INSET_Y;
import static constant.Constants.ENEMY_HEIGHT_IN_PIXELS;
import static constant.Constants.ENEMY_WIDTH_IN_PIXELS;
import static constant.Constants.PLAYER_HEIGHT_IN_PIXELS;
import static constant.Constants.PLAYER_WIDTH_IN_PIXELS;

public enum HitBoxProfile {
    PLAYER(PLAYER_WIDTH_IN_PIXELS, PLAYER_HEIGHT_IN_PIXELS, CHARACTER_HITBOX_INSET_X, CHARACTER_HITBOX_INSET_Y),
    ENEMY(ENEMY_WIDTH_IN_PIXELS, ENEMY_HEIGHT_IN_PIXELS, ENEMY_HITBOX_INSET_X, ENEMY_HITBOX_INSET_Y);

    private final float baseWidth;
    private final float baseHeight;
    private final float insetX;
    private final float insetY;

    HitBoxProfile(float baseWidth, float baseHeight, float insetX, float insetY) {
        this.baseWidth = baseWidth;
        this.baseHeight = baseHeight;
        this.insetX = insetX;
        this.insetY = insetY;
    }

    public float scaledInsetX(float width) {
        return insetX * (width / baseWidth);
    }

    public float scaledInsetY(float height) {
        return insetY * (height / baseHeight);
    }
}
