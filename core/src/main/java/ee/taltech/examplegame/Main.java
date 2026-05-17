package ee.taltech.examplegame;

import java.util.HashMap;
import java.util.Map;

import com.badlogic.gdx.Game;
import ee.taltech.examplegame.network.ServerConnection;
import ee.taltech.examplegame.screen.TitleScreen;
import ee.taltech.examplegame.util.AudioManager;

/**
 * Extending the Game class in here is very important for multiple screen
 * support (title screen, lobby screen, etc.) in the game.
 */
public class Main extends Game {

    public enum ItemType {
        VODKA,
        KNIFE,
        GUN,
        VITAMINS
    }

    public static Main INSTANCE;
    public final Map<ItemType, Integer> inventory = new HashMap<>();
    public static final int MAX_INVENTORY_SIZE = 4;
    public int playerScore = 0;
    public int playerMoney = 0;

    @Override
    public void create() {

        INSTANCE = this;

        AudioManager.load();

        // establish connection to the server
        ServerConnection.getInstance().connect();

        // display the title screen to the user
        setScreen(new TitleScreen(this));
    }

    @Override
    public void dispose() {
        AudioManager.dispose();
        super.dispose();
    }
}
