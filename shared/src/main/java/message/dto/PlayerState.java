package message.dto;

import lombok.Data;

import static constant.Constants.ROOM_GARDEROBE;

@Data
public class PlayerState {
    private int id;
    private float x;
    private float y;
    private int lives;
    private int roomId;
    private int score;

    public boolean isInGarderobe() {
        return roomId == ROOM_GARDEROBE;
    }
}
