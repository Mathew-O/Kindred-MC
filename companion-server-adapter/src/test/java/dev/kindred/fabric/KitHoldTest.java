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
        var v = hold.pass(100, 0, true, true, 0);
        assertEquals(List.of(), v.wanted());
        assertEquals(List.of(), v.waived());
        assertFalse(hold.firm(), "a first crossing's gate as before");
    }

    @Test
    void afterADeathItWantsTheShieldAndTheChestplate() {
        var hold = new KitHold(STALL);
        var v = hold.pass(1000, 1, true, true, 0);
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), v.wanted());
        assertTrue(hold.firm());
        assertEquals(List.of(KitHold.CHESTPLATE), hold.pass(1001, 1, false, true, 1).wanted(), "the shield made");
    }

    @Test
    void theFirmClockRunsFromTheGatesOpeningAndNoGainRestartsIt() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0);
        // An ingot every so often: the soft clock restarts, the firm one never does.
        for (long t = 1000; t <= KitHold.FIRM_TICKS; t += 1000) {
            var v = hold.pass(t, 1, true, true, (int) (t / 1000));
            assertFalse(v.deadline(), "not before its deadline, at " + t);
        }
        var v = hold.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 99);
        assertTrue(v.deadline(), "its deadline, gains or not");
        assertFalse(hold.firm());
    }

    @Test
    void theSoftTierStallsOnItsOwnClockAndIsCappedByTheFirmDeadline() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, false, true, 0);
        var v = hold.pass(STALL + 1, 1, false, true, 0);
        assertEquals(List.of(KitHold.CHESTPLATE), v.waived(), "no iron gained in its stall clock");
        assertFalse(v.deadline());
        assertTrue(hold.firm(), "the firm tier still holds");
        // With its iron gaining all along, the chestplate still goes at the firm deadline, not after.
        var gaining = new KitHold(STALL);
        gaining.pass(0, 1, false, true, 0);
        for (long t = STALL / 2; t <= KitHold.FIRM_TICKS; t += STALL / 2) assertEquals(List.of(), gaining.pass(t, 1, false, true, (int) t).waived());
        var last = gaining.pass(KitHold.FIRM_TICKS + 1, 1, false, true, Integer.MAX_VALUE);
        assertTrue(last.deadline());
        assertEquals(List.of(KitHold.CHESTPLATE), last.waived());
    }

    @Test
    void itsLineNamesExactlyWhatIsStillMissing() {
        var both = new KitHold(STALL);
        both.pass(0, 1, true, true, 0);
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), both.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 0).waived());
        var shieldMade = new KitHold(STALL);
        shieldMade.pass(0, 1, true, true, 0);
        assertEquals(List.of(KitHold.CHESTPLATE), shieldMade.pass(KitHold.FIRM_TICKS + 1, 1, false, true, 0).waived());
        var chestGone = new KitHold(STALL);
        chestGone.pass(0, 1, true, true, 0);
        chestGone.pass(STALL + 1, 1, true, true, 0);
        assertEquals(List.of(KitHold.SHIELD), chestGone.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 0).waived(), "the chestplate already given up");
        var allMade = new KitHold(STALL);
        allMade.pass(0, 1, false, false, 0);
        assertEquals(List.of(), allMade.pass(KitHold.FIRM_TICKS + 1, 1, false, false, 0).waived(), "nothing missing: only the food, by FollowUps");
        assertEquals("a shield", KitHold.words(KitHold.SHIELD));
        assertEquals("an iron chestplate", KitHold.words(KitHold.CHESTPLATE));
    }

    @Test
    void anotherDeathStartsItAgainAndTheCrossingEndsIt() {
        var hold = new KitHold(STALL);
        hold.pass(0, 1, true, true, 0);
        hold.pass(KitHold.FIRM_TICKS + 1, 1, true, true, 0);
        assertFalse(hold.firm());
        var again = hold.pass(50_000, 2, true, true, 0);
        assertEquals(List.of(KitHold.SHIELD, KitHold.CHESTPLATE), again.wanted(), "a new death, a new re-arm");
        assertTrue(hold.firm());
        hold.reset();
        assertFalse(hold.firm(), "over there: ended");
        assertEquals(List.of(), hold.pass(50_001, 2, true, true, 0).wanted(), "not again until another death");
    }
}
