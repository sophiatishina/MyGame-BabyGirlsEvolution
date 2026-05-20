package ee.taltech.examplegame.screen.overlay;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.util.AudioManager;
import ee.taltech.examplegame.util.AudioSettings;
import ee.taltech.examplegame.util.Font;
import ee.taltech.examplegame.screen.GameScreen;

import static ee.taltech.examplegame.util.Sprites.escapeWindowTexture;
import static ee.taltech.examplegame.util.Sprites.uiPixelTexture;

public class SettingsOverlay {
    public enum Action {
        NONE,
        BACK
    }

    private enum SliderType {
        NONE,
        MUSIC,
        SFX,
        MASTER
    }

    private enum GraphicsQuality {
        LOW_144P, MEDIUM_720P, HIGH_1080P
    }

    private static final float WINDOW_WIDTH_RATIO = 0.62f;
    private static final float WINDOW_MAX_WIDTH = 920f;
    private static final float WINDOW_FILL_ALPHA = 0.24f;
    private static final float SECTION_LINE_ALPHA = 0.82f;
    private static final float SECTION_TEXT_ALPHA = 0.98f;
    private static final float SLIDER_FILL_ALPHA = 0.62f;
    private static final float SLIDER_BACKGROUND_ALPHA = 0.38f;
    private static final float LABEL_X_RATIO = 0.13f;
    private static final float TRACK_X_RATIO = 0.49f;
    private static final float TRACK_WIDTH_RATIO = 0.29f;
    private static final float TRACK_HEIGHT_RATIO = 0.018f;
    private static final float TOUCH_PADDING = 18f;

    private final Rectangle windowBounds = new Rectangle();
    private final Rectangle musicSliderBounds = new Rectangle();
    private final Rectangle sfxSliderBounds = new Rectangle();
    private final Rectangle masterSliderBounds = new Rectangle();
    private final Rectangle backBounds = new Rectangle();
    private final Vector2 inputPoint = new Vector2();
    private final GlyphLayout glyphLayout = new GlyphLayout();
    private final BitmapFont titleFont = Font.getArialFont(34);
    private final BitmapFont labelFont = Font.getArialFont(24);
    private final BitmapFont backFont = Font.getArialFont(30);
    private final Texture knobTexture = createKnobTexture();

    private SliderType draggingSlider = SliderType.NONE;

    private GraphicsQuality currentQuality = GraphicsQuality.HIGH_1080P;

    private final Rectangle lowQualityButtonBounds = new Rectangle();
    private final Rectangle mediumQualityButtonBounds = new Rectangle();
    private final Rectangle highQualityButtonBounds = new Rectangle();

    private final GameScreen gameScreen;

    public SettingsOverlay(GameScreen gameScreen) {
        this.gameScreen = gameScreen;
    }

    public void render(SpriteBatch batch, Viewport viewport) {
        updateLayout(viewport);

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        drawWindow(batch);
        drawSection(batch, titleFont, "SETTINGS",
            windowBounds.y + windowBounds.height * 0.85f,
            windowBounds.y + windowBounds.height * 0.695f);

        drawSlider(batch, "MUSIC VOLUME", musicSliderBounds, AudioSettings.getMusicVolume());
        drawSlider(batch, "SFX VOLUME", sfxSliderBounds, AudioSettings.getSfxVolume());
        drawSlider(batch, "MASTER VOLUME", masterSliderBounds, AudioSettings.getMasterVolume());

        drawGraphicsQualityButtons(batch);
        drawBackButton(batch);
        batch.end();
    }

