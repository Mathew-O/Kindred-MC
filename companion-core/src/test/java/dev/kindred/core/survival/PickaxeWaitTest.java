package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kindred.core.survival.PickaxeWait.Verdict;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** F-25c6n31: a pickaxe first, and an end to it. */
class PickaxeWaitTest {
    private static long run(PickaxeWait wait, long from, long to, boolean step, int has) {
        for (long tick = from; tick < to; tick++) if (wait.pass(tick, step, has) == Verdict.OVER) return tick;
        return -1;
    }

    @Test
    void withNoStepTowardOneItNeverBegins() {
        var wait = new PickaxeWait();
        assertEquals(-1, run(wait, 0, 5000, false, 0));
        assertFalse(wait.on());
        assertEquals(Verdict.BEGINS, wait.pass(5000, true, 0));
        assertTrue(wait.on());
        assertEquals(Verdict.STEP, wait.pass(5001, true, 0));
    }

    @Test
    void givenUpItBeginsAgainAtATableComeToHandOnceATable() {
        var wait = new PickaxeWait();
        Set<Long> none = Set.of(), first = Set.of(7L), other = Set.of(8L), carried = Set.of(PickaxeWait.IN_PACK);
        wait.pass(0, true, 0, none); // Its table is out of reach.
        for (long tick = 1; tick <= 1 + PickaxeWait.NO_STEP; tick++) wait.pass(tick, false, 0, none);
        assertFalse(wait.on());
        assertFalse(wait.again());
        assertEquals(Verdict.NONE, wait.pass(200, true, 0, none), "a step, but no table at hand");
        assertEquals(Verdict.NONE, wait.pass(201, false, 0, first), "a table at hand, but no step");
        assertEquals(Verdict.BEGINS, wait.pass(202, true, 0, first));
        assertTrue(wait.again());
        assertEquals(Verdict.STEP, wait.pass(203, true, 0, first));
        assertEquals(Verdict.OVER, wait.pass(203 + PickaxeWait.BOUND, true, 0, first), "its bound as before");
        for (long tick = 2000; tick < 9000; tick += 500) {
            assertEquals(Verdict.NONE, wait.pass(tick, true, 0, first), "never by turns at one table");
            assertEquals(Verdict.NONE, wait.pass(tick + 1, true, 0, none));
        }
        assertEquals(Verdict.BEGINS, wait.pass(9000, true, 0, other), "another table");
        assertEquals(Verdict.STEP, wait.pass(9001, true, 0, carried), "taken along: tried with it");
        assertEquals(Verdict.OVER, wait.pass(9001 + PickaxeWait.BOUND, true, 0, carried));
        assertEquals(Verdict.NONE, wait.pass(12_000, true, 0, Set.of(7L, 8L, PickaxeWait.IN_PACK)));
        wait.reset();
        assertFalse(wait.again());
        assertEquals(Verdict.BEGINS, wait.pass(12_001, true, 0, first));
    }

    @Test
    void givenUpWithItsTableAtHandItDoesNotBeginAgainThere() {
        var wait = new PickaxeWait();
        wait.pass(0, true, 9, Set.of(PickaxeWait.IN_PACK));
        assertEquals(Verdict.OVER, wait.pass(PickaxeWait.BOUND, true, 9, Set.of(PickaxeWait.IN_PACK)));
        assertEquals(Verdict.NONE, wait.pass(PickaxeWait.BOUND + 1, true, 9, Set.of(PickaxeWait.IN_PACK)));
    }

    @Test
    void nothingGainedInItsBoundEndsItAndAGainBeginsTheBoundAgain() {
        var wait = new PickaxeWait();
        wait.pass(0, true, 0);
        assertEquals(PickaxeWait.BOUND, run(wait, 1, 9000, true, 0));
        assertEquals(Verdict.NONE, wait.pass(9000, true, 5), "over is over");
        assertFalse(wait.reset());
        wait.pass(10_000, true, 0);
        assertEquals(-1, run(wait, 10_001, 11_000, true, 0));
        assertEquals(11_000 + PickaxeWait.BOUND, run(wait, 11_000, 19_000, true, 1));
    }

    @Test
    void gainsDoNotKeepItForEver() {
        var wait = new PickaxeWait();
        wait.pass(0, true, 0);
        long tick = 1;
        while (wait.pass(tick, true, (int) (tick / 100)) != Verdict.OVER) tick++;
        assertEquals(PickaxeWait.MOST, tick);
    }

    @Test
    void aLongStepOfItsOwnCountsWhole() {
        var wait = new PickaxeWait();
        wait.pass(0, true, 0);
        for (long tick = 300; tick < PickaxeWait.BOUND; tick += 300) assertEquals(Verdict.STEP, wait.pass(tick, true, 0));
        assertEquals(Verdict.OVER, wait.pass(PickaxeWait.BOUND, true, 0), "four walks of 300 ticks are 1,200");
    }

    @Test
    void anothersTaskIsNotCountedAndItsOwnBeforeItIs() {
        var wait = new PickaxeWait();
        wait.pass(0, true, 0);
        wait.elsewhere(200); // A fight, 200 ticks into a walk of its own.
        wait.elsewhere(700); // And a meal after it.
        assertEquals(Verdict.STEP, wait.pass(5000, true, 0));
        assertEquals(200, wait.spent());
        assertEquals(Verdict.STEP, wait.pass(5300, true, 0));
        assertEquals(500, wait.spent());
        assertEquals(Verdict.HELD, wait.pass(5310, false, 0));
        wait.elsewhere(5320);
        assertEquals(Verdict.HELD, wait.pass(9000, false, 0), "no step for ten ticks of its own");
    }

    @Test
    void aStepEachPassThroughTheNightEndsToo() {
        var wait = new PickaxeWait();
        wait.pass(13_000, true, 0); // Nightfall: its table known and out of its reach, a step each pass, nothing gained.
        assertEquals(13_000 + PickaxeWait.BOUND, run(wait, 13_001, 24_000, true, 0));
        assertFalse(wait.on());
    }

    @Test
    void aShortWhileWithNoStepIsHeldAndALongerOneEndsIt() {
        var wait = new PickaxeWait();
        wait.pass(0, true, 0);
        assertEquals(Verdict.HELD, wait.pass(1, false, 0));
        assertEquals(Verdict.STEP, wait.pass(50, true, 0));
        assertEquals(60 + PickaxeWait.NO_STEP, run(wait, 60, 900, false, 0));
        assertFalse(wait.on());
    }
}
