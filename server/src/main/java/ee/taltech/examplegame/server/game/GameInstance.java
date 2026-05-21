package ee.taltech.examplegame.server.game;

import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.minlog.Log;
import ee.taltech.examplegame.server.game.object.Bullet;
import ee.taltech.examplegame.server.game.object.Enemy;
import ee.taltech.examplegame.server.game.object.Player;
import ee.taltech.examplegame.server.listener.ServerListener;
import lombok.Getter;
import ee.taltech.examplegame.server.game.object.Boss;
import ee.taltech.examplegame.server.game.object.MoneyDrop;
import java.awt.Rectangle;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static constant.Constants.*;

/**
 * Represents the game logic and server-side management of the game instance.
 * Handles player connections, game state updates, bullet collisions, and
 * communication with clients.
 * <p>
 * This class extends {@link Thread} because the game loop needs to run
 * continuously
 * in the background, independent of other server operations. By running in a
 * separate thread,
 * it ensures that the game state updates at a fixed tick rate without blocking
 * other processes in the main server.
 */
public class GameInstance extends Thread {
    private static final float[] GARDEROBE_ENEMY_SPAWN_POINT = new float[] { 500f, 100f };
    private static final float[][] MAIN_HALL_ENEMY_SPAWN_POINTS = new float[][] {
            { 860f, 600f },
            { 1180f, 760f },
            { 1480f, 640f }
    };
    private static final int[] SHOP_ITEM_PRICES = new int[] {
            SHOP_VODKA_PRICE,
            SHOP_KNIFE_PRICE,
            SHOP_GUN_PRICE,
            SHOP_VITAMINS_PRICE
    };

    private final ServerListener server;
    private final boolean botsOnly;
    private final GameStateHandler gameStateHandler = new GameStateHandler();
    private final BulletCollisionHandler collisionHandler = new BulletCollisionHandler();
    private final EnemyDealtDamageHandler enemyDealtDamageHandler = new EnemyDealtDamageHandler();
    private final BotChatService botChatService = new BotChatService();

    private final Set<Connection> connections = new HashSet<>(); // Avoid a connection (player) joining the game twice
    private final Map<Integer, Boolean> pausedConnections = new HashMap<>();
    private final List<Player> players = new ArrayList<>();
    private final List<Long> pendingEnemyRespawns = new ArrayList<>();
    private List<Bullet> bullets = new ArrayList<>();
    @Getter
    private final List<Enemy> enemies = new ArrayList<>();
    @Getter
    private Boss boss;
    @Getter
    private final List<MoneyDrop> moneyDrops = new ArrayList<>();
    private int nextMainHallSpawnIndex = 0;

    /**
     * Initializes the game instance.
     *
     * @param server          Reference to ServerListener to call dispose() when the
     *                        game is finished or all players leave.
     * @param firstConnection Connection of the first player.
     */
    public GameInstance(ServerListener server, Connection firstConnection, boolean botsOnly) {
        this.botsOnly = botsOnly;
        this.server = server;
        Player newPlayer = new Player(firstConnection, this);
        players.add(newPlayer);
        connections.add(firstConnection);
        gameStateHandler.setAllPlayersHaveJoined(true);
    }

    public void addBullet(Bullet bullet) {
        this.bullets.add(bullet);
    }

    /**
     * Adds a new connection and player to the game.
     * If the required number of players is reached, the game is ready to start.
     *
     * @param connection Connection to the client side of the player.
     */
    public void addConnection(Connection connection) {
        if (connections.contains(connection)) {
            Log.info("Cannot add connection: This connection is already part of the game.");
            return;
        }

        // Add new player and connection
        Player newPlayer = new Player(connection, this);
        players.add(newPlayer);
        connections.add(connection);
    }

    public void setConnectionPaused(Connection connection, boolean paused) {
        if (!connections.contains(connection)) {
            return;
        }

        if (paused) {
            pausedConnections.put(connection.getID(), true);
        } else {
            pausedConnections.remove(connection.getID());
        }
    }

    private void spawnInitialMainHallEnemies() {
        for (int i = 0; i < ENEMY_COUNT_IN_MAIN_HALL; i++) {
            spawnMainHallEnemy();
        }
    }

    private void spawnBoss() {
        if (boss != null) {
            return;
        }
        boss = new Boss(
                ARENA_UPPER_BOUND_X / 2f,
                ARENA_UPPER_BOUND_Y / 2f,
                BOSS_LIVES_COUNT,
                ROOM_MAIN_HALL);
    }

