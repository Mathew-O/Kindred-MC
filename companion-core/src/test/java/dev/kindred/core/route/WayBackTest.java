package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The way back over the player's own cells (F-25c6k16): loops cut, dips kept, drops last, closed joins never. */
class WayBackTest {
    private static List<Cell> line(int... xyz) {
        var cells = new ArrayList<Cell>();
        for (int i = 0; i < xyz.length; i += 3) cells.add(new Cell(xyz[i], xyz[i + 1], xyz[i + 2]));
        return cells;
    }

    @Test
    void goesDownThroughADipToDaylight() {
        var in = line(0, 10, 0, 1, 9, 0, 2, 8, 0, 3, 8, 0, 4, 9, 0, 5, 10, 0, 6, 9, 0);
        assertEquals(in.reversed(), WayBack.shortest(in, List.of()));
    }

    @Test
    void aBranchMinesLoopsAreCut() {
        var in = line(0, 5, 0, 1, 4, 0, 2, 4, 0);
        for (int z = 1; z <= 30; z++) in.add(new Cell(2, 4, z));
        for (int z = 29; z >= 0; z--) in.add(new Cell(2, 4, z));
        in.add(new Cell(3, 4, 0));
        assertEquals(line(3, 4, 0, 2, 4, 0, 1, 4, 0, 0, 5, 0), WayBack.shortest(in, List.of()));
    }

    @Test
    void aLoopThatComesBackBesideItselfIsCutThere() {
        var in = line(0, 1, 0, 1, 1, 0, 2, 1, 0, 3, 1, 0, 3, 1, 1, 3, 1, 2, 2, 1, 2, 1, 1, 2, 1, 1, 1);
        assertEquals(line(1, 1, 1, 1, 1, 0, 0, 1, 0), WayBack.shortest(in, List.of()));
    }

    @Test
    void aDropIsTakenOnlyWithNoOtherWay() {
        var drop = line(0, 9, 0, 1, 4, 0);
        assertEquals(drop.reversed(), WayBack.shortest(drop, List.of()));
        // Down by the drop, later up a stair to the same daylight side and down again: the stair is the way back.
        var in = line(0, 9, 0, 1, 4, 0, 1, 4, 1, 1, 5, 2, 1, 6, 3, 1, 7, 4, 1, 8, 5, 0, 9, 5, 0, 9, 4, 0, 9, 3, 0, 9, 2, 0, 9, 1);
        in.addAll(in.subList(2, in.size()).reversed());
        var back = WayBack.shortest(in, List.of());
        assertTrue(back.contains(new Cell(1, 6, 3)), back.toString());
    }

    @Test
    void aClosedJoinIsNeverUsedEitherWay() {
        var in = line(0, 1, 0, 1, 1, 0, 2, 1, 0);
        assertTrue(WayBack.shortest(in, List.of(new WayBack.Join(new Cell(0, 1, 0), new Cell(1, 1, 0)))).isEmpty());
        assertTrue(WayBack.shortest(in, List.of(new WayBack.Join(new Cell(1, 1, 0), new Cell(0, 1, 0)))).isEmpty());
        assertFalse(WayBack.shortest(in, List.of()).isEmpty());
    }

    @Test
    void aLegWalkedInOneGoIsAJoin() {
        var in = line(0, 1, 0, 6, 1, 0, 6, 1, 7);
        assertEquals(in.reversed(), WayBack.shortest(in, List.of()));
    }

    @Test
    void whereItIsAlongTheWayIsTheFurthestCellInReach() {
        var way = line(3, 4, 0, 2, 4, 0, 1, 4, 0, 0, 5, 0);
        assertEquals(1, WayBack.along(way, new Cell(3, 4, 0), 1));
        assertEquals(3, WayBack.along(way, new Cell(0, 5, 0), 1));
        assertEquals(-1, WayBack.along(way, new Cell(9, 4, 9), 1));
    }

    @Test
    void onTheLongestWayInItEndsAndStaysOnItsOwnCells() {
        var random = new Random(16);
        var in = new ArrayList<Cell>();
        Cell at = new Cell(0, 60, 0);
        for (int i = 0; i < 8192; i++) {
            in.add(at);
            at = at.add(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
        }
        var back = WayBack.shortest(in, List.of());
        assertEquals(in.getLast(), back.getFirst());
        assertEquals(in.getFirst(), back.getLast());
        assertTrue(in.containsAll(back));
    }
}
