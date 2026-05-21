package ee.taltech.examplegame.server.listener;

import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Listener;
import com.esotericsoftware.minlog.Log;
import ee.taltech.examplegame.server.game.GameInstance;
import message.GameJoinMessage;
import message.GamePauseMessage;
import message.PurchaseRequestMessage;
import message.UseGunMessage;
import message.UseKnifeMessage;
import message.UseVodkaMessage;

import java.util.HashMap;
import java.util.Map;

public class ServerListener extends Listener {

    private final Map<Integer, GameInstance> connectionToGame = new HashMap<>();
    private GameInstance multiplayerGame;

    @Override
    public void connected(Connection connection) {
        Log.info("Client connected: " +
                connection.getRemoteAddressTCP().getAddress().getHostAddress());
        super.connected(connection);
    }

    @Override
    public void disconnected(Connection connection) {
        Log.info("Client disconnected");

        GameInstance game = connectionToGame.remove(connection.getID());

        if (game != null) {
            game.removeConnection(connection);

            if (game == multiplayerGame && game.getPlayerCount() == 0) {
                multiplayerGame = null;
                System.out.println("SERVER: multiplayer cleared");
            }
        }

        super.disconnected(connection);
    }

    @Override
    public void received(Connection connection, Object object) {

        Log.debug("Received message from client (" +
                connection.getRemoteAddressTCP().getAddress().getHostAddress() +
                "): " + object);

        if (object instanceof GameJoinMessage msg) {

            boolean botsOnly = msg.isBotsOnly();

            System.out.println("SERVER: join request, botsOnly = " + botsOnly);
            if (connectionToGame.containsKey(connection.getID())) {
                System.out.println("SERVER: already in game, ignoring");
                return;
            }

            if (botsOnly) {
                createBotGame(connection);
            } else {
                joinMultiplayer(connection);
            }

            return;
        }

        if (object instanceof GamePauseMessage pause) {
            GameInstance game = connectionToGame.get(connection.getID());

            if (game != null) {
                game.setConnectionPaused(connection, pause.isPaused());
            }
        }

        if (object instanceof UseVodkaMessage) {
            System.out.println("SERVER GOT VODKA MESSAGE");

            GameInstance game = connectionToGame.get(connection.getID());

            if (game != null) {
                System.out.println("SERVER FOUND GAME FOR VODKA");
                game.handleUseVodka(connection);
            } else {
                System.out.println("SERVER GAME IS NULL FOR VODKA");
            }

            return;
        }

        if (object instanceof PurchaseRequestMessage purchaseRequest) {
            GameInstance game = connectionToGame.get(connection.getID());

            if (game != null) {
                game.handlePurchase(connection, purchaseRequest.getItemIndex());
            }

            return;
        }

        if (object instanceof UseKnifeMessage) {
            GameInstance game = connectionToGame.get(connection.getID());

            if (game != null) {
                game.spawnBossIfPlayerInMainHall(connection);
            }

            return;
        }

        if (object instanceof UseGunMessage) {
            GameInstance game = connectionToGame.get(connection.getID());

            if (game != null) {
                game.handleUseGun(connection);
            }

            return;
        }

        super.received(connection, object);
    }

    private void createBotGame(Connection connection) {

        System.out.println("SERVER: creating bot game");

        GameInstance game = new GameInstance(this, connection, true);
        game.start();

        connectionToGame.put(connection.getID(), game);
    }

    private void joinMultiplayer(Connection connection) {

        if (multiplayerGame == null) {
            System.out.println("SERVER: creating multiplayer game");

            multiplayerGame = new GameInstance(this, connection, false);
            multiplayerGame.start();
        } else {
            System.out.println("SERVER: adding to multiplayer");

            multiplayerGame.addConnection(connection);
        }

        connectionToGame.put(connection.getID(), multiplayerGame);
    }

    public void disposeGame(GameInstance gameInstance) {

        connectionToGame.entrySet().removeIf(e -> e.getValue() == gameInstance);

        if (gameInstance == multiplayerGame) {
            multiplayerGame = null;
            System.out.println("SERVER: multiplayer disposed");
        }
    }
}
