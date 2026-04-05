package ee.taltech.examplegame.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import ee.taltech.examplegame.network.ServerConnection;
import message.GameJoinMessage;

/**
 * TitleScreen represents the main menu of the game, where players can choose to start the game or exit.
 * It listens for user input and directs user to different screens, for example TitleScreen -> GameScreen.
 */
public class TitleScreen extends ScreenAdapter {
    private final Stage stage;
    private final ScreenViewport viewport;
    private final Texture titleImage;

    // button textures and actors
    private final Texture startTex;
    private final Texture exitTex;
    private ImageButton startBtn;
    private ImageButton exitBtn;

    public TitleScreen(Game game) {
        // viewport that matches window pixels and doesn't letterbox
        viewport = new ScreenViewport();
        stage = new Stage(viewport);

        // enable input for stage
        Gdx.input.setInputProcessor(stage);

        // load background image (expects assets/sprites/MainMenuLogo.png)
        titleImage = new Texture(Gdx.files.internal("sprites/MainMenuLogo.png"));

        // load button textures (expects assets/button/Start.png and assets/button/Exit.png)
        startTex = new Texture(Gdx.files.internal("button/Start.png"));
        exitTex = new Texture(Gdx.files.internal("button/Exit.png"));

        // create drawables and ImageButtons
        TextureRegionDrawable startDrawable = new TextureRegionDrawable(new TextureRegion(startTex));
        TextureRegionDrawable exitDrawable = new TextureRegionDrawable(new TextureRegion(exitTex));

        startBtn = new ImageButton(startDrawable);
        exitBtn = new ImageButton(exitDrawable);

        // allow transforms so scale works
        startBtn.setTransform(true);
        exitBtn.setTransform(true);

        // center origin for correct scaling
        startBtn.setOrigin(startBtn.getWidth() / 2f, startBtn.getHeight() / 2f);
        exitBtn.setOrigin(exitBtn.getWidth() / 2f, exitBtn.getHeight() / 2f);

        // hover animation parameters
        final float hoverScale = 1.08f;
        final float hoverTime = 0.09f;

        // hover listener: scale up on enter, scale back on exit
        InputListener hoverListener = new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                Actor a = event.getListenerActor();
                a.addAction(Actions.scaleTo(hoverScale, hoverScale, hoverTime));
                a.addAction(Actions.color(Color.WHITE, hoverTime));
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                Actor a = event.getListenerActor();
                a.addAction(Actions.scaleTo(1f, 1f, hoverTime));
                a.addAction(Actions.color(Color.WHITE, hoverTime));
            }
        };

        startBtn.addListener(hoverListener);
        exitBtn.addListener(hoverListener);

        // click actions
        startBtn.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                ServerConnection.getInstance().connect();
                ServerConnection.getInstance().getClient().sendTCP(new GameJoinMessage());
                game.setScreen(new LobbyScreen(game));
            }
        });

        exitBtn.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                Gdx.app.exit();
            }
        });

        // add to stage; sizing/positioning handled in resize()
        stage.addActor(startBtn);
        stage.addActor(exitBtn);
    }

    /**
     * Renders the TitleScreen, clearing it and drawing the buttons.
     *
     * @param delta time since last frame.
     */
    @Override
    public void render(float delta) {
        super.render(delta);

        // clear screen
        ScreenUtils.clear(0f, 0f, 0f, 1f);

        // draw background using viewport world size so UI and bg align
        var batch = stage.getBatch();
        batch.setProjectionMatrix(stage.getCamera().combined);
        batch.begin();
        batch.draw(titleImage, 0, 0, stage.getViewport().getWorldWidth(), stage.getViewport().getWorldHeight());
        batch.end();

        // update and draw UI
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);

        stage.getViewport().update(width, height, true);

        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();

        // size buttons as percentage of screen width (keeps them proportional)
        float btnWidth = worldW * 0.20f;
        float textureRatio = (float) startTex.getHeight() / startTex.getWidth();
        float btnHeight = btnWidth * textureRatio;

        startBtn.setSize(btnWidth, btnHeight);
        exitBtn.setSize(btnWidth, btnHeight);

        // reset origin after resizing
        startBtn.setOrigin(btnWidth / 2f, btnHeight / 2f);
        exitBtn.setOrigin(btnWidth / 2f, btnHeight / 2f);

        // center X
        float cx = worldW / 2f;

        // position buttons lower on the screen so they don't overlap central art
        float startY = worldH * 0.27f;
        float gap = worldH * 0.02f;
        float exitY = startY - btnHeight - gap;

        startBtn.setPosition(cx - btnWidth / 2f, startY);
        exitBtn.setPosition(cx - btnWidth / 2f, exitY);
    }

    @Override
    public void dispose() {
        stage.dispose();
        titleImage.dispose();
        startTex.dispose();
        exitTex.dispose();
    }
}
