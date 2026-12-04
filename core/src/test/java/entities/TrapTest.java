package entities;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for the collision and cooldown rules of {@link Trap}. */
class TrapTest {

    @Test
    void rejectsInvalidTrapDimensionsAndCooldown() {
        assertThrows(IllegalArgumentException.class,
            () -> new Trap(0, 0, 0, 32, 1));
        assertThrows(IllegalArgumentException.class,
            () -> new Trap(0, 0, 32, 32, 0));
    }

    @Test
    void detectsOnlyPositiveAreaHitboxIntersections() {
        Trap trap = new Trap(10, 20, 32, 32, 1);

        assertTrue(trap.overlaps(20, 30, 8, 8));
        assertFalse(trap.overlaps(42, 20, 8, 8));
        assertFalse(trap.overlaps(10, 20, 0, 8));
    }

    @Test
    void damagesOncePerActivationAndCanActivateAfterReset() {
        Trap trap = new Trap(0, 0, 32, 32, 1);
        assertFalse(trap.update(0, 1, 1, 8, 8, true));
        assertFalse(trap.update(0.2f, 1, 1, 8, 8, false));
        assertTrue(trap.update(0, 1, 1, 8, 8, true));
        assertFalse(trap.update(0.5f, 1, 1, 8, 8, true));

        trap.reset();
        assertFalse(trap.update(0, 1, 1, 8, 8, true));
        assertTrue(trap.update(0.2f, 1, 1, 8, 8, true));
    }

}
