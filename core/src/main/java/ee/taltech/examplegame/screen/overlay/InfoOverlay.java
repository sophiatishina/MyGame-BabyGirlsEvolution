package ee.taltech.examplegame.screen.overlay;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.util.AudioManager;

import static ee.taltech.examplegame.util.Font.getArialFont;
import static ee.taltech.examplegame.util.Sprites.escapeWindowTexture;
import static ee.taltech.examplegame.util.Sprites.infoButtonTexture;
import static ee.taltech.examplegame.util.Sprites.uiPixelTexture;

public class InfoOverlay {
    private static final float BUTTON_SIZE = 58f;
    private static final float BUTTON_MARGIN = 18f;
    private static final float BUTTON_TOUCH_PADDING = 12f;
    private static final float BUTTON_HOVER_SCALE = 1.05f;
    private static final float WINDOW_WIDTH_RATIO = 0.62f;
    private static final float WINDOW_MAX_WIDTH = 920f;
    private static final float WINDOW_HEIGHT_SCALE = 1.10f;
    private static final float BACKDROP_ALPHA = 0.64f;
    private static final float WINDOW_TINT_R = 0.72f;
    private static final float WINDOW_TINT_G = 0.58f;
    private static final float WINDOW_TINT_B = 0.96f;
    private static final float TITLE_TOP_PADDING = 94f;
    private static final float BODY_SIDE_PADDING = 38f;
    private static final float CONTENT_SECTION_PADDING = 20f;
    private static final float CLOSE_BUTTON_WIDTH_RATIO = 0.31f;
    private static final float CLOSE_BUTTON_BOTTOM_PADDING = 52f;
    private static final float CLOSE_BUTTON_HOVER_SCALE = 1.05f;
    private static final float CONTROL_ROW_HEIGHT = 50f;
    private static final float CONTROL_ROW_GAP = 16f;
    private static final float CONTROL_COLUMN_GAP = 28f;
    private static final float KEYCAP_HEIGHT = 44f;
    private static final float KEYCAP_MIN_WIDTH = 54f;
    private static final float KEYCAP_HORIZONTAL_PADDING = 16f;
    private static final float KEYCAP_GAP = 10f;
    private static final float KEYCAP_INSET = 2f;
    private static final String TITLE = "INFO";
    private static final ControlRow[] CONTROL_ROWS = {
        new ControlRow("Movement", new String[] {"W", "A", "S", "D"}),
        new ControlRow("Inventory", new String[] {"E"}),
        new ControlRow("Pause", new String[] {"Esc"}),
        new ControlRow("Shoot", new String[] {"LMB"})
    };

    private final BitmapFont titleFont = getArialFont(42);
    private final BitmapFont bodyFont = getArialFont(24);
    private final BitmapFont keyFont = getArialFont(22);
    private final BitmapFont closeFont = getArialFont(30);
    private final NinePatch windowPatch = new NinePatch(escapeWindowTexture, 72, 72, 72, 72);
    private final Texture closeButtonTexture = new Texture("button/title_menu_button_outline.png");
    private final Texture keycapTexture = createRoundedRectTexture();
    private final GlyphLayout glyphLayout = new GlyphLayout();
    private final Rectangle buttonBounds = new Rectangle();
    private final Rectangle buttonTouchBounds = new Rectangle();
    private final Rectangle windowBounds = new Rectangle();
    private final Rectangle closeButtonBaseBounds = new Rectangle();
    private final Rectangle closeButtonBounds = new Rectangle();
    private final Vector2 inputPoint = new Vector2();

    private boolean visible;

    public void render(SpriteBatch batch, Viewport viewport) {
        updateLayout(viewport);

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();

        if (visible) {
            drawBackdrop(batch, viewport);
            drawWindow(batch);
            drawBody(batch);
            drawCloseButton(batch, viewport);
        }

        drawInfoButton(batch, isButtonHovered(viewport));
        batch.end();
    }

    public boolean handlePointerDown(int screenX, int screenY, Viewport viewport) {
        updateLayout(viewport);
        updateInputPoint(screenX, screenY, viewport);

        if (buttonTouchBounds.contains(inputPoint)) {
            AudioManager.playButton();
            visible = !visible;
            return true;
        }

        if (!visible) {
            return false;
        }

        if (closeButtonBounds.contains(inputPoint)) {
            AudioManager.playButton();
            visible = false;
        }
        return true;
    }

    public boolean handleEscapePressed() {
        if (!visible) {
            return false;
        }

        visible = false;
        return true;
    }

    public boolean isVisible() {
        return visible;
    }

    public void dispose() {
        titleFont.dispose();
        bodyFont.dispose();
        keyFont.dispose();
        closeFont.dispose();
        closeButtonTexture.dispose();
        keycapTexture.dispose();
    }

    private void drawBackdrop(SpriteBatch batch, Viewport viewport) {
        batch.setColor(0f, 0f, 0f, BACKDROP_ALPHA);
        batch.draw(uiPixelTexture, 0, 0, viewport.getWorldWidth(), viewport.getWorldHeight());
        batch.setColor(Color.WHITE);
    }

