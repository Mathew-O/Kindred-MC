package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: checks when an AI player is too worn down to go for a blaze, with the fire still on it counted.
 *
 * Technical: {@link BlazeWorn} (F-25c4fh), by the fights it was drawn from.
 */
class BlazeWornTest {
    @Test
    void theFireToComeCountsAsTaken() {
        assertEquals(6.9f, BlazeWorn.counted(9.9f, 60, false), 0.001f);
        assertEquals(6.9f, BlazeWorn.counted(9.9f, 41, false), 0.001f); // Rounded up.
        assertEquals(20f, BlazeWorn.counted(20f, -20, false), 0.001f); // Vanilla's fire ticks are below nought when not alight.
        assertEquals(9.9f, BlazeWorn.counted(9.9f, 60, true), 0.001f);
    }

    @Test
    void underTwelveCountedItHealsFirst() {
        assertTrue(BlazeWorn.begins(6.9f, true, false, true, false));
        assertTrue(BlazeWorn.begins(11.9f, true, false, true, false));
        assertFalse(BlazeWorn.begins(12f, true, false, true, false));
        assertFalse(BlazeWorn.begins(6.9f, false, false, true, false), "no blaze in sight");
        assertFalse(BlazeWorn.begins(6.9f, true, false, true, true), "its fire takes nothing");
    }

    @Test
    void oneInReachIsStruckUnlessItsFightWouldBeBrokenOff() {
        assertFalse(BlazeWorn.begins(6.9f, true, true, true, false));
        assertTrue(BlazeWorn.strikes(6.9f, true, true));
        assertTrue(BlazeWorn.begins(5.9f, true, true, true, false));
        assertFalse(BlazeWorn.strikes(5.9f, true, true));
        assertFalse(BlazeWorn.strikes(11f, false, true));
        assertFalse(BlazeWorn.strikes(11f, true, false), "it can't heal: out of its sight first");
        assertTrue(BlazeWorn.begins(11f, true, true, false, false));
    }

    @Test
    void aRestEndsOnceABlazeSeesItAndThereIsSomethingToDo() {
        assertTrue(BlazeWorn.endsRest(true, true, "Take cover from blaze", "native_wait", "Rest behind cover from blaze"));
        assertFalse(BlazeWorn.endsRest(true, false, "Take cover from blaze", "native_wait", "Rest behind cover from blaze"));
        assertFalse(BlazeWorn.endsRest(true, true, "Rest behind cover from blaze", "native_wait", "Rest behind cover from blaze"));
        assertFalse(BlazeWorn.endsRest(true, true, "Take cover from blaze", "native_goto", "Withdraw out of the blaze's sight"));
        assertFalse(BlazeWorn.endsRest(false, true, "Take cover from blaze", "native_wait", "Rest behind cover from blaze"));
    }

    @Test
    void itsWalkGoesOnAlightOnlyWhereNothingBurnsAhead() {
        BlazeWorn.Burns east = (x, y, z) -> x == 1 && y == 64 && z == 0;
        assertFalse(BlazeWorn.wayClear(0.5, 64, 0.5, 0.2, 0, east));
        assertTrue(BlazeWorn.wayClear(0.5, 64, 0.5, -0.2, 0, east));
        assertTrue(BlazeWorn.wayClear(0.5, 64, 0.5, 0, 0, east));
        assertFalse(BlazeWorn.wayClear(0.5, 64, 0.5, 0.2, 0, (x, y, z) -> x == 1 && y == 63), "magma or lava under its next step");
    }

    @Test
    void aMealIsBrokenOffOnlyWhileMuchOfItIsLeft() {
        assertTrue(BlazeWorn.mealBreaksOff(true, 32));
        assertTrue(BlazeWorn.mealBreaksOff(true, 9));
        assertFalse(BlazeWorn.mealBreaksOff(true, 8));
        assertFalse(BlazeWorn.mealBreaksOff(true, 0), "none under way");
        assertFalse(BlazeWorn.mealBreaksOff(false, 32));
    }

    @Test
    void aFightIsBrokenOffUnderSixCountedWithNoneInReach() {
        assertTrue(BlazeWorn.breaksOff(5.9f, false));
        assertFalse(BlazeWorn.breaksOff(6f, false));
        assertFalse(BlazeWorn.breaksOff(5.9f, true));
    }
}
