package dev.kindred.fabric;

import net.minecraft.server.MinecraftServer;

/**
 * In plain terms: counts the leftover "put this chunk away" jobs the server was spared (F-22c158), and says how many once,
 * as it stops.
 *
 * Technical: written by {@code mixin.StaleUnloadMixin}; the server thread only.
 */
public final class StaleUnloads {
    private static long whileRunning, atTheStop;

    private StaleUnloads() { }

    /** An unload task ended, its chunk in use again: vanilla would have queued it again, at a stop without end. */
    public static void ended(MinecraftServer server) {
        if (server.isRunning()) whileRunning++;
        else atTheStop++;
    }

    /** How many since the server started. */
    public static long count() {
        return whileRunning + atTheStop;
    }

    static void started() {
        whileRunning = atTheStop = 0;
    }

    static void stopped() {
        KindredMod.LOGGER.info("F-22c158: {} unload tasks of chunks in use again ended while the server ran, {} at its stop", whileRunning, atTheStop);
    }
}
