package constant;

public class Constants {

    // --- networking constants ---
    public static final int PORT_TCP = 8080;
    public static final int PORT_UDP = 8081;
    // this should be changed depending on where the server is hosted
    public static final String SERVER_IP = "193.40.250.233";

    // --- player constants ---
    //Mängija elud = 50.
    public static final float PLAYER_SPEED = 2.0f;
    public static final int PLAYER_LIVES_COUNT = 50;
    public static final float PLAYER_HEIGHT_IN_PIXELS = 200;
    public static final float PLAYER_WIDTH_IN_PIXELS = 200;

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

}
