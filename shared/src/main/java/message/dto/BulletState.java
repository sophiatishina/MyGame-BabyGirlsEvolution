package message.dto;

import lombok.Data;

import static constant.Constants.ROOM_GARDEROBE;

@Data
public class BulletState {
    private float x;
    private float y;
    private int roomId;

    public boolean isInGarderobe() {
        return roomId == ROOM_GARDEROBE;
    }
}
