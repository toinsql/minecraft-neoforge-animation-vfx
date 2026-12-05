package dev.vfxlab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EffectTimelineTest {
    @Test
    void playsEachImpactExactlyOnceDespiteSkippedTicks() {
        for (EffectTimeline cue : EffectTimeline.values()) {
            assertTrue(cue.launch <= cue.impact && cue.impact <= cue.decay && cue.decay < cue.end);
            int impacts = 0;
            long previous = -1;
            for (long age = 0; age < cue.end; age += 3) {
                if (cue.shouldPlayImpact(previous, age)) impacts++;
                previous = age;
                assertFalse(cue.expired(age));
            }
            assertEquals(1, impacts);
            assertTrue(cue.expired(cue.end));
        }
    }

    @Test
    void playsLateImpactWithinWindowAndSkipsStaleImpact() {
        for (EffectTimeline cue : EffectTimeline.values()) {
            assertTrue(cue.shouldPlayImpact(-1, cue.impact + 3));
            assertFalse(cue.shouldPlayImpact(-1, cue.impact + 4));
            assertFalse(cue.shouldPlayImpact(cue.impact, cue.impact + 1));
        }
    }

    @Test
    void interpolatesAndClampsPhaseProgress() {
        assertEquals(0, EffectTimeline.progress(-2, 0, 8));
        assertEquals(0.5, EffectTimeline.progress(4, 0, 8));
        assertEquals(1, EffectTimeline.progress(9, 0, 8));
    }
}
