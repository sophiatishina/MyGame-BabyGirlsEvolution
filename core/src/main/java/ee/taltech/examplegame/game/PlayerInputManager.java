package ee.taltech.examplegame.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import ee.taltech.examplegame.network.ServerConnection;
import message.PlayerMovementMessage;
import message.PlayerShootingMessage;
import message.dto.Direction;

/**
 * Listens for user input in the GameScreen regarding player movement and shooting,
 * forwards the corresponding messages to the server.
 */
public class PlayerInputManager {

    public void handleMovementInput() {
        var movementMessage = new PlayerMovementMessage();

        if (Gdx.input.isKeyPressed(Input.Keys.W)) {
            movementMessage.setDirection(Direction.UP);
        } else if (Gdx.input.isKeyPressed(Input.Keys.A)) {
            movementMessage.setDirection(Direction.LEFT);
        } else if (Gdx.input.isKeyPressed(Input.Keys.S)) {
            movementMessage.setDirection(Direction.DOWN);
        } else if (Gdx.input.isKeyPressed(Input.Keys.D)) {
            movementMessage.setDirection(Direction.RIGHT);
        }

        if (movementMessage.getDirection() == null) {
            return;
        }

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
