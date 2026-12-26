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
    private final LedgeStep.Ground ground = new LedgeStep.Ground() {
        @Override public boolean water(Cell c) { return c.y() <= 9 && !solid.contains(c); }
        @Override public boolean open(Cell c) { return air.contains(c); }
        @Override public boolean floor(Cell c) { return solid.contains(c); }
        @Override public Optional<Side> against(Cell c) {
            for (Side side : new Side[] {Side.NORTH, Side.SOUTH, Side.WEST, Side.EAST}) if (solid.contains(c.offset(side))) return Optional.of(side);
            return Optional.empty();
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
}
