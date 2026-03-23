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
    private final float velocityX;
    private final float velocityY;
    private float x;
    private float y;
    private final int shotById;
    private final boolean shotByEnemy;
    private final boolean inGarderobe;

    public Bullet(float x, float y, Direction direction, int shotById, boolean shotByEnemy, boolean inGarderobe) {
        this.x = x;
        this.y = y;
        this.direction = direction;
        this.velocityX = switch (direction) {
            case LEFT -> -BULLET_SPEED;
            case RIGHT -> BULLET_SPEED;
            default -> 0f;
        };
        this.velocityY = switch (direction) {
            case DOWN -> -BULLET_SPEED;
            case UP -> BULLET_SPEED;
            default -> 0f;
        };
        this.shotById = shotById;
        this.shotByEnemy = shotByEnemy;
        this.inGarderobe = inGarderobe;
    }

    public Bullet(float x, float y, float targetX, float targetY, int shotById, boolean shotByEnemy, boolean inGarderobe) {
        this.x = x;
        this.y = y;
        this.direction = null;

        float dx = targetX - x;
        float dy = targetY - y;
        float length = (float) Math.sqrt(dx * dx + dy * dy);

        if (length == 0f) {
            this.velocityX = 0f;
            this.velocityY = BULLET_SPEED;
        } else {
            this.velocityX = dx / length * BULLET_SPEED;
            this.velocityY = dy / length * BULLET_SPEED;
        }

        this.shotById = shotById;
        this.shotByEnemy = shotByEnemy;
        this.inGarderobe = inGarderobe;
    }

    public void update() {
        x += velocityX;
        y += velocityY;
    }

    public BulletState getState() {
        BulletState bulletState = new BulletState();
        bulletState.setX(x);
        bulletState.setY(y);
        bulletState.setInGarderobe(inGarderobe);
        return bulletState;
    }
}
