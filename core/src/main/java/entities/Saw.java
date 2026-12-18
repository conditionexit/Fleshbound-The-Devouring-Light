package entities;
/**
 * A stationary saw-blade hazard that damages the player on contact.
 *
 * @author zarifa
 */
public final class Saw extends GameObject {
    /**
     * Creates a square saw hazard at the given world position.
     *
     * @param x    bottom-left x-coordinate in world pixels
     * @param y    bottom-left y-coordinate in world pixels
     * @param size width and height of the saw hitbox in pixels
     */
    public Saw(float x, float y, float size) {
        super(x, y, size, size);
    }
}
