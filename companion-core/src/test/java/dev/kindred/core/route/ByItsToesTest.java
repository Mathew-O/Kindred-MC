package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a player standing with its middle past a block's edge, over a drop, knows it, and may step back onto its block and nowhere else.
 *
 * Technical: F-25c6n46, {@link Navigator#byItsToes} and {@link Navigator#offItsToes}. A block's top at y 0, its cells x 0 to 2, z 0 to 2; what lies past it is each test's own.
 */
class ByItsToesTest {
    private static RoutePlannerTest.Box ledge(int floor) {
        var box = new RoutePlannerTest.Box();
        for (int x = -6; x <= 8; x++) for (int z = -6; z <= 8; z++) {
            box.set(x, floor, z, RoutePlannerTest.Block.STONE);
            if (x >= 0 && x <= 2 && z >= 0 && z <= 2) box.set(x, -1, z, RoutePlannerTest.Block.STONE);
        }
        return box;
    }

    @Test
    void pastTheEdgeOfADeepDropItStandsByItsToes() {
        var navigator = new Navigator(ledge(-13));
        assertTrue(navigator.byItsToes(3.2, 0, 1.5), "0.2 past the edge");
        assertFalse(navigator.byItsToes(2.9, 0, 1.5), "over its block");
    }

    @Test
    void overASafeDropOrWaterItDoesNot() {
        assertFalse(new Navigator(ledge(-3)).byItsToes(3.2, 0, 1.5), "a floor two down");
        var pool = ledge(-13);
        for (int y = -12; y <= -3; y++) pool.set(3, y, 1, RoutePlannerTest.Block.WATER);
        assertFalse(new Navigator(pool).byItsToes(3.2, 0, 1.5), "water two down");
    }

    @Test
    void overLavaJustUnderItDoes() {
        var lake = ledge(-13);
        for (int y = -12; y <= -1; y++) lake.set(3, y, 1, RoutePlannerTest.Block.LAVA);
        assertTrue(new Navigator(lake).byItsToes(3.2, 0, 1.5));
    }

    @Test
    void inLavaOneDeepItIsNotAndTheShoreTwoStepsWestStaysOpenToIt() {
        var pool = new RoutePlannerTest.Box();
        for (int x = -6; x <= 8; x++) for (int z = -6; z <= 8; z++) {
            pool.set(x, -1, z, RoutePlannerTest.Block.STONE);
            if (x >= 1) pool.set(x, 0, z, RoutePlannerTest.Block.LAVA);
            else pool.set(x, 0, z, RoutePlannerTest.Block.STONE);
        }
        var navigator = new Navigator(pool);
        // At x 1.8 the cell 0.6 west is its own, the shore 1.1 west: the check as before allows it.
        assertFalse(navigator.byItsToes(1.8, 0, 1.5), "in the lava already");
        assertTrue(navigator.safeToEnter(new Cell(0, 0, 1)), "the shore");
    }

    @Test
    void onlyOntoItsBlock() {
        var navigator = new Navigator(ledge(-13));
        assertTrue(navigator.offItsToes(3.2, 1.5, new Cell(2, 0, 1)), "back");
        assertFalse(navigator.offItsToes(3.2, 1.5, new Cell(3, 0, 1)), "the cell it is in");
        assertFalse(navigator.offItsToes(3.2, 1.5, new Cell(4, 0, 1)), "out");
        assertFalse(navigator.offItsToes(3.2, 1.5, new Cell(3, 0, 2)), "along the edge");
    }
}
