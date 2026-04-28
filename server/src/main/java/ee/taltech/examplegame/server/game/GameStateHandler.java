package ee.taltech.examplegame.server.game;

import ee.taltech.examplegame.server.game.object.Bullet;
import ee.taltech.examplegame.server.game.object.Enemy;
import ee.taltech.examplegame.server.game.object.Player;
import ee.taltech.examplegame.server.game.object.Stateful;
import ee.taltech.examplegame.server.game.object.Boss;
import message.dto.BossState;
import lombok.Getter;
import lombok.Setter;
import message.GameStateMessage;
import message.dto.ChatMessageState;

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
            Boss boss,
            List<ChatMessageState> chatMessages) {
        var playerStates = collectStates(players);

        var bulletStates = collectStates(bullets);

        var enemyStates = collectStates(enemies);

        var gameStateMessage = new GameStateMessage();
        gameStateMessage.setPlayerStates(playerStates);
        gameStateMessage.setBulletStates(bulletStates);
        gameStateMessage.setEnemyStates(enemyStates);
        if (boss != null) {
            gameStateMessage.setBossState(boss.getBossState());
        }
        gameStateMessage.setChatMessages(new ArrayList<>(chatMessages));
        gameStateMessage.setGameTime(Math.round(gameTime));
        gameStateMessage.setAllPlayersHaveJoined(allPlayersHaveJoined);
        gameStateMessage.setInGarderobe(players.stream().anyMatch(Player::isInGarderobe));

        return gameStateMessage;
    }

    private <T> List<T> collectStates(List<? extends Stateful<T>> entities) {
        return entities.stream().map(Stateful::getState)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }
}
