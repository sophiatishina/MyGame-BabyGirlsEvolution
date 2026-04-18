package ee.taltech.examplegame.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import ee.taltech.examplegame.game.Arena;
import ee.taltech.examplegame.game.ChatInputController;
import ee.taltech.examplegame.game.GameStateManager;
import ee.taltech.examplegame.game.PlayerInputManager;
import ee.taltech.examplegame.network.ServerConnection;
import ee.taltech.examplegame.screen.overlay.Hud;
import message.GamePauseMessage;
import message.GameStateMessage;

public class GameScreen extends ScreenAdapter {

    private final Game game;
    private final GameStateManager gameStateManager;
    private final PlayerInputManager playerInputManager;

    private final SpriteBatch spriteBatch;
    private final Arena arena;
    private final Hud hud;
    private final ChatInputController chatInputController;
    private GameStateMessage pausedGameState;

    /**
     * Initialize new GameScreen, where the main gameplay happens.
     *
     * @param game Current game instance, used for navigating between screens, for example GameScreen -> TitleScreen
     */
    public GameScreen(Game game) {
        this.game = game;
        gameStateManager = new GameStateManager();  // receives game state from the server
        playerInputManager = new PlayerInputManager();  // listens for user input and sends it to the server
        spriteBatch = new SpriteBatch();  // where all the content is rendered
        arena = new Arena();  // manages players and bullets
        hud = new Hud(spriteBatch);  // info overlay
        chatInputController = new ChatInputController();
    }

    /**
     * Render a new frame.
     *
     * @param delta time since rendering the previous frame
     */
    @Override
    public void render(float delta) {
        super.render(delta);
        // clear the screen
        Gdx.gl.glClearColor(192 / 255f, 192 / 255f, 192 / 255f, 1); // to get that win 95 look
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        if (handleOverlayInput()) {
            return;
        }

        GameStateMessage latestGameState = gameStateManager.getLatestGameStateMessage();
        GameStateMessage currentGameState = latestGameState;

        if (hud.isOverlayVisible()) {
            if (pausedGameState == null) {
                pausedGameState = latestGameState;
            }
            currentGameState = pausedGameState;
        } else {
            pausedGameState = null;
            arena.update(currentGameState);  // update players' and bullets' positions
            if (!chatInputController.isActive()) {
                playerInputManager.handleMovementInput(); // send player movement info to server
                playerInputManager.handleShootingInput(arena);
            }
        }

        // render players and bullets onto the screen
        spriteBatch.begin();
        arena.render(spriteBatch);  // all spriteBatch rendering should occur between .begin() and .end()
        spriteBatch.end();

        hud.setChatActive(chatInputController.isActive());
        hud.setChatDraft(chatInputController.getDraftText());
        hud.render(currentGameState); // render the HUD last to ensure it appears on top of all other content
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        arena.resize(width, height);
        hud.resize(width, height);
    }

    private boolean handleOverlayInput() {
        boolean overlayWasVisible = hud.isOverlayVisible();

        if (chatInputController.isActive()) {
            hud.handleOverlayPointerUp();
            return false;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            hud.handleEscapePressed();
            syncPauseStateIfNeeded(overlayWasVisible);
        }

        if (!hud.isOverlayVisible()) {
            hud.handleOverlayPointerUp();
            return false;
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            Hud.OverlayAction action = hud.handleOverlayClick(Gdx.input.getX(), Gdx.input.getY());
            switch (action) {
                case RESUME -> hud.closeOverlay();
                case OPEN_SETTINGS -> hud.openSettingsOverlay();
                case EXIT_TO_MENU -> {
                    ServerConnection.getInstance().disconnect();
                    game.setScreen(new TitleScreen(game));
                    return true;
                }
                case NONE -> {
                    syncPauseStateIfNeeded(overlayWasVisible);
                    return false;
                }
            }

            syncPauseStateIfNeeded(overlayWasVisible);
            return false;
        }

        if (Gdx.input.isButtonPressed(Input.Buttons.LEFT)) {
            hud.handleOverlayDrag(Gdx.input.getX(), Gdx.input.getY());
            return false;
        }

        hud.handleOverlayPointerUp();
        return false;
    }

    private void syncPauseStateIfNeeded(boolean overlayWasVisible) {
        boolean overlayIsVisible = hud.isOverlayVisible();
        if (overlayWasVisible == overlayIsVisible) {
            return;
        }

        GamePauseMessage pauseMessage = new GamePauseMessage();
        pauseMessage.setPaused(overlayIsVisible);
        ServerConnection.getInstance().getClient().sendTCP(pauseMessage);
    }

    @Override
    public void dispose() {
        hud.dispose();
        spriteBatch.dispose();
        super.dispose();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(new InputMultiplexer(chatInputController));
        super.show();
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() != null) {
            Gdx.input.setInputProcessor(null);
        }
        super.hide();
    }
}
