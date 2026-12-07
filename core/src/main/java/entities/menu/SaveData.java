package entities.menu;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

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
        return Math.max(0, Math.min(index, LevelRegistry.count() - 1));
    }
}
