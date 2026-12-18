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
    /** Asset path for the main menu background music track. */
    public static final String MENU_MUSIC = "Audio/Music/Empty Orpheum.ogg";
    /** Asset path for the in-level gameplay background music track. */
    public static final String GAME_MUSIC = "Audio/Music/solitariena.ogg";
    /** Asset path for the pause menu background music track. */
    public static final String PAUSE_MUSIC = "Audio/Music/Lingering Hallways.ogg";

    private final Preferences prefs = Gdx.app.getPreferences(PREFS_NAME);
    private float master;
    private float music;
    private float sfx;
    private boolean muted;
    private Music track;
    private String currentTrack;

    /** Loads previously saved master, music, SFX, and mute settings from disk. */
    public AudioManager() {
        master = prefs.getFloat("master", 1.0f);
        music = prefs.getFloat("music", 0.6f);
        sfx = prefs.getFloat("sfx", 1.0f);
        muted = prefs.getBoolean("muted", false);
    }

    /**
     * Switches to the given looping background music file, or keeps playing if
     * it is already active. Logs and recovers cleanly if the file cannot be loaded.
     *
     * @param file asset path to the music track inside {@code assets/}
     */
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

    /** Stops and disposes the currently loaded music track, if any. */
    private void stopMusic() {
        if (track != null) {
            track.stop();
            track.dispose();
            track = null;
        }
        currentTrack = null;
    }

    /** Applies the computed {@link #musicVolume()} to the currently active music track. */
    private void applyMusicVolume() {
        if (track != null) track.setVolume(musicVolume());
    }

    /**
     * Returns the effective music volume ({@code master * music}, or {@code 0} when muted).
     *
     * @return effective music volume in {@code [0, 1]}
     */
    public float musicVolume() {
        return muted ? 0f : master * music;
    }

    /**
     * Returns the effective sound-effect volume ({@code master * sfx}, or {@code 0} when muted).
     *
     * @return effective SFX volume in {@code [0, 1]}
     */
    public float sfxVolume() {
        return muted ? 0f : master * sfx;
    }

    /**
     * Returns the master volume slider value.
     *
     * @return master volume in {@code [0, 1]}
     */
    public float getMaster() { return master; }

    /**
     * Returns the music volume slider value.
     *
     * @return music volume in {@code [0, 1]}
     */
    public float getMusic()  { return music; }

    /**
     * Returns the sound-effects volume slider value.
     *
     * @return SFX volume in {@code [0, 1]}
     */
    public float getSfx()    { return sfx; }

    /**
     * Returns whether all game audio is currently muted.
     *
     * @return {@code true} if muted
     */
    public boolean isMuted() { return muted; }

    /**
     * Sets the master volume (clamped to {@code [0, 1]}) and updates the active music track.
     *
     * @param value new master volume
     */
    public void setMaster(float value) {
        master = MathUtils.clamp(value, 0f, 1f);
        applyMusicVolume();
    }

    /**
     * Sets the music volume (clamped to {@code [0, 1]}) and updates the active music track.
     *
     * @param value new music volume
     */
    public void setMusic(float value) {
        music = MathUtils.clamp(value, 0f, 1f);
        applyMusicVolume();
    }

    /**
     * Sets the sound-effects volume (clamped to {@code [0, 1]}).
     *
     * @param value new SFX volume
     */
    public void setSfx(float value) {
        sfx = MathUtils.clamp(value, 0f, 1f);
    }

    /**
     * Enables or disables global audio mute and immediately updates the active music track.
     *
     * @param value {@code true} to mute all audio, {@code false} to unmute
     */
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
