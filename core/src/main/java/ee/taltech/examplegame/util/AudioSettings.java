package ee.taltech.examplegame.util;

public final class AudioSettings {
    private static float musicVolume = 0.5f;
    private static float sfxVolume = 0.5f;
    private static float masterVolume = 0.5f;

    private AudioSettings() {
    }

    public static float getMusicVolume() {
        return musicVolume;
    }

    public static void setMusicVolume(float value) {
        musicVolume = clamp(value);
    }

    public static float getSfxVolume() {
        return sfxVolume;
    }

    public static void setSfxVolume(float value) {
        sfxVolume = clamp(value);
    }

    public static float getMasterVolume() {
        return masterVolume;
    }

    public static void setMasterVolume(float value) {
        masterVolume = clamp(value);
    }

    private static float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
