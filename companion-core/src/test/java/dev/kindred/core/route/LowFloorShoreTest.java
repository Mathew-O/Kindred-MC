package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6n11: on a floor that holds a body lower than lava's surface, lava level with that floor is beside the body. */
class LowFloorShoreTest {
    /** Ground at y 0 across z -3 to 3, lava along z 1 from x 2 to 8, level with it. */
    private static Navigator shore(boolean low) {
        var box = new RoutePlannerTest.Box() {
            @Override public boolean belowLava(int x, int y, int z) { return low && supports(x, y, z); }
        };
        for (int x = -4; x <= 14; x++) for (int z = -3; z <= 3; z++) box.set(x, 0, z, z == 1 && x >= 2 && x <= 8 ? RoutePlannerTest.Block.LAVA : RoutePlannerTest.Block.STONE);
        return new Navigator(box);
    }

    @Test void onAFullBlockItMayStandBesideLavaLevelWithTheFloor() {
        assertTrue(shore(false).standable(new Cell(5, 1, 0)));
    }

    @Test void onALowFloorItMayNot() {
        var navigator = shore(true);
        assertFalse(navigator.standable(new Cell(5, 1, 0)));
        assertTrue(navigator.standable(new Cell(5, 1, -1)), "One further off it may");
        assertTrue(navigator.standable(new Cell(1, 1, 0)), "Lava only at the corner is not beside it");
        assertEquals(1, navigator.shoresRefused());
    }

    @Test void itsRouteAlongThatShoreKeepsOneOff() {
        var route = shore(true).find(new Cell(0, 1, 0), new Cell(10, 1, 0), new Cell(10, 1, 0)::equals, 4000, 96);
        assertTrue(route.complete());
        assertTrue(route.nodes().stream().noneMatch(c -> c.z() == 0 && c.x() >= 2 && c.x() <= 8), route.nodes().toString());
    }

    @Test void begunOnSuchAStandItStillFindsItsWayOff() {
        var route = shore(true).find(new Cell(5, 1, 0), new Cell(5, 1, -3), new Cell(5, 1, -3)::equals, 4000, 96);
        assertTrue(route.complete(), route.nodes().toString());
    }
}
