package entities;

/**
 * A health potion in the level. Picking it up gives the player one life back.
 *
 * @author Mahammad Jafarli
 */
public class Potion extends GameObject {
    private boolean consumed;

    public Potion(float x, float y) {
        super(x, y, 24f, 24f);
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
