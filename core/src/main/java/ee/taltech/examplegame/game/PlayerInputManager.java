package ee.taltech.examplegame.game;

import com.badlogic.gdx.Gdx;
import ee.taltech.examplegame.network.ServerConnection;
import message.dto.Direction;
import message.PlayerMovementMessage;

/**
 * Listens for user input in the GameScreen regarding player movement and shooting,
 * forwards the corresponding messages to the server.
 */
public class PlayerInputManager {

    public void handleMovementInput() {
        var movementMessage = new PlayerMovementMessage();

        // detect key presses and send a movement message with the desired direction to the server
        //Liikumissuund klaviatuurisisendi põhjal.
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.W)) {
            movementMessage.setDirection(Direction.UP);
        } else if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.A)) {
            movementMessage.setDirection(Direction.LEFT);
        } else if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.S)) {
            movementMessage.setDirection(Direction.DOWN);
        } else if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.D)) {
            movementMessage.setDirection(Direction.RIGHT);
        }

        // don't send anything if player is not moving
        if (movementMessage.getDirection() == null) return;

        // message is sent to the server
        ServerConnection
            .getInstance()
            .getClient()
            .sendUDP(movementMessage);  // UDP, because nothing bad happens when some messages don't reach the server
    }
}
