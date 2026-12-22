package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a fixture that watches which steps a player completed after some moment sees every one of them, however
 * many it completes, as long as it looks each tick.
 *
 * Technical: F-22c150. {@code NativeWaterBoxGameTests} marks {@code completedForTest().size()} when the climb hands back,
 * then each tick reads the entries from its mark to the size and moves its mark to the size. On Actions, 31 steps had
 * completed by the hand-back, and in the two failures its first other way was the 94th completion after it (job
 * 157257493316, job 157412272762). This is that window, the fixture's own reading against the log.
 */
class CompletedLogTest {
    /** The fixture's reading: each poll, the labels from its mark to the size; then its mark moves to the size. */
    private static List<String> watch(CompletedLog log, int before, int after) {
        for (int i = 1; i <= before; i++) log.add("before " + i);
        int mark = log.list().size();
        var seen = new ArrayList<String>();
        for (int i = 1; i <= after; i++) {
            log.add("after " + i);
            var done = log.list();
            for (int k = Math.min(mark, done.size()); k < done.size(); k++) seen.add(done.get(k));
            mark = done.size();
        }
        return seen;
    }

    @Test
    void theNinetyFourthCompletionAfterAMarkAtThirtyOneIsSeen() {
        var seen = watch(new CompletedLog(64), 31, 100);
        assertTrue(seen.contains("after 94"), "The 94th completion after the mark, as on Actions: seen " + seen.size() + " of 100");
    }

    @Test
    void aStepLetGoIsNeverReadAsNothingItThrows() {
        var log = new CompletedLog(4);
        for (int i = 1; i <= 10; i++) log.add("step " + i);
        var list = log.list();
        assertEquals(10, list.size());
        assertEquals("step 7", list.get(6));
        assertEquals("step 10", list.get(9));
        assertThrows(IllegalStateException.class, () -> list.get(5));
        assertThrows(IllegalStateException.class, () -> list.stream().filter(label -> label.startsWith("Tunnel")).count());
    }

    @Test
    void everyCompletionAfterTheMarkIsSeenOnceInOrder() {
        var seen = watch(new CompletedLog(64), 31, 300);
        assertEquals(300, seen.size());
        for (int i = 1; i <= 300; i++) assertEquals("after " + i, seen.get(i - 1));
    }
}
