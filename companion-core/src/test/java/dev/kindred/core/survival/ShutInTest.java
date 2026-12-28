package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kindred.core.route.Cell;
import org.junit.jupiter.api.Test;

class ShutInTest {
    private static final Cell HERE = new Cell(0, 0, 0);

    private static long wait(ShutIn shut, long from, long ticks, Cell feet) {
        for (long t = from; t <= from + ticks; t += 40) shut.over(t, feet, true);
        return from + ticks;
    }

    @Test void overAfterAMinute() {
        var shut = new ShutIn();
        long t = wait(shut, 1_000, ShutIn.LIMIT - 40, HERE);
        assertFalse(shut.over(t + 1, HERE, true));
        assertTrue(shut.over(t + 40, HERE, true));
    }

    @Test void oneBlockFurtherOnItDoesNotBeginAnew() {
        var shut = new ShutIn();
        long t = wait(shut, 0, ShutIn.LIMIT, HERE);
        assertTrue(shut.over(t + 300, new Cell(1, 0, 0), false));
        assertTrue(shut.over(t + 5_000, new Cell(9, 2, 0), true));
        assertFalse(shut.over(t + 5_040, new Cell(17, 0, 0), true));
    }

    @Test void whatLiesBetweenTwoWaitsIsNotCounted() {
        var shut = new ShutIn();
        wait(shut, 0, 600, HERE);
        assertFalse(shut.over(10_000, HERE, true));
        assertEquals(600, shut.waited());
        wait(shut, 10_000, 600, HERE);
        assertTrue(shut.over(10_601, HERE, false));
    }

    @Test void oneSeenBeginsItAgain() {
        var shut = new ShutIn();
        long t = wait(shut, 0, ShutIn.LIMIT, HERE);
        shut.seen();
        assertFalse(shut.over(t + 40, HERE, true));
    }

    @Test void onItsWayOutUntilItIsSixteenOff() {
        var shut = new ShutIn();
        assertFalse(shut.leaving(HERE));
        wait(shut, 0, ShutIn.LIMIT, HERE);
        assertTrue(shut.leaving(new Cell(16, 0, 0)));
        assertFalse(shut.leaving(new Cell(17, 0, 0)));
        shut.seen();
        assertFalse(shut.leaving(HERE));
    }

    @Test void notWaitingNowhereNothing() {
        assertFalse(new ShutIn().over(5, HERE, false));
    }
}
