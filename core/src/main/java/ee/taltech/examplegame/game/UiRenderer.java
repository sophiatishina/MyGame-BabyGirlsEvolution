package ee.taltech.examplegame.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import ee.taltech.examplegame.util.Sprites;

import static constant.Constants.ENEMY_LIFEBAR_HEIGHT_IN_PIXELS;
import static constant.Constants.ENEMY_LIFEBAR_OFFSET_Y;
import static constant.Constants.ENEMY_LIFEBAR_WIDTH_IN_PIXELS;

public final class UiRenderer {
    private UiRenderer() {
    }

    public static void renderLifebar(SpriteBatch spriteBatch, float entityX, float entityY,
                                     float entityWidth, float entityHeight, int lives, int maxLives) {
        float scaleFactor = entityWidth / ENEMY_LIFEBAR_WIDTH_IN_PIXELS;
        float lifebarWidth = ENEMY_LIFEBAR_WIDTH_IN_PIXELS * scaleFactor;
        float lifebarHeight = Math.max(3f, ENEMY_LIFEBAR_HEIGHT_IN_PIXELS * scaleFactor);
        float lifebarOffsetY = ENEMY_LIFEBAR_OFFSET_Y * scaleFactor;
        float barX = entityX - (lifebarWidth - entityWidth) * 0.5f;
        float barY = entityY + entityHeight + lifebarOffsetY;
        float healthRatio = MathUtils.clamp((float) lives / maxLives, 0f, 1f);

        spriteBatch.setColor(Color.DARK_GRAY);
        spriteBatch.draw(Sprites.uiPixelTexture, barX, barY, lifebarWidth, lifebarHeight);
        spriteBatch.setColor(Color.GREEN);
        spriteBatch.draw(Sprites.uiPixelTexture, barX, barY, lifebarWidth * healthRatio, lifebarHeight);
        spriteBatch.setColor(Color.WHITE);
    }
}
