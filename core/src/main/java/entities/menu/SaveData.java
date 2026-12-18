package entities.menu;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

/**
 * Saves the player's progress using libGDX Preferences (a small file on disk).
 * It stores two numbers: the last level played (for CONTINUE) and the highest
 * unlocked level (for SELECT LEVEL).
 *
 * @author zarifa
 */
public final class SaveData {
    private static final String PREFS_NAME = "no-vacancy-save";
    private static final String KEY_LAST = "lastLevel";
    private static final String KEY_UNLOCKED = "highestUnlocked";

    private static final String KEY_RUN_TIME = "runTime";
    private static final String KEY_RUN_VALID = "runValid";
    private static final String KEY_BOARD = "leaderboard";
    private static final int BOARD_SIZE = 10;

    private final Preferences prefs = Gdx.app.getPreferences(PREFS_NAME);

    /** Opens the save-data libGDX {@link Preferences} store. */
    public SaveData() {
    }

    /**
     * Returns whether the player has started at least one valid level previously.
     *
     * @return {@code true} if a saved level exists for {@code CONTINUE}
     */
    public boolean hasSave() {
        return LevelRegistry.isValid(prefs.getInteger(KEY_LAST, -1));
    }

    /**
     * Returns the 0-based level index that {@code CONTINUE} should open.
     *
     * @return clamped last-played level index
     */
    public int lastLevel() {
        return clamp(prefs.getInteger(KEY_LAST, 0));
    }

    /**
     * Returns the highest unlocked 0-based level index.
     *
     * @return clamped highest unlocked level index
     */
    public int highestUnlocked() {
        return clamp(prefs.getInteger(KEY_UNLOCKED, 0));
    }

    /**
     * Returns whether the level at {@code index} is unlocked.
     *
     * @param index 0-based level index
     * @return {@code true} if {@code index <= highestUnlocked()}
     */
    public boolean isUnlocked(int index) {
        return index <= highestUnlocked();
    }

    /**
     * Persists {@code index} as the last started level so {@code CONTINUE} can
     * reopen it later. Ignores invalid or unchanged indices.
     *
     * @param index 0-based level index
     */
    public void recordStarted(int index) {
        if (!LevelRegistry.isValid(index)) return;
        if (prefs.getInteger(KEY_LAST, -1) == index) return;
        prefs.putInteger(KEY_LAST, index);
        prefs.flush();
    }

    /**
     * Saves mid-level checkpoint state to disk so the player can resume from the
     * same position, lives, and item states after reopening the game.
     *
     * @param level      0-based level index
     * @param x          player bottom-left x-coordinate in world pixels
     * @param y          player bottom-left y-coordinate in world pixels
     * @param lives      remaining player lives
     * @param hasKey     {@code true} if the level key has been collected
     * @param usedPotion {@code true} if the level health potion has been collected
     */
    public void saveProgress(int level, float x, float y, int lives,
                             boolean hasKey, boolean usedPotion) {
        prefs.putInteger(KEY_LAST, level);
        prefs.putInteger("progressLevel", level);
        prefs.putFloat("x", x);
        prefs.putFloat("y", y);
        prefs.putInteger("lives", lives);
        prefs.putBoolean("hasKey", hasKey);
        prefs.putBoolean("usedPotion", usedPotion);
        prefs.flush();
    }

    /**
     * Returns whether saved mid-level checkpoint data exists for {@code level}.
     *
     * @param level 0-based level index
     * @return {@code true} if checkpoint state matches {@code level}
     */
    public boolean hasProgress(int level) {
        return prefs.getInteger("progressLevel", -1) == level;
    }

    /** Removes any saved mid-level checkpoint from disk so the next start begins fresh. */
    public void clearProgress() {
        prefs.remove("progressLevel");
        prefs.flush();
    }

    /**
     * Returns the saved checkpoint player x-coordinate.
     *
     * @return saved x-coordinate in world pixels
     */
    public float savedX() { return prefs.getFloat("x"); }

    /**
     * Returns the saved checkpoint player y-coordinate.
     *
     * @return saved y-coordinate in world pixels
     */
    public float savedY() { return prefs.getFloat("y"); }

    /**
     * Returns the saved checkpoint life count.
     *
     * @return saved remaining lives
     */
    public int savedLives() { return prefs.getInteger("lives"); }

