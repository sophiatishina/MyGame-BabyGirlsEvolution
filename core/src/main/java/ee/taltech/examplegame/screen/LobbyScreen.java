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
import ee.taltech.examplegame.Main;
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
    // SHOP
    private Texture vodka;
    private Texture vitamins;
    private Texture arrowRight;
    private int shopPage = 0;
    private final int itemsPerPage = 2;
    private Texture[] shopItems;
    private String[] shopItemNames;
    private Texture inventar;
    private Texture buyBtn;
    private Main.ItemType[] shopItemTypes;
    private boolean alreadyJoined = false;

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
        vodka = new Texture("button/vodka.png");
        inventar = new Texture("button/inventar.png");
        vitamins = new Texture("button/vitamins.png");
        arrowRight = new Texture("button/arrowRight.png");
        buyBtn = new Texture("button/buy.png");
        shopItemTypes = new Main.ItemType[] {
                Main.ItemType.VODKA,
                Main.ItemType.KNIFE,
                Main.ItemType.GUN,
                Main.ItemType.VITAMINS
        };
        shopItems = new Texture[] {
                vodka,
                knife,
                gun,
                vitamins
        };

        shopItemNames = new String[] {
                "Vodka: restores courage",
                "Knife: fast attack, high bleed damage",
                "Gun: medium damage, long range",
                "Vitamins: small health boost"
        };

        stage = new Stage(new ScreenViewport());

        TextureRegionDrawable drawable = new TextureRegionDrawable(new TextureRegion(withBotsBtn));
        withBotsActor = new ImageButton(drawable);

        TextureRegionDrawable multiplyDrawable = new TextureRegionDrawable(new TextureRegion(multiplyBtn));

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
                if (alreadyJoined)
                    return;
                alreadyJoined = true;
                event.stop();

                System.out.println("CLIENT: Bots button clicked");

                ServerConnection.getInstance().connect();
                ServerConnection.getInstance().getClient().sendTCP(new GameJoinMessage(true));

                // Пока не трогаем экран, чтобы проверить join без лишнего шума
                game.setScreen(new GameScreen(game));
            }
        });

        multiplyActor.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (alreadyJoined)
                    return;
                alreadyJoined = true;
                event.stop();

                System.out.println("CLIENT: MULTI button clicked");

                ServerConnection.getInstance().connect();
                ServerConnection.getInstance().getClient().sendTCP(new GameJoinMessage(false));

                // Пока не трогаем экран, чтобы проверить join без лишнего шума
                game.setScreen(new GameScreen(game));
            }
        });

        stage.addActor(withBotsActor);
        stage.addActor(multiplyActor);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        super.show();
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        time += delta;

        float playerWidth = 800;
        float playerHeight = 550;

        float x = Gdx.graphics.getWidth() / 2f - playerWidth / 2f;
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

        float pulse = (float) Math.sin(time * 3) * 10;
        batch.setColor(1f, 0f, 1f, 0.25f);

        for (int i = 0; i < 4; i++) {
            float glowSize = 20 + i * 15 + pulse;

            batch.draw(player,
                    x - glowSize / 2, y - glowSize / 2,
                    playerWidth + glowSize,
                    playerHeight + glowSize);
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
        batch.draw(line, 0, lineY, Gdx.graphics.getWidth(),
                lineHeight);
        if (showShop) {
            float w = 1350;
            float h = 600;

            float frameX = Gdx.graphics.getWidth() / 2f - w / 2f;
            float frameY = Gdx.graphics.getHeight() / 2f - h / 2f;

            batch.draw(shopFrame, frameX, frameY, w, h);

            cancelX = frameX + w - cancelWidth - cancelOffsetX;
            cancelY = frameY + h - cancelHeight - cancelOffsetY;

            batch.draw(cancelBtn, cancelX, cancelY, cancelWidth, cancelHeight);

            float itemWidth = 280;
            float itemHeight = 340;

            float startX = frameX + 310;
            float startY = frameY + h - itemHeight - 90;

            float spacing = 200;

            int startIndex = shopPage * itemsPerPage;

            for (int i = 0; i < itemsPerPage; i++) {
                int itemIndex = startIndex + i;
                if (itemIndex >= shopItems.length)
                    break;

                float itemX = startX + i * (itemWidth + spacing);
                batch.draw(shopItems[itemIndex], itemX, startY, itemWidth, itemHeight);
                float buyW = 150;
                float buyH = 80;
                float buyX = itemX + 60;
                float buyY = startY + itemHeight - buyH - 350;
                batch.draw(buyBtn, buyX, buyY, buyW, buyH);
            }

            float arrowW = 300;
            float arrowH = 300;

            float arrowX = frameX + w - arrowW - 30;
            float arrowY = frameY + h / 2f - arrowH / 2f;

            batch.draw(arrowRight, arrowX, arrowY, arrowW, arrowH);

            float mouseX = Gdx.input.getX();
            float mouseY = Gdx.graphics.getHeight() - Gdx.input.getY();

            hoveredItem = "";

            for (int i = 0; i < itemsPerPage; i++) {
                int itemIndex = startIndex + i;
                if (itemIndex >= shopItems.length)
                    break;

                float itemX = startX + i * (itemWidth + spacing);

                if (mouseX >= itemX && mouseX <= itemX + itemWidth &&
                        mouseY >= startY && mouseY <= startY + itemHeight) {

                    hoveredItem = shopItemNames[itemIndex];
                }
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

            if (showShop) {
                float w = 1350;
                float h = 600;
                float frameX = Gdx.graphics.getWidth() / 2f - w / 2f;
                float frameY = Gdx.graphics.getHeight() / 2f - h / 2f;
                float itemWidth = 280;
                float itemHeight = 340;
                float startX = frameX + 310;
                float startY = frameY + h - itemHeight - 90;
                float spacing = 200;
                int startIndex = shopPage * itemsPerPage;

                for (int i = 0; i < itemsPerPage; i++) {
                    int itemIndex = startIndex + i;
                    if (itemIndex >= shopItems.length)
                        break;
                    float itemX = startX + i * (itemWidth + spacing);

                    float buyW = 150;
                    float buyH = 80;
                    float buyX = itemX + 60;
                    float buyY = startY + itemHeight - buyH - 350;

                    if (touchX >= buyX && touchX <= buyX + buyW &&
                            touchY >= buyY && touchY <= buyY + buyH) {

                        Main mainGame = (Main) game;
                        if (mainGame.inventory.size() < Main.MAX_INVENTORY_SIZE) {
                            mainGame.inventory.add(shopItemTypes[itemIndex]);
                            System.out.println("Added: " + shopItemNames[itemIndex]);
                        }
                    }
                }

                float arrowW = 300;
                float arrowH = 300;
                float arrowX = frameX + w - arrowW - 30;
                float arrowY = frameY + h / 2f - arrowH / 2f;

                if (touchX >= arrowX && touchX <= arrowX + arrowW &&
                        touchY >= arrowY && touchY <= arrowY + arrowH) {

                    int maxPage = (shopItems.length - 1) / itemsPerPage;

                    shopPage++;
                    if (shopPage > maxPage) {
                        shopPage = 0;
                    }
                }
            }
        }

        if (showFrame) {
            float w = 1200;
            float h = 700;
            float gap = 40;

            float frameX = Gdx.graphics.getWidth() / 2f - w / 2f;
            float frameY = Gdx.graphics.getHeight() / 2f - h / 2f;

            batch.draw(frame, frameX, frameY, w, h);

            float btnW = 400;
            float btnH = 300;

            float btnInsideX = frameX + 220;
            float btnInsideY = frameY + h / 2f - btnH / 2f;

            batch.draw(withBotsBtn, btnInsideX, btnInsideY, btnW, btnH);

            withBotsActor.setVisible(true);
            withBotsActor.setSize(btnW, btnH);
            withBotsActor.setPosition(btnInsideX, btnInsideY);

            // multiply

            float multiplyX = btnInsideX + btnW + 20;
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
        // inventar
        Main mainGame = (Main) game;
        float invWidth = 220;
        float invHeight = 70;
        float invX = Gdx.graphics.getWidth() / 2f - invWidth / 2f;
        float invY = 0;
        batch.draw(inventar, invX, invY, invWidth, invHeight);
        float slotSize = 40;
        float slotStartX = invX + 10;
        float slotY = invY + 10;
        float slotSpacing = 55;
        for (int i = 0; i < mainGame.inventory.size(); i++) {
            Texture itemTexture = getTextureForItem(mainGame.inventory.get(i));
            float slotX = slotStartX + i * slotSpacing;
            batch.draw(itemTexture, slotX, slotY, slotSize, slotSize);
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
        vodka.dispose();
        vitamins.dispose();
        arrowRight.dispose();
        inventar.dispose();
        buyBtn.dispose();
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
        super.hide();
    }

    private Texture getTextureForItem(Main.ItemType itemType) {
        return switch (itemType) {
            case VODKA -> vodka;
            case KNIFE -> knife;
            case GUN -> gun;
            case VITAMINS -> vitamins;
        };
    }
}
