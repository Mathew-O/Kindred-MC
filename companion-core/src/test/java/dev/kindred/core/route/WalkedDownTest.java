package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Where a player walked down from, and how long a way back up to it is held (F-25c6k16, Amendment 4). */
final class WalkedDownTest {
    /** The failed run's own cells: the walk home set out at (0, -2, 2), the way back's daylight at (0, -5, 0). */
    private static final Cell TOP = new Cell(0, -2, 2), DAYLIGHT = new Cell(0, -5, 0);

    private static WalkedDown down(int to) {
        var walked = new WalkedDown();
        walked.setOut(TOP);
        walked.at(new Cell(5, to, 2), 100);
        return walked;
    }

    @Test void aWayBackToWhereItWalkedDownFromIsHeldForItsTime() {
        var walked = down(-10);
        assertEquals(TOP, walked.near(DAYLIGHT, 100));
        assertEquals(TOP, walked.near(DAYLIGHT, 100 + WalkedDown.HELD - 1));
        assertNull(walked.near(DAYLIGHT, 100 + WalkedDown.HELD));
    }

    @Test void theTimeRunsFromWhenItWasLastSeenBelowOnThatWalk() {
        var walked = down(-10);
        walked.at(new Cell(30, -42, 2), 160);
        assertEquals(TOP, walked.near(DAYLIGHT, 160 + WalkedDown.HELD - 1));
    }

    @Test void aWalkLessFarDownNotesNothing() {
        assertNull(down(-9).near(DAYLIGHT, 100));
    }

    @Test void aWayBackThatEndsElsewhereIsNotHeld() {
        assertNull(down(-10).near(new Cell(9, -2, 2), 100));
    }

    @Test void whatIsNoWalkNotesNothing() {
        var walked = new WalkedDown();
        walked.setOut(TOP);
        walked.setOut(null);
        walked.at(new Cell(0, -40, 2), 100);
        assertNull(walked.near(DAYLIGHT, 100));
    }

    @Test void anotherLifeForgetsIt() {
        var walked = down(-10);
        walked.forget();
        assertNull(walked.near(DAYLIGHT, 100));
    }
}
