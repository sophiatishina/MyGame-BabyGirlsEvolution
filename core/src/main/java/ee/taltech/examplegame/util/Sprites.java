package ee.taltech.examplegame.util;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

public class Sprites {
    //Tegelasel ja kuulil on õige pilt.
    public static final Texture playerTexture = new Texture("sprites/koalio-single.png");
    public static final Texture taltechMapTexture = new Texture("sprites/taltech-map.png");
    public static final Texture garderobeMapTexture = new Texture("sprites/Garderobe.png");
    public static final Texture bulletTexture = new Texture("sprites/bullet.png");
    public static final Texture enemyTexture = new Texture("sprites/enemy.png");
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
