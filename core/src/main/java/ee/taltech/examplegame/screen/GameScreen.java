package ee.taltech.examplegame.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Listener;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import message.dto.EnemyState;
import message.UseGunMessage;

import ee.taltech.examplegame.Main;
import ee.taltech.examplegame.game.Arena;
import ee.taltech.examplegame.game.ChatInputController;
import ee.taltech.examplegame.game.GameStateManager;
import ee.taltech.examplegame.game.Player;
import ee.taltech.examplegame.game.PlayerInputManager;
import ee.taltech.examplegame.network.ServerConnection;
import ee.taltech.examplegame.screen.overlay.Hud;
import ee.taltech.examplegame.util.AudioManager;
import message.GamePauseMessage;
import message.GameStateMessage;
import message.PurchaseRequestMessage;
import message.PurchaseResultMessage;
import message.UseKnifeMessage;
import message.dto.BossState;
import message.dto.PlayerState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.stream.Collectors;

import static constant.Constants.LEVEL_THREE_SCORE_THRESHOLD;
import static constant.Constants.LEVEL_TWO_SCORE_THRESHOLD;
import static constant.Constants.ROOM_GARDEROBE;
import static constant.Constants.ROOM_MAIN_HALL;
import static constant.Constants.SHOP_GUN_PRICE;
import static constant.Constants.SHOP_KNIFE_PRICE;
import static constant.Constants.SHOP_VITAMINS_PRICE;
import static constant.Constants.SHOP_VODKA_PRICE;
import static ee.taltech.examplegame.util.Font.getArialFont;

public class GameScreen extends ScreenAdapter {
    private static final float INVENTORY_BAR_WIDTH = 220f;
    private static final float INVENTORY_BOTTOM_MARGIN = 28f;
    private static final float INVENTORY_SLOT_SOURCE_Y = 102f;
    private static final float INVENTORY_SLOT_SOURCE_HEIGHT = 310f;
    private static final float INVENTORY_ITEM_INSET = 2f;
    private static final float[] INVENTORY_SLOT_SOURCE_X = { 118f, 502f, 886f, 1272f };
    private static final float[] INVENTORY_SLOT_SOURCE_WIDTH = { 291f, 293f, 301f, 305f };

    private static final float PINK_INVENTORY_BAR_WIDTH = 600f;
    private static final float PINK_INVENTORY_BAR_HEIGHT = 180f;
    private static final float BOTTOM_INVENTORY_BAR_WIDTH = 220f;
    private static final float BOTTOM_INVENTORY_BAR_HEIGHT = 70f;

    private static final float SHOP_BUTTON_WIDTH = 240f;
    private static final float SHOP_BUTTON_HEIGHT = 96f;
    private static final float SHOP_BUTTON_TOP_OFFSET = 50f;

    private static final float SHOP_FRAME_WIDTH = 1350f;
    private static final float SHOP_FRAME_HEIGHT = 600f;
    private static final float SHOP_CANCEL_WIDTH = 80f;
    private static final float SHOP_CANCEL_HEIGHT = 60f;
    private static final float SHOP_ITEM_WIDTH = 280f;
    private static final float SHOP_ITEM_HEIGHT = 340f;
    private static final float SHOP_ITEM_SPACING = 200f;
    private static final float SHOP_BUY_WIDTH = 150f;
    private static final float SHOP_BUY_HEIGHT = 80f;
    private static final float SHOP_ARROW_WIDTH = 300f;
    private static final float SHOP_ARROW_HEIGHT = 300f;
    private static final int SHOP_ITEMS_PER_PAGE = 2;
    private static final float STORE_UNLOCK_NOTIFICATION_DURATION = 7f;
    private static final float STORE_UNLOCK_NOTIFICATION_MARGIN = 28f;
    private static final float STORE_UNLOCK_NOTIFICATION_MIN_WIDTH = 420f;
    private static final String STORE_UNLOCK_NOTIFICATION_TITLE = "New item unlocked in the store!";
    private static final String STORE_UNLOCK_NOTIFICATION_BODY = "Pick it up for the final boss fight.";

    private final Game game;
    private final GameStateManager gameStateManager;
    private final PlayerInputManager playerInputManager;

    private final SpriteBatch spriteBatch;
    private final Arena arena;
    private final Hud hud;
    private final ChatInputController chatInputController;
    private final InputMultiplexer inputMultiplexer;
    private final Listener purchaseResultListener;
    private final Matrix4 uiProjection = new Matrix4();
    private final Rectangle inventorySlotBounds = new Rectangle();
    private final Rectangle shopButtonBounds = new Rectangle();
    private final BitmapFont storeUnlockNotificationFont;
    private final BitmapFont inventoryCountFont;
    private final BitmapFont shopPriceFont;
    private final BitmapFont inventoryTitleFont;
    private final GlyphLayout storeUnlockNotificationLayout = new GlyphLayout();
    private GameStateMessage pausedGameState;
    private static final float WALK_SOUND_POSITION_EPSILON = 0.05f;
    private boolean audioStateInitialized = false;
    private float previousLocalX = 0f;
    private float previousLocalY = 0f;
    private int previousLocalScore = 0;
    private int previousLocalMoney = 0;
    private int previousLocalRoomId = -1;
    private int previousBulletCountInRoom = 0;
    private Set<Integer> previousEnemyIds = new HashSet<>();
    private boolean endSoundPlayed = false;
    private float storeUnlockNotificationTimer = 0f;
    private float purchaseSyncGuardTimer = 0f;
    private float shopMessageTimer = 0f;
    private String shopMessage = "";
    private int pendingPurchaseItemIndex = -1;

    // vitamin
    private final ShaderProgram vitaminsShader;
    private final Mesh fullscreenQuad;
    private boolean vitaminsEffectActive = false;
    private float vitaminsEffectTime = 0f;
    private static final float VITAMINS_EFFECT_DURATION = 5f;
    private final ShaderProgram gunShader;
    private boolean gunEffectActive = false;
    private float gunEffectTime = 0f;
    private static final float GUN_EFFECT_DURATION = 2f;

    // vodka
    private final Texture boyOneTexture;
    private final Texture boyTwoTexture;
    private final Texture boyThreeTexture;
    private final Texture boyFourTexture;
    private final Texture boyFiveTexture;
    private final Texture boySixTexture;
    private final Texture boySevenTexture;
    private final Animation<TextureRegion> boyAnimation;

    private static class BoyInstance {
        float x;
        float y;
        float time;

        BoyInstance(float x, float y) {
            this.x = x;
            this.y = y;
            this.time = 0f;
        }
    }

    private final Texture whitePixelTexture;
    private float spawnFlashTimer = 0f;
    private float endFlashTimer = 0f;
    private static final float FLASH_DURATION = 0.22f;
    private boolean hallucinationEffectActive = false;
    private float shakeTime = 0f;
    private final ArrayList<BoyInstance> boyInstances = new ArrayList<>();

    private final Texture vodkaTexture;
    private final Texture knifeTexture;
    private final Texture gunTexture;
    private final Texture vitaminsTexture;
    private final Texture inventoryBarTexture;

