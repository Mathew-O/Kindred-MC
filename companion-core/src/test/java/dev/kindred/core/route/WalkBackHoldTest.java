package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F-25c6k33: when a walk back the way it came is held. */
class WalkBackHoldTest {
    private final WalkBackHold hold = new WalkBackHold();

    private static Cell at(int x, int y) { return new Cell(x, y, 0); }

    private void walk(Cell from, int along) {
        hold.given(from, along, 0);
        hold.ended(true);
    }

    @Test
    void oneThatGotNowhereIsHeldUntilThreeUp() {
        assertFalse(hold.holds(at(2, 0), 9, 0));
        walk(at(2, 0), 9);
        assertTrue(hold.holds(at(1, 0), 9, 10));
        assertEquals(at(2, 0), hold.tell());
        assertNull(hold.tell());
        assertTrue(hold.holds(at(3, 2), 12, 300));
        assertFalse(hold.holds(at(4, 3), 13, 500));
    }

    /** CI's scene: each walk ends further back, two cells off, and the wall is where it began. */
    @Test
    void askedAgainFromWhereOneBeganItIsHeld() {
        walk(at(2, 0), 9);
        assertFalse(hold.holds(at(-2, 0), 5, 10));
        assertTrue(hold.holds(at(2, 0), 11, 20));
        assertTrue(hold.holds(at(1, 0), 10, 30));
    }

    /** {@code times} legs of a way back followed to its end, from {@code from}, {@code left} from its end. */
    private static WalkBackHold legs(int times, Cell from, int left) {
        var own = new WalkBackHold(true);
        for (int i = 0; i < times; i++) {
            own.given(from, left, 10L * i);
            own.ended(true);
            assertFalse(own.holds(at(from.x() + 9, from.y() - 1), left - 3, 10L * i + 5), "nearer its end after leg " + i);
        }
        return own;
    }

    /** F-25c6k48: held as it is asked for the fifth time from about one place, not before; as many legs that ended no higher and no nearer do the same. */
    @Test
    void aWayBackFollowedToItsEndIsHeldAtTheFifthAsking() {
        assertFalse(legs(WalkBackHold.ASKED - 1, at(0, 0), 5).holds(at(1, 0), 5, 100));
        assertTrue(legs(WalkBackHold.ASKED, at(0, 0), 5).holds(at(1, 0), 5, 100));
        assertFalse(legs(WalkBackHold.ASKED, at(0, 0), 5).holds(at(1, 1), 5, 100), "higher");
        assertFalse(legs(WalkBackHold.ASKED, at(0, 0), 5).holds(at(1, 0), 4, 100), "nearer");
        var own = new WalkBackHold(true);
        for (int i = 0; i < WalkBackHold.ASKED; i++) {
            assertFalse(own.holds(at(5 * i, 0), 5, 10L * i), "in vain " + i);
            own.given(at(5 * i, 0), 5, 10L * i);
            own.ended(true);
        }
        assertTrue(own.holds(at(20, 0), 5, 100));
    }

    /** F-25c6k48: a way that winds down comes by where its legs began, lower and further on. */
    @Test
    void aWindingWayFollowedToItsEndIsNotHeld() {
        var own = new WalkBackHold(true);
        for (int leg = 0; leg < 8; leg++) {
            assertFalse(own.holds(at(leg % 2, -14 * leg), 120 - 14 * leg, 60L * leg), "leg " + leg);
            own.given(at(leg % 2, -14 * leg), 120 - 14 * leg, 60L * leg);
            own.ended(true);
        }
    }

    /** F-25c6k48: three up, a way back that ends lower than that is still held; one that ends higher is not. And neither for ever. */
    @Test
    void threeUpOnlyAWayThatEndsHigherIsLetGo() {
        for (boolean higher : new boolean[] {true, false}) {
            var own = legs(WalkBackHold.ASKED, at(0, 0), 5);
            assertTrue(own.holds(at(0, 0), 5, 50, higher));
            assertEquals(!higher, own.holds(at(1, 3), 8, 400, higher), "higher " + higher);
            assertFalse(own.holds(at(1, 3), 8, 400 + WalkBackHold.TIME, higher));
        }
    }

    /** Thirty level before it rises: every leg ends level, further back, and none is held. */
    @Test
    void aLongLevelWayIsWalkedToItsEnd() {
        for (int x = 40; x > 0; x -= 10) {
            assertFalse(hold.holds(at(x, 0), x, 400 - 10L * x));
            walk(at(x, 0), x);
        }
        assertFalse(hold.holds(at(0, 0), 0, 400));
    }

    @Test
    void aWalkUnderWayGoesOn() {
        hold.given(at(2, 0), 9, 0);
        assertFalse(hold.holds(at(1, 0), 10, 5));
        hold.given(at(1, 0), 10, 5);
        hold.ended(true);
        assertTrue(hold.holds(at(2, 0), 9, 10));
    }

    @Test
    void oneRefusedOrDroppedIsNoneToJudgeBy() {
        hold.given(at(2, 0), 9, 0);
        hold.ended(false);
        assertFalse(hold.holds(at(2, 0), 9, 10));
        hold.given(at(2, 0), 9, 20);
        assertFalse(hold.holds(at(2, 0), 9, 300));
        assertFalse(hold.holds(at(2, 0), 9, 310));
    }

    @Test
    void noHigherForLongOrFarOffItIsAskedAgain() {
        walk(at(2, 0), 9);
        assertTrue(hold.holds(at(2, 0), 9, 0));
        assertTrue(hold.holds(at(2, 1), 9, 500));
        assertTrue(hold.holds(at(2, 1), 9, 499 + WalkBackHold.TIME));
        assertFalse(hold.holds(at(2, 1), 9, 500 + WalkBackHold.TIME));
        assertFalse(hold.holds(at(2, 1), 9, 501 + WalkBackHold.TIME));
        walk(at(2, 0), 9);
        assertTrue(hold.holds(at(2, 0), 9, 2_000));
        assertFalse(hold.holds(at(40, 0), 9, 2_010));
        assertTrue(WalkBackHold.TIME > 3 * 300, "A step by hand in deepslate");
    }
}
