package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: with a hoglin after it behind blaze cover, it seals itself in only when the blocks can all be set before
 * the hoglin is on it; otherwise it goes two up if the blaze could not see it there and there is time; otherwise it does
 * what it does for a hoglin.
 *
 * Technical: F-25c6p9 commit 1, the lead's "is there time" rule.
 */
class HoglinUnderFireTest {
    @Test
    void sealsOnlyWithTheTimeAndTheBlocks() {
        // 16 off: on it in 70 ticks; 8 cells take 48, and 70 is more than a quarter over 48.
        assertEquals(HoglinUnderFire.Way.SEAL, HoglinUnderFire.choose(8, 64, 16, true, true, true).way());
        // 14 off: on it in 60 ticks, just a quarter over 48.
        assertEquals(HoglinUnderFire.Way.SEAL, HoglinUnderFire.choose(8, 64, 14, true, true, true).way());
        // 12 off: on it in 50 ticks: time for 48, but not a quarter to spare.
        assertEquals(HoglinUnderFire.Way.UP, HoglinUnderFire.choose(8, 64, 12, true, true, true).way());
        // 7.2 off (HURT's): on it in 26 ticks; the seal's 48 do not fit, the climb's 23 do.
        assertEquals(HoglinUnderFire.Way.UP, HoglinUnderFire.choose(8, 64, 7.2, true, true, true).way());
        // Too few blocks for the cells.
        assertEquals(HoglinUnderFire.Way.UP, HoglinUnderFire.choose(6, 5, 16, true, true, true).way());
    }

    @Test
    void upOnlyHiddenWithFootingAndTime() {
        // Two up where the blaze, where it last saw it, would see it: what main does (taken out after counts 2 and 3).
        var seen = HoglinUnderFire.choose(6, 64, 8, true, false, true);
        assertEquals(HoglinUnderFire.Way.DEFEND, seen.way());
        assertTrue(seen.why().contains("would see it"));
        assertEquals(HoglinUnderFire.Way.DEFEND, HoglinUnderFire.choose(6, 64, 8, false, true, true).way());
        assertEquals(HoglinUnderFire.Way.DEFEND, HoglinUnderFire.choose(6, 64, 8, true, true, false).way());
        // 4.8 off (SEAL run 1's second choice): on it in 14 ticks, too soon for a climb of 23.
        assertEquals(HoglinUnderFire.Way.DEFEND, HoglinUnderFire.choose(6, 64, 4.8, true, true, true).way());
        // 6.6 off: 23 ticks, just time.
        assertEquals(HoglinUnderFire.Way.UP, HoglinUnderFire.choose(6, 64, 6.6, true, true, true).way());
    }

    @Test
    void withNoBlocksWhatItDoesForAHoglin() {
        var choice = HoglinUnderFire.choose(6, 0, 30, true, true, true);
        assertEquals(HoglinUnderFire.Way.DEFEND, choice.way());
        assertEquals("no blocks", choice.why());
    }

    @Test
    void theClimbIsKeptFromAFightOnlyWhileItGains() {
        assertTrue(HoglinUnderFire.climbHeld(true, true, false, 0, false));
        assertTrue(HoglinUnderFire.climbHeld(true, true, false, 29, false));
        // No block higher in 30 ticks, or a hit on the way: F-25c6i5's rule again.
        assertFalse(HoglinUnderFire.climbHeld(true, true, false, 30, false));
        assertFalse(HoglinUnderFire.climbHeld(true, true, false, 0, true));
        // At its height, or the choice over, the line is dead.
        assertFalse(HoglinUnderFire.climbHeld(true, true, true, 0, false));
        assertFalse(HoglinUnderFire.climbHeld(false, true, false, 0, false));
        // Only the hoglin it was chosen for.
        assertFalse(HoglinUnderFire.climbHeld(true, false, false, 0, false));
    }

    @Test
    void theBlazeSeenDuringTheLookOutOpensTheFootOrPutsTheHeadBack() {
        // Cobblestone with a stone pickaxe (hardness 2, speed 4): 15 ticks, opened at once.
        assertEquals(15, HoglinUnderFire.breakTicks(2, 4, true));
        assertEquals(HoglinUnderFire.Seen.OPEN_FOOT, HoglinUnderFire.onBlazeSeen(15, false));
        // Cobblestone by hand (speed 1, no harvest): 200 ticks, put back.
        assertEquals(200, HoglinUnderFire.breakTicks(2, 1, false));
        assertEquals(HoglinUnderFire.Seen.RECLOSE, HoglinUnderFire.onBlazeSeen(200, false));
        // Put back once already: out whatever it sees.
        assertEquals(HoglinUnderFire.Seen.OPEN_FOOT, HoglinUnderFire.onBlazeSeen(200, true));
        assertEquals(HoglinUnderFire.Seen.OPEN_FOOT, HoglinUnderFire.onBlazeSeen(40, false));
    }

    @Test
    void aSealOpensAnotherSideThanTheOnePutBackElseThatOneAgain() {
        assertEquals("west", HoglinUnderFire.sideToOpen(java.util.List.of("east", "west"), "east"));
        assertEquals("east", HoglinUnderFire.sideToOpen(java.util.List.of("east", "west"), null));
        // The side put back is its only one (the others natural wall): that one again, never none.
        assertEquals("east", HoglinUnderFire.sideToOpen(java.util.List.of("east"), "east"));
        assertEquals(null, HoglinUnderFire.sideToOpen(java.util.List.<String>of(), "east"));
    }

    @Test
    void theHoldUpThereEndsAsTheSealsDoesOrOnTwoBlows() {
        assertEquals(null, HoglinUnderFire.upHoldEnds(299, Long.MIN_VALUE, 50));
        assertTrue(HoglinUnderFire.upHoldEnds(300, Long.MIN_VALUE, 50).startsWith("no hoglin"));
        // Two blows 100 ticks apart end it; 101 apart do not.
        assertTrue(HoglinUnderFire.upHoldEnds(10, 400, 500).startsWith("struck twice"));
        assertEquals(null, HoglinUnderFire.upHoldEnds(10, 400, 501));
    }

    @Test
    void theHoglinsArrivalIsItsDistanceLessItsStrikeAtItsPace() {
        assertEquals(20, HoglinUnderFire.arrives(6));
        assertEquals(0, HoglinUnderFire.arrives(1.5));
    }
}