    public void spawnBossIfPlayerInMainHall(Connection connection) {
        boolean playerIsInMainHall = players.stream()
                .anyMatch(player -> player.getConnection().equals(connection)
                        && player.getRoomId() == ROOM_MAIN_HALL
                        && player.getLives() > 0);

        if (!playerIsInMainHall) {
            return;
        }

        spawnBoss();
    }

    public void handleUseGun(Connection connection) {
        players.stream()
                .filter(player -> player.getConnection().equals(connection))
                .findFirst()
                .ifPresent(player -> player.heal(10));
    }

    private void spawnInitialGarderobeEnemies() {
        for (int i = 0; i < ENEMY_COUNT_IN_GARDEROBE; i++) {
            enemies.add(new Enemy(
                    GARDEROBE_ENEMY_SPAWN_POINT[0],
                    GARDEROBE_ENEMY_SPAWN_POINT[1],
                    ENEMY_LIVES_COUNT,
                    ROOM_GARDEROBE));
        }
    }

    private void spawnMainHallEnemy() {
        float[] spawnPoint = MAIN_HALL_ENEMY_SPAWN_POINTS[nextMainHallSpawnIndex % MAIN_HALL_ENEMY_SPAWN_POINTS.length];
        nextMainHallSpawnIndex++;

        Enemy enemy = new Enemy(spawnPoint[0], spawnPoint[1], ENEMY_LIVES_COUNT, ROOM_MAIN_HALL);
        float[] safeSpawnPoint = enemy.findSafeSpawnPosition(spawnPoint[0], spawnPoint[1]);
        enemy.setX(safeSpawnPoint[0]);
        enemy.setY(safeSpawnPoint[1]);
        enemies.add(enemy);
    }

    private void updateEnemies() {
        for (Enemy enemy : enemies) {
            if (enemy.getLives() <= 0) {
                enemy.markDead();
                continue;
            }

            List<Player> alivePlayersInRoom = players.stream()
                    .filter(player -> player.getLives() > 0 && player.getRoomId() == enemy.getRoomId())
                    .toList();

            if (alivePlayersInRoom.isEmpty()) {
                enemy.waitForTarget();
                continue;
            }

            Player target = alivePlayersInRoom.getFirst();
            enemy.follow(target);
            botChatService.maybeSendTaunt(target, enemy);

            if (enemy.canShootAt(target) && enemy.canShootNow()) {
                enemyShoot(enemy, target);
            }
        }
    }

    private void updateBoss() {
        if (boss == null || boss.getLives() <= 0) {
            return;
        }
        List<Player> alivePlayersInHall = players.stream()
                .filter(player -> player.getLives() > 0 && player.getRoomId() == ROOM_MAIN_HALL)
                .toList();
        if (alivePlayersInHall.isEmpty()) {
            return;
        }
        Player target = alivePlayersInHall.getFirst();
        boss.follow(target);
        if (boss.canShootAt(target) && boss.canShootNow()) {
            enemyShoot(boss, target);
        }
    }

    private void enemyShoot(Enemy enemy, Player target) {
        float enemyCenterX = enemy.getX() + enemy.getCurrentWidth() * 0.5f;
        float enemyCenterY = enemy.getY() + enemy.getCurrentHeight() * 0.5f;
        float targetCenterX = target.getX() + target.getCurrentWidth() * 0.5f;
        float targetCenterY = target.getY() + target.getCurrentHeight() * 0.5f;

        bullets.add(new Bullet(
                enemyCenterX,
                enemyCenterY,
                targetCenterX,
                targetCenterY,
                enemy.getId(),
                true,
                enemy.getRoomId(),
                1));
    }

    public void removeConnection(Connection connection) {
        this.connections.remove(connection);
        pausedConnections.remove(connection.getID());
        this.players.removeIf(player -> player.getConnection().equals(connection));
    }

    public void handlePlayerChat(Connection connection, String text) {
        players.stream()
                .filter(player -> player.getConnection().equals(connection))
                .findFirst()
                .ifPresent(player -> botChatService.addPlayerMessage(player, text, enemies));
    }

    public void handlePurchase(Connection connection, int itemIndex) {
        players.stream()
                .filter(player -> player.getConnection().equals(connection))
                .findFirst()
                .ifPresent(player -> {
                    int price = getShopItemPrice(itemIndex);
                    boolean accepted = price >= 0 && player.spendMoney(price);

                    var result = new message.PurchaseResultMessage();
                    result.setItemIndex(itemIndex);
                    result.setAccepted(accepted);
                    result.setMoney(player.getMoney());
                    connection.sendTCP(result);
                });
    }

