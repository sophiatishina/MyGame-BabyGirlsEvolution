package ee.taltech.examplegame.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;

public final class AudioManager {
    private static Music menuMusic;
    private static Music streetMusic;
    private static Music clubMusic;
    private static Sound heelsSound;
    private static Sound gunshotSound;
    private static Sound deathSound;
    private static Sound levelUpSound;
    private static Sound winSound;
    private static Sound lostSound;
    private static Sound buttonSound;
    private static Sound moneySound;

    private static long heelsLoopId = -1L;
    private static boolean loaded;

    private AudioManager() {
    }

    public static void load() {
        if (loaded) {
            return;
        }

        menuMusic = Gdx.audio.newMusic(Gdx.files.internal("sounds/menu.mp3"));
        menuMusic.setLooping(true);

        streetMusic = Gdx.audio.newMusic(Gdx.files.internal("sounds/street.mp3"));
        streetMusic.setLooping(true);

        clubMusic = Gdx.audio.newMusic(Gdx.files.internal("sounds/club.mp3"));
        clubMusic.setLooping(true);

        heelsSound = Gdx.audio.newSound(Gdx.files.internal("sounds/heels.mp3"));
        gunshotSound = Gdx.audio.newSound(Gdx.files.internal("sounds/gunshot.mp3"));
        deathSound = Gdx.audio.newSound(Gdx.files.internal("sounds/death.mp3"));
        levelUpSound = Gdx.audio.newSound(Gdx.files.internal("sounds/levelup.mp3"));
        winSound = Gdx.audio.newSound(Gdx.files.internal("sounds/win.mp3"));
        lostSound = Gdx.audio.newSound(Gdx.files.internal("sounds/lost.mp3"));
        buttonSound = Gdx.audio.newSound(Gdx.files.internal("sounds/button.mp3"));
        moneySound = Gdx.audio.newSound(Gdx.files.internal("sounds/money.mp3"));

        loaded = true;
        updateVolumes();
    }

    public static void playMenuMusic() {
        if (menuMusic == null) {
            return;
        }

        menuMusic.setVolume(getMusicVolume());
        if (!menuMusic.isPlaying()) {
            menuMusic.play();
        }
    }

    public static void stopMenuMusic() {
        if (menuMusic != null && menuMusic.isPlaying()) {
            menuMusic.stop();
        }
    }

    public static void playStreetMusic() {
        if (streetMusic == null) {
            return;
        }

        streetMusic.setVolume(getMusicVolume());
        if (!streetMusic.isPlaying()) {
            streetMusic.play();
        }
    }

    public static void stopStreetMusic() {
        if (streetMusic != null && streetMusic.isPlaying()) {
            streetMusic.stop();
        }
    }

    public static void playClubMusic() {
        if (clubMusic == null) {
            return;
        }

        clubMusic.setVolume(getMusicVolume());
        if (!clubMusic.isPlaying()) {
            clubMusic.play();
        }
    }

    public static void stopClubMusic() {
        if (clubMusic != null && clubMusic.isPlaying()) {
            clubMusic.stop();
        }
    }

    public static void startHeels() {
        if (heelsSound == null) {
            return;
        }

        if (heelsLoopId == -1L) {
            heelsLoopId = heelsSound.loop(getSfxVolume());
            return;
        }

        heelsSound.setVolume(heelsLoopId, getSfxVolume());
    }

    public static void stopHeels() {
        if (heelsSound == null || heelsLoopId == -1L) {
            return;
        }

        heelsSound.stop(heelsLoopId);
        heelsLoopId = -1L;
    }

    public static void playGunshot() {
        play(gunshotSound);
    }

    public static void playDeath() {
        playMaxVolume(deathSound);
    }

    public static void playLevelUp() {
        play(levelUpSound);
    }

    public static void playWin() {
        play(winSound);
    }

    public static void playLost() {
        play(lostSound);
    }

    public static void playButton() {
        play(buttonSound);
    }

    public static void playMoney() {
        play(moneySound);
    }

    public static void stopGameplayAudio() {
        stopHeels();
        stopStreetMusic();
        stopClubMusic();
    }

    public static void updateVolumes() {
        if (menuMusic != null) {
            menuMusic.setVolume(getMusicVolume());
        }
        if (streetMusic != null) {
            streetMusic.setVolume(getMusicVolume());
        }
        if (clubMusic != null) {
            clubMusic.setVolume(getMusicVolume());
        }
        if (heelsSound != null && heelsLoopId != -1L) {
            heelsSound.setVolume(heelsLoopId, getSfxVolume());
        }
    }

    public static void dispose() {
        stopGameplayAudio();

        if (heelsSound != null) {
            heelsSound.dispose();
            heelsSound = null;
        }
        if (gunshotSound != null) {
            gunshotSound.dispose();
            gunshotSound = null;
        }
        if (deathSound != null) {
            deathSound.dispose();
            deathSound = null;
        }
        if (levelUpSound != null) {
            levelUpSound.dispose();
            levelUpSound = null;
        }
        if (winSound != null) {
            winSound.dispose();
            winSound = null;
        }
        if (lostSound != null) {
            lostSound.dispose();
            lostSound = null;
        }
        if (buttonSound != null) {
            buttonSound.dispose();
            buttonSound = null;
        }
        if (moneySound != null) {
            moneySound.dispose();
            moneySound = null;
        }
        if (menuMusic != null) {
            menuMusic.dispose();
            menuMusic = null;
        }
        if (streetMusic != null) {
            streetMusic.dispose();
            streetMusic = null;
        }
        if (clubMusic != null) {
            clubMusic.dispose();
            clubMusic = null;
        }

        loaded = false;
    }

    private static void play(Sound sound) {
        play(sound, 1f);
    }

    private static void play(Sound sound, float volumeMultiplier) {
        if (sound == null) {
            return;
        }

        float volume = Math.min(1f, getSfxVolume() * volumeMultiplier);
        if (volume <= 0f) {
            return;
        }
        sound.play(volume);
    }

    private static void playMaxVolume(Sound sound) {
        if (sound == null || getSfxVolume() <= 0f) {
            return;
        }
        sound.play(1f);
    }

    private static float getMusicVolume() {
        return AudioSettings.getMasterVolume() * AudioSettings.getMusicVolume();
    }

    private static float getSfxVolume() {
        return AudioSettings.getMasterVolume() * AudioSettings.getSfxVolume();
    }
}
