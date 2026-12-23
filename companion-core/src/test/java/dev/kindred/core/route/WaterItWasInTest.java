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
        assertEquals(Optional.empty(), DryStart.choose(List.of(shore, afloat), was::water, afloat, portal, 12, Set.of()), "as before");
        was.note("overworld", afloat, true, false);
        assertEquals(Optional.of(shore), DryStart.choose(List.of(shore, afloat), was::water, afloat, portal, 12, Set.of()));
        was.note("overworld", causeway, false, true);
        assertEquals(Optional.empty(), DryStart.choose(List.of(shore, causeway, afloat), was::water, afloat, portal, 12, Set.of()));
    }
}
