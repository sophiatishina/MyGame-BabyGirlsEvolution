package message;

public class GameJoinMessage {

    private boolean botsOnly;

    public GameJoinMessage() {
    }

    public GameJoinMessage(boolean botsOnly) {
        this.botsOnly = botsOnly;
    }

    public boolean isBotsOnly() {
        return botsOnly;
    }

    public void setBotsOnly(boolean botsOnly) {
        this.botsOnly = botsOnly;
    }
}