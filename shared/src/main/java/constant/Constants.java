package constant;

public class Constants {

    // --- networking constants ---
    public static final int PORT_TCP = 8080;
    public static final int PORT_UDP = 8081;
    // this should be changed depending on where the server is hosted
    public static final String SERVER_IP = "193.40.157.245";

    // --- player constants ---
    private static final float DEFAULT_CHARACTER_HEIGHT_IN_PIXELS = 200f;
    private static final float DEFAULT_CHARACTER_WIDTH_IN_PIXELS = 200f;
    public static final float PLAYER_SIZE_SCALE = 0.7875f;
    public static final int PLAYER_LIVES_COUNT = 50;
    public static final float PLAYER_HEIGHT_IN_PIXELS = DEFAULT_CHARACTER_HEIGHT_IN_PIXELS * PLAYER_SIZE_SCALE;
    public static final float PLAYER_WIDTH_IN_PIXELS = DEFAULT_CHARACTER_WIDTH_IN_PIXELS * PLAYER_SIZE_SCALE;
    public static final int SCORE_PER_BOT_KILL = 10;
    public static final int LEVEL_TWO_SCORE_THRESHOLD = 30;
    public static final int LEVEL_THREE_SCORE_THRESHOLD = 80;
    public static final int WIN_POPUP_SCORE_THRESHOLD = 200;
    public static final float LEVEL_ONE_SPEED_MULTIPLIER = 1.0f;
    public static final float LEVEL_TWO_SPEED_MULTIPLIER = 2.0f;
    public static final float LEVEL_THREE_SPEED_MULTIPLIER = 3.0f;
    public static final float PLAYER_MAX_SPEED = 4.0f;
    public static final float PLAYER_ACCELERATION = 0.4f;
    public static final float PLAYER_DECELERATION = 0.3f;

    // --- enemy constants ---
    public static final int ENEMY_LIVES_COUNT = 10;
    public static final int ENEMY_COUNT_IN_GARDEROBE = 1;
    public static final int ENEMY_COUNT_IN_MAIN_HALL = 3;
    public static final long ENEMY_RESPAWN_TIMEOUT_IN_MILLIS = 10000L;
    public static final float ENEMY_SPEED = 0.50f;
    public static final float ENEMY_HEIGHT_IN_PIXELS = DEFAULT_CHARACTER_HEIGHT_IN_PIXELS;
    public static final float ENEMY_WIDTH_IN_PIXELS = DEFAULT_CHARACTER_WIDTH_IN_PIXELS;
    public static final long ENEMY_SHOOT_TIMEOUT_IN_MILLIS = 1800;
    public static final float ENEMY_SHOOT_ALIGNMENT_THRESHOLD = 50f;
    public static final float ENEMY_SHOOT_RANGE_IN_PIXELS = 260f;
    public static final float ENEMY_FOLLOW_TOLERANCE_IN_PIXELS = 24f;
    public static final float ENEMY_LIFEBAR_WIDTH_IN_PIXELS = ENEMY_WIDTH_IN_PIXELS;
    public static final float ENEMY_LIFEBAR_HEIGHT_IN_PIXELS = 6f;
    public static final float ENEMY_LIFEBAR_OFFSET_Y = 10f;
    public static final float ENEMY_HITBOX_INSET_X = ENEMY_WIDTH_IN_PIXELS * 0.25f;
    public static final float ENEMY_HITBOX_INSET_Y = ENEMY_HEIGHT_IN_PIXELS * 0.25f;
    public static final float CHARACTER_HITBOX_INSET_X = -PLAYER_WIDTH_IN_PIXELS * 0.025f;
    public static final float CHARACTER_HITBOX_INSET_Y = -PLAYER_HEIGHT_IN_PIXELS * 0.025f;
    public static final float CHARACTER_HEIGHT_IN_PIXELS = PLAYER_HEIGHT_IN_PIXELS;
    public static final float CHARACTER_WIDTH_IN_PIXELS = PLAYER_WIDTH_IN_PIXELS;
    public static final long HIT_COOLDOWN = 300;

    // --- bullet constants ---
    public static final float BULLET_SPEED = 5.0f;
    public static final long BULLET_TIMEOUT_IN_MILLIS = 200;
    public static final float BULLET_WIDTH_IN_PIXELS = 30;
    public static final float BULLET_HEIGHT_IN_PIXELS = 30;


    // --- game constants ---
    public static final int GAME_TICK_RATE = 60;
    public static final int PLAYER_COUNT_IN_GAME = 1;
    // current values enforce the bounds at the edges of a default-size LibGDX window (defined in Lwjgl3Launcher)
    // changing these constants won't modify the size of the GameScreen
    public static final int ARENA_LOWER_BOUND_X = 0;
    public static final int ARENA_UPPER_BOUND_X = 1920;
    public static final int ARENA_LOWER_BOUND_Y = 0;
    public static final int ARENA_UPPER_BOUND_Y = 1080;
    public static final int ROOM_STREET = 0;
    public static final int ROOM_GARDEROBE = 1;
    public static final int ROOM_MAIN_HALL = 2;

}
