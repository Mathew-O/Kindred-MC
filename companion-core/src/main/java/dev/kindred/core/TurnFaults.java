package dev.kindred.core;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * In plain terms (F-31m): the faults one player's turn has thrown on a real server, counted so that each different fault is
 * told once with its stack, and a player that fails again and again is stopped rather than left to fail every tick.
 *
 * Technical: a fault's kind is its {@code key} (its exception's class and its first frame in the mod). {@link #note} says
 * whether this is the first of its kind, how many of that kind there have been, and whether the player has now failed
 * {@value #LIMIT} times within {@value #WINDOW} ticks, of any kind, which blocks it for reconciliation. Pure: no game
 * types, no clock of its own; the caller gives the tick.
 */
public final class TurnFaults {
    /** Faults within {@link #WINDOW} ticks that stop the player. */
    public static final int LIMIT = 5;
    /** One minute of game ticks. */
    public static final long WINDOW = 1_200;

    /** What one fault means: told now with its stack, the count of its kind, and whether the player is now stopped. */
    public record Verdict(boolean firstOfKind, int ofKind, int inWindow, boolean block) { }

    private final Map<String, Integer> byKind = new HashMap<>();
    private final ArrayDeque<Long> recent = new ArrayDeque<>();

    /** A fault of kind {@code key} at game tick {@code tick}. */
    public Verdict note(String key, long tick) {
        Objects.requireNonNull(key, "key");
        int ofKind = byKind.merge(key, 1, Integer::sum);
        recent.addLast(tick);
        while (!recent.isEmpty() && tick - recent.peekFirst() >= WINDOW) recent.removeFirst();
        return new Verdict(ofKind == 1, ofKind, recent.size(), recent.size() >= LIMIT);
    }

    /** Every fault noted, of every kind. */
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
