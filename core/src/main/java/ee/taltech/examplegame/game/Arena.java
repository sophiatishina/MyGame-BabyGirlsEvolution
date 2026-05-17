package ee.taltech.examplegame.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.StretchViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.network.ServerConnection;
import ee.taltech.examplegame.util.Sprites;
import message.GameStateMessage;
import message.dto.BossState;
import message.dto.BulletState;
import message.dto.EnemyState;
import message.dto.MoneyDropState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static constant.Constants.ARENA_UPPER_BOUND_X;
import static constant.Constants.ARENA_UPPER_BOUND_Y;
import static constant.Constants.BULLET_HEIGHT_IN_PIXELS;
import static constant.Constants.BULLET_WIDTH_IN_PIXELS;
import static constant.Constants.ENEMY_LIVES_COUNT;
import static constant.Constants.PLAYER_HEIGHT_IN_PIXELS;
import static constant.Constants.PLAYER_WIDTH_IN_PIXELS;
import static constant.Constants.ROOM_GARDEROBE;
import static constant.Constants.ROOM_MAIN_HALL;
import static constant.Constants.ROOM_STREET;
import static ee.taltech.examplegame.util.Sprites.taltechMapTexture;

public class Arena {
    private static final float CAMERA_VIEW_WIDTH = 1280f;
    private static final float CAMERA_VIEW_HEIGHT = 720f;
    private static final float DEFAULT_CAMERA_ZOOM = 1f;
    private static final float MAIN_HALL_CAMERA_ZOOM = 0.5f;
    private static final float PLAYER_RENDER_SCALE = 1.3f;
    private static final float MAIN_HALL_SCALE = 0.55f;
    private static final float CROSSHAIR_SIZE = 16f;
    private static final float CROSSHAIR_THICKNESS = 2f;
    private static final float MAIN_HALL_BULLET_SCALE = 0.5f;
    private static final float MAIN_HALL_CROSSHAIR_SCALE = 0.5f;
    private static final float CAMERA_LERP = 0.12f;
    private static final float SNAP_DISTANCE = 200f;
    private final List<Player> players = new ArrayList<>();
    private final Map<Integer, EnemySprite> enemySprites = new HashMap<>();
    private List<BulletState> bullets = new ArrayList<>();
    private List<EnemyState> enemies = new ArrayList<>();
    private BossSprite bossSprite = new BossSprite();
    private BossState boss;
    private boolean paused = false;

    private static final float MONEY_WIDTH = 64f;
    private static final float MONEY_HEIGHT = 64f;
    private static final float MAIN_HALL_MONEY_SCALE = 0.5f;
    private List<MoneyDropState> moneyDrops = new ArrayList<>();

    private final OrthographicCamera camera;
    private final Viewport viewport;

    private final int localPlayerId;
    private final Map<Integer, Integer> playerRooms = new HashMap<>();

    private float localPlayerX = 0f;
    private float localPlayerY = 0f;
    private boolean localPlayerCoordsInitialized = false;

    private int currentRoomId = ROOM_STREET;

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public Arena() {
        localPlayerId = ServerConnection.getInstance().getClient().getID();
        camera = new OrthographicCamera();
        viewport = new StretchViewport(CAMERA_VIEW_WIDTH, CAMERA_VIEW_HEIGHT, camera);
        viewport.apply();

        camera.position.set(viewport.getWorldWidth() / 2f, viewport.getWorldHeight() / 2f, 0f);
        camera.update();
    }

