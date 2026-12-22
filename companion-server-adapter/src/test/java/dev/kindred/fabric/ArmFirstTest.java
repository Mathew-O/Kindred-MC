package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static dev.kindred.fabric.ArmFirst.Verdict.*;
import static org.junit.jupiter.api.Assertions.*;

/** F-25c6k11: after a death a weapon first, for a bounded time of daylight and within a bounded way of where it woke. */
class ArmFirstTest {
    @Test
    void withNoDeathNothingChanges() {
        var arm = new ArmFirst();
        for (long t = 0; t < 20_000; t += 20) assertEquals(NONE, arm.pass(t, 0, false, true, 0, 0));
    }

    @Test
    void afterADeathItComesFirstUntilArmedOrTheBound() {
        var arm = new ArmFirst();
        assertEquals(FIRST, arm.pass(1_000, 1, false, true, 0, 0));
        assertEquals(NONE, arm.pass(1_020, 1, true, true, 0, 0), "armed");
        var bare = new ArmFirst();
        long t = 0;
        for (; t < ArmFirst.BOUND_TICKS; t += 20) assertEquals(FIRST, bare.pass(t, 1, false, true, 0, 0));
        assertEquals(WITHOUT, bare.pass(t, 1, false, true, 0, 0));
        assertEquals(NONE, bare.pass(t + 20, 1, false, true, 0, 0), "said once, and on with its plan");
    }

    @Test
    void nightPausesItAndDoesNotStartItAgain() {
        var arm = new ArmFirst();
        for (long t = 0; t <= 3_000; t += 20) arm.pass(t, 1, false, true, 0, 0);
        assertEquals(3_000, arm.spent());
        for (long t = 3_020; t < 14_000; t += 20) assertEquals(NONE, arm.pass(t, 1, false, false, 0, 0));
        assertEquals(FIRST, arm.pass(14_000, 1, false, true, 0, 0));
        assertEquals(3_000, arm.spent());
    }

    @Test
    void aWeaponLostAgainDoesNotStartItAgainButANewDeathDoes() {
        var arm = new ArmFirst();
        for (long t = 0; t <= 5_000; t += 20) arm.pass(t, 1, false, true, 0, 0);
        arm.pass(5_020, 1, true, true, 0, 0);
        arm.pass(5_040, 1, false, true, 0, 0);
        assertEquals(5_000, arm.spent());
        assertEquals(FIRST, arm.pass(9_000, 2, false, true, 0, 0));
        assertEquals(0, arm.spent());
    }

    @Test
    void theWayIsMeasuredFromWhereItWoke() {
        var arm = new ArmFirst();
        arm.pass(0, 1, false, true, 100, -50);
        arm.pass(20, 1, false, true, 300, 300);
        assertTrue(arm.near(164, -50, true));
        assertFalse(arm.near(165, -50, true));
        assertTrue(arm.near(100, 110, false));
        assertFalse(arm.near(100, 111, false));
    }

    @Test
    void aWeaponHadAndLostStartsItInAFirstLifeAndOnlyThen() {
        var arm = new ArmFirst();
        assertEquals(NONE, arm.pass(0, 0, false, true, 0, 0), "never had one: as before");
        assertEquals(NONE, arm.pass(20, 0, true, false, 0, 0), "had one, seen by night too");
        assertEquals(FIRST, arm.pass(40, 0, false, true, 500, 500));
        assertTrue(arm.near(564, 500, true), "its way measured from where it lost it");
        assertFalse(arm.near(0, 0, false));
    }

    @Test
    void itsCostIsToldOnceForEachStart() {
        var arm = new ArmFirst();
        assertTrue(arm.cost(0).isEmpty(), "never begun");
        arm.pass(100, 1, false, true, 0, 0);
        arm.step(100, true);
        arm.pass(400, 1, false, true, 30, 40);
        arm.step(400, false);
        arm.pass(500, 1, true, true, 0, 0);
        assertEquals("400 ticks in all, 300 of daylight, 300 looking for a tree, up to 50 from where it began", arm.cost(500).orElseThrow());
        assertTrue(arm.cost(520).isEmpty(), "told");
        arm.pass(900, 2, false, true, 0, 0);
        assertTrue(arm.cost(900).isPresent(), "a new death, a new start");
    }
}
