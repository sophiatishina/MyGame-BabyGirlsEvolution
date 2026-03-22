package ee.taltech.examplegame.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.viewport.StretchViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.network.ServerConnection;
import ee.taltech.examplegame.util.Sprites;
import message.GameStateMessage;
import message.dto.BulletState;
import message.dto.EnemyState;

import java.util.ArrayList;
import java.util.List;

import static constant.Constants.ARENA_UPPER_BOUND_X;
import static constant.Constants.ARENA_UPPER_BOUND_Y;
import static constant.Constants.BULLET_HEIGHT_IN_PIXELS;
import static constant.Constants.BULLET_WIDTH_IN_PIXELS;
import static constant.Constants.PLAYER_HEIGHT_IN_PIXELS;
import static constant.Constants.PLAYER_WIDTH_IN_PIXELS;
import static constant.Constants.ENEMY_HEIGHT_IN_PIXELS;
import static constant.Constants.ENEMY_LIFEBAR_HEIGHT_IN_PIXELS;
import static constant.Constants.ENEMY_LIFEBAR_OFFSET_Y;
import static constant.Constants.ENEMY_LIFEBAR_WIDTH_IN_PIXELS;
import static constant.Constants.ENEMY_LIVES_COUNT;
import static constant.Constants.ENEMY_WIDTH_IN_PIXELS;
import static ee.taltech.examplegame.util.Sprites.taltechMapTexture;


public class Arena {
    private static final float CAMERA_VIEW_WIDTH = 1280f;
    private static final float CAMERA_VIEW_HEIGHT = 720f;

    private final List<Player> players = new ArrayList<>();
    private List<BulletState> bullets = new ArrayList<>();
    private List<EnemyState> enemies = new ArrayList<>();


    private final OrthographicCamera camera;
    private final Viewport viewport;


    private final int localPlayerId;

    private float localPlayerX = 0f;
    private float localPlayerY = 0f;
    private boolean localPlayerCoordsInitialized = false;

    private final float cameraLerp = 0.12f;
    private final float snapDistance = 200f;

    private boolean inGarderobe = false;

    public Arena() {
        localPlayerId = ServerConnection.getInstance().getClient().getID();
        camera = new OrthographicCamera();
        viewport = new StretchViewport(CAMERA_VIEW_WIDTH, CAMERA_VIEW_HEIGHT, camera);
        viewport.apply();

        camera.position.set(viewport.getWorldWidth() / 2f, viewport.getWorldHeight() / 2f, 0f);
        camera.update();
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
            player.setLives(playerState.getLives());
            player.update(Gdx.graphics.getDeltaTime());


            if (playerState.getId() == localPlayerId) {
                localPlayerX = playerState.getX() + PLAYER_WIDTH_IN_PIXELS * 0.5f;
                localPlayerY = playerState.getY() + PLAYER_HEIGHT_IN_PIXELS * 0.5f;
                localPlayerCoordsInitialized = true;
            }
        });

        this.inGarderobe = gameStateMessage.isInGarderobe();
        this.bullets = gameStateMessage.getBulletStates();
        this.enemies = gameStateMessage.getEnemyStates();
    }


    public void render(SpriteBatch spriteBatch) {
        viewport.apply();
        updateCamera(Gdx.graphics.getDeltaTime());

        spriteBatch.setProjectionMatrix(camera.combined);

        renderMap(spriteBatch);
        renderPlayers(spriteBatch);
        renderBullets(spriteBatch);
        renderEnemies(spriteBatch);
    }

    private void renderMap(SpriteBatch spriteBatch) {
        if (inGarderobe) {
            spriteBatch.draw(Sprites.garderobeMapTexture, 0, 0, ARENA_UPPER_BOUND_X, ARENA_UPPER_BOUND_Y);
        } else {
            spriteBatch.draw(taltechMapTexture, 0, 0, ARENA_UPPER_BOUND_X, ARENA_UPPER_BOUND_Y);
        }
    }

    private void renderPlayers(SpriteBatch spriteBatch) {
        players.forEach(player -> player.render(spriteBatch));
    }

    private void renderEnemies(SpriteBatch spriteBatch) {
        if (!inGarderobe) {
            return;
        }

        enemies.forEach(enemy -> {
            spriteBatch.draw(
                Sprites.enemyTexture,
                enemy.getX(),
                enemy.getY(),
                ENEMY_WIDTH_IN_PIXELS,
                ENEMY_HEIGHT_IN_PIXELS
            );
            renderEnemyLifebar(spriteBatch, enemy);
        });
    }

    private void renderEnemyLifebar(SpriteBatch spriteBatch, EnemyState enemy) {
        float barX = enemy.getX() - (ENEMY_LIFEBAR_WIDTH_IN_PIXELS - ENEMY_WIDTH_IN_PIXELS) * 0.5f;
        float barY = enemy.getY() + ENEMY_HEIGHT_IN_PIXELS + ENEMY_LIFEBAR_OFFSET_Y;
        float healthRatio = MathUtils.clamp((float) enemy.getLives() / ENEMY_LIVES_COUNT, 0f, 1f);

        spriteBatch.setColor(Color.DARK_GRAY);
        spriteBatch.draw(
            Sprites.uiPixelTexture,
            barX,
            barY,
            ENEMY_LIFEBAR_WIDTH_IN_PIXELS,
            ENEMY_LIFEBAR_HEIGHT_IN_PIXELS
        );

        spriteBatch.setColor(Color.RED);
        spriteBatch.draw(
            Sprites.uiPixelTexture,
            barX,
            barY,
            ENEMY_LIFEBAR_WIDTH_IN_PIXELS * healthRatio,
            ENEMY_LIFEBAR_HEIGHT_IN_PIXELS
        );

        spriteBatch.setColor(Color.WHITE);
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
        viewport.update(width, height, false);
    }
}
