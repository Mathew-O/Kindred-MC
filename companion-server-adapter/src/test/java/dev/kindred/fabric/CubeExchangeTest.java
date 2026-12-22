package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: before fighting magma cubes, an AI player weighs what it sees: how many blows its sword needs to kill
 * them and what each of theirs costs it after its armour. If it would be left badly hurt, it keeps away instead.
 *
 * Technical: F-25c6w. {@link CubeExchange#blow} and {@link CubeExchange#lost} on the census's
 * cases (e40c11): 101 Sol at 9 health with an iron sword, 20261030 Sol at 13 with a stone sword, each against a big cube,
 * armour 6; a full-health player against a medium cube; and a split's children weighed together.
 */
class CubeExchangeTest {
    private static final float ARMOUR = 6;
    private static final float IRON = 6, STONE = 5;

    @Test
    void aCubesBlowAfterArmourByItsSize() {
        assertEquals(6 * (1 - 3f / 25), CubeExchange.blow(4, ARMOUR), 1e-4);
        assertEquals(4 * (1 - 4f / 25), CubeExchange.blow(2, ARMOUR), 1e-4);
        assertEquals(3 * (1 - 4.5f / 25), CubeExchange.blow(1, ARMOUR), 1e-4);
        assertEquals(6f, CubeExchange.blow(4, 0), 1e-4);
    }

    @Test
    void theCensusCasesAreExchangesLost() {
        assertTrue(CubeExchange.lost(9, ARMOUR, IRON, List.of(new int[]{4, 16})), "101 Sol: 9 health, an iron sword, a big cube");
        assertTrue(CubeExchange.lost(13, ARMOUR, STONE, List.of(new int[]{4, 16})), "20261030 Sol: 13 health, a stone sword, a big cube");
    }

    @Test
    void aMediumCubeAtFullHealthIsFought() {
        assertFalse(CubeExchange.lost(20, ARMOUR, IRON, List.of(new int[]{2, 4})));
    }

    @Test
    void aSplitsChildrenAreWeighedTogether() {
        var one = List.of(new int[]{2, 4});
        var four = List.of(new int[]{2, 4}, new int[]{2, 4}, new int[]{2, 4}, new int[]{2, 4});
        assertFalse(CubeExchange.lost(10, ARMOUR, IRON, one), "One medium at 10 health: won");
        assertTrue(CubeExchange.lost(10, ARMOUR, IRON, four), "Four together at 10 health: lost");
    }

    @Test
    void unarmedIsAlwaysLost() {
        assertTrue(CubeExchange.lost(20, ARMOUR, 0, List.of(new int[]{1, 1})));
    }

    @Test
    void offTheRimItTakesTheNearestCellClearOfLavaNeverNearerTheCube() {
        int[] feet = {0, 64, 0};
        var lava = List.of(new int[]{-1, 63, 0}, new int[]{-1, 63, 1}, new int[]{-1, 63, -1});
        double[] cube = {6.5, 0.5};
        // Nearest first: one east, and north three, are within 3 across of the lava (z 1's cell); north four is the first clear
        // of it and no nearer the cube (east); the cells farther east come after it.
        var candidates = List.of(new int[]{1, 64, 0}, new int[]{0, 64, 3}, new int[]{0, 64, 4}, new int[]{3, 64, 0});
        int[] pick = CubeExchange.standClearOfLava(feet, candidates, lava, cube);
        assertTrue(pick != null && pick[0] == 0 && pick[2] == 4, "north four, clear of the lava and no nearer the cube: " + java.util.Arrays.toString(pick));
    }

    @Test
    void noCellClearOfLavaOfferedMeansItStandsWhereItIs() {
        int[] feet = {0, 64, 0};
        var lava = List.of(new int[]{-1, 63, 0});
        double[] cube = {6.5, 0.5};
        var candidates = List.of(new int[]{1, 64, 0}, new int[]{0, 64, 1}, new int[]{0, 64, -1});
        assertNull(CubeExchange.standClearOfLava(feet, candidates, lava, cube), "none clear within reach: it stands, as before");
    }

    @Test
    void itNeverWalksIntoTheCubeToGetOffTheRim() {
        int[] feet = {0, 64, 0};
        var lava = List.of(new int[]{-1, 63, 0});
        double[] cube = {4.5, 0.5};
        // The only cell clear of the lava is toward the cube: not taken.
        var candidates = List.of(new int[]{3, 64, 0});
        assertNull(CubeExchange.standClearOfLava(feet, candidates, lava, cube));
    }

    @Test
    void aCubesArmourIsThreeASize() {
        assertEquals(12, CubeExchange.armour(4));
        assertEquals(6, CubeExchange.armour(2));
        assertEquals(3, CubeExchange.armour(1));
    }

    @Test
    void aBigCubesArmourTakesMoreBlowsToKillIt() {
        // A stone sword's 5 through a big cube's 12 armour: 5 x (1 - 9.5 / 25) = 3.1, six blows for its 16, not four.
        // At 20 health and armour 6, six of its blows (5.28 each) leave it under 6: lost; four would have left it at -1.1, lost
        // either way. At 20 with an iron sword (6 through 12: 3.84, five blows): lost too.
        assertTrue(CubeExchange.lost(20, ARMOUR, STONE, List.of(new int[]{4, 16})));
        assertTrue(CubeExchange.lost(20, ARMOUR, IRON, List.of(new int[]{4, 16})));
        // A small cube (armour 3, 1 health): one blow, won.
        assertFalse(CubeExchange.lost(10, ARMOUR, STONE, List.of(new int[]{1, 1})));
    }

    @Test
    void offTheEdgeIsNoLavaACellOffOrUnderAnOpenSide() {
        int[] cell = {0, 64, 0};
        assertTrue(CubeExchange.offTheEdge(cell, List.of(new int[]{2, 63, 0})), "two off: off the edge");
        assertFalse(CubeExchange.offTheEdge(cell, List.of(new int[]{1, 63, 1})), "a cell off, diagonally: on it");
        assertFalse(CubeExchange.offTheEdge(cell, List.of(new int[]{1, 64 - 1 - CubeExchange.LAVA_BELOW, 0})), "under a drop beside it: on it");
        assertTrue(CubeExchange.offTheEdge(cell, List.of(new int[]{1, 64 - 2 - CubeExchange.LAVA_BELOW, 0})), "deeper than a fall: off it");
    }

    @Test
    void onASpitWithNoneThreeClearItStepsOffTheEdgeAtLeast() {
        // maa3's shape: a one-wide spit east of an island, lava each side of the spit; the island's middle is a cell from
        // none, the spit's cells are. The cube south in the lava.
        int[] feet = {3, 64, 0};
        var lava = new java.util.ArrayList<int[]>();
        for (int x = 2; x <= 5; x++) for (int z : new int[]{-1, 1}) lava.add(new int[]{x, 63, z});
        for (int x = -2; x <= 5; x++) for (int z : new int[]{-2, 2}) lava.add(new int[]{x, 63, z});
        for (int z = -2; z <= 2; z++) { lava.add(new int[]{-2, 63, z}); lava.add(new int[]{5, 63, z}); }
        double[] cube = {3.5, 6.5};
        var candidates = List.of(new int[]{2, 64, 0}, new int[]{1, 64, 0}, new int[]{0, 64, 0});
        assertNull(CubeExchange.standClearOfLava(feet, candidates, lava, cube), "none three clear: the first tier offers nothing");
        int[] pick = CubeExchange.standOffTheEdge(feet, candidates, lava, cube);
        assertTrue(pick != null && pick[0] == 0 && pick[2] == 0, "the island's middle: " + java.util.Arrays.toString(pick));
        assertNull(CubeExchange.standOffTheEdge(new int[]{0, 64, 0}, candidates, lava, cube), "standing off the edge already: it stands");
    }

    @Test
    void itGuardsOnlyWithAShieldItHoldsAndACubeWithinReach() {
        // F-25c6w (A2), design (ii): the shield up toward the cube only with a shield already in its off hand, not put out
        // of use, and the cube within the reach asked; with none, as before (a wait, or closing in).
        assertTrue(CubeExchange.guards(true, false, 3.0, CubeExchange.GUARD_WITHIN), "a shield, the cube in its leap: guards");
        assertFalse(CubeExchange.guards(false, false, 3.0, CubeExchange.GUARD_WITHIN), "no shield: as before");
        assertFalse(CubeExchange.guards(true, true, 3.0, CubeExchange.GUARD_WITHIN), "its shield put out of use: as before");
        assertFalse(CubeExchange.guards(true, false, 6.0, CubeExchange.GUARD_WITHIN), "the cube beyond its leap: closes in as before");
    }

    @Test
    void aWalkThatEndsNearerTheCubeHeadsTowardIt() {
        double[] feet = {0, 0}, cube = {14, 0};
        assertTrue(CubeExchange.towardCube(feet, new double[]{10, 0}, cube), "east, toward the cube 14 off");
        assertFalse(CubeExchange.towardCube(feet, new double[]{-10, 0}, cube), "west, away");
        assertFalse(CubeExchange.towardCube(feet, new double[]{0, 10}, cube), "north, across: no nearer by a block");
        assertFalse(CubeExchange.towardCube(feet, new double[]{0.5, 0}, cube), "half a block: not more than a block nearer");
    }

    @Test
    void theHoldEndsWhenNoCubeIsSeenWithinItsReach() {
        assertEquals(CubeExchange.Keep.STAND, CubeExchange.keep(true, false, Double.NaN, false), "held, none seen: it stands");
        assertEquals(CubeExchange.Keep.NONE, CubeExchange.keep(false, false, Double.NaN, false), "the hold over, none seen: nothing, the goal goes on");
        assertEquals(CubeExchange.Keep.NONE, CubeExchange.keep(false, true, 12.0, true), "not held, the nearest beyond 8: not weighed");
    }

    @Test
    void aCubeComingIntoReachWhileItStandsIsFoughtAtOnce() {
        assertEquals(CubeExchange.Keep.NONE, CubeExchange.keep(true, true, 3.0, true), "in reach: nothing from the keep-away, so the fight rule meets it");
        assertEquals(CubeExchange.Keep.AWAY, CubeExchange.keep(true, true, 6.0, true), "beyond reach, the exchange lost: away");
        assertEquals(CubeExchange.Keep.NONE, CubeExchange.keep(true, true, 6.0, false), "the exchange won: nothing, met in reach");
    }
}
