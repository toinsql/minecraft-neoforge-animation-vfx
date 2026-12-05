package dev.vfxlab.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ImpactProfileTest {
    @Test
    void peaksWithinTheFirstTickAndReturnsToNeutral() {
        assertTrue(ImpactProfile.edgeFlash(0.25) > ImpactProfile.edgeFlash(0));
        assertEquals(0, ImpactProfile.edgeFlash(2.5));
        assertTrue(ImpactProfile.scale(0) < 1);
        assertTrue(ImpactProfile.scale(0.55) > 1.5);
        assertEquals(1, ImpactProfile.scale(2.25));
        assertEquals(0, ImpactProfile.kick(5));
    }

    @Test
    void waitingForTheBeatDoesNotMoveTheCamera() {
        assertEquals(0, ImpactProfile.kick(-0.25));
        assertEquals(0, ImpactProfile.edgeFlash(-0.25));
    }
}
