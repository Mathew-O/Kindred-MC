package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: before fighting magma cubes, an AI player weighs what it sees: how many blows its sword needs to kill
 * them through their armour and what each of theirs costs it after its own. If it would be left badly hurt, it keeps away.
 *
 * Technical: F-25c6w1. {@link CubeExchange} on the census's cases (e40c11): 101 Sol at 9 health with an iron sword,
 * 20261030 Sol at 13 with a stone sword, each against a big cube, armour 6; a full-health player against a medium cube;
 * a split's children weighed together; and the keep-away's decision.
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
    void aCubesArmourIsThreeASize() {
        assertEquals(12, CubeExchange.armour(4));
        assertEquals(6, CubeExchange.armour(2));
        assertEquals(3, CubeExchange.armour(1));
    }

    @Test
    void theCensusCasesAreExchangesLost() {
        assertTrue(CubeExchange.lost(9, ARMOUR, IRON, List.of(new int[]{4, 16})), "101 Sol: 9 health, an iron sword, a big cube");
        assertTrue(CubeExchange.lost(13, ARMOUR, STONE, List.of(new int[]{4, 16})), "20261030 Sol: 13 health, a stone sword, a big cube");
    }

    @Test
    void aBigCubesArmourTakesMoreBlowsToKillIt() {
        // A stone sword's 5 through a big cube's 12: 3.1, six blows for its 16, not four. At 20 health both swords lose.
        assertTrue(CubeExchange.lost(20, ARMOUR, STONE, List.of(new int[]{4, 16})));
        assertTrue(CubeExchange.lost(20, ARMOUR, IRON, List.of(new int[]{4, 16})));
        assertFalse(CubeExchange.lost(10, ARMOUR, STONE, List.of(new int[]{1, 1})), "a small cube: one blow, won");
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
    void theHoldEndsWhenNoCubeIsSeenWithinItsReach() {
        assertEquals(CubeExchange.Keep.STAND, CubeExchange.keep(true, false, Double.NaN, false), "held, none seen: it stands");
        assertEquals(CubeExchange.Keep.NONE, CubeExchange.keep(false, false, Double.NaN, false), "the hold over, none seen: nothing");
        assertEquals(CubeExchange.Keep.NONE, CubeExchange.keep(false, true, 12.0, true), "not held, the nearest beyond 8: not weighed");
    }

    @Test
    void aCubeComingIntoReachIsFoughtAtOnce() {
        assertEquals(CubeExchange.Keep.NONE, CubeExchange.keep(true, true, 3.0, true), "in reach: nothing, so the fight rule meets it");
        assertEquals(CubeExchange.Keep.AWAY, CubeExchange.keep(true, true, 6.0, true), "beyond reach, lost: away");
        assertEquals(CubeExchange.Keep.NONE, CubeExchange.keep(true, true, 6.0, false), "won: nothing, met in reach");
    }
}
