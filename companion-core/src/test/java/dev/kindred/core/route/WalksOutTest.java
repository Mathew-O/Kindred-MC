package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4eo: the same walk out of the water is not asked for again and again from one place, and a dive is one breath's. */
class WalksOutTest {
    private static final Cell TOP = new Cell(280, 12, -8);

    @Test
    void heldAfterThreeRefusalsFromAboutOnePlace() {
        var walks = new WalksOut();
        assertFalse(walks.refused(TOP, 0));
        assertFalse(walks.refused(new Cell(280, 13, -7), 80));
        assertFalse(walks.held(TOP, 100));
        assertTrue(walks.refused(TOP, 160));
        assertTrue(walks.held(TOP, 161));
        assertFalse(walks.refused(TOP, 200), "said once");
    }

    @Test
    void countsAfreshFromAnotherPlaceAndIsNotHeldThere() {
        var walks = new WalksOut();
        for (int i = 0; i < 3; i++) walks.refused(TOP, i);
        assertFalse(walks.held(new Cell(280, 6, -8), 10));
        assertFalse(walks.refused(new Cell(284, 12, -8), 20));
        assertFalse(walks.held(TOP, 30));
    }

    @Test
    void looksAgainAfterAWhileAndForgetsOnceDry() {
        var walks = new WalksOut();
        for (int i = 0; i < 3; i++) walks.refused(TOP, 100);
        assertTrue(walks.held(TOP, 99 + WalksOut.HOLD_TICKS));
        assertFalse(walks.held(TOP, 100 + WalksOut.HOLD_TICKS));
        assertFalse(walks.refused(TOP, 1400), "from none again");
        for (int i = 0; i < 2; i++) walks.refused(TOP, 1500);
        assertTrue(walks.held(TOP, 1501));
        walks.forget();
        assertFalse(walks.held(TOP, 1502));
    }

    @Test
    void heldAtOnceWithNoWalkLeftToAskFor() {
        var walks = new WalksOut();
        assertFalse(walks.noneLeft(TOP, 0), "none refused here");
        walks.refused(TOP, 10);
        assertFalse(walks.noneLeft(new Cell(290, 12, -8), 11));
        assertTrue(walks.noneLeft(TOP, 12));
        assertTrue(walks.held(TOP, 13));
        assertFalse(walks.refused(TOP, 14), "said already");
        assertTrue(walks.held(TOP, 11 + WalksOut.NONE_LEFT_TICKS));
        assertFalse(walks.held(TOP, 12 + WalksOut.NONE_LEFT_TICKS), "looks again");
        assertTrue(walks.noneLeft(TOP, 13 + WalksOut.NONE_LEFT_TICKS), "still none: held again");
        walks.forget();
        assertFalse(walks.noneLeft(TOP, 500), "it stood dry since");
    }

    @Test
    void aDiveIsOnlyTheBreathItHas() {
        int deepest = (300 - DiveBreath.KEPT) / DiveBreath.DOWN_TICKS;
        assertTrue(DiveBreath.covers(300, deepest, 0, true, 0));
        assertFalse(DiveBreath.covers(300, deepest + 1, 0, true, 0));
        assertTrue(DiveBreath.covers(300, 22, 2, true, 0), "606 Sol's fall");
        assertFalse(DiveBreath.covers(150, 22, 2, true, 0), "half a breath");
        assertFalse(DiveBreath.covers(300, 22, 0, false, 0), "no air at its end: the way back counted");
        assertFalse(DiveBreath.covers(300, 6, 20, true, 0), "the staged bend");
        assertTrue(DiveBreath.covers(240, 6, 0, false, 5), "36 down, and 11 back up from there");
        assertFalse(DiveBreath.covers(240, 6, 0, false, 10), "a leg at a time, no further than it can swim back");
        assertTrue(DiveBreath.covers(240, 6, 0, true, 10), "air at its foot: no way back wanted");
    }

    @Test
    void fallingWaterTakesItDownFaster() {
        assertFalse(DiveBreath.covers(300, 47, 2, true, 0), "47 down still water and 2 along");
        assertTrue(DiveBreath.covers(300, 47, 47, 2, true, 0), "8675309 Echo's fall");
        assertFalse(DiveBreath.covers(290, 47, 47, 2, true, 0), "with its breath not whole");
        assertFalse(DiveBreath.covers(300, 47, 47, 0, false, 0), "no air at its foot: the way back counted");
        assertFalse(DiveBreath.covers(300, 80, 80, 0, true, 0));
    }

    @Test
    void noAirSeenAheadItsBreathMustCoverTheWayBack() {
        assertTrue(DiveBreath.back(300, 1));
        assertTrue(DiveBreath.back(192, 11), "eleven back and what is kept");
        assertFalse(DiveBreath.back(191, 11), "a tick short");
        assertFalse(DiveBreath.back(DiveBreath.KEPT - 1, 0));
    }

    @Test
    void toAirItRemembersItGoesOnItsBreathAloneOrWhereThatIsNoFarther() {
        assertTrue(DiveBreath.on(297, 15, 3));
        assertTrue(DiveBreath.on(150, 15, 10), "just");
        assertFalse(DiveBreath.on(60, 14, 8));
        assertTrue(DiveBreath.on(60, 7, 12), "nearer than its last");
        assertTrue(DiveBreath.on(-10, 8, 8), "as near");
        assertFalse(DiveBreath.on(-10, 9, 8));
    }

    @Test
    void onItsBreathAndThenItsHealthItLivesSoFar() {
        assertTrue(DiveBreath.alive(0, 20, 20), "200 ticks of health");
        assertFalse(DiveBreath.alive(0, 20, 21));
        assertTrue(DiveBreath.alive(-15, 20, 20), "its breath gone a while: no less than none");
        assertTrue(DiveBreath.alive(100, 20, 12), "breath for ten blocks, health for the rest: back, not on");
        assertTrue(DiveBreath.alive(60, 20, 26));
        assertFalse(DiveBreath.alive(60, 4, 11));
        assertFalse(DiveBreath.alive(0, 20, Integer.MAX_VALUE));
    }
}
