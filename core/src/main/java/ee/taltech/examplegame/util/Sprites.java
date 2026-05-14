package ee.taltech.examplegame.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

public class Sprites {
    //Tegelasel ja kuulil on õige pilt.
    public static final Texture taltechMapTexture = new Texture("sprites/taltech-map.png");
    public static final Texture garderobeMapTexture = new Texture("sprites/Garderobe.png");
    public static final Texture mainHallMapTexture = new Texture("sprites/MainHall.jpg");
    public static final Texture escapeWindowTexture = new Texture("sprites/esc_window.png");
    public static final Texture pauseResumeButtonTexture = new Texture("sprites/pause_resume_button.png");
    public static final Texture pauseSettingsButtonTexture = new Texture("sprites/pause_settings_button.png");
    public static final Texture pauseExitToMenuButtonTexture = new Texture("sprites/pause_exit_to_menu_button.png");
    public static final Texture infoButtonTexture = new Texture("button/info_button.png");
    public static final Texture bulletTexture = new Texture("sprites/bullet.png");
    public static final Texture playerWalkRightTexture1 = new Texture("sprites/walkr1.png");
    public static final Texture playerWalkRightTexture2 = new Texture("sprites/walkr2.png");
    public static final Texture playerWalkLeftTexture1 = new Texture("sprites/walkl1.png");
    public static final Texture playerWalkLeftTexture2 = new Texture("sprites/walkl2.png");
    public static final Texture enemyRightTexture1 = new Texture("sprites/enemy_right1.png");
    public static final Texture enemyRightTexture2 = new Texture("sprites/enemy_right2.png");
    public static final Texture enemyLeftTexture1 = new Texture("sprites/enemy_left1.png");
    public static final Texture enemyLeftTexture2 = new Texture("sprites/enemy_left2.png");
    public static final Texture enemyUpTexture = new Texture("sprites/enemy_up.png");
    public static final Texture enemyDownTexture = new Texture("sprites/enemy_down.png");
    public static final Texture secondRightTexture1 = new Texture("sprites/second_right1.PNG");
    public static final Texture secondRightTexture2 = new Texture("sprites/second_right2.PNG");
    public static final Texture secondLeftTexture1 = new Texture("sprites/second_left1.PNG");
    public static final Texture secondLeftTexture2 = new Texture("sprites/second_left2.PNG");
    public static final Texture secondUpTexture = new Texture("sprites/second_up.PNG");
    public static final Texture secondDownTexture = new Texture("sprites/second_down.PNG");
    public static final Texture finalLeftTexture = new Texture("sprites/final_left.png");
    public static final Texture finalRightTexture = new Texture("sprites/final_right.png");
    public static final Texture finalUpTexture = new Texture("sprites/final_up.png");
    public static final Texture finalDownTexture = new Texture("sprites/final_down.png");
    public static final TextureRegion enemyRightRegion1 = new TextureRegion(enemyRightTexture1);
    public static final TextureRegion enemyRightRegion2 = new TextureRegion(enemyRightTexture2);
    public static final TextureRegion enemyLeftRegion1 = new TextureRegion(enemyLeftTexture1);
    public static final TextureRegion enemyLeftRegion2 = new TextureRegion(enemyLeftTexture2);
    public static final TextureRegion enemyUpRegion = new TextureRegion(enemyUpTexture);
    public static final TextureRegion enemyDownRegion = new TextureRegion(enemyDownTexture);
    public static final TextureRegion bossDownRegion = new TextureRegion(new Texture("sprites/boss_down.png"));
    public static final TextureRegion bossDownRegion1 = new TextureRegion(new Texture("sprites/boss_down1.png"));
    public static final TextureRegion bossLeftRegion = new TextureRegion(new Texture("sprites/boss_left.png"));
    public static final TextureRegion bossLeftRegion1 = new TextureRegion(new Texture("sprites/boss_left1.png"));
    public static final TextureRegion bossRightRegion = new TextureRegion(new Texture("sprites/boss_right.png"));
    public static final TextureRegion bossRightRegion1 = new TextureRegion(new Texture("sprites/boss_right1.png"));
    public static final TextureRegion bossUpRegion = new TextureRegion(new Texture("sprites/boss_up.png"));
    public static final TextureRegion bossUpRegion1 = new TextureRegion(new Texture("sprites/boss_up1.png"));
    public static final TextureRegion secondRightRegion1 = createTrimmedRegion("sprites/second_right1.PNG", secondRightTexture1);
    public static final TextureRegion secondRightRegion2 = createTrimmedRegion("sprites/second_right2.PNG", secondRightTexture2);
    public static final TextureRegion secondLeftRegion1 = createTrimmedRegion("sprites/second_left1.PNG", secondLeftTexture1);
    public static final TextureRegion secondLeftRegion2 = createTrimmedRegion("sprites/second_left2.PNG", secondLeftTexture2);
    public static final TextureRegion secondUpRegion = createTrimmedRegion("sprites/second_up.PNG", secondUpTexture);
    public static final TextureRegion secondDownRegion = createTrimmedRegion("sprites/second_down.PNG", secondDownTexture);
    public static final TextureRegion finalLeftRegion = createTrimmedRegion("sprites/final_left.png", finalLeftTexture);
    public static final TextureRegion finalRightRegion = createTrimmedRegion("sprites/final_right.png", finalRightTexture);
    public static final TextureRegion finalUpRegion = createTrimmedRegion("sprites/final_up.png", finalUpTexture);
    public static final TextureRegion finalDownRegion = createTrimmedRegion("sprites/final_down.png", finalDownTexture);
    public static final Texture uiPixelTexture = createUiPixelTexture();
    public static final Texture moneyTexture = new Texture("sprites/money.png");

    private static Texture createUiPixelTexture() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(1f, 1f, 1f, 1f);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    private static TextureRegion createTrimmedRegion(String path, Texture texture) {
        Pixmap pixmap = new Pixmap(Gdx.files.internal(path));
        int minX = pixmap.getWidth();
        int minY = pixmap.getHeight();
        int maxX = -1;
        int maxY = -1;

        for (int y = 0; y < pixmap.getHeight(); y++) {
            for (int x = 0; x < pixmap.getWidth(); x++) {
                if ((pixmap.getPixel(x, y) & 0x000000ff) == 0) {
                    continue;
                }
                if (x < minX) minX = x;
                if (y < minY) minY = y;
                if (x > maxX) maxX = x;
                if (y > maxY) maxY = y;
            }
        }

        pixmap.dispose();

        if (maxX < minX || maxY < minY) {
            return new TextureRegion(texture);
        }

        return new TextureRegion(texture, minX, minY, maxX - minX + 1, maxY - minY + 1);
    }
}
