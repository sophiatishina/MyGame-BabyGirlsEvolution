package ee.taltech.examplegame.screen.overlay;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.network.ServerConnection;
import message.GameStateMessage;
import message.dto.PlayerState;

import java.util.List;

import static constant.Constants.PLAYER_LIVES_COUNT;
import static ee.taltech.examplegame.component.LabelComponents.createLabel;
import static ee.taltech.examplegame.component.LabelComponents.createLabelWithBackground;

public class Hud {

    private static final Integer TABLE_PADDING_TOP = 20;
    public static final Integer GAME_STATUS_LABEL_PADDING_TOP = 150;
    public static final String INITIAL_LIVES_COUNT = String.valueOf(PLAYER_LIVES_COUNT);

    private final Stage stage;
    private final Integer localPLayerId;

    /**
     * Info overlay that contains information about: player names, lives, game status, game time.
     *
     * @param spriteBatch used for rendering all visual elements. Using the same spritebatch as the Arena (players,
     *                    bullets etc.) helps with scaling and resizing
     */
    public Hud(SpriteBatch spriteBatch) {
        localPLayerId = ServerConnection.getInstance().getClient().getID();

        // The viewport with current hardcoded width and height works decently with most screen/window sizes
        // There's no need for additional font re-scaling when adjusting the window size
        Viewport viewport = new FitViewport(640, 480, new OrthographicCamera());

        // Create a stage to render the HUD content
        stage = new Stage(viewport, spriteBatch);

        // Create a table to display fields such as lives count
        Table table = createHudTable();
        table.setDebug(false);  // true - outline all table cells, labels with a red line (makes table non-transparent)
        stage.addActor(table);
    }

    /**
     * Table manages where different fields such as player names and lives are displayed on the screen
     */
    private Table createHudTable() {

        Table table = new Table();
        table.setFillParent(true);  // Fill whole screen
        table.top();  // Align the table's content to the top
        table.padTop(TABLE_PADDING_TOP);

        return table;
    }

    /**
     * Stage, which contains all HUD content, must be re-rendered each frame, even if there are no changes.
     */
    public void render() {
        stage.draw();
    }


}
