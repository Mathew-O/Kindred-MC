package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c4gt (TRIAL ONLY, never merged): "holdkit=on" never waives the shield or the chestplate after a death. */
class KitHoldTrialTest {
    private static final long STALL = FollowUps.STALL_TICKS;

    @Test
    void offUnlessTheScenarioSaysSo() {
        assertFalse(KitHold.holdKitTrial, "off by default");
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0, 0);
        var v = hold.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 0, 0);
        assertTrue(v.deadline());
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), v.waived(), "off: waived at the deadline as before");
        assertNull(v.wouldHaveCrossed(), "off: no trial line");
    }

    @Test
    void withNoDeathNothingIsHeld() {
        var hold = new KitHold(STALL, true);
        assertSame(KitHold.Verdict.NONE, hold.pass(100, 0, true, true, 0, 0));
        assertFalse(hold.firm(), "a first crossing's gate as before");
    }

    @Test
    void neitherTheShieldNorTheChestplateIsEverWaived() {
        var hold = new KitHold(STALL, true);
        hold.pass(0, 1, true, true, 0, 0);
        for (long t = 1000; t <= 10 * KitHold.FIRM_TICKS; t += 1000) {
            var v = hold.pass(t, 1, true, true, 0, 0);
            assertEquals(List.of(), v.waived(), "nothing of the kit waived at " + t);
            assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), v.wanted(), "both still wanted at " + t);
        }
        // The shield had, the chestplate's iron stalled for longer than the stall clock: still wanted.
        var later = new KitHold(STALL, true);
        later.pass(0, 1, false, true, 0, 0);
        assertEquals(List.of(KitHold.CHESTPLATE), later.pass(5 * STALL, 1, false, true, 0, 0).wanted());
    }

    @Test
    void theFoodKeepsItsDeadlineAndTheKitIsKeptPastIt() {
        var hold = new KitHold(STALL, true);
        hold.pass(0, 1, true, true, 0, 0);
        assertTrue(hold.firm(), "the food held by the firm tier");
        assertFalse(hold.pass(KitHold.FIRM_TICKS, 1, true, true, 0, 0).deadline());
        var v = hold.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 0, 0);
        assertTrue(v.deadline(), "the food's deadline, as today");
        assertEquals(List.of(), v.waived(), "nothing of the kit with it");
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), v.wanted());
        assertFalse(hold.firm(), "the food no longer held from the gate's clocks");
        var after = hold.pass(KitHold.FIRM_TICKS + 2, 1, true, true, 0, 0);
        assertFalse(after.deadline(), "said once");
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), after.wanted());
    }

    @Test
    void wouldHaveCrossedOnceAtMainsMomentWithWhatItLacked() {
        // Main's soft clock: the shield had, no iron gained for the stall clock.
        var soft = new KitHold(STALL, true);
        soft.pass(0, 1, false, true, 0, 0);
        assertNull(soft.pass(STALL, 1, false, true, 0, 0).wouldHaveCrossed());
        assertEquals(List.of(KitHold.CHESTPLATE), soft.pass(STALL + 1, 1, false, true, 0, 0).wouldHaveCrossed());
        assertNull(soft.pass(STALL + 2, 1, false, true, 0, 0).wouldHaveCrossed(), "once a life");
        // A gain of iron restarts main's soft clock, as it did main's.
        var gaining = new KitHold(STALL, true);
        gaining.pass(0, 1, false, true, 0, 0);
        assertNull(gaining.pass(STALL / 2, 1, false, true, 0, 1).wouldHaveCrossed());
        assertNull(gaining.pass(STALL + 1, 1, false, true, 0, 1).wouldHaveCrossed());
        // With no shield main waits for it, until the firm deadline.
        var bare = new KitHold(STALL, true);
        bare.pass(0, 1, true, true, 0, 0);
        assertNull(bare.pass(2 * STALL, 1, true, true, 0, 0).wouldHaveCrossed());
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), bare.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 0, 0).wouldHaveCrossed());
        // A new death: said again for that life.
        assertNull(bare.pass(KitHold.FIRM_TICKS + 2, 1, true, true, 0, 0).wouldHaveCrossed());
        bare.pass(100_000, 2, true, true, 0, 0);
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), bare.pass(100_001 + KitHold.FIRM_TICKS, 2, true, true, 0, 0).wouldHaveCrossed());
    }

    @Test
    void hasBothOnceAndThenNothingIsWanted() {
        var hold = new KitHold(STALL, true);
        hold.pass(0, 1, true, true, 0, 0);
        assertFalse(hold.pass(50_000, 1, false, true, 0, 0).hasBoth());
        var v = hold.pass(60_000, 1, false, false, 0, 0);
        assertTrue(v.hasBoth());
        assertEquals(List.of(), v.wanted());
        assertEquals(60_000, hold.sinceOpened(60_000));
        assertFalse(hold.pass(60_001, 1, false, false, 0, 0).hasBoth(), "once a life");
        hold.reset();
        assertSame(KitHold.Verdict.NONE, hold.pass(60_002, 1, false, false, 0, 0), "over there, the trip begun");
    }
}
