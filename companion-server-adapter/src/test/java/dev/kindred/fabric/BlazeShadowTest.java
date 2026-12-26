package dev.kindred.fabric;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Going on in the shadow to where a blaze has a long way round (F-25c6i3f2), on one floor with a wall along x = 0. */
class BlazeShadowTest {
    /** A wall one thick at x = 0 from z = -18 to {@code end}, and nothing past 20 any way; a roof on the floor, so that it is flat. */
    private static Predicate<BlockPos> hall(int end) {
        return c -> c.getY() == 0 && Math.abs(c.getX()) <= 20 && Math.abs(c.getZ()) <= 20 && !(c.getX() == 0 && c.getZ() >= -18 && c.getZ() <= end);
    }

    /** Sight across the wall is stopped; round its end or on one side it is not. */
    private static BiPredicate<BlockPos, BlockPos> sees(int end) {
        return (a, b) -> Integer.signum(a.getX()) == Integer.signum(b.getX()) || a.getZ() > end || b.getZ() > end;
    }

    @Test
    void theWayRoundIsTheBlazesOwn() {
        var flown = BlazeShadow.flown(new BlockPos(-1, 0, 0), hall(3));
        assertEquals(0, flown.get(new BlockPos(-1, 0, 0)));
        assertEquals(10, flown.get(new BlockPos(1, 0, 0)), "four along, two across, four back");
    }

    @Test
    void overTheWallCountsToo() {
        Predicate<BlockPos> low = c -> Math.abs(c.getX()) <= 9 && Math.abs(c.getZ()) <= 20 && c.getY() >= 0 && c.getY() <= 6 && !(c.getX() == 0 && c.getY() < 3);
        assertEquals(2, BlazeShadow.flown(new BlockPos(-1, 4, 0), low).get(new BlockPos(1, 4, 0)));
        assertEquals(8, BlazeShadow.flown(new BlockPos(-1, 0, 0), low).get(new BlockPos(1, 0, 0)), "three up, two over, three down");
    }

    @Test
    void besideTheWallsEndItGoesOnAlongIt() {
        BlockPos feet = new BlockPos(1, 0, 3), blaze = new BlockPos(-1, 0, 1);
        var flown = BlazeShadow.flown(blaze, hall(3));
        assertTrue(BlazeShadow.round(flown, feet, sees(3)) < BlazeShadow.ROUND);
        var further = BlazeShadow.further(feet, flown, c -> hall(3).test(c) && c.getX() > 0 && c.getZ() <= 3, sees(3));
        assertNotNull(further);
        assertTrue(further.round() >= BlazeShadow.ROUND, "round " + further.round());
        assertTrue(further.way().stream().allMatch(c -> c.getX() > 0 && c.getZ() <= 3), "never out of the shadow: " + further.way());
        assertEquals(further.cell(), further.way().getLast());
    }

    @Test
    void withALongWayRoundAlreadyItStays() {
        var flown = BlazeShadow.flown(new BlockPos(-1, 0, -8), hall(3));
        assertNull(BlazeShadow.further(new BlockPos(1, 0, -8), flown, c -> hall(3).test(c) && c.getX() > 0, sees(3)));
    }

    @Test
    void withNoneThatLongTheLongestIsTakenAndWithNoneLongerItStays() {
        BlockPos feet = new BlockPos(1, 0, 3);
        var flown = BlazeShadow.flown(new BlockPos(-1, 0, 1), hall(3));
        int here = BlazeShadow.round(flown, feet, sees(3));
        var two = BlazeShadow.further(feet, flown, c -> c.getX() == 1 && c.getY() == 0 && (c.getZ() == 2 || c.getZ() == 1), sees(3));
        assertNotNull(two);
        assertTrue(two.round() > here && two.round() < BlazeShadow.ROUND, here + " to " + two.round());
        assertNull(BlazeShadow.further(feet, flown, c -> false, sees(3)));
    }

    @Test
    void itWalksEachStraightRunToItsEnd() {
        BlockPos start = new BlockPos(0, 0, 0), a = new BlockPos(1, 0, 0), b = new BlockPos(2, 0, 0), c = new BlockPos(2, 0, 1);
        var way = List.of(a, b, c);
        assertEquals(b, BlazeShadow.next(way, start, start));
        assertEquals(b, BlazeShadow.next(way, start, a));
        assertEquals(c, BlazeShadow.next(way, start, b));
        assertNull(BlazeShadow.next(way, start, c), "there");
        assertNull(BlazeShadow.next(way, start, new BlockPos(5, 0, 5)), "off the way");
        assertEquals(b, BlazeShadow.next(way, start, a.up()), "jumping as it sprints");
    }

    @Test
    void aPartATickItFindsTheSameCell() {
        for (int end = 1; end <= 6; end++) for (int z = -4; z <= end; z++) for (int x = 1; x <= 3; x++) {
            int wall = end;
            BlockPos feet = new BlockPos(x, 0, z), blaze = new BlockPos(-2, 0, end - 2);
            Predicate<BlockPos> shadow = c -> hall(wall).test(c) && c.getX() > 0 && c.getZ() <= wall;
            var once = BlazeShadow.further(feet, BlazeShadow.flown(blaze, hall(end)), shadow, sees(end));
            for (int slice : new int[] {1, 7, BlazeShadow.SLICE}) {
                var search = new BlazeShadow.Search(blaze, hall(end));
                while (!search.follow(slice)) { }
                assertEquals(once, search.further(feet, shadow, sees(end)), "wall to " + end + ", from " + feet + ", " + slice + " a tick");
            }
        }
    }

    @Test
    void theBlazesWayTakesFiveTicksAtMost() {
        var search = new BlazeShadow.Search(BlockPos.ORIGIN, cell -> true);
        int ticks = 1;
        while (!search.follow(BlazeShadow.SLICE)) ticks++;
        assertEquals(2625, search.cells());
        assertEquals(5, ticks, "and the walk over it in a sixth");
    }
}
