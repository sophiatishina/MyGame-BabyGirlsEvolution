package ee.taltech.examplegame.server.game.object;

import lombok.Getter;
import lombok.Setter;
import message.dto.BulletState;
import message.dto.Direction;

import static constant.Constants.BULLET_SPEED;

@Getter
@Setter
public class Bullet {
    private final Direction direction;
    private float x;
    private float y;
    private final int shotById;
    private final boolean shotByEnemy;
    private final boolean inGarderobe;

    public Bullet(float x, float y, Direction direction, int shotById, boolean shotByEnemy, boolean inGarderobe) {
        this.x = x;
        this.y = y;
        this.direction = direction;
        this.shotById = shotById;
        this.shotByEnemy = shotByEnemy;
        this.inGarderobe = inGarderobe;
    }

    public void update() {
        switch (direction) {
            case UP -> y += BULLET_SPEED;
            case DOWN -> y -= BULLET_SPEED;
            case LEFT -> x -= BULLET_SPEED;
            case RIGHT -> x += BULLET_SPEED;
        }
    }

    public BulletState getState() {
        BulletState bulletState = new BulletState();
        bulletState.setX(x);
        bulletState.setY(y);
        bulletState.setDirection(direction);
        bulletState.setInGarderobe(inGarderobe);
        return bulletState;
    }
}
