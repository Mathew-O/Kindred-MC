package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A cell only climbed from is set aside and not refused; one refused is both (F-25c6k23). */
class SetAsideRefusedTest {
    private static final long CELL = new Cell(-81, 49, 2).asLong();

    @Test
    void aCellClimbedFromIsSetAsideAndNotRefused() {
        var aside = new SetAside();
        aside.leftBehind(CELL, 2_400);
        assertTrue(aside.blocked(CELL, 100), "not stepped back down into");
        assertFalse(aside.refused(CELL, 100), "nothing refused it");
        assertFalse(aside.blocked(CELL, 2_400));
    }

    @Test
    void aRefusalStandsWhicheverCameFirst() {
        var aside = new SetAside();
        aside.leftBehind(CELL, 2_400);
        aside.until(CELL, 1_200);
        assertTrue(aside.refused(CELL, 1_199));
        assertFalse(aside.refused(CELL, 1_200), "its own time, not the longer one of having been climbed from");
        assertTrue(aside.blocked(CELL, 1_200));
        var other = new SetAside();
        other.avoid(new Cell(-81, 49, 2), true, false, 0, new Cell(-80, 48, 2));
        other.leftBehind(CELL, 10);
        assertTrue(other.refused(CELL, 100));
        other.forgetFrom(from -> true);
        assertFalse(other.refused(CELL, 100));
        assertFalse(other.blocked(CELL, 100));
    }

    @Test
    void whatIsPutOrClearedIsSoForBoth() {
        var aside = new SetAside();
        aside.until(CELL, 5_000);
        aside.put(CELL, 100);
        assertFalse(aside.refused(CELL, 100));
        aside.put(CELL, 5_000);
        assertTrue(aside.refused(CELL, 100));
        aside.clear();
        assertFalse(aside.refused(CELL, 100));
    }
}
