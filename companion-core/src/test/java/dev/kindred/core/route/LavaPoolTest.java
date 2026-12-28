package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LavaPoolTest {
    private static Cell at(int x, int y, int z) { return new Cell(x, y, z); }

    @Test void whatTouchesIsOnePoolAndAnotherIsNot() {
        var other = at(4, 0, 0);
        assertEquals(Set.of(at(0, 0, 0), at(1, 0, 0), at(2, 0, 1), at(2, -1, 2)),
                LavaPool.of(at(0, 0, 0), List.of(at(0, 0, 0), at(1, 0, 0), at(2, 0, 1), at(2, -1, 2), other)));
    }

    @Test void aSourceItNoLongerKnowsIsStillThePoolItWasOnItsWayTo() {
        assertEquals(Set.of(at(5, 5, 5)), LavaPool.of(at(5, 5, 5), List.of()));
    }

    @Test void aLakeGoesNoFartherThanTwelve() {
        var lake = new java.util.ArrayList<Cell>();
        for (int x = 0; x <= 40; x++) lake.add(at(x, 0, 0));
        var pool = LavaPool.of(at(0, 0, 0), lake);
        assertTrue(pool.contains(at(LavaPool.WITHIN, 0, 0)));
        assertFalse(pool.contains(at(LavaPool.WITHIN + 1, 0, 0)));
        assertEquals(LavaPool.WITHIN + 1, pool.size());
    }
}
