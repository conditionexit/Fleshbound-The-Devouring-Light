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
        public final int w, h;

        Mode(int w, int h) {
            this.w = w;
            this.h = h;
        }
    }

    public static final Mode[] MODES = {
        new Mode(800, 600),
        new Mode(1280, 720),
        new Mode(1600, 900),
        new Mode(1920, 1080),
        new Mode(1920, 1200),
        new Mode(2560, 1440),
    };

    private static final String PREFS = "display";
    private static final int DEFAULT_MODE = 3;   // 1920 x 1080

    private static int modeIndex = DEFAULT_MODE; // which entry of MODES we use
    private static boolean fullscreen = false;

    private DisplaySettings() {
    }

    /** Reads the saved settings. Only changes the window if something was saved before. */
    public static void load() {
        Preferences p = Gdx.app.getPreferences(PREFS);
        int i = p.getInteger("mode", DEFAULT_MODE);
        modeIndex = (i >= 0 && i < MODES.length) ? i : DEFAULT_MODE; // ignore broken values
        fullscreen = p.getBoolean("fullscreen", false);
        if (p.contains("mode") || p.contains("fullscreen")) apply();
    }

    private static void save() {
        Preferences p = Gdx.app.getPreferences(PREFS);
        p.putInteger("mode", modeIndex);
        p.putBoolean("fullscreen", fullscreen);
        p.flush(); // flush() actually writes it to the file
    }

    /** Changes the real window to match the settings. */
    public static void apply() {
        if (fullscreen) {
            Graphics.DisplayMode dm = Gdx.graphics.getDisplayMode(); // the monitor's own resolution
            Gdx.graphics.setFullscreenMode(dm);
        } else {
            Mode m = MODES[modeIndex];
            Gdx.graphics.setWindowedMode(m.w, m.h);
        }
    }

    public static boolean isFullscreen() { return fullscreen; }
    public static Mode current()         { return MODES[modeIndex]; }

    /** Uses window size number {@code index} from MODES, then applies and saves it. */
    public static void setMode(int index) {
        if (index < 0 || index >= MODES.length) return;
        modeIndex = index;
        fullscreen = false;
        apply();
        save();
    }

    public static void setFullscreen(boolean on) {
        fullscreen = on;
        apply();
        save();
    }

    /** Goes to the next window size; after the last one it starts again from the first. */
    public static void nextMode() {
        setMode((modeIndex + 1) % MODES.length);
    }
}
