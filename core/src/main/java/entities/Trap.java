package entities;

/**
 * A hidden spike trap. When the player gets close, the spikes come up, stay
 * up for a moment, then go back down. While the spikes are fully up, they can
 * hurt the player once. After that the trap waits a bit before it can fire again.
 *
 * <p>The trap is always in one of four states: HIDDEN, RISE, OUT, FALL.</p>
 *
 * @author Zarifa
 */
public final class Trap extends GameObject {
    // How long each part of the cycle takes, in seconds.
    private static final float WAIT_TIME = 1.2f;        // hidden time before it can fire again
    private static final float RISE_FRAME_TIME = 0.08f; // the rise animation has 2 frames
    private static final float OUT_TIME = 0.8f;         // spikes stay fully up
    private static final float FALL_FRAME_TIME = 0.2f;  // the fall animation has 3 frames

    // The player triggers the trap when this many pixels away from it.
    private static final float TRIGGER_DISTANCE = 25f;

    /** Lifecycle states of a spike trap. */
    private enum State { HIDDEN, RISE, OUT, FALL }

    private State state = State.HIDDEN;
    private float stateTime;     // seconds spent in the current state
    private float waitLeft;      // seconds left before the trap can fire again
    private boolean hitThisCycle;

    /**
     * Creates a spike trap covering the given world rectangle.
     *
     * @param x      bottom-left x-coordinate in world pixels
     * @param y      bottom-left y-coordinate in world pixels
     * @param width  trap width in pixels
     * @param height trap height in pixels
     */
    public Trap(float x, float y, float width, float height) {
        super(x, y, width, height);
    }

    /**
     * Same as {@link #overlaps(float, float, float, float)}, but expands the trap
     * bounds by {@code extra} pixels on every side.
     *
     * @param px    player hitbox bottom-left x-coordinate
     * @param py    player hitbox bottom-left y-coordinate
     * @param pw    player hitbox width
     * @param ph    player hitbox height
     * @param extra trigger padding added on each side, in pixels
     * @return {@code true} if the padded rectangle overlaps the player hitbox
     */
    private boolean overlaps(float px, float py, float pw, float ph, float extra) {
        return px < x + width + extra && px + pw > x - extra
            && py < y + height + extra && py + ph > y - extra;
    }

    /**
     * Returns which sprite frame of {@code trap_spikes.png} to draw ({@code 0..3},
     * where {@code 3} is fully extended), or {@code -1} when hidden.
     *
     * @return frame index in {@code 0..3}, or {@code -1} if nothing should be drawn
     */
    int frameIndex() {
        if (state == State.HIDDEN) return -1;
        if (state == State.OUT) return 3;
        if (state == State.RISE) return 1 + (int) (stateTime / RISE_FRAME_TIME); // frames 1, 2
        return 2 - (int) (stateTime / FALL_FRAME_TIME);                          // frames 2, 1, 0
    }

    /**
     * Moves the trap forward by one frame.
     *
     * @param dt          seconds since the last frame
     * @param px          player hitbox x
     * @param py          player hitbox y
     * @param pw          player hitbox width
     * @param ph          player hitbox height
     * @param playerAlive a dead player cannot be hurt
     * @return true if the trap hurt the player in this frame
     */
    public boolean update(float dt, float px, float py, float pw, float ph, boolean playerAlive) {
        if (state == State.HIDDEN) {
            waitLeft = Math.max(0, waitLeft - dt);
            if (waitLeft == 0 && overlaps(px, py, pw, ph, TRIGGER_DISTANCE)) {
                changeState(State.RISE);
                hitThisCycle = false;
            }
            return false;
        }

        stateTime += dt;
        boolean hitPlayer = false;

        if (state == State.RISE && stateTime >= 2 * RISE_FRAME_TIME) {
            changeState(State.OUT);
        }

        if (state == State.OUT) {
            // Only hurt the player once per cycle.
            if (playerAlive && !hitThisCycle && overlaps(px, py, pw, ph)) {
                hitThisCycle = true;
                hitPlayer = true;
            }
            if (stateTime >= OUT_TIME) {
                changeState(State.FALL);
            }
        }

        if (state == State.FALL && stateTime >= 3 * FALL_FRAME_TIME) {
            changeState(State.HIDDEN);
            waitLeft = WAIT_TIME;
        }
        return hitPlayer;
    }

    /**
     * Switches the trap to {@code newState} and resets {@code stateTime} to {@code 0}.
     *
     * @param newState next lifecycle state
     */
    private void changeState(State newState) {
        state = newState;
        stateTime = 0;
    }
}
