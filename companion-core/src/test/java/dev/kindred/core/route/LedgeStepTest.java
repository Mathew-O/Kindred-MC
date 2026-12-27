package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 202 Echo's pocket: water to y 9, air over x 0 and 1, the ledge's block at x 2, y 10, water under it and rock past that. */
class LedgeStepTest {
    private final Set<Cell> solid = new HashSet<>();
    private final Set<Cell> air = new HashSet<>();
    private final Set<Cell> wet = new HashSet<>();
    private final Set<Cell> dry = new HashSet<>();
    private boolean undersides;
    private final LedgeStep.Ground ground = new LedgeStep.Ground() {
        @Override public boolean water(Cell c) { return c.y() <= 9 && !solid.contains(c); }
        @Override public boolean open(Cell c) { return air.contains(c); }
        @Override public boolean floor(Cell c) { return solid.contains(c); }
        @Override public boolean digs(Cell c) { return solid.contains(c) && !wet.contains(c); }
        @Override public boolean knownDry(Cell c) { return dry.contains(c); }
        @Override public Optional<Side> against(Cell c) {
            for (Side side : new Side[] {Side.NORTH, Side.SOUTH, Side.WEST, Side.EAST}) if (solid.contains(c.offset(side))) return Optional.of(side);
            return undersides && solid.contains(c.up()) ? Optional.of(Side.UP) : Optional.empty();
        }
    };

    private void pocket() {
        for (int x = 0; x <= 1; x++) for (int y = 10; y <= 12; y++) air.add(new Cell(x, y, 0));
        for (int x = 2; x <= 5; x++) for (int y = 11; y <= 12; y++) air.add(new Cell(x, y, 0));
        solid.add(new Cell(2, 10, 0));
        solid.add(new Cell(3, 9, 0));
    }

    @Test
    void twoBlocksTheFirstUnderTheLedge() {
        pocket();
        var one = LedgeStep.next(ground, new Cell(0, 9, 0), c -> true).orElseThrow();
        assertEquals(new Cell(2, 9, 0), one.put());
        assertEquals(new Cell(1, 9, 0), one.stand());
        assertEquals(new Cell(2, 11, 0), one.ledge());
        assertFalse(one.last());
        solid.add(one.put());
        var two = LedgeStep.next(ground, new Cell(0, 9, 0), c -> true).orElseThrow();
        assertEquals(new Cell(1, 9, 0), two.put());
        assertTrue(two.last());
    }

    @Test
    void itsBodyInTheWayTheStepIsStillNamed() {
        pocket();
        solid.add(new Cell(2, 9, 0));
        Cell at = new Cell(1, 9, 0);
        assertEquals(at, LedgeStep.next(ground, at, c -> !c.equals(at)).orElseThrow().put());
    }

    @Test
    void noLedgeNoRoomOrNothingToPutItAgainstNoStep() {
        assertTrue(LedgeStep.next(ground, new Cell(0, 9, 0), c -> true).isEmpty());
        pocket();
        air.remove(new Cell(1, 12, 0));
        assertTrue(LedgeStep.next(ground, new Cell(0, 9, 0), c -> true).isEmpty(), "no head room over the block");
        pocket();
        solid.remove(new Cell(3, 9, 0));
        assertTrue(LedgeStep.next(ground, new Cell(0, 9, 0), c -> true).isEmpty(), "open water all round");
    }

    @Test
    void threeBlocksOrSixMovesAsideAreAllOfThoseUntilItStandsDry() {
        var use = new LedgeStep.Use();
        use.put();
        use.put();
        assertFalse(use.spent(), "the two a ledge takes");
        use.put();
        assertTrue(use.spent());
        assertFalse(use.ended(), "up the step the third block made it still goes");
        use.clear();
        assertFalse(use.spent());
        for (int i = 0; i < 5; i++) use.aside();
        assertFalse(use.spent());
        use.aside();
        assertTrue(use.spent());
        assertFalse(use.ended());
    }

    @Test
    void sixRefusalsEndItUpIncluded() {
        var use = new LedgeStep.Use();
        for (int i = 0; i < 5; i++) assertTrue(use.failed());
        assertFalse(use.ended());
        assertFalse(use.failed());
        assertTrue(use.ended());
        use.clear();
        assertFalse(use.ended());
    }

