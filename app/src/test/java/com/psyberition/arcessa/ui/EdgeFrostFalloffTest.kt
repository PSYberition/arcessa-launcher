package com.psyberition.arcessa.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EdgeFrostFalloffTest {
    @Test fun falloffIsZeroAtRestingEdgeAndOneAtScreenEdge() {
        assertEquals(0f, frostFalloff(0f), 1e-6f)
        assertEquals(1f, frostFalloff(1f), 1e-6f)
    }

    @Test fun falloffIsClampedOutsideUnitRange() {
        assertEquals(0f, frostFalloff(-1f), 0f)
        assertEquals(1f, frostFalloff(2f), 0f)
    }

    @Test fun falloffRisesMonotonically() {
        var prev = frostFalloff(0f)
        for (i in 1..100) {
            val v = frostFalloff(i / 100f)
            assertTrue("not monotonic at $i", v >= prev)
            prev = v
        }
    }

    @Test fun falloffStartsSubtleNearRestingCards() {
        // Halfway from the resting edge the frost is still well below half strength.
        assertTrue(frostFalloff(0.5f) < 0.3f)
        // Near the resting edge the slope is gentler than near the screen edge.
        val nearRest = frostFalloff(0.1f) - frostFalloff(0f)
        val nearEdge = frostFalloff(1f) - frostFalloff(0.9f)
        assertTrue(nearRest < nearEdge)
    }

    @Test fun intensityIsZeroAtAndBeyondTheRestingEdge() {
        val active = 60f
        assertEquals(0f, edgeIntensity(active, active), 0f)
        assertEquals(0f, edgeIntensity(active + 40f, active), 0f)
        assertEquals(1f, edgeIntensity(0f, active), 0f)
        assertTrue(edgeIntensity(active * 0.9f, active) < 0.1f)
    }

    @Test fun intensityHandlesEmptyActiveZone() {
        assertEquals(0f, edgeIntensity(0f, 0f), 0f)
        assertEquals(0f, edgeIntensity(5f, -3f), 0f)
    }
}
