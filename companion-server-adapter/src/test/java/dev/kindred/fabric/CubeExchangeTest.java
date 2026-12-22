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
