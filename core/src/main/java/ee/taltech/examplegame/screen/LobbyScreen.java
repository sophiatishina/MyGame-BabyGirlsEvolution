package ee.taltech.examplegame.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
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
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.Main;
import ee.taltech.examplegame.network.ServerConnection;
import ee.taltech.examplegame.screen.overlay.InfoOverlay;
import ee.taltech.examplegame.screen.overlay.SettingsOverlay;
import message.GameJoinMessage;

import static ee.taltech.examplegame.util.Sprites.escapeWindowTexture;
import static ee.taltech.examplegame.util.Sprites.pauseExitToMenuButtonTexture;
import static ee.taltech.examplegame.util.Sprites.pauseResumeButtonTexture;
import static ee.taltech.examplegame.util.Sprites.pauseSettingsButtonTexture;
import static ee.taltech.examplegame.util.Sprites.uiPixelTexture;

public class LobbyScreen extends ScreenAdapter {
    private enum OverlayState {
        HIDDEN,
        PAUSE,
        SETTINGS
    }

    private static final float INVENTORY_BAR_WIDTH = 220f;
    private static final float INVENTORY_BAR_HEIGHT = 70f;
    private static final float INVENTORY_BOTTOM_MARGIN = 28f;
    private static final float INVENTORY_SLOT_SOURCE_Y = 102f;
    private static final float INVENTORY_SLOT_SOURCE_HEIGHT = 310f;
    private static final float INVENTORY_ITEM_INSET = 2f;
    private static final float[] INVENTORY_SLOT_SOURCE_X = {118f, 502f, 886f, 1272f};
    private static final float[] INVENTORY_SLOT_SOURCE_WIDTH = {291f, 293f, 301f, 305f};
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
    private final Rectangle inventorySlotBounds = new Rectangle();
    private final Rectangle overlayWindowBounds = new Rectangle();
    private final Rectangle resumeButtonBaseBounds = new Rectangle();
    private final Rectangle settingsButtonBaseBounds = new Rectangle();
    private final Rectangle exitButtonBaseBounds = new Rectangle();
    private final Rectangle resumeButtonBounds = new Rectangle();
    private final Rectangle settingsButtonBounds = new Rectangle();
    private final Rectangle exitButtonBounds = new Rectangle();
    private final Vector2 inputPoint = new Vector2();
    private final SettingsOverlay settingsOverlay = new SettingsOverlay();
    private final InfoOverlay infoOverlay = new InfoOverlay();
    private OverlayState overlayState = OverlayState.HIDDEN;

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

        //withBotsActor.addListener(hoverListener);
        //multiplyActor.addListener(hoverListener);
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
        boolean infoOverlayBlocking = handleInfoOverlayInput();
        if (!infoOverlayBlocking && handlePauseOverlayInput()) {
            return;
        }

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
        float btnHeight = 150;
        float btnX = Gdx.graphics.getWidth() - btnWidth - 30;
        float btnY = 0;

        batch.draw(playBtn, btnX, btnY, btnWidth, btnHeight);
        // SHOP
        float shopWidth = 150;
        float shopHeight = 80;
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

