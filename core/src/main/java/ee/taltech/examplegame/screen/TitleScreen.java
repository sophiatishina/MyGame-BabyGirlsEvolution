package ee.taltech.examplegame.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.Main;
import ee.taltech.examplegame.network.ServerConnection;
import ee.taltech.examplegame.screen.overlay.SettingsOverlay;
import ee.taltech.examplegame.util.AudioManager;
import message.GameJoinMessage;

import static ee.taltech.examplegame.util.Sprites.uiPixelTexture;

/**
 * TitleScreen represents the main menu of the game, where players can choose to start the game or exit.
 * It listens for user input and directs user to different screens, for example TitleScreen -> LobbyScreen.
 */
public class TitleScreen extends ScreenAdapter {
    private static final float BUTTON_WIDTH_RATIO = 0.20f;
    private static final float BUTTON_GAP_RATIO = 0.014f;
    private static final float BUTTON_START_Y_RATIO = 0.30f;
    private static final float BUTTON_HOVER_SCALE = 1.05f;
    private static final float BUTTON_HOVER_TIME = 0.09f;
    private static final float OVERLAY_BACKDROP_ALPHA = 0.55f;

    private final Game game; // Reference to the game instance
    private final Stage stage;
    private final ScreenViewport viewport;
    private final Texture titleImage;
    private final Texture startButtonTexture;
    private final Texture settingsButtonTexture;
    private final Texture exitButtonTexture;
    private final ImageButton startBtn;
    private final ImageButton settingsBtn;
    private final ImageButton exitBtn;
    private SettingsOverlay settingsOverlay;

    private boolean settingsOverlayVisible;

    public TitleScreen(Game game) {
        this.game = game; // Store the game instance
        viewport = new ScreenViewport();
        stage = new Stage(viewport);

        titleImage = new Texture(Gdx.files.internal("sprites/MainMenuLogo.png"));
        startButtonTexture = new Texture(Gdx.files.internal("button/title_start_button.png"));
        settingsButtonTexture = new Texture(Gdx.files.internal("button/title_settings_button.png"));
        exitButtonTexture = new Texture(Gdx.files.internal("button/title_exit_button.png"));

        InputListener hoverListener = createHoverListener();

        startBtn = createMenuButton(startButtonTexture, hoverListener, () -> {
            if (settingsOverlayVisible) {
                return;
            }
            //ServerConnection.getInstance().connect();
            //ServerConnection.getInstance().getClient().sendTCP(new GameJoinMessage());
            game.setScreen(new LobbyScreen(game));
        });
        settingsBtn = createMenuButton(settingsButtonTexture, hoverListener, () -> setSettingsOverlayVisible(true));
        exitBtn = createMenuButton(exitButtonTexture, hoverListener, () -> {
            if (settingsOverlayVisible) {
                return;
            }
            Gdx.app.exit();
        });

        stage.addActor(startBtn);
        stage.addActor(settingsBtn);
        stage.addActor(exitBtn);
        settingsOverlay = new SettingsOverlay(null);
        setSettingsOverlayVisible(false);
    }

    @Override
    public void show() {
        AudioManager.playMenuMusic();
        Gdx.input.setInputProcessor(stage);
        super.show();
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        if (settingsOverlayVisible && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            setSettingsOverlayVisible(false);
        }

        handleSettingsOverlayInput();

        ScreenUtils.clear(0f, 0f, 0f, 1f);

        var batch = stage.getBatch();
        batch.setProjectionMatrix(stage.getCamera().combined);
        batch.begin();
        batch.draw(titleImage, 0, 0, stage.getViewport().getWorldWidth(), stage.getViewport().getWorldHeight());
        batch.end();

        stage.act(delta);
        stage.draw();

        if (settingsOverlayVisible) {
            renderBackdrop();
            settingsOverlay.render((SpriteBatch) stage.getBatch(), stage.getViewport());
        }
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);