    private void drawGraphicsQualityButtons(SpriteBatch batch) {
        labelFont.setColor(1f, 0.87f, 0.97f, 1f);
        glyphLayout.setText(labelFont, "GRAPHICS QUALITY");
        float labelX = windowBounds.x + (windowBounds.width - glyphLayout.width) * 0.5f;
        float labelY = highQualityButtonBounds.y + highQualityButtonBounds.height + 26f;
        labelFont.draw(batch, glyphLayout, labelX, labelY);

        drawButton(batch, lowQualityButtonBounds, "144p", currentQuality == GraphicsQuality.LOW_144P);
        drawButton(batch, mediumQualityButtonBounds, "720p", currentQuality == GraphicsQuality.MEDIUM_720P);
        drawButton(batch, highQualityButtonBounds, "1080p", currentQuality == GraphicsQuality.HIGH_1080P);
    }

    private void drawButton(SpriteBatch batch, Rectangle bounds, String text, boolean selected) {
        batch.setColor(selected ? Color.PINK : Color.DARK_GRAY);
        batch.draw(uiPixelTexture, bounds.x, bounds.y, bounds.width, bounds.height);
        glyphLayout.setText(labelFont, text);
        float textX = bounds.x + (bounds.width - glyphLayout.width) * 0.5f;
        float textY = bounds.y + (bounds.height + glyphLayout.height) * 0.5f;
        labelFont.setColor(Color.WHITE);
        labelFont.draw(batch, glyphLayout, textX, textY);
    }

    public Action handlePointerDown(int screenX, int screenY, Viewport viewport) {

        updateInputPoint(screenX, screenY, viewport);
        updateLayout(viewport);

        if (backBounds.contains(inputPoint)) {
            AudioManager.playButton();
            return Action.BACK;
        }

        if (lowQualityButtonBounds.contains(inputPoint)) {
            currentQuality = GraphicsQuality.LOW_144P;
            gameScreen.setGraphicsQuality(
                    GameScreen.GraphicsQuality.LOW_144P
            );
            return Action.NONE;
        }

        if (mediumQualityButtonBounds.contains(inputPoint)) {
            currentQuality = GraphicsQuality.MEDIUM_720P;
            gameScreen.setGraphicsQuality(
                    GameScreen.GraphicsQuality.MEDIUM_720P
            );
            return Action.NONE;
        }

        if (highQualityButtonBounds.contains(inputPoint)) {
            currentQuality = GraphicsQuality.HIGH_1080P;
            gameScreen.setGraphicsQuality(
                    GameScreen.GraphicsQuality.HIGH_1080P
            );
            return Action.NONE;
        }

        if (tryStartDragging(SliderType.MUSIC, musicSliderBounds)) {
            return Action.NONE;
        }

        if (tryStartDragging(SliderType.SFX, sfxSliderBounds)) {
            return Action.NONE;
        }

        if (tryStartDragging(SliderType.MASTER, masterSliderBounds)) {
            return Action.NONE;
        }

        return Action.NONE;
    }

    public void handlePointerDragged(int screenX, int screenY, Viewport viewport) {
        if (draggingSlider == SliderType.NONE) {
            return;
        }

        updateInputPoint(screenX, screenY, viewport);
        updateLayout(viewport);
        updateSliderValue(draggingSlider, inputPoint.x);
    }

    public void handlePointerUp() {
        draggingSlider = SliderType.NONE;
    }

    public void dispose() {
        titleFont.dispose();
        labelFont.dispose();
        backFont.dispose();
        knobTexture.dispose();
    }

    private void drawWindow(SpriteBatch batch) {
        batch.draw(escapeWindowTexture, windowBounds.x, windowBounds.y, windowBounds.width, windowBounds.height);
        batch.setColor(0.98f, 0.18f, 0.78f, WINDOW_FILL_ALPHA);
        batch.draw(
            uiPixelTexture,
            windowBounds.x + windowBounds.width * 0.045f,
            windowBounds.y + windowBounds.height * 0.055f,
            windowBounds.width * 0.91f,
            windowBounds.height * 0.89f
        );
        batch.setColor(Color.WHITE);
    }

