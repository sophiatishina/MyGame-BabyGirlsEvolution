package ee.taltech.examplegame.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import ee.taltech.examplegame.util.Sprites;

import static constant.Constants.LEVEL_TWO_SCORE_THRESHOLD;
import static constant.Constants.PLAYER_HEIGHT_IN_PIXELS;
import static constant.Constants.PLAYER_LIVES_COUNT;
import static constant.Constants.PLAYER_WIDTH_IN_PIXELS;
import static constant.Constants.ROOM_MAIN_HALL;

public class Player {
    private static final float MAIN_HALL_SCALE = 0.42f;
    private static final float TRANSFORMATION_DURATION = 1.1f;
    private static final int TRANSFORMATION_SPARK_COUNT = 10;

    private final int id;

    private float x;
    private float y;
    private int lives = PLAYER_LIVES_COUNT;
    private int roomId;
    private int score = 0;

    private float stateTime = 0;

    private boolean movingLeft = false;
    private boolean movingRight = false;
    private boolean moving = false;

    private Animation<TextureRegion> walkRight;
    private Animation<TextureRegion> walkLeft;

    private Texture walkr1;
    private Texture walkr2;
    private Texture walkl1;
    private Texture walkl2;
    private Texture levelTwoTexture;
    private float transformationTimeLeft = 0f;
    private boolean wasLevelTwo = false;

    public Player(int id) {
        this.id = id;

        walkr1 = new Texture("sprites/walkr1.png");
        walkr2 = new Texture("sprites/walkr2.png");
        walkl1 = new Texture("sprites/walkl1.png");
        walkl2 = new Texture("sprites/walkl2.png");
        levelTwoTexture = new Texture("sprites/r.png");

        TextureRegion r1 = new TextureRegion(walkr1);
        TextureRegion r2 = new TextureRegion(walkr2);
        TextureRegion l1 = new TextureRegion(walkl1);
        TextureRegion l2 = new TextureRegion(walkl2);

        walkRight = new Animation<>(0.15f, r1, r2);
        walkLeft = new Animation<>(0.15f, l1, l2);
    }

    public void update(float delta) {
        if (transformationTimeLeft > 0f) {
            transformationTimeLeft = Math.max(0f, transformationTimeLeft - delta);
        }
        if (moving) {
            stateTime += delta;
        }
    }

    public void setX(float x) {
        float diff = x - this.x;

        if (diff > 0.01f) {
            movingRight = true;
            movingLeft = false;
            moving = true;
        } else if (diff < -0.01f) {
            movingLeft = true;
            movingRight = false;
            moving = true;
        } else {
            moving = false;
        }

        this.x = x;
    }

    public void setY(float y) {
        this.y = y;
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
        boolean isNowLevelTwo = score >= LEVEL_TWO_SCORE_THRESHOLD;
        if (!wasLevelTwo && isNowLevelTwo) {
            transformationTimeLeft = TRANSFORMATION_DURATION;
        }
        this.score = score;
        wasLevelTwo = isNowLevelTwo;
    }

    public void render(SpriteBatch spriteBatch) {
        TextureRegion baseFrame = resolveBaseFrame();
        boolean isLevelTwo = score >= LEVEL_TWO_SCORE_THRESHOLD;

        if (transformationTimeLeft > 0f) {
            renderTransformation(spriteBatch, baseFrame);
            renderLifebar(spriteBatch);
            return;
        }

        if (isLevelTwo) {
            spriteBatch.draw(
                levelTwoTexture,
                x,
                y,
                getCurrentWidth(),
                getCurrentHeight()
            );
            renderLifebar(spriteBatch);
            return;
        }

        spriteBatch.draw(
            baseFrame,
            x,
            y,
            getCurrentWidth(),
            getCurrentHeight()
        );

        renderLifebar(spriteBatch);
    }

    private TextureRegion resolveBaseFrame() {
        TextureRegion frame;

        if (movingRight) {
            frame = walkRight.getKeyFrame(stateTime, true);
        } else if (movingLeft) {
            frame = walkLeft.getKeyFrame(stateTime, true);
        } else {
            frame = walkRight.getKeyFrame(0);
        }
        return frame;
    }

    private void renderTransformation(SpriteBatch spriteBatch, TextureRegion baseFrame) {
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
        spriteBatch.draw(levelTwoTexture, auraX, auraY, auraWidth, auraHeight);

        spriteBatch.setColor(1f, 1f, 1f, newAlpha);
        spriteBatch.draw(levelTwoTexture, x, y, width, height);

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

    private float getCurrentWidth() {
        return roomId == ROOM_MAIN_HALL ? PLAYER_WIDTH_IN_PIXELS * MAIN_HALL_SCALE : PLAYER_WIDTH_IN_PIXELS;
    }

    private float getCurrentHeight() {
        return roomId == ROOM_MAIN_HALL ? PLAYER_HEIGHT_IN_PIXELS * MAIN_HALL_SCALE : PLAYER_HEIGHT_IN_PIXELS;
    }
}
