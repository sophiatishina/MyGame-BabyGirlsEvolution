package ee.taltech.examplegame.server.game.object;

public interface CollisionTarget extends Collidable {
    void decreaseLives();
    int getId();
    int getLives();
    boolean acceptsBulletFrom(Bullet bullet);
}
