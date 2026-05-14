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
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.network.ServerConnection;
import ee.taltech.examplegame.util.AudioManager;
import message.dto.ChatMessageState;
import message.GameStateMessage;
import message.dto.PlayerState;

import java.util.Comparator;
import java.util.List;

import static constant.Constants.PLAYER_LIVES_COUNT;
import static constant.Constants.ROOM_GARDEROBE;
import static constant.Constants.ROOM_MAIN_HALL;
import static constant.Constants.WIN_POPUP_SCORE_THRESHOLD;
import static ee.taltech.examplegame.component.LabelComponents.createLabelWithBackground;
import static ee.taltech.examplegame.util.Font.getArialFont;
import static ee.taltech.examplegame.util.Sprites.escapeWindowTexture;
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

    private static final int TABLE_PADDING_TOP = 20;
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
    private static final int CHAT_VISIBLE_LINES = 6;

    private final Stage stage;
    private final int localPlayerId;
    private final BitmapFont chatFont;
    private final BitmapFont gameOverFont;
    private final GlyphLayout glyphLayout = new GlyphLayout();

    private final Label playerLivesLabel;
    private final Label playerScoreLabel;
    private final Label enemyLivesLabel;
    private final Label statusLabel;
    private final Label centerStatusLabel;
    private final Label playerMoneyLabel;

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
    private final SettingsOverlay settingsOverlay = new SettingsOverlay();
    private final InfoOverlay infoOverlay = new InfoOverlay();

    private boolean localPlayerLost;
    private boolean localPlayerWon;
    private OverlayState overlayState = OverlayState.HIDDEN;
    private int localPlayerRoomId;
    private boolean chatActive;
    private String chatDraft = "";

    /**
     * Info overlay that contains information about: player names, lives, game
     * status, game time.
     *
     * @param spriteBatch used for rendering all visual elements. Using the same
     *                    spritebatch as the Arena (players,
     *                    bullets etc.) helps with scaling and resizing
     */
    public Hud(SpriteBatch spriteBatch) {
        localPlayerId = ServerConnection.getInstance().getClient().getID();
        chatFont = getArialFont(20);
        gameOverFont = getArialFont(82);

        Viewport viewport = new ScreenViewport(new OrthographicCamera());
        stage = new Stage(viewport, spriteBatch);

        Table table = createHudTable();
        table.setDebug(false);
        playerLivesLabel = createLabelWithBackground("Player HP: " + PLAYER_LIVES_COUNT, Color.WHITE, 24);
        playerScoreLabel = createLabelWithBackground("Score: 0", Color.WHITE, 24);
        playerMoneyLabel = createLabelWithBackground("Money: 0", Color.WHITE, 24);
        enemyLivesLabel = createLabelWithBackground("Bots left: 0", Color.WHITE, 24);
        statusLabel = createLabelWithBackground("Kill all bots", Color.WHITE, 28);
        centerStatusLabel = createLabelWithBackground("You lost", Color.WHITE, 42);
        centerStatusLabel.setVisible(false);

        table.add(playerLivesLabel).padRight(16);
        table.add(playerScoreLabel).padRight(16);
        table.add(playerMoneyLabel).padRight(16);
        table.add(enemyLivesLabel).padRight(16);
        table.add(statusLabel);
        stage.addActor(table);

        Table centerTable = new Table();
        centerTable.setFillParent(true);
        centerTable.center();
        centerTable.add(centerStatusLabel);
        stage.addActor(centerTable);
    }

    private Table createHudTable() {
        Table table = new Table();
        table.setFillParent(true);
        table.top();
        table.padTop(TABLE_PADDING_TOP);
        return table;
    }

    /**
     * Stage, which contains all HUD content, must be re-rendered each frame, even
     * if there are no changes.
     */
    public void render(GameStateMessage gameStateMessage) {
        updateLabels(gameStateMessage);

        stage.draw();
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

    private void updateLabels(GameStateMessage gameStateMessage) {
        int playerLives = gameStateMessage.getPlayerStates()
                .stream()
                .filter(playerState -> playerState.getId() == localPlayerId)
                .findFirst()
                .map(PlayerState::getLives)
                .orElse(PLAYER_LIVES_COUNT);

        localPlayerRoomId = gameStateMessage.getPlayerStates()
                .stream()
                .filter(playerState -> playerState.getId() == localPlayerId)
                .findFirst()
                .map(PlayerState::getRoomId)
                .orElse(0);

        int playerScore = gameStateMessage.getPlayerStates()
                .stream()
                .filter(playerState -> playerState.getId() == localPlayerId)
                .findFirst()
                .map(PlayerState::getScore)
                .orElse(0);
    
        int playerMoney = gameStateMessage.getPlayerStates()
                .stream()
                .filter(playerState -> playerState.getId() == localPlayerId)
                .findFirst()
                .map(PlayerState::getMoney)
                .orElse(0);

        int enemiesLeft = (int) gameStateMessage.getEnemyStates()
                .stream()
                .filter(enemyState -> enemyState.getRoomId() == localPlayerRoomId)
                .count();
        boolean reachedWinScore = playerScore >= WIN_POPUP_SCORE_THRESHOLD;

        playerLivesLabel.setText("Player HP: " + playerLives);
        playerScoreLabel.setText("Score: " + playerScore);
        enemyLivesLabel.setText("Bots left: " + enemiesLeft);
        playerMoneyLabel.setText("Money: " + playerMoney);
        statusLabel.setText(resolveStatus(playerLives, enemiesLeft, localPlayerRoomId));
        if (!localPlayerWon && playerLives > 0 && reachedWinScore) {
            localPlayerWon = true;
        }
        localPlayerLost = !localPlayerWon && playerLives <= 0;
        statusLabel.setVisible(!isEndGameVisible());
        centerStatusLabel.setVisible(false);
    }

    private String resolveStatus(int playerLives, int enemiesLeft, int localPlayerRoomId) {
        if (playerLives <= 0) {
            return "You lost";
        }
        if (localPlayerRoomId == ROOM_MAIN_HALL) {
            return "Survive in Main Hall";
        }
        if (localPlayerRoomId != ROOM_GARDEROBE) {
            return "Go to Garderobe";
        }
        return enemiesLeft <= 0 ? "Go to Main Hall" : "Kill all bots";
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
        List<ChatMessageState> roomMessages = gameStateMessage.getChatMessages()
                .stream()
                .filter(message -> message.getRoomId() == localPlayerRoomId)
                .sorted(Comparator.comparingLong(ChatMessageState::getCreatedAt))
                .toList();

        int fromIndex = Math.max(0, roomMessages.size() - CHAT_VISIBLE_LINES);
        List<ChatMessageState> visibleMessages = roomMessages.subList(fromIndex, roomMessages.size());

        float panelHeight = 82f + visibleMessages.size() * CHAT_LINE_HEIGHT;
        Viewport viewport = stage.getViewport();
        SpriteBatch batch = (SpriteBatch) stage.getBatch();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.setColor(0f, 0f, 0f, 0.55f);
        batch.draw(uiPixelTexture, CHAT_PANEL_X, CHAT_PANEL_Y, CHAT_PANEL_WIDTH, panelHeight);
        batch.setColor(Color.WHITE);

        float textY = CHAT_PANEL_Y + panelHeight - 18f;
        chatFont.setColor(Color.LIGHT_GRAY);
        chatFont.draw(batch, chatActive ? "Chat: Enter send, Esc cancel" : "Chat: press Enter to talk",
                CHAT_PANEL_X + 14f, textY);
        textY -= 26f;

        for (ChatMessageState message : visibleMessages) {
            chatFont.setColor(message.isBot() ? Color.SALMON : Color.WHITE);
            chatFont.draw(batch, fitToWidth(message.getAuthor() + ": " + message.getText(), CHAT_PANEL_WIDTH - 28f),
                    CHAT_PANEL_X + 14f, textY);
            textY -= CHAT_LINE_HEIGHT;
        }

        batch.setColor(1f, 0f, 1f, 0.22f);
        batch.draw(uiPixelTexture, CHAT_PANEL_X + 12f, CHAT_PANEL_Y + 10f, CHAT_PANEL_WIDTH - 24f, 30f);
        batch.setColor(Color.WHITE);
        chatFont.setColor(chatActive ? Color.WHITE : Color.GRAY);
        String prompt = chatActive ? "> " + chatDraft + "_" : "> ";
        chatFont.draw(batch, fitToWidth(prompt, CHAT_PANEL_WIDTH - 32f), CHAT_PANEL_X + 18f, CHAT_PANEL_Y + 31f);
        batch.end();
    }

    private String fitToWidth(String text, float maxWidth) {
        glyphLayout.setText(chatFont, text);
        if (glyphLayout.width <= maxWidth) {
            return text;
        }

        String suffix = "...";
        for (int i = text.length() - 1; i > 0; i--) {
            String candidate = text.substring(0, i) + suffix;
            glyphLayout.setText(chatFont, candidate);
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
