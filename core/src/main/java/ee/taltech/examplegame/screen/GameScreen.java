package ee.taltech.examplegame.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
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
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import message.UseKnifeMessage;

import ee.taltech.examplegame.Main;
import ee.taltech.examplegame.game.Player;
import java.util.ArrayList;
import java.util.Iterator;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;

public class GameScreen extends ScreenAdapter {
    private static final float INVENTORY_BAR_WIDTH = 220f; // Reverted to original size
    private static final float INVENTORY_BOTTOM_MARGIN = 28f;
    private static final float INVENTORY_SLOT_SOURCE_Y = 102f;
    private static final float INVENTORY_SLOT_SOURCE_HEIGHT = 310f;
    private static final float INVENTORY_ITEM_INSET = 2f;
    private static final float[] INVENTORY_SLOT_SOURCE_X = { 118f, 502f, 886f, 1272f };
    private static final float[] INVENTORY_SLOT_SOURCE_WIDTH = { 291f, 293f, 301f, 305f };

    private static final float PINK_INVENTORY_BAR_WIDTH = 600f;
    private static final float PINK_INVENTORY_BAR_HEIGHT = 200f;
    private static final float BOTTOM_INVENTORY_BAR_WIDTH = 220f;
    private static final float BOTTOM_INVENTORY_BAR_HEIGHT = 70f;

    private final Game game;
    private final GameStateManager gameStateManager;
    private final PlayerInputManager playerInputManager;

    private final SpriteBatch spriteBatch;
    private final Arena arena;
    private final Hud hud;
    private final ChatInputController chatInputController;
    private final InputMultiplexer inputMultiplexer;
    private final Matrix4 uiProjection = new Matrix4();
    private final Rectangle inventorySlotBounds = new Rectangle();
    private GameStateMessage pausedGameState;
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

    // Add a new texture for the pink window
    private final Texture escWindowTexture;

