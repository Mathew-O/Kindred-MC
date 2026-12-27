package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c4ey1: each mob told once as it is first seen, and once as it first hurts the player. */
class MobSightingsTest {
    private final UUID zombie = new UUID(0, 1), skeleton = new UUID(0, 2);

    @Test
    void eachIsToldOnceAsSeenAndOnceAsItStrikes() {
        var on = new MobSightings();
        assertTrue(on.looks(zombie, 14, 100));
        assertFalse(on.looks(zombie, 6, 110));
        assertTrue(on.looks(skeleton, 20, 110));
        assertEquals(new MobSightings.Blow(25, 6), on.strikes(zombie, 125).orElseThrow(), "from its first sight, and as far off as at the last look");
        assertTrue(on.strikes(zombie, 140).isEmpty());
        assertEquals(2, on.seen());
        assertEquals(1, on.struckBy());
    }

    @Test
    void oneThatStrikesUnseenIsToldAsNeverSeen() {
        var on = new MobSightings();
        assertEquals(new MobSightings.Blow(-1, -1), on.strikes(skeleton, 50).orElseThrow());
        assertEquals(0, on.seen());
        assertTrue(on.looks(skeleton, 3, 60), "seen for the first time after");
        assertTrue(on.strikes(skeleton, 70).isEmpty());
        assertEquals(1, on.seen());
    }
}
