package ee.taltech.examplegame.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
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
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.utils.Array;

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
    private Texture[] playerAnimationTextures;
    private Animation<TextureRegion> playerAnimation;
    private float playerAnimationTime = 0f;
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
    private final SettingsOverlay settingsOverlay = new SettingsOverlay(null);
    private final InfoOverlay infoOverlay = new InfoOverlay();
    private final Rectangle storyCancelBounds = new Rectangle();
    private OverlayState overlayState = OverlayState.HIDDEN;

    // stiry
    private ImageButton myStoryActor;
    private Texture myStoryTexture;
    private Texture[] storyTextures;
    private String[] storyTexts;
    private int currentStoryIndex = 0;
    private final Rectangle storyArrowBounds = new Rectangle();
    private boolean storyVisible = false;
    private float storyTextTime = 0f;
    private final BitmapFont storyFont = getCinzelFont(20);

    public LobbyScreen(Game game) {
        this.game = game;

        batch = new SpriteBatch();
        myStoryTexture = new Texture("sprites/myStory.png");
        storyTextures = new Texture[] {
                new Texture("sprites/maliska1.png"),
                new Texture("sprites/maliska2.png"),
                new Texture("sprites/maliska3.png"),
                new Texture("sprites/soska.png"),
                new Texture("sprites/maliskaboss.png")
        };
        storyTexts = new String[] {

                """
                                        SHLUZA

                        At school, Shluza was a living
                        joke to everyone.
                        Too fat. Too slow. Too weird.
                        Kids laughed at her every single day
                        like it was their favorite hobby.

                        They recorded her on their phones.
                        Pushed her in the hallways.
                        Shouted disgusting nicknames
                        at her from behind.

                        Eventually, Shluza started believing
                        they were right.

                        She hated her body.
                        Hated her reflection.
                        Hated the thought of waking up
                        and seeing those faces again.

                        One night, after an especially horrible day,
                        Cold. Angry. Broken.

                        That was when she saw the club.
                        A neon sign burned bright pink in the darkness:
                        “GIRLS PLAY OR DIE”
                        Shluza walked inside just to get drunk
                        and forget everything for one night.

                        The music hit like an earthquake.
                        The air was heavy with smoke, perfume, alcohol.

                        She sat alone at the bar until
                        she heard laughter.
                        That laugh.
                        At the next table were the same girls
                        who used to bully her back in school.
                        Beautiful. Loud. Drunk.

                        They recognized her immediately.

                        They started laughing again.
                        Throwing insults again.
                        One of them even spilled alcohol
                        on her and said:

                        “You’re still just pathetic.”

                        And something inside Shluza snapped.

                        But this time, she didn’t cry.

                        For the first time in her life,
                        she fought back.
                        First with words.
                        Then with fists.

                        The whole club went silent.
                        The music kept playing,
                        but everyone was watching her.

                        Shluza fought like someone
                        who had nothing left to lose.
                        That night, she realized one thing:
                        fear disappears when the pain becomes too heavy.

                        After that, everything changed.

                        She started living inside the club.
                        Training.
                        Learning how to become dangerous.
                        People destroyed the old Shluza.

                        The club created a new one.
                        Now, when people hear her name in the neon darkness,
                        nobody laughs anymore.
                        Because Shluza became the strongest player in the club.
                        And the most terrifying person in the room.
                                                """,

                """
                                        SHLUMBA

                        Shlumba never tried to be perfect.

                        She knew she didn’t look
                        like the girls from magazine covers.
                        She never starved herself
                        for other people’s approval.
                        She never hid her body under
                        oversized clothes.

                        Yeah, she was big.
                        So what?

                        “Why the hell do you even care?”
                        That was her favorite phrase.

                        While other girls wasted their lives
                        trying to please everyone around them,
                        Shlumba learned something else:
                        how to be real.

                        She always helped people who were being bullied.
                        Protected the weak.
                        And never laughed at someone else’s pain.

                        But the world was still cruel to her.

                        People on the streets looked at her with mockery.
                        The internet was filled with hateful comments.
                        Men either fetishized her or acted
                        like she didn’t exist at all.

                        But Shlumba never broke.
                        She just became angrier.
                        One rainy night, she saw that same club.
                        Pink neon lights glowed through the fog:

                        “GIRLS ♥ PLAY OR DIE”

                        Bass shook the pavement beneath her feet.
                        Shlumba walked inside with her head held high.
                        And for the first time in her life,
                        she felt like she belonged somewhere.

                        Inside were girls with scars.
                        Former criminals.
                        Broken people.
                        The ones society threw away like trash.

                        But inside the club,
                        nobody asked how beautiful you were.

                        They asked something else:

                        “Can you survive?”

                        Shlumba could.

                        Very quickly, people realized
                        that behind her calm personality
                        was something terrifying.

                        She wasn’t afraid of pain.
                        Wasn’t afraid of blood.
                        Wasn’t afraid of anyone.

                        Whenever fights started inside the club,
                        Shlumba walked forward like
                        she was dancing to the sound of gunshots.
                        Over time, she became a legend.

                        People said Shlumba could
                        silence an entire room with a single stare.
                        That behind her kindness lived a real monster.
                        That if someone touched her friends,
                        the whole club would turn red before morning.

                        But Shlumba only laughed.
                        Because she still didn’t care
                        whether anyone thought she was beautiful.

                        She already knew her own worth.
                                                """,

                """
                                        SHALASHA

                        Shalasha was the main bitch of the club.

                        Not the kindest one.
                        Not the calmest one.
                        But definitely the most dangerous.

                        She used to live in a
                        filthy apartment on the edge of the city,
                        where the walls smelled like cigarettes
                        and nobody believed in the future anymore.
                        She didn’t have rich parents.
                        Didn’t have a beautiful life.
                        Didn’t have anyone
                        who could pull her out of the dirt.

                        Everyone around her said she would end up ruined.

                        And Shalasha remembered every word.

                        She grew up surrounded by fights, alcohol.
                        Very early in life, she learned one thing:

                        if you’re weak, people will eat you alive.

                        So Shalasha decided to become
                        the person others feared.
                        She worked nights.
                        Fought.
                        Manipulated.
                        Survived however she could.

                        And one day, fate brought her to that same club.
                        “GIRLS PLAY OR DIE”
                        The neon lights hit her face like
                        the city itself was whispering:

                        “Either rise… or die.”

                        Shalasha walked inside without fear.
                        And she never came out the same again.
                        The club turned her into a queen.

                        Now people spoke her name in whispers.
                        Security obeyed her without questions.
                        Even the craziest players in the club
                        avoided looking into her eyes for too long.

                        And those stupid girls who used to
                        stand around laughing at others?

                        Now they weren’t even worth the
                        dirt beneath her heel.

                        Shalasha looked down at them with a cold smile,
                        like they were dust under expensive boots.

                        Because while they wasted their
                        lives on gossip and fake attitude,
                        she was building an empire.

                        She climbed from dirt to royalty.

                        With her own hands.
                        Her own rage.
                        Her own cruelty.

                        And everyone in the city knew one thing:

                        if Shalasha walked into a room,
                        that room belonged to her now.
                                                """,

                """
                                        STACY

                        Stacy was born into luxury.

                        A huge house.
                        Expensive cars.
                        Designer clothes.
                        Rich parents ready
                        to buy her anything she wanted.

                        Since childhood, she never had
                        to fight for her place in the world.
                        Money solved every problem for her.

                        If Stacy wanted a new appearance,
                        surgeries were paid for instantly.
                        If she wanted attention,
                        people fell for her face,
                        her outfits, and her fake smile.

                        She grew up believing she was better
                        than everyone else.

                        But inside, Stacy was empty.

                        She never achieved anything on her own.
                        Never understood real pain,
                        fear, or what it meant to survive.
                        Everything she had was built by other people.

                        And the prettier she tried to become
                        on the outside, the uglier she became inside.

                        You could feel it in everything.

                        In her cold eyes.
                        In the way she looked down on people.
                        In her laugh filled with poison.

                        Stacy loved humiliating other
                        girls because only around someone else’s
                        pain did she feel superior.

                        She especially hated the girls from the club.

                        The ones who survived without rich parents.
                        Without plastic surgery.
                        Without rich men standing behind them.

                        But Stacy had one problem:

                        underneath all that expensive perfection,
                        there was nothing real.

                        No personality.
                        No strength.
                        No soul.

                        She was just a beautiful picture
                        that started cracking the moment reality hit her.

                        And people in the club could see it.

                        To them, Stacy was not a queen.
                        She was just another empty doll in expensive heels.

                        Nobody.
                                                """,
                """
                                        BOSS LENA

                        Good luck trying to survive your own past.
                                                """
        };
        storyFont.setColor(Color.WHITE);
        shopPriceFont.setColor(Color.WHITE);
        background = new Texture("sprites/sexLobby.jpg");
        playerAnimationTextures = new Texture[17];
        Array<TextureRegion> playerFrames = new Array<>();

        for (int i = 1; i <= 17; i++) {
            Texture texture = new Texture("sprites/myGirl/" + i + ".png");
            playerAnimationTextures[i - 1] = texture;
            playerFrames.add(new TextureRegion(texture));
        }

        playerAnimation = new Animation<>(0.15f, playerFrames);
        playerAnimation.setPlayMode(Animation.PlayMode.LOOP_PINGPONG);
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
                1, // KNIFE
                10, // GUN
                5, // VODKA
                8, // VITAMINS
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
                currentStoryIndex = 0;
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
        if (storyVisible && Gdx.input.justTouched()) {
            float touchX = Gdx.input.getX();
            float touchY = Gdx.graphics.getHeight() - Gdx.input.getY();

            if (storyCancelBounds.contains(touchX, touchY)) {
                AudioManager.playButton();
                storyVisible = false;
                updateStageTouchables();
                return;
            }

            if (storyArrowBounds.contains(touchX, touchY)) {
                AudioManager.playButton();
                currentStoryIndex++;

                if (currentStoryIndex >= storyTextures.length) {
                    currentStoryIndex = 0;
                }

                storyTextTime = 0f;
            }
        }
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
        playerAnimationTime += delta;
        TextureRegion currentPlayerFrame = playerAnimation.getKeyFrame(playerAnimationTime);
        if (storyVisible) {
            storyTextTime += delta;
        }

        float playerWidth = 400;
        float playerHeight = 800;

        float x = Gdx.graphics.getWidth() / 2f - playerWidth / 2f;
        float y = -55f;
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

            batch.draw(currentPlayerFrame,
                    x - glowSize / 2, y - glowSize / 2,
                    playerWidth + glowSize,
                    playerHeight + glowSize);
        }

        batch.setColor(1f, 1f, 1f, 1f);
        batch.draw(currentPlayerFrame, x, y, playerWidth, playerHeight);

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
                    drawLockedItemMessage(itemX, startY, itemWidth, itemHeight);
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
                        buyY + 105f);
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
        // inventar
        Main mainGame = (Main) game;
        float invX = Gdx.graphics.getWidth() / 2f - INVENTORY_BAR_WIDTH / 2f;
        float invY = INVENTORY_BOTTOM_MARGIN;
        batch.draw(inventar, invX, invY, INVENTORY_BAR_WIDTH, INVENTORY_BAR_HEIGHT);
        int visibleItemCount = Math.min(mainGame.inventory.size(), INVENTORY_SLOT_SOURCE_X.length);
        for (int i = 0; i < visibleItemCount; i++) {
            Main.ItemType itemType = mainGame.inventory.keySet().toArray(new Main.ItemType[0])[i];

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
        for (Texture texture : playerAnimationTextures) {
            texture.dispose();
        }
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
        for (Texture storyTexture : storyTextures) {
            storyTexture.dispose();
        }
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
        float storyWidth = 175f;
        float storyHeight = storyWidth * myStoryTexture.getHeight() / myStoryTexture.getWidth();

        float storyX = 260f;
        float storyY = worldHeight - storyHeight - 28f;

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

    private void drawLockedItemMessage(float itemX, float itemY, float itemWidth, float itemHeight) {
        drawCenteredShopText("Reach level 3", itemX, itemY + itemHeight * 0.58f, itemWidth);
        drawCenteredShopText("first", itemX, itemY + itemHeight * 0.48f, itemWidth);
    }

    private void drawCenteredShopText(String text, float itemX, float baselineY, float itemWidth) {
        GlyphLayout textLayout = new GlyphLayout(shopPriceFont, text);
        float textX = itemX + (itemWidth - textLayout.width) * 0.5f;
        Color previousColor = new Color(shopPriceFont.getColor());

        shopPriceFont.setColor(0f, 0f, 0f, 0.9f);
        shopPriceFont.draw(batch, text, textX + 2f, baselineY - 2f);
        shopPriceFont.setColor(1f, 1f, 1f, 1f);
        shopPriceFont.draw(batch, text, textX, baselineY);
        shopPriceFont.setColor(previousColor);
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
        Texture currentStoryTexture = storyTextures[currentStoryIndex];

        batch.setColor(0f, 0f, 0f, 0.65f);
        batch.draw(uiPixelTexture, 0, 0, screenW, screenH);
        batch.setColor(Color.WHITE);

        float storyW = screenW * 0.72f;
        float storyH = screenH * 0.98f;

        float storyX = (screenW - storyW) / 2f;
        float storyY = (screenH - storyH) / 2f;

        batch.draw(currentStoryTexture, storyX, storyY, storyW, storyH);
        float cancelW = 80f;
        float cancelH = 55f;
        float cancelX = storyX + storyW - cancelW + 60f;
        float cancelY = storyY + storyH - cancelH + 10f;

        storyCancelBounds.set(cancelX, cancelY, cancelW, cancelH);
        batch.draw(cancelBtn, cancelX, cancelY, cancelW, cancelH);
        float arrowW = 170f;
        float arrowH = 170f;
        float arrowX = storyX + storyW - arrowW + 20f;
        float arrowY = storyY + storyH / 2f - arrowH / 2f;

        storyArrowBounds.set(arrowX, arrowY, arrowW, arrowH);
        batch.draw(arrowRight, arrowX, arrowY, arrowW, arrowH);

        String text = storyTexts[currentStoryIndex];

        float textX = storyX + storyW * 0.50f;
        float textTopY = storyY + storyH * 0.78f;

        float scroll = (storyTextTime * 45f) % 900f;

        float animatedY = textTopY + scroll - 100f;

        storyFont.draw(batch, text, textX, animatedY);
        batch.end();
    }
}
