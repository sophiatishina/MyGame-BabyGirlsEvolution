package ee.taltech.examplegame.server.game;

import ee.taltech.examplegame.server.game.object.Bullet;
import ee.taltech.examplegame.server.game.object.Enemy;
import ee.taltech.examplegame.server.game.object.Player;
import lombok.Getter;
import lombok.Setter;
import message.GameStateMessage;
import message.dto.BulletState;
import message.dto.ChatMessageState;
import message.dto.PlayerState;
import message.dto.EnemyState;

import java.util.ArrayList;
import java.util.List;

import static constant.Constants.GAME_TICK_RATE;

@Getter
@Setter
public class GameStateHandler {

    private boolean allPlayersHaveJoined = false;
    private float gameTime = 0;

    public void incrementGameTimeIfPlayersPresent() {
        if (allPlayersHaveJoined) {
            gameTime += 1f / GAME_TICK_RATE;
        }
    }

    public GameStateMessage getGameStateMessage(
        List<Player> players,
        List<Bullet> bullets,
        List<Enemy> enemies,
        List<ChatMessageState> chatMessages
    ) {
        var playerStates = new ArrayList<PlayerState>();
        players.forEach(player -> playerStates.add(player.getState()));

        var bulletStates = new ArrayList<BulletState>();
        bullets.forEach(bullet -> bulletStates.add(bullet.getState()));

        var enemyStates = new ArrayList<EnemyState>();
        enemies.forEach(enemy -> enemyStates.add(enemy.getState()));

        var gameStateMessage = new GameStateMessage();
        gameStateMessage.setPlayerStates(playerStates);
        gameStateMessage.setBulletStates(bulletStates);
        gameStateMessage.setEnemyStates(enemyStates);
        gameStateMessage.setChatMessages(new ArrayList<>(chatMessages));
        gameStateMessage.setGameTime(Math.round(gameTime));
        gameStateMessage.setAllPlayersHaveJoined(allPlayersHaveJoined);
        gameStateMessage.setInGarderobe(players.stream().anyMatch(Player::isInGarderobe));

        return gameStateMessage;
    }
}
