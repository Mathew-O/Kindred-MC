package dev.kindred.core.route;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PouredWaterTest {
    private static final Cell SOURCE = new Cell(0, 64, 0);

    private static PouredWater.Wet runs(int x, int y, int z) { return new PouredWater.Wet(new Cell(x, y, z), false); }

    private static PouredWater.Wet still(int x, int y, int z) { return new PouredWater.Wet(new Cell(x, y, z), true); }

    @Test
    void whatItPouredIsTheSourceAndWhatRunsFromIt() {
        assertTrue(PouredWater.standsIn(SOURCE, List.of(still(0, 64, 0))));
        assertTrue(PouredWater.standsIn(SOURCE, List.of(runs(1, 63, 0), runs(4, 64, 3))), "in the cell it mined, and at the water's end");
        assertFalse(PouredWater.standsIn(SOURCE, List.of()), "dry");
        assertFalse(PouredWater.standsIn(SOURCE, List.of(runs(12, 64, 0))), "a stream further off");
    }

    @Test
    void aPondBesideItIsNot() {
        assertFalse(PouredWater.standsIn(SOURCE, List.of(still(5, 64, 0))), "in the pond");
        assertFalse(PouredWater.standsIn(SOURCE, List.of(runs(4, 64, 0), still(5, 64, 0))), "where the two meet");
    }

    @Test
    void tenWalksToADropAreLeftOutAndTheNextIsNot() {
        var walks = new PouredWater();
        Cell drop = new Cell(6, 64, -3);
        for (int i = 1; i <= PouredWater.LEFT_OUT; i++) assertTrue(walks.leavesOut(SOURCE, drop), "walk " + i);
        assertFalse(walks.leavesOut(SOURCE, drop));
        assertTrue(walks.leavesOut(SOURCE, new Cell(5, 64, -3)), "another drop");
        assertFalse(walks.leavesOut(SOURCE, drop), "still");
        assertTrue(walks.leavesOut(new Cell(30, 64, 0), drop), "another site");
    }

    @Test
    void aDropLiesWhereItCouldHaveBeenCarried() {
        assertTrue(PouredWater.carriedTo(SOURCE, new Cell(6, 64, -3)), "as #1187's CI had it");
        assertFalse(PouredWater.carriedTo(SOURCE, new Cell(8, 64, -3)));
        assertFalse(PouredWater.carriedTo(SOURCE, new Cell(2, 60, 0)), "down a shaft");
        assertFalse(PouredWater.carriedTo(SOURCE, new Cell(2, 66, 0)), "over it");
    }
}
