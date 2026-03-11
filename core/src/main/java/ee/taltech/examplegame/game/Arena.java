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


public class Arena {

    private final List<Player> players = new ArrayList<>();
    private List<BulletState> bullets = new ArrayList<>();


    private final OrthographicCamera camera;
    private final Viewport viewport;


    private Integer localPlayerId = null;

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


    public void setLocalPlayerId(int id) {
        this.localPlayerId = id;
    }


    public Integer getLocalPlayerId() {
        return localPlayerId;
    }


    public void update(GameStateMessage gameStateMessage) {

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


            player.setX(playerState.getX());
            player.setY(playerState.getY());
            player.update(Gdx.graphics.getDeltaTime());


            if (localPlayerId != null && playerState.getId() == localPlayerId) {
                localPlayerX = playerState.getX() + PLAYER_WIDTH_IN_PIXELS * 0.5f;
                localPlayerY = playerState.getY() + PLAYER_HEIGHT_IN_PIXELS * 0.5f;
                localPlayerCoordsInitialized = true;
            }
        });

        if (localPlayerId == null && !players.isEmpty()) {
            Player p = players.get(0);

            if (!localPlayerCoordsInitialized) {

                var firstState = gameStateMessage.getPlayerStates().stream().findFirst();
                if (firstState.isPresent()) {
                    localPlayerId = firstState.get().getId();
                    localPlayerX = firstState.get().getX() + PLAYER_WIDTH_IN_PIXELS * 0.5f;
                    localPlayerY = firstState.get().getY() + PLAYER_HEIGHT_IN_PIXELS * 0.5f;
                    localPlayerCoordsInitialized = true;
                }
            }
        }


        this.bullets = gameStateMessage.getBulletStates();
    }


    public void render(SpriteBatch spriteBatch) {
        updateCamera(Gdx.graphics.getDeltaTime());

        spriteBatch.setProjectionMatrix(camera.combined);

        renderMap(spriteBatch);
        renderPlayers(spriteBatch);
        renderBullets(spriteBatch);
    }

    private void renderMap(SpriteBatch spriteBatch) {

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
