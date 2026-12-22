package dev.kindred.fabric;

/** How a check takes a remembered cell (F-22c135j2): the memory out of its sight, what it sees in it. */
final class MemoryReads {
    private MemoryReads() {}

    /** Out of its sight, the memory stands and the world is not read; in its sight, what it sees. */
    static boolean rememberedOrSeen(boolean inSight, java.util.function.BooleanSupplier seen) {
        return !inSight || seen.getAsBoolean();
    }

    /** Seen gone (F-22c135j2a): in its sight and not there; out of its sight, never, and the world is not read. */
    static boolean seenGone(boolean inSight, java.util.function.BooleanSupplier stillThere) {
        return inSight && !stillThere.getAsBoolean();
    }
}
