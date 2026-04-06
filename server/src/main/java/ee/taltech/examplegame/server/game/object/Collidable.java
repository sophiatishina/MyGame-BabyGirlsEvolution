package ee.taltech.examplegame.server.game.object;

import java.awt.Rectangle;

public interface Collidable {
    Rectangle getHitBox();
    float getX();
    float getY();
    int getRoomId();
}
