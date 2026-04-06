package ee.taltech.examplegame.util;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

public class Sprites {
    //Tegelasel ja kuulil on õige pilt.
    public static final Texture playerTexture = new Texture("sprites/koalio-single.png");
    public static final Texture taltechMapTexture = new Texture("sprites/taltech-map.png");
    public static final Texture garderobeMapTexture = new Texture("sprites/Garderobe.png");
    public static final Texture mainHallMapTexture = new Texture("sprites/MainHall.jpg");
    public static final Texture bulletTexture = new Texture("sprites/bullet.png");
    public static final Texture enemyTexture = new Texture("sprites/enemy.png");
    public static final Texture enemyRightTexture1 = new Texture("sprites/enemy_right1.png");
    public static final Texture enemyRightTexture2 = new Texture("sprites/enemy_right2.png");
    public static final Texture enemyLeftTexture1 = new Texture("sprites/enemy_left1.png");
    public static final Texture enemyLeftTexture2 = new Texture("sprites/enemy_left2.png");
    public static final Texture enemyUpTexture = new Texture("sprites/enemy_up.png");
    public static final Texture enemyDownTexture = new Texture("sprites/enemy_down.png");
    public static final TextureRegion enemyRightRegion1 = new TextureRegion(enemyRightTexture1);
    public static final TextureRegion enemyRightRegion2 = new TextureRegion(enemyRightTexture2);
    public static final TextureRegion enemyLeftRegion1 = new TextureRegion(enemyLeftTexture1);
    public static final TextureRegion enemyLeftRegion2 = new TextureRegion(enemyLeftTexture2);
    public static final TextureRegion enemyUpRegion = new TextureRegion(enemyUpTexture);
    public static final TextureRegion enemyDownRegion = new TextureRegion(enemyDownTexture);
    public static final Texture uiPixelTexture = createUiPixelTexture();

    private static Texture createUiPixelTexture() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(1f, 1f, 1f, 1f);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }
}
