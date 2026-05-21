package ee.taltech.examplegame.screen.overlay;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.Main;
import ee.taltech.examplegame.network.ServerConnection;
import ee.taltech.examplegame.util.AudioManager;
import ee.taltech.examplegame.screen.GameScreen;
import message.dto.ChatMessageState;
import message.GameStateMessage;
import message.dto.BossState;
import message.dto.PlayerState;

import java.util.Comparator;
import java.util.List;

import static constant.Constants.LEVEL_THREE_SCORE_THRESHOLD;
import static constant.Constants.LEVEL_TWO_SCORE_THRESHOLD;
import static constant.Constants.PLAYER_LIVES_COUNT;
import static constant.Constants.ROOM_STREET;
import static ee.taltech.examplegame.util.Font.getArialFont;
import static ee.taltech.examplegame.util.Sprites.escapeWindowTexture;
import static ee.taltech.examplegame.util.Sprites.moneyTexture;
import static ee.taltech.examplegame.util.Sprites.pauseExitToMenuButtonTexture;
import static ee.taltech.examplegame.util.Sprites.pauseResumeButtonTexture;
import static ee.taltech.examplegame.util.Sprites.pauseSettingsButtonTexture;
import static ee.taltech.examplegame.util.Sprites.uiPixelTexture;

public class Hud {

    public enum OverlayAction {
        NONE,
        RESUME,
        OPEN_SETTINGS,
        EXIT_TO_MENU
    }

    private enum OverlayState {
        HIDDEN,
        PAUSE,
        SETTINGS
    }

    private static final float LOSE_BACKDROP_ALPHA = 0.45f;
    private static final float OVERLAY_BACKDROP_ALPHA = 0.55f;
    private static final float ESCAPE_WINDOW_WIDTH_RATIO = 0.62f;
    private static final float ESCAPE_WINDOW_MAX_WIDTH = 920f;
    private static final float OVERLAY_WINDOW_FILL_ALPHA = 0.24f;
    private static final float PAUSE_BUTTON_WIDTH_RATIO = 0.40f;
    private static final float PAUSE_BUTTON_MIN_GAP = 18f;
    private static final float PAUSE_BUTTON_GLOW_SCALE = 1.045f;
    private static final float PAUSE_BUTTON_GLOW_ALPHA = 0.38f;
    private static final float PAUSE_BUTTON_FILL_ALPHA = 0.28f;
    private static final float PAUSE_BUTTON_HOVER_SCALE = 1.04f;
    private static final float GAME_OVER_TITLE_Y_RATIO = 0.69f;
    private static final float GAME_OVER_BUTTON_WIDTH_RATIO = 0.46f;
    private static final float GAME_OVER_BUTTON_BOTTOM_RATIO = 0.24f;
    private static final float CHAT_PANEL_X = 24f;
    private static final float CHAT_PANEL_Y = 26f;
    private static final float CHAT_PANEL_WIDTH = 560f;
    private static final float CHAT_LINE_HEIGHT = 28f;
    private static final float CHAT_HORIZONTAL_INSET = 36f;
    private static final float CHAT_TOP_INSET = 30f;
    private static final float CHAT_INPUT_HEIGHT = 30f;
    private static final float CHAT_INPUT_BOTTOM = 16f;
    private static final int CHAT_VISIBLE_LINES = 6;
    private static final float HUD_MARGIN = 18f;
    private static final float HUD_CARD_HEIGHT = 56f;
    private static final float HUD_GAP = 10f;
    private static final float HUD_INFO_BUTTON_RESERVED_WIDTH = 84f;
    private static final float HUD_HP_CARD_WIDTH = 248f;
    private static final float HUD_METRIC_CARD_WIDTH = 112f;
    private static final float HUD_BORDER_THICKNESS = 2f;
    private static final float HUD_PANEL_ALPHA = 0.62f;
    private static final float HUD_LINE_ALPHA = 0.86f;
    private static final float HUD_WIDE_MIN_WIDTH = 1500f;
    private static final int LOW_HP_WARNING = 28;

    private final Stage stage;
    private final int localPlayerId;
    private final BitmapFont hudLabelFont;
    private final BitmapFont hudValueFont;
    private final BitmapFont chatFont;
    private final BitmapFont gameOverFont;
    private final GlyphLayout glyphLayout = new GlyphLayout();

