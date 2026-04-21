package ee.taltech.examplegame.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import ee.taltech.examplegame.util.Sprites;
import message.dto.Direction;

import static constant.Constants.LEVEL_TWO_SCORE_THRESHOLD;
import static constant.Constants.LEVEL_THREE_SCORE_THRESHOLD;
import static constant.Constants.PLAYER_HEIGHT_IN_PIXELS;
import static constant.Constants.PLAYER_LIVES_COUNT;
import static constant.Constants.PLAYER_WIDTH_IN_PIXELS;
import static constant.Constants.ROOM_MAIN_HALL;

public class Player {
    private static final float PLAYER_RENDER_SCALE = 1.3f;
    private static final float MAIN_HALL_SCALE = 0.55f;
    private static final float TRANSFORMATION_DURATION = 1.1f;
    private static final int TRANSFORMATION_SPARK_COUNT = 10;

    private final int id;

    private float x;
    private float y;
    private int lives = PLAYER_LIVES_COUNT;
    private int roomId;
    private int score = 0;
    private boolean scoreInitialized;

    private float stateTime = 0;
    private float previousX;
    private float previousY;
    private boolean positionInitialized;

    private boolean moving = false;
    private Direction facing = Direction.RIGHT;

    private final Animation<TextureRegion> walkRight;
    private final Animation<TextureRegion> walkLeft;
    private final Animation<TextureRegion> secondWalkRight;
    private final Animation<TextureRegion> secondWalkLeft;
    private float transformationTimeLeft = 0f;
    private int transformationTargetLevel = 1;

    public Player(int id) {
        this.id = id;

        walkRight = new Animation<>(0.15f, new TextureRegion(Sprites.playerWalkRightTexture1), new TextureRegion(Sprites.playerWalkRightTexture2));
        walkLeft = new Animation<>(0.15f, new TextureRegion(Sprites.playerWalkLeftTexture1), new TextureRegion(Sprites.playerWalkLeftTexture2));
        secondWalkRight = new Animation<>(0.15f, Sprites.secondRightRegion1, Sprites.secondRightRegion2);
        secondWalkLeft = new Animation<>(0.15f, Sprites.secondLeftRegion1, Sprites.secondLeftRegion2);
    }

    public void update(float delta) {
        updateMovementState();
        if (transformationTimeLeft > 0f) {
            transformationTimeLeft = Math.max(0f, transformationTimeLeft - delta);
        }
        if (moving) {
            stateTime += delta;
        }
    }

    public void setX(float x) {
        this.x = x;
    }

