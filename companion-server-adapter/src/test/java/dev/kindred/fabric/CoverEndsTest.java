package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * In plain terms: a hurt AI player hiding from a blaze picks a spot the blaze cannot see from where it is now nor from where
 * it could come round the wall's ends; with no such spot, it still takes the nearest one hidden now.
 *
 * Technical: F-25c6i3f1. {@link WithdrawSearch#firstDeep} refuses a cell hidden now but seen from an end point, takes the
 * nearest hidden-now cell when none passes past the ends, and keeps {@value WithdrawSearch#TRIES}; {@link CoverEnds#round}
 * turns the last-seen eyes about an end toward coming round it.
 */
class CoverEndsTest {
    private static List<BlockPos> cells(int n) {
        var cells = new ArrayList<BlockPos>();
        for (int i = 0; i < n; i++) cells.add(new BlockPos(i, 64, 0));
        return cells;
    }

    @Test
    void aCellHiddenNowButSeenPastAnEndIsRefused() {
        var list = cells(10);
        // Cells 2 and 5 are hidden now; only 5 is hidden past the ends too.
        var found = WithdrawSearch.firstDeep(list, c -> true, c -> Set.of(2, 5).contains(c.getX()), c -> c.getX() == 5);
        assertEquals(list.get(5), found.cell());
        assertTrue(found.deep());
    }

    @Test
    void withNonePastTheEndsTheNearestHiddenNowIsTaken() {
        var list = cells(10);
        var found = WithdrawSearch.firstDeep(list, c -> true, c -> Set.of(2, 5).contains(c.getX()), c -> false);
        assertEquals(list.get(2), found.cell());
        assertFalse(found.deep());
        var none = WithdrawSearch.firstDeep(list, c -> true, c -> false, c -> true);
        assertNull(none.cell());
        assertFalse(none.deep());
    }

    @Test
    void theEndsAreAskedOnlyOfCellsHiddenNowAndTheCapHolds() {
        var asked = new AtomicInteger();
        var tried = new AtomicInteger();
        var found = WithdrawSearch.firstDeep(cells(12_000), c -> true, c -> {
            tried.incrementAndGet();
            return c.getX() % 10 == 0;
        }, c -> {
            asked.incrementAndGet();
            return false;
        });
        assertEquals(WithdrawSearch.TRIES, tried.get());
        assertEquals(WithdrawSearch.TRIES / 10, asked.get());
        assertEquals(0, found.cell().getX());
    }

    @Test
    void theLastSeenEyesTurnRoundTheEndTowardComingRoundIt() {
        // NativeBlazeWorldCoverGameTests' hall from its middle: the blaze last seen at (10, 2.8, 0); the wall's north end
        // corner on its side at (3.5, 2.5), past it north (-z). At 30 degrees the point lands near where main's recording saw
        // it come round (8.0, -2.6); each point keeps the eyes' height and distance.
        double[] eye = {10, 2.8, 0};
        var points = CoverEnds.round(eye, 3.5, 2.5, 0, -1);
        assertEquals(CoverEnds.DEGREES.length, points.size());
        double r = Math.hypot(10 - 3.5, 0 - 2.5);
        for (double[] p : points) {
            assertEquals(2.8, p[1], 1e-9);
            assertEquals(r, Math.hypot(p[0] - 3.5, p[2] - 2.5), 1e-9);
            assertTrue(p[2] < 0, "turned north, past the end: " + p[2]);
        }
        double[] thirty = points.get(1);
        assertEquals(7.9, thirty[0], 0.1);
        assertEquals(-2.9, thirty[2], 0.1);
        // The south end (3.5, 5.5), past it south (+z): turned the other way.
        for (double[] p : CoverEnds.round(eye, 3.5, 5.5, 0, 1)) assertTrue(p[2] > 0, "turned south: " + p[2]);
    }
}
