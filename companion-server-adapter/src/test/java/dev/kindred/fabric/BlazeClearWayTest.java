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
        var way = way(bx, bz, walkable, wanted);
        return way == null ? null : way.cell();
    }

    private static BlazeClearWay.Way way(double bx, double bz, Predicate<BlockPos> walkable, BlockPos... wanted) {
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

    @Test
    void itWalksStraightThereWhereThatIsClear() {
        assertEquals(new BlockPos(-3, 0, -3), way(5.5, 0.5, c -> true, new BlockPos(-3, 0, -3)).next());
    }

    @Test
    void whereTheStraightWalkPassesTheBlazeItWalksTheWaysCornerFirst() {
        // The blaze four east, the cell seven east: straight there leads through the blaze, the way goes round it.
        BlockPos far = new BlockPos(7, 0, 0);
        var way = way(4.5, 0.5, c -> true, far);
        assertEquals(far, way.cell());
        assertTrue(!way.next().equals(far), "a corner first: " + way.next());
        double dx = way.next().getX() - 0.0, dz = way.next().getZ() - 0.0;
        for (double t = 0; t <= 1; t += 0.05) assertTrue(Math.hypot(0.5 + dx * t - 4.5, 0.5 + dz * t - 0.5) >= BlazeClearWay.CLEAR - 1e-6, "clear at " + t + " of the walk to " + way.next());
    }
}
