package entities.menu;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.math.MathUtils;

/**
 * Plays the background music and keeps the volume settings (master, music, sfx
 * and mute). Values are saved with libGDX Preferences so they stay after restarting.
 *
 * @author zarifa
 */
public final class AudioManager {
    private static final String PREFS_NAME = "no-vacancy-settings";
    public static final String MENU_MUSIC = "Audio/Music/Empty Orpheum.ogg";
    public static final String GAME_MUSIC = "Audio/Music/solitarieña.ogg";
    public static final String PAUSE_MUSIC = "Audio/Music/Lingering Hallways.ogg";
    public static final String WIN_MUSIC = "Sounds/GameWin.wav";

    private final Preferences prefs = Gdx.app.getPreferences(PREFS_NAME);
    private float master;
    private float music;
    private float sfx;
    private boolean muted;
    private Music track;
    private String currentTrack;

    public AudioManager() {
        master = prefs.getFloat("master", 1.0f);
        music = prefs.getFloat("music", 0.6f);
        sfx = prefs.getFloat("sfx", 1.0f);
        muted = prefs.getBoolean("muted", false);
    }

    /** Switches to the given looping music file, or keeps playing if already active. */
    public void playMusic(String file) {
        if (file.equals(currentTrack) && track != null) {
            applyMusicVolume();
            if (!track.isPlaying()) track.play();
            return;
        }
        stopMusic();
        try {
            track = Gdx.audio.newMusic(Gdx.files.internal(file));
            track.setLooping(true);
            currentTrack = file;
            applyMusicVolume();
            track.play();
        } catch (RuntimeException e) {
            // If the file is missing, print the error and let the game run without music.
            Gdx.app.error("AudioManager", "Could not play music: " + file, e);
            stopMusic();
        }
    }

    private void stopMusic() {
        if (track != null) {
            track.stop();
            track.dispose();
            track = null;
        }
        currentTrack = null;
    }

    private void applyMusicVolume() {
        if (track != null) track.setVolume(musicVolume());
    }

    /** Actual music volume (master * music, or 0 when muted). */
    public float musicVolume() {
        return muted ? 0f : master * music;
    }

    /** Actual sound-effect volume (master * sfx, or 0 when muted). */
    public float sfxVolume() {
        return muted ? 0f : master * sfx;
    }

    public float getMaster() { return master; }
    public float getMusic()  { return music; }
    public float getSfx()    { return sfx; }
    public boolean isMuted() { return muted; }

    public void setMaster(float value) {
        master = MathUtils.clamp(value, 0f, 1f);
        applyMusicVolume();
    }

    public void setMusic(float value) {
        music = MathUtils.clamp(value, 0f, 1f);
        applyMusicVolume();
    }

    public void setSfx(float value) {
        sfx = MathUtils.clamp(value, 0f, 1f);
    }

    public void setMuted(boolean value) {
        muted = value;
        applyMusicVolume();
    }

    /** Writes the current volume settings to disk. */
    public void save() {
        prefs.putFloat("master", master);
        prefs.putFloat("music", music);
        prefs.putFloat("sfx", sfx);
        prefs.putBoolean("muted", muted);
        prefs.flush();
    }

    /** Saves the settings and frees the music file. */
    public void dispose() {
        save();
        stopMusic();
    }
}
