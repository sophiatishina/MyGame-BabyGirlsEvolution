package ee.taltech.examplegame.server.game.object;

import com.esotericsoftware.kryonet.Connection;
import ee.taltech.examplegame.server.game.GameInstance;
import ee.taltech.examplegame.server.game.HitBoxBuilder;
import ee.taltech.examplegame.server.game.HitBoxProfile;
import ee.taltech.examplegame.server.listener.PlayerMovementListener;
import ee.taltech.examplegame.server.listener.PlayerShootingListener;
import lombok.Getter;
import lombok.Setter;
import message.dto.Direction;
import message.dto.PlayerState;

import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

import javax.imageio.ImageIO;

import static constant.Constants.*;

@Getter
@Setter
public class Player extends Character {
    private static final float MAP_SOURCE_WIDTH = 3840f;
    private static final float MAP_SOURCE_HEIGHT = 2160f;
    private static final float MAIN_HALL_SCALE = 0.42f;
    private static final float MAIN_HALL_COLLISION_INSET_X = 18f;
    private static final float MAIN_HALL_COLLISION_INSET_Y = 12f;

    // STREET COLLISIONS
    private static final List<Shape> STREET_SOLID_OBJECTS = List.of(
            createScaledRectangle(0, 0, 3840, 750),
            createScaledRectangle(0, 900, 1200, 1260),
            createScaledRectangle(3000, 1350, 520, 650)
    );

    // GARDEROBE COLLISIONS
    private static final List<Shape> GARDEROBE_SOLID_OBJECTS = List.of(
            // top wall
            createScaledRectangle(0, 0, 3840, 500),
            // left wall
            createScaledRectangle(0, 150, 120, 2010),
            // right wall below the club door opening
            createScaledRectangle(3750, 0, 120, 1210),
            // bottom-left cabinet/machine
            createScaledRectangle(120, 1740, 240, 240),
            // central table
            createScaledRectangle(1000, 900, 1300, 100)
    );
    private static final MainHallCollisionMask MAIN_HALL_COLLISION_MASK = MainHallCollisionMask.load(
            "assets/sprites/MainHall.jpg",
            "assets/sprites/MainHallCollision.png"
    );

    // DOORS
    private static final Rectangle ENTRANCE_TRIGGER = createScaledRectangle(2500, 600, 220, 200);
    private static final Rectangle EXIT_TRIGGER = createScaledRectangle(0, 1800, 500, 400);
    private static final Rectangle MAIN_HALL_TRIGGER = createScaledRectangle(3030, 220, 520, 760);

    private static final long TELEPORT_COOLDOWN_MS = 750L;
    private static final float TELEPORT_SEARCH_STEP = 40f;
    private static final int TELEPORT_SEARCH_RADIUS = 8;

    private final Connection connection;
    private final PlayerMovementListener movementListener = new PlayerMovementListener(this);
    private final PlayerShootingListener shootingListener = new PlayerShootingListener(this);

    private final GameInstance game;
    private int roomId = ROOM_STREET;

    private long lastTeleportTime = 0L;

    public Player(Connection connection, GameInstance game) {
        super(connection.getID(), 1100f, 250f, PLAYER_LIVES_COUNT);
        this.connection = connection;
        this.game = game;
        this.connection.addListener(movementListener);
        this.connection.addListener(shootingListener);
    }

    public void move(Direction direction) {
        if (direction == null || getLives() <= 0) return;

        float nextX = getX();
        float nextY = getY();
        float oldX = nextX;
        float oldY = nextY;

        switch (direction) {
            case UP -> nextY += PLAYER_SPEED;
            case DOWN -> nextY -= PLAYER_SPEED;
            case LEFT -> nextX -= PLAYER_SPEED;
            case RIGHT -> nextX += PLAYER_SPEED;
        }

        nextX = Math.max(ARENA_LOWER_BOUND_X, Math.min(nextX, ARENA_UPPER_BOUND_X - getCurrentWidth()));
        nextY = Math.max(ARENA_LOWER_BOUND_Y, Math.min(nextY, ARENA_UPPER_BOUND_Y - getCurrentHeight()));

        // ENTER GARDEROBE
        if (roomId == ROOM_STREET && entersEntrance(nextX, nextY)) {
            teleportToGarderobe();
            return;
        }

        if (roomId == ROOM_GARDEROBE && entersMainHall(nextX, nextY)) {
            teleportToMainHall();
            return;
        }

        // EXIT BACK TO STREET
        if (roomId == ROOM_GARDEROBE && entersExit(nextX, nextY)) {
            teleportToStreet();
            return;
        }

        // COLLISION CHECK
        if (collidesWithSolidObject(nextX, nextY) || collidesWithEnemy(nextX, nextY)) {
            nextX = oldX;
            nextY = oldY;
        }

        setX(nextX);
        setY(nextY);
    }