    private void drawWindow(SpriteBatch batch) {
        batch.setColor(WINDOW_TINT_R, WINDOW_TINT_G, WINDOW_TINT_B, 1f);
        windowPatch.draw(batch, windowBounds.x, windowBounds.y, windowBounds.width, windowBounds.height);
        batch.setColor(Color.WHITE);
    }

    private void drawBody(SpriteBatch batch) {
        titleFont.setColor(1f, 1f, 1f, 0.98f);
        glyphLayout.setText(titleFont, TITLE);
        float titleX = windowBounds.x + (windowBounds.width - glyphLayout.width) * 0.5f;
        float titleY = windowBounds.y + windowBounds.height - TITLE_TOP_PADDING;
        titleFont.draw(batch, glyphLayout, titleX, titleY);

        float controlsBlockHeight = KEYCAP_HEIGHT + (CONTROL_ROWS.length - 1) * (CONTROL_ROW_HEIGHT + CONTROL_ROW_GAP);
        float contentTop = titleY - glyphLayout.height - CONTENT_SECTION_PADDING;
        float contentBottom = closeButtonBaseBounds.y + closeButtonBaseBounds.height + CONTENT_SECTION_PADDING;
        float currentRowY = contentBottom
            + Math.max(0f, (contentTop - contentBottom - controlsBlockHeight) * 0.5f)
            + (CONTROL_ROWS.length - 1) * (CONTROL_ROW_HEIGHT + CONTROL_ROW_GAP);

        for (ControlRow row : CONTROL_ROWS) {
            drawControlRow(batch, row, currentRowY);
            currentRowY -= CONTROL_ROW_HEIGHT + CONTROL_ROW_GAP;
        }
    }

    private void drawControlRow(SpriteBatch batch, ControlRow row, float rowY) {
        float[] keyWidths = new float[row.keys.length];
        float keyGroupWidth = 0f;

        for (int i = 0; i < row.keys.length; i++) {
            glyphLayout.setText(keyFont, row.keys[i]);
            float keyWidth = Math.max(KEYCAP_MIN_WIDTH, glyphLayout.width + KEYCAP_HORIZONTAL_PADDING * 2f);
            keyWidths[i] = keyWidth;
            keyGroupWidth += keyWidth;
            if (i > 0) {
                keyGroupWidth += KEYCAP_GAP;
            }
        }

        float centerX = windowBounds.x + windowBounds.width * 0.5f;
        float keysStartX = centerX - CONTROL_COLUMN_GAP * 0.5f - keyGroupWidth;
        glyphLayout.setText(bodyFont, row.label);
        bodyFont.setColor(1f, 1f, 1f, 0.98f);
        float labelY = rowY + (KEYCAP_HEIGHT + glyphLayout.height) * 0.5f;
        float labelX = centerX + CONTROL_COLUMN_GAP * 0.5f;
        bodyFont.draw(batch, glyphLayout, labelX, labelY);
        bodyFont.setColor(Color.WHITE);

        float currentKeyX = keysStartX;
        for (int i = 0; i < row.keys.length; i++) {
            drawKeycap(batch, row.keys[i], currentKeyX, rowY, keyWidths[i], KEYCAP_HEIGHT);
            currentKeyX += keyWidths[i] + KEYCAP_GAP;
        }
    }

    private void drawCloseButton(SpriteBatch batch, Viewport viewport) {
        boolean hovered = isCloseButtonHovered(viewport);
        applyHoverScale(closeButtonBaseBounds, closeButtonBounds, hovered, CLOSE_BUTTON_HOVER_SCALE);
        float fillInsetX = closeButtonBounds.width * 0.06f;
        float fillInsetY = closeButtonBounds.height * 0.16f;
        batch.setColor(0.76f, 0.56f, 0.96f, hovered ? 0.20f : 0.16f);
        batch.draw(
            uiPixelTexture,
            closeButtonBounds.x + fillInsetX,
            closeButtonBounds.y + fillInsetY,
            closeButtonBounds.width - fillInsetX * 2f,
            closeButtonBounds.height - fillInsetY * 2f
        );
        batch.setColor(Color.WHITE);
        batch.draw(closeButtonTexture, closeButtonBounds.x, closeButtonBounds.y, closeButtonBounds.width, closeButtonBounds.height);

        closeFont.setColor(1f, 1f, 1f, 0.98f);
        glyphLayout.setText(closeFont, "CLOSE");
        float textX = closeButtonBounds.x + (closeButtonBounds.width - glyphLayout.width) * 0.5f;
        float textY = closeButtonBounds.y + (closeButtonBounds.height + glyphLayout.height) * 0.5f - 2f;
        closeFont.draw(batch, glyphLayout, textX, textY);
        closeFont.setColor(Color.WHITE);
    }

    private void drawInfoButton(SpriteBatch batch, boolean hovered) {
        float scale = hovered ? BUTTON_HOVER_SCALE : 1f;
        float drawWidth = buttonBounds.width * scale;
        float drawHeight = buttonBounds.height * scale;
        float drawX = buttonBounds.x - (drawWidth - buttonBounds.width) * 0.5f;
        float drawY = buttonBounds.y - (drawHeight - buttonBounds.height) * 0.5f;
        batch.setColor(1f, 1f, 1f, 1f);
        batch.draw(infoButtonTexture, drawX, drawY, drawWidth, drawHeight);
    }

