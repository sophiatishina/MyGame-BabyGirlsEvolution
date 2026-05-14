package message;

import lombok.Data;
import message.dto.BulletState;
import message.dto.ChatMessageState;
import message.dto.EnemyState;
import message.dto.PlayerState;
import message.dto.BossState;
import message.dto.MoneyDropState;

import java.util.List;

@Data
public class GameStateMessage {
    private List<PlayerState> playerStates;
    private List<BulletState> bulletStates;
    private List<EnemyState> enemyStates;
    private List<ChatMessageState> chatMessages;
    private boolean inGarderobe;
    private int gameTime;
    private boolean allPlayersHaveJoined;
    private BossState bossState;
    private List<MoneyDropState> moneyDropStates;

}
