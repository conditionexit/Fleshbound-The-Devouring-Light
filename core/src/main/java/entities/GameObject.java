package entities;

/**
 * Shared parent class for every object in the maze.
 * Holds position, size, and box-overlap collision math.
 */
public abstract class GameObject {
    protected float x;
    protected float y;
    protected float width;
    protected float height;

    protected GameObject(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /** Returns true if this object's rectangle overlaps the given rectangle. */
    public boolean overlaps(float px, float py, float pw, float ph) {
        return px < x + width && px + pw > x
            && py < y + height && py + ph > y;
    }

    public float getX() { return x; }
    public float getY() { return y; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
}
