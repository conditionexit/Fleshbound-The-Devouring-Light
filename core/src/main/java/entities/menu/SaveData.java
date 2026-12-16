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

    /** True if the player has already started a level before. */
    public boolean hasSave() {
        return LevelRegistry.isValid(prefs.getInteger(KEY_LAST, -1));
    }

    /** The level CONTINUE will open. */
    public int lastLevel() {
        return clamp(prefs.getInteger(KEY_LAST, 0));
    }

    /** The highest level number that is unlocked. */
    public int highestUnlocked() {
        return clamp(prefs.getInteger(KEY_UNLOCKED, 0));
    }

    public boolean isUnlocked(int index) {
        return index <= highestUnlocked();
    }

    /** Saves which level the player entered so CONTINUE can reopen it later. */
    public void recordStarted(int index) {
        if (!LevelRegistry.isValid(index)) return;
        if (prefs.getInteger(KEY_LAST, -1) == index) return;
        prefs.putInteger(KEY_LAST, index);
        prefs.flush();
    }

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

    public boolean hasProgress(int level) {
        return prefs.getInteger("progressLevel", -1) == level;
    }

    public void clearProgress() {
        prefs.remove("progressLevel");
        prefs.flush();
    }

    public float savedX() { return prefs.getFloat("x"); }
    public float savedY() { return prefs.getFloat("y"); }
    public int savedLives() { return prefs.getInteger("lives"); }
    public boolean savedKey() { return prefs.getBoolean("hasKey"); }
    public boolean savedPotion() { return prefs.getBoolean("usedPotion"); }

    /** Unlocks the next level and sets it as the new CONTINUE level. */
    public void completeLevel(int index) {
        int next = clamp(index + 1);
        prefs.putInteger(KEY_UNLOCKED, Math.max(highestUnlocked(), next));
        prefs.putInteger(KEY_LAST, next);
        prefs.flush();
    }

    /** Keeps a level number between 0 and the last level. */
    private static int clamp(int index) {
        return MathUtils.clamp(index, 0, LevelRegistry.count() - 1);
    }

    /** One leaderboard entry. */
    public static final class Score {
        public final float time;
        public final long date; // System.currentTimeMillis()
        public Score(float time, long date) { this.time = time; this.date = date; }
    }

    public float runTime()     { return prefs.getFloat(KEY_RUN_TIME, 0f); }
    public boolean runValid()  { return prefs.getBoolean(KEY_RUN_VALID, false); }

    public void saveRun(float time, boolean valid) {
        prefs.putFloat(KEY_RUN_TIME, time);
        prefs.putBoolean(KEY_RUN_VALID, valid);
        prefs.flush();
    }

    /** All saved times, fastest first. */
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

    /** Adds a finished run. Returns its rank (1 = best), or -1 if it didn't make the top 10. */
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
