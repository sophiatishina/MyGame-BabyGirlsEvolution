package ee.taltech.examplegame.game;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import message.dto.Direction;
import message.dto.EnemyState;

import static constant.Constants.ENEMY_HEIGHT_IN_PIXELS;
import static constant.Constants.ENEMY_WIDTH_IN_PIXELS;
import static constant.Constants.ROOM_MAIN_HALL;
import static ee.taltech.examplegame.util.Sprites.enemyDownRegion;
import static ee.taltech.examplegame.util.Sprites.enemyLeftRegion1;
import static ee.taltech.examplegame.util.Sprites.enemyLeftRegion2;
import static ee.taltech.examplegame.util.Sprites.enemyRightRegion1;
import static ee.taltech.examplegame.util.Sprites.enemyRightRegion2;
import static ee.taltech.examplegame.util.Sprites.enemyUpRegion;

public class EnemySprite {
    private static final float MOVEMENT_EPSILON = 0.01f;
    private static final float WALK_FRAME_DURATION = 0.26f;
    private static final float POSITION_LERP = 0.14f;
    private static final float MAIN_HALL_SCALE = 0.42f;

    private final Animation<TextureRegion> walkRight = new Animation<>(WALK_FRAME_DURATION, enemyRightRegion1, enemyRightRegion2);
    private final Animation<TextureRegion> walkLeft = new Animation<>(WALK_FRAME_DURATION, enemyLeftRegion1, enemyLeftRegion2);

    private float x;
    private float y;
    private float targetX;
    private float targetY;
    private float stateTime;
    private boolean moving;
    private Direction facing = Direction.RIGHT;
    private boolean initialized;
    private int roomId;

    public void update(EnemyState enemyState, float delta) {
        roomId = enemyState.getRoomId();
        if (!initialized) {
            x = enemyState.getX();
            y = enemyState.getY();
            targetX = x;
            targetY = y;
            initialized = true;
            return;
        }

        targetX = enemyState.getX();
        targetY = enemyState.getY();

        float dx = targetX - x;
        float dy = targetY - y;

        moving = Math.abs(dx) > MOVEMENT_EPSILON || Math.abs(dy) > MOVEMENT_EPSILON;
        if (moving) {
            stateTime += delta;
            facing = Math.abs(dx) > Math.abs(dy)
                ? (dx >= 0f ? Direction.RIGHT : Direction.LEFT)
                : (dy >= 0f ? Direction.UP : Direction.DOWN);
        }

        float lerpAlpha = MathUtils.clamp(POSITION_LERP * delta * 60f, 0f, 1f);
        x = MathUtils.lerp(x, targetX, lerpAlpha);
        y = MathUtils.lerp(y, targetY, lerpAlpha);

        if (Math.abs(targetX - x) <= MOVEMENT_EPSILON) {
            x = targetX;
        }
        if (Math.abs(targetY - y) <= MOVEMENT_EPSILON) {
            y = targetY;
        }
    }

    public void render(SpriteBatch spriteBatch) {
        spriteBatch.draw(
            getCurrentFrame(),
            x,
            y,
            getCurrentWidth(),
            getCurrentHeight()
        );
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getCurrentWidth() {
        return roomId == ROOM_MAIN_HALL ? ENEMY_WIDTH_IN_PIXELS * MAIN_HALL_SCALE : ENEMY_WIDTH_IN_PIXELS;
    }

    public float getCurrentHeight() {
        return roomId == ROOM_MAIN_HALL ? ENEMY_HEIGHT_IN_PIXELS * MAIN_HALL_SCALE : ENEMY_HEIGHT_IN_PIXELS;
    }

    private TextureRegion getCurrentFrame() {
        return switch (facing) {
            case LEFT -> moving ? walkLeft.getKeyFrame(stateTime, true) : enemyLeftRegion1;
            case UP -> enemyUpRegion;
            case DOWN -> enemyDownRegion;
            case RIGHT -> moving ? walkRight.getKeyFrame(stateTime, true) : enemyRightRegion1;
        };
    }
}
