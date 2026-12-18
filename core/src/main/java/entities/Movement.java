package entities;

import com.badlogic.gdx.math.Vector2;

/**
 * Movement code shared by the player and the enemies, so both of them collide
 * with walls in the same way.
 *
 * @author Mahammad Jafarli
 */
final class Movement {

    /** The biggest step (in pixels) we move before checking walls again. */
    static final float MAX_STEP = 8f;

    /**
     * Asks "can the character stand at (x, y)?".
     * Player and Enemy pass their own free(x, y) check here.
     */
    interface PositionCheck {
        /**
         * Returns whether the given candidate position is free of walls.
         *
         * @param x candidate x-coordinate in world pixels
         * @param y candidate y-coordinate in world pixels
         * @return {@code true} if the position is passable
         */
        boolean isFree(float x, float y);
    }

    /** Utility class; do not instantiate. */
    private Movement() {
    }

    /**
     * Turns a direction like (1, 1) into a movement of exactly {@code distance} pixels.
     * Without this, moving diagonally would be faster than moving straight.
     *
     * @param dirX     x part of the direction (for example -1, 0 or 1)
     * @param dirY     y part of the direction
     * @param distance how many pixels to move
     * @return how far to move on x and on y
     */
    static Vector2 scaleDirection(float dirX, float dirY, float distance) {
        float length = (float) Math.sqrt(dirX * dirX + dirY * dirY);
        if (length == 0) {
            return new Vector2(0, 0); // no key pressed, so no movement
        }
        return new Vector2(dirX / length * distance, dirY / length * distance);
    }

    /**
     * Moves from (x, y) by (dx, dy) without going through walls.
     *
     * <p>The move is cut into small steps so a slow frame cannot jump over a
     * thin wall. In every step x and y are checked separately, so when one
     * direction is blocked the character still slides along the wall.</p>
     *
     * @param x     start x
     * @param y     start y
     * @param dx    how far to move on x
     * @param dy    how far to move on y
     * @param check tells us whether a position is free
     * @return the position after moving
     */
    static Vector2 moveWithSlide(float x, float y, float dx, float dy, PositionCheck check) {
        float longestAxis = Math.max(Math.abs(dx), Math.abs(dy));
        int steps = Math.max(1, (int) Math.ceil(longestAxis / MAX_STEP));
        float stepX = dx / steps;
        float stepY = dy / steps;

        for (int i = 0; i < steps; i++) {
            if (stepX != 0 && check.isFree(x + stepX, y)) {
                x += stepX;
            }
            if (stepY != 0 && check.isFree(x, y + stepY)) {
                y += stepY;
            }
        }
        return new Vector2(x, y);
    }
}