    private final Rectangle overlayWindowBounds = new Rectangle();
    private final Rectangle gameOverExitButtonBaseBounds = new Rectangle();
    private final Rectangle gameOverExitButtonBounds = new Rectangle();
    private final Rectangle resumeButtonBaseBounds = new Rectangle();
    private final Rectangle settingsButtonBaseBounds = new Rectangle();
    private final Rectangle exitButtonBaseBounds = new Rectangle();
    private final Rectangle resumeButtonBounds = new Rectangle();
    private final Rectangle settingsButtonBounds = new Rectangle();
    private final Rectangle exitButtonBounds = new Rectangle();
    private final Vector2 inputPoint = new Vector2();
    private final SettingsOverlay settingsOverlay;
    private final InfoOverlay infoOverlay = new InfoOverlay();

    private boolean localPlayerLost;
    private boolean localPlayerWon;
    private OverlayState overlayState = OverlayState.HIDDEN;
    private int localPlayerRoomId;
    private boolean chatActive;
    private String chatDraft = "";
    private int playerLives = PLAYER_LIVES_COUNT;
    private int playerScore;
    private int playerLevel = 1;
    private int playerMoney;

    /**
     * Info overlay that contains information about: player names, lives, game
     * status, game time.
     *
     * @param spriteBatch used for rendering all visual elements. Using the same
     *                    spritebatch as the Arena (players,
     *                    bullets etc.) helps with scaling and resizing
     */
    public Hud(SpriteBatch spriteBatch, GameScreen gameScreen) {
        localPlayerId = ServerConnection.getInstance().getClient().getID();
        hudLabelFont = getArialFont(13);
        hudValueFont = getArialFont(22);
        chatFont = getArialFont(18);
        gameOverFont = getArialFont(82);

        Viewport viewport = new ScreenViewport(new OrthographicCamera());
        stage = new Stage(viewport, spriteBatch);

        settingsOverlay = new SettingsOverlay(gameScreen);
    }

    /**
     * HUD is rendered every frame because it reflects live server state.
     */
    public void render(GameStateMessage gameStateMessage) {
        updateHudState(gameStateMessage);

        renderHud();
        renderChat(gameStateMessage);

        if (isEndGameVisible()) {
            renderBackdrop(LOSE_BACKDROP_ALPHA);
            renderEndGameWindow(localPlayerWon ? "YOU WIN!" : "GAME OVER!");
        } else if (overlayState != OverlayState.HIDDEN) {
            renderBackdrop(OVERLAY_BACKDROP_ALPHA);
            renderOverlayWindow();
        }

        infoOverlay.render((SpriteBatch) stage.getBatch(), stage.getViewport());
    }

    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    public boolean isOverlayVisible() {
        return overlayState != OverlayState.HIDDEN;
    }

    public boolean isBlockingOverlayVisible() {
        return isEndGameVisible() || overlayState != OverlayState.HIDDEN;
    }

    public boolean isInputBlocked() {
        return isBlockingOverlayVisible() || infoOverlay.isVisible();
    }

    public boolean isGameOverVisible() {
        return localPlayerLost;
    }

    public boolean isEndGameVisible() {
        return localPlayerLost || localPlayerWon;
    }

    public void handleEscapePressed() {
        if (isEndGameVisible()) {
            return;
        }
        overlayState = switch (overlayState) {
            case HIDDEN -> OverlayState.PAUSE;
            case PAUSE -> OverlayState.HIDDEN;
            case SETTINGS -> OverlayState.PAUSE;
        };
    }

    public void closeOverlay() {
        overlayState = OverlayState.HIDDEN;
    }

    public void openSettingsOverlay() {
        overlayState = OverlayState.SETTINGS;
    }

    public OverlayAction handleOverlayClick(int screenX, int screenY) {
        if (isEndGameVisible()) {
            inputPoint.set(screenX, screenY);
            stage.getViewport().unproject(inputPoint);
            updateGameOverButtonBounds();
            if (gameOverExitButtonBounds.contains(inputPoint)) {
                AudioManager.playButton();
                return OverlayAction.EXIT_TO_MENU;
            }
            return OverlayAction.NONE;
        }

        if (overlayState == OverlayState.SETTINGS) {
            SettingsOverlay.Action action = settingsOverlay.handlePointerDown(screenX, screenY, stage.getViewport());
            if (action == SettingsOverlay.Action.BACK) {
                overlayState = OverlayState.PAUSE;
            }
            return OverlayAction.NONE;
        }

        if (overlayState != OverlayState.PAUSE) {
            return OverlayAction.NONE;
        }

        inputPoint.set(screenX, screenY);
        stage.getViewport().unproject(inputPoint);
        updatePauseButtonBounds();

        if (resumeButtonBounds.contains(inputPoint)) {
            AudioManager.playButton();
            return OverlayAction.RESUME;
        }
        if (settingsButtonBounds.contains(inputPoint)) {
            AudioManager.playButton();
            return OverlayAction.OPEN_SETTINGS;
        }
        if (exitButtonBounds.contains(inputPoint)) {
            AudioManager.playButton();
            return OverlayAction.EXIT_TO_MENU;
        }
        return OverlayAction.NONE;
    }

