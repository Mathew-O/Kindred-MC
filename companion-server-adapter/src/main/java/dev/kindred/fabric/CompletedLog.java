package dev.kindred.fabric;

import java.util.AbstractList;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * The labels of a player's completed tasks, for the fixtures that watch which steps it took ({@code completedForTest}):
 * test-only, read by no decision.
 *
 * Indexed by a total that only grows (F-22c150): entry {@code i} is the {@code i}th completion, whatever has been let go.
 * Before, the list was the last 64 labels, so its size stopped at 64, and a fixture reading from a mark to the size saw
 * nothing new after: in {@code NativeWaterBoxGameTests} the climb's first other way after its hand-back was the 94th
 * completion in both Actions failures (jobs 157257493316 and 157412272762), with room for 33. The last {@code retain}
 * labels are kept. Reading one let go fails loudly: a fixture is never told "nothing" for a step it can't see.
 */
final class CompletedLog {
    private final int retain;
    private final ArrayDeque<String> kept = new ArrayDeque<>();
    private int total;

    CompletedLog(int retain) {
        this.retain = retain;
    }

    void add(String label) {
        if (kept.size() >= retain) kept.removeFirst();
        kept.addLast(label);
        total++;
    }

    /**
     * Every completion so far, oldest first, indexed by the total: its size is the number completed, and entry {@code i}
     * is the {@code i}th. A copy of the labels kept: reading one let go throws {@link IllegalStateException}.
     */
    List<String> list() {
        var labels = new ArrayList<>(kept);
        int size = total, first = total - labels.size();
        return new AbstractList<>() {
            @Override public String get(int i) {
                if (i < 0 || i >= size) throw new IndexOutOfBoundsException(i);
                if (i < first) throw new IllegalStateException("Completed step " + i + " was let go: only the last " + labels.size()
                        + " of " + size + " are kept (CompletedLog, F-22c150)");
                return labels.get(i - first);
            }

            @Override public int size() {
                return size;
            }
        };
    }
}
