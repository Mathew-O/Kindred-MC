package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6i10: how long a stay at home gives to putting rods away, which chest counts as gone, and what a chest may not cut. */
class RodsKeptTest {
    @Test void aStayGivesItItsTicksAndTheNextStayAsManyAgain() {
        var kept = new RodsKept();
        assertEquals(0, kept.spent(500));
        assertTrue(kept.open(500));
        assertTrue(kept.open(500 + RodsKept.WAIT - 1));
        assertFalse(kept.open(500 + RodsKept.WAIT));
        assertTrue(kept.end());
        assertFalse(kept.end());
        assertFalse(kept.open(600));
        kept.away();
        assertTrue(kept.open(9_000));
        assertTrue(kept.open(9_000 + RodsKept.WAIT - 1));
    }

    @Test void threeRefusalsRunningSetAChestAsideForAWhile() {
        var kept = new RodsKept();
        assertFalse(kept.refused(7, 0));
        assertFalse(kept.refused(7, 10));
        kept.reached(7);
        assertFalse(kept.refused(7, 20));
        assertFalse(kept.refused(7, 30));
        assertFalse(kept.aside(7, 30));
        assertTrue(kept.refused(7, 40));
        assertTrue(kept.aside(7, 41));
        assertFalse(kept.aside(8, 41));
        assertTrue(kept.aside(7, 40 + RodsKept.ASIDE - 1));
        assertFalse(kept.aside(7, 40 + RodsKept.ASIDE));
        assertFalse(kept.refused(7, 40 + RodsKept.ASIDE));
    }

    private static StrongholdRunSnapshot at(StrongholdRunSnapshot.Dimension where, int rods, int pearls, int eyes, int planks, int logs, StrongholdRunSnapshot.Kept kept, int chestWood) {
        return new StrongholdRunSnapshot(where, true, 12, 20, 2, 2, 2, 0, 1, 64, 0, rods, 0, pearls, eyes, false, false, false, false, 0, false, false, false, false, 0, 1,
                planks, logs, false, 64, 0, 2, 60, false, true, 0, kept, chestWood);
    }

    @Test void whatLiesInItsChestCountsAndIsTakenOutOnceItIsEnough() {
        var home = StrongholdRunSnapshot.Dimension.OVERWORLD;
        var two = new StrongholdRunSnapshot.Kept(2, 0, 0, 0);
        assertEquals(6, at(home, 1, 6, 0, 0, 0, two, 0).eyesPossible());
        assertEquals(StrongholdRunPlanner.Stage.EYES, StrongholdRunPlanner.stage(at(home, 1, 6, 0, 0, 0, two, 0)));
        assertEquals(StrongholdRunPlanner.Action.TAKE_RODS, StrongholdRunPlanner.plan(at(home, 1, 6, 0, 0, 0, two, 0)).getFirst().action());
        assertTrue(StrongholdRunPlanner.plan(at(home, 3, 6, 0, 0, 0, StrongholdRunSnapshot.Kept.NONE, 0)).stream().noneMatch(s -> s.action() == StrongholdRunPlanner.Action.TAKE_RODS));
        assertTrue(StrongholdRunPlanner.plan(at(home, 1, 0, 0, 0, 0, two, 0)).stream().noneMatch(s -> s.action() == StrongholdRunPlanner.Action.TAKE_RODS), "not before it is enough");
        var nether = StrongholdRunSnapshot.Dimension.NETHER;
        assertFalse(StrongholdRunPlanner.rodsShort(at(nether, 1, 0, 0, 0, 0, new StrongholdRunSnapshot.Kept(5, 0, 0, 0), 0)));
        assertTrue(StrongholdRunPlanner.rodsShort(at(nether, 1, 0, 0, 0, 0, new StrongholdRunSnapshot.Kept(4, 0, 0, 0), 0)));
    }

    @Test void aChestIsMadeFromWoodItHoldsAndNeverSoughtFor() {
        var home = StrongholdRunSnapshot.Dimension.OVERWORLD;
        var none = StrongholdRunSnapshot.Kept.NONE;
        java.util.function.Function<StrongholdRunSnapshot, String> made = s -> StrongholdRunPlanner.plan(s).stream()
                .filter(step -> step.why().equals(StrongholdRunPlanner.RODS_CHEST)).map(StrongholdRunPlanner.Step::item).findFirst().orElse("");
        assertEquals("chest", made.apply(at(home, 0, 0, 0, 8, 0, none, RodsKept.CHEST_PLANKS)));
        assertEquals("planks", made.apply(at(home, 0, 0, 0, 4, 1, none, RodsKept.CHEST_PLANKS)));
        assertEquals("", made.apply(at(home, 0, 0, 0, 7, 0, none, RodsKept.CHEST_PLANKS)));
        assertEquals("", made.apply(at(home, 0, 0, 0, 8, 0, none, RodsKept.WITH_TABLE)));
        assertEquals("", made.apply(at(home, 0, 0, 0, 64, 0, none, 0)), "none wanted");
    }

    /** Clockwise from the north: "x" can be walked. */
    private static boolean cuts(String round) {
        var open = new boolean[8];
        for (int i = 0; i < 8; i++) open[i] = round.charAt(i) == 'x';
        return RodsKept.cuts(open);
    }

    @Test void aChestCutsAWayOneWideAndNotAnOpenFloorOrANiche() {
        assertFalse(cuts("xxxxxxxx"), "open floor");
        assertFalse(cuts("........"), "nothing round it");
        assertFalse(cuts("x......."), "the end of a way");
        assertTrue(cuts("x...x..."), "a way one wide");
        assertTrue(cuts("x.x....."), "its corner");
        assertFalse(cuts("xxx....."), "a corner with room to cut it");
        assertFalse(cuts("xxxxx..."), "along a wall");
        assertTrue(cuts("xx.xx..."), "a doorway on one side, both ends");
        assertFalse(cuts(".x.x.x.x"), "corners alone are no way to it");
    }
}
