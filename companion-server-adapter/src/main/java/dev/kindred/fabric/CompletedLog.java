package dev.kindred.fabric;

import java.util.ArrayDeque;
import java.util.List;

/**
 * The labels of a player's completed tasks, for the fixtures that watch which steps it took ({@code completedForTest}):
 * test-only, read by no decision. The last {@code retain} labels are kept.
 */
final class CompletedLog {
    private final int retain;
    private final ArrayDeque<String> kept = new ArrayDeque<>();

    CompletedLog(int retain) {
        this.retain = retain;
    }

    void add(String label) {
        if (kept.size() >= retain) kept.removeFirst();
        kept.addLast(label);
    }

    /** The labels kept, oldest first. */
    List<String> list() {
        return List.copyOf(kept);
    }
}
