package ee.taltech.examplegame.server.game.object;

import message.dto.BossState;

import java.awt.Rectangle;

import static constant.Constants.BOSS_HEIGHT_IN_PIXELS;
import static constant.Constants.BOSS_HITBOX_INSET_X;
import static constant.Constants.BOSS_HITBOX_INSET_Y;
import static constant.Constants.BOSS_WIDTH_IN_PIXELS;

public class Boss extends Enemy {

    public Boss(float x, float y, int lives, int roomId) {
        super(x, y, lives, roomId);
    }

    @Override
    public float getCurrentWidth() {
        return BOSS_WIDTH_IN_PIXELS;
    }

    @Override
    public float getCurrentHeight() {
        return BOSS_HEIGHT_IN_PIXELS;
    }

    @Override
    public Rectangle getHitBox() {
        return new Rectangle(
                Math.round(getX() + BOSS_HITBOX_INSET_X),
                Math.round(getY() + BOSS_HITBOX_INSET_Y),
                Math.round(BOSS_WIDTH_IN_PIXELS - 2 * BOSS_HITBOX_INSET_X),
                Math.round(BOSS_HEIGHT_IN_PIXELS - 2 * BOSS_HITBOX_INSET_Y));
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
