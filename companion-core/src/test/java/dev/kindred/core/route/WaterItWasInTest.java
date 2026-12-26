package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The columns a player was in the water in (F-25c6k21). */
class WaterItWasInTest {
    private static final Cell HERE = new Cell(-12, 45, 7), UNDER = new Cell(-12, 30, 7), BESIDE = new Cell(-13, 45, 7);
    private final WaterItWasIn was = new WaterItWasIn();

    @Test
    void theColumnItFloatsInIsWaterAndNoOther() {
        was.note("overworld", HERE, true, false);
        assertTrue(was.water(HERE) && was.water(UNDER), "the column, at any height");
        assertFalse(was.water(BESIDE));
        assertFalse(was.stoodDry(HERE));
    }

    @Test
    void dryGroundStoodOnThereIsTheNewerWordAndWaterAfterIt() {
        was.note("overworld", HERE, true, false);
        was.note("overworld", HERE, false, false);
        assertTrue(was.water(HERE), "in the air over it says nothing");
        was.note("overworld", HERE, false, true);
        assertTrue(!was.water(HERE) && was.stoodDry(HERE));
        was.note("overworld", HERE, true, false);
        assertTrue(was.water(HERE) && !was.stoodDry(HERE));
    }

    @Test
    void deathAndAnotherDimensionForgetIt() {
        was.note("overworld", HERE, true, false);
        was.clear();
        assertFalse(was.water(HERE));
        was.note("overworld", HERE, true, false);
        was.note("nether", BESIDE, false, true);
        was.note("overworld", BESIDE, false, false);
        assertFalse(was.water(HERE), "since it last came there");
    }

    @Test
    void theOldestAreLetGoPastTheLimit() {
        for (int x = 0; x <= WaterItWasIn.LIMIT; x++) was.note("overworld", new Cell(x, 45, 0), true, false);
        assertFalse(was.water(new Cell(0, 45, 0)));
        assertTrue(was.water(new Cell(1, 45, 0)) && was.water(new Cell(WaterItWasIn.LIMIT, 45, 0)));
    }

    /** The choice itself: afloat at the ring's edge over water never seen, with the shore stood on 40 off. */
    @Test
    void withTheWaterItIsInCountedAStartIsChosenAndRealDryGroundInTheRingStillStopsIt() {
        Cell portal = new Cell(0, -15, 0), afloat = new Cell(12, 45, 0), shore = new Cell(44, 46, 0), causeway = new Cell(9, 46, 0);
        assertEquals(Optional.empty(), DryStart.choose(List.of(shore, afloat), was::water, afloat, portal, 12, Set.of(), c -> true), "as before");
        was.note("overworld", afloat, true, false);
        assertEquals(Optional.of(shore), DryStart.choose(List.of(shore, afloat), was::water, afloat, portal, 12, Set.of(), c -> true));
        was.note("overworld", causeway, false, true);
        assertEquals(Optional.empty(), DryStart.choose(List.of(shore, causeway, afloat), was::water, afloat, portal, 12, Set.of(), c -> true));
    }

    /** LOOPS' play of the open sea: 47 was hopped through, 46 under it passed between two of its plans and so in no trail (F-25c6k4c). */
    @Test
    void aCellItOnlyHoppedThroughIsNoStartThoughTheTrailLacksTheGroundUnderIt() {
        Cell portal = new Cell(0, -15, 0), afloat = new Cell(12, 45, 0), hop = new Cell(44, 47, 0), next = new Cell(45, 46, 0);
        was.note("overworld", next, false, true);
        was.note("overworld", hop, false, false);
        was.note("overworld", afloat, true, false);
        assertEquals(Optional.of(hop), DryStart.choose(List.of(next, hop, afloat), was::water, afloat, portal, 12, Set.of(), c -> true), "as before");
        assertEquals(Optional.of(next), DryStart.choose(List.of(next, hop, afloat), was::water, afloat, portal, 12, Set.of(), was::stoodOn));
        // Ground it stands on later in that column makes the column dry, and the hop over it no more a place to stand.
        was.note("overworld", hop.down(), false, true);
        assertTrue(was.stoodDry(hop) && !was.stoodOn(hop) && was.stoodOn(hop.down()));
        // A hop within the ring still counts as dry ground there, as before: the dig is begun as it was.
        Cell overRing = new Cell(9, 47, 0);
        assertEquals(Optional.empty(), DryStart.choose(List.of(next, overRing, afloat), was::water, afloat, portal, 12, Set.of(), was::stoodOn));
    }

    @Test
    void theCellsStoodOnAreForgottenAndLetGoAsTheColumnsAre() {
        was.note("overworld", HERE, false, true);
        assertTrue(was.stoodOn(HERE));
        was.clear();
        assertFalse(was.stoodOn(HERE));
        was.note("overworld", HERE, false, true);
        was.note("nether", BESIDE, false, true);
        assertFalse(was.stoodOn(HERE));
        for (int x = 0; x < WaterItWasIn.LIMIT; x++) was.note("nether", new Cell(x, 90, 7), false, true);
        assertFalse(was.stoodOn(BESIDE));
        assertTrue(was.stoodOn(new Cell(0, 90, 7)));
    }
}