    @Test
    void theStepMadeTheLedgeIsReady() {
        pocket();
        Cell at = new Cell(0, 9, 0);
        assertTrue(LedgeStep.ready(ground, at).isEmpty());
        solid.add(new Cell(2, 9, 0));
        assertTrue(LedgeStep.ready(ground, at).isEmpty(), "under the ledge, no head room over it");
        solid.add(new Cell(1, 9, 0));
        assertEquals(new Cell(2, 11, 0), LedgeStep.ready(ground, at).orElseThrow());
    }

    private static final Cell TOP = new Cell(0, 9, 0);

    /** A shaft one wide over the water at x 0, z 0, a ledge to the north and one to the south. */
    private void shaft() {
        undersides = true;
        for (int y = 10; y <= 13; y++) air.add(new Cell(0, y, 0));
        for (int z : new int[] {-1, 1}) {
            solid.add(new Cell(0, 10, z));
            air.add(new Cell(0, 11, z));
            air.add(new Cell(0, 12, z));
        }
    }

    private static boolean clear(Cell c) { return !c.equals(TOP); }

    @Test
    void oneWideNoBlockIsSpentThatTheNextCannotFollow() {
        shaft();
        assertTrue(LedgeStep.next(ground, TOP, LedgeStepTest::clear).isEmpty());
        solid.add(new Cell(0, 9, -1));
        assertTrue(LedgeStep.next(ground, TOP, LedgeStepTest::clear).isEmpty(), "its own column, and no cell aside");
        assertEquals(TOP, LedgeStep.next(ground, TOP, c -> true).orElseThrow().put(), "bobbed clear of it, a face there: right under it");
    }

    @Test
    void oneWideTheBlockGoesUnderALedgeItCanDig() {
        shaft();
        wet.add(new Cell(0, 10, -1));
        var shaft = LedgeStep.shaft(ground, TOP, LedgeStepTest::clear).orElseThrow();
        assertEquals(new Cell(0, 9, 1), shaft.step().orElseThrow().put());
        assertEquals(new Cell(0, 11, 1), shaft.step().orElseThrow().ledge());
        assertFalse(shaft.made());
        solid.add(new Cell(0, 9, 1));
        shaft = LedgeStep.shaft(ground, TOP, LedgeStepTest::clear).orElseThrow();
        assertTrue(shaft.made(), "there already: the climb goes on from it");
        assertTrue(shaft.step().isEmpty());
        solid.remove(new Cell(0, 10, 1));
        air.add(new Cell(0, 10, 1));
        wet.remove(new Cell(0, 10, -1));
        shaft = LedgeStep.shaft(ground, TOP, LedgeStepTest::clear).orElseThrow();
        assertTrue(shaft.made() && shaft.step().isEmpty(), "its wall dug: no second block under the other ledge");
    }

    @Test
    void oneWideABlockUnderTheWrongLedgeIsNoStep() {
        shaft();
        wet.add(new Cell(0, 10, -1));
        solid.add(new Cell(0, 9, -1));
        assertEquals(new Cell(0, 9, 1), LedgeStep.shaft(ground, TOP, LedgeStepTest::clear).orElseThrow().step().orElseThrow().put());
    }

    @Test
    void oneWideTheLedgeKnownDryBehindComesFirstAndWithNoneToDigNothing() {
        shaft();
        assertEquals(new Cell(0, 9, -1), LedgeStep.shaft(ground, TOP, LedgeStepTest::clear).orElseThrow().step().orElseThrow().put());
        dry.add(new Cell(0, 10, 2));
        assertEquals(new Cell(0, 9, 1), LedgeStep.shaft(ground, TOP, LedgeStepTest::clear).orElseThrow().step().orElseThrow().put());
        wet.add(new Cell(0, 10, -1));
        wet.add(new Cell(0, 10, 1));
        var none = LedgeStep.shaft(ground, TOP, LedgeStepTest::clear).orElseThrow();
        assertTrue(none.step().isEmpty() && !none.made() && !none.later());
        assertEquals(2, none.ledges());
    }

    @Test
    void withACellAsideItIsNoShaft() {
        pocket();
        assertTrue(LedgeStep.shaft(ground, new Cell(1, 9, 0), c -> true).isEmpty());
        assertEquals(new Cell(0, 9, 0), LedgeStep.aside(ground, new Cell(1, 9, 0), null).orElseThrow());
        assertTrue(LedgeStep.aside(ground, new Cell(1, 9, 0), new Cell(0, 9, 0)).isEmpty());
    }
}