        if (!infoOverlayBlocking && overlayState == OverlayState.HIDDEN && Gdx.input.justTouched()) {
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
            float w = 1400;
            float h = 400;
            float gap = 40;

            float frameX = Gdx.graphics.getWidth() / 2f - w / 2f;
            float frameY = Gdx.graphics.getHeight() / 2f - h / 2f;

            batch.draw(frame, frameX, frameY, w, h);

            float btnW = 400;
            float btnH = 300;

            float btnInsideX = frameX + 310;
            float btnInsideY = frameY + h / 2f - btnH / 2f + 10;

            //batch.draw(withBotsBtn, btnInsideX, btnInsideY, btnW, btnH);

            withBotsActor.setVisible(true);
            withBotsActor.setSize(btnW, btnH);
            withBotsActor.setPosition(btnInsideX, btnInsideY);

            // multiply

            float multiplyX = btnInsideX + btnW + 20;
            float multiplyY = btnInsideY;

            //batch.draw(multiplyBtn, multiplyX, multiplyY, btnW, btnH);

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
        float invX = Gdx.graphics.getWidth() / 2f - INVENTORY_BAR_WIDTH / 2f;
        float invY = INVENTORY_BOTTOM_MARGIN;
        batch.draw(inventar, invX, invY, INVENTORY_BAR_WIDTH, INVENTORY_BAR_HEIGHT);
        int visibleItemCount = Math.min(mainGame.inventory.size(), INVENTORY_SLOT_SOURCE_X.length);
        for (int i = 0; i < visibleItemCount; i++) {
            Texture itemTexture = getTextureForItem(mainGame.inventory.get(i));
            Rectangle slotBounds = getInventorySlotBounds(i, invX, invY, inventar, inventorySlotBounds);
            drawTextureContained(
                    batch,
                    itemTexture,
                    slotBounds.x + INVENTORY_ITEM_INSET,
                    slotBounds.y + INVENTORY_ITEM_INSET,
                    slotBounds.width - INVENTORY_ITEM_INSET * 2f,
                    slotBounds.height - INVENTORY_ITEM_INSET * 2f);
        }
        batch.end();

        stage.act(delta);
        stage.draw();

        if (overlayState != OverlayState.HIDDEN) {
            renderBackdrop();
            renderOverlayWindow();
        }

        infoOverlay.render(batch, stage.getViewport());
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
        settingsOverlay.dispose();
        infoOverlay.dispose();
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

    private Rectangle getInventorySlotBounds(int slotIndex, float barX, float barY, Texture barTexture, Rectangle target) {
        float scaleX = INVENTORY_BAR_WIDTH / barTexture.getWidth();
        float scaleY = INVENTORY_BAR_HEIGHT / barTexture.getHeight();
        target.set(
                barX + INVENTORY_SLOT_SOURCE_X[slotIndex] * scaleX,
                barY + INVENTORY_SLOT_SOURCE_Y * scaleY,
                INVENTORY_SLOT_SOURCE_WIDTH[slotIndex] * scaleX,
                INVENTORY_SLOT_SOURCE_HEIGHT * scaleY
        );
        return target;
    }

    private void drawTextureContained(SpriteBatch spriteBatch, Texture texture, float x, float y, float boxWidth, float boxHeight) {
        float sourceWidth = texture.getWidth();
        float sourceHeight = texture.getHeight();
        if (sourceWidth <= 0f || sourceHeight <= 0f || boxWidth <= 0f || boxHeight <= 0f) {
            return;
        }

        float scale = Math.min(boxWidth / sourceWidth, boxHeight / sourceHeight);
        float drawWidth = sourceWidth * scale;
        float drawHeight = sourceHeight * scale;
        float drawX = x + (boxWidth - drawWidth) * 0.5f;
        float drawY = y + (boxHeight - drawHeight) * 0.5f;
        spriteBatch.draw(texture, drawX, drawY, drawWidth, drawHeight);
    }

    private boolean handlePauseOverlayInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            overlayState = switch (overlayState) {
                case HIDDEN -> OverlayState.PAUSE;
                case PAUSE -> OverlayState.HIDDEN;
                case SETTINGS -> OverlayState.PAUSE;
            };
            settingsOverlay.handlePointerUp();
            updateStageTouchables();
        }

        if (overlayState == OverlayState.HIDDEN) {
            settingsOverlay.handlePointerUp();
            return false;
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            if (overlayState == OverlayState.SETTINGS) {
                SettingsOverlay.Action action = settingsOverlay.handlePointerDown(
                        Gdx.input.getX(),
                        Gdx.input.getY(),
                        stage.getViewport());
                if (action == SettingsOverlay.Action.BACK) {
                    overlayState = OverlayState.PAUSE;
                    updateStageTouchables();
                }
                return false;
            }

            inputPoint.set(Gdx.input.getX(), Gdx.input.getY());
            stage.getViewport().unproject(inputPoint);
            updatePauseButtonBounds();

            if (resumeButtonBounds.contains(inputPoint)) {
                overlayState = OverlayState.HIDDEN;
                settingsOverlay.handlePointerUp();
                updateStageTouchables();
                return false;
            }
            if (settingsButtonBounds.contains(inputPoint)) {
                overlayState = OverlayState.SETTINGS;
                updateStageTouchables();
                return false;
            }
            if (exitButtonBounds.contains(inputPoint)) {
                settingsOverlay.handlePointerUp();
                game.setScreen(new TitleScreen(game));
                return true;
            }
            return false;
        }

