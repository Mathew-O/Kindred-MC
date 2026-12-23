package dev.kindred.fabric;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The way to a place to hide keeps clear of the blaze (F-25c6i3f4). */
class BlazeClearWayTest {
    private static final BlockPos FEET = new BlockPos(0, 0, 0);

    private static BlockPos first(double bx, double bz, Predicate<BlockPos> walkable, BlockPos... wanted) {
        return BlazeClearWay.first(FEET, 0.5, 0.5, bx, bz, cell -> cell.getY() == 0 && Math.abs(cell.getX()) <= 8 && Math.abs(cell.getZ()) <= 8 && walkable.test(cell), Set.of(wanted)::contains);
    }

    @Test
    void theNearestByTheWayWalkedIsTaken() {
        assertEquals(new BlockPos(-2, 0, 0), first(5.5, 0.5, c -> true, new BlockPos(-2, 0, 0), new BlockPos(-4, 0, 0)));
    }

    @Test
    void aCellWithinTwoAndAHalfOfTheBlazeIsNeverOnTheWay() {
        // The corridor east leads past the blaze: no way.
        assertNull(first(4.5, 0.5, c -> c.getZ() == 0, new BlockPos(7, 0, 0)));
        // With room to go round it, there is one.
        assertEquals(new BlockPos(7, 0, 0), first(4.5, 0.5, c -> true, new BlockPos(7, 0, 0)));
    }

    @Test
    void begunNearerThanThatItNeverComesNearer() {
        // The blaze 2.0 east: the cell beside it is refused, the one away from it taken.
        assertNull(first(2.5, 0.5, c -> true, new BlockPos(1, 0, 0)));
        assertEquals(new BlockPos(-1, 0, 0), first(2.5, 0.5, c -> true, new BlockPos(-1, 0, 0)));
    }

    @Test
    void aCellAlreadyStoodOnIsNoCell() { assertNull(first(5.5, 0.5, c -> true, FEET)); }

    @Test
    void theSearchIsBounded() {
        int[] asked = {0};
        assertNull(BlazeClearWay.first(FEET, 0.5, 0.5, 50, 50, cell -> { asked[0]++; return cell.getY() == 0; }, cell -> false));
        assertTrue(asked[0] <= BlazeClearWay.CELLS * 12, "asked " + asked[0]);
    }
}
