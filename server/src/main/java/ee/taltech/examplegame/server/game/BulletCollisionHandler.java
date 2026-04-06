package ee.taltech.examplegame.server.game;

import com.esotericsoftware.minlog.Log;
import ee.taltech.examplegame.server.game.object.Bullet;
import ee.taltech.examplegame.server.game.object.Enemy;
import ee.taltech.examplegame.server.game.object.Player;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static constant.Constants.ARENA_LOWER_BOUND_X;
import static constant.Constants.ARENA_LOWER_BOUND_Y;
import static constant.Constants.ARENA_UPPER_BOUND_X;
import static constant.Constants.ARENA_UPPER_BOUND_Y;
import static constant.Constants.ROOM_GARDEROBE;
/**
 * Handles bullet collisions with players and arena boundaries.
 */
public class BulletCollisionHandler {

    /**
     * Checks for collisions between bullets and players, removes bullets that hit players or moved out of bounds.
     *
     * @param bullets The list of bullets in the game.
     * @param players The list of players to check for collisions.
     * @return A list of remaining bullets after handling collisions.
     */
    public List<Bullet> handleCollisions(List<Bullet> bullets, List<Player> players, List<Enemy> enemies) {
        List<Bullet> bulletsToBeRemoved = new ArrayList<>();

        for (Player player : players) {
            Rectangle hitBox = HitBoxBuilder.constructPlayerHitBox(player);
            for (Bullet bullet : bullets) {
                if (bullet.isShotByEnemy()
                    && bullet.getRoomId() == player.getRoomId()
                    && hitBox.contains(bullet.getX(), bullet.getY())) {
                    player.decreaseLives();
                    bulletsToBeRemoved.add(bullet);
                    Log.info("Player with id " + player.getId() + " was hit. " + player.getLives() + " lives left.");
                }
            }
        }

        for (Enemy enemy : enemies) {
            Rectangle hitBox = HitBoxBuilder.constructEnemyHitBox(enemy);
            for (Bullet bullet : bullets) {
                if (!bullet.isShotByEnemy()
                    && bullet.getRoomId() == ROOM_GARDEROBE
                    && hitBox.contains(bullet.getX(), bullet.getY())) {
                    enemy.decreaseLives();
                    bulletsToBeRemoved.add(bullet);
                    Log.info("Enemy with id " + enemy.getId() + " was hit. " + enemy.getLives() + " lives left.");
                }
            }
        }

        bulletsToBeRemoved.addAll(findOutOfBoundsBullets(bullets));
        bullets.removeAll(bulletsToBeRemoved);  // remove bullets that hit a player or move out of bounds
        return bullets;
    }

    /**
     * Finds bullets that are out of the arena bounds.
     *
     * @param bullets All active bullets.
     * @return Bullets that are out of bounds.
     */
    private List<Bullet> findOutOfBoundsBullets(List<Bullet> bullets) {
        List<Bullet> outOfBoundsBullets = new ArrayList<>();
        for (Bullet bullet : bullets) {
            if (bullet.getX() < ARENA_LOWER_BOUND_X ||
                bullet.getX() > ARENA_UPPER_BOUND_X ||
                bullet.getY() < ARENA_LOWER_BOUND_Y ||
                bullet.getY() > ARENA_UPPER_BOUND_Y
            ) {
                outOfBoundsBullets.add(bullet);
            }
        }
        return outOfBoundsBullets;
    }
}
