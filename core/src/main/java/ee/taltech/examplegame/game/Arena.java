package ee.taltech.examplegame.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.viewport.StretchViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.util.Sprites;
import message.GameStateMessage;
import message.dto.BulletState;

import java.util.ArrayList;
import java.util.List;

import static constant.Constants.ARENA_UPPER_BOUND_X;
import static constant.Constants.ARENA_UPPER_BOUND_Y;
import static constant.Constants.BULLET_HEIGHT_IN_PIXELS;
import static constant.Constants.BULLET_WIDTH_IN_PIXELS;
import static constant.Constants.PLAYER_HEIGHT_IN_PIXELS;
import static constant.Constants.PLAYER_WIDTH_IN_PIXELS;
import static ee.taltech.examplegame.util.Sprites.taltechMapTexture;

/**
 * Arena отвечает за обновление и рендеринг: карта, игроки, пули.
 * Камера и вьюпорт находятся здесь и следуют за локальным игроком.
 *
 * Поведение:
 * - Установи локальный id через setLocalPlayerId(id) при авторизации / входе в игру.
 * - Если id не установлен, Arena автоматически будет следовать за первым игроком из gameState (удобно для отладки).
 * - Камера центрируется по центру спрайта игрока.
 *
 * Примечание: используется StretchViewport чтобы заполнить весь экран (без letterbox).
 * При желании можно заменить на FitViewport/ExtendViewport, если требуется сохранить соотношение сторон.
 */
public class Arena {

    private final List<Player> players = new ArrayList<>();
    private List<BulletState> bullets = new ArrayList<>();

    // камера и вьюпорт
    private final OrthographicCamera camera;
    private final Viewport viewport;

    // id локального игрока (null — не установлен)
    private Integer localPlayerId = null;

    // последние известные координаты локального игрока (центр спрайта)
    private float localPlayerX = 0f;
    private float localPlayerY = 0f;
    private boolean localPlayerCoordsInitialized = false;

    private final float cameraLerp = 0.12f;
    private final float snapDistance = 200f;

    public Arena() {
        camera = new OrthographicCamera();
        viewport = new StretchViewport(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), camera);
        viewport.apply();

