package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Where a dig broke into water, and where to dig instead (F-25c6k24). */
class WaterMarksTest {
    private static final String LAND = "overworld";
    private static final Cell PORTAL = new Cell(0, -25, 0);
    private final WaterMarks marks = new WaterMarks();

    /** The ground stood on along a straight walk in to the portal's column, from {@code far} off. */
    private static List<Cell> walkedIn(int far) {
        var stood = new ArrayList<Cell>();
        for (int x = far; x >= 0; x--) stood.add(new Cell(x, 63, 0));
        return stood;
    }

    private Optional<Cell> start(List<Cell> stood, int failed, Set<Cell> spent) {
        return marks.start(LAND, stood, c -> true, c -> false, PORTAL, 7, WaterMarks.clear(failed), spent);
    }

    @Test
    void eachStartIsFartherFromEveryMark() {
        marks.note(LAND, new Cell(10, 48, 0));
        assertEquals(Optional.of(new Cell(34, 63, 0)), start(walkedIn(96), 0, Set.of()), "24 clear");
        marks.note(LAND, new Cell(34, 48, 0));
        assertEquals(Optional.of(new Cell(74, 63, 0)), start(walkedIn(96), 1, Set.of()), "40 clear of both");
        marks.note(LAND, new Cell(74, 48, 0));
        assertEquals(Optional.empty(), start(walkedIn(96), 2, Set.of()), "none 56 clear of all three");
        assertEquals(56, WaterMarks.clear(9));
    }

    @Test
    void groundItOnlyJumpedOverOrThatIsByWaterOrTriedIsNoStart() {
        marks.note(LAND, new Cell(10, 48, 0));
        var stood = new ArrayList<>(walkedIn(96));
        stood.add(new Cell(34, 64, 0));
        assertEquals(Optional.of(new Cell(34, 63, 0)), start(stood, 0, Set.of()), "not the jump over it");
        assertEquals(Optional.of(new Cell(50, 63, 0)), start(stood, 0, Set.of(new Cell(34, 63, 0))), "well off the one tried");
        assertEquals(Optional.of(new Cell(40, 63, 0)), marks.start(LAND, stood, c -> true, c -> c.x() == 36, PORTAL, 7, 24, Set.of()), "back from the water");
        assertEquals(Optional.of(new Cell(60, 63, 0)), marks.start(LAND, stood, c -> c.x() >= 60, c -> false, PORTAL, 7, 24, Set.of()), "stood dry");
        assertEquals(Optional.empty(), marks.start(LAND, List.of(new Cell(60, -20, 0)), c -> true, c -> false, PORTAL, 7, 24, Set.of()), "not above it");
    }

    @Test
    void marksAreOfTheirDimensionAndTheOldestAreLetGo() {
        assertTrue(marks.note(LAND, new Cell(0, 48, 0)));
        assertFalse(marks.note(LAND, new Cell(0, 48, 0)), "the same again is no new mark");
        assertEquals(Double.MAX_VALUE, marks.clearOf("nether", new Cell(0, 48, 0)));
        for (int i = 1; i <= WaterMarks.LIMIT; i++) marks.note(LAND, new Cell(1000 * i, 48, 0));
        assertEquals(WaterMarks.LIMIT, marks.size());
        assertEquals(1000, marks.clearOf(LAND, new Cell(0, 48, 0)));
    }

    @Test
    void theStaircaseWindsOnTheFarSideOfItsStart() {
        marks.note(LAND, new Cell(10, 48, 0));
        assertEquals(new Cell(40, 63, 0), marks.shaft(LAND, new Cell(34, 63, 0)));
        assertEquals(new Cell(10 + 6, 63, 0), marks.shaft(LAND, new Cell(10, 63, 0)), "right over it, any way will do");
    }

    @Test
    void twoWetSidesAreTheWatersRefusalAndOneIsNot() {
        assertTrue(WaterMarks.forWater("dig down: NORTH liquid under the step; EAST liquid by the landing; SOUTH liquid under the step; WEST liquid under the step;"));
        assertFalse(WaterMarks.forWater("dig down: NORTH liquid by the landing; EAST cannot break 1, 2, 3; SOUTH cannot break 1, 2, 3; WEST cannot break 1, 2, 3;"));
        assertFalse(WaterMarks.forWater("dig down: NORTH liquid under the step; EAST liquid under the step; SOUTH danger below; WEST danger below;"));
        assertFalse(WaterMarks.forWater("dig down: NORTH a drop past the step; EAST a drop past the step; SOUTH a drop past the step; WEST a drop past the step;"));
    }

    /**
     * F-25c6k25, with tenR6's own figures: its mark at -12, 58, 62, the player circling in its portal's column at -5, 53, 62. Seven across, the mark barred
     * it; five below, it is a place to dig from once no farther start is left. Not beside a mark, and not twice in one place.
     */
    @Test
    void withNoFartherStartLeftItMayDigFromUnderTheWaterOnceAPlace() {
        var marks = new WaterMarks();
        marks.note("overworld", new Cell(-12, 58, 62));
        Cell column = new Cell(-5, 53, 62);
        assertTrue(marks.clearOf("overworld", column) < WaterMarks.clear(0), "barred by the rule across");
        assertTrue(marks.lastPlace("overworld", column, java.util.List.of()));
        assertFalse(marks.lastPlace("overworld", new Cell(-11, 56, 62), java.util.List.of()), "2.2 from the mark");
        assertTrue(marks.lastPlace("overworld", new Cell(-12, 54, 62), java.util.List.of()), "four right under it");
        assertTrue(marks.lastPlace("the_nether", new Cell(-12, 58, 62), java.util.List.of()), "no mark of this dimension's");
        assertFalse(marks.lastPlace("overworld", new Cell(-3, 50, 62), java.util.List.of(column)), "tried 3.6 off");
        assertTrue(marks.lastPlace("overworld", new Cell(3, 53, 62), java.util.List.of(column)), "eight off is another place");
        marks.note("overworld", new Cell(-6, 48, 63));
        assertFalse(marks.lastPlace("overworld", new Cell(-6, 45, 63), java.util.List.of(column)), "water met there: a mark of its own");
        var six = new java.util.ArrayList<Cell>();
        for (int i = 0; i < WaterMarks.LAST_TRIES - 1; i++) six.add(new Cell(100 + 10 * i, 53, 62));
        assertTrue(marks.lastPlace("overworld", column, six), "a sixth");
        six.add(new Cell(200, 53, 62));
        assertFalse(marks.lastPlace("overworld", column, six), "and no seventh for one portal");
    }

    @Test
    void overAnOpenCaveOnlyWithADropOnAllFourSides() {
        assertTrue(WaterMarks.overACave("dig down: SOUTH a drop past the step; WEST a drop past the step; NORTH a drop past the step; EAST a drop past the step; "));
        assertFalse(WaterMarks.overACave("dig down: SOUTH a drop past the step; WEST a drop past the step; NORTH liquid by the landing; EAST a drop past the step; "));
        assertFalse(WaterMarks.overACave("dig down: SOUTH a drop past the step; WEST a drop past the step; NORTH a drop past the step; "));
        assertFalse(WaterMarks.overACave(""));
        assertFalse(WaterMarks.forWater("dig down: SOUTH a drop past the step; WEST a drop past the step; NORTH a drop past the step; EAST a drop past the step; "));
    }
}
