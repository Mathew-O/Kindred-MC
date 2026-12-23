package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** When a walk's aim has failed (F-25c6k5). */
class WalkClockTest {
    private final WalkClock clock = new WalkClock();
    private long now;

    private void walk(int ticks, double off, boolean breaking) {
        for (long end = now + ticks; now < end; now += 10) clock.pass(now, off, breaking);
    }

    @Test
    void sixHundredTicksNoNearerAndItHasFailed() {
        walk(590, 160, false);
        assertFalse(clock.failed());
        walk(30, 160, false);
        assertTrue(clock.failed());
        assertEquals(160, clock.nearest());
    }

    @Test
    void aShelterInTheMiddleDoesNotUseItUp() {
        walk(300, 160, false);
        now += 12_000; // The night, dug in: no pass of the walk.
        walk(250, 160, false);
        assertFalse(clock.failed(), "spent " + clock.spent());
        walk(80, 160, false);
        assertTrue(clock.failed());
    }

    @Test
    void aSlowDigPausesItAndDoesNotResetIt() {
        walk(400, 160, false);
        walk(2_000, 160, true);
        assertFalse(clock.failed(), "breaking a block all that while");
        walk(230, 160, false);
        assertTrue(clock.failed(), "and the four hundred before it still count");
    }

    @Test
    void comingNearerStartsItAgainAndToAndFroDoesNot() {
        for (int i = 0; i < 40; i++) walk(100, 160 - 3 * i, false);
        assertFalse(clock.failed(), "nearer each time, as down a stair");
        double nearest = clock.nearest();
        for (int i = 0; i < 7; i++) walk(100, nearest + (i % 2 == 0 ? 20 : 1), false);
        assertTrue(clock.failed(), "to and fro behind the nearest it has been");
    }

    @Test
    void anotherPortalStartsItAfresh() {
        walk(700, 160, false);
        clock.reset();
        assertFalse(clock.failed());
        walk(300, 200, false);
        assertFalse(clock.failed());
    }
}