    private void drawSection(SpriteBatch batch, BitmapFont font, String text, float topLineY, float bottomLineY) {
        font.setColor(1f, 0.84f, 0.97f, SECTION_TEXT_ALPHA);
        glyphLayout.setText(font, text);
        float textX = windowBounds.x + (windowBounds.width - glyphLayout.width) * 0.5f;
        float textBaselineY = bottomLineY + (topLineY - bottomLineY + glyphLayout.height) * 0.5f;
        font.draw(batch, glyphLayout, textX, textBaselineY);

        batch.setColor(1f, 0.32f, 0.82f, SECTION_LINE_ALPHA);
        batch.draw(uiPixelTexture, windowBounds.x + windowBounds.width * 0.11f, topLineY, windowBounds.width * 0.78f, 2f);
        batch.draw(uiPixelTexture, windowBounds.x + windowBounds.width * 0.11f, bottomLineY, windowBounds.width * 0.78f, 2f);
        batch.setColor(Color.WHITE);
    }

    private void drawSlider(SpriteBatch batch, String label, Rectangle trackBounds, float value) {
        labelFont.setColor(1f, 0.87f, 0.97f, 1f);
        glyphLayout.setText(labelFont, label);
        float labelX = windowBounds.x + windowBounds.width * LABEL_X_RATIO;
        float labelY = trackBounds.y + trackBounds.height * 0.5f + glyphLayout.height * 0.5f + 2f;
        labelFont.draw(batch, glyphLayout, labelX, labelY);

        batch.setColor(0.22f, 0.01f, 0.12f, SLIDER_BACKGROUND_ALPHA);
        batch.draw(uiPixelTexture, trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);

        batch.setColor(0.44f, 0.03f, 0.24f, 0.86f);
        batch.draw(uiPixelTexture, trackBounds.x, trackBounds.y, trackBounds.width * value, trackBounds.height);

        float knobSize = trackBounds.height * 3.2f;
        float knobCenterX = trackBounds.x + trackBounds.width * value;
        float knobX = knobCenterX - knobSize * 0.5f;
        float knobY = trackBounds.y + trackBounds.height * 0.5f - knobSize * 0.5f;

        batch.setColor(1f, 0.22f, 0.80f, 0.24f);
        batch.draw(knobTexture, knobX - 5f, knobY - 5f, knobSize + 10f, knobSize + 10f);
        batch.setColor(1f, 0.84f, 0.97f, 1f);
        batch.draw(knobTexture, knobX, knobY, knobSize, knobSize);
        batch.setColor(Color.WHITE);
    }

    private void drawBackButton(SpriteBatch batch) {
        float glowInset = 5f;
        float borderThickness = 2f;

        batch.setColor(1f, 0.18f, 0.78f, 0.18f);
        batch.draw(
            uiPixelTexture,
            backBounds.x - glowInset,
            backBounds.y - glowInset,
            backBounds.width + glowInset * 2f,
            backBounds.height + glowInset * 2f
        );

        batch.setColor(0.33f, 0.03f, 0.20f, 0.55f);
        batch.draw(uiPixelTexture, backBounds.x, backBounds.y, backBounds.width, backBounds.height);

        batch.setColor(1f, 0.26f, 0.82f, 1f);
        batch.draw(uiPixelTexture, backBounds.x, backBounds.y + backBounds.height - borderThickness, backBounds.width, borderThickness);
        batch.draw(uiPixelTexture, backBounds.x, backBounds.y, backBounds.width, borderThickness);
        batch.draw(uiPixelTexture, backBounds.x, backBounds.y, borderThickness, backBounds.height);
        batch.draw(uiPixelTexture, backBounds.x + backBounds.width - borderThickness, backBounds.y, borderThickness, backBounds.height);

        backFont.setColor(1f, 0.84f, 0.97f, 1f);
        glyphLayout.setText(backFont, "BACK");
        float textX = backBounds.x + (backBounds.width - glyphLayout.width) * 0.5f;
        float textY = backBounds.y + (backBounds.height + glyphLayout.height) * 0.5f;
        backFont.draw(batch, glyphLayout, textX, textY);
        batch.setColor(Color.WHITE);
    }

