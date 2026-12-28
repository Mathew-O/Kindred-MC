package dev.kindred.core.survival;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * In plain terms: a way that was refused from where a player stands is not asked for again from the same spot, but not for ever:
 * the world changes, and what stood in the door goes away.
 *
 * Technical: F-25c4fp. Tasks ({@code T}) refused for good at a cell ({@code C}), each with the tick; an entry lapses after
 * {@link #LAPSE} ticks. At most {@link #MOST} are kept, the oldest let go first. Not safe for more than one thread.
 */
public final class RefusedHere<T, C> {
    /** How long a refusal from a cell stands, in ticks: five minutes. */
    public static final long LAPSE = 6_000;
    static final int MOST = 64;

    private record At<C>(C cell, long tick) { }

    private final Map<T, At<C>> refused = new HashMap<>();

    public void refused(T task, C cell, long tick) {
        if (refused.size() >= MOST && !refused.containsKey(task)) {
            refused.entrySet().stream().min(java.util.Comparator.comparingLong(e -> e.getValue().tick())).ifPresent(e -> refused.remove(e.getKey()));
        }
        refused.put(task, new At<>(cell, tick));
    }

    /** Whether {@code task} was refused from this very cell and that still stands. */
    public boolean holds(T task, C cell, long tick) {
        At<C> at = refused.get(task);
        if (at == null) return false;
        if (tick - at.tick() >= LAPSE) {
            refused.remove(task);
            return false;
        }
        return at.cell().equals(cell);
    }

    /** Lets go of every task refused from {@code cell}, and names them. */
    public List<T> letGo(C cell) {
        var gone = new ArrayList<T>();
        refused.entrySet().removeIf(e -> e.getValue().cell().equals(cell) && gone.add(e.getKey()));
        return gone;
    }

    int size() { return refused.size(); }
}