        stage.getViewport().update(width, height, true);

        float worldWidth = stage.getViewport().getWorldWidth();
        float worldHeight = stage.getViewport().getWorldHeight();
        float buttonWidth = worldWidth * BUTTON_WIDTH_RATIO;
        float buttonHeight = buttonWidth * startButtonTexture.getHeight() / startButtonTexture.getWidth();
        float buttonX = (worldWidth - buttonWidth) * 0.5f;
        float gap = worldHeight * BUTTON_GAP_RATIO;
        float startY = worldHeight * BUTTON_START_Y_RATIO;
        float settingsY = startY - buttonHeight - gap;
        float exitY = settingsY - buttonHeight - gap;

        layoutButton(startBtn, buttonX, startY, buttonWidth, buttonHeight);
        layoutButton(settingsBtn, buttonX, settingsY, buttonWidth, buttonHeight);
        layoutButton(exitBtn, buttonX, exitY, buttonWidth, buttonHeight);
    }

    @Override
    public void dispose() {
        stage.dispose();
        titleImage.dispose();
        startButtonTexture.dispose();
        settingsButtonTexture.dispose();
        exitButtonTexture.dispose();
        settingsOverlay.dispose();
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
        // Clear the inventory when transitioning to the title screen
        if (game instanceof Main) {
            ((Main) game).inventory.clear();
        }
        super.hide();
    }

    private ImageButton createMenuButton(Texture texture, InputListener hoverListener, Runnable action) {
        ImageButton button = new ImageButton(new TextureRegionDrawable(new TextureRegion(texture)));
        button.setTransform(true);
        button.addListener(hoverListener);
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                AudioManager.playButton();
                action.run();
            }
        });
        return button;
    }

    private InputListener createHoverListener() {
        return new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                Actor actor = event.getListenerActor();
                actor.clearActions();
                actor.addAction(Actions.scaleTo(BUTTON_HOVER_SCALE, BUTTON_HOVER_SCALE, BUTTON_HOVER_TIME));
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                Actor actor = event.getListenerActor();
                actor.clearActions();
                actor.addAction(Actions.scaleTo(1f, 1f, BUTTON_HOVER_TIME));
            }
        };
    }

    private void layoutButton(ImageButton button, float x, float y, float width, float height) {
        button.setSize(width, height);
        button.setOrigin(width * 0.5f, height * 0.5f);
        button.setPosition(x, y);
    }

    private void setSettingsOverlayVisible(boolean visible) {
        settingsOverlayVisible = visible;
        settingsOverlay.handlePointerUp();
        Touchable touchable = visible ? Touchable.disabled : Touchable.enabled;
        startBtn.setTouchable(touchable);
        settingsBtn.setTouchable(touchable);
        exitBtn.setTouchable(touchable);
    }

    private void renderBackdrop() {
        Viewport currentViewport = stage.getViewport();
        var batch = stage.getBatch();
        batch.setProjectionMatrix(currentViewport.getCamera().combined);
        batch.begin();
        batch.setColor(0f, 0f, 0f, OVERLAY_BACKDROP_ALPHA);
        batch.draw(uiPixelTexture, 0, 0, currentViewport.getWorldWidth(), currentViewport.getWorldHeight());
        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void handleSettingsOverlayInput() {
        if (!settingsOverlayVisible) {
            return;
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            SettingsOverlay.Action action = settingsOverlay.handlePointerDown(
                Gdx.input.getX(),
                Gdx.input.getY(),
                stage.getViewport()
            );
            if (action == SettingsOverlay.Action.BACK) {
                setSettingsOverlayVisible(false);
            }
            return;
        }

        if (Gdx.input.isButtonPressed(Input.Buttons.LEFT)) {
            settingsOverlay.handlePointerDragged(Gdx.input.getX(), Gdx.input.getY(), stage.getViewport());
            return;
        }

        settingsOverlay.handlePointerUp();
    }
}