    private boolean tryStartDragging(SliderType sliderType, Rectangle trackBounds) {
        Rectangle touchBounds = new Rectangle(
            trackBounds.x - TOUCH_PADDING,
            trackBounds.y - TOUCH_PADDING,
            trackBounds.width + TOUCH_PADDING * 2f,
            trackBounds.height + TOUCH_PADDING * 2f
        );

        if (!touchBounds.contains(inputPoint)) {
            return false;
        }

        draggingSlider = sliderType;
        updateSliderValue(sliderType, inputPoint.x);
        return true;
    }

    private void updateSliderValue(SliderType sliderType, float xPosition) {
        Rectangle trackBounds = switch (sliderType) {
            case MUSIC -> musicSliderBounds;
            case SFX -> sfxSliderBounds;
            case MASTER -> masterSliderBounds;
            case NONE -> null;
        };

        if (trackBounds == null) {
            return;
        }

        float value = (xPosition - trackBounds.x) / trackBounds.width;
        value = Math.max(0f, Math.min(1f, value));

        switch (sliderType) {
            case MUSIC -> AudioSettings.setMusicVolume(value);
            case SFX -> AudioSettings.setSfxVolume(value);
            case MASTER -> AudioSettings.setMasterVolume(value);
            case NONE -> {
            }
        }
        AudioManager.updateVolumes();
    }

    private void updateInputPoint(int screenX, int screenY, Viewport viewport) {
        inputPoint.set(screenX, screenY);
        viewport.unproject(inputPoint);
    }

    private void updateLayout(Viewport viewport) {
        float drawWidth = Math.min(viewport.getWorldWidth() * WINDOW_WIDTH_RATIO, WINDOW_MAX_WIDTH);
        float drawHeight = drawWidth * escapeWindowTexture.getHeight() / escapeWindowTexture.getWidth();
        float drawX = (viewport.getWorldWidth() - drawWidth) * 0.5f;
        float drawY = (viewport.getWorldHeight() - drawHeight) * 0.5f;
        windowBounds.set(drawX, drawY, drawWidth, drawHeight);

        float trackX = drawX + drawWidth * TRACK_X_RATIO;
        float trackWidth = drawWidth * TRACK_WIDTH_RATIO;
        float trackHeight = Math.max(8f, drawHeight * TRACK_HEIGHT_RATIO);
        musicSliderBounds.set(trackX, drawY + drawHeight * 0.66f, trackWidth * 0.82f, trackHeight * 0.8f);

        sfxSliderBounds.set(trackX, drawY + drawHeight * 0.55f, trackWidth * 0.82f, trackHeight * 0.8f);

        masterSliderBounds.set(trackX, drawY + drawHeight * 0.44f, trackWidth * 0.82f, trackHeight * 0.8f);

        backBounds.set(
            drawX + drawWidth * 0.28f,
            drawY + drawHeight * 0.13f,
            drawWidth * 0.44f,
            drawHeight * 0.115f
        );

        float buttonWidth = windowBounds.width * 0.16f;

        float buttonHeight = windowBounds.height * 0.065f;

        float buttonY = windowBounds.y + windowBounds.height * 0.28f;

        float spacing = windowBounds.width * 0.06f;

        lowQualityButtonBounds.set(
                windowBounds.x + windowBounds.width * 0.20f,
            buttonY,
            buttonWidth,
            buttonHeight
        );
        mediumQualityButtonBounds.set(
            lowQualityButtonBounds.x + buttonWidth + spacing,
            buttonY,
            buttonWidth,
            buttonHeight
        );
        highQualityButtonBounds.set(
            mediumQualityButtonBounds.x + buttonWidth + spacing,
            buttonY,
            buttonWidth,
            buttonHeight
        );
    }

    private Texture createKnobTexture() {
        Pixmap pixmap = new Pixmap(48, 48, Pixmap.Format.RGBA8888);
        pixmap.setColor(1f, 1f, 1f, 1f);
        pixmap.fillCircle(24, 24, 22);
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }
}