        camera.position.set(viewport.getWorldWidth() / 2f, viewport.getWorldHeight() / 2f, 0f);
        camera.update();
    }

    /**
     * Установить id локального игрока (вызывать при получении id клиента / GameJoin).
     */
    public void setLocalPlayerId(int id) {
        this.localPlayerId = id;
    }

    /**
     * Вернуть id локального игрока (или null, если ещё не установлен).
     */
    public Integer getLocalPlayerId() {
        return localPlayerId;
    }

    /**
     * Обновление состояния арены: игроки + пули.
     * Также из playerState сохраняются координаты локального игрока для камеры.
     */
    public void update(GameStateMessage gameStateMessage) {
        // Обновляем/создаём игроков на основе gameStateMessage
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

            // Устанавливаем позицию в Player (Player продолжит делать свою логику и отрисовку)
            player.setX(playerState.getX());
            player.setY(playerState.getY());
            player.update(Gdx.graphics.getDeltaTime());

            // Если локальный id установлен и совпадает — запомним координаты для камеры
            if (localPlayerId != null && playerState.getId() == localPlayerId) {
                localPlayerX = playerState.getX() + PLAYER_WIDTH_IN_PIXELS * 0.5f;
                localPlayerY = playerState.getY() + PLAYER_HEIGHT_IN_PIXELS * 0.5f;
                localPlayerCoordsInitialized = true;
            }
        });

        // Если локальный id не установлен, для удобства (без поломки логики) начнём следить за первым игроком
        // Это не обязательно, но полезно при тестировании/локальном запуске.
        if (localPlayerId == null && !players.isEmpty()) {
            Player p = players.get(0);
            // Координаты берем из того, что мы установили в Player через playerState
            // p может не иметь getX/getY — но мы ранее устанавливали их через player.setX/setY,
            // поэтому доверяем тому, что first player's coordinates совпадают с последним обработанным state.
            // Для гарантии используем последнее присвоение localPlayer при отсутствии id:
            // (лучше всего — в месте получения myClientId явно вызывать setLocalPlayerId)
            // Здесь попытаемся проинициализировать камеру, если ещё не инициализирована:
            if (!localPlayerCoordsInitialized) {
                // берем координаты из players list: они были установлены в setX/setY
                // но т.к. Player не предоставляет геттеров (мы не меняем Player), выберем координаты из gameStateMessage:
                var firstState = gameStateMessage.getPlayerStates().stream().findFirst();
                if (firstState.isPresent()) {
                    localPlayerId = firstState.get().getId();
                    localPlayerX = firstState.get().getX() + PLAYER_WIDTH_IN_PIXELS * 0.5f;
                    localPlayerY = firstState.get().getY() + PLAYER_HEIGHT_IN_PIXELS * 0.5f;
                    localPlayerCoordsInitialized = true;
                }
            }
        }

        // Обновляем список пуль
        this.bullets = gameStateMessage.getBulletStates();
    }

    /**
     * Рендер карты, игроков и пуль. Камера обновляется до рендера.
     */
    public void render(SpriteBatch spriteBatch) {
        updateCamera(Gdx.graphics.getDeltaTime());

        spriteBatch.setProjectionMatrix(camera.combined);

        renderMap(spriteBatch);
        renderPlayers(spriteBatch);
        renderBullets(spriteBatch);
    }

    private void renderMap(SpriteBatch spriteBatch) {
        // Рисуем карту на всем игровом поле (ширина/высота карты в тех же единицах)
        spriteBatch.draw(taltechMapTexture, 0, 0, ARENA_UPPER_BOUND_X, ARENA_UPPER_BOUND_Y);
    }

    private void renderPlayers(SpriteBatch spriteBatch) {
        players.forEach(player -> player.render(spriteBatch));
    }

    private void renderBullets(SpriteBatch spriteBatch) {
        bullets.forEach(bullet -> {
            spriteBatch.draw(
                    Sprites.bulletTexture,
                    bullet.getX(),
                    bullet.getY(),
                    BULLET_WIDTH_IN_PIXELS,
                    BULLET_HEIGHT_IN_PIXELS
            );
        });
    }

    /**
     * Обновление позиции камеры: следует за localPlayerX/Y (центр спрайта).
     * Ничего не делает, если локальный игрок не назначен и его координаты не инициализированы.
     */
    private void updateCamera(float delta) {
        if (localPlayerId == null) return;
        if (!localPlayerCoordsInitialized) return;

        float targetX = localPlayerX;
        float targetY = localPlayerY;

        float dx = targetX - camera.position.x;
        float dy = targetY - camera.position.y;
        float dist2 = dx * dx + dy * dy;
        if (dist2 > snapDistance * snapDistance) {
            camera.position.set(targetX, targetY, 0f);
        } else {
            float alpha = MathUtils.clamp(cameraLerp * delta * 60f, 0f, 1f);
            float newX = MathUtils.lerp(camera.position.x, targetX, alpha);
            float newY = MathUtils.lerp(camera.position.y, targetY, alpha);
            camera.position.set(newX, newY, 0f);
        }

        clampCameraToBounds();
        camera.update();
    }

    /**
     * Не даём камере выйти за границы карты. Учитываем случай, если карта меньше экрана.
     */
    private void clampCameraToBounds() {
        float halfW = viewport.getWorldWidth() * 0.5f;
        float halfH = viewport.getWorldHeight() * 0.5f;

        float minX = halfW;
        float minY = halfH;
        float maxX = Math.max(ARENA_UPPER_BOUND_X - halfW, minX);
        float maxY = Math.max(ARENA_UPPER_BOUND_Y - halfH, minY);

        float clampedX = MathUtils.clamp(camera.position.x, minX, maxX);
        float clampedY = MathUtils.clamp(camera.position.y, minY, maxY);

        camera.position.set(clampedX, clampedY, 0f);
    }

    /**
     * Вызывать из Screen.resize.
     */
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        clampCameraToBounds();
        camera.update();
    }

    public OrthographicCamera getCamera() {
        return camera;
    }

    public Viewport getViewport() {
        return viewport;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public List<BulletState> getBullets() {
        return bullets;
    }
}