        if (Gdx.input.isButtonPressed(Input.Buttons.LEFT)) {
            if (overlayState == OverlayState.SETTINGS) {
                settingsOverlay.handlePointerDragged(Gdx.input.getX(), Gdx.input.getY(), stage.getViewport());
            }
            return false;
        }

        settingsOverlay.handlePointerUp();
        return false;
    }

    private void renderBackdrop() {
        Viewport viewport = stage.getViewport();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.setColor(0f, 0f, 0f, OVERLAY_BACKDROP_ALPHA);
        batch.draw(uiPixelTexture, 0, 0, viewport.getWorldWidth(), viewport.getWorldHeight());
        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void renderOverlayWindow() {
        if (overlayState == OverlayState.SETTINGS) {
            settingsOverlay.render(batch, stage.getViewport());
            return;
        }

        Rectangle windowBounds = getOverlayWindowBounds();
        updatePauseButtonBounds();

        batch.setProjectionMatrix(stage.getViewport().getCamera().combined);
        batch.begin();
        batch.draw(escapeWindowTexture, windowBounds.x, windowBounds.y, windowBounds.width, windowBounds.height);
        batch.setColor(0.98f, 0.18f, 0.78f, OVERLAY_WINDOW_FILL_ALPHA);
        batch.draw(
                uiPixelTexture,
                windowBounds.x + windowBounds.width * 0.045f,
                windowBounds.y + windowBounds.height * 0.055f,
                windowBounds.width * 0.91f,
                windowBounds.height * 0.89f
        );
        batch.setColor(Color.WHITE);
        drawOverlayButton(pauseResumeButtonTexture, resumeButtonBounds);
        drawOverlayButton(pauseSettingsButtonTexture, settingsButtonBounds);
        drawOverlayButton(pauseExitToMenuButtonTexture, exitButtonBounds);
        batch.end();
    }

    private void drawOverlayButton(Texture texture, Rectangle bounds) {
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
                bounds.height - fillInsetY * 2f
        );
        batch.setColor(Color.WHITE);
        batch.draw(texture, bounds.x, bounds.y, bounds.width, bounds.height);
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

    private void updatePauseButtonBounds() {
        Rectangle windowBounds = getOverlayWindowBounds();
        float buttonWidth = windowBounds.width * PAUSE_BUTTON_WIDTH_RATIO;
        float resumeHeight = buttonWidth * pauseResumeButtonTexture.getHeight() / pauseResumeButtonTexture.getWidth();
        float settingsHeight = buttonWidth * pauseSettingsButtonTexture.getHeight() / pauseSettingsButtonTexture.getWidth();
        float exitHeight = buttonWidth * pauseExitToMenuButtonTexture.getHeight() / pauseExitToMenuButtonTexture.getWidth();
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

    private void updateStageTouchables() {
        Touchable touchable = overlayState == OverlayState.HIDDEN && !infoOverlay.isVisible()
            ? Touchable.enabled
            : Touchable.disabled;
        withBotsActor.setTouchable(touchable);
        multiplyActor.setTouchable(touchable);
    }

    private boolean handleInfoOverlayInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) && infoOverlay.handleEscapePressed()) {
            updateStageTouchables();
            return true;
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)
            && infoOverlay.handlePointerDown(Gdx.input.getX(), Gdx.input.getY(), stage.getViewport())) {
            updateStageTouchables();
            return true;
        }

        return infoOverlay.isVisible();
    }

    private enum OverlayAction {
        NONE,
        RESUME,
        OPEN_SETTINGS,
        EXIT_TO_MENU
    }
}
