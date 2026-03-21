package ee.taltech.examplegame.server.game;

import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.minlog.Log;

import ee.taltech.examplegame.server.game.object.Bullet;
import ee.taltech.examplegame.server.game.object.Enemy;
import ee.taltech.examplegame.server.game.object.Player;
import ee.taltech.examplegame.server.listener.ServerListener;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import static constant.Constants.*;

/**
 * Represents the game logic and server-side management of the game instance.
 * Handles player connections, game state updates, bullet collisions, and communication with clients.
 * <p>
 * This class extends {@link Thread} because the game loop needs to run continuously
 * in the background, independent of other server operations. By running in a separate thread,
 * it ensures that the game state updates at a fixed tick rate without blocking other processes in the main server.
 */
public class GameInstance extends Thread {
    private static final List<float[]> GARDEROBE_SPAWN_POINTS = List.of(
        new float[]{520f, 120f},
        new float[]{920f, 120f},
        new float[]{1420f, 120f},
        new float[]{560f, 520f},
        new float[]{1320f, 560f},
        new float[]{1560f, 860f}
    );

    private final ServerListener server;
    private final GameStateHandler gameStateHandler = new GameStateHandler();
    private final BulletCollisionHandler collisionHandler = new BulletCollisionHandler();
    private final EnemyDealtDamageHandler enemyDealtDamageHandler = new EnemyDealtDamageHandler();

    private final Set<Connection> connections = new HashSet<>();  // Avoid a connection (player) joining the game twice
    private final List<Player> players = new ArrayList<>();
    private List<Bullet> bullets = new ArrayList<>();
    private List<Enemy> enemies = new ArrayList<>();

    private boolean inGarderobe = false;

    /**
     * Initializes the game instance.
     *
     * @param server Reference to ServerListener to call dispose() when the game is finished or all players leave.
     * @param firstConnection Connection of the first player.
     */
    public GameInstance(ServerListener server, Connection firstConnection) {
        this.server = server;
        Player newPlayer = new Player(firstConnection, this);
        players.add(newPlayer);
        connections.add(firstConnection);
        if (hasEnoughPlayers()) {
            gameStateHandler.setAllPlayersHaveJoined(true);
        }
    }

    public void addBullet(Bullet bullet) {
        this.bullets.add(bullet);
    }

    public List<Enemy> getEnemies() {
        return enemies;
    }

    /**
     * Check if the game has the required number of players to start.
     */
    public boolean hasEnoughPlayers() {
        return connections.size() == PLAYER_COUNT_IN_GAME;
    }

    public boolean isInGarderobe() {
        return inGarderobe;
    }

    public void setInGarderobe(boolean inGarderobe) {
        this.inGarderobe = inGarderobe;
    }

    /**
     * Adds a new connection and player to the game.
     * If the required number of players is reached, the game is ready to start.
     *
     * @param connection Connection to the client side of the player.
     */
    public void addConnection(Connection connection) {
        if (hasEnoughPlayers()) {
            Log.info("Cannot add connection: Required number of players already connected.");
            return;
        }

        // Add new player and connection
        Player newPlayer = new Player(connection, this);
        players.add(newPlayer);
        connections.add(connection);

        // Check if the game is ready to start
        if (hasEnoughPlayers()) {
            gameStateHandler.setAllPlayersHaveJoined(true);
        }
    }

    private void addEnemy(float x, float y, int lives) {
        enemies.add(new Enemy(x, y, lives));
    }

    private void spawnGarderobeEnemies() {
        List<float[]> shuffledSpawnPoints = new ArrayList<>(GARDEROBE_SPAWN_POINTS);
        Collections.shuffle(shuffledSpawnPoints, ThreadLocalRandom.current());

        for (int i = 0; i < Math.min(ENEMY_COUNT_IN_GARDEROBE, shuffledSpawnPoints.size()); i++) {
            float[] spawnPoint = shuffledSpawnPoints.get(i);
            addEnemy(spawnPoint[0], spawnPoint[1], ENEMY_LIVES_COUNT);
        }
    }

    private void updateEnemies() {
        if (!inGarderobe) {
            return;
        }

        List<Player> alivePlayers = players.stream()
            .filter(player -> player.getLives() > 0)
            .toList();

        if (alivePlayers.isEmpty()) {
            return;
        }

        for (Enemy enemy : enemies) {
            if (enemy.getLives() <= 0) {
                continue;
            }

            Player target = alivePlayers.get(0);
            enemy.follow(target);

            if (enemy.canShootAt(target) && enemy.canShootNow()) {
                enemyShoot(enemy, target);
            }
        }
    }

    private void enemyShoot(Enemy enemy, Player target) {
        bullets.add(new Bullet(
            enemy.getX() + ENEMY_WIDTH_IN_PIXELS / 2,
            enemy.getY() + ENEMY_HEIGHT_IN_PIXELS / 2,
            enemy.getShootingDirection(target),
            enemy.getId(),
            true
        ));
    }

    public void removeConnection(Connection connection) {
        this.connections.remove(connection);
    }

    /**
     * Stops and disposes the current game instance, so a new one can be created with the same or new players.
     */
    private void disposeGame() {
        players.forEach(Player::dispose);  // remove movement and shooting listeners
        connections.clear();
        server.disposeGame();  // Sets the active game instance in main server to null
    }

    private void removeDeadEnemies() {
        enemies.removeIf(enemy -> enemy.getLives() <= 0);
    }


    /**
     * Game loop. Updates the game state, checks for collisions, and sends updates to clients.
     * The game loop runs until the game is stopped or no players remain.
     */
    @Override
    public void run() {
        boolean isGameRunning = true;

        spawnGarderobeEnemies();

        while (isGameRunning) {
            gameStateHandler.incrementGameTimeIfPlayersPresent();

            updateEnemies();
            bullets.forEach(Bullet::update);
            bullets = collisionHandler.handleCollisions(bullets, players, enemies, inGarderobe);

            enemyDealtDamageHandler.handleEnemyDamage(players, enemies, inGarderobe);
            removeDeadEnemies();

            var gameStateMessage = gameStateHandler.getGameStateMessage(players, bullets, enemies, inGarderobe);
            connections.forEach(connection -> connection.sendUDP(gameStateMessage));

            if (players.stream().anyMatch(x -> x.getLives() == 0)) {
                connections.forEach(connection -> connection.sendTCP(gameStateMessage));
                disposeGame();
                isGameRunning = false;
            }

            if (connections.isEmpty()) {
                Log.info("No players connected, stopping game loop.");
                disposeGame();
                isGameRunning = false;
            }

            try {
                Thread.sleep(Duration.ofMillis(1000 / GAME_TICK_RATE));
            } catch (InterruptedException e) {
                Log.error("Game loop sleep interrupted", e);
            }
        }
    }
}
