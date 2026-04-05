package ee.taltech.examplegame.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import ee.taltech.examplegame.network.ServerConnection;
import message.GameJoinMessage;

public class LobbyScreen extends ScreenAdapter {

    private final Game game;

    private SpriteBatch batch;
    private Texture background;
    private Texture player;
    private float time = 0;
    Texture playBtn;
    Texture frame;
    Texture withBotsBtn;

    boolean showFrame = false;

    private Stage stage;
    private ImageButton withBotsActor;

    public LobbyScreen(Game game) {
        this.game = game;

        batch = new SpriteBatch();
        background = new Texture("sprites/sexLobby.jpg");
        player = new Texture("sprites/girl.png");
        playBtn = new Texture("button/play.png");
        frame = new Texture("button/ramka.png");
        withBotsBtn = new Texture("button/withbots.png");

        stage = new Stage(new ScreenViewport());
        Gdx.input.setInputProcessor(stage);

        TextureRegionDrawable drawable =
                new TextureRegionDrawable(new TextureRegion(withBotsBtn));
        withBotsActor = new ImageButton(drawable);

        withBotsActor.setTransform(true);

        // ❗ СКРЫТА ПО УМОЛЧАНИЮ
        withBotsActor.setVisible(false);

        // hover как в Title
        final float hoverScale = 1.08f;
        final float hoverTime = 0.09f;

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

        withBotsActor.addListener(hoverListener);

        // 💣 ЛОГИКА КАК В TITLE
        withBotsActor.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                ServerConnection.getInstance().connect();
                ServerConnection.getInstance().getClient().sendTCP(new GameJoinMessage());
                game.setScreen(new GameScreen(game));
            }
        });

        stage.addActor(withBotsActor);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        time += delta;

        float playerWidth = 800;
        float playerHeight = 550;

        float x = Gdx.graphics.getWidth()/2f - playerWidth/2f;
        float y = 40;

        batch.begin();

        batch.draw(background, 0, 0,
                Gdx.graphics.getWidth(),
                Gdx.graphics.getHeight());

        float pulse = (float)Math.sin(time * 3) * 10;
        batch.setColor(1f, 0f, 1f, 0.25f);

        for (int i = 0; i < 4; i++) {
            float glowSize = 20 + i * 15 + pulse;

            batch.draw(player,
                    x - glowSize/2,y - glowSize/2,
                    playerWidth + glowSize,
                    playerHeight + glowSize
            );
        }

        batch.setColor(1f, 1f, 1f, 1f);
        batch.draw(player, x, y, playerWidth, playerHeight);

        float btnWidth = 300;
        float btnHeight = 200;
        float btnX = Gdx.graphics.getWidth() - btnWidth - 30;
        float btnY = 0;

        batch.draw(playBtn, btnX, btnY, btnWidth, btnHeight);

        // 👉 клик по PLAY
        if (Gdx.input.justTouched()) {
            float touchX = Gdx.input.getX();
            float touchY = Gdx.graphics.getHeight() - Gdx.input.getY();

            if (touchX >= btnX && touchX <= btnX + btnWidth &&
                touchY >= btnY && touchY <= btnY + btnHeight) {

                showFrame = true;
            }
        }

        if (showFrame) {
            float w = 800;
            float h = 400;

            float frameX = Gdx.graphics.getWidth()/2f - w/2f;
            float frameY = Gdx.graphics.getHeight()/2f - h/2f;

            batch.draw(frame, frameX, frameY, w, h);

            float btnW = 400;
            float btnH = 300;

            float btnInsideX = frameX + 110;
            float btnInsideY = frameY + h/2f - btnH/2f;

            batch.draw(withBotsBtn, btnInsideX, btnInsideY, btnW, btnH);

            // 👉 теперь показываем кнопку
            withBotsActor.setVisible(true);
            withBotsActor.setSize(btnW, btnH);
            withBotsActor.setPosition(btnInsideX, btnInsideY);
        }

        batch.end();

        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void dispose() {
        batch.dispose();
        background.dispose();
        player.dispose();
        playBtn.dispose();
        frame.dispose();
        withBotsBtn.dispose();
        stage.dispose();
    }
}