    private boolean pinkWindowVisible = false;
    private boolean inventoryPauseActive = false;
    private boolean showShop = false;
    private int shopPage = 0;
    private final Main.ItemType[] shopItemTypes;
    private final Texture[] shopItems;
    private final String[] shopItemNames;
    private final int[] shopItemPrices;

    // Add a new texture for the pink window
    private final Texture escWindowTexture;

    // SHOP button texture
    private final Texture shopButtonTexture;

    // SHOP overlay textures
    private final Texture shopFrameTexture;
    private final Texture cancelButtonTexture;
    private final Texture arrowRightTexture;
    private final Texture buyButtonTexture;
    private final Texture lockTexture;

    public enum GraphicsQuality {
        LOW_144P,
        MEDIUM_720P,
        HIGH_1080P
    }

    private GraphicsQuality graphicsQuality = GraphicsQuality.HIGH_1080P;

    public void setGraphicsQuality(GraphicsQuality quality) {
        this.graphicsQuality = quality;
    }

    /**
     * Initialize new GameScreen, where the main gameplay happens.
     *
     * @param game Current game instance, used for navigating between screens, for
     *             example GameScreen -> TitleScreen
     */
    public GameScreen(Game game) {
        this.game = game;
        gameStateManager = new GameStateManager();
        playerInputManager = new PlayerInputManager();
        spriteBatch = new SpriteBatch();
        arena = new Arena();
        hud = new Hud(spriteBatch, this);
        chatInputController = new ChatInputController();
        storeUnlockNotificationFont = getArialFont(18);
        inventoryCountFont = getArialFont(24);
        inventoryCountFont.setColor(Color.WHITE);
        shopPriceFont = getArialFont(24);
        shopPriceFont.setColor(Color.WHITE);
        inventoryTitleFont = getArialFont(42);
        inventoryTitleFont.setColor(Color.WHITE);

        InputAdapter overlayInputBlocker = new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                return hud.isInputBlocked();
            }

