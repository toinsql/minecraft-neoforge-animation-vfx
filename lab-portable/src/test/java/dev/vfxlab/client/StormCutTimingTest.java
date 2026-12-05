package dev.vfxlab.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class StormCutTimingTest {
    @Test
    void retractionCatchesTheFrontBeforeTheNextWindup() {
        int life = StormCutTiming.RETURN_LIFE;
        assertEquals(1, StormCutTiming.head(3));
        assertEquals(0, StormCutTiming.tail(3, life));
        assertTrue(StormCutTiming.tail(6, life) > 0);
        assertTrue(StormCutTiming.tail(8, life) > StormCutTiming.tail(6, life));
        assertEquals(1, StormCutTiming.tail(life, life));
        assertEquals(0, StormCutTiming.opacity(life, life));
    }

    @Test
    void fadesBothEdgesWithoutDimmingTheCore() {
        double tail = 0.35;
        double head = 0.8;
        assertEquals(0, StormCutTiming.edge(tail, tail, head));
        assertEquals(0, StormCutTiming.edge(head, tail, head));
        assertEquals(1, StormCutTiming.edge(0.55, tail, head));
    }
}
