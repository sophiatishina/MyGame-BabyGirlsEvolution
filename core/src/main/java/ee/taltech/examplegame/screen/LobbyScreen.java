package ee.taltech.examplegame.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.Main;
import ee.taltech.examplegame.network.ServerConnection;
import ee.taltech.examplegame.screen.overlay.InfoOverlay;
import ee.taltech.examplegame.screen.overlay.SettingsOverlay;
import ee.taltech.examplegame.util.AudioManager;
import message.GameJoinMessage;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton.ImageButtonStyle;
import static ee.taltech.examplegame.util.Font.getCinzelFont;

import static ee.taltech.examplegame.util.Sprites.escapeWindowTexture;
import static ee.taltech.examplegame.util.Sprites.pauseExitToMenuButtonTexture;
import static ee.taltech.examplegame.util.Sprites.pauseResumeButtonTexture;
import static ee.taltech.examplegame.util.Sprites.pauseSettingsButtonTexture;
import static ee.taltech.examplegame.util.Font.getArialFont;
import static ee.taltech.examplegame.util.Sprites.uiPixelTexture;
import static constant.Constants.LEVEL_THREE_SCORE_THRESHOLD;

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
    private static final float[] INVENTORY_SLOT_SOURCE_X = { 118f, 502f, 886f, 1272f };
    private static final float[] INVENTORY_SLOT_SOURCE_WIDTH = { 291f, 293f, 301f, 305f };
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
    private static final float LOBBY_BUTTON_WIDTH_RATIO = 0.19f;
    private static final float LOBBY_BUTTON_MAX_WIDTH = 360f;
    private static final float LOBBY_BUTTON_MARGIN = 36f;
    private static final float LOBBY_BUTTON_HOVER_SCALE = 1.05f;
    private static final float LOBBY_BUTTON_HOVER_TIME = 0.09f;
    private static final float STORE_BUTTON_SCALE = 0.58f;
    private static final float STORE_BUTTON_RIGHT_PADDING = 8f;
    private static final float LINE_VISIBLE_RIGHT_RATIO = 1258f / 1536f;
    private static final float LOBBY_BUTTON_FILL_ALPHA = 0.20f;
    private static final float LOBBY_BUTTON_FILL_INSET_X = 0.065f;
    private static final float LOBBY_BUTTON_FILL_INSET_Y = 0.17f;
    private static final float LOBBY_BUTTON_OUTLINE_GLOW_SIZE = 4f;
    private static final float LOBBY_BUTTON_OUTLINE_GLOW_ALPHA = 0.60f;
    private static final float MODE_WINDOW_WIDTH_RATIO = 0.52f;
    private static final float MODE_WINDOW_MAX_WIDTH = 980f;
    private static final float MODE_WINDOW_HEIGHT_RATIO = 0.34f;
    private static final float MODE_WINDOW_MIN_HEIGHT = 260f;
    private static final float MODE_WINDOW_ALPHA = 0.94f;
    private static final float MODE_BUTTON_WIDTH_RATIO = 0.34f;
    private static final float MODE_BUTTON_GAP = 28f;
    private static final float MODE_WINDOW_SIDE_PADDING = 64f;
    private static final float MODE_BUTTON_MAX_WIDTH = 320f;
    private Texture lockTexture;

    private final Game game;

    private SpriteBatch batch;
    private Texture background;
    private Texture player;
    private float time = 0;
    Texture shopFrame;
    Texture line;
    Texture cancelBtn;
    Texture knife;
    Texture gun;
    String hoveredItem = "";
    BitmapFont font = new BitmapFont();
    private final BitmapFont shopPriceFont = getArialFont(24);
    private final BitmapFont lobbyButtonFont = getArialFont(28);
    private final NinePatch modeWindowPatch = new NinePatch(escapeWindowTexture, 72, 72, 72, 72);
    private final Texture lobbyButtonTexture = new Texture("button/title_menu_button_outline.png");
    private final Texture lobbyButtonFillTexture = createRoundedRectTexture();

    boolean showShop = false;

    boolean showFrame = false;

    private Stage stage;
    private TextButton playActor;
    private TextButton storeActor;
    private TextButton withBotsActor;
    private TextButton multiplyActor;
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
    private int[] shopItemPrices;
    private boolean alreadyJoined = false;
    private final Rectangle inventorySlotBounds = new Rectangle();
    private final Rectangle overlayWindowBounds = new Rectangle();
    private final Rectangle modeWindowBounds = new Rectangle();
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

    // stiry
    private ImageButton myStoryActor;
    private Texture myStoryTexture;
    private Texture maliskaStoryTexture;
    private boolean storyVisible = false;
    private float storyTextTime = 0f;
    private final BitmapFont storyFont = getCinzelFont(20);

    public LobbyScreen(Game game) {
        this.game = game;

        batch = new SpriteBatch();
        myStoryTexture = new Texture("sprites/myStory.png");
        maliskaStoryTexture = new Texture("sprites/maliska1.png");
        storyFont.setColor(Color.WHITE);
        shopPriceFont.setColor(Color.WHITE);
        background = new Texture("sprites/sexLobby.jpg");
        player = new Texture("sprites/girl.png");
        shopFrame = new Texture("sprites/ramkashop.png");
        line = new Texture("sprites/line.png");
        cancelBtn = new Texture("sprites/cancel.png");
        knife = new Texture("button/knife.png");
        lockTexture = new Texture("button/lock.png");
        gun = new Texture("button/gun.png");
        vodka = new Texture("button/vodka.png");
        inventar = new Texture("button/inventar.png");
        vitamins = new Texture("button/vitamins.png");
        arrowRight = new Texture("button/arrowRight.png");
        buyBtn = new Texture("button/buy.png");
        font.setColor(Color.WHITE);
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
        shopItemPrices = new int[] {
                1,   // KNIFE
                10,   // GUN
                5,   // VODKA
                8,  // VITAMINS
        };

        stage = new Stage(new ScreenViewport());

        InputListener hoverListener = createLobbyHoverListener();
        playActor = createLobbyButton("PLAY", hoverListener, () -> {
            showFrame = true;
            updateStageTouchables();
        });
        playActor.getLabel().setFontScale(1.5f);
        playActor.getLabelCell().padBottom(5f);

        storeActor = createLobbyButton("STORE", hoverListener, () -> {
            showShop = true;
            updateStageTouchables();
        });
        ImageButtonStyle myStoryStyle = new ImageButtonStyle();
        myStoryStyle.imageUp = new TextureRegionDrawable(new TextureRegion(myStoryTexture));
        myStoryStyle.imageOver = new TextureRegionDrawable(new TextureRegion(myStoryTexture));
        myStoryStyle.imageDown = new TextureRegionDrawable(new TextureRegion(myStoryTexture));

        myStoryActor = new ImageButton(myStoryStyle);
        myStoryActor.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (myStoryActor.getTouchable() != Touchable.enabled) {
                    return;
                }

                AudioManager.playButton();
                storyVisible = true;
                storyTextTime = 0f;
                updateStageTouchables();
            }
        });

        storeActor.getLabel().setFontScale(0.86f);
        withBotsActor = createLobbyButton("WITH BOTS", hoverListener, this::joinWithBots);
        multiplyActor = createLobbyButton("MULTY", hoverListener, this::joinMultiplayer);
        withBotsActor.setVisible(false);
        multiplyActor.setVisible(false);

        stage.addActor(playActor);
        stage.addActor(storeActor);
        stage.addActor(withBotsActor);
        stage.addActor(myStoryActor);
        stage.addActor(multiplyActor);
        layoutLobbyButtons();
        updateStageTouchables();
    }

    @Override
    public void show() {
        AudioManager.playMenuMusic();
        Gdx.input.setInputProcessor(stage);
        updateStageTouchables();
        super.show();
    }

    @Override
    public void render(float delta) {
        if (storyVisible && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            storyVisible = false;
            updateStageTouchables();
        }

        boolean infoOverlayBlocking = handleInfoOverlayInput();
        if (!infoOverlayBlocking && handlePauseOverlayInput()) {
            return;
        }

        layoutLobbyButtons();
        stage.act(delta);
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        time += delta;
        if (storyVisible) {
            storyTextTime += delta;
        }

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

        batch.setProjectionMatrix(stage.getViewport().getCamera().combined);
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

        float lineHeight = 200;
        float lineY = storeActor.getY() - 110f;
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
                if (isKnifeLocked(itemIndex)) {
                    batch.draw(lockTexture, itemX, startY, itemWidth, itemHeight);
                }
                float buyW = 150;
                float buyH = 80;
                float buyX = itemX + 60;
                float buyY = startY + itemHeight - buyH - 370;
                batch.draw(buyBtn, buyX, buyY, buyW, buyH);
                String priceText = shopItemPrices[itemIndex] + " money";

                shopPriceFont.draw(
                        batch,
                        priceText,
                        itemX + 90f,
                        buyY + 105f
                );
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

        if (showFrame) {
            renderModeWindow();
        }
        renderLobbyButtonOutlineGlow();
        renderLobbyButtonFills();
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
            Main.ItemType itemType =
                    mainGame.inventory.keySet().toArray(new Main.ItemType[0])[i];

            Texture itemTexture = getTextureForItem(itemType);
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

        handleShopInput(
                Gdx.graphics.getWidth(),
                Gdx.graphics.getHeight(),
                cancelX,
                cancelY,
                cancelWidth,
                cancelHeight);

        stage.draw();
        if (storyVisible) {
            renderStoryWindow();
        }

        if (overlayState != OverlayState.HIDDEN) {
            renderBackdrop();
            renderOverlayWindow();
        }

        infoOverlay.render(batch, stage.getViewport());
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        layoutLobbyButtons();
    }

    @Override
    public void dispose() {
        batch.dispose();
        background.dispose();
        player.dispose();
        shopFrame.dispose();
        line.dispose();
        cancelBtn.dispose();
        knife.dispose();
        gun.dispose();
        vodka.dispose();
        vitamins.dispose();
        arrowRight.dispose();
        inventar.dispose();
        buyBtn.dispose();
        font.dispose();
        shopPriceFont.dispose();
        lobbyButtonFont.dispose();
        lobbyButtonTexture.dispose();
        lobbyButtonFillTexture.dispose();
        stage.dispose();
        settingsOverlay.dispose();
        infoOverlay.dispose();
        lockTexture.dispose();
        myStoryTexture.dispose();
        maliskaStoryTexture.dispose();
        storyFont.dispose();
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
        super.hide();
    }

    private TextButton createLobbyButton(String text, InputListener hoverListener, Runnable action) {
        TextButton button = new TextButton(text, createLobbyButtonStyle());
        button.setTransform(true);
        button.setColor(1f, 1f, 1f, 1f);
        button.getLabel().setColor(Color.WHITE);
        button.getLabel().setVisible(true);
        button.addListener(hoverListener);
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (button.getTouchable() != Touchable.enabled) {
                    return;
                }
                AudioManager.playButton();
                action.run();
            }
        });
        return button;
    }

    private TextButtonStyle createLobbyButtonStyle() {
        TextureRegionDrawable backgroundDrawable = new TextureRegionDrawable(new TextureRegion(lobbyButtonTexture));
        TextButtonStyle style = new TextButtonStyle();
        style.up = backgroundDrawable;
        style.over = backgroundDrawable;
        style.down = backgroundDrawable;
        style.font = lobbyButtonFont;
        style.fontColor = Color.WHITE;
        style.overFontColor = Color.WHITE;
        style.downFontColor = Color.WHITE;
        return style;
    }

    private InputListener createLobbyHoverListener() {
        return new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                Actor actor = event.getListenerActor();
                actor.clearActions();
                actor.addAction(
                        Actions.scaleTo(LOBBY_BUTTON_HOVER_SCALE, LOBBY_BUTTON_HOVER_SCALE, LOBBY_BUTTON_HOVER_TIME));
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                Actor actor = event.getListenerActor();
                actor.clearActions();
                actor.addAction(Actions.scaleTo(1f, 1f, LOBBY_BUTTON_HOVER_TIME));
            }
        };
    }

    private void layoutLobbyButtons() {
        Viewport viewport = stage.getViewport();
        float worldWidth = viewport.getWorldWidth();
        float worldHeight = viewport.getWorldHeight();
        float buttonWidth = Math.min(worldWidth * LOBBY_BUTTON_WIDTH_RATIO, LOBBY_BUTTON_MAX_WIDTH);
        float buttonHeight = buttonWidth * lobbyButtonTexture.getHeight() / lobbyButtonTexture.getWidth();
        float buttonX = worldWidth - buttonWidth - LOBBY_BUTTON_MARGIN;
        float playY = LOBBY_BUTTON_MARGIN;
        float storeWidth = buttonWidth * STORE_BUTTON_SCALE;
        float storeHeight = buttonHeight * STORE_BUTTON_SCALE;
        float storeX = worldWidth * LINE_VISIBLE_RIGHT_RATIO - storeWidth - STORE_BUTTON_RIGHT_PADDING;
        float storeY = worldHeight - storeHeight - LOBBY_BUTTON_MARGIN;

        layoutButton(playActor, buttonX, playY, buttonWidth, buttonHeight);
        layoutButton(storeActor, storeX, storeY, storeWidth, storeHeight);
        float storyWidth = 260f;
        float storyHeight = storyWidth * myStoryTexture.getHeight() / myStoryTexture.getWidth();

        float storyX = 190f;
        float storyY = worldHeight - storyHeight - 36f;

        myStoryActor.setSize(storyWidth, storyHeight);
        myStoryActor.setPosition(storyX, storyY);

        if (!showFrame) {
            withBotsActor.setVisible(false);
            multiplyActor.setVisible(false);
            return;
        }

        Rectangle bounds = getModeWindowBounds();
        float maxButtonWidth = Math.min(
                MODE_BUTTON_MAX_WIDTH,
                (bounds.width - MODE_WINDOW_SIDE_PADDING * 2f - MODE_BUTTON_GAP) * 0.5f);
        float modeButtonWidth = Math.max(220f, maxButtonWidth);
        float modeButtonHeight = modeButtonWidth * lobbyButtonTexture.getHeight() / lobbyButtonTexture.getWidth();
        float totalWidth = modeButtonWidth * 2f + MODE_BUTTON_GAP;
        float startX = bounds.x + (bounds.width - totalWidth) * 0.5f;
        float buttonY = bounds.y + (bounds.height - modeButtonHeight) * 0.5f;

        layoutButton(withBotsActor, startX, buttonY, modeButtonWidth, modeButtonHeight);
        layoutButton(multiplyActor, startX + modeButtonWidth + MODE_BUTTON_GAP, buttonY, modeButtonWidth,
                modeButtonHeight);
        withBotsActor.setVisible(true);
        multiplyActor.setVisible(true);
    }

    private void layoutButton(TextButton button, float x, float y, float width, float height) {
        button.setSize(width, height);
        button.setOrigin(width * 0.5f, height * 0.5f);
        button.setPosition(x, y);
    }

    private void renderLobbyButtonOutlineGlow() {
        drawLobbyButtonOutlineGlow(playActor);
        drawLobbyButtonOutlineGlow(storeActor);
        drawLobbyButtonOutlineGlow(withBotsActor);
        drawLobbyButtonOutlineGlow(multiplyActor);
    }

    private void drawLobbyButtonOutlineGlow(TextButton button) {
        if (button == null || !button.isVisible()) {
            return;
        }

        float scaleX = button.getScaleX();
        float scaleY = button.getScaleY();
        float scaledWidth = button.getWidth() * scaleX;
        float scaledHeight = button.getHeight() * scaleY;
        float drawX = button.getX() - (scaledWidth - button.getWidth()) * 0.5f - LOBBY_BUTTON_OUTLINE_GLOW_SIZE;
        float drawY = button.getY() - (scaledHeight - button.getHeight()) * 0.5f - LOBBY_BUTTON_OUTLINE_GLOW_SIZE;

        batch.setColor(1f, 0.97f, 1f, LOBBY_BUTTON_OUTLINE_GLOW_ALPHA);
        batch.draw(
                lobbyButtonTexture,
                drawX,
                drawY,
                scaledWidth + LOBBY_BUTTON_OUTLINE_GLOW_SIZE * 2f,
                scaledHeight + LOBBY_BUTTON_OUTLINE_GLOW_SIZE * 2f);
        batch.setColor(Color.WHITE);
    }

    private void renderLobbyButtonFills() {
        drawLobbyButtonFill(playActor);
        drawLobbyButtonFill(storeActor);
        drawLobbyButtonFill(withBotsActor);
        drawLobbyButtonFill(multiplyActor);
    }

    private void drawLobbyButtonFill(TextButton button) {
        if (button == null || !button.isVisible()) {
            return;
        }

        float scaleX = button.getScaleX();
        float scaleY = button.getScaleY();
        float scaledWidth = button.getWidth() * scaleX;
        float scaledHeight = button.getHeight() * scaleY;
        float drawX = button.getX() - (scaledWidth - button.getWidth()) * 0.5f;
        float drawY = button.getY() - (scaledHeight - button.getHeight()) * 0.5f;
        float insetX = scaledWidth * LOBBY_BUTTON_FILL_INSET_X;
        float insetY = scaledHeight * LOBBY_BUTTON_FILL_INSET_Y;

        batch.setColor(0.58f, 0.18f, 0.39f, LOBBY_BUTTON_FILL_ALPHA);
        batch.draw(
                lobbyButtonFillTexture,
                drawX + insetX,
                drawY + insetY,
                scaledWidth - insetX * 2f,
                scaledHeight - insetY * 2f);
        batch.setColor(Color.WHITE);
    }

    private void renderModeWindow() {
        Rectangle bounds = getModeWindowBounds();
        batch.setColor(1f, 1f, 1f, MODE_WINDOW_ALPHA);
        modeWindowPatch.draw(batch, bounds.x, bounds.y, bounds.width, bounds.height);
        batch.setColor(Color.WHITE);
    }

    private Rectangle getModeWindowBounds() {
        Viewport viewport = stage.getViewport();
        float drawWidth = Math.min(viewport.getWorldWidth() * MODE_WINDOW_WIDTH_RATIO, MODE_WINDOW_MAX_WIDTH);
        drawWidth = Math.min(drawWidth, viewport.getWorldWidth() - 64f);
        float drawHeight = Math.max(MODE_WINDOW_MIN_HEIGHT, drawWidth * MODE_WINDOW_HEIGHT_RATIO);
        drawHeight = Math.min(drawHeight, viewport.getWorldHeight() - 96f);
        float drawX = (viewport.getWorldWidth() - drawWidth) * 0.5f;
        float drawY = (viewport.getWorldHeight() - drawHeight) * 0.5f;
        modeWindowBounds.set(drawX, drawY, drawWidth, drawHeight);
        return modeWindowBounds;
    }

    private void joinWithBots() {
        if (alreadyJoined) {
            return;
        }
        alreadyJoined = true;
        System.out.println("CLIENT: Bots button clicked");
        ServerConnection.getInstance().connect();
        ServerConnection.getInstance().getClient().sendTCP(new GameJoinMessage(true));
        game.setScreen(new GameScreen(game));
    }

    private void joinMultiplayer() {
        if (alreadyJoined) {
            return;
        }
        alreadyJoined = true;
        System.out.println("CLIENT: MULTI button clicked");
        ServerConnection.getInstance().connect();
        ServerConnection.getInstance().getClient().sendTCP(new GameJoinMessage(false));
        game.setScreen(new GameScreen(game));
    }

    private void handleShopInput(
            float worldWidth,
            float worldHeight,
            float cancelX,
            float cancelY,
            float cancelWidth,
            float cancelHeight) {
        if (overlayState != OverlayState.HIDDEN || infoOverlay.isVisible() || !Gdx.input.justTouched() || !showShop) {
            return;
        }

        float touchX = Gdx.input.getX();
        float touchY = worldHeight - Gdx.input.getY();

        if (touchX >= cancelX && touchX <= cancelX + cancelWidth
                && touchY >= cancelY && touchY <= cancelY + cancelHeight) {
            AudioManager.playButton();
            showShop = false;
            updateStageTouchables();
            return;
        }

        float w = 1350f;
        float h = 600f;
        float frameX = worldWidth / 2f - w / 2f;
        float frameY = worldHeight / 2f - h / 2f;
        float itemWidth = 280f;
        float itemHeight = 340f;
        float startX = frameX + 310f;
        float startY = frameY + h - itemHeight - 90f;
        float spacing = 200f;
        int startIndex = shopPage * itemsPerPage;

        for (int i = 0; i < itemsPerPage; i++) {
            int itemIndex = startIndex + i;
            if (itemIndex >= shopItems.length) {
                break;
            }

            float itemX = startX + i * (itemWidth + spacing);
            float buyW = 150f;
            float buyH = 80f;
            float buyX = itemX + 60f;
            float buyY = startY + itemHeight - buyH - 350f;

            if (touchX >= buyX && touchX <= buyX + buyW
                    && touchY >= buyY && touchY <= buyY + buyH) {
                AudioManager.playButton();

                if (isKnifeLocked(itemIndex)) {
                    System.out.println("Knife is locked until level 3");
                    return;
                }

                Main mainGame = (Main) game;

                int itemPrice = shopItemPrices[itemIndex];

                if (mainGame.playerMoney < itemPrice) {
                    System.out.println("Not enough money");
                    return;
                }

                if (mainGame.inventory.size() < Main.MAX_INVENTORY_SIZE
                        || mainGame.inventory.containsKey(shopItemTypes[itemIndex])) {

                    mainGame.inventory.merge(shopItemTypes[itemIndex], 1, Integer::sum);

                    mainGame.playerMoney -= itemPrice;

                    System.out.println("Bought: " + shopItemNames[itemIndex]);
                }
                return;
            }
        }

        float arrowW = 300f;
        float arrowH = 300f;
        float arrowX = frameX + w - arrowW - 30f;
        float arrowY = frameY + h / 2f - arrowH / 2f;

        if (touchX >= arrowX && touchX <= arrowX + arrowW
                && touchY >= arrowY && touchY <= arrowY + arrowH) {
            AudioManager.playButton();
            int maxPage = (shopItems.length - 1) / itemsPerPage;
            shopPage++;
            if (shopPage > maxPage) {
                shopPage = 0;
            }
        }
    }

    private Texture getTextureForItem(Main.ItemType itemType) {
        return switch (itemType) {
            case VODKA -> vodka;
            case KNIFE -> knife;
            case GUN -> gun;
            case VITAMINS -> vitamins;
        };
    }

    private Rectangle getInventorySlotBounds(int slotIndex, float barX, float barY, Texture barTexture,
            Rectangle target) {
        float scaleX = INVENTORY_BAR_WIDTH / barTexture.getWidth();
        float scaleY = INVENTORY_BAR_HEIGHT / barTexture.getHeight();
        target.set(
                barX + INVENTORY_SLOT_SOURCE_X[slotIndex] * scaleX,
                barY + INVENTORY_SLOT_SOURCE_Y * scaleY,
                INVENTORY_SLOT_SOURCE_WIDTH[slotIndex] * scaleX,
                INVENTORY_SLOT_SOURCE_HEIGHT * scaleY);
        return target;
    }

    private void drawTextureContained(SpriteBatch spriteBatch, Texture texture, float x, float y, float boxWidth,
            float boxHeight) {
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
                AudioManager.playButton();
                overlayState = OverlayState.HIDDEN;
                settingsOverlay.handlePointerUp();
                updateStageTouchables();
                return false;
            }
            if (settingsButtonBounds.contains(inputPoint)) {
                AudioManager.playButton();
                overlayState = OverlayState.SETTINGS;
                updateStageTouchables();
                return false;
            }
            if (exitButtonBounds.contains(inputPoint)) {
                AudioManager.playButton();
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
                windowBounds.height * 0.89f);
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
                bounds.height - fillInsetY * 2f);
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

    private void updateStageTouchables() {
        boolean baseEnabled = overlayState == OverlayState.HIDDEN && !infoOverlay.isVisible() && !showShop
                && !storyVisible;
        myStoryActor.setTouchable(baseEnabled && !showFrame ? Touchable.enabled : Touchable.disabled);
        playActor.setTouchable(baseEnabled && !showFrame ? Touchable.enabled : Touchable.disabled);
        storeActor.setTouchable(baseEnabled && !showFrame ? Touchable.enabled : Touchable.disabled);
        withBotsActor.setTouchable(baseEnabled && showFrame ? Touchable.enabled : Touchable.disabled);
        multiplyActor.setTouchable(baseEnabled && showFrame ? Touchable.enabled : Touchable.disabled);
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

    private boolean isKnifeLocked(int itemIndex) {
        return shopItemTypes[itemIndex] == Main.ItemType.KNIFE && getPlayerLevel() < 3;
    }

    private int getPlayerLevel() {
        Main mainGame = (Main) game;

        if (mainGame.playerScore >= LEVEL_THREE_SCORE_THRESHOLD) {
            return 3;
        }

        return 1;
    }

    private void renderStoryWindow() {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();
        batch.begin();

        batch.setColor(0f, 0f, 0f, 0.65f);
        batch.draw(uiPixelTexture, 0, 0, screenW, screenH);
        batch.setColor(Color.WHITE);

        float storyW = screenW * 0.72f;
        float storyH = screenH * 0.98f;

        float storyX = (screenW - storyW) / 2f;
        float storyY = (screenH - storyH) / 2f;

        batch.draw(maliskaStoryTexture, storyX, storyY, storyW, storyH);

        String text = """
                MALISKA'S STORY

                Maliska was not born for this place.
                She came into the club like a broken neon dream.

                Everyone thought she was just another pretty face,
                but she remembered every sound, every shadow,
                every secret hidden behind the music.

                She learned how to survive between lights,
                loud bass, fake smiles and dangerous promises.

                Some people came to dance.
                Some people came to disappear.
                Maliska came to find the truth.

                Behind her soft look there is a cold mind.
                Behind her smile there is a story nobody finished.

                And now, every time the lobby opens,
                her past starts moving again.
                """;

        float textX = storyX + storyW * 0.43f;
        float textTopY = storyY + storyH * 0.78f;

        float scroll = (storyTextTime * 45f) % 900f;

        float animatedY = textTopY + scroll - 100f;

        storyFont.draw(batch, text, textX, animatedY);
        batch.end();
    }
}
