package ee.taltech.examplegame.game;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import message.dto.BossState;
import message.dto.Direction;

import static constant.Constants.BOSS_HEIGHT_IN_PIXELS;
import static constant.Constants.BOSS_LIVES_COUNT;
import static constant.Constants.BOSS_WIDTH_IN_PIXELS;
import static ee.taltech.examplegame.util.Sprites.bossDownRegion;
import static ee.taltech.examplegame.util.Sprites.bossDownRegion1;
import static ee.taltech.examplegame.util.Sprites.bossLeftRegion;
import static ee.taltech.examplegame.util.Sprites.bossLeftRegion1;
import static ee.taltech.examplegame.util.Sprites.bossRightRegion;
import static ee.taltech.examplegame.util.Sprites.bossRightRegion1;
import static ee.taltech.examplegame.util.Sprites.bossUpRegion;
import static ee.taltech.examplegame.util.Sprites.bossUpRegion1;

public class BossSprite {
    private static final float MOVEMENT_EPSILON = 0.01f;
    private static final float WALK_FRAME_DURATION = 0.26f;
    private static final float POSITION_LERP = 0.14f;

    private final Animation<TextureRegion> walkRight =
        new Animation<>(WALK_FRAME_DURATION, bossRightRegion, bossRightRegion1);

    private final Animation<TextureRegion> walkLeft =
        new Animation<>(WALK_FRAME_DURATION, bossLeftRegion, bossLeftRegion1);

    private final Animation<TextureRegion> walkUp =
        new Animation<>(WALK_FRAME_DURATION, bossUpRegion, bossUpRegion1);

    private final Animation<TextureRegion> walkDown =
        new Animation<>(WALK_FRAME_DURATION, bossDownRegion, bossDownRegion1);

    private float x;
    private float y;
    private float targetX;
    private float targetY;
    private float stateTime;
    private boolean moving;
    private Direction facing = Direction.DOWN;
    private boolean initialized;
    private int lives = BOSS_LIVES_COUNT;

    public void update(BossState bossState, float delta) {
        lives = bossState.getLives();

        if (!initialized) {
            x = bossState.getX();
            y = bossState.getY();
            targetX = x;
            targetY = y;
            initialized = true;
            return;
        }

        targetX = bossState.getX();
        targetY = bossState.getY();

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
            BOSS_WIDTH_IN_PIXELS,
            BOSS_HEIGHT_IN_PIXELS
        );

        UiRenderer.renderLifebar(
            spriteBatch,
            x,
            y,
            BOSS_WIDTH_IN_PIXELS,
            BOSS_HEIGHT_IN_PIXELS,
            lives,
            BOSS_LIVES_COUNT
        );
    }

    private TextureRegion getCurrentFrame() {
        return switch (facing) {
            case LEFT -> moving ? walkLeft.getKeyFrame(stateTime, true) : bossLeftRegion;
            case RIGHT -> moving ? walkRight.getKeyFrame(stateTime, true) : bossRightRegion;
            case UP -> moving ? walkUp.getKeyFrame(stateTime, true) : bossUpRegion;
            case DOWN -> moving ? walkDown.getKeyFrame(stateTime, true) : bossDownRegion;
        };
    }
}