    public void handleUseVodka(Connection connection) {
        System.out.println("HANDLE USE VODKA CALLED");

        players.stream()
                .filter(player -> player.getConnection().equals(connection))
                .findFirst()
                .ifPresent(Player::activateVodkaBoost);
    }

    private int getShopItemPrice(int itemIndex) {
        if (itemIndex < 0 || itemIndex >= SHOP_ITEM_PRICES.length) {
            return -1;
        }
        return SHOP_ITEM_PRICES[itemIndex];
    }

    private boolean isPaused() {
        return !pausedConnections.isEmpty();
    }

    /**
     * Stops and disposes the current game instance, so a new one can be created
     * with the same or new players.
     */
    private void disposeGame() {
        players.forEach(Player::dispose); // remove movement and shooting listeners
        connections.clear();
        botChatService.dispose(); // Sets the active game instance in main server to null
    }

    private void removeDeadEnemies() {
        long now = System.currentTimeMillis();
        List<Enemy> deadEnemies = enemies.stream()
                .filter(enemy -> enemy.getLives() <= 0)
                .toList();

        deadEnemies.stream()
                .filter(enemy -> enemy.getRoomId() == ROOM_MAIN_HALL)
                .forEach(enemy -> pendingEnemyRespawns.add(now + ENEMY_RESPAWN_TIMEOUT_IN_MILLIS));

        enemies.removeIf(enemy -> enemy.getLives() <= 0);
    }

    private void respawnMainHallEnemies() {
        long now = System.currentTimeMillis();
        long activeMainHallEnemies = enemies.stream()
                .filter(enemy -> enemy.getLives() > 0)
                .filter(enemy -> enemy.getRoomId() == ROOM_MAIN_HALL)
                .count();

        pendingEnemyRespawns.sort(Comparator.naturalOrder());
        while (!pendingEnemyRespawns.isEmpty()
                && pendingEnemyRespawns.getFirst() <= now
                && activeMainHallEnemies < ENEMY_COUNT_IN_MAIN_HALL) {
            pendingEnemyRespawns.removeFirst();
            spawnMainHallEnemy();
            activeMainHallEnemies++;
        }
    }

    public boolean isBotsOnly() {
        return botsOnly;
    }

    public int getPlayerCount() {
        return players.size();
    }

    private void handleMoneyPickup() {
        for (Player player : players) {
            if (player.getLives() <= 0) {
                continue;
            }

            Rectangle playerHitBox = player.getHitBox();

            moneyDrops.removeIf(moneyDrop -> {
                if (moneyDrop.getRoomId() != player.getRoomId()) {
                    return false;
                }

                Rectangle moneyHitBox = new Rectangle(
                        Math.round(moneyDrop.getX()),
                        Math.round(moneyDrop.getY()),
                        64,
                        64);

                if (playerHitBox.intersects(moneyHitBox)) {
                    player.addMoney(1);
                    return true;
                }

                return false;
            });
        }
    }

    /**
     * Game loop. Updates the game state, checks for collisions, and sends updates
     * to clients.
     * The game loop runs until the game is stopped or no players remain.
     */
    @Override
    public void run() {
        boolean isGameRunning = true;

        spawnInitialGarderobeEnemies();
        spawnInitialMainHallEnemies();

        while (isGameRunning) {
            if (!isPaused()) {
                gameStateHandler.incrementGameTimeIfPlayersPresent();
                players.forEach(Player::updatePhysics);

                updateEnemies();
                updateBoss();
                bullets.forEach(Bullet::update);
                bullets = collisionHandler.handleCollisions(bullets, players, enemies, boss, moneyDrops);
                moneyDrops.forEach(drop -> drop.update(1f / GAME_TICK_RATE));
                handleMoneyPickup();
                enemyDealtDamageHandler.handleEnemyDamage(players, enemies, boss);
                removeDeadEnemies();
                respawnMainHallEnemies();
            }

            var gameStateMessage = gameStateHandler.getGameStateMessage(players, bullets, enemies,
                    boss, moneyDrops, botChatService.snapshot());
            connections.forEach(connection -> connection.sendUDP(gameStateMessage));

            if (players.stream().allMatch(x -> x.getLives() <= 0)) {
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
