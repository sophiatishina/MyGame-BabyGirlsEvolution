package ee.taltech.examplegame.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import ee.taltech.examplegame.util.Sprites;

import static constant.Constants.ENEMY_LIFEBAR_HEIGHT_IN_PIXELS;
import static constant.Constants.ENEMY_LIFEBAR_OFFSET_Y;
import static constant.Constants.ENEMY_LIFEBAR_WIDTH_IN_PIXELS;
import static constant.Constants.PLAYER_HEIGHT_IN_PIXELS;
import static constant.Constants.PLAYER_LIVES_COUNT;
import static constant.Constants.PLAYER_WIDTH_IN_PIXELS;

public class Player {

    private final int id;

    private float x;
    private float y;
    private int lives = PLAYER_LIVES_COUNT;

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

    public Player(int id) {
        this.id = id;

        walkr1 = new Texture("sprites/walkr1.png");
        walkr2 = new Texture("sprites/walkr2.png");
        walkl1 = new Texture("sprites/walkl1.png");
        walkl2 = new Texture("sprites/walkl2.png");

        TextureRegion r1 = new TextureRegion(walkr1);
        TextureRegion r2 = new TextureRegion(walkr2);
        TextureRegion l1 = new TextureRegion(walkl1);
        TextureRegion l2 = new TextureRegion(walkl2);

        walkRight = new Animation<>(0.15f, r1, r2);
        walkLeft = new Animation<>(0.15f, l1, l2);
    }

    public void update(float delta) {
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

    public int getLives() {
        return lives;
    }

    public void render(SpriteBatch spriteBatch) {
        TextureRegion frame;

        if (movingRight) {
            frame = walkRight.getKeyFrame(stateTime, true);
        } else if (movingLeft) {
            frame = walkLeft.getKeyFrame(stateTime, true);
        } else {
            frame = walkRight.getKeyFrame(0);
        }

        spriteBatch.draw(
                frame,
                x,
                y,
                PLAYER_WIDTH_IN_PIXELS,
                PLAYER_HEIGHT_IN_PIXELS
        );

        renderLifebar(spriteBatch);
    }

    private void renderLifebar(SpriteBatch spriteBatch) {
        float barX = x - (ENEMY_LIFEBAR_WIDTH_IN_PIXELS - PLAYER_WIDTH_IN_PIXELS) * 0.5f;
        float barY = y + PLAYER_HEIGHT_IN_PIXELS + ENEMY_LIFEBAR_OFFSET_Y;
        float healthRatio = MathUtils.clamp((float) lives / PLAYER_LIVES_COUNT, 0f, 1f);

        spriteBatch.setColor(Color.DARK_GRAY);
        spriteBatch.draw(
            Sprites.uiPixelTexture,
            barX,
            barY,
            ENEMY_LIFEBAR_WIDTH_IN_PIXELS,
            ENEMY_LIFEBAR_HEIGHT_IN_PIXELS
        );

        spriteBatch.setColor(Color.GREEN);
        spriteBatch.draw(
            Sprites.uiPixelTexture,
            barX,
            barY,
            ENEMY_LIFEBAR_WIDTH_IN_PIXELS * healthRatio,
            ENEMY_LIFEBAR_HEIGHT_IN_PIXELS
        );

        spriteBatch.setColor(Color.WHITE);
    }
}
