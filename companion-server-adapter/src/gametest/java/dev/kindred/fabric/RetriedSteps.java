package dev.kindred.fabric;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.test.GameTestException;

/**
 * Which of a step's checks failed at an earlier try than the one it passed at (F-22c182). A diagnostic: nothing is decided from it.
 *
 * <p>The timed runner tries a failed step again each tick. A check that something never happens, asserted plainly there, fails
 * the one try it happens at, and the next passes. It shows as a check failing though the step had got past it at an earlier
 * try: a check further on had failed since. That is said at once, a line for each such check. A check that is waited for can
 * do the same when it holds, stops and holds again, so each line is read, not counted.
 *
 * <p>With {@code KINDRED_RETRIES} in the environment, every step that passed after a failed try says all the checks that failed, how often and at
 * which tries: for a "never" that is a step's last check, or its only one.
 */
public final class RetriedSteps {
    private static final boolean ALL = System.getenv("KINDRED_RETRIES") != null;

    private final Map<Runnable, Step> steps = new IdentityHashMap<>();

    /** A step's tries, and each failed check's line with its count, first and last try and first words. */
    private static final class Step {
        private int tries, furthest = -1;
        private final Map<Integer, int[]> failed = new TreeMap<>();
        private final Map<Integer, String> said = new TreeMap<>();
        private final java.util.Set<Integer> held = new java.util.TreeSet<>();
        private String where = "", lastWords;
        private int lastLine = -1;
    }

    public void failed(Object test, Runnable task, GameTestException failure) {
        // The same words as at the try before: the same check, its line not looked for again (the trace is what this costs).
        String words = String.valueOf(failure.getMessage());
        var step = steps.computeIfAbsent(task, t -> new Step());
        if (step.lastLine >= 0 && words.equals(step.lastWords)) {
            step.tries++;
            int[] count = step.failed.get(step.lastLine);
            count[0]++;
            count[2] = step.tries;
            return;
        }
        StackTraceElement at = null;
        // The outermost frame in a gametest's own class: the step's lambda, at the line of its check or of the helper it called.
        for (var frame : failure.getStackTrace()) {
            String name = frame.getClassName();
            if (name.startsWith("dev.kindred.fabric.") && !name.startsWith("dev.kindred.fabric.audit.")) at = frame;
        }
        if (at == null) return;
        step.tries++;
        step.where = at.getFileName() == null ? at.getClassName() : at.getFileName();
        int line = at.getLineNumber();
        int[] count = step.failed.computeIfAbsent(line, l -> new int[] {0, step.tries, 0});
        count[0]++;
        count[2] = step.tries;
        step.lastWords = words;
        step.lastLine = line;
        step.said.putIfAbsent(line, words.length() <= 160 ? words : words.substring(0, 160));
        if (line < step.furthest && step.held.add(line)) {
            KindredMod.LOGGER.info("Retried step (F-22c182): {}:{} failed at try {} though the step had got to line {} before: {} | {}", step.where, line,
                    step.tries, step.furthest, words.length() <= 160 ? words : words.substring(0, 160), test);
        }
        step.furthest = Math.max(step.furthest, line);
    }

    public void passed(Object test, Runnable task) {
        var step = steps.remove(task);
        if (step == null || step.tries == 0 || !ALL) return;
        var line = new StringBuilder();
        step.failed.forEach((at, c) -> line.append(" || ").append(at).append(" x").append(c[0]).append(" [").append(c[1]).append("..").append(c[2]).append("] ").append(step.said.get(at)));
        KindredMod.LOGGER.info("Retried step passed (F-22c182): {} after {} tries{}", step.where, step.tries, line.toString().replace('\n', ' '));
    }
}
