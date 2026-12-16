package entities;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for {@link Trap}: touching the player and hurting only once per cycle. */
class TrapTest {

    @Test
    void detectsOnlyPositiveAreaHitboxIntersections() {
        Trap trap = new Trap(10, 20, 32, 32);

        assertTrue(trap.overlaps(20, 30, 8, 8));
        assertFalse(trap.overlaps(42, 20, 8, 8));
        assertFalse(trap.overlaps(10, 20, 0, 8));
    }

    @Test
    void damagesOncePerActivationAndCanActivateAfterReset() {
        Trap trap = new Trap(0, 0, 32, 32);
        assertFalse(trap.update(0, 1, 1, 8, 8, true));
        assertFalse(trap.update(0.2f, 1, 1, 8, 8, false));
        assertTrue(trap.update(0, 1, 1, 8, 8, true));
        assertFalse(trap.update(0.5f, 1, 1, 8, 8, true));

        trap.reset();
        assertFalse(trap.update(0, 1, 1, 8, 8, true));
        assertTrue(trap.update(0.2f, 1, 1, 8, 8, true));
    }
}
