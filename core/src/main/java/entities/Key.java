package entities;

/**
 * The key of a level. The player needs it to open the exit.
 *
 * @author Yusif
 */
public class Key extends GameObject {
    private boolean collected;

    public Key(float x, float y) {
        super(x, y, 24f, 24f);
    }

    public boolean isCollected() {
        return collected;
    }

    public void collect() {
        collected = true;
    }

    /** Puts the key back in the level, used when the player dies. */
    public void drop() {
        collected = false;
    }
}
