package ee.taltech.examplegame.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;

public class StoreScreen extends ScreenAdapter {

    private final Game game;
    private SpriteBatch spriteBatch;
    private Texture storeBackground;

    public StoreScreen(Game game) {
        this.game = game;
    }

    @Override
    public void show() {
        spriteBatch = new SpriteBatch();
        storeBackground = new Texture("sprites/shop.png"); // Ensure this texture exists
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0, 0, 0, 1);
        spriteBatch.begin();
        spriteBatch.draw(storeBackground, 0, 0);
        spriteBatch.end();
    }

    @Override
    public void resize(int width, int height) {
        // Handle resizing if necessary
    }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        spriteBatch.dispose();
        storeBackground.dispose();
    }
}
