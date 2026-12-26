package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HomeFromAsideTest {
    private static final Cell HOME = new Cell(0, -50, 0);

    private static Optional<Side> way(int x, int z, Side... barred) {
        return HomeFromAside.way(new Cell(x, 0, z), null, HOME, 6, side -> java.util.List.of(barred).contains(side));
    }

    @Test void alongTheLongerWayFirst() {
        assertEquals(Optional.of(Side.EAST), way(-22, 5));
        assertEquals(Optional.of(Side.NORTH), way(-5, 22));
        assertEquals(Optional.of(Side.WEST), way(9, 9), "as long: along x");
    }

    @Test void barredThereAlongTheShorter() {
        assertEquals(Optional.of(Side.NORTH), way(-22, 5, Side.EAST));
        assertTrue(way(-22, 0, Side.EAST).isEmpty(), "in line with it there is no shorter way");
        assertTrue(way(-22, 5, Side.EAST, Side.NORTH).isEmpty());
    }

    @Test void byTheColumnItsStairsWindAsEver() {
        assertTrue(way(3, 4).isEmpty());
        assertEquals(Optional.of(Side.WEST), way(6, 0));
    }

    @Test void neverBackUnderTheCellItCameFrom() {
        var feet = new Cell(-22, 0, 5);
        assertEquals(Optional.of(Side.NORTH), HomeFromAside.way(feet, new Cell(-21, 1, 5), HOME, 6, side -> false));
    }

    @Test void aDangerOnceUnderItIsLeftBehindAndTheWayHomeIsWalkedOnTheWayDown() {
        // The near start's own figures: a mark at -24, gone aside 24 west of it at -23, the portal 27 down, 22 across and 5 along.
        Cell mark = new Cell(3, -24, 5), at = new Cell(-22, -23, 5), from = null;
        while (at.y() > HOME.y()) {
            Cell feet = at;
            var side = HomeFromAside.way(feet, from, HOME, 6, s -> {
                Cell step = feet.offset(s).down();
                return mark.y() <= step.y() + 4 && mark.y() >= step.y() - 24 && Math.hypot(step.x() - mark.x(), step.z() - mark.z()) < 24;
            });
            if (side.isEmpty()) break;
            from = at;
            at = at.offset(side.get()).down();
        }
        assertTrue(Math.hypot(at.x(), at.z()) < 6, "at " + at);
    }
}
