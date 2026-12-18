package entities;
import java.util.Locale;


/**
 * Tracks elapsed time for a full speedrun from Level 1 to victory.
 *
 * <p>A run is marked valid only when started via "START GAME" (or Level 1
 * from level select) so practice runs on later levels are not submitted to
 * the leaderboard.</p>
 */
public final class RunTimer {
    private float elapsed;
    private boolean valid; // true only if the run started with start game on the first level

    /** Creates an inactive timer initialized to {@code 0} seconds. */
    public RunTimer() {
    }

    /**
     * Advances the timer by one frame.
     *
     * @param dt elapsed time since the last frame, in seconds
     */
    public void update(float dt) { elapsed += dt; }

    /** Resets elapsed time to {@code 0} and marks the run as valid for ranking. */
    public void restart()        { elapsed = 0f; valid = true; }

    /** Resets elapsed time to {@code 0} and marks the run as inactive/invalid. */
    public void clear()          { elapsed = 0f; valid = false; }

    /** Marks the current run as unranked (for example, when starting on a later level). */
    public void invalidate()     { valid = false; }

    /**
     * Restores a previously persisted run timer state from disk.
     *
     * @param elapsed saved elapsed time in seconds
     * @param valid   {@code true} if the saved run is eligible for leaderboard ranking
     */
    public void load(float elapsed, boolean valid) { this.elapsed = elapsed; this.valid = valid; }

    /**
     * Returns the total elapsed time of the current run.
     *
     * @return elapsed time in seconds
     */
    public float elapsed()   { return elapsed; }

    /**
     * Returns whether the current run is eligible for the leaderboard.
     *
     * @return {@code true} if the run started cleanly from Level 1
     */
    public boolean isValid() { return valid; }

    /**
     * Formats a duration in seconds as {@code MM:SS.CC} (minutes, seconds, centiseconds).
     *
     * @param seconds duration in seconds
     * @return formatted timer string in {@link Locale#US} format
     */
    public static String format(float seconds) {
        long cs = Math.round(seconds * 100);      // centiseconds, avoids "60.00" rounding bug
        long mins = cs / 6000;
        long secs = (cs % 6000) / 100;
        long hundredths = cs % 100;
        return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, hundredths);
    }
}
