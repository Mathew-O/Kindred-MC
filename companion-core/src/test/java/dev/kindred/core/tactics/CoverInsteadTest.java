package dev.kindred.core.tactics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4dh12: cover instead of the held fight, bounded a hurt spell; defend's own rule unchanged. */
class CoverInsteadTest {
    @Test
    void defendStillTakesNoCoverFromAMobInReach() {
        assertFalse(CoverInstead.defendTakesCover(true));
        assertTrue(CoverInstead.defendTakesCover(false));
    }

    @Test
    void atMostTwoOffersASpellThenTheHold() {
        var cover = new CoverInstead();
        assertTrue(cover.mayOffer(1));
        assertEquals(1, cover.offered(1));
        assertTrue(cover.mayOffer(1));
        assertEquals(2, cover.offered(1));
        assertFalse(cover.mayOffer(1), "a third this spell: the hold");
        // A new hurt spell counts again.
        assertTrue(cover.mayOffer(2));
        assertEquals(1, cover.offered(2));
    }

    @Test
    void oneRefusedWhereItWasToGoEndsTheOffersThisSpell() {
        var cover = new CoverInstead();
        cover.offered(5);
        cover.refusedAtMutation(5);
        assertFalse(cover.mayOffer(5), "refused at the mutation: the hold, not another");
        assertTrue(cover.mayOffer(6), "a new spell");
    }
}
