package entities;

/**
 * A health potion in the level. Picking it up gives the player one life back.
 *
 * @author Mahammad Jafarli
 */
public class Potion {
    private final float x; // center of the potion in the world
    private final float y;
    private boolean consumed;

    public Potion(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public boolean isConsumed() {
        return consumed;
    }

    public void consume() {
        consumed = true;
    }

    /** Puts the potion back in the level, used when the player dies. */
    public void drop() {
        consumed = false;
    }
}
