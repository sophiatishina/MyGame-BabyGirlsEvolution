package ee.taltech.examplegame.server.listener;

import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Listener;
import ee.taltech.examplegame.server.game.GameInstance;
import message.PlayerChatMessage;

public class PlayerChatListener extends Listener {
    private final GameInstance game;

    public PlayerChatListener(GameInstance game) {
        this.game = game;
    }

    @Override
    public void received(Connection connection, Object object) {
        super.received(connection, object);

        if (object instanceof PlayerChatMessage chatMessage) {
            game.handlePlayerChat(connection, chatMessage.getText());
        }
    }
}