    private boolean isButtonHovered(Viewport viewport) {
        updateInputPoint(Gdx.input.getX(), Gdx.input.getY(), viewport);
        return buttonTouchBounds.contains(inputPoint);
    }

    private boolean isCloseButtonHovered(Viewport viewport) {
        updateInputPoint(Gdx.input.getX(), Gdx.input.getY(), viewport);
        return closeButtonBaseBounds.contains(inputPoint);
    }

    private void updateInputPoint(int screenX, int screenY, Viewport viewport) {
        inputPoint.set(screenX, screenY);
        viewport.unproject(inputPoint);
    }

    private void updateLayout(Viewport viewport) {
        buttonBounds.set(
            BUTTON_MARGIN,
            viewport.getWorldHeight() - BUTTON_MARGIN - BUTTON_SIZE,
            BUTTON_SIZE,
            BUTTON_SIZE
        );
        buttonTouchBounds.set(
            buttonBounds.x - BUTTON_TOUCH_PADDING,
            buttonBounds.y - BUTTON_TOUCH_PADDING,
            buttonBounds.width + BUTTON_TOUCH_PADDING * 2f,
            buttonBounds.height + BUTTON_TOUCH_PADDING * 2f
        );

        float drawWidth = Math.min(viewport.getWorldWidth() * WINDOW_WIDTH_RATIO, WINDOW_MAX_WIDTH);
        drawWidth = Math.min(drawWidth, viewport.getWorldWidth() - 48f);
        float drawHeight = drawWidth * escapeWindowTexture.getHeight() / escapeWindowTexture.getWidth() * WINDOW_HEIGHT_SCALE;
        drawHeight = Math.min(drawHeight, viewport.getWorldHeight() - 48f);
        float drawX = (viewport.getWorldWidth() - drawWidth) * 0.5f;
        float drawY = (viewport.getWorldHeight() - drawHeight) * 0.5f;
        windowBounds.set(drawX, drawY, drawWidth, drawHeight);

        closeButtonBaseBounds.set(
            drawX + (drawWidth - drawWidth * CLOSE_BUTTON_WIDTH_RATIO) * 0.5f,
            drawY + CLOSE_BUTTON_BOTTOM_PADDING,
            drawWidth * CLOSE_BUTTON_WIDTH_RATIO,
            drawWidth * CLOSE_BUTTON_WIDTH_RATIO * closeButtonTexture.getHeight() / closeButtonTexture.getWidth()
        );
        closeButtonBounds.set(closeButtonBaseBounds);
    }

    private void drawKeycap(SpriteBatch batch, String text, float x, float y, float width, float height) {
        batch.setColor(1f, 1f, 1f, 0.16f);
        batch.draw(keycapTexture, x, y, width, height);
        batch.setColor(1f, 1f, 1f, 0.08f);
        batch.draw(
            keycapTexture,
            x + KEYCAP_INSET,
            y + KEYCAP_INSET,
            width - KEYCAP_INSET * 2f,
            height - KEYCAP_INSET * 2f
        );

        keyFont.setColor(1f, 1f, 1f, 0.96f);
        glyphLayout.setText(keyFont, text);
        float textX = x + (width - glyphLayout.width) * 0.5f;
        float textY = y + (height + glyphLayout.height) * 0.5f - 1f;
        keyFont.draw(batch, glyphLayout, textX, textY);
        keyFont.setColor(Color.WHITE);
        batch.setColor(Color.WHITE);
    }

    private Texture createRoundedRectTexture() {
        var pixmap = new com.badlogic.gdx.graphics.Pixmap(160, 96, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
        pixmap.setColor(1f, 1f, 1f, 1f);
        fillRoundedRect(pixmap, 160, 96, 18);
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    private void fillRoundedRect(com.badlogic.gdx.graphics.Pixmap pixmap, int width, int height, int radius) {
        pixmap.fillRectangle(radius, 0, width - radius * 2, height);
        pixmap.fillRectangle(0, radius, width, height - radius * 2);
        pixmap.fillCircle(radius, radius, radius);
        pixmap.fillCircle(width - radius - 1, radius, radius);
        pixmap.fillCircle(radius, height - radius - 1, radius);
        pixmap.fillCircle(width - radius - 1, height - radius - 1, radius);
    }

    private record ControlRow(String label, String[] keys) {
    }

    private void applyHoverScale(Rectangle sourceBounds, Rectangle targetBounds, boolean hovered, float scale) {
        if (!hovered) {
            targetBounds.set(sourceBounds);
            return;
        }

        float scaledWidth = sourceBounds.width * scale;
        float scaledHeight = sourceBounds.height * scale;
        float scaledX = sourceBounds.x - (scaledWidth - sourceBounds.width) * 0.5f;
        float scaledY = sourceBounds.y - (scaledHeight - sourceBounds.height) * 0.5f;
        targetBounds.set(scaledX, scaledY, scaledWidth, scaledHeight);
    }
}
