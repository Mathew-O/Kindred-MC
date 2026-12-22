package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6j6: the weapon give-up's clocks. */
class WeaponHoldTest {
    private static final long IDLE = 600, STALL = 12_000, LOOK = 3_600;

    private static WeaponHold hold() {
        return new WeaponHold(IDLE, STALL, LOOK);
    }

    @Test
    void anEmptyChainMovesAfterTheIdleClockThenGoesThroughAfterTwoMoves() {
        var h = hold();
        assertEquals(WeaponHold.Verdict.NONE, h.pass(0, false, true, 0));
        assertEquals(WeaponHold.Verdict.NONE, h.pass(IDLE, false, true, 0));
        assertEquals(WeaponHold.Verdict.MOVE, h.pass(IDLE + 1, false, true, 0));
        assertEquals("nothing toward a weapon to be had here", h.why());
        assertEquals(1, h.moves());
        assertEquals(WeaponHold.Verdict.NONE, h.pass(IDLE + 2, false, true, 0), "the idle clock starts again after a move");
        assertEquals(WeaponHold.Verdict.MOVE, h.pass(2 * IDLE + 3, false, true, 0));
        assertEquals(WeaponHold.Verdict.NONE, h.pass(2 * IDLE + 4, false, true, 0));
        assertEquals(WeaponHold.Verdict.THROUGH, h.pass(3 * IDLE + 5, false, true, 0));
        assertTrue(h.over());
        assertEquals(WeaponHold.Verdict.NONE, h.pass(10 * IDLE, false, true, 0), "given up once");
    }

    @Test
    void aLookTheChainStillOffersKeepsItFromGivingUpIdle() {
        var h = hold();
        for (long t = 0; t <= STALL; t += 20) {
            assertEquals(WeaponHold.Verdict.NONE, h.pass(t, false, false, 0), "a task offered at " + t);
        }
        assertEquals(0, h.moves());
    }

    @Test
    void stepsWithNoMakingsGainStallAfterTheStallClockThenEachPlaceGetsItsLook() {
        var h = hold();
        assertEquals(WeaponHold.Verdict.NONE, h.pass(0, false, false, 0));
        assertEquals(WeaponHold.Verdict.NONE, h.pass(STALL, false, false, 0));
        assertEquals(WeaponHold.Verdict.MOVE, h.pass(STALL + 1, false, false, 0));
        assertEquals("its weapon's makings have stalled", h.why());
        assertEquals(WeaponHold.Verdict.NONE, h.pass(STALL + 1 + LOOK, false, false, 0));
        assertEquals(WeaponHold.Verdict.MOVE, h.pass(STALL + 2 + LOOK, false, false, 0));
        assertEquals(WeaponHold.Verdict.THROUGH, h.pass(STALL + 3 + 2 * LOOK, false, false, 0));
    }

    @Test
    void anyMakingsGainRestartsTheStallClock() {
        var h = hold();
        h.pass(0, false, false, 0);
        assertEquals(WeaponHold.Verdict.NONE, h.pass(STALL - 10, false, false, 4), "a log: gain");
        assertEquals(WeaponHold.Verdict.NONE, h.pass(2 * STALL - 20, false, false, 4));
        assertEquals(WeaponHold.Verdict.MOVE, h.pass(2 * STALL, false, false, 4));
    }

    @Test
    void armedOrAResetStartsAgain() {
        var h = hold();
        h.pass(0, false, true, 0);
        h.pass(IDLE + 1, false, true, 0);
        assertEquals(1, h.moves());
        assertEquals(WeaponHold.Verdict.NONE, h.pass(IDLE + 2, true, true, 0));
        assertEquals(0, h.moves(), "a weapon in hand: from the start");
        for (long t = 0; t < 10 * IDLE && !h.over(); t += 20) h.pass(t, false, true, 0);
        assertTrue(h.over());
        assertEquals(WeaponHold.MOVES, h.moves());
        h.reset();
        assertFalse(h.over(), "reopen(NETHER_TRIP): a new trip");
        assertEquals(0, h.moves());
    }
}
