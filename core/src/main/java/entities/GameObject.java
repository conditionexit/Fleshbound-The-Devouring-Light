package entities;

/**
 * Shared parent class for every object in the maze.
 * Holds position, size, and box-overlap collision math.
 */
public abstract class GameObject {
    /** Bottom-left x-coordinate in world pixels. */
    protected float x;
    /** Bottom-left y-coordinate in world pixels. */
    protected float y;
    /** Object width in pixels. */
    protected float width;
    /** Object height in pixels. */
    protected float height;

    /**
     * Creates a game object with the given world bounds.
     *
     * @param x      bottom-left x-coordinate in world pixels
     * @param y      bottom-left y-coordinate in world pixels
     * @param width  width in pixels
     * @param height height in pixels
     */
    protected GameObject(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /**
     * Checks whether this object's axis-aligned bounding box overlaps the given rectangle.
     *
     * @param px other rectangle bottom-left x-coordinate
     * @param py other rectangle bottom-left y-coordinate
     * @param pw other rectangle width
     * @param ph other rectangle height
     * @return {@code true} if the two rectangles intersect
     */
    public boolean overlaps(float px, float py, float pw, float ph) {
        return px < x + width && px + pw > x
            && py < y + height && py + ph > y;
    }

    /**
     * Returns the bottom-left x-coordinate in world pixels.
     *
     * @return x-coordinate in pixels
     */
    public float getX() { return x; }

    /**
     * Returns the bottom-left y-coordinate in world pixels.
     *
     * @return y-coordinate in pixels
     */
    public float getY() { return y; }

    /**
     * Returns the object width in pixels.
     *
     * @return width in pixels
     */
    public float getWidth() { return width; }

    /**
     * Returns the object height in pixels.
     *
     * @return height in pixels
     */
    public float getHeight() { return height; }
}
