package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class KitWalkTest {
    /** A stair from daylight at 0, 64, 0, one along and one down a step. */
    private static List<Cell> stair(int steps) {
        var way = new ArrayList<Cell>();
        for (int i = 0; i <= steps; i++) way.add(new Cell(i, 64 - i, 0));
        return way;
    }

    /** Walks it as a planner that always gets there would; the legs it was given. */
    private static List<KitWalk.Step> walked(KitWalk walk, Cell from) {
        var legs = new ArrayList<KitWalk.Step>();
        Cell at = from;
        for (int i = 0; i < 50; i++) {
            var step = walk.next(at, 100);
            if (step.isEmpty()) break;
            legs.add(step.get());
            at = step.get().to();
            walk.ended(at, at);
        }
        assertNull(walk.why());
        assertTrue(walk.arrived(at), "there: " + at);
        return legs;
    }

    @Test void toTheMouthThenDownItsOwnWayALegAtATime() {
        var legs = walked(new KitWalk(stair(40), new Cell(40, 24, 0), 0), new Cell(100, 64, 0));
        assertEquals(new KitWalk.Step(new Cell(0, 64, 0), false), legs.getFirst());
        assertTrue(legs.stream().skip(1).allMatch(KitWalk.Step::own));
        assertEquals(new Cell(14, 50, 0), legs.get(1).to());
        assertEquals(new Cell(40, 24, 0), legs.getLast().to());
    }

    @Test void furtherThanOneWalkInAsManyAsItTakes() {
        var legs = walked(new KitWalk(List.of(), new Cell(400, 64, 0), 0), new Cell(0, 64, 0));
        assertEquals(4, legs.size());
        for (int i = 1; i < legs.size(); i++) assertTrue(legs.get(i).to().squaredDistance(legs.get(i - 1).to()) <= 129 * 129);
    }

    @Test void aSideTripOfItsWayInIsLeftOut() {
        var in = stair(5);
        for (int z : new int[] {1, 2, 3, 2, 1, 0}) in.add(new Cell(5, 59, z));
        for (int i = 6; i <= 10; i++) in.add(new Cell(i, 64 - i, 0));
        assertEquals(10, new KitWalk(in, new Cell(10, 54, 0), 0).steps());
    }

    @Test void aWayInThatEndsElsewhereIsNone() {
        var walk = new KitWalk(stair(10), new Cell(60, 54, 0), 0);
        assertEquals(0, walk.steps());
        assertEquals(new Cell(60, 54, 0), walk.begins());
    }

    @Test void blockedPartwayItTriesThreeTimesAndIsOverForGood() {
        var walk = new KitWalk(stair(40), new Cell(40, 24, 0), 0);
        Cell stuck = new Cell(10, 54, 0);
        for (int i = 0; i < 3; i++) {
            var leg = walk.next(stuck, 100).orElseThrow();
            walk.ended(leg.to(), stuck);
        }
        assertTrue(walk.why().contains("tried 3 times"), walk.why());
        assertTrue(walk.next(stuck, 101).isEmpty());
        assertTrue(walk.next(new Cell(0, 64, 0), 102).isEmpty());
    }

    @Test void aWalkCutShortThatBroughtItNearerIsNoMiss() {
        var walk = new KitWalk(List.of(), new Cell(100, 64, 0), 0);
        for (int x = 0; x < 90; x += 10) {
            var leg = walk.next(new Cell(x, 64, 0), 100).orElseThrow();
            walk.ended(leg.to(), new Cell(x + 10, 64, 0));
            assertNull(walk.why());
        }
    }

    @Test void knockedOffItsWayItGoesBackToWhereItLeftIt() {
        var walk = new KitWalk(stair(40), new Cell(40, 24, 0), 0);
        var leg = walk.next(new Cell(14, 50, 0), 100).orElseThrow();
        walk.ended(leg.to(), new Cell(14, 50, 8));
        var step = walk.next(new Cell(14, 50, 8), 110).orElseThrow();
        assertEquals(new KitWalk.Step(new Cell(14, 50, 0), false), step);
    }

    @Test void askedOnEveryTickTheLegStaysTheSameAndIsNoMiss() {
        var walk = new KitWalk(stair(40), new Cell(40, 24, 0), 0);
        var first = walk.next(new Cell(0, 64, 0), 100).orElseThrow();
        for (int i = 1; i < 12; i++) assertEquals(first, walk.next(new Cell(i, 64 - i, 0), 100 + i).orElseThrow());
        walk.ended(first.to(), new Cell(12, 52, 0));
        assertNull(walk.why());
        assertEquals(new Cell(26, 38, 0), walk.next(new Cell(12, 52, 0), 113).orElseThrow().to());
    }

    @Test void afterTenMinutesItIsOver() {
        var walk = new KitWalk(List.of(), new Cell(100, 64, 0), 0);
        assertTrue(walk.next(new Cell(0, 64, 0), KitWalk.LASTS).isPresent());
        assertTrue(walk.next(new Cell(0, 64, 0), KitWalk.LASTS + 1).isEmpty());
        assertNotNull(walk.why());
    }

    @Test void thereItIsGivenNoMore() {
        var walk = new KitWalk(stair(10), new Cell(10, 54, 0), 0);
        assertTrue(walk.next(new Cell(10, 54, 0), 100).isEmpty());
        assertNull(walk.why());
    }

    @Test void theEndOfALegIsNotHeldAgainstTheNextOne() {
        var walk = new KitWalk(stair(40), new Cell(40, 24, 0), 0);
        var first = walk.next(new Cell(0, 64, 0), 100).orElseThrow();
        Cell near = new Cell(13, 51, 0);
        var second = walk.next(near, 110).orElseThrow();
        assertNotEquals(first.to(), second.to());
        for (int i = 0; i < 5; i++) walk.ended(first.to(), near);
        assertNull(walk.why());
        assertEquals(second, walk.next(near, 111).orElseThrow());
    }

    @Test void aLegThatBroughtItNoNearerIsToldTillOneDoes() {
        var walk = new KitWalk(List.of(), new Cell(100, 64, 0), 0);
        Cell hole = new Cell(0, 58, 0);
        assertFalse(walk.missed());
        walk.ended(walk.next(hole, 100).orElseThrow().to(), hole);
        assertTrue(walk.missed());
        walk.ended(walk.next(new Cell(1, 64, 0), 300).orElseThrow().to(), new Cell(40, 64, 0));
        assertFalse(walk.missed());
    }
}
