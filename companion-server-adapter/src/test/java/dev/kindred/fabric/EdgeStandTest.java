package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When a fight is given up at an edge (F-25c6i18). */
class EdgeStandTest {
    private final EdgeStand edge = new EdgeStand();

    /** {@code ticks} at the edge, a step up to it between each two, the foe as told. Whether it was told to give up. */
    private boolean stands(int ticks, double distance, boolean onFoot, double x) {
        boolean over = false;
        for (int i = 0; i < ticks; i++) {
            edge.look(distance, onFoot, x, 0);
            over = edge.stands(distance, x, 0);
            edge.look(distance + 0.2, onFoot, x, 0);
        }
        return over;
    }

    @Test
    void toAndFroAtTheEdgeCountsTogether() {
        assertFalse(stands(EdgeStand.MOST - 1, 12, false, 0));
        assertTrue(stands(1, 12, false, 0));
    }

    @Test
    void afreshOnceTheFoeIsABlockNearer() {
        assertFalse(stands(EdgeStand.MOST - 1, 12, false, 0));
        assertFalse(stands(EdgeStand.MOST - 1, 11, false, 0));
        assertTrue(stands(1, 11, false, 0));
    }

    @Test
    void aMobOnFootThatMovesOnIsComingRound() {
        for (int x = 0; x < 10; x++) assertFalse(stands(EdgeStand.MOST - 1, 12 + x, true, x), "further off on its way round");
        assertTrue(stands(EdgeStand.MOST, 22, true, 9), "it stands still");
    }

    @Test
    void aBlazeThatDriftsIsNot() {
        assertFalse(stands(10, 12, false, 0));
        assertTrue(stands(10, 12, false, 5));
    }
}
