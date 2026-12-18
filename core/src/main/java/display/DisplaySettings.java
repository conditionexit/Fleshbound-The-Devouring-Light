package display;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Preferences;

/**
 * Window size and fullscreen setting. They are saved with libGDX
 * Preferences (a small file on the computer), so they are remembered next time.
 *
 * <p>Everything is static because there is only one window.</p>
 *
 * @author Fuad
 */
public final class DisplaySettings {

    /** A window size, for example 1920 x 1080. */
    public static final class Mode {
        /** Window width in pixels. */
        public final int w;
        /** Window height in pixels. */
        public final int h;

        /**
         * Creates a windowed resolution entry.
         *
         * @param w window width in pixels
         * @param h window height in pixels
         */
        Mode(int w, int h) {
            this.w = w;
            this.h = h;
        }
    }

    /** Supported windowed resolutions cycled by the settings menu. */
    public static final Mode[] MODES = {
        new Mode(800, 600),
        new Mode(1280, 720),
        new Mode(1600, 900),
        new Mode(1920, 1080),
        new Mode(1920, 1200),
        new Mode(2560, 1440),
    };

    private static final String PREFS = "display";
    private static final int DEFAULT_MODE = 1;   // 1280 x 720

    private static int modeIndex = DEFAULT_MODE; // which entry of MODES we use
    private static boolean fullscreen = false;

    /** Utility class; do not instantiate. */
    private DisplaySettings() {
    }

    /**
     * Reads saved display settings from libGDX Preferences and applies them to
     * the window if values were previously saved.
     */
    public static void load() {
        Preferences p = Gdx.app.getPreferences(PREFS);
        int i = p.getInteger("mode", DEFAULT_MODE);
        modeIndex = (i >= 0 && i < MODES.length) ? i : DEFAULT_MODE; // ignore broken values
        fullscreen = p.getBoolean("fullscreen", false);
        if (p.contains("mode") || p.contains("fullscreen")) apply();
    }

    /** Persists the current resolution index and fullscreen flag to disk. */
    private static void save() {
        Preferences p = Gdx.app.getPreferences(PREFS);
        p.putInteger("mode", modeIndex);
        p.putBoolean("fullscreen", fullscreen);
        p.flush(); // flush() actually writes it to the file
    }

    /** Applies the current fullscreen flag and windowed resolution to the active window. */
    public static void apply() {
        if (fullscreen) {
            Graphics.DisplayMode dm = Gdx.graphics.getDisplayMode(); // the monitor's own resolution
            Gdx.graphics.setFullscreenMode(dm);
        } else {
            Mode m = MODES[modeIndex];
            Gdx.graphics.setWindowedMode(m.w, m.h);
        }
    }

    /**
     * Returns whether fullscreen mode is currently enabled.
     *
     * @return {@code true} if fullscreen is active, {@code false} if windowed
     */
    public static boolean isFullscreen() { return fullscreen; }

    /**
     * Returns the currently selected windowed resolution.
     *
     * @return the active {@link Mode} entry from {@link #MODES}
     */
    public static Mode current()         { return MODES[modeIndex]; }

    /**
     * Selects window size {@code index} from {@link #MODES}, switches out of
     * fullscreen, applies the new size to the window, and saves it to disk.
     * Out-of-range indices are ignored.
     *
     * @param index 0-based index into {@link #MODES}
     */
    public static void setMode(int index) {
        if (index < 0 || index >= MODES.length) return;
        modeIndex = index;
        fullscreen = false;
        apply();
        save();
    }

    /**
     * Enables or disables fullscreen mode, applies the change immediately, and
     * saves it to disk.
     *
     * @param on {@code true} for fullscreen, {@code false} for windowed mode
     */
    public static void setFullscreen(boolean on) {
        fullscreen = on;
        apply();
        save();
    }

    /** Switches to the next resolution in {@link #MODES}, wrapping back to index 0, and saves it. */
    public static void nextMode() {
        setMode((modeIndex + 1) % MODES.length);
    }
}
