package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c6k7: the Nether trip's kit after a death; F-25c4gt: neither the shield nor the iron chestplate is ever given up. */
class KitHoldTest {
    private static final long STALL = FollowUps.STALL_TICKS;

    @Test
    void withNoDeathItWantsNothingAndHoldsNothing() {
        var hold = new KitHold(STALL);
        assertSame(KitHold.Verdict.NONE, hold.pass(100, 0, true, true, 0, 0));
        assertFalse(hold.firm(), "a first crossing's gate as before");
    }

    @Test
    void afterADeathItWantsTheShieldAndTheChestplate() {
        var hold = new KitHold(STALL);
        var v = hold.pass(1000, 1, true, true, 0, 0);
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), v.wanted());
        assertTrue(hold.firm());
        assertEquals(List.of(KitHold.CHESTPLATE), hold.pass(1001, 1, false, true, 1, 0).wanted(), "the shield made");
    }

    /** F-25c4gt: no firm deadline and no stall clock for the two pieces, gains or none. */
    @Test
    void neitherTheShieldNorTheChestplateIsEverGivenUp() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0, 0);
        for (long t = 1000; t <= 10 * KitHold.FIRM_TICKS; t += 1000) {
            assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), hold.pass(t, 1, true, true, 0, 0).wanted(), "both still wanted at " + t);
        }
        // The shield had, the chestplate's iron stalled far longer than the old clock.
        var stalled = new KitHold(STALL);
        stalled.pass(0, 1, false, true, 0, 0);
        assertEquals(List.of(KitHold.CHESTPLATE), stalled.pass(5 * STALL, 1, false, true, 0, 0).wanted());
        assertEquals(List.of(KitHold.CHESTPLATE), stalled.pass(3 * KitHold.FIRM_TICKS, 1, false, true, 0, 0).wanted());
    }

    /** The trip's food keeps its deadline: said once, the kit still wanted with it, and the food no longer held after. */
    @Test
    void theFoodsDeadlineIsWhereItWasAndTheKitIsKeptPastIt() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0, 0);
        assertTrue(hold.firm(), "the food held from the gate's clocks");
        // A shield made late and ore still coming: the deadline counts from the gate's opening all the same.
        hold.pass(KitHold.FIRM_TICKS - 100, 1, false, true, 0, 3);
        assertFalse(hold.pass(KitHold.FIRM_TICKS, 1, false, true, 0, 5).deadline());
        var v = hold.pass(KitHold.FIRM_TICKS + 1, 1, false, true, 0, 7);
        assertTrue(v.deadline(), "36,000 from the gate's opening");
        assertTrue(v.why().contains("still held"), v.why());
        assertEquals(List.of(KitHold.CHESTPLATE), v.wanted(), "the chestplate not given up with the food");
        assertFalse(hold.firm(), "the food no longer held");
        var after = hold.pass(KitHold.FIRM_TICKS + 2, 1, false, true, 0, 7);
        assertFalse(after.deadline(), "said once");
        assertEquals(List.of(KitHold.CHESTPLATE), after.wanted());
    }

    @Test
    void anotherDeathStartsItAgainAndTheCrossingEndsIt() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0, 0);
        hold.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 0, 0);
        assertFalse(hold.firm());
        var again = hold.pass(50_000, 2, true, true, 0, 0);
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), again.wanted(), "a new death, a new re-arm");
        assertTrue(hold.firm(), "its food held again from the new death");
        hold.reset();
        assertFalse(hold.firm(), "over there: ended");
        assertSame(KitHold.Verdict.NONE, hold.pass(50_001, 2, true, true, 0, 0), "not again until another death");
    }

    @Test
    void aFirstLifeIsAsBefore() {
        var hold = new KitHold(STALL);
        for (long t = 0; t <= KitHold.FIRM_TICKS + 1000; t += 1000) {
            assertSame(KitHold.Verdict.NONE, hold.pass(t, 0, t < 20_000, true, 0, (int) (t / 1000)));
            assertFalse(hold.firm());
        }
    }

    /** Its acting line: once a life, at the pass the old clocks would have let it go, with what it lacked then. */
    @Test
    void wouldHaveCrossedIsSaidOnceAtTheOldClocksMoment() {
        // The old chestplate clock: from the shield's coming, no iron gained for its stall.
        var soft = new KitHold(STALL);
        soft.pass(0, 1, false, true, 0, 0);
        assertNull(soft.pass(STALL, 1, false, true, 0, 0).wouldHaveCrossed());
        assertEquals(List.of(KitHold.CHESTPLATE), soft.pass(STALL + 1, 1, false, true, 0, 0).wouldHaveCrossed());
        assertNull(soft.pass(STALL + 2, 1, false, true, 0, 0).wouldHaveCrossed(), "once a life");
        assertNull(soft.pass(KitHold.FIRM_TICKS + 1, 1, false, true, 0, 0).wouldHaveCrossed(), "not again at the deadline");
        // Its clock begins with the shield, and ore mined restarts it as an ingot does.
        var late = new KitHold(STALL);
        late.pass(0, 1, true, true, 0, 0);
        assertNull(late.pass(STALL + 1, 1, true, true, 0, 0).wouldHaveCrossed(), "no shield yet: the old clock waited for it, to its deadline");
        late.pass(20_000, 1, false, true, 0, 0);
        assertNull(late.pass(20_000 + STALL / 2, 1, false, true, 0, 4).wouldHaveCrossed());
        assertNull(late.pass(20_000 + STALL + 1, 1, false, true, 0, 4).wouldHaveCrossed(), "four raw iron since: a gain");
        assertEquals(List.of(KitHold.CHESTPLATE), late.pass(KitHold.FIRM_TICKS + 1, 1, false, true, 0, 4).wouldHaveCrossed(), "the old firm deadline first");
        // The old firm deadline, with neither.
        var bare = new KitHold(STALL);
        bare.pass(0, 1, true, true, 0, 0);
        assertNull(bare.pass(KitHold.FIRM_TICKS, 1, true, true, 0, 0).wouldHaveCrossed());
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), bare.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 0, 0).wouldHaveCrossed());
        // Another death: once more for that life.
        bare.pass(100_000, 2, true, true, 0, 0);
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), bare.pass(100_001 + KitHold.FIRM_TICKS, 2, true, true, 0, 0).wouldHaveCrossed());
        // With both had there is nothing to say.
        var made = new KitHold(STALL);
        made.pass(0, 1, false, false, 0, 0);
        assertNull(made.pass(KitHold.FIRM_TICKS + 1, 1, false, false, 0, 0).wouldHaveCrossed());
    }

    @Test
    void hasBothIsSaidOnceALife() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0, 0);
        assertFalse(hold.pass(50_000, 1, false, true, 0, 0).hasBoth());
        var v = hold.pass(60_000, 1, false, false, 0, 0);
        assertTrue(v.hasBoth());
        assertEquals(List.of(), v.wanted(), "nothing wanted: the gate opens");
        assertEquals(60_000, hold.sinceOpened(60_000));
        assertFalse(hold.pass(60_001, 1, false, false, 0, 0).hasBoth(), "once a life");
        hold.pass(70_000, 2, true, true, 0, 0);
        assertTrue(hold.pass(71_000, 2, false, false, 0, 0).hasBoth(), "again after another death");
        assertEquals("a shield", KitHold.words(KitHold.SHIELD));
        assertEquals("an iron chestplate", KitHold.words(KitHold.CHESTPLATE));
    }

    @Test
    void theFirmClockStandsWhileTheShieldIsPassedOverForWantOfDay() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0, 0);
        hold.pass(1000, 1, true, true, 0, 0);
        hold.passOver();
        // A night of it, asked again at each pass: none of it counts.
        for (long t = 1100; t <= 11_000; t += 100) {
            assertFalse(hold.pass(t, 1, true, true, 0, 0).deadline());
            if (t < 11_000) hold.passOver();
        }
        assertFalse(hold.pass(10_000 + KitHold.FIRM_TICKS, 1, true, true, 0, 0).deadline(), "ten thousand ticks passed over");
        assertTrue(hold.pass(10_001 + KitHold.FIRM_TICKS, 1, true, true, 0, 0).deadline(), "and then its deadline");
    }

    @Test
    void aDeathAfterAPassOverStartsTheNewClockAtOnce() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0, 0);
        hold.passOver();
        // Killed before the next pass, back at the gate 1,000 ticks on.
        hold.pass(1000, 2, true, true, 0, 0);
        assertFalse(hold.pass(1000 + KitHold.FIRM_TICKS, 2, true, true, 0, 0).deadline());
        assertTrue(hold.pass(1001 + KitHold.FIRM_TICKS, 2, true, true, 0, 0).deadline(), "from the pass after its death, not later");
    }

    @Test
    void aLongAbsenceAfterAPassOverCountsAsPassedOverForNoMoreThanItsGap() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0, 0);
        hold.passOver();
        hold.pass(9000, 1, true, true, 0, 0);
        assertFalse(hold.pass(KitHold.PASSED_GAP + KitHold.FIRM_TICKS, 1, true, true, 0, 0).deadline());
        assertTrue(hold.pass(KitHold.PASSED_GAP + 1 + KitHold.FIRM_TICKS, 1, true, true, 0, 0).deadline());
    }
}