    public void update(GameStateMessage gameStateMessage) {
        Set<Integer> activePlayerIds = gameStateMessage.getPlayerStates()
                .stream()
                .map(message.dto.PlayerState::getId)
                .collect(Collectors.toSet());

        players.removeIf(player -> !activePlayerIds.contains(player.getId()));
        playerRooms.keySet().removeIf(playerId -> !activePlayerIds.contains(playerId));

        gameStateMessage.getPlayerStates().forEach(playerState -> {
            var player = players
                    .stream()
                    .filter(p -> p.getId() == playerState.getId())
                    .findFirst()
                    .orElseGet(() -> {
                        var newPlayer = new Player(playerState.getId());
                        players.add(newPlayer);
                        return newPlayer;
                    });

            playerRooms.put(playerState.getId(), playerState.getRoomId());
            player.setX(playerState.getX());
            player.setY(playerState.getY());
            player.setLives(playerState.getLives());
            player.setRoomId(playerState.getRoomId());
            player.setScore(playerState.getScore());
            player.update(paused ? 0f : Gdx.graphics.getDeltaTime());

            if (playerState.getId() == localPlayerId) {
                float playerWidth = playerState.getRoomId() == ROOM_MAIN_HALL
                        ? PLAYER_WIDTH_IN_PIXELS * MAIN_HALL_SCALE
                        : PLAYER_WIDTH_IN_PIXELS * PLAYER_RENDER_SCALE;
                float playerHeight = playerState.getRoomId() == ROOM_MAIN_HALL
                        ? PLAYER_HEIGHT_IN_PIXELS * MAIN_HALL_SCALE
                        : PLAYER_HEIGHT_IN_PIXELS * PLAYER_RENDER_SCALE;
                localPlayerX = playerState.getX() + playerWidth * 0.5f;
                localPlayerY = playerState.getY() + playerHeight * 0.5f;
                localPlayerCoordsInitialized = true;
                currentRoomId = playerState.getRoomId();
            }
        });

        this.bullets = gameStateMessage.getBulletStates();
        this.enemies = gameStateMessage.getEnemyStates();
        this.moneyDrops = gameStateMessage.getMoneyDropStates() == null
                ? new ArrayList<>()
                : gameStateMessage.getMoneyDropStates();

        this.boss = gameStateMessage.getBossState();
        if (boss != null) {
            bossSprite.update(boss, Gdx.graphics.getDeltaTime());
        }
        syncEnemySprites(paused ? 0f : Gdx.graphics.getDeltaTime());
    }

    public void render(SpriteBatch spriteBatch) {
        viewport.apply();
        updateCamera(Gdx.graphics.getDeltaTime());

        spriteBatch.setProjectionMatrix(camera.combined);

        renderMap(spriteBatch);
        renderPlayers(spriteBatch);
        renderBullets(spriteBatch);
        renderEnemies(spriteBatch);
        renderBoss(spriteBatch);
        renderCrosshair(spriteBatch);
        renderMoneyDrops(spriteBatch);
    }

    public void renderStatic(SpriteBatch spriteBatch) {
        viewport.apply();
        spriteBatch.setProjectionMatrix(camera.combined);

        renderMap(spriteBatch);
        renderPlayers(spriteBatch);
        renderBullets(spriteBatch);
        renderEnemies(spriteBatch);
        renderBoss(spriteBatch);
        renderMoneyDrops(spriteBatch);
    }

    private void renderMap(SpriteBatch spriteBatch) {
        switch (currentRoomId) {
            case ROOM_GARDEROBE ->
                spriteBatch.draw(Sprites.garderobeMapTexture, 0, 0, ARENA_UPPER_BOUND_X, ARENA_UPPER_BOUND_Y);
            case ROOM_MAIN_HALL ->
                spriteBatch.draw(Sprites.mainHallMapTexture, 0, 0, ARENA_UPPER_BOUND_X, ARENA_UPPER_BOUND_Y);
            default -> spriteBatch.draw(taltechMapTexture, 0, 0, ARENA_UPPER_BOUND_X, ARENA_UPPER_BOUND_Y);
        }
    }

    private void renderPlayers(SpriteBatch spriteBatch) {
        players.stream()
                .filter(player -> player.getLives() > 0)
                .filter(player -> playerRooms.getOrDefault(player.getId(), ROOM_STREET) == currentRoomId)
                .forEach(player -> player.render(spriteBatch));
    }

    private void renderBoss(SpriteBatch spriteBatch) {
        if (boss == null)
            return;

        if (boss.getRoomId() != currentRoomId)
            return;

        bossSprite.render(spriteBatch);
    }

    private void renderEnemies(SpriteBatch spriteBatch) {
        enemies.stream()
                .filter(enemy -> enemy.getRoomId() == currentRoomId)
                .forEach(enemy -> {
                    EnemySprite enemySprite = enemySprites.computeIfAbsent(enemy.getId(), ignored -> new EnemySprite());
                    enemySprite.render(spriteBatch);
                    UiRenderer.renderLifebar(
                            spriteBatch,
                            enemySprite.getX(),
                            enemySprite.getY(),
                            enemySprite.getCurrentWidth(),
                            enemySprite.getCurrentHeight(),
                            enemy.getLives(),
                            ENEMY_LIVES_COUNT);
                });
    }

    private void syncEnemySprites(float delta) {
        Set<Integer> activeEnemyIds = enemies.stream()
                .map(EnemyState::getId)
                .collect(Collectors.toSet());
        enemySprites.keySet().removeIf(enemyId -> !activeEnemyIds.contains(enemyId));

        enemies.forEach(enemy -> enemySprites.computeIfAbsent(enemy.getId(), ignored -> new EnemySprite()).update(enemy,
                delta));
    }