    public void setY(float y) {
        this.y = y;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public int getId() {
        return id;
    }

    public void setLives(int lives) {
        this.lives = lives;
    }

    public void setRoomId(int roomId) {
        this.roomId = roomId;
    }

    public int getLives() {
        return lives;
    }

    public void setScore(int score) {
        boolean crossedLevelTwoThreshold = scoreInitialized
            && this.score < LEVEL_TWO_SCORE_THRESHOLD
            && score >= LEVEL_TWO_SCORE_THRESHOLD;
        boolean crossedLevelThreeThreshold = scoreInitialized
            && this.score < LEVEL_THREE_SCORE_THRESHOLD
            && score >= LEVEL_THREE_SCORE_THRESHOLD;

        if (crossedLevelThreeThreshold) {
            transformationTimeLeft = TRANSFORMATION_DURATION;
            transformationTargetLevel = 3;
        } else if (crossedLevelTwoThreshold) {
            transformationTimeLeft = TRANSFORMATION_DURATION;
            transformationTargetLevel = 2;
        }

        this.score = score;
        scoreInitialized = true;
    }

    public void render(SpriteBatch spriteBatch) {
        int currentLevel = resolveLevel(score);
        TextureRegion currentFrame = resolveFrameForLevel(currentLevel);

        if (transformationTimeLeft > 0f) {
            int previousLevel = Math.max(1, transformationTargetLevel - 1);
            renderTransformation(
                spriteBatch,
                resolveFrameForLevel(previousLevel),
                resolveFrameForLevel(transformationTargetLevel)
            );
            renderLifebar(spriteBatch);
            return;
        }

        if (currentLevel > 1) {
            drawContained(spriteBatch, currentFrame, x, y, getCurrentWidth(), getCurrentHeight());
            renderLifebar(spriteBatch);
            return;
        }

        spriteBatch.draw(
            currentFrame,
            x,
            y,
            getCurrentWidth(),
            getCurrentHeight()
        );

        renderLifebar(spriteBatch);
    }

    private TextureRegion resolveBaseFrame() {
        return switch (facing) {
            case LEFT -> moving ? walkLeft.getKeyFrame(stateTime, true) : walkLeft.getKeyFrame(0);
            case UP -> walkRight.getKeyFrame(0);
            case DOWN -> walkRight.getKeyFrame(0);
            case RIGHT -> moving ? walkRight.getKeyFrame(stateTime, true) : walkRight.getKeyFrame(0);
        };
    }

    private TextureRegion resolveLevelTwoFrame() {
        return switch (facing) {
            case LEFT -> moving ? secondWalkLeft.getKeyFrame(stateTime, true) : Sprites.secondLeftRegion1;
            case UP -> Sprites.secondUpRegion;
            case DOWN -> Sprites.secondDownRegion;
            case RIGHT -> moving ? secondWalkRight.getKeyFrame(stateTime, true) : Sprites.secondRightRegion1;
        };
    }

    private TextureRegion resolveLevelThreeFrame() {
        return switch (facing) {
            case LEFT -> Sprites.finalLeftRegion;
            case UP -> Sprites.finalUpRegion;
            case DOWN -> Sprites.finalDownRegion;
            case RIGHT -> Sprites.finalRightRegion;
        };
    }

    private TextureRegion resolveFrameForLevel(int level) {
        return switch (level) {
            case 3 -> resolveLevelThreeFrame();
            case 2 -> resolveLevelTwoFrame();
            default -> resolveBaseFrame();
        };
    }

    private int resolveLevel(int score) {
        if (score >= LEVEL_THREE_SCORE_THRESHOLD) {
            return 3;
        }
        if (score >= LEVEL_TWO_SCORE_THRESHOLD) {
            return 2;
        }
        return 1;
    }

    private void updateMovementState() {
        if (!positionInitialized) {
            previousX = x;
            previousY = y;
            positionInitialized = true;
            moving = false;
            return;
        }

        float dx = x - previousX;
        float dy = y - previousY;
        moving = Math.abs(dx) > 0.01f || Math.abs(dy) > 0.01f;

        if (moving) {
            facing = Math.abs(dx) > Math.abs(dy)
                ? (dx >= 0f ? Direction.RIGHT : Direction.LEFT)
                : (dy >= 0f ? Direction.UP : Direction.DOWN);
        }

        previousX = x;
        previousY = y;
    }

    private void renderTransformation(SpriteBatch spriteBatch, TextureRegion baseFrame, TextureRegion upgradedFrame) {
        float progress = 1f - transformationTimeLeft / TRANSFORMATION_DURATION;
        float width = getCurrentWidth();
        float height = getCurrentHeight();
        float centerX = x + width * 0.5f;
        float centerY = y + height * 0.5f;
        float oldAlpha = MathUtils.clamp(1f - progress * 1.35f, 0f, 1f);
        float newAlpha = MathUtils.clamp((progress - 0.2f) / 0.8f, 0f, 1f);
        float auraAlpha = MathUtils.clamp(0.75f - progress * 0.55f, 0f, 1f);
        float auraScale = 1f + 0.18f * MathUtils.sin(progress * MathUtils.PI);

        spriteBatch.setColor(1f, 1f, 1f, oldAlpha);
        spriteBatch.draw(baseFrame, x, y, width, height);

        float auraX = x - width * (auraScale - 1f) * 0.5f;
        float auraY = y - height * (auraScale - 1f) * 0.5f;
        float auraWidth = width * auraScale;
        float auraHeight = height * auraScale;

        spriteBatch.setColor(1f, 0.92f, 0.55f, auraAlpha * 0.45f);
        spriteBatch.draw(baseFrame, auraX, auraY, auraWidth, auraHeight);

        spriteBatch.setColor(1f, 0.88f, 0.35f, auraAlpha * 0.35f);
        drawContained(spriteBatch, upgradedFrame, auraX, auraY, auraWidth, auraHeight);

        spriteBatch.setColor(1f, 1f, 1f, newAlpha);
        drawContained(spriteBatch, upgradedFrame, x, y, width, height);

        renderTransformationSparks(spriteBatch, centerX, centerY, width, height, progress);
        renderTransformationRing(spriteBatch, centerX, centerY, width, height, progress);
        spriteBatch.setColor(Color.WHITE);
    }

    private void renderTransformationSparks(SpriteBatch spriteBatch, float centerX, float centerY,
                                            float width, float height, float progress) {
        float ringRadius = Math.max(width, height) * (0.18f + progress * 0.42f);

        for (int i = 0; i < TRANSFORMATION_SPARK_COUNT; i++) {
            float baseAngle = (MathUtils.PI2 / TRANSFORMATION_SPARK_COUNT) * i;
            float angle = baseAngle + progress * 7.5f;
            float sparkX = centerX + MathUtils.cos(angle) * ringRadius;
            float sparkY = centerY + MathUtils.sin(angle) * ringRadius;
            float sparkSize = 6f + (i % 3) * 3f;
            float alpha = MathUtils.clamp(1f - progress * 0.85f, 0f, 1f);

            spriteBatch.setColor(1f, 0.9f - i * 0.03f, 0.35f + i * 0.04f, alpha);
            spriteBatch.draw(
                Sprites.uiPixelTexture,
                sparkX - sparkSize * 0.5f,
                sparkY - sparkSize * 0.5f,
                sparkSize,
                sparkSize
            );
        }

    }

    private void renderTransformationRing(SpriteBatch spriteBatch, float centerX, float centerY,
                                          float width, float height, float progress) {
        float alpha = MathUtils.clamp(0.7f - progress * 0.5f, 0f, 1f);
        float radiusX = width * (0.55f + progress * 0.35f);
        float radiusY = height * (0.55f + progress * 0.35f);
        float thickness = Math.max(3f, width * 0.022f);

        spriteBatch.setColor(1f, 0.82f, 0.28f, alpha);
        for (int i = 0; i < 24; i++) {
            float angle = (MathUtils.PI2 / 24f) * i + progress * 2.8f;
            float px = centerX + MathUtils.cos(angle) * radiusX;
            float py = centerY + MathUtils.sin(angle) * radiusY;
            float segW = thickness * (1.2f + 0.4f * MathUtils.cos(angle * 2f));
            float segH = thickness * (1.2f + 0.4f * MathUtils.sin(angle * 2f));
            spriteBatch.draw(
                Sprites.uiPixelTexture,
                px - segW * 0.5f,
                py - segH * 0.5f,
                segW,
                segH
            );
        }
    }

    private void renderLifebar(SpriteBatch spriteBatch) {
        UiRenderer.renderLifebar(spriteBatch, x, y, getCurrentWidth(), getCurrentHeight(), lives, PLAYER_LIVES_COUNT);
    }

    private void drawContained(SpriteBatch spriteBatch, TextureRegion frame, float x, float y, float boxWidth, float boxHeight) {
        float sourceWidth = frame.getRegionWidth();
        float sourceHeight = frame.getRegionHeight();
        if (sourceWidth <= 0f || sourceHeight <= 0f) {
            spriteBatch.draw(frame, x, y, boxWidth, boxHeight);
            return;
        }

        float scale = Math.min(boxWidth / sourceWidth, boxHeight / sourceHeight);
        float drawWidth = sourceWidth * scale;
        float drawHeight = sourceHeight * scale;
        float drawX = x + (boxWidth - drawWidth) * 0.5f;
        float drawY = y + (boxHeight - drawHeight) * 0.5f;

        spriteBatch.draw(frame, drawX, drawY, drawWidth, drawHeight);
    }

    public float getCurrentWidth() {
        return roomId == ROOM_MAIN_HALL
            ? PLAYER_WIDTH_IN_PIXELS * MAIN_HALL_SCALE
            : PLAYER_WIDTH_IN_PIXELS * PLAYER_RENDER_SCALE;
    }

    public float getCurrentHeight() {
        return roomId == ROOM_MAIN_HALL
            ? PLAYER_HEIGHT_IN_PIXELS * MAIN_HALL_SCALE
            : PLAYER_HEIGHT_IN_PIXELS * PLAYER_RENDER_SCALE;
    }
    public Direction getFacing() {
    return facing;
}
}
