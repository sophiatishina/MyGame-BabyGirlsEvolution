package ee.taltech.examplegame.screen.overlay;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import ee.taltech.examplegame.network.ServerConnection;
import message.GameStateMessage;
import message.dto.PlayerState;

import static constant.Constants.PLAYER_LIVES_COUNT;
import static constant.Constants.ROOM_GARDEROBE;
import static constant.Constants.ROOM_MAIN_HALL;
import static ee.taltech.examplegame.component.LabelComponents.createLabelWithBackground;
import static ee.taltech.examplegame.util.Sprites.uiPixelTexture;

public class Hud {

    private static final Integer TABLE_PADDING_TOP = 20;
    private final Stage stage;
    private final Integer localPlayerId;
    private final Label playerLivesLabel;
    private final Label playerScoreLabel;
    private final Label enemyLivesLabel;
    private final Label statusLabel;
    private final Label centerStatusLabel;
    private boolean localPlayerLost;


    /**
     * Info overlay that contains information about: player names, lives, game status, game time.
     *
     * @param spriteBatch used for rendering all visual elements. Using the same spritebatch as the Arena (players,
     *                    bullets etc.) helps with scaling and resizing
     */
    public Hud(SpriteBatch spriteBatch) {
        localPlayerId = ServerConnection.getInstance().getClient().getID();

        Viewport viewport = new ScreenViewport(new OrthographicCamera());

        // Create a stage to render the HUD content
        stage = new Stage(viewport, spriteBatch);

        // Create a table to display fields such as lives count
        Table table = createHudTable();
        table.setDebug(false);  // true - outline all table cells, labels with a red line (makes table non-transparent)
        playerLivesLabel = createLabelWithBackground("Player HP: " + PLAYER_LIVES_COUNT, Color.WHITE, 24);
        playerScoreLabel = createLabelWithBackground("Score: 0", Color.WHITE, 24);
        enemyLivesLabel = createLabelWithBackground("Bots left: 0", Color.WHITE, 24);
        statusLabel = createLabelWithBackground("Kill all bots", Color.WHITE, 28);
        centerStatusLabel = createLabelWithBackground("You lost", Color.WHITE, 42);
        centerStatusLabel.setVisible(false);
        table.add(playerLivesLabel).padRight(16);
        table.add(playerScoreLabel).padRight(16);
        table.add(enemyLivesLabel).padRight(16);
        table.add(statusLabel);
        stage.addActor(table);
        Table centerTable = new Table();
        centerTable.setFillParent(true);
        centerTable.center();
        centerTable.add(centerStatusLabel);
        stage.addActor(centerTable);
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
    public void render(GameStateMessage gameStateMessage) {
        updateLabels(gameStateMessage);
        if (localPlayerLost) {
            Viewport viewport = stage.getViewport();
            SpriteBatch batch = (SpriteBatch) stage.getBatch();
            batch.begin();
            batch.setColor(0f, 0f, 0f, 0.45f);
            batch.draw(uiPixelTexture, 0, 0, viewport.getWorldWidth(), viewport.getWorldHeight());
            batch.setColor(Color.WHITE);
            batch.end();
        }
        stage.draw();
    }

    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    private void updateLabels(GameStateMessage gameStateMessage) {
        int playerLives = gameStateMessage.getPlayerStates()
            .stream()
            .filter(playerState -> playerState.getId() == localPlayerId)
            .findFirst()
            .map(PlayerState::getLives)
            .orElse(PLAYER_LIVES_COUNT);

        int localPlayerRoomId = gameStateMessage.getPlayerStates()
            .stream()
            .filter(playerState -> playerState.getId() == localPlayerId)
            .findFirst()
            .map(PlayerState::getRoomId)
            .orElse(0);

        int playerScore = gameStateMessage.getPlayerStates()
            .stream()
            .filter(playerState -> playerState.getId() == localPlayerId)
            .findFirst()
            .map(PlayerState::getScore)
            .orElse(0);

        int enemiesLeft = (int) gameStateMessage.getEnemyStates()
            .stream()
            .filter(enemyState -> enemyState.getRoomId() == localPlayerRoomId)
            .count();

        playerLivesLabel.setText("Player HP: " + playerLives);
        playerScoreLabel.setText("Score: " + playerScore);
        enemyLivesLabel.setText("Bots left: " + enemiesLeft);
        statusLabel.setText(resolveStatus(playerLives, enemiesLeft, localPlayerRoomId));
        localPlayerLost = playerLives <= 0;
        centerStatusLabel.setVisible(localPlayerLost);
        centerStatusLabel.toFront();
    }

    private String resolveStatus(int playerLives, int enemiesLeft, int localPlayerRoomId) {
        if (playerLives <= 0) {
            return "You lost";
        }
        if (localPlayerRoomId == ROOM_MAIN_HALL) {
            return "Survive in Main Hall";
        }
        if (localPlayerRoomId != ROOM_GARDEROBE) {
            return "Go to Garderobe";
        }
        return enemiesLeft <= 0 ? "Go to Main Hall" : "Kill all bots";
    }

}