    private void renderBullets(SpriteBatch spriteBatch) {
        bullets.forEach(bullet -> {
            if (bullet.getRoomId() != currentRoomId) {
                return;
            }
            float bulletScale = currentRoomId == ROOM_MAIN_HALL ? MAIN_HALL_BULLET_SCALE : 1f;
            spriteBatch.draw(
                    Sprites.bulletTexture,
                    bullet.getX(),
                    bullet.getY(),
                    BULLET_WIDTH_IN_PIXELS * bulletScale,
                    BULLET_HEIGHT_IN_PIXELS * bulletScale);
        });
    }

    private void renderCrosshair(SpriteBatch spriteBatch) {
        Vector2 mouseWorldPosition = getMouseWorldPosition();
        float centerX = mouseWorldPosition.x;
        float centerY = mouseWorldPosition.y;
        float crosshairScale = currentRoomId == ROOM_MAIN_HALL ? MAIN_HALL_CROSSHAIR_SCALE : 1f;
        float crosshairSize = CROSSHAIR_SIZE * crosshairScale;
        float crosshairThickness = CROSSHAIR_THICKNESS * crosshairScale;

        spriteBatch.setColor(Color.GREEN);
        spriteBatch.draw(
                Sprites.uiPixelTexture,
                centerX - crosshairSize * 0.5f,
                centerY - crosshairThickness * 0.5f,
                crosshairSize,
                crosshairThickness);
        spriteBatch.draw(
                Sprites.uiPixelTexture,
                centerX - crosshairThickness * 0.5f,
                centerY - crosshairSize * 0.5f,
                crosshairThickness,
                crosshairSize);
        spriteBatch.setColor(Color.WHITE);
    }

    private void updateCamera(float delta) {
        if (!localPlayerCoordsInitialized) {
            return;
        }

        camera.zoom = currentRoomId == ROOM_MAIN_HALL ? MAIN_HALL_CAMERA_ZOOM : DEFAULT_CAMERA_ZOOM;

        float targetX = localPlayerX;
        float targetY = localPlayerY;

        float dx = targetX - camera.position.x;
        float dy = targetY - camera.position.y;
        float dist2 = dx * dx + dy * dy;
        if (dist2 > SNAP_DISTANCE * SNAP_DISTANCE) {
            camera.position.set(targetX, targetY, 0f);
        } else {
            float alpha = MathUtils.clamp(CAMERA_LERP * delta * 60f, 0f, 1f);
            float newX = MathUtils.lerp(camera.position.x, targetX, alpha);
            float newY = MathUtils.lerp(camera.position.y, targetY, alpha);
            camera.position.set(newX, newY, 0f);
        }

        clampCameraToBounds();
        camera.update();
    }

    private void clampCameraToBounds() {
        float halfW = viewport.getWorldWidth() * camera.zoom * 0.5f;
        float halfH = viewport.getWorldHeight() * camera.zoom * 0.5f;

        float maxX = Math.max(ARENA_UPPER_BOUND_X - halfW, halfW);
        float maxY = Math.max(ARENA_UPPER_BOUND_Y - halfH, halfH);

        float clampedX = MathUtils.clamp(camera.position.x, halfW, maxX);
        float clampedY = MathUtils.clamp(camera.position.y, halfH, maxY);

        camera.position.set(clampedX, clampedY, 0f);
    }

    public void resize(int width, int height) {
        viewport.update(width, height, false);
    }

    public Vector2 getMouseWorldPosition() {
        return viewport.unproject(new Vector2(Gdx.input.getX(), Gdx.input.getY()));
    }

    public Player getLocalPlayer() {
        return players.stream()
                .filter(player -> player.getId() == localPlayerId)
                .findFirst()
                .orElse(null);
    }

    private void renderMoneyDrops(SpriteBatch spriteBatch) {
        moneyDrops.forEach(moneyDrop -> {
            if (moneyDrop.getRoomId() != currentRoomId) {
                return;
            }

            float scale = currentRoomId == ROOM_MAIN_HALL ? MAIN_HALL_MONEY_SCALE : 1f;

            spriteBatch.draw(
                    Sprites.moneyTexture,
                    moneyDrop.getX(),
                    moneyDrop.getY(),
                    MONEY_WIDTH * scale,
                    MONEY_HEIGHT * scale);
        });
    }
}
