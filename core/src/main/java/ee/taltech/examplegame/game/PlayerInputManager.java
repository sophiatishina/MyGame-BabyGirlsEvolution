package ee.taltech.examplegame.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import ee.taltech.examplegame.network.ServerConnection;
import message.PlayerMovementMessage;
import message.PlayerShootingMessage;

/**
 * Listens for user input in the GameScreen regarding player movement and shooting,
 * forwards the corresponding messages to the server.
 */
public class PlayerInputManager {

    public void handleMovementInput() {
        var movementMessage = new PlayerMovementMessage();

        movementMessage.setUp(Gdx.input.isKeyPressed(Input.Keys.W));
        movementMessage.setDown(Gdx.input.isKeyPressed(Input.Keys.S));
        movementMessage.setLeft(Gdx.input.isKeyPressed(Input.Keys.A));
        movementMessage.setRight(Gdx.input.isKeyPressed(Input.Keys.D));

        ServerConnection
                .getInstance()
                .getClient()
                .sendUDP(movementMessage);
    }

    public void handleShootingInput(Arena arena) {
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            return;
        }

        var mouseWorldPosition = arena.getMouseWorldPosition();
        var shootingMessage = new PlayerShootingMessage();
        shootingMessage.setTargetX(mouseWorldPosition.x);
        shootingMessage.setTargetY(mouseWorldPosition.y);

        ServerConnection
            .getInstance()
            .getClient()
            .sendUDP(shootingMessage);
    }
}
