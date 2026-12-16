package entities;
import java.util.Locale;


public final class RunTimer {
    private float elapsed;
    private boolean valid; // true only if the run started with start game on the first level

    public void update(float dt) { elapsed += dt; }
    public void restart()        { elapsed = 0f; valid = true; }
    public void clear()          { elapsed = 0f; valid = false; }
    public void invalidate()     { valid = false; }
    public void load(float elapsed, boolean valid) { this.elapsed = elapsed; this.valid = valid; }

    public float elapsed()   { return elapsed; }
    public boolean isValid() { return valid; }

    public static String format(float seconds) {
        long cs = Math.round(seconds * 100);      // centiseconds, avoids "60.00" rounding bug
        long mins = cs / 6000;
        long secs = (cs % 6000) / 100;
        long hundredths = cs % 100;
        return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, hundredths);
    }
}
