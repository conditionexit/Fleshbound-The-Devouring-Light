package entities;

/**
 * A collectible pickup in a level (key, health potion, or speed boost).
 * Built around its center coordinate so drawing and {@link GameObject#overlaps} match.
 */
public class Item extends GameObject {
    public static final float SIZE = 24f;
    private boolean collected;

    public Item(float centerX, float centerY) {
        super(centerX - SIZE / 2f, centerY - SIZE / 2f, SIZE, SIZE);
    }

    public float centerX() { return x + width / 2f; }
    public float centerY() { return y + height / 2f; }
    public boolean isCollected() { return collected; }
    public void collect() { collected = true; }
}
