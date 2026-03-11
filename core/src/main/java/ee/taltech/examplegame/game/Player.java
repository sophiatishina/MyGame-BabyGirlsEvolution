package ee.taltech.examplegame.game;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.Animation;

import static constant.Constants.PLAYER_HEIGHT_IN_PIXELS;
import static constant.Constants.PLAYER_WIDTH_IN_PIXELS;

public class Player {

    private final int id;

    private float x;
    private float y;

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
    }
}