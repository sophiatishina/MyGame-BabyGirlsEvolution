package ee.taltech.examplegame.server.game.object;

import message.dto.BossState;

public class Boss extends Enemy {

    public Boss(float x, float y, int lives, int roomId) {
        super(x, y, lives, roomId);
    }

    public BossState getBossState() {
        BossState bossState = new BossState();
        bossState.setId(getId());
        bossState.setX(getX());
        bossState.setY(getY());
        bossState.setLives(getLives());
        bossState.setRoomId(getRoomId());
        return bossState;
    }
}