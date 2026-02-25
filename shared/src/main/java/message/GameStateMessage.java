package message;

import lombok.Data;
import message.dto.PlayerState;

import java.util.List;

@Data
public class GameStateMessage {
    private List<PlayerState> playerStates;
    // TODO 11.1: Lisa gameTime saadetava sõnumi klassi.
    private int gameTime;
    private boolean allPlayersHaveJoined;
}