    /**
     * Initialize new GameScreen, where the main gameplay happens.
     *
     * @param game Current game instance, used for navigating between screens, for
     *             example GameScreen -> TitleScreen
     */
    public GameScreen(Game game) {
        this.game = game;
        gameStateManager = new GameStateManager(); // receives game state from the server
        playerInputManager = new PlayerInputManager(); // listens for user input and sends it to the server
        spriteBatch = new SpriteBatch(); // where all the content is rendered
        arena = new Arena(); // manages players and bullets
        hud = new Hud(spriteBatch); // info overlay
        chatInputController = new ChatInputController();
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

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(1f, 1f, 1f, 1f);
        pixmap.fill();
        whitePixelTexture = new Texture(pixmap);
        pixmap.dispose();

        // Add the keyDown method to the inputMultiplexer
        inputMultiplexer.addProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.E) {
                    pinkWindowVisible = !pinkWindowVisible;
                    return true;
                }
                return false;
            }
        });

        // Initialize the escWindowTexture
        escWindowTexture = new Texture("sprites/esc_window.png");
    }

    /**
     * Render a new frame.
     *
     * @param delta time since rendering the previous frame
     */
    @Override
    public void render(float delta) {
        super.render(delta);
        if (pinkWindowVisible) {
            spriteBatch.begin();
            float windowWidth = Gdx.graphics.getWidth() * 0.5f;
            float windowHeight = Gdx.graphics.getHeight() * 0.5f;
            float windowX = (Gdx.graphics.getWidth() - windowWidth) / 2;
            float windowY = (Gdx.graphics.getHeight() - windowHeight) / 2;

            // Draw the pink screen
            spriteBatch.draw(escWindowTexture, windowX, windowY, windowWidth, windowHeight);

            // Render the inventory bar
            float inventoryBarX = windowX + (windowWidth - PINK_INVENTORY_BAR_WIDTH) / 2;
            float inventoryBarY = windowY + windowHeight * 0.05f; // Previously 0.25f
            // Updated to use PINK_INVENTORY_BAR_HEIGHT
            spriteBatch.draw(inventoryBarTexture, inventoryBarX, inventoryBarY, PINK_INVENTORY_BAR_WIDTH, PINK_INVENTORY_BAR_HEIGHT);

            // Render items in the inventory
            Main mainGame = (Main) game;
            int visibleItemCount = Math.min(mainGame.inventory.size(), INVENTORY_SLOT_SOURCE_X.length);
            for (int i = 0; i < visibleItemCount; i++) {
                Rectangle slotBounds = getInventorySlotBounds(i, inventoryBarX, inventoryBarY, inventoryBarTexture, inventorySlotBounds, PINK_INVENTORY_BAR_WIDTH, PINK_INVENTORY_BAR_HEIGHT);
                drawTextureContained(
                    spriteBatch,
                    getTextureForItem(mainGame.inventory.get(i)),
                    slotBounds.x + INVENTORY_ITEM_INSET,
                    slotBounds.y + INVENTORY_ITEM_INSET,
                    slotBounds.width - INVENTORY_ITEM_INSET * 2f,
                    slotBounds.height - INVENTORY_ITEM_INSET * 2f
                );
            }

            spriteBatch.end();
            return; // Skip game rendering when pink window is visible
        }

        // clear the screen
        Gdx.gl.glClearColor(192 / 255f, 192 / 255f, 192 / 255f, 1); // to get that win 95 look
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        if (handleOverlayInput()) {
            return;
        }

        GameStateMessage latestGameState = gameStateManager.getLatestGameStateMessage();
        GameStateMessage currentGameState = latestGameState;

        Main mainGame = (Main) game;

        latestGameState.getPlayerStates().stream()
                .filter(playerState -> playerState.getId() == ServerConnection.getInstance().getClient().getID())
                .findFirst()
                .ifPresent(playerState -> mainGame.playerScore = playerState.getScore());

        if (hud.isBlockingOverlayVisible()) {
            if (pausedGameState == null) {
                pausedGameState = latestGameState;
            }
            currentGameState = pausedGameState;
        } else {
            pausedGameState = null;
            arena.update(currentGameState); // update players' and bullets' positions
            if (!chatInputController.isActive() && !hud.isInfoOverlayVisible()) {
                playerInputManager.handleMovementInput(); // send player movement info to server
                playerInputManager.handleShootingInput(arena);
            }
        }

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

        // render players and bullets onto the screen
        spriteBatch.begin();
        arena.render(spriteBatch); // all spriteBatch rendering should occur between .begin() and .end()
        renderBoyAnimation();
        spriteBatch.end();
        handleInventoryClick();
        renderInventory();
        renderScreenEffects();
        renderVitaminsShader();
        renderGunShader();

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
        escWindowTexture.dispose();
        hud.dispose();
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
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(inputMultiplexer);
        super.show();
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == inputMultiplexer) {
            Gdx.input.setInputProcessor(null);
        }
        super.hide();
    }

    private void triggerBoyAnimation() {
        Player player = getLocalPlayer();
        if (player == null)
            return;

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
        // Updated to use BOTTOM_INVENTORY_BAR_HEIGHT
        spriteBatch.draw(inventoryBarTexture, invX, invY, BOTTOM_INVENTORY_BAR_WIDTH, BOTTOM_INVENTORY_BAR_HEIGHT);
        int visibleItemCount = Math.min(mainGame.inventory.size(), INVENTORY_SLOT_SOURCE_X.length);
        for (int i = 0; i < visibleItemCount; i++) {
            Rectangle slotBounds = getInventorySlotBounds(i, invX, invY, inventoryBarTexture, inventorySlotBounds, BOTTOM_INVENTORY_BAR_WIDTH, BOTTOM_INVENTORY_BAR_HEIGHT);
            drawTextureContained(
                    spriteBatch,
                    getTextureForItem(mainGame.inventory.get(i)),
                    slotBounds.x + INVENTORY_ITEM_INSET,
                    slotBounds.y + INVENTORY_ITEM_INSET,
                    slotBounds.width - INVENTORY_ITEM_INSET * 2f,
                    slotBounds.height - INVENTORY_ITEM_INSET * 2f);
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

        int visibleItemCount = Math.min(mainGame.inventory.size(), INVENTORY_SLOT_SOURCE_X.length);
        for (int i = 0; i < visibleItemCount; i++) {
            Rectangle slotBounds = getInventorySlotBounds(i, invX, INVENTORY_BOTTOM_MARGIN, inventoryBarTexture, inventorySlotBounds, BOTTOM_INVENTORY_BAR_WIDTH, BOTTOM_INVENTORY_BAR_HEIGHT);
            if (slotBounds.contains(touchX, touchY)) {
                useItem(mainGame.inventory.get(i), i);
                return;
            }
        }
    }

    private void useItem(Main.ItemType itemType, int index) {
        Main mainGame = (Main) game;

        switch (itemType) {
            case VODKA -> {
                triggerBoyAnimation();
                mainGame.inventory.remove(index);
            }
            case VITAMINS -> {
                vitaminsEffectActive = true;
                vitaminsEffectTime = 0f;
                mainGame.inventory.remove(index);
            }
            case KNIFE -> {
                UseKnifeMessage useKnifeMessage = new UseKnifeMessage();
                ServerConnection.getInstance().getClient().sendTCP(useKnifeMessage);
                mainGame.inventory.remove(index);
            }
            case GUN -> {
                gunEffectActive = true;
                gunEffectTime = 0f;
                mainGame.inventory.remove(index);
            }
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
}
