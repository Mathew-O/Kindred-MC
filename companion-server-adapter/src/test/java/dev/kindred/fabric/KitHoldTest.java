package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c6k7: the Nether trip's kit after a death, on the lead's two tiers. */
class KitHoldTest {
    private static final long STALL = FollowUps.STALL_TICKS;

    @Test
    void withNoDeathItWantsNothingAndHoldsNothing() {
        var hold = new KitHold(STALL);
        var v = hold.pass(100, 0, true, true, 0, 0);
        assertEquals(List.of(), v.wanted());
        assertEquals(List.of(), v.waived());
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

    @Test
    void theFirmClockRunsFromTheGatesOpeningAndNoGainRestartsIt() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0, 0);
        // An ingot every so often: the soft clock restarts, the firm one never does.
        for (long t = 1000; t <= KitHold.FIRM_TICKS; t += 1000) {
            var v = hold.pass(t, 1, true, true, (int) (t / 1000), 0);
            assertFalse(v.deadline(), "not before its deadline, at " + t);
        }
        var v = hold.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 99, 0);
        assertTrue(v.deadline(), "its deadline, gains or not");
        assertFalse(hold.firm());
    }

    @Test
    void theSoftTierStallsOnItsOwnClockAndIsCappedByTheFirmDeadline() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, false, true, 0, 0);
        var v = hold.pass(STALL + 1, 1, false, true, 0, 0);
        assertEquals(List.of(KitHold.CHESTPLATE), v.waived(), "no iron gained in its stall clock");
        assertFalse(v.deadline());
        assertTrue(hold.firm(), "the firm tier still holds");
        // With its iron gaining all along, the chestplate still goes at the firm deadline, not after.
        var gaining = new KitHold(STALL);
        gaining.pass(0, 1, false, true, 0, 0);
        for (long t = STALL / 2; t <= KitHold.FIRM_TICKS; t += STALL / 2) assertEquals(List.of(), gaining.pass(t, 1, false, true, (int) t, 0).waived());
        var last = gaining.pass(KitHold.FIRM_TICKS + 1, 1, false, true, Integer.MAX_VALUE, 0);
        assertTrue(last.deadline());
        assertEquals(List.of(KitHold.CHESTPLATE), last.waived());
    }

    @Test
    void itsLineNamesExactlyWhatIsStillMissing() {
        var both = new KitHold(STALL);
        both.pass(0, 1, true, true, 0, 0);
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), both.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 0, 0).waived());
        var shieldMade = new KitHold(STALL);
        shieldMade.pass(0, 1, true, true, 0, 0);
        assertEquals(List.of(KitHold.CHESTPLATE), shieldMade.pass(KitHold.FIRM_TICKS + 1, 1, false, true, 0, 0).waived());
        var chestGone = new KitHold(STALL);
        chestGone.pass(0, 1, false, true, 0, 0);
        assertEquals(List.of(KitHold.CHESTPLATE), chestGone.pass(STALL + 1, 1, false, true, 0, 0).waived());
        // Its shield lost since.
        assertEquals(List.of(KitHold.SHIELD), chestGone.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 0, 0).waived(), "the chestplate already given up");
        var allMade = new KitHold(STALL);
        allMade.pass(0, 1, false, false, 0, 0);
        assertEquals(List.of(), allMade.pass(KitHold.FIRM_TICKS + 1, 1, false, false, 0, 0).waived(), "nothing missing: only the food, by FollowUps");
        assertEquals("a shield", KitHold.words(KitHold.SHIELD));
        assertEquals("an iron chestplate", KitHold.words(KitHold.CHESTPLATE));
    }

    @Test
    void anotherDeathStartsItAgainAndTheCrossingEndsIt() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0, 0);
        hold.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 0, 0);
        assertFalse(hold.firm());
        var again = hold.pass(50_000, 2, true, true, 0, 0);
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), again.wanted(), "a new death, a new re-arm");
        assertTrue(hold.firm());
        hold.reset();
        assertFalse(hold.firm(), "over there: ended");
        assertEquals(List.of(), hold.pass(50_001, 2, true, true, 0, 0).wanted(), "not again until another death");
    }

    /** F-25c6k7c: the shield made late, as in 40 of 48 crossings with no armour, the chestplate has its whole clock from there. */
    @Test
    void withTheShieldStillToMakeTheChestplatesClockHasNotBegun() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0, 0);
        long made = 22_000;
        for (long t = 1000; t < made; t += 1000) assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), hold.pass(t, 1, true, true, 0, 0).wanted(), "at " + t);
        assertEquals(List.of(KitHold.CHESTPLATE), hold.pass(made, 1, false, true, 0, 0).wanted(), "its shield made: the chestplate still wanted");
        assertEquals(List.of(KitHold.CHESTPLATE), hold.pass(made + STALL, 1, false, true, 0, 0).wanted(), "for its whole clock");
        var v = hold.pass(made + STALL + 1, 1, false, true, 0, 0);
        assertEquals(List.of(KitHold.CHESTPLATE), v.waived(), "and not for longer");
        assertFalse(v.deadline());
    }

    @Test
    void theShieldLostAgainNeitherStopsNorRestartsTheClock() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, false, true, 0, 0);
        hold.pass(5000, 1, true, true, 0, 0);
        hold.pass(9000, 1, false, true, 0, 0);
        assertEquals(List.of(KitHold.CHESTPLATE), hold.pass(STALL + 1, 1, false, true, 0, 0).waived());
    }

    /** F-25c6k7c: 303 Sol's eleven raw iron, mined after its shield, were no gain. */
    @Test
    void oreMinedIsAGainAsAnIngotIs() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, false, true, 0, 0);
        assertEquals(List.of(), hold.pass(STALL - 100, 1, false, true, 0, 4).waived());
        assertEquals(List.of(KitHold.CHESTPLATE), hold.pass(STALL + 1, 1, false, true, 0, 4).wanted(), "four raw iron since: a gain");
        // Smelting it is none: the furnace near it is counted with the bag.
        hold.pass(STALL + 2, 1, false, true, 2, 2);
        assertEquals(List.of(KitHold.CHESTPLATE), hold.pass(2 * STALL - 99, 1, false, true, 4, 0).waived(), "from the ore, not from its smelting");
    }

    /** F-25c6k7c moves the soft clock alone. */
    @Test
    void theDeadlineIsWhereItWas() {
        var late = new KitHold(STALL);
        late.pass(0, 1, true, true, 0, 0);
        late.pass(KitHold.FIRM_TICKS - 100, 1, false, true, 0, 3);
        assertFalse(late.pass(KitHold.FIRM_TICKS, 1, false, true, 0, 5).deadline());
        var v = late.pass(KitHold.FIRM_TICKS + 1, 1, false, true, 0, 7);
        assertTrue(v.deadline(), "36,000 from the gate's opening, a shield just made and ore still coming or not");
        assertEquals(List.of(KitHold.CHESTPLATE), v.waived());
    }

    @Test
    void aFirstLifeIsAsBefore() {
        var hold = new KitHold(STALL);
        for (long t = 0; t <= KitHold.FIRM_TICKS + 1000; t += 1000) {
            var v = hold.pass(t, 0, t < 20_000, true, 0, (int) (t / 1000));
            assertEquals(List.of(), v.wanted());
            assertEquals(List.of(), v.waived());
            assertFalse(v.deadline());
            assertFalse(v.kept());
            assertFalse(hold.firm());
        }
    }

    /** F-25c6k7c's line: said at the pass the old clock would have ended on, once, and only while the chestplate is still wanted. */
    @Test
    void whatTheOldClockWouldHaveGivenUpIsSaidOnce() {
        var hold = new KitHold(STALL);
        assertFalse(hold.pass(0, 1, true, true, 0, 0).kept());
        assertFalse(hold.pass(STALL, 1, true, true, 0, 0).kept());
        assertTrue(hold.pass(STALL + 1, 1, true, true, 0, 0).kept(), "the old clock's end, from the gate's opening");
        for (long t = STALL + 2; t < STALL + 200; t++) assertFalse(hold.pass(t, 1, true, true, 0, 0).kept(), "once");
        hold.reset();
        hold.pass(50_000, 2, true, true, 0, 0);
        assertTrue(hold.pass(50_000 + STALL + 1, 2, true, true, 0, 0).kept(), "once more after another death");

        // An ingot started the old clock afresh as well, ore did not.
        var ingot = new KitHold(STALL);
        ingot.pass(0, 1, false, true, 0, 0);
        ingot.pass(5000, 1, false, true, 1, 0);
        ingot.pass(9000, 1, false, true, 1, 3);
        assertFalse(ingot.pass(STALL + 1, 1, false, true, 1, 3).kept());
        assertTrue(ingot.pass(5000 + STALL + 1, 1, false, true, 1, 3).kept(), "from the ingot; the ore keeps it now");

        // Both end together where the shield was there from the first and nothing came: nothing kept.
        var same = new KitHold(STALL);
        same.pass(0, 1, false, true, 0, 0);
        var v = same.pass(STALL + 1, 1, false, true, 0, 0);
        assertFalse(v.kept());
        assertEquals(List.of(KitHold.CHESTPLATE), v.waived());

        // Its chestplate made: nothing to keep.
        var made = new KitHold(STALL);
        made.pass(0, 1, true, true, 0, 0);
        assertFalse(made.pass(STALL + 1, 1, true, false, 0, 0).kept());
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
