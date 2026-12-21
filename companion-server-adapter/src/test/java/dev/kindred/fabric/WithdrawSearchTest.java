package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/** The withdraw's look tries at most {@value WithdrawSearch#TRIES} standable cells, nearest first (F-25c6i3c). */
class WithdrawSearchTest {
    private static List<BlockPos> cells(int n) {
        var cells = new ArrayList<BlockPos>();
        for (int i = 0; i < n; i++) cells.add(new BlockPos(i, 64, 0));
        return cells;
    }

    @Test
    void withNoCellPassingItNeverTriesMoreThanItsCap() {
        var tried = new AtomicInteger();
        assertNull(WithdrawSearch.first(cells(12_000), c -> true, c -> {
            tried.incrementAndGet();
            return false;
        }));
        assertEquals(WithdrawSearch.TRIES, tried.get());
    }

    @Test
    void cellsItCannotStandOnAreNotTries() {
        var tried = new AtomicInteger();
        // Every other cell standable: the cap counts only those.
        assertNull(WithdrawSearch.first(cells(12_000), c -> c.getX() % 2 == 0, c -> {
            tried.incrementAndGet();
            return false;
        }));
        assertEquals(WithdrawSearch.TRIES, tried.get());
    }

    @Test
    void theNearestPassingCellWithinTheCapIsFoundAndOnePastItIsNot() {
        var list = cells(1_000);
        assertEquals(list.get(WithdrawSearch.TRIES - 1), WithdrawSearch.first(list, c -> true, c -> c.getX() >= WithdrawSearch.TRIES - 1));
        assertNull(WithdrawSearch.first(list, c -> true, c -> c.getX() == WithdrawSearch.TRIES));
    }
}
