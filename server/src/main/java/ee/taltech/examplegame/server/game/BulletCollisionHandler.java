package ee.taltech.examplegame.server.game;

import com.esotericsoftware.minlog.Log;
import ee.taltech.examplegame.server.game.object.Bullet;
import ee.taltech.examplegame.server.game.object.CollisionTarget;
import ee.taltech.examplegame.server.game.object.Enemy;
import ee.taltech.examplegame.server.game.object.Player;
import ee.taltech.examplegame.server.game.object.MoneyDrop;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static constant.Constants.ARENA_LOWER_BOUND_X;
import static constant.Constants.ARENA_LOWER_BOUND_Y;
import static constant.Constants.ARENA_UPPER_BOUND_X;
import static constant.Constants.ARENA_UPPER_BOUND_Y;
import static constant.Constants.SCORE_PER_BOT_KILL;

/**
 * Handles bullet collisions with players and arena boundaries.
 */
public class BulletCollisionHandler {

    /**
     * Checks for collisions between bullets and players, removes bullets that hit
     * players or moved out of bounds.
     *
     * @param bullets The list of bullets in the game.
     * @param players The list of players to check for collisions.
     * @return A list of remaining bullets after handling collisions.
     */
    public List<Bullet> handleCollisions(List<Bullet> bullets, List<Player> players, List<Enemy> enemies, Enemy boss,
            List<MoneyDrop> moneyDrops) {
        List<CollisionTarget> targets = new ArrayList<>();
        targets.addAll(players);
        targets.addAll(enemies);
        if (boss != null && boss.getLives() > 0) {
            targets.add(boss);
        }
        List<Bullet> bulletsToBeRemoved = new ArrayList<>();

        for (CollisionTarget target : targets) {
            Rectangle hitBox = target.getHitBox();
            for (Bullet bullet : bullets) {
                if (target.acceptsBulletFrom(bullet)
                        && bullet.getRoomId() == target.getRoomId()
                        && hitBox.contains(bullet.getX(), bullet.getY())) {
                    int targetLivesBeforeHit = target.getLives();
                    for (int i = 0; i < bullet.getDamage(); i++) {
                        if (target.getLives() <= 0) {
                            break;
                        }

                        target.decreaseLives();
                    }
                    bulletsToBeRemoved.add(bullet);
                    if (target instanceof Enemy enemy && targetLivesBeforeHit > 0 && target.getLives() <= 0) {
                        awardScoreToShooter(players, bullet.getShotById());
                        moneyDrops.add(new MoneyDrop(
                                enemy.getX(),
                                enemy.getY(),
                                enemy.getRoomId()

                        ));
                        Log.info("MONEY DROP CREATED at x="
                                + enemy.getX()
                                + " y=" + enemy.getY()
                                + " room=" + enemy.getRoomId()
                                + " total=" + moneyDrops.size());

                    }
                    Log.info("Target with id " + target.getId() + " was hit. " + target.getLives() + " lives left.");
                }
            }
        }

        bulletsToBeRemoved.addAll(findOutOfBoundsBullets(bullets));
        bullets.removeAll(bulletsToBeRemoved); // remove bullets that hit a player or move out of bounds
        return bullets;
    }

    private void awardScoreToShooter(List<Player> players, int shooterId) {
        players.stream()
                .filter(player -> player.getId() == shooterId)
                .findFirst()
                .ifPresent(player -> player.addScore(SCORE_PER_BOT_KILL));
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
                    bullet.getY() > ARENA_UPPER_BOUND_Y) {
                outOfBoundsBullets.add(bullet);
            }
        }
        return outOfBoundsBullets;
    }
}
