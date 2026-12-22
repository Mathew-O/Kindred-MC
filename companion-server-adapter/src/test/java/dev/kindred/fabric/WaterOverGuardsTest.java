package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a player climbing for water opens the water over its head only with a bucket to fill, a block to put
 * back, its breath full and at least half its health.
 *
 * Technical: F-25c4dz. {@link WaterOverGuard.met}. In the campaign the water fetch is not reached under
 * half health (below 10 it rests to heal first, or, with no food and hungry, climbs for food), so the health guard is
 * defensive, and tested here rather than in the fixture.
 */
class WaterOverGuardsTest {
    @Test
    void anEmptyBucketFullAirAndHalfItsHealthOrMore() {
        assertTrue(WaterOverGuard.met(true, true, 300, 300, 20, 20));
        assertTrue(WaterOverGuard.met(true, true, 300, 300, 10, 20), "half exactly");
    }

    @Test
    void underHalfHealthShortOfBreathOrNoBucketItKeepsAway() {
        assertFalse(WaterOverGuard.met(true, true, 300, 300, 9.5f, 20), "under half health");
        assertFalse(WaterOverGuard.met(true, true, 299, 300, 20, 20), "short of breath");
        assertFalse(WaterOverGuard.met(false, true, 300, 300, 20, 20), "no empty bucket");
        assertFalse(WaterOverGuard.met(true, false, 300, 300, 20, 20), "nothing placeable to put back: not opened at all");
    }
}