    private boolean collidesWithSolidObject(float nextX, float nextY) {
        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight())
        );

        if (roomId == ROOM_MAIN_HALL) {
            return MAIN_HALL_COLLISION_MASK.intersects(createMainHallCollisionHitBox(nextX, nextY));
        }

        List<Shape> solids = roomId == ROOM_GARDEROBE ? GARDEROBE_SOLID_OBJECTS : STREET_SOLID_OBJECTS;

        return solids.stream().anyMatch(solid -> intersects(playerHitBox, solid));
    }

    private boolean collidesWithEnemy(float nextX, float nextY) {
        Rectangle playerHitBox = HitBoxBuilder.constructHitBox(nextX, nextY, getCurrentWidth(), getCurrentHeight(), HitBoxProfile.PLAYER);

        return game.getEnemies().stream()
            .filter(enemy -> enemy.getLives() > 0)
            .filter(enemy -> enemy.getRoomId() == roomId)
            .map(Enemy::getHitBox)
            .anyMatch(playerHitBox::intersects);
    }

    private boolean entersEntrance(float nextX, float nextY) {
        if (System.currentTimeMillis() - lastTeleportTime < TELEPORT_COOLDOWN_MS) return false;

        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight())
        );

        return playerHitBox.intersects(ENTRANCE_TRIGGER);
    }

    private boolean entersExit(float nextX, float nextY) {
        if (System.currentTimeMillis() - lastTeleportTime < TELEPORT_COOLDOWN_MS) return false;

        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight())
        );

        return playerHitBox.intersects(EXIT_TRIGGER);
    }

    private boolean entersMainHall(float nextX, float nextY) {
        if (System.currentTimeMillis() - lastTeleportTime < TELEPORT_COOLDOWN_MS) return false;

        Rectangle playerHitBox = new Rectangle(
                Math.round(nextX),
                Math.round(nextY),
                Math.round(getCurrentWidth()),
                Math.round(getCurrentHeight())
        );

        return playerHitBox.intersects(MAIN_HALL_TRIGGER);
    }

    private void teleportToGarderobe() {
        lastTeleportTime = System.currentTimeMillis();
        roomId = ROOM_GARDEROBE;

        float[] safePosition = findSafeTeleportPosition(500f, 100f);
        setX(safePosition[0]);
        setY(safePosition[1]);

        System.out.println("Entered Garderobe");
    }

    private void teleportToStreet() {
        lastTeleportTime = System.currentTimeMillis();
        roomId = ROOM_STREET;

        float[] safePosition = findSafeTeleportPosition(1100f, 250f);
        setX(safePosition[0]);
        setY(safePosition[1]);

        System.out.println("Returned to Street");
    }

    private void teleportToMainHall() {
        lastTeleportTime = System.currentTimeMillis();
        roomId = ROOM_MAIN_HALL;

        float[] safePosition = findSafeTeleportPosition(50f, 800f);
        setX(safePosition[0]);
        setY(safePosition[1]);

        System.out.println("Entered Main Hall");
    }

    private float[] findSafeTeleportPosition(float preferredX, float preferredY) {
        float clampedPreferredX = Math.max(ARENA_LOWER_BOUND_X, Math.min(preferredX, ARENA_UPPER_BOUND_X - getCurrentWidth()));
        float clampedPreferredY = Math.max(ARENA_LOWER_BOUND_Y, Math.min(preferredY, ARENA_UPPER_BOUND_Y - getCurrentHeight()));

        if (isSafePosition(clampedPreferredX, clampedPreferredY)) {
            return new float[]{clampedPreferredX, clampedPreferredY};
        }

        for (int radius = 1; radius <= TELEPORT_SEARCH_RADIUS; radius++) {
            for (int offsetX = -radius; offsetX <= radius; offsetX++) {
                for (int offsetY = -radius; offsetY <= radius; offsetY++) {
                    float candidateX = clampedPreferredX + offsetX * TELEPORT_SEARCH_STEP;
                    float candidateY = clampedPreferredY + offsetY * TELEPORT_SEARCH_STEP;

                    candidateX = Math.max(ARENA_LOWER_BOUND_X, Math.min(candidateX, ARENA_UPPER_BOUND_X - getCurrentWidth()));
                    candidateY = Math.max(ARENA_LOWER_BOUND_Y, Math.min(candidateY, ARENA_UPPER_BOUND_Y - getCurrentHeight()));

                    if (isSafePosition(candidateX, candidateY)) {
                        return new float[]{candidateX, candidateY};
                    }
                }
            }
        }

        return new float[]{clampedPreferredX, clampedPreferredY};
    }

    private boolean isSafePosition(float nextX, float nextY) {
        return !collidesWithSolidObject(nextX, nextY) && !collidesWithEnemy(nextX, nextY);
    }

    private Rectangle createMainHallCollisionHitBox(float nextX, float nextY) {
        int insetX = Math.round(MAIN_HALL_COLLISION_INSET_X);
        int insetY = Math.round(MAIN_HALL_COLLISION_INSET_Y);
        int width = Math.max(1, Math.round(getCurrentWidth()) - insetX * 2);
        int height = Math.max(1, Math.round(getCurrentHeight()) - insetY * 2);

        return new Rectangle(
                Math.round(nextX) + insetX,
                Math.round(nextY) + insetY,
                width,
                height
        );
    }

    private static Rectangle createScaledRectangle(float x, float y, float w, float h) {
        float scaleX = ARENA_UPPER_BOUND_X / MAP_SOURCE_WIDTH;
        float scaleY = ARENA_UPPER_BOUND_Y / MAP_SOURCE_HEIGHT;
        float convertedY = MAP_SOURCE_HEIGHT - y - h;

        return new Rectangle(
                Math.round(x * scaleX),
                Math.round(convertedY * scaleY),
                Math.round(w * scaleX),
                Math.round(h * scaleY)
        );
    }

    private static boolean intersects(Rectangle hitBox, Shape solid) {
        Area intersectionArea = new Area(hitBox);
        intersectionArea.intersect(new Area(solid));
        return !intersectionArea.isEmpty();
    }

    private static final class MainHallCollisionMask {
        private static final int COLOR_DELTA_RED_MIN = 35;
        private static final int COLOR_DELTA_GREEN_MIN = 25;
        private static final int COLOR_DELTA_BLUE_MAX = 40;
        private static final int COLOR_SCORE_MIN = 95;
        private static final int EDGE_SHRINK_RADIUS = 36;

        private final int width;
        private final int height;
        private final boolean[] solidPixels;

        private MainHallCollisionMask(int width, int height, boolean[] solidPixels) {
            this.width = width;
            this.height = height;
            this.solidPixels = solidPixels;
        }

        private static MainHallCollisionMask load(String baseMapPath, String overlayPath) {
            try {
                BufferedImage baseMap = ImageIO.read(new File(baseMapPath));
                BufferedImage overlay = ImageIO.read(new File(overlayPath));

                if (baseMap == null || overlay == null) {
                    throw new IOException("Failed to read main hall collision images");
                }
                if (baseMap.getWidth() != overlay.getWidth() || baseMap.getHeight() != overlay.getHeight()) {
                    throw new IllegalStateException("Main hall collision overlay size does not match base map");
                }

                int width = overlay.getWidth();
                int height = overlay.getHeight();
                boolean[] solidPixels = new boolean[width * height];

                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int baseRgb = baseMap.getRGB(x, y);
                        int overlayRgb = overlay.getRGB(x, y);

                        int baseRed = (baseRgb >> 16) & 0xFF;
                        int baseGreen = (baseRgb >> 8) & 0xFF;
                        int baseBlue = baseRgb & 0xFF;
                        int overlayRed = (overlayRgb >> 16) & 0xFF;
                        int overlayGreen = (overlayRgb >> 8) & 0xFF;
                        int overlayBlue = overlayRgb & 0xFF;

                        int deltaRed = overlayRed - baseRed;
                        int deltaGreen = overlayGreen - baseGreen;
                        int deltaBlue = overlayBlue - baseBlue;
                        int colorScore = deltaRed + deltaGreen - Math.max(deltaBlue, 0);

                        if (deltaRed >= COLOR_DELTA_RED_MIN
                                && deltaGreen >= COLOR_DELTA_GREEN_MIN
                                && deltaBlue <= COLOR_DELTA_BLUE_MAX
                                && colorScore >= COLOR_SCORE_MIN) {
                            solidPixels[y * width + x] = true;
                        }
                    }
                }

                solidPixels = erode(solidPixels, width, height, EDGE_SHRINK_RADIUS);

                return new MainHallCollisionMask(width, height, solidPixels);
            } catch (IOException e) {
                throw new UncheckedIOException("Failed to load main hall collision overlay", e);
            }
        }

        private boolean intersects(Rectangle hitBox) {
            float scaleX = ARENA_UPPER_BOUND_X / MAP_SOURCE_WIDTH;
            float scaleY = ARENA_UPPER_BOUND_Y / MAP_SOURCE_HEIGHT;

            int sourceMinX = clamp(Math.round(hitBox.x / scaleX), 0, width - 1);
            int sourceMaxX = clamp(Math.round((hitBox.x + hitBox.width) / scaleX), 0, width - 1);
            int sourceTopY = clamp(Math.round(MAP_SOURCE_HEIGHT - ((hitBox.y + hitBox.height) / scaleY)), 0, height - 1);
            int sourceBottomY = clamp(Math.round(MAP_SOURCE_HEIGHT - (hitBox.y / scaleY)), 0, height - 1);

            for (int y = sourceTopY; y <= sourceBottomY; y++) {
                int rowOffset = y * width;
                for (int x = sourceMinX; x <= sourceMaxX; x++) {
                    if (solidPixels[rowOffset + x]) {
                        return true;
                    }
                }
            }
            return false;
        }

        private static int clamp(int value, int min, int max) {
            return Math.max(min, Math.min(value, max));
        }

        private static boolean[] erode(boolean[] source, int width, int height, int radius) {
            if (radius <= 0) {
                return source;
            }

            boolean[] eroded = new boolean[source.length];

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int index = y * width + x;
                    if (!source[index]) {
                        continue;
                    }

                    boolean keepPixel = true;
                    for (int offsetY = -radius; offsetY <= radius && keepPixel; offsetY++) {
                        int sampleY = y + offsetY;
                        if (sampleY < 0 || sampleY >= height) {
                            keepPixel = false;
                            break;
                        }
                        for (int offsetX = -radius; offsetX <= radius; offsetX++) {
                            if (offsetX * offsetX + offsetY * offsetY > radius * radius) {
                                continue;
                            }

                            int sampleX = x + offsetX;
                            if (sampleX < 0 || sampleX >= width || !source[sampleY * width + sampleX]) {
                                keepPixel = false;
                                break;
                            }
                        }
                    }

                    eroded[index] = keepPixel;
                }
            }

            return eroded;
        }
    }

    public PlayerState getState() {
        PlayerState state = new PlayerState();
        state.setId(connection.getID());
        state.setX(getX());
        state.setY(getY());
        state.setLives(getLives());
        state.setRoomId(roomId);
        return state;
    }

    public void shoot(float targetX, float targetY) {
        if (getLives() <= 0) {
            return;
        }
        game.addBullet(new Bullet(
                getX() + getCurrentWidth() / 2,
                getY() + getCurrentHeight() / 2,
                targetX,
                targetY,
                getId(),
                false,
                roomId
        ));
    }

    public void dispose() {
        connection.removeListener(movementListener);
        connection.removeListener(shootingListener);
    }

    public boolean isInGarderobe() {
        return roomId == ROOM_GARDEROBE;
    }

    @Override
    public Rectangle getHitBox() {
        return HitBoxBuilder.constructHitBox(this, getCurrentWidth(), getCurrentHeight(), HitBoxProfile.PLAYER);
    }

    @Override
    public boolean acceptsBulletFrom(Bullet bullet) {
        return bullet.isShotByEnemy();
    }

    public float getCurrentWidth() {
        return roomId == ROOM_MAIN_HALL ? PLAYER_WIDTH_IN_PIXELS * MAIN_HALL_SCALE : PLAYER_WIDTH_IN_PIXELS;
    }

    public float getCurrentHeight() {
        return roomId == ROOM_MAIN_HALL ? PLAYER_HEIGHT_IN_PIXELS * MAIN_HALL_SCALE : PLAYER_HEIGHT_IN_PIXELS;
    }
}
