package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c6j6: Prepare's weapon has one elapsed bound from the gate opening with none, and two moves inside it. */
class WeaponHoldTest {
    private static final long IDLE = 600, BOUND = WeaponHold.BOUND_TICKS;

    private static WeaponHold started() {
        var hold = new WeaponHold(IDLE);
        assertEquals(WeaponHold.Verdict.START, hold.pass(100, 0, false));
        return hold;
    }

    @Test
    void itGoesOnWithoutAtTheBoundAndNotBefore() {
        var hold = started();
        assertEquals(WeaponHold.Verdict.NONE, hold.pass(100 + BOUND - 1, 0, false));
        assertFalse(hold.over());
        assertEquals(WeaponHold.Verdict.THROUGH, hold.pass(100 + BOUND, 0, false));
        assertTrue(hold.over());
        assertEquals(WeaponHold.Verdict.NONE, hold.pass(100 + BOUND + 1, 0, false), "said once");
    }

    @Test
    void neitherProgressNorAMoveNorAWeaponLostAgainRestartsIt() {
        var hold = started();
        for (long t = 200; t < 100 + BOUND; t += 20) {
            hold.move(t, t % 2000 > 700);
            assertEquals(WeaponHold.Verdict.NONE, hold.pass(t, 0, t > 9_000 && t < 12_000));
        }
        assertEquals(WeaponHold.Verdict.THROUGH, hold.pass(100 + BOUND, 0, false));
    }

    @Test
    void armedItNeverStarts() {
        var hold = new WeaponHold(IDLE);
        for (long t = 0; t < 3 * BOUND; t += 1000) assertEquals(WeaponHold.Verdict.NONE, hold.pass(t, 0, true));
        assertFalse(hold.over());
        assertFalse(hold.move(3 * BOUND, true));
    }

    @Test
    void aNewDeathOrTheCrossingStartsItAgain() {
        var hold = started();
        hold.pass(100 + BOUND, 0, false);
        assertEquals(WeaponHold.Verdict.START, hold.pass(30_000, 1, false), "a new death, a new clock");
        assertFalse(hold.over());
        assertEquals(WeaponHold.Verdict.NONE, hold.pass(30_000 + BOUND - 1, 1, false));
        hold.reset();
        assertEquals(WeaponHold.Verdict.START, hold.pass(60_000, 1, false), "back from the Nether: its gate anew");
    }

    @Test
    void itMovesTwiceAtMostAndOnlyWhenIdle() {
        var hold = started();
        assertFalse(hold.move(200, true));
        assertFalse(hold.move(700, false), "work here: not idle");
        assertFalse(hold.move(720, true));
        assertFalse(hold.move(720 + IDLE, true));
        assertTrue(hold.move(721 + IDLE, true));
        assertFalse(hold.move(5_000, true));
        assertTrue(hold.move(5_001 + IDLE, true));
        assertEquals(WeaponHold.MOVES, hold.moves());
        assertFalse(hold.move(10_000, true));
        assertFalse(hold.move(20_000, true), "no third");
        assertEquals(WeaponHold.Verdict.THROUGH, hold.pass(100 + BOUND, 0, false), "the moves cost the bound nothing");
    }

    @Test
    void aLookThatFindsNothingDoesNotStartItsIdleTimeAfresh() {
        var hold = started();
        int moved = 0;
        // Idle 580 of every 600 ticks, then a look that gives a task: counted on end it never passes 600.
        for (long t = 200; t < 5_000; t += 20) if (hold.move(t, t % 600 != 0)) moved++;
        assertEquals(WeaponHold.MOVES, moved);
    }
}
