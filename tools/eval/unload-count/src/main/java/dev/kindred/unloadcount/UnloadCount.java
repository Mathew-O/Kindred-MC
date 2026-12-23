package dev.kindred.unloadcount;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ChunkHolder;
import net.minecraft.server.world.ServerWorld;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * F-22c158a (test-only): at the end of every tick, is there an unload task a flushing save would spin on? The condition is
 * docs/evidence/F-22c158a.md's, Amendment 2. Writes {@code unload-count.jsonl} in the server's folder: a line for each
 * episode when it ends, and a line of totals each minute and at the stop. Changes nothing in the game.
 */
public final class UnloadCount implements ModInitializer {
    private static final int EVERY = 1200;
    private static final long LATE_NANOS = 50_000_000L;

    /** One chunk in the state, from the tick it entered it. */
    private static final class Episode {
        final String dimension;
        final ChunkHolder holder;
        final long from;
        final boolean heldAtStart, accessible, hadTime;
        /** Ticks held by a loader, and ticks with no time left. */
        long seen, held, heldNoTime;
        int maxRefs;

        Episode(String dimension, ChunkHolder holder, long from, boolean hadTime) {
            this.dimension = dimension;
            this.holder = holder;
            this.from = from;
            this.hadTime = hadTime;
            heldAtStart = holder.getRefCount() != 0;
            accessible = holder.isAccessible();
        }
    }

    private final Map<ChunkHolder, Episode> open = new IdentityHashMap<>();
    private PrintWriter out;
    private long began, tick, late, noTime, hang, hangNoTime, hangLate, hangAccessibleOnly, flushHang, saveOnly, pendingMost, episodes, heldEpisodes;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(this::start);
        ServerTickEvents.START_SERVER_TICK.register(server -> began = System.nanoTime());
        ServerTickEvents.END_SERVER_TICK.register(this::read);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (out == null) return;
            for (Episode e : new ArrayList<>(open.values())) end(e, true);
            open.clear();
            totals(server, "stop");
        });
    }

    private void start(MinecraftServer server) {
        try {
            out = new PrintWriter(Files.newBufferedWriter(Path.of("unload-count.jsonl")));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void read(MinecraftServer server) {
        if (out == null) return;
        tick++;
        boolean ranLate = System.nanoTime() - began > LATE_NANOS;
        boolean anyNoTime = false, held = false, heldInaccessible = false, heldNoTime = false, unsaved = false, noWait = false;
        long pending = 0;
        for (ServerWorld world : server.getWorlds()) {
            Pending tasks = (Pending) world.getChunkManager().chunkLoadingManager;
            boolean hadTime = tasks.unloadCount$hadTime();
            anyNoTime |= !hadTime;
            pending += tasks.unloadCount$pending().size();
            boolean heldHere = false;
            for (ChunkHolder holder : tasks.unloadCount$pending().keySet()) {
                if (holder.isSavable() || tasks.unloadCount$waits(holder)) continue;
                Episode e = open.computeIfAbsent(holder, h -> new Episode(world.getRegistryKey().getValue().toString(), h, tick, hadTime));
                e.seen = tick;
                int refs = holder.getRefCount();
                e.maxRefs = Math.max(e.maxRefs, refs);
                if (refs == 0) {
                    unsaved = true;
                    continue;
                }
                e.held++;
                held = heldHere = true;
                heldInaccessible |= !holder.isAccessible();
                if (!hadTime) {
                    e.heldNoTime++;
                    heldNoTime = true;
                }
            }
            if (heldHere && !tasks.unloadCount$flushWaits()) noWait = true;
        }
        if (ranLate) late++;
        if (anyNoTime) noTime++;
        if (held) {
            hang++;
            if (heldNoTime) hangNoTime++;
            if (noWait) flushHang++;
            if (ranLate) hangLate++;
            if (!heldInaccessible) hangAccessibleOnly++;
        } else if (unsaved) saveOnly++;
        pendingMost = Math.max(pendingMost, pending);
        if (!open.isEmpty()) {
            List<Episode> over = open.values().stream().filter(e -> e.seen != tick).toList();
            for (Episode e : over) {
                end(e, false);
                open.remove(e.holder);
            }
        }
        if (tick % EVERY == 0) totals(server, "minute");
    }

    private void end(Episode e, boolean cut) {
        episodes++;
        if (e.held > 0) heldEpisodes++;
        out.printf("{\"kind\":\"episode\",\"dimension\":\"%s\",\"x\":%d,\"z\":%d,\"from\":%d,\"ticks\":%d,\"held\":%d,\"held_no_time\":%d,\"held_at_start\":%b,\"accessible\":%b,\"had_time\":%b,\"refs\":%d,\"cut_by_stop\":%b}%n",
                e.dimension, e.holder.getPos().x, e.holder.getPos().z, e.from, e.seen - e.from + 1, e.held, e.heldNoTime,
                e.heldAtStart, e.accessible, e.hadTime, e.maxRefs, cut);
    }

    private void totals(MinecraftServer server, String kind) {
        long putBack = 0, made = 0;
        for (ServerWorld world : server.getWorlds()) {
            Pending tasks = (Pending) world.getChunkManager().chunkLoadingManager;
            putBack += tasks.unloadCount$putBack();
            made += tasks.unloadCount$made();
        }
        out.printf("{\"kind\":\"%s\",\"ticks\":%d,\"late\":%d,\"no_time\":%d,\"hang\":%d,\"hang_no_time\":%d,\"hang_late\":%d,\"hang_accessible_only\":%d,\"flush_hang\":%d,\"save_only\":%d,\"episodes\":%d,\"held_episodes\":%d,\"open\":%d,\"made\":%d,\"put_back\":%d,\"pending_most\":%d,\"players\":%d,\"sprinting\":%b}%n",
                kind, tick, late, noTime, hang, hangNoTime, hangLate, hangAccessibleOnly, flushHang, saveOnly, episodes, heldEpisodes, open.size(),
                made, putBack, pendingMost, server.getCurrentPlayerCount(), server.getTickManager().isSprinting());
        out.flush();
    }
}
