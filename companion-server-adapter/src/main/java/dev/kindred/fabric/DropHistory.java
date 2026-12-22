package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In plain terms: what happened at the cell of a drop the player went for, kept quietly and said once, only when the drop
 * is set aside or left lying, so a drop given up names how it came to be given up.
 *
 * Technical, log only (F-22c135i1): for each cell (by its key), the approaches counted to it and from where (the
 * campaign's "Walk to" or "Pick up" count), each pick-up walk's end (its feet in the drop's cell or not), each look that
 * found the drop still there or gone, and who set the cell aside. Bounded: the last {@value #CELLS} cells, the last
 * {@value #EVENTS} events each. {@link #take} returns a cell's history once and forgets it; nothing reads it to decide.
 */
final class DropHistory {
    static final int CELLS = 256;
    static final int EVENTS = 12;

    private final Map<Long, List<String>> cells = new LinkedHashMap<>(16, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Long, List<String>> eldest) { return size() > CELLS; }
    };

    /** Something that happened at the cell with key {@code key}, at {@code tick}. */
    void note(long key, long tick, String what) {
        var events = cells.computeIfAbsent(key, k -> new ArrayList<>());
        if (events.size() >= EVENTS) events.removeFirst();
        events.add("t" + tick + " " + what);
    }

    /** An approach counted to the cell, from {@code source} ("Walk to" or "Pick up"), its count now {@code count}. */
    void approach(long key, long tick, String source, int count) {
        note(key, tick, "approach " + count + " by " + source);
    }

    /** A pick-up walk to the cell ended, completed or not, its feet in the drop's cell or not. */
    void walkEnded(long key, long tick, boolean completed, boolean feetInCell, String feet) {
        note(key, tick, "pick-up walk " + (completed ? "ended" : "failed") + ", feet " + feet + (feetInCell ? " in its cell" : " out of its cell"));
    }

    /** The cell's history, once: returned and forgotten, so a drop is told of once however often it is looked at. */
    String take(long key) {
        var events = cells.remove(key);
        return events == null || events.isEmpty() ? "no history kept" : String.join("; ", events);
    }

    /** Whether any history is kept for the cell (for tests). */
    boolean has(long key) { return cells.containsKey(key); }
}
