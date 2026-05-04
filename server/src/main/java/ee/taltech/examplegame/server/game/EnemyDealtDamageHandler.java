package ee.taltech.examplegame.server.game;

import com.esotericsoftware.minlog.Log;
import ee.taltech.examplegame.server.game.object.Enemy;
import ee.taltech.examplegame.server.game.object.Player;

import java.util.List;

/**
 * Handles damage dealt by the enemies.
 */
public class EnemyDealtDamageHandler {

    /**
     * Checks if a player and an enemy are colliding. If so then decreases players
     * hp.
     *
     * @param players The list of players in the game.
     * @param enemies The list of enemies in the game.
     */
    public void handleEnemyDamage(List<Player> players, List<Enemy> enemies, Enemy boss) {
        for (Enemy enemy : enemies) {
            for (Player player : players) {
                if (player.getRoomId() != enemy.getRoomId()) {
                    continue;
                }
                if (player.getHitBox().intersects(enemy.getHitBox())) {
                    player.decreaseLives();
                    Log.info("Player was hit. " + player.getLives() + " lives left.");
                }

            }
        }
        if (boss != null && boss.getLives() > 0) {
            for (Player player : players) {
                if (player.getRoomId() != boss.getRoomId()) {
                    continue;
                }
                if (player.getHitBox().intersects(boss.getHitBox())) {
                    player.decreaseLives();
                    Log.info("Player was hit by boss. " + player.getLives() + " lives left.");
                }
            }
        }
    }
}
