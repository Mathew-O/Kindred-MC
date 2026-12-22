package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shore a player afloat has seen, and the one it swims for (F-25c4ec). */
class SeenShoreTest {
    /** The water's top cell, as in the fixture's basin: stands at 4 are level with the water, at 8 a cliff's top. */
    private static final int WATER_TOP = 3;
    private static final Cell AFLOAT = new Cell(0, 3, 0);
    private static final Cell EAST = new Cell(25, 4, 0);
    private static final Cell FAR_EAST = new Cell(31, 4, 0);
    private static final Cell CLIFF = new Cell(-19, 8, 0);
    private static final Cell RIM_ONE_OVER = new Cell(-20, 5, 0);

    @Test
    void itSwimsForTheNearestShoreItSees() {
        assertEquals(Optional.of(EAST), new SeenShore().choose(List.of(FAR_EAST, EAST), AFLOAT, WATER_TOP));
    }

    @Test
    void aStandMoreThanAStepOverTheWaterIsPassedOverForALowShoreFartherOff() {
        assertTrue(SeenShore.climbable(4, WATER_TOP), "level with the water");
        assertFalse(SeenShore.climbable(5, WATER_TOP), "a rim one over the water: too high from a swim");
        assertFalse(SeenShore.climbable(8, WATER_TOP), "a cliff's top");
        assertEquals(Optional.of(FAR_EAST), new SeenShore().choose(List.of(CLIFF, RIM_ONE_OVER, FAR_EAST), AFLOAT, WATER_TOP),
                "the cliff 19 off and the rim 20 off passed over for the low shore 31 off");
        assertTrue(new SeenShore().choose(List.of(CLIFF, RIM_ONE_OVER), AFLOAT, WATER_TOP).isEmpty(), "nothing it can climb onto");
    }

    @Test
    void aSwimThatSetOutFromNoNearerGivesThatStandUp() {
        var shore = new SeenShore();
        assertEquals(Optional.of(EAST), shore.choose(List.of(EAST, FAR_EAST), AFLOAT, WATER_TOP));
        shore.setOut(EAST, AFLOAT);
        Cell nearer = new Cell(10, 3, 0);
        assertEquals(Optional.of(EAST), shore.choose(List.of(EAST, FAR_EAST), nearer, WATER_TOP), "nearer: on for it");
        shore.setOut(EAST, nearer);
        // Carried back to where it set out from: no nearer than the last swim, so EAST is given up, and the next is offered.
        assertEquals(Optional.of(FAR_EAST), shore.choose(List.of(EAST, FAR_EAST), new Cell(5, 3, 0), WATER_TOP));
        assertTrue(shore.target().isEmpty(), "nothing set out for after the give-up");
        assertEquals(Optional.of(FAR_EAST), shore.choose(List.of(EAST, FAR_EAST), AFLOAT, WATER_TOP), "EAST stays given up");
    }

    @Test
    void offeredAgainBeforeItSetsOutItIsNotGivenUp() {
        var shore = new SeenShore();
        assertEquals(Optional.of(EAST), shore.choose(List.of(EAST), AFLOAT, WATER_TOP));
        assertEquals(Optional.of(EAST), shore.choose(List.of(EAST), AFLOAT, WATER_TOP), "an offer is not a swim");
    }

    @Test
    void aSwimThatDidNotGetThereGivesThatStandUpUntilItStandsDry() {
        var shore = new SeenShore();
        shore.setOut(EAST, AFLOAT);
        shore.swimFailed();
        assertTrue(shore.choose(List.of(EAST), AFLOAT, WATER_TOP).isEmpty(), "given up");
        assertEquals(Optional.of(FAR_EAST), shore.choose(List.of(EAST, FAR_EAST), AFLOAT, WATER_TOP));
        shore.forget();
        assertEquals(Optional.of(EAST), shore.choose(List.of(EAST, FAR_EAST), AFLOAT, WATER_TOP), "dry again: offered again");
    }

    @Test
    void theStandsGivenUpAreBounded() {
        var shore = new SeenShore();
        for (int i = 0; i < SeenShore.GIVEN_UP + 1; i++) {
            shore.setOut(new Cell(20 + i, 4, 0), AFLOAT);
            shore.swimFailed();
        }
        assertEquals(Optional.of(new Cell(20, 4, 0)), shore.choose(List.of(new Cell(20, 4, 0)), AFLOAT, WATER_TOP),
                "the oldest given up is forgotten past the bound");
        assertTrue(shore.choose(List.of(new Cell(21, 4, 0)), AFLOAT, WATER_TOP).isEmpty(), "the rest still given up");
    }
}
