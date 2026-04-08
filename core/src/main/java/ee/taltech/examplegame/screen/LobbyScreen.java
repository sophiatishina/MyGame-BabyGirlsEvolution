package ee.taltech.examplegame.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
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
    Texture shopBtn;
    Texture shopFrame;
    Texture line;
    Texture cancelBtn;
    Texture knife;
    Texture gun;
    String hoveredItem = "";
    BitmapFont font = new BitmapFont();
    private Texture multiplyBtn;

    boolean showShop = false;

    boolean showFrame = false;

    private Stage stage;
    private ImageButton withBotsActor;
    private ImageButton multiplyActor;

    public LobbyScreen(Game game) {
        this.game = game;

        batch = new SpriteBatch();
        background = new Texture("sprites/sexLobby.jpg");
        player = new Texture("sprites/girl.png");
        playBtn = new Texture("button/play.png");
        frame = new Texture("button/ramka.png");
        withBotsBtn = new Texture("button/withbots.png");
        shopBtn = new Texture("sprites/shop.png");
        shopFrame = new Texture("sprites/ramkashop.png");
        line = new Texture("sprites/line.png");
        cancelBtn = new Texture("sprites/cancel.png");
        knife = new Texture("button/knife.png");
        gun = new Texture("button/gun.png");
        multiplyBtn = new Texture("button/multiply.png");

        stage = new Stage(new ScreenViewport());
        Gdx.input.setInputProcessor(stage);

        TextureRegionDrawable drawable =
                new TextureRegionDrawable(new TextureRegion(withBotsBtn));
        withBotsActor = new ImageButton(drawable);

        TextureRegionDrawable multiplyDrawable =
            new TextureRegionDrawable(new TextureRegion(multiplyBtn));

        multiplyActor = new ImageButton(multiplyDrawable);

        withBotsActor.setTransform(true);
        withBotsActor.setVisible(false);
        multiplyActor.setTransform(true);
        multiplyActor.setVisible(false);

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
        multiplyActor.addListener(hoverListener);
        withBotsActor.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                ServerConnection.getInstance().connect();
                ServerConnection.getInstance().getClient().sendTCP(new GameJoinMessage());
                game.setScreen(new GameScreen(game));
            }
        });

        stage.addActor(withBotsActor);
        stage.addActor(multiplyActor);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        time += delta;

        float playerWidth = 800;
        float playerHeight = 550;

        float x = Gdx.graphics.getWidth()/2f - playerWidth/2f;
        float y = 40;
        float cancelWidth = 80;
        float cancelHeight = 60;
        float cancelX = 0;
        float cancelY = 0;
        float cancelOffsetX = 70;
        float cancelOffsetY = 50;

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
        // SHOP
        float shopWidth = 130;
        float shopHeight = 60;
        float shopX = Gdx.graphics.getWidth() - shopWidth - 280;
        float shopY = Gdx.graphics.getHeight() - shopHeight - 40;

        batch.draw(shopBtn, shopX, shopY, shopWidth, shopHeight);
        float lineHeight = 200;
        
        float lineY = shopY - 110;
        batch.draw(line,0, lineY, Gdx.graphics.getWidth(),
            lineHeight
        );
        if (showShop) {
            float w = 1350;
            float h = 600;

            float frameX = Gdx.graphics.getWidth()/2f - w/2f;
            float frameY = Gdx.graphics.getHeight()/2f - h/2f;

            batch.draw(shopFrame, frameX, frameY, w, h);
            cancelX = frameX + w - cancelWidth - cancelOffsetX;
            cancelY = frameY + h - cancelHeight - cancelOffsetY;

            batch.draw(cancelBtn, cancelX, cancelY, cancelWidth, cancelHeight);
            // gun knife
            float itemWidth = 550;
            float itemHeight = 500;

            float startX = frameX + 140;
            float startY = frameY + h - itemHeight + 20;

            float spacing = 0;
            batch.draw(knife, startX, startY, itemWidth, itemHeight);
            batch.draw(gun, startX + itemWidth + spacing, startY, itemWidth, itemHeight);

            float mouseX = Gdx.input.getX();
            float mouseY = Gdx.graphics.getHeight() - Gdx.input.getY();
            hoveredItem = "";
            // knife
            if (mouseX >= startX && mouseX <= startX + itemWidth &&
                mouseY >= startY && mouseY <= startY + itemHeight) {

                hoveredItem = "Knife: fast attack, high bleed damage";
            }

            // gun
            float gunX = startX + itemWidth + spacing;
            if (mouseX >= gunX && mouseX <= gunX + itemWidth &&
                mouseY >= startY && mouseY <= startY + itemHeight) {

                hoveredItem = "Gun: medium damage, long range";
            }
        }
        
        if (Gdx.input.justTouched()) {
            float touchX = Gdx.input.getX();
            float touchY = Gdx.graphics.getHeight() - Gdx.input.getY();

            if (touchX >= btnX && touchX <= btnX + btnWidth &&
                touchY >= btnY && touchY <= btnY + btnHeight) {

                showFrame = true;
            }
            if (touchX >= shopX && touchX <= shopX + shopWidth &&
                touchY >= shopY && touchY <= shopY + shopHeight) {
                    showShop = true;
            }
            if (showShop &&
                touchX >= cancelX && touchX <= cancelX + cancelWidth &&
                touchY >= cancelY && touchY <= cancelY + cancelHeight) {
                    showShop = false;
            }
        }

        if (showFrame) {
            float w = 1200;
            float h = 700;

            float frameX = Gdx.graphics.getWidth()/2f - w/2f;
            float frameY = Gdx.graphics.getHeight()/2f - h/2f;

            batch.draw(frame, frameX, frameY, w, h);

            float btnW = 400;
            float btnH = 300;

            float btnInsideX = frameX + 220;
            float btnInsideY = frameY + h/2f - btnH/2f;

            batch.draw(withBotsBtn, btnInsideX, btnInsideY, btnW, btnH);

            withBotsActor.setVisible(true);
            withBotsActor.setSize(btnW, btnH);
            withBotsActor.setPosition(btnInsideX, btnInsideY);

            // multiply

            float multiplyX = btnInsideX + btnW - 20;
            float multiplyY = btnInsideY;

            batch.draw(multiplyBtn, multiplyX, multiplyY, btnW, btnH);

            multiplyActor.setVisible(true);
            multiplyActor.setSize(btnW, btnH);
            multiplyActor.setPosition(multiplyX, multiplyY);
        } else {
            withBotsActor.setVisible(false);
            multiplyActor.setVisible(false);
        }
        batch.draw(line, 0, lineY, Gdx.graphics.getWidth(), lineHeight);
        if (!hoveredItem.isEmpty()) {
            font.draw(batch, hoveredItem, 50, 50);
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
        shopBtn.dispose();
        shopFrame.dispose();
        line.dispose();
        cancelBtn.dispose();
    }
}