    /**
     * Returns whether the key was collected in the saved checkpoint.
     *
     * @return {@code true} if the key was already collected
     */
    public boolean savedKey() { return prefs.getBoolean("hasKey"); }

    /**
     * Returns whether the health potion was collected in the saved checkpoint.
     *
     * @return {@code true} if the potion was already collected
     */
    public boolean savedPotion() { return prefs.getBoolean("usedPotion"); }

    /**
     * Unlocks the next level after {@code index}, updates the {@code CONTINUE}
     * target, and flushes changes to disk.
     *
     * @param index 0-based index of the level just completed
     */
    public void completeLevel(int index) {
        int next = clamp(index + 1);
        prefs.putInteger(KEY_UNLOCKED, Math.max(highestUnlocked(), next));
        prefs.putInteger(KEY_LAST, next);
        prefs.flush();
    }

    /**
     * Clamps a level index to the valid range {@code [0, LevelRegistry.count() - 1]}.
     *
     * @param index raw level index
     * @return clamped 0-based level index
     */
    private static int clamp(int index) {
        return MathUtils.clamp(index, 0, LevelRegistry.count() - 1);
    }

    /** One leaderboard entry recording a run duration and completion timestamp. */
    public static final class Score {
        /** Total run duration in seconds. */
        public final float time;
        /** Completion timestamp from {@link System#currentTimeMillis()}. */
        public final long date; // System.currentTimeMillis()

        /**
         * Creates a leaderboard score entry.
         *
         * @param time run duration in seconds
         * @param date completion timestamp in epoch milliseconds
         */
        public Score(float time, long date) { this.time = time; this.date = date; }
    }

    /**
     * Returns the persisted elapsed speedrun time.
     *
     * @return saved run time in seconds, or {@code 0} if none
     */
    public float runTime()     { return prefs.getFloat(KEY_RUN_TIME, 0f); }

    /**
     * Returns whether the persisted speedrun is eligible for ranking.
     *
     * @return {@code true} if the saved run is valid
     */
    public boolean runValid()  { return prefs.getBoolean(KEY_RUN_VALID, false); }

    /**
     * Persists the current speedrun timer state to disk.
     *
     * @param time  elapsed run time in seconds
     * @param valid {@code true} if the run is eligible for leaderboard ranking
     */
    public void saveRun(float time, boolean valid) {
        prefs.putFloat(KEY_RUN_TIME, time);
        prefs.putBoolean(KEY_RUN_VALID, valid);
        prefs.flush();
    }

    /**
     * Returns all saved leaderboard scores sorted fastest-first, skipping any
     * corrupted entries.
     *
     * @return list of saved {@link Score} entries
     */
    public Array<Score> leaderboard() {
        Array<Score> list = new Array<>();
        String raw = prefs.getString(KEY_BOARD, "");
        if (raw.isEmpty()) return list;
        for (String part : raw.split(";")) {
            String[] f = part.split(",");
            try {
                list.add(new Score(Float.parseFloat(f[0]), Long.parseLong(f[1])));
            } catch (RuntimeException ignored) { } // skip corrupted entries
        }
        return list;
    }

    /**
     * Inserts a completed run into the top-10 leaderboard, persists the updated
     * list to disk, and returns its 1-based rank.
     *
     * @param time total run duration in seconds
     * @return 1-based leaderboard rank ({@code 1} = best), or {@code -1} if outside the top 10
     */
    public int addTime(float time) {
        Array<Score> list = leaderboard();
        Score entry = new Score(time, System.currentTimeMillis());
        list.add(entry);
        list.sort((a, b) -> Float.compare(a.time, b.time));
        int rank = -1;
        for (int i = 0; i < list.size; i++) {
            if (list.get(i) == entry) {
                rank = i + 1;
                break;
            }
        }
        while (list.size > BOARD_SIZE) list.pop();

        StringBuilder sb = new StringBuilder();
        for (Score s : list) {
            if (sb.length() > 0) sb.append(';');
            sb.append(s.time).append(',').append(s.date);
        }
        prefs.putString(KEY_BOARD, sb.toString());
        prefs.flush();
        return rank > BOARD_SIZE ? -1 : rank;
    }


}
