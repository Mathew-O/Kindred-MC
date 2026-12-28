package dev.kindred.core.survival;

import dev.kindred.core.survival.NoStep.Purpose;
import dev.kindred.core.survival.NoStep.Seen;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** When a player with no step in its plan moves on, and what it may stand for (F-25c4fp). */
class NoStepTest {
    private static final Seen FREE = new Seen(true, false, false, false, false, false, 20, false, false, false, false, false, false, false),
            WATER = new Seen(true, false, false, false, false, false, 20, false, false, false, false, false, true, false);

    private static Optional<Purpose> of(boolean listed, boolean fortress, boolean dugIn, boolean night, boolean mob, boolean hurt, int food,
                                        boolean held, boolean furnace, boolean portal, boolean hand, boolean edge) {
        return NoStep.purpose(new Seen(listed, fortress, dugIn, night, mob, hurt, food, held, furnace, portal, hand, edge, false, false));
    }

    @Test
    void eachPurposeHoldsItAndNoneDoesNot() {
        assertEquals(Optional.empty(), NoStep.purpose(FREE));
        assertEquals(Optional.of(Purpose.NOT_LISTED), of(false, false, false, false, false, false, 20, false, false, false, false, false));
        assertEquals(Optional.of(Purpose.FORTRESS), of(true, true, false, false, false, false, 20, false, false, false, false, false));
        assertEquals(Optional.of(Purpose.SHELTER), of(true, false, true, false, false, false, 20, false, false, false, false, false));
        assertEquals(Optional.of(Purpose.NIGHT), of(true, false, false, true, false, false, 20, false, false, false, false, false));
        assertEquals(Optional.of(Purpose.MOB), of(true, false, false, false, true, false, 20, false, false, false, false, false));
        assertEquals(Optional.of(Purpose.FURNACE), of(true, false, false, false, false, false, 20, false, true, false, false, false));
        assertEquals(Optional.of(Purpose.PORTAL), of(true, false, false, false, false, false, 20, false, false, true, false, false));
        assertEquals(Optional.of(Purpose.HAND_OVER), of(true, false, false, false, false, false, 20, false, false, false, true, false));
        assertEquals(Optional.of(Purpose.EDGE), of(true, false, false, false, false, false, 20, false, false, false, false, true));
    }

    @Test
    void hurtItWaitsOnlyWhileItCanHeal() {
        assertEquals(Optional.of(Purpose.HEALING), of(true, false, false, false, false, true, 18, false, false, false, false, false));
        assertEquals(Optional.of(Purpose.HEALING), of(true, false, false, false, false, true, 6, true, false, false, false, false));
        assertEquals(Optional.empty(), of(true, false, false, false, false, true, 17, false, false, false, false, false));
        assertEquals(Optional.empty(), of(true, false, false, false, false, true, 6, false, false, false, false, false));
    }

    @Test
    void itMovesOnAfterTenSecondsOnEndAndNotBefore() {
        var n = new NoStep();
        for (long t = 1000; t < 1200; t++) assertFalse(n.none(t, () -> { throw new AssertionError("asked early"); }).move());
        var at = n.none(1200, () -> FREE);
        assertTrue(at.move());
        assertEquals(1, at.n());
        assertEquals(200, at.stood());
    }

    /** Every mine of its obsidian cancelled: it waits beside its own water while that step is set aside, and no longer. */
    @Test
    void byItsOwnWaterItStandsTillItsStepIsBackAndThenTheTenSecondsBeginAgain() {
        assertEquals(Optional.of(Purpose.OWN_WATER), NoStep.purpose(WATER));
        var n = new NoStep();
        for (long t = 0; t <= 1190; t += 10) {
            var at = n.none(t, () -> WATER);
            assertFalse(at.move());
            assertEquals(t == 200, at.say(), "said once, at " + t);
        }
        assertFalse(n.none(1200, () -> FREE).move(), "its step is back this tick");
        assertFalse(n.none(1390, () -> FREE).move());
        var at = n.none(1400, () -> FREE);
        assertTrue(at.move());
        assertEquals(200, at.stood());
        assertEquals(1, at.n());
    }

    @Test
    void aStepBetweenBeginsItsTimeAgain() {
        var n = new NoStep();
        n.none(0, () -> FREE);
        n.none(150, () -> FREE);
        n.step();
        n.none(160, () -> FREE);
        assertFalse(n.none(300, () -> FREE).move());
        assertTrue(n.none(360, () -> FREE).move());
    }

    @Test
    void threeOnEndThenNoneTillProgress() {
        var n = new NoStep();
        long t = 0;
        for (int k = 1; k <= NoStep.MOVES; k++) {
            n.none(t, () -> FREE);
            var a = n.none(t += 200, () -> FREE);
            assertTrue(a.move());
            assertEquals(k, a.n());
            t++;
        }
        n.none(t, () -> FREE);
        assertFalse(n.none(t + 5000, () -> FREE).move());
        n.progress();
        assertTrue(n.none(t + 5001, () -> FREE).move());
    }

    @Test
    void aPurposeIsSaidOnceAndMovesNothing() {
        var n = new NoStep();
        var hurt = new Seen(true, false, false, false, false, true, 20, false, false, false, false, false, false, false);
        n.none(0, () -> hurt);
        var first = n.none(200, () -> hurt);
        assertFalse(first.move());
        assertEquals(Purpose.HEALING, first.hold());
        assertTrue(first.say());
        assertFalse(n.none(201, () -> hurt).say());
        assertTrue(n.none(202, () -> FREE).move());
        assertEquals(1, n.moves());
    }

    /** Shut in below the sea its look out goes first: it waits for that, hurt with nothing to eat, until its time is up, and no longer (F-25c4eo6). */
    @Test
    void belowTheSeaItStandsTillItsLookOutIsDueAndNotFromThereOn() {
        var sea = new SeaTry();
        sea.at(new dev.kindred.core.route.Cell(0, 50, 0), false, 100);
        var n = new NoStep();
        for (long t = 100; t < 100 + SeaTry.SEALED; t += 10) {
            long now = t;
            var at = n.none(t, () -> below(sea.due(now)));
            assertFalse(at.move(), "moved on at " + t);
            assertEquals(t < 300 ? null : Purpose.SEA, at.hold());
            assertEquals(t == 300, at.say(), "said once, at " + t);
        }
        var on = n.none(100 + SeaTry.SEALED, () -> below(sea.due(100 + SeaTry.SEALED)));
        assertTrue(on.move());
        assertEquals(SeaTry.SEALED, on.stood());
        assertFalse(new SeaTry().due(1_000), "not shut in at all");
        // A mob near is said first; its wait to heal comes after.
        assertEquals(Optional.of(Purpose.MOB), NoStep.purpose(new Seen(true, false, false, false, true, true, 12, false, false, false, false, false, false, true)));
    }

    private static Seen below(boolean due) { return new Seen(true, false, false, false, false, true, 12, false, false, false, false, false, false, due); }
}