    public void handleOverlayDrag(int screenX, int screenY) {
        if (overlayState == OverlayState.SETTINGS) {
            settingsOverlay.handlePointerDragged(screenX, screenY, stage.getViewport());
        }
    }

    public void handleOverlayPointerUp() {
        settingsOverlay.handlePointerUp();
    }

    public void setChatActive(boolean chatActive) {
        this.chatActive = chatActive;
    }

    public void setChatDraft(String chatDraft) {
        this.chatDraft = chatDraft == null ? "" : chatDraft;
    }

    public boolean handleInfoClick(int screenX, int screenY) {
        return infoOverlay.handlePointerDown(screenX, screenY, stage.getViewport());
    }

    public boolean handleInfoEscape() {
        return infoOverlay.handleEscapePressed();
    }

    public boolean isInfoOverlayVisible() {
        return infoOverlay.isVisible();
    }

    private void updateHudState(GameStateMessage gameStateMessage) {
        PlayerState localPlayerState = gameStateMessage.getPlayerStates() == null
                ? null
                : gameStateMessage.getPlayerStates()
                .stream()
                .filter(playerState -> playerState.getId() == localPlayerId)
                .findFirst()
                .orElse(null);

        playerLives = localPlayerState == null ? PLAYER_LIVES_COUNT : localPlayerState.getLives();
        localPlayerRoomId = localPlayerState == null ? ROOM_STREET : localPlayerState.getRoomId();
        playerScore = localPlayerState == null ? 0 : localPlayerState.getScore();
        playerLevel = resolveLevel(playerScore);
        playerMoney = Main.INSTANCE.playerMoney;

        if (!localPlayerWon && playerLives > 0 && isFinalBossDefeated(gameStateMessage)) {
            localPlayerWon = true;
        }
        localPlayerLost = !localPlayerWon && playerLives <= 0;
    }

    private boolean isFinalBossDefeated(GameStateMessage gameStateMessage) {
        BossState bossState = gameStateMessage.getBossState();
        return bossState != null && bossState.getLives() <= 0;
    }

