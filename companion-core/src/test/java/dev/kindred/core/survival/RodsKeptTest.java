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
        var bare = new StrongholdRunSnapshot(home, true, 12, 20, 2, 0, 0, 0, 1, 64, 0, 0, 0, 0, 0, false, false, false, false, 0, false, false, false, false, 0, 1,
                0, 4, false, 64, 0, 2, 60, false, true, 0, none, RodsKept.WITH_TABLE);
        assertEquals("", made.apply(bare), "its pickaxes first");
    }

    /** Every way its tools, weapon and kit can stand, each made, given up or neither: let through its portal with the wood, the chest is made first. */
    @Test void noPlayerIsLetThroughWithTheChestStillWaiting() {
        var home = StrongholdRunSnapshot.Dimension.OVERWORLD;
        int through = 0;
        for (int picks = 0; picks <= 2; picks++) for (int weapon = 0; weapon <= 2; weapon += 2) for (int given = 0; given < 4; given++) for (int kit = 0; kit < 4; kit++) {
            var wanted = new java.util.ArrayList<String>();
            if ((kit & 1) != 0) wanted.add("shield");
            if ((kit & 2) != 0) wanted.add("iron_chestplate");
            var provisions = new StrongholdRunPlanner.Provisions(java.util.List.of(), java.util.Map.of(), java.util.Set.of(), java.util.Map.of(),
                    (given & 1) != 0, wanted, (given & 2) != 0);
            var s = new StrongholdRunSnapshot(home, true, 12, 20, weapon, picks, picks, 0, kit & 1, 64, 0, 1, 0, 0, 0, false, false, false, false, 0, false, false, false, false, 0, 1,
                    12, 0, false, 64, 0, weapon, 60, false, true, 0, StrongholdRunSnapshot.Kept.NONE, RodsKept.WITH_TABLE);
            var plan = StrongholdRunPlanner.plan(s, provisions);
            var made = plan.stream().filter(step -> step.why().equals(StrongholdRunPlanner.RODS_CHEST)).findFirst();
            boolean waits = !StrongholdRunPlanner.chestWaitsFor(s, provisions).isEmpty();
            assertEquals(waits, made.isEmpty());
            if (StrongholdRunPlanner.stage(s, provisions) != StrongholdRunPlanner.Stage.NETHER) continue;
            through++;
            assertFalse(waits, "let through, the chest waits: " + StrongholdRunPlanner.chestWaitsFor(s, provisions));
            var last = plan.stream().filter(step -> step.action() == StrongholdRunPlanner.Action.ENTER_PORTAL).findFirst().orElseThrow();
            assertTrue(plan.indexOf(made.orElseThrow()) < plan.indexOf(last));
        }
        assertTrue(through > 0);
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
