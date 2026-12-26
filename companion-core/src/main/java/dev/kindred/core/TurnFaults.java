package dev.kindred.core;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * In plain terms (F-31m): the faults one player's turn has thrown on a real server, counted so that each different fault is
 * told once with its stack, and a player that fails again and again is stopped rather than left to fail every tick.
 *
 * Technical: a fault's kind is its {@code key} (its exception's class and its first frame in the mod). At most one fault
 * is counted a second ({@value #SPACING} ticks), so a bug that throws every tick counts once a second. {@link #note} says
 * whether the fault was counted, whether to tell it (with its stack, the first of its kind; on one line with the count,
 * at most once a {@link #WINDOW} a kind after), how many of its kind were counted, and whether {@value #LIMIT} were counted
 * within {@value #WINDOW} ticks, of any kind, which stops the player. Pure: no game types, no clock of its own; the caller
 * gives the tick.
 */
public final class TurnFaults {
    /** Faults counted within {@link #WINDOW} ticks that stop the player. */
    public static final int LIMIT = 5;
    /** One minute of game ticks. */
    public static final long WINDOW = 1_200;
    /** One second of game ticks: at most one fault counted in it. */
    public static final long SPACING = 20;

    /**
     * What one fault means: whether it was counted, whether it is the first of its kind (told with its stack), whether to
     * tell it at all, the count of its kind and in the window, and whether the player is now stopped.
     */
    public record Verdict(boolean counted, boolean firstOfKind, boolean tell, int ofKind, int inWindow, boolean block) { }

    private final Map<String, Integer> byKind = new HashMap<>();
    private final Map<String, Long> toldAt = new HashMap<>();
    private final ArrayDeque<Long> recent = new ArrayDeque<>();
    private long countedAt = Long.MIN_VALUE;

    /** A fault of kind {@code key} at game tick {@code tick}. */
    public Verdict note(String key, long tick) {
        Objects.requireNonNull(key, "key");
        boolean counted = countedAt == Long.MIN_VALUE || tick - countedAt >= SPACING;
        if (counted) {
            countedAt = tick;
            byKind.merge(key, 1, Integer::sum);
            recent.addLast(tick);
        }
        while (!recent.isEmpty() && tick - recent.peekFirst() >= WINDOW) recent.removeFirst();
        Long told = toldAt.get(key);
        boolean first = told == null;
        boolean tell = first || (counted && tick - told >= WINDOW);
        if (tell) toldAt.put(key, tick);
        return new Verdict(counted, first, tell, byKind.getOrDefault(key, 0), recent.size(), counted && recent.size() >= LIMIT);
    }

    /** Every fault counted, of every kind. */
    public int total() {
        return byKind.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * A fault's kind, from its exception's class and its first stack frame in {@code prefix} (the mod's package), or its
     * first frame at all when none is the mod's: the same bug thrown again is the same kind, wherever it was called from.
     */
    public static String key(Throwable fault, String prefix) {
        Objects.requireNonNull(fault, "fault");
        StackTraceElement at = null;
        for (StackTraceElement frame : fault.getStackTrace()) {
            if (at == null) at = frame;
            if (frame.getClassName().startsWith(prefix)) { at = frame; break; }
        }
        return fault.getClass().getName() + (at == null ? "" : " at " + at.getClassName() + "." + at.getMethodName() + ":" + at.getLineNumber());
    }
}