    private void renderHud() {
        Viewport viewport = stage.getViewport();
        SpriteBatch batch = (SpriteBatch) stage.getBatch();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();

        float worldWidth = viewport.getWorldWidth();
        if (worldWidth < HUD_WIDE_MIN_WIDTH) {
            renderCompactHud(batch, viewport);
        } else {
            renderWideHud(batch, viewport);
        }

        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void renderWideHud(SpriteBatch batch, Viewport viewport) {
        float worldWidth = viewport.getWorldWidth();
        float worldHeight = viewport.getWorldHeight();
        float cardY = worldHeight - HUD_CARD_HEIGHT - HUD_MARGIN;

        float hpX = HUD_MARGIN + HUD_INFO_BUTTON_RESERVED_WIDTH;
        drawHpCard(batch, hpX, cardY, HUD_HP_CARD_WIDTH, HUD_CARD_HEIGHT);

        float statsWidth = HUD_METRIC_CARD_WIDTH * 3f + HUD_GAP * 2f;
        float statsX = worldWidth - HUD_MARGIN - statsWidth;
        drawMetricCard(batch, "SCORE", String.valueOf(playerScore), statsX, cardY,
                HUD_METRIC_CARD_WIDTH, HUD_CARD_HEIGHT);
        drawMetricCard(batch, "LEVEL", String.valueOf(playerLevel), statsX + HUD_METRIC_CARD_WIDTH + HUD_GAP,
                cardY, HUD_METRIC_CARD_WIDTH, HUD_CARD_HEIGHT);
        drawMoneyMetricCard(batch, statsX + (HUD_METRIC_CARD_WIDTH + HUD_GAP) * 2f,
                cardY, HUD_METRIC_CARD_WIDTH, HUD_CARD_HEIGHT);
    }

    private void renderCompactHud(SpriteBatch batch, Viewport viewport) {
        float worldWidth = viewport.getWorldWidth();
        float worldHeight = viewport.getWorldHeight();
        float margin = Math.min(14f, worldWidth * 0.035f);
        float gap = 8f;
        float cardHeight = 52f;
        float topY = worldHeight - cardHeight - margin;

        float hpWidth = Math.min(220f, worldWidth * 0.30f);
        float hpX = margin + HUD_INFO_BUTTON_RESERVED_WIDTH;
        float availableMetricWidth = (worldWidth - margin * 2f - HUD_INFO_BUTTON_RESERVED_WIDTH - hpWidth - gap * 3f) / 3f;
        float metricWidth = Math.min(HUD_METRIC_CARD_WIDTH, availableMetricWidth);
        float metricX = worldWidth - margin - metricWidth * 3f - gap * 2f;
        if (metricWidth >= 82f && metricX >= hpX + hpWidth + gap) {
            drawHpCard(batch, hpX, topY, hpWidth, cardHeight);
            drawMetricCard(batch, "SCORE", String.valueOf(playerScore), metricX, topY, metricWidth, cardHeight);
            drawMetricCard(batch, "LEVEL", String.valueOf(playerLevel), metricX + metricWidth + gap, topY,
                    metricWidth, cardHeight);
            drawMoneyMetricCard(batch, metricX + (metricWidth + gap) * 2f, topY, metricWidth, cardHeight);
            return;
        }

        hpWidth = Math.max(150f, Math.min(240f, worldWidth - margin * 2f - HUD_INFO_BUTTON_RESERVED_WIDTH));
        drawHpCard(batch, margin + HUD_INFO_BUTTON_RESERVED_WIDTH, topY, hpWidth, cardHeight);

        float metricY = topY - cardHeight - gap;
        metricWidth = Math.min(HUD_METRIC_CARD_WIDTH, (worldWidth - margin * 2f - gap * 2f) / 3f);
        metricX = margin;
        drawMetricCard(batch, "SCORE", String.valueOf(playerScore), metricX, metricY, metricWidth, cardHeight);
        drawMetricCard(batch, "LEVEL", String.valueOf(playerLevel), metricX + metricWidth + gap, metricY,
                metricWidth, cardHeight);
        drawMoneyMetricCard(batch, metricX + (metricWidth + gap) * 2f, metricY, metricWidth, cardHeight);
    }

    private void drawHpCard(SpriteBatch batch, float x, float y, float width, float height) {
        drawHudPanel(batch, x, y, width, height, HUD_PANEL_ALPHA);

        float healthRatio = clamp(playerLives / (float) PLAYER_LIVES_COUNT);
        float padX = Math.min(14f, width * 0.07f);
        drawText(batch, hudLabelFont, "HP", x + padX, y + height - 12f, 1f, 0.84f, 0.97f, 0.96f);

        String hpText = playerLives + "/" + PLAYER_LIVES_COUNT;
        glyphLayout.setText(hudValueFont, hpText);
        drawText(batch, hudValueFont, hpText, x + width - glyphLayout.width - padX, y + height - 12f,
                1f,
                playerLives <= LOW_HP_WARNING ? 0.38f : 0.97f,
                playerLives <= LOW_HP_WARNING ? 0.42f : 1f,
                0.98f);

        float barX = x + padX;
        float barY = y + 10f;
        float barWidth = width - padX * 2f;
        float barHeight = Math.max(8f, height * 0.16f);
        if (playerLives <= LOW_HP_WARNING) {
            drawValueBar(batch, barX, barY, barWidth, barHeight, healthRatio, 1f, 0.22f, 0.30f);
        } else {
            drawValueBar(batch, barX, barY, barWidth, barHeight, healthRatio, 1f, 0.18f, 0.78f);
        }
    }

    private void drawMetricCard(SpriteBatch batch, String label, String value, float x, float y,
                                float width, float height) {
        drawHudPanel(batch, x, y, width, height, HUD_PANEL_ALPHA);

        float padX = Math.min(12f, width * 0.10f);
        drawText(batch, hudLabelFont, label, x + padX, y + height - 12f, 1f, 0.84f, 0.97f, 0.92f);

        String fittedValue = fitToWidth(value, width - padX * 2f, hudValueFont);
        drawText(batch, hudValueFont, fittedValue, x + padX, y + height * 0.42f, 1f, 1f, 1f, 0.98f);
    }

    private void drawMoneyMetricCard(SpriteBatch batch, float x, float y, float width, float height) {
        drawHudPanel(batch, x, y, width, height, HUD_PANEL_ALPHA);

        float padX = Math.min(12f, width * 0.10f);
        float iconSize = Math.min(30f, Math.max(16f, Math.min(height * 0.44f, width * 0.24f)));
        float iconX = x + width - iconSize - padX;
        float iconY = y + height * 0.5f - iconSize * 0.5f - 2f;
        float textMaxWidth = Math.max(24f, iconX - x - padX * 1.7f);

        drawText(batch, hudLabelFont, "CASH", x + padX, y + height - 12f, 1f, 0.84f, 0.97f, 0.92f);

        String fittedValue = fitToWidth(String.valueOf(playerMoney), textMaxWidth, hudValueFont);
        drawText(batch, hudValueFont, fittedValue, x + padX, y + height * 0.42f, 1f, 1f, 1f, 0.98f);

        batch.setColor(1f, 0.78f, 0.36f, 0.18f);
        batch.draw(uiPixelTexture, iconX - 4f, iconY - 4f, iconSize + 8f, iconSize + 8f);
        batch.setColor(Color.WHITE);
        batch.draw(moneyTexture, iconX, iconY, iconSize, iconSize);
    }

    private void drawHudPanel(SpriteBatch batch, float x, float y, float width, float height, float fillAlpha) {
        batch.setColor(0.03f, 0.01f, 0.03f, fillAlpha);
        batch.draw(uiPixelTexture, x, y, width, height);

        batch.setColor(0.98f, 0.18f, 0.78f, HUD_LINE_ALPHA);
        batch.draw(uiPixelTexture, x, y + height - HUD_BORDER_THICKNESS, width, HUD_BORDER_THICKNESS);
        batch.draw(uiPixelTexture, x, y, HUD_BORDER_THICKNESS, height);
        batch.draw(uiPixelTexture, x, y, width, HUD_BORDER_THICKNESS);
        batch.draw(uiPixelTexture, x + width - HUD_BORDER_THICKNESS, y, HUD_BORDER_THICKNESS, height);
        batch.setColor(Color.WHITE);
    }

    private void drawValueBar(SpriteBatch batch, float x, float y, float width, float height, float ratio,
                              float fillR, float fillG, float fillB) {
        float value = clamp(ratio);
        batch.setColor(0.10f, 0.03f, 0.08f, 0.74f);
        batch.draw(uiPixelTexture, x, y, width, height);

        batch.setColor(fillR, fillG, fillB, 0.88f);
        batch.draw(uiPixelTexture, x, y, width * value, height);

        batch.setColor(0.98f, 0.18f, 0.78f, 0.45f);
        batch.draw(uiPixelTexture, x, y, width, 1f);
        batch.draw(uiPixelTexture, x, y + height - 1f, width, 1f);
        batch.setColor(Color.WHITE);
    }

    private void drawText(SpriteBatch batch, BitmapFont font, String text, float x, float y,
                          float r, float g, float b, float alpha) {
        font.setColor(0f, 0f, 0f, alpha * 0.62f);
        font.draw(batch, text, x + 1.5f, y - 1.5f);
        font.setColor(r, g, b, alpha);
        font.draw(batch, text, x, y);
    }

    private int resolveLevel(int score) {
        if (score >= LEVEL_THREE_SCORE_THRESHOLD) {
            return 3;
        }
        if (score >= LEVEL_TWO_SCORE_THRESHOLD) {
            return 2;
        }
        return 1;
    }

    private float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private void renderBackdrop(float alpha) {
        Viewport viewport = stage.getViewport();
        SpriteBatch batch = (SpriteBatch) stage.getBatch();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.setColor(0f, 0f, 0f, alpha);
        batch.draw(uiPixelTexture, 0, 0, viewport.getWorldWidth(), viewport.getWorldHeight());
        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void renderChat(GameStateMessage gameStateMessage) {
        if (gameStateMessage.getChatMessages() == null) {
            return;
        }

        List<ChatMessageState> roomMessages = gameStateMessage.getChatMessages()
                .stream()
                .filter(message -> message.getRoomId() == localPlayerRoomId)
                .sorted(Comparator.comparingLong(ChatMessageState::getCreatedAt))
                .toList();

        int fromIndex = Math.max(0, roomMessages.size() - CHAT_VISIBLE_LINES);
        List<ChatMessageState> visibleMessages = roomMessages.subList(fromIndex, roomMessages.size());

        Viewport viewport = stage.getViewport();
        float panelWidth = Math.min(CHAT_PANEL_WIDTH, viewport.getWorldWidth() - CHAT_PANEL_X * 2f);
        if (panelWidth < 260f) {
            return;
        }
        float panelHeight = 106f + visibleMessages.size() * CHAT_LINE_HEIGHT;
        float contentX = CHAT_PANEL_X + CHAT_HORIZONTAL_INSET;
        float contentWidth = panelWidth - CHAT_HORIZONTAL_INSET * 2f;
        float inputY = CHAT_PANEL_Y + CHAT_INPUT_BOTTOM;
        SpriteBatch batch = (SpriteBatch) stage.getBatch();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        drawChatWindow(batch, CHAT_PANEL_X, CHAT_PANEL_Y, panelWidth, panelHeight);

        float textY = CHAT_PANEL_Y + panelHeight - CHAT_TOP_INSET;
        chatFont.setColor(1f, 0.84f, 0.97f, 0.92f);
        chatFont.draw(batch, chatActive ? "CHAT  Enter send / Esc cancel" : "CHAT  press Enter to talk",
                contentX, textY);
        textY -= 26f;

        for (ChatMessageState message : visibleMessages) {
            if (message.isBot()) {
                chatFont.setColor(1f, 0.56f, 0.64f, 1f);
            } else {
                chatFont.setColor(Color.WHITE);
            }
            chatFont.draw(batch, fitToWidth(message.getAuthor() + ": " + message.getText(), contentWidth, chatFont),
                    contentX, textY);
            textY -= CHAT_LINE_HEIGHT;
        }

        batch.setColor(1f, 0.18f, 0.78f, chatActive ? 0.25f : 0.14f);
        batch.draw(uiPixelTexture, contentX, inputY, contentWidth, CHAT_INPUT_HEIGHT);
        batch.setColor(Color.WHITE);
        if (chatActive) {
            chatFont.setColor(Color.WHITE);
        } else {
            chatFont.setColor(0.72f, 0.65f, 0.74f, 1f);
        }
        String prompt = chatActive ? "> " + chatDraft + "_" : "> ";
        chatFont.draw(batch, fitToWidth(prompt, contentWidth - 12f, chatFont), contentX + 6f, inputY + 21f);
        batch.end();
    }

    private void drawChatWindow(SpriteBatch batch, float x, float y, float width, float height) {
        drawHudPanel(batch, x, y, width, height, 0.52f);
        batch.setColor(Color.WHITE);
    }

    private String fitToWidth(String text, float maxWidth, BitmapFont font) {
        glyphLayout.setText(font, text);
        if (glyphLayout.width <= maxWidth) {
            return text;
        }

        String suffix = "...";
        for (int i = text.length() - 1; i > 0; i--) {
            String candidate = text.substring(0, i) + suffix;
            glyphLayout.setText(font, candidate);
            if (glyphLayout.width <= maxWidth) {
                return candidate;
            }
        }
        return suffix;
    }

    private void renderOverlayWindow() {
        if (overlayState == OverlayState.SETTINGS) {
            settingsOverlay.render((SpriteBatch) stage.getBatch(), stage.getViewport());
            return;
        }

        SpriteBatch batch = (SpriteBatch) stage.getBatch();
        Rectangle windowBounds = getOverlayWindowBounds();

        batch.setProjectionMatrix(stage.getViewport().getCamera().combined);
        batch.begin();
        batch.draw(escapeWindowTexture, windowBounds.x, windowBounds.y, windowBounds.width, windowBounds.height);
        batch.setColor(0.98f, 0.18f, 0.78f, OVERLAY_WINDOW_FILL_ALPHA);
        batch.draw(uiPixelTexture,
                windowBounds.x + windowBounds.width * 0.045f,
                windowBounds.y + windowBounds.height * 0.055f,
                windowBounds.width * 0.91f,
                windowBounds.height * 0.89f);
        batch.setColor(Color.WHITE);

        if (overlayState == OverlayState.PAUSE) {
            updatePauseButtonBounds();
            drawButton(batch, pauseResumeButtonTexture, resumeButtonBounds);
            drawButton(batch, pauseSettingsButtonTexture, settingsButtonBounds);
            drawButton(batch, pauseExitToMenuButtonTexture, exitButtonBounds);
        }

        batch.end();
    }

    private void renderEndGameWindow(String title) {
        SpriteBatch batch = (SpriteBatch) stage.getBatch();
        Rectangle windowBounds = getOverlayWindowBounds();
        updateGameOverButtonBounds();

        batch.setProjectionMatrix(stage.getViewport().getCamera().combined);
        batch.begin();
        batch.draw(escapeWindowTexture, windowBounds.x, windowBounds.y, windowBounds.width, windowBounds.height);
        batch.setColor(0.98f, 0.18f, 0.78f, 0.30f);
        batch.draw(
                uiPixelTexture,
                windowBounds.x + windowBounds.width * 0.045f,
                windowBounds.y + windowBounds.height * 0.055f,
                windowBounds.width * 0.91f,
                windowBounds.height * 0.89f);
        batch.setColor(Color.WHITE);

        drawEndGameTitle(batch, windowBounds, title);
        drawButton(batch, pauseExitToMenuButtonTexture, gameOverExitButtonBounds);
        batch.end();
    }

    public void dispose() {
        hudLabelFont.dispose();
        hudValueFont.dispose();
        chatFont.dispose();
        gameOverFont.dispose();
        stage.dispose();
        settingsOverlay.dispose();
        infoOverlay.dispose();
    }

    private void drawButton(SpriteBatch batch, Texture texture, Rectangle bounds) {
        float glowWidth = bounds.width * PAUSE_BUTTON_GLOW_SCALE;
        float glowHeight = bounds.height * PAUSE_BUTTON_GLOW_SCALE;
        float glowX = bounds.x - (glowWidth - bounds.width) * 0.5f;
        float glowY = bounds.y - (glowHeight - bounds.height) * 0.5f;
        float fillInsetX = bounds.width * 0.045f;
        float fillInsetY = bounds.height * 0.12f;

        batch.setColor(1f, 0.05f, 0.72f, PAUSE_BUTTON_GLOW_ALPHA);
        batch.draw(texture, glowX, glowY, glowWidth, glowHeight);
        batch.setColor(0.33f, 0.02f, 0.20f, PAUSE_BUTTON_FILL_ALPHA);
        batch.draw(
                uiPixelTexture,
                bounds.x + fillInsetX,
                bounds.y + fillInsetY,
                bounds.width - fillInsetX * 2f,
                bounds.height - fillInsetY * 2f);
        batch.setColor(Color.WHITE);
        batch.draw(texture, bounds.x, bounds.y, bounds.width, bounds.height);
        batch.setColor(Color.WHITE);
    }

    private Rectangle getOverlayWindowBounds() {
        Viewport viewport = stage.getViewport();
        float drawWidth = Math.min(viewport.getWorldWidth() * ESCAPE_WINDOW_WIDTH_RATIO, ESCAPE_WINDOW_MAX_WIDTH);
        float drawHeight = drawWidth * escapeWindowTexture.getHeight() / escapeWindowTexture.getWidth();
        float drawX = (viewport.getWorldWidth() - drawWidth) * 0.5f;
        float drawY = (viewport.getWorldHeight() - drawHeight) * 0.5f;

        overlayWindowBounds.set(drawX, drawY, drawWidth, drawHeight);
        return overlayWindowBounds;
    }

    private void drawEndGameTitle(SpriteBatch batch, Rectangle windowBounds, String title) {
        glyphLayout.setText(gameOverFont, title);
        float textX = windowBounds.x + (windowBounds.width - glyphLayout.width) * 0.5f;
        float textY = windowBounds.y + windowBounds.height * GAME_OVER_TITLE_Y_RATIO + glyphLayout.height * 0.5f;

        gameOverFont.setColor(1f, 0.08f, 0.76f, 0.18f);
        for (int offset = 10; offset >= 4; offset -= 2) {
            gameOverFont.draw(batch, title, textX - offset * 0.35f, textY + offset * 0.2f);
            gameOverFont.draw(batch, title, textX + offset * 0.35f, textY - offset * 0.2f);
        }

        gameOverFont.setColor(0.50f, 1f, 0.98f, 0.50f);
        gameOverFont.draw(batch, title, textX - 2f, textY + 2f);
        gameOverFont.setColor(1f, 0.67f, 0.92f, 0.95f);
        gameOverFont.draw(batch, title, textX + 1.5f, textY - 1.5f);
        gameOverFont.setColor(1f, 0.97f, 1f, 1f);
        gameOverFont.draw(batch, title, textX, textY);
        gameOverFont.setColor(Color.WHITE);
    }

    private void updatePauseButtonBounds() {
        Rectangle windowBounds = getOverlayWindowBounds();
        float buttonWidth = windowBounds.width * PAUSE_BUTTON_WIDTH_RATIO;
        float resumeHeight = buttonWidth * pauseResumeButtonTexture.getHeight() / pauseResumeButtonTexture.getWidth();
        float settingsHeight = buttonWidth * pauseSettingsButtonTexture.getHeight()
                / pauseSettingsButtonTexture.getWidth();
        float exitHeight = buttonWidth * pauseExitToMenuButtonTexture.getHeight()
                / pauseExitToMenuButtonTexture.getWidth();
        float gap = Math.max(PAUSE_BUTTON_MIN_GAP, windowBounds.height * 0.035f);
        float totalHeight = resumeHeight + settingsHeight + exitHeight + gap * 2f;
        float startX = windowBounds.x + (windowBounds.width - buttonWidth) * 0.5f;
        float currentY = windowBounds.y + (windowBounds.height + totalHeight) * 0.5f - resumeHeight;

        resumeButtonBaseBounds.set(startX, currentY, buttonWidth, resumeHeight);
        currentY -= settingsHeight + gap;
        settingsButtonBaseBounds.set(startX, currentY, buttonWidth, settingsHeight);
        currentY -= exitHeight + gap;
        exitButtonBaseBounds.set(startX, currentY, buttonWidth, exitHeight);

        OverlayAction hoveredAction = getHoveredPauseButton();
        applyHoverScale(resumeButtonBaseBounds, resumeButtonBounds, hoveredAction == OverlayAction.RESUME);
        applyHoverScale(settingsButtonBaseBounds, settingsButtonBounds, hoveredAction == OverlayAction.OPEN_SETTINGS);
        applyHoverScale(exitButtonBaseBounds, exitButtonBounds, hoveredAction == OverlayAction.EXIT_TO_MENU);
    }

    private void updateGameOverButtonBounds() {
        Rectangle windowBounds = getOverlayWindowBounds();
        float buttonWidth = windowBounds.width * GAME_OVER_BUTTON_WIDTH_RATIO;
        float buttonHeight = buttonWidth * pauseExitToMenuButtonTexture.getHeight()
                / pauseExitToMenuButtonTexture.getWidth();
        float buttonX = windowBounds.x + (windowBounds.width - buttonWidth) * 0.5f;
        float buttonY = windowBounds.y + windowBounds.height * GAME_OVER_BUTTON_BOTTOM_RATIO;

        gameOverExitButtonBaseBounds.set(buttonX, buttonY, buttonWidth, buttonHeight);
        applyHoverScale(gameOverExitButtonBaseBounds, gameOverExitButtonBounds, isGameOverExitHovered());
    }

    private OverlayAction getHoveredPauseButton() {
        inputPoint.set(Gdx.input.getX(), Gdx.input.getY());
        stage.getViewport().unproject(inputPoint);

        if (resumeButtonBaseBounds.contains(inputPoint)) {
            return OverlayAction.RESUME;
        }
        if (settingsButtonBaseBounds.contains(inputPoint)) {
            return OverlayAction.OPEN_SETTINGS;
        }
        if (exitButtonBaseBounds.contains(inputPoint)) {
            return OverlayAction.EXIT_TO_MENU;
        }
        return OverlayAction.NONE;
    }

    private boolean isGameOverExitHovered() {
        inputPoint.set(Gdx.input.getX(), Gdx.input.getY());
        stage.getViewport().unproject(inputPoint);
        return gameOverExitButtonBaseBounds.contains(inputPoint);
    }

    private void applyHoverScale(Rectangle sourceBounds, Rectangle targetBounds, boolean hovered) {
        if (!hovered) {
            targetBounds.set(sourceBounds);
            return;
        }

        float scaledWidth = sourceBounds.width * PAUSE_BUTTON_HOVER_SCALE;
        float scaledHeight = sourceBounds.height * PAUSE_BUTTON_HOVER_SCALE;
        float scaledX = sourceBounds.x - (scaledWidth - sourceBounds.width) * 0.5f;
        float scaledY = sourceBounds.y - (scaledHeight - sourceBounds.height) * 0.5f;
        targetBounds.set(scaledX, scaledY, scaledWidth, scaledHeight);
    }
}