            @Override
            public boolean keyTyped(char character) {
                return hud.isInputBlocked();
            }
        };

        inputMultiplexer = new InputMultiplexer(overlayInputBlocker, chatInputController);
        purchaseResultListener = new Listener() {
            @Override
            public void received(Connection connection, Object object) {
                if (object instanceof PurchaseResultMessage result) {
                    Gdx.app.postRunnable(() -> handlePurchaseResult(result));
                }
            }
        };
        ServerConnection.getInstance().getClient().addListener(purchaseResultListener);

        ShaderProgram.pedantic = false;

        vitaminsShader = new ShaderProgram(
                Gdx.files.internal("shaders/simple_wave.vert"),
                Gdx.files.internal("shaders/simple_wave.frag"));

        if (!vitaminsShader.isCompiled()) {
            throw new IllegalStateException("Shader compile error: " + vitaminsShader.getLog());
        }

        gunShader = new ShaderProgram(
                Gdx.files.internal("shaders/gun_effect.vert"),
                Gdx.files.internal("shaders/gun_effect.frag"));

        if (!gunShader.isCompiled()) {
            throw new IllegalStateException("Gun shader compile error: " + gunShader.getLog());
        }

        fullscreenQuad = new Mesh(
                true,
                4,
                6,
                new VertexAttribute(VertexAttributes.Usage.Position, 3, "a_position"),
                new VertexAttribute(VertexAttributes.Usage.TextureCoordinates, 2, "a_texCoord0"));

        fullscreenQuad.setVertices(new float[] {
                -1f, -1f, 0f, 0f, 0f,
                1f, -1f, 0f, 1f, 0f,
                1f, 1f, 0f, 1f, 1f,
                -1f, 1f, 0f, 0f, 1f
        });

        fullscreenQuad.setIndices(new short[] {
                0, 1, 2,
                2, 3, 0
        });

        boyOneTexture = new Texture("button/one.png");
        boyTwoTexture = new Texture("button/two.png");
        boyThreeTexture = new Texture("button/three.png");
        boyFourTexture = new Texture("button/four.png");
        boyFiveTexture = new Texture("button/five.png");
        boySixTexture = new Texture("button/six.png");
        boySevenTexture = new Texture("button/seven.png");
        boyAnimation = new Animation<>(
                0.3f,
                new TextureRegion(boyOneTexture),
                new TextureRegion(boyTwoTexture),
                new TextureRegion(boyThreeTexture),
                new TextureRegion(boyFourTexture),
                new TextureRegion(boyFiveTexture),
                new TextureRegion(boySixTexture),
                new TextureRegion(boySevenTexture));
        boyAnimation.setPlayMode(Animation.PlayMode.NORMAL);

        vodkaTexture = new Texture("button/vodka.png");
        knifeTexture = new Texture("button/knife.png");
        gunTexture = new Texture("button/gun.png");
        vitaminsTexture = new Texture("button/vitamins.png");
        inventoryBarTexture = new Texture("button/inventar.png");

        shopFrameTexture = new Texture("sprites/ramkashop.png");
        cancelButtonTexture = new Texture("sprites/cancel.png");
        arrowRightTexture = new Texture("button/arrowRight.png");
        buyButtonTexture = new Texture("button/buy.png");
        lockTexture = new Texture("button/lock.png");

        shopItemTypes = new Main.ItemType[] {
                Main.ItemType.VODKA,
                Main.ItemType.KNIFE,
                Main.ItemType.GUN,
                Main.ItemType.VITAMINS
        };

        shopItems = new Texture[] {
                vodkaTexture,
                knifeTexture,
                gunTexture,
                vitaminsTexture
        };

        shopItemNames = new String[] {
                "Vodka: restores courage",
                "Knife: fast attack, high bleed damage",
                "Gun: medium damage, long range",
                "Vitamins: small health boost"

        };
        shopItemPrices = new int[] {
                SHOP_VODKA_PRICE,
                SHOP_KNIFE_PRICE,
                SHOP_GUN_PRICE,
                SHOP_VITAMINS_PRICE,
        };

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(1f, 1f, 1f, 1f);
        pixmap.fill();
        whitePixelTexture = new Texture(pixmap);
        pixmap.dispose();

        inputMultiplexer.addProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.E) {
                    setPinkWindowVisible(!pinkWindowVisible);
                    return true;
                }
                return false;
            }
        });

        escWindowTexture = new Texture("sprites/esc_window.png");
        shopButtonTexture = new Texture("sprites/shop.png");
    }

    private void renderPinkWindow() {

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();

        float windowWidth = screenWidth * 0.5f;
        float windowHeight = screenHeight * 0.5f;

        float windowX = (screenWidth - windowWidth) / 2f;
        float windowY = (screenHeight - windowHeight) / 2f;

        spriteBatch.setProjectionMatrix(uiProjection.setToOrtho2D(0, 0, screenWidth, screenHeight));
        spriteBatch.begin();
        spriteBatch.draw(escWindowTexture, windowX, windowY, windowWidth, windowHeight);

        float inventoryX = windowX + (windowWidth - PINK_INVENTORY_BAR_WIDTH) / 2f;
        float inventoryY = windowY + windowHeight * 0.12f;
        spriteBatch.draw(
                inventoryBarTexture,
                inventoryX,
                inventoryY,
                PINK_INVENTORY_BAR_WIDTH,
                PINK_INVENTORY_BAR_HEIGHT);

        Main mainGame = (Main) game;

        int visibleItemCount = Math.min(mainGame.inventory.size(),
                INVENTORY_SLOT_SOURCE_X.length);

        for (int i = 0; i < visibleItemCount; i++) {

            Main.ItemType itemType = mainGame.inventory.keySet()
                    .toArray(new Main.ItemType[0])[i];

            Rectangle slotBounds = getInventorySlotBounds(
                    i,
                    inventoryX,
                    inventoryY,
                    inventoryBarTexture,
                    inventorySlotBounds,
                    PINK_INVENTORY_BAR_WIDTH,
                    PINK_INVENTORY_BAR_HEIGHT);

            drawTextureContained(
                    spriteBatch,
                    getTextureForItem(itemType),
                    slotBounds.x + INVENTORY_ITEM_INSET,
                    slotBounds.y + INVENTORY_ITEM_INSET,
                    slotBounds.width - INVENTORY_ITEM_INSET * 2f,
                    slotBounds.height - INVENTORY_ITEM_INSET * 2f);

            int itemCount = mainGame.inventory.get(itemType);
            if (itemCount > 1) {
                inventoryCountFont.draw(
                        spriteBatch,
                        String.valueOf(itemCount),
                        slotBounds.x + slotBounds.width - 28f,
                        slotBounds.y + slotBounds.height - 8f);
            }
        }

        String inventoryTitle = "INVENTORY";
        GlyphLayout inventoryLayout = new GlyphLayout();
        inventoryLayout.setText(inventoryTitleFont, inventoryTitle);

        float inventoryTitleX = windowX + (windowWidth - inventoryLayout.width) / 2f;
        float inventoryTitleY = windowY + windowHeight - 80f;

        inventoryTitleFont.setColor(1f, 0.85f, 1f, 0.35f);
        inventoryTitleFont.draw(spriteBatch, inventoryTitle, inventoryTitleX - 2f, inventoryTitleY + 2f);
        inventoryTitleFont.draw(spriteBatch, inventoryTitle, inventoryTitleX + 2f, inventoryTitleY - 2f);
        inventoryTitleFont.setColor(1f, 1f, 1f, 1f);
        inventoryTitleFont.draw(spriteBatch, inventoryTitle, inventoryTitleX, inventoryTitleY);

        float shopButtonX = windowX + (windowWidth - SHOP_BUTTON_WIDTH) / 2f;
        float shopButtonY = windowY + windowHeight - SHOP_BUTTON_HEIGHT - SHOP_BUTTON_TOP_OFFSET - 50f;

        shopButtonBounds.set(shopButtonX, shopButtonY, SHOP_BUTTON_WIDTH, SHOP_BUTTON_HEIGHT);

        float mouseX = Gdx.input.getX();
        float mouseY = Gdx.graphics.getHeight() - Gdx.input.getY();
        boolean isHovered = shopButtonBounds.contains(mouseX, mouseY);

        if (isHovered) {
            spriteBatch.setColor(1f, 1f, 1f, 0.7f);
        }

        spriteBatch.draw(shopButtonTexture, shopButtonX, shopButtonY, SHOP_BUTTON_WIDTH, SHOP_BUTTON_HEIGHT);
        spriteBatch.setColor(1f, 1f, 1f, 1f);

        if (showShop) {
            renderShopWindow(
                    windowX,
                    windowY,
                    windowWidth,
                    windowHeight);
        }

        spriteBatch.end();
    }

    @Override
    public void render(float delta) {

        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        if (!pinkWindowVisible && handleOverlayInput()) {
            return;
        }

        GameStateMessage latestGameState = gameStateManager.getLatestGameStateMessage();

        GameStateMessage currentGameState = latestGameState;

        Main mainGame = (Main) game;

        if (latestGameState != null) {

            latestGameState.getPlayerStates().stream()
                    .filter(playerState -> playerState.getId() == ServerConnection.getInstance()
                            .getClient()
                            .getID())
                    .findFirst()
                    .ifPresent(playerState -> {

                        mainGame.playerScore = playerState.getScore();

                        if (purchaseSyncGuardTimer <= 0f
                                || playerState.getMoney() <= mainGame.playerMoney) {

                            mainGame.playerMoney = playerState.getMoney();
                        }
                    });
        }

        if (hud.isBlockingOverlayVisible() || pinkWindowVisible) {

            arena.setPaused(true);

            if (pausedGameState == null) {
                pausedGameState = latestGameState;
            }

            currentGameState = pausedGameState;

        } else {

            arena.setPaused(false);
            pausedGameState = null;

            if (currentGameState != null) {
                arena.update(currentGameState);
            }

            if (!chatInputController.isActive()
                    && !hud.isInfoOverlayVisible()) {

                playerInputManager.handleMovementInput();
                playerInputManager.handleShootingInput(arena);
            }
        }

        updateGameplayAudio(
                currentGameState,
                hud.isInputBlocked() || pinkWindowVisible);

        if (vitaminsEffectActive) {

            vitaminsEffectTime += delta;

            if (vitaminsEffectTime >= VITAMINS_EFFECT_DURATION) {
                vitaminsEffectTime = 0f;
                vitaminsEffectActive = false;
            }
        }

        if (gunEffectActive) {

            gunEffectTime += delta;

            if (gunEffectTime >= GUN_EFFECT_DURATION) {
                gunEffectTime = 0f;
                gunEffectActive = false;
            }
        }

        updateBoyAnimation(delta);
        updateScreenEffects(delta);
        updateStoreUnlockNotification(delta);
        updateShopMessage(delta);

        spriteBatch.begin();
        arena.render(spriteBatch);
        spriteBatch.end();
        renderQualityOverlay();

        if (!pinkWindowVisible) {
            handleInventoryClick();
            renderInventory();
        }

        renderScreenEffects();
        renderVitaminsShader();
        renderGunShader();

        hud.setChatActive(chatInputController.isActive());
        hud.setChatDraft(chatInputController.getDraftText());

        renderStoreUnlockNotification();

        hud.render(currentGameState);

        if (pinkWindowVisible) {
            renderPinkWindow();
            handlePinkWindowInput();
        }

    }

    private void renderQualityOverlay() {

        spriteBatch.setProjectionMatrix(
                uiProjection.setToOrtho2D(
                        0,
                        0,
                        Gdx.graphics.getWidth(),
                        Gdx.graphics.getHeight()));

        spriteBatch.begin();

        switch (graphicsQuality) {

            case LOW_144P:

                // очень темно
                spriteBatch.setColor(0f, 0f, 0f, 0.82f);

                break;

            case MEDIUM_720P:

                // почти белый экран
                spriteBatch.setColor(1f, 1f, 1f, 0.72f);

                break;

            case HIGH_1080P:

                // обычная игра
                spriteBatch.setColor(1f, 1f, 1f, 0f);

                break;
        }

        spriteBatch.draw(
                whitePixelTexture,
                0,
                0,
                Gdx.graphics.getWidth(),
                Gdx.graphics.getHeight());

        spriteBatch.setColor(Color.WHITE);

        spriteBatch.end();
    }

    private void handlePinkWindowInput() {
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float windowWidth = screenWidth * 0.5f;
        float windowHeight = screenHeight * 0.5f;
        float windowX = (screenWidth - windowWidth) / 2f;
        float windowY = (screenHeight - windowHeight) / 2f;

        if (showShop) {
            handleShopWindowInput(windowX, windowY, windowWidth, windowHeight);
        } else {
            handleShopButtonClick();
        }
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        arena.resize(width, height);
        hud.resize(width, height);
    }

    private boolean handleOverlayInput() {
        boolean overlayWasVisible = hud.isOverlayVisible();

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) && hud.handleInfoEscape()) {
            hud.handleOverlayPointerUp();
            return false;
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)
                && hud.handleInfoClick(Gdx.input.getX(), Gdx.input.getY())) {
            if (hud.isInfoOverlayVisible()) {
                chatInputController.cancel();
            }
            hud.handleOverlayPointerUp();
            return false;
        }

        if (hud.isInfoOverlayVisible()) {
            hud.handleOverlayPointerUp();
            return false;
        }

        if (!hud.isEndGameVisible() && chatInputController.isActive()) {
            hud.handleOverlayPointerUp();
            return false;
        }

        if (!hud.isEndGameVisible() && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            hud.handleEscapePressed();
            syncPauseStateIfNeeded(overlayWasVisible);
        }

        if (!hud.isBlockingOverlayVisible()) {
            hud.handleOverlayPointerUp();
            return false;
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            Hud.OverlayAction action = hud.handleOverlayClick(Gdx.input.getX(), Gdx.input.getY());
            switch (action) {
                case RESUME -> hud.closeOverlay();
                case OPEN_SETTINGS -> hud.openSettingsOverlay();
                case EXIT_TO_MENU -> {
                    AudioManager.stopGameplayAudio();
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

        sendPauseMessage(overlayIsVisible);
    }

    private void setPinkWindowVisible(boolean visible) {
        if (pinkWindowVisible == visible) {
            return;
        }

        pinkWindowVisible = visible;
        if (!pinkWindowVisible) {
            showShop = false;
        }
        syncInventoryPauseState();
    }

    private void syncInventoryPauseState() {
        if (inventoryPauseActive == pinkWindowVisible) {
            return;
        }

        inventoryPauseActive = pinkWindowVisible;
        sendPauseMessage(inventoryPauseActive);
    }

    private void sendPauseMessage(boolean paused) {
        GamePauseMessage pauseMessage = new GamePauseMessage();
        pauseMessage.setPaused(paused);
        ServerConnection.getInstance().getClient().sendTCP(pauseMessage);
    }

    @Override
    public void dispose() {
        AudioManager.stopGameplayAudio();
        escWindowTexture.dispose();
        shopButtonTexture.dispose();
        shopFrameTexture.dispose();
        cancelButtonTexture.dispose();
        arrowRightTexture.dispose();
        buyButtonTexture.dispose();
        lockTexture.dispose();

        hud.dispose();
        storeUnlockNotificationFont.dispose();
        inventoryCountFont.dispose();
        shopPriceFont.dispose();
        spriteBatch.dispose();
        super.dispose();

        boyOneTexture.dispose();
        boyTwoTexture.dispose();
        boyThreeTexture.dispose();
        boyFourTexture.dispose();
        boyFiveTexture.dispose();
        boySixTexture.dispose();
        boySevenTexture.dispose();

        vodkaTexture.dispose();
        knifeTexture.dispose();
        gunTexture.dispose();
        vitaminsTexture.dispose();
        inventoryBarTexture.dispose();

        vitaminsShader.dispose();
        fullscreenQuad.dispose();
        gunShader.dispose();
        ServerConnection.getInstance().getClient().removeListener(purchaseResultListener);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(inputMultiplexer);
        super.show();
    }

    @Override
    public void hide() {
        AudioManager.stopGameplayAudio();
        if (inventoryPauseActive) {
            sendPauseMessage(false);
            inventoryPauseActive = false;
        }
        pinkWindowVisible = false;
        showShop = false;
        if (Gdx.input.getInputProcessor() == inputMultiplexer) {
            Gdx.input.setInputProcessor(null);
        }
        super.hide();
    }

    private void updateGameplayAudio(GameStateMessage gameStateMessage, boolean inputBlocked) {
        PlayerState localPlayerState = getLocalPlayerState(gameStateMessage);
        if (localPlayerState == null) {
            AudioManager.stopHeels();
            return;
        }

        int localRoomId = localPlayerState.getRoomId();
        int bulletCountInRoom = getBulletCountInRoom(gameStateMessage, localRoomId);
        boolean localPlayerWon = localPlayerState.getLives() > 0
                && isFinalBossDefeated(gameStateMessage);
        boolean localPlayerLost = !localPlayerWon && localPlayerState.getLives() <= 0;

        if (localPlayerWon || localPlayerLost) {
            if (!endSoundPlayed) {
                if (localPlayerWon) {
                    AudioManager.playWin();
                } else {
                    AudioManager.playLost();
                }
                endSoundPlayed = true;
            }
            AudioManager.stopGameplayAudio();
            rememberAudioState(localPlayerState, bulletCountInRoom, gameStateMessage);
            return;
        }

        if (isClubRoom(localRoomId)) {
            AudioManager.stopMenuMusic();
            AudioManager.stopStreetMusic();
            AudioManager.playClubMusic();
        } else {
            AudioManager.stopMenuMusic();
            AudioManager.stopClubMusic();
            AudioManager.playStreetMusic();
        }

        if (audioStateInitialized) {
            boolean crossedLevelTwoThreshold = previousLocalScore < LEVEL_TWO_SCORE_THRESHOLD
                    && localPlayerState.getScore() >= LEVEL_TWO_SCORE_THRESHOLD;
            boolean crossedLevelThreeThreshold = previousLocalScore < LEVEL_THREE_SCORE_THRESHOLD
                    && localPlayerState.getScore() >= LEVEL_THREE_SCORE_THRESHOLD;
            if (crossedLevelThreeThreshold) {
                triggerStoreUnlockNotification();
            }
            if (crossedLevelTwoThreshold || crossedLevelThreeThreshold) {
                AudioManager.playLevelUp();
            }
            Main mainGame = (Main) game;

            if (mainGame.playerMoney > previousLocalMoney) {
                AudioManager.playMoney();
            }

            boolean localPlayerMoved = Math.abs(localPlayerState.getX() - previousLocalX) > WALK_SOUND_POSITION_EPSILON
                    || Math.abs(localPlayerState.getY() - previousLocalY) > WALK_SOUND_POSITION_EPSILON;
            if (!inputBlocked && localPlayerState.getLives() > 0 && localPlayerMoved) {
                AudioManager.startHeels();
            } else {
                AudioManager.stopHeels();
            }

            if (previousLocalRoomId == localRoomId && bulletCountInRoom > previousBulletCountInRoom) {
                AudioManager.playGunshot();
            }

            Set<Integer> currentEnemyIds = getEnemyIds(gameStateMessage);
            boolean enemyDied = previousEnemyIds
                    .stream()
                    .anyMatch(previousEnemyId -> !currentEnemyIds.contains(previousEnemyId));
            if (enemyDied) {
                AudioManager.playDeath();
            }
        } else {
            AudioManager.stopHeels();
            audioStateInitialized = true;
        }

        rememberAudioState(localPlayerState, bulletCountInRoom, gameStateMessage);
    }

    private PlayerState getLocalPlayerState(GameStateMessage gameStateMessage) {
        if (gameStateMessage.getPlayerStates() == null) {
            return null;
        }

        int localPlayerId = ServerConnection.getInstance().getClient().getID();
        return gameStateMessage.getPlayerStates()
                .stream()
                .filter(playerState -> playerState.getId() == localPlayerId)
                .findFirst()
                .orElse(null);
    }

    private boolean isFinalBossDefeated(GameStateMessage gameStateMessage) {
        BossState bossState = gameStateMessage.getBossState();
        return bossState != null && bossState.getLives() <= 0;
    }

    private int getBulletCountInRoom(GameStateMessage gameStateMessage, int roomId) {
        if (gameStateMessage.getBulletStates() == null) {
            return 0;
        }

        return (int) gameStateMessage.getBulletStates()
                .stream()
                .filter(bulletState -> bulletState.getRoomId() == roomId)
                .count();
    }

    private Set<Integer> getEnemyIds(GameStateMessage gameStateMessage) {
        if (gameStateMessage.getEnemyStates() == null) {
            return new HashSet<>();
        }

        return gameStateMessage.getEnemyStates()
                .stream()
                .map(EnemyState::getId)
                .collect(Collectors.toSet());
    }

    private boolean isClubRoom(int roomId) {
        return roomId == ROOM_GARDEROBE || roomId == ROOM_MAIN_HALL;
    }

    private void rememberAudioState(PlayerState localPlayerState, int bulletCountInRoom,
            GameStateMessage gameStateMessage) {
        previousLocalX = localPlayerState.getX();
        previousLocalY = localPlayerState.getY();
        previousLocalScore = localPlayerState.getScore();
        previousLocalMoney = ((Main) game).playerMoney;
        previousLocalRoomId = localPlayerState.getRoomId();
        previousBulletCountInRoom = bulletCountInRoom;
        previousEnemyIds = getEnemyIds(gameStateMessage);
    }

    private void triggerStoreUnlockNotification() {
        storeUnlockNotificationTimer = STORE_UNLOCK_NOTIFICATION_DURATION;
    }

    private void updateStoreUnlockNotification(float delta) {
        if (storeUnlockNotificationTimer <= 0f) {
            return;
        }

        storeUnlockNotificationTimer = Math.max(0f, storeUnlockNotificationTimer - delta);
    }

    private void triggerBoyAnimation() {
        Player player = getLocalPlayer();
        if (player == null) {
            return;
        }

        float px = player.getX();
        float py = player.getY();
        float pw = player.getCurrentWidth();
        float ph = player.getCurrentHeight();

        float centerX = px + pw / 2f;
        float centerY = py + ph / 2f;

        boyInstances.clear();
        boyInstances.add(new BoyInstance(centerX + 40f, centerY));
        boyInstances.add(new BoyInstance(centerX - 40f, centerY));
        boyInstances.add(new BoyInstance(centerX, centerY + 200f));
        boyInstances.add(new BoyInstance(centerX, centerY - 100f));
        boyInstances.add(new BoyInstance(centerX + 80f, centerY + 400f));
        spawnFlashTimer = FLASH_DURATION;
        endFlashTimer = 0f;
        hallucinationEffectActive = true;
        shakeTime = 0f;
    }

    private void updateScreenEffects(float delta) {
        if (spawnFlashTimer > 0f) {
            spawnFlashTimer -= delta;
            if (spawnFlashTimer < 0f) {
                spawnFlashTimer = 0f;
            }
        }
        if (endFlashTimer > 0f) {
            endFlashTimer -= delta;
            if (endFlashTimer < 0f) {
                endFlashTimer = 0f;
            }
        }
        if (hallucinationEffectActive) {
            shakeTime += delta;
        }
    }

    private void updateBoyAnimation(float delta) {
        Iterator<BoyInstance> it = boyInstances.iterator();
        boolean hadBoys = !boyInstances.isEmpty();

        while (it.hasNext()) {
            BoyInstance boy = it.next();
            boy.time += delta;

            if (boyAnimation.isAnimationFinished(boy.time)) {
                it.remove();
            }
        }

        if (hadBoys && boyInstances.isEmpty()) {
            endFlashTimer = FLASH_DURATION;
            hallucinationEffectActive = false;
        }
    }

    private void renderBoyAnimation() {
        for (BoyInstance boy : boyInstances) {
            TextureRegion frame = boyAnimation.getKeyFrame(boy.time);
            float localShakeX = hallucinationEffectActive
                    ? MathUtils.sin((shakeTime + boy.time) * 18f) * 8f
                    : 0f;
            float localShakeY = hallucinationEffectActive
                    ? MathUtils.cos((shakeTime + boy.time) * 15f) * 6f
                    : 0f;

            spriteBatch.draw(
                    frame,
                    boy.x + localShakeX,
                    boy.y + localShakeY,
                    1, 1);
        }
    }

    private Texture getTextureForItem(Main.ItemType itemType) {
        return switch (itemType) {
            case VODKA -> vodkaTexture;
            case KNIFE -> knifeTexture;
            case GUN -> gunTexture;
            case VITAMINS -> vitaminsTexture;
        };
    }

    private void renderInventory() {
        Main mainGame = (Main) game;
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float invX = (screenWidth - BOTTOM_INVENTORY_BAR_WIDTH) * 0.5f;
        float invY = INVENTORY_BOTTOM_MARGIN;

        spriteBatch.setProjectionMatrix(uiProjection.setToOrtho2D(0, 0, screenWidth, screenHeight));
        spriteBatch.begin();

        spriteBatch.draw(inventoryBarTexture, invX, invY, BOTTOM_INVENTORY_BAR_WIDTH, BOTTOM_INVENTORY_BAR_HEIGHT);
        int visibleItemCount = Math.min(mainGame.inventory.size(), INVENTORY_SLOT_SOURCE_X.length);
        for (int i = 0; i < visibleItemCount; i++) {
            Main.ItemType itemType = mainGame.inventory.keySet().toArray(new Main.ItemType[0])[i];
            Rectangle slotBounds = getInventorySlotBounds(
                    i,
                    invX,
                    invY,
                    inventoryBarTexture,
                    inventorySlotBounds,
                    BOTTOM_INVENTORY_BAR_WIDTH,
                    BOTTOM_INVENTORY_BAR_HEIGHT);

            drawTextureContained(
                    spriteBatch,
                    getTextureForItem(itemType),
                    slotBounds.x + INVENTORY_ITEM_INSET,
                    slotBounds.y + INVENTORY_ITEM_INSET,
                    slotBounds.width - INVENTORY_ITEM_INSET * 2f,
                    slotBounds.height - INVENTORY_ITEM_INSET * 2f);

            int itemCount = mainGame.inventory.get(itemType);

            if (itemCount > 1) {
                inventoryCountFont.draw(
                        spriteBatch,
                        String.valueOf(itemCount),
                        slotBounds.x + slotBounds.width - 18f,
                        slotBounds.y + 22f);
            }
        }

        spriteBatch.end();
    }

    private void handleInventoryClick() {
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            return;
        }
        if (hud.isInputBlocked()) {
            return;
        }

        Main mainGame = (Main) game;

        float invX = (Gdx.graphics.getWidth() - INVENTORY_BAR_WIDTH) * 0.5f;
        float touchX = Gdx.input.getX();
        float touchY = Gdx.graphics.getHeight() - Gdx.input.getY();

        for (int i = 0; i < mainGame.inventory.size(); i++) {
            Main.ItemType itemType = mainGame.inventory.keySet().toArray(new Main.ItemType[0])[i];
            Rectangle slotBounds = getInventorySlotBounds(
                    i,
                    invX,
                    INVENTORY_BOTTOM_MARGIN,
                    inventoryBarTexture,
                    inventorySlotBounds,
                    BOTTOM_INVENTORY_BAR_WIDTH,
                    BOTTOM_INVENTORY_BAR_HEIGHT);

            if (slotBounds.contains(touchX, touchY)) {
                useItem(itemType);
                return;
            }
        }
    }

    private void useItem(Main.ItemType itemType) {
        switch (itemType) {
            case VODKA -> {
                triggerBoyAnimation();
                consumeItem(itemType);
            }
            case VITAMINS -> {
                vitaminsEffectActive = true;
                vitaminsEffectTime = 0f;
                consumeItem(itemType);
            }
            case KNIFE -> {
                UseKnifeMessage useKnifeMessage = new UseKnifeMessage();
                ServerConnection.getInstance().getClient().sendTCP(useKnifeMessage);
                consumeItem(itemType);
            }
            case GUN -> {
                UseGunMessage useGunMessage = new UseGunMessage();
                ServerConnection.getInstance().getClient().sendTCP(useGunMessage);
                consumeItem(itemType);
            }
        }
    }

    private void consumeItem(Main.ItemType itemType) {
        Main mainGame = (Main) game;

        int count = mainGame.inventory.getOrDefault(itemType, 0);

        if (count <= 1) {
            mainGame.inventory.remove(itemType);
        } else {
            mainGame.inventory.put(itemType, count - 1);
        }
    }

    private void renderScreenEffects() {
        if (!hallucinationEffectActive && spawnFlashTimer <= 0f && endFlashTimer <= 0f) {
            return;
        }

        spriteBatch.setProjectionMatrix(uiProjection.setToOrtho2D(
                0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));

        spriteBatch.begin();

        if (hallucinationEffectActive) {
            float offsetX = MathUtils.sin(shakeTime * 20f) * 12f;
            float offsetY = MathUtils.cos(shakeTime * 17f) * 10f;

            spriteBatch.setColor(0.2f, 1f, 0.35f, 0.16f);
            float extra = 200f;
            spriteBatch.draw(
                    whitePixelTexture,
                    -extra + offsetX,
                    -extra + offsetY,
                    Gdx.graphics.getWidth() + extra * 2,
                    Gdx.graphics.getHeight() + extra * 2);

            spriteBatch.setColor(0.1f, 0.8f, 0.25f, 0.08f);
            spriteBatch.draw(
                    whitePixelTexture,
                    -extra - offsetX * 0.6f,
                    -extra - offsetY * 0.6f,
                    Gdx.graphics.getWidth() + extra * 2,
                    Gdx.graphics.getHeight() + extra * 2);
        }

        if (spawnFlashTimer > 0f) {
            float alpha = spawnFlashTimer / FLASH_DURATION;
            spriteBatch.setColor(1f, 1f, 1f, alpha * 0.95f);
            spriteBatch.draw(
                    whitePixelTexture,
                    0,
                    0,
                    Gdx.graphics.getWidth(),
                    Gdx.graphics.getHeight());
        }

        if (endFlashTimer > 0f) {
            float alpha = endFlashTimer / FLASH_DURATION;
            spriteBatch.setColor(1f, 1f, 1f, alpha * 0.95f);
            spriteBatch.draw(
                    whitePixelTexture,
                    0,
                    0,
                    Gdx.graphics.getWidth(),
                    Gdx.graphics.getHeight());
        }

        spriteBatch.setColor(1f, 1f, 1f, 1f);
        spriteBatch.end();
    }

    private void renderStoreUnlockNotification() {
        if (storeUnlockNotificationTimer <= 0f) {
            return;
        }

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float alpha = MathUtils.clamp(storeUnlockNotificationTimer / 0.75f, 0f, 1f);

        storeUnlockNotificationLayout.setText(storeUnlockNotificationFont, STORE_UNLOCK_NOTIFICATION_TITLE);
        float titleWidth = storeUnlockNotificationLayout.width;
        storeUnlockNotificationLayout.setText(storeUnlockNotificationFont, STORE_UNLOCK_NOTIFICATION_BODY);
        float bodyWidth = storeUnlockNotificationLayout.width;

        float windowWidth = Math.max(STORE_UNLOCK_NOTIFICATION_MIN_WIDTH, Math.max(titleWidth, bodyWidth) + 100f);
        float windowHeight = windowWidth * escWindowTexture.getHeight() / escWindowTexture.getWidth();
        float windowX = screenWidth - windowWidth - STORE_UNLOCK_NOTIFICATION_MARGIN;
        float windowY = screenHeight - windowHeight - STORE_UNLOCK_NOTIFICATION_MARGIN;
        float innerX = windowX + windowWidth * 0.045f;
        float innerY = windowY + windowHeight * 0.055f;
        float innerWidth = windowWidth * 0.91f;
        float innerHeight = windowHeight * 0.89f;
        float titleX = windowX + (windowWidth - titleWidth) * 0.5f;
        float titleY = windowY + windowHeight * 0.59f;
        float bodyX = windowX + (windowWidth - bodyWidth) * 0.5f;
        float bodyY = windowY + windowHeight * 0.43f;

        spriteBatch.setProjectionMatrix(uiProjection.setToOrtho2D(0, 0, screenWidth, screenHeight));
        spriteBatch.begin();
        spriteBatch.setColor(1f, 1f, 1f, 1f);
        spriteBatch.draw(escWindowTexture, windowX, windowY, windowWidth, windowHeight);
        spriteBatch.setColor(0.98f, 0.18f, 0.78f, 0.30f * alpha);
        spriteBatch.draw(whitePixelTexture, innerX, innerY, innerWidth, innerHeight);
        spriteBatch.setColor(Color.WHITE);

        drawStoreUnlockNotificationTitle(spriteBatch, titleX, titleY, alpha);
        storeUnlockNotificationFont.setColor(1f, 0.97f, 1f, alpha);
        storeUnlockNotificationFont.draw(spriteBatch, STORE_UNLOCK_NOTIFICATION_BODY, bodyX, bodyY);
        storeUnlockNotificationFont.setColor(Color.WHITE);

        spriteBatch.end();
    }

    private void drawStoreUnlockNotificationTitle(SpriteBatch batch, float textX, float textY, float alpha) {
        storeUnlockNotificationFont.setColor(1f, 0.08f, 0.76f, 0.18f * alpha);
        for (int offset = 6; offset >= 2; offset -= 2) {
            storeUnlockNotificationFont.draw(batch, STORE_UNLOCK_NOTIFICATION_TITLE, textX - offset * 0.35f,
                    textY + offset * 0.2f);
            storeUnlockNotificationFont.draw(batch, STORE_UNLOCK_NOTIFICATION_TITLE, textX + offset * 0.35f,
                    textY - offset * 0.2f);
        }

        storeUnlockNotificationFont.setColor(0.50f, 1f, 0.98f, 0.50f * alpha);
        storeUnlockNotificationFont.draw(batch, STORE_UNLOCK_NOTIFICATION_TITLE, textX - 1.5f, textY + 1.5f);
        storeUnlockNotificationFont.setColor(1f, 0.67f, 0.92f, 0.95f * alpha);
        storeUnlockNotificationFont.draw(batch, STORE_UNLOCK_NOTIFICATION_TITLE, textX + 1f, textY - 1f);
        storeUnlockNotificationFont.setColor(1f, 0.97f, 1f, alpha);
        storeUnlockNotificationFont.draw(batch, STORE_UNLOCK_NOTIFICATION_TITLE, textX, textY);
    }

    private Player getLocalPlayer() {
        return arena.getLocalPlayer();
    }

    private void renderVitaminsShader() {
        if (!vitaminsEffectActive) {
            return;
        }

        vitaminsShader.bind();
        vitaminsShader.setUniformf("time", vitaminsEffectTime);

        float mouseXNormalized = (float) Gdx.input.getX() / Gdx.graphics.getWidth();
        float mouseYNormalized = 1f - (float) Gdx.input.getY() / Gdx.graphics.getHeight();

        vitaminsShader.setUniformf("mouse", mouseXNormalized, mouseYNormalized);
        vitaminsShader.setUniformf("resolution",
                (float) Gdx.graphics.getWidth(),
                (float) Gdx.graphics.getHeight());

        fullscreenQuad.render(vitaminsShader, GL20.GL_TRIANGLES);
    }

    private void renderGunShader() {
        if (!gunEffectActive) {
            return;
        }

        gunShader.bind();
        gunShader.setUniformf("time", gunEffectTime);
        gunShader.setUniformf("resolution",
                (float) Gdx.graphics.getWidth(),
                (float) Gdx.graphics.getHeight());

        gunShader.setUniformf("mouse", 0f, 0f);

        fullscreenQuad.render(gunShader, GL20.GL_TRIANGLES);
    }

    private Rectangle getInventorySlotBounds(int slotIndex, float barX, float barY, Texture barTexture,
            Rectangle target, float barWidth, float barHeight) {
        float scaleX = barWidth / barTexture.getWidth();
        float scaleY = barHeight / barTexture.getHeight();
        target.set(
                barX + INVENTORY_SLOT_SOURCE_X[slotIndex] * scaleX,
                barY + INVENTORY_SLOT_SOURCE_Y * scaleY,
                INVENTORY_SLOT_SOURCE_WIDTH[slotIndex] * scaleX,
                INVENTORY_SLOT_SOURCE_HEIGHT * scaleY);
        return target;
    }

    private void drawTextureContained(SpriteBatch batch, Texture texture, float x, float y, float boxWidth,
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
        batch.draw(texture, drawX, drawY, drawWidth, drawHeight);
    }

    private void handleShopButtonClick() {
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            return;
        }

        float mouseX = Gdx.input.getX();
        float mouseY = Gdx.graphics.getHeight() - Gdx.input.getY();

        if (shopButtonBounds.contains(mouseX, mouseY)) {
            AudioManager.playButton();
            showShop = true;
            shopPage = 0;
        }
    }

    private void renderShopWindow(float windowX, float windowY, float windowWidth, float windowHeight) {
        if (showShop) {
            // Render semi-transparent overlay
            spriteBatch.setColor(0f, 0f, 0f, 0.5f); // Black with 50% opacity
            spriteBatch.draw(whitePixelTexture, 0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            spriteBatch.setColor(1f, 1f, 1f, 1f); // Reset color to default
        }

        float w = SHOP_FRAME_WIDTH;
        float h = SHOP_FRAME_HEIGHT;

        float frameX = windowX + (windowWidth - w) / 2f;
        float frameY = windowY + (windowHeight - h) / 2f;

        spriteBatch.draw(shopFrameTexture, frameX, frameY, w, h);

        float cancelX = frameX + w - SHOP_CANCEL_WIDTH - 70f;
        float cancelY = frameY + h - SHOP_CANCEL_HEIGHT - 50f;
        spriteBatch.draw(cancelButtonTexture, cancelX, cancelY, SHOP_CANCEL_WIDTH, SHOP_CANCEL_HEIGHT);

        float startX = frameX + 310f;
        float startY = frameY + h - SHOP_ITEM_HEIGHT - 90f;
        int startIndex = shopPage * SHOP_ITEMS_PER_PAGE;

        for (int i = 0; i < SHOP_ITEMS_PER_PAGE; i++) {
            int itemIndex = startIndex + i;
            if (itemIndex >= shopItems.length) {
                break;
            }

            float itemX = startX + i * (SHOP_ITEM_WIDTH + SHOP_ITEM_SPACING);
            spriteBatch.draw(shopItems[itemIndex], itemX, startY, SHOP_ITEM_WIDTH, SHOP_ITEM_HEIGHT);

            if (isKnifeLocked(itemIndex)) {
                spriteBatch.draw(lockTexture, itemX, startY, SHOP_ITEM_WIDTH, SHOP_ITEM_HEIGHT);
                drawLockedItemMessage(itemX, startY, SHOP_ITEM_WIDTH, SHOP_ITEM_HEIGHT);
            }

            float buyX = itemX + 60f;
            float buyY = startY + SHOP_ITEM_HEIGHT - SHOP_BUY_HEIGHT - 370f;
            spriteBatch.draw(buyButtonTexture, buyX, buyY, SHOP_BUY_WIDTH, SHOP_BUY_HEIGHT);
            String priceText = shopItemPrices[itemIndex] + " money";
            drawShopPrice(priceText, buyX + SHOP_BUY_WIDTH * 0.5f, buyY + SHOP_BUY_HEIGHT + 24f);
        }

        renderShopMessage(frameX, frameY, w);

        float arrowX = frameX + w - SHOP_ARROW_WIDTH - 30f;
        float arrowY = frameY + h / 2f - SHOP_ARROW_HEIGHT / 2f;
        spriteBatch.draw(arrowRightTexture, arrowX, arrowY, SHOP_ARROW_WIDTH, SHOP_ARROW_HEIGHT);
    }

    private void handleShopWindowInput(float windowX, float windowY, float windowWidth, float windowHeight) {
        if (!showShop) {
            return;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            showShop = false;
            return;
        }

        if (!Gdx.input.justTouched()) {
            return;
        }

        float touchX = Gdx.input.getX();
        float touchY = Gdx.graphics.getHeight() - Gdx.input.getY();

        float w = SHOP_FRAME_WIDTH;
        float h = SHOP_FRAME_HEIGHT;

        float frameX = windowX + (windowWidth - w) / 2f;
        float frameY = windowY + (windowHeight - h) / 2f;

        float startX = frameX + 310f;
        float startY = frameY + h - SHOP_ITEM_HEIGHT - 90f;

        float cancelX = frameX + w - SHOP_CANCEL_WIDTH - 70f;
        float cancelY = frameY + h - SHOP_CANCEL_HEIGHT - 50f;
        if (touchX >= cancelX && touchX <= cancelX + SHOP_CANCEL_WIDTH
                && touchY >= cancelY && touchY <= cancelY + SHOP_CANCEL_HEIGHT) {
            AudioManager.playButton();
            showShop = false;
            return;
        }

        int startIndex = shopPage * SHOP_ITEMS_PER_PAGE;

        for (int i = 0; i < SHOP_ITEMS_PER_PAGE; i++) {
            int itemIndex = startIndex + i;
            if (itemIndex >= shopItems.length) {
                break;
            }

            float itemX = startX + i * (SHOP_ITEM_WIDTH + SHOP_ITEM_SPACING);
            float buyX = itemX + 60f;
            float buyY = startY + SHOP_ITEM_HEIGHT - SHOP_BUY_HEIGHT - 370f;

            if (touchX >= buyX && touchX <= buyX + SHOP_BUY_WIDTH
                    && touchY >= buyY && touchY <= buyY + SHOP_BUY_HEIGHT) {
                AudioManager.playButton();

                if (isKnifeLocked(itemIndex)) {
                    System.out.println("Knife is locked until level 3");
                    return;
                }

                Main mainGame = (Main) game;

                int itemPrice = shopItemPrices[itemIndex];
                int playerMoney = mainGame.playerMoney;

                if (playerMoney < itemPrice) {
                    showShopMessage("Not enough money");
                    System.out.println("Not enough money");
                    return;
                }

                if (pendingPurchaseItemIndex != -1) {
                    return;
                }

                if (mainGame.inventory.size() >= Main.MAX_INVENTORY_SIZE
                        && !mainGame.inventory.containsKey(shopItemTypes[itemIndex])) {
                    showShopMessage("Inventory is full");
                    System.out.println("Inventory is full");
                    return;
                }

                pendingPurchaseItemIndex = itemIndex;

                PurchaseRequestMessage purchaseRequest = new PurchaseRequestMessage();
                purchaseRequest.setItemIndex(itemIndex);
                ServerConnection.getInstance().getClient().sendTCP(purchaseRequest);
                mainGame.playerMoney -= itemPrice;
                previousLocalMoney = mainGame.playerMoney;
                purchaseSyncGuardTimer = 0.5f;
                return;
            }
        }

        float arrowX = frameX + w - SHOP_ARROW_WIDTH - 30f;
        float arrowY = frameY + h / 2f - SHOP_ARROW_HEIGHT / 2f;
        if (touchX >= arrowX && touchX <= arrowX + SHOP_ARROW_WIDTH
                && touchY >= arrowY && touchY <= arrowY + SHOP_ARROW_HEIGHT) {
            AudioManager.playButton();
            int maxPage = (shopItems.length - 1) / SHOP_ITEMS_PER_PAGE;
            shopPage++;
            if (shopPage > maxPage) {
                shopPage = 0;
            }
        }
    }

    private boolean isKnifeLocked(int itemIndex) {
        return shopItemTypes[itemIndex] == Main.ItemType.KNIFE && getPlayerLevel() < 3;
    }

    private void drawLockedItemMessage(float itemX, float itemY, float itemWidth, float itemHeight) {
        drawCenteredShopText("Reach level 3", itemX, itemY + itemHeight * 0.58f, itemWidth);
        drawCenteredShopText("first", itemX, itemY + itemHeight * 0.48f, itemWidth);
    }

    private void drawCenteredShopText(String text, float itemX, float baselineY, float itemWidth) {
        GlyphLayout textLayout = new GlyphLayout(shopPriceFont, text);
        float textX = itemX + (itemWidth - textLayout.width) * 0.5f;
        Color previousColor = new Color(shopPriceFont.getColor());

        shopPriceFont.setColor(0f, 0f, 0f, 0.9f);
        shopPriceFont.draw(spriteBatch, text, textX + 2f, baselineY - 2f);
        shopPriceFont.setColor(1f, 1f, 1f, 1f);
        shopPriceFont.draw(spriteBatch, text, textX, baselineY);
        shopPriceFont.setColor(previousColor);
    }

    private void handlePurchaseResult(PurchaseResultMessage result) {
        Main mainGame = (Main) game;
        mainGame.playerMoney = result.getMoney();
        previousLocalMoney = result.getMoney();
        pendingPurchaseItemIndex = -1;

        if (!result.isAccepted()) {
            showShopMessage("Not enough money");
            System.out.println("Purchase rejected");
            return;
        }

        int itemIndex = result.getItemIndex();
        if (itemIndex < 0 || itemIndex >= shopItemTypes.length) {
            return;
        }

        mainGame.inventory.merge(shopItemTypes[itemIndex], 1, Integer::sum);
        AudioManager.playMoney();
        purchaseSyncGuardTimer = 0.5f;
        System.out.println("Bought: " + shopItemNames[itemIndex]);
    }

    private void showShopMessage(String message) {
        shopMessage = message;
        shopMessageTimer = 2f;
    }

    private void updateShopMessage(float delta) {
        if (shopMessageTimer <= 0f) {
            return;
        }

        shopMessageTimer = Math.max(0f, shopMessageTimer - delta);
        if (shopMessageTimer == 0f) {
            shopMessage = "";
        }
    }

    private void renderShopMessage(float frameX, float frameY, float frameWidth) {
        if (shopMessageTimer <= 0f || shopMessage.isBlank()) {
            return;
        }

        GlyphLayout messageLayout = new GlyphLayout(shopPriceFont, shopMessage);
        float textX = frameX + (frameWidth - messageLayout.width) * 0.5f;
        float baselineY = frameY + 130f;
        float alpha = Math.min(1f, shopMessageTimer);
        Color previousColor = new Color(shopPriceFont.getColor());

        shopPriceFont.setColor(0f, 0f, 0f, 0.9f * alpha);
        shopPriceFont.draw(spriteBatch, shopMessage, textX + 3f, baselineY - 3f);
        shopPriceFont.setColor(1f, 0.05f, 0.14f, alpha);
        shopPriceFont.draw(spriteBatch, shopMessage, textX, baselineY);
        shopPriceFont.setColor(previousColor);
    }

    private void drawShopPrice(String priceText, float centerX, float baselineY) {
        GlyphLayout priceLayout = new GlyphLayout(shopPriceFont, priceText);
        float textX = centerX - priceLayout.width * 0.5f;
        Color previousColor = new Color(shopPriceFont.getColor());

        shopPriceFont.setColor(0f, 0f, 0f, 0.85f);
        shopPriceFont.draw(spriteBatch, priceText, textX + 2f, baselineY - 2f);
        shopPriceFont.setColor(1f, 1f, 1f, 1f);
        shopPriceFont.draw(spriteBatch, priceText, textX, baselineY);
        shopPriceFont.setColor(previousColor);
    }

    private int getPlayerLevel() {
        Main mainGame = (Main) game;

        if (mainGame.playerScore >= LEVEL_THREE_SCORE_THRESHOLD) {
            return 3;
        }

        return 1;
    }
}
