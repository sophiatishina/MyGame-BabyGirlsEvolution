package ee.taltech.examplegame.server.game.object;

import lombok.Getter;
import message.dto.MoneyDropState;

@Getter
public class MoneyDrop implements Stateful<MoneyDropState> {

    private static int idCounter = 1;

    private final int id;
    private float x;
    private float y;
    private final int roomId;

    private final float groundY;
    private float velocityY = 220f;
    private float velocityX;

    public MoneyDrop(float x, float y, int roomId) {
        this.id = idCounter++;
        this.x = x;
        this.y = y;
        this.groundY = y;
        this.roomId = roomId;
        this.velocityX = (float) (Math.random() * 160f - 80f);
    }

    public void update(float delta) {
        velocityY -= 500f * delta;

        x += velocityX * delta;
        y += velocityY * delta;

        if (y <= groundY) {
            y = groundY;
            velocityY = 0f;
            velocityX *= 0.92f;
        }
    }

    @Override
    public MoneyDropState getState() {
        MoneyDropState state = new MoneyDropState();
        state.setId(id);
        state.setX(x);
        state.setY(y);
        state.setRoomId(roomId);
        return state;
    }
}
