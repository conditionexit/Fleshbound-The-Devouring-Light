package entities;

/**
 * A collectible pickup in a level (key, health potion, or speed boost).
 * Built around its center coordinate so drawing and {@link GameObject#overlaps} match.
 */
public class Item extends GameObject {
    /** Width and height of every collectible pickup sprite, in pixels. */
    public static final float SIZE = 24f;
    private boolean collected;

    /**
     * Creates a pickup centered at {@code (centerX, centerY)}.
     *
     * @param centerX center x-coordinate in world pixels
     * @param centerY center y-coordinate in world pixels
     */
    public Item(float centerX, float centerY) {
        super(centerX - SIZE / 2f, centerY - SIZE / 2f, SIZE, SIZE);
    }

    /**
     * Returns the horizontal center of this pickup.
     *
     * @return center x-coordinate in world pixels
     */
    public float centerX() { return x + width / 2f; }

    /**
     * Returns the vertical center of this pickup.
     *
     * @return center y-coordinate in world pixels
     */
    public float centerY() { return y + height / 2f; }

    /**
     * Returns whether the player has already collected this pickup.
     *
     * @return {@code true} if collected
     */
    public boolean isCollected() { return collected; }

    /** Marks this pickup as collected so it is no longer drawn or picked up again. */
    public void collect() { collected = true; }
}
