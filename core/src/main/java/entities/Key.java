package entities;

/**
 * The key of a level. The player needs it to open the exit.
 *
 * @author Yusif
 */
public class Key {
    private final float x; // center of the key in the world
    private final float y;
    private boolean collected;

    public Key(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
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
