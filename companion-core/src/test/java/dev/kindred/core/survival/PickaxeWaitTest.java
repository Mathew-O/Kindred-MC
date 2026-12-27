package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kindred.core.survival.PickaxeWait.Verdict;
import org.junit.jupiter.api.Test;

/** F-25c6n31: a pickaxe first, and an end to it. */
class PickaxeWaitTest {
    private static long run(PickaxeWait wait, long from, long to, boolean step, boolean day, int has) {
        for (long tick = from; tick < to; tick++) if (wait.pass(tick, step, day, has) == Verdict.OVER) return tick;
        return -1;
    }

    @Test
    void withNoStepTowardOneItNeverBegins() {
        var wait = new PickaxeWait();
        assertEquals(-1, run(wait, 0, 5000, false, true, 0));
        assertFalse(wait.on());
        assertEquals(Verdict.BEGINS, wait.pass(5000, true, true, 0));
        assertTrue(wait.on());
        assertEquals(Verdict.STEP, wait.pass(5001, true, true, 0));
    }

    @Test
    void nothingGainedInItsBoundEndsItAndAGainBeginsTheBoundAgain() {
        var wait = new PickaxeWait();
        wait.pass(0, true, true, 0);
        assertEquals(PickaxeWait.BOUND, run(wait, 1, 9000, true, true, 0));
        assertEquals(Verdict.NONE, wait.pass(9000, true, true, 5), "over is over");
        assertFalse(wait.reset());
        wait.pass(10_000, true, true, 0);
        assertEquals(-1, run(wait, 10_001, 11_000, true, true, 0));
        assertEquals(11_000 + PickaxeWait.BOUND, run(wait, 11_000, 19_000, true, true, 1));
    }

    @Test
    void gainsDoNotKeepItForEver() {
        var wait = new PickaxeWait();
        wait.pass(0, true, true, 0);
        long tick = 1;
        while (wait.pass(tick, true, true, (int) (tick / 100)) != Verdict.OVER) tick++;
        assertEquals(PickaxeWait.MOST, tick);
    }

    @Test
    void theNightAndOtherWorkAreNotCounted() {
        var wait = new PickaxeWait();
        wait.pass(0, true, false, 0);
        assertEquals(-1, run(wait, 1, 12_000, true, false, 0));
        for (long tick = 12_000; tick < 90_000; tick += PickaxeWait.APART + 1) assertEquals(Verdict.STEP, wait.pass(tick, true, true, 0));
        assertEquals(1, wait.spent(), "the one tick from the night to the first pass by day");
    }

    @Test
    void aShortWhileWithNoStepIsHeldAndALongerOneEndsIt() {
        var wait = new PickaxeWait();
        wait.pass(0, true, true, 0);
        assertEquals(Verdict.HELD, wait.pass(1, false, true, 0));
        assertEquals(Verdict.STEP, wait.pass(50, true, true, 0));
        assertEquals(60 + PickaxeWait.NO_STEP, run(wait, 60, 900, false, true, 0));
        assertFalse(wait.on());
    }
}
