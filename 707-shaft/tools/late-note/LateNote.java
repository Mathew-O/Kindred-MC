package dev.kindred.latenote;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
/** Test-only: every tick over 50 ms noted, with its thinking slices and samples of the server thread taken past its 10th millisecond. */
public final class LateNote implements ModInitializer {
    static final long LATE = 50_000_000L, FROM = 10_000_000L;
    static volatile long began;
    static volatile Thread server;
    static final Object LOCK = new Object();
    static List<StackTraceElement[]> samples = new ArrayList<>();
    static long tick, thinkTick, thinkAll, sliceLate, slicesOver, late;
    static final List<String> slices = new ArrayList<>();
    static final TreeMap<Integer, Long> hist = new TreeMap<>(), think = new TreeMap<>();
    static PrintWriter out;
    public static void slice(Object token, long nanos) {
        thinkTick += nanos;
        if (nanos >= 5_000_000L) slices.add(String.format(Locale.ROOT, "%.1f %s", nanos / 1e6, token));
    }
    @Override public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            try { out = new PrintWriter(Files.newBufferedWriter(Path.of("late-note.jsonl"))); } catch (IOException e) { throw new UncheckedIOException(e); }
            server = Thread.currentThread();
            // F-25c6k1b's check of one kept answer in twenty, where the build has it.
            try { var f = Class.forName("dev.kindred.fabric.PortalRunCampaign").getDeclaredField("heldPlanCheck"); f.setAccessible(true); f.setInt(null, 20); System.out.println("late-note: held plans checked, one in 20"); }
            catch (ReflectiveOperationException none) { System.out.println("late-note: no held plans in this build"); }
            Thread sampler = new Thread(LateNote::sample, "late-note"); sampler.setDaemon(true); sampler.start();
        });
        // First at a tick's start and last at its end, so that all Kindred does in its own handlers is inside it.
        var first = net.minecraft.util.Identifier.of("late_note", "first"); var last = net.minecraft.util.Identifier.of("late_note", "last");
        ServerTickEvents.START_SERVER_TICK.addPhaseOrdering(first, net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE);
        ServerTickEvents.END_SERVER_TICK.addPhaseOrdering(net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE, last);
        ServerTickEvents.START_SERVER_TICK.register(first, s -> { synchronized (LOCK) { samples = new ArrayList<>(); } slices.clear(); thinkTick = 0; began = System.nanoTime(); });
        ServerTickEvents.END_SERVER_TICK.register(last, s -> {
            long took = System.nanoTime() - began; began = 0;
            if (out == null) return;
            tick++; thinkAll += thinkTick; steps(s);
            hist.merge((int) (took / 10_000_000L), 1L, Long::sum);
            think.merge((int) (thinkTick / 5_000_000L), 1L, Long::sum);
            if (took > LATE) {
                late++;
                List<StackTraceElement[]> seen; synchronized (LOCK) { seen = samples; samples = new ArrayList<>(); }
                Map<String, Integer> n = new LinkedHashMap<>();
                for (var st : seen) n.merge(frames(st), 1, Integer::sum);
                var b = new StringBuilder(String.format(Locale.ROOT, "{\"tick\":%d,\"ms\":%.1f,\"think\":%.1f,\"slices\":[", tick, took / 1e6, thinkTick / 1e6));
                for (int i = 0; i < slices.size(); i++) b.append(i > 0 ? "," : "").append('"').append(slices.get(i).replace("\"", "'")).append('"');
                b.append("],\"stacks\":["); int k = 0;
                for (var e : n.entrySet()) b.append(k++ > 0 ? "," : "").append("[").append(e.getValue()).append(",\"").append(e.getKey()).append("\"]");
                out.println(b.append("]}"));
            }
            if (tick % 6000 == 0) total();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { if (out != null) total(); });
    }
    static PrintWriter stepsOut;
    static final Map<String, long[]> CROSSED = new HashMap<>();
    static final Map<String, String> SAID = new HashMap<>();
    static final Map<String, String> STOOD = new HashMap<>();
    /** Each player's first 4,000 ticks in the Nether: a line whenever the block it stands on, or whether it is in lava or on fire, changes. Reads only. */
    static void steps(net.minecraft.server.MinecraftServer s) {
        try { if (stepsOut == null) stepsOut = new PrintWriter(Files.newBufferedWriter(Path.of("steps.jsonl"))); } catch (IOException e) { throw new UncheckedIOException(e); }
        for (var p : s.getPlayerManager().getPlayerList()) {
            String name = p.getName().getString();
            boolean nether = p.getWorld().getRegistryKey() == net.minecraft.world.World.NETHER;
            long[] c = CROSSED.get(name);
            if (c == null) { if (!nether) continue; CROSSED.put(name, c = new long[]{s.getTicks()}); }
            long since = s.getTicks() - c[0];
            if (since > 4000) continue;
            boolean ground = p.isOnGround(), dead = p.isDead();
            String under = "-";
            if (ground) { var at = p.getSteppingPos(); under = at.toShortString() + " " + net.minecraft.registry.Registries.BLOCK.getId(p.getWorld().getBlockState(at).getBlock()).getPath(); }
            String key = nether + "|" + under + "|" + p.isInLava() + "|" + p.isOnFire() + "|" + dead;
            if (key.equals(SAID.get(name)) && since != 1200) continue;
            SAID.put(name, key);
            stepsOut.println(String.format(Locale.ROOT, "{\"player\":\"%s\",\"tick\":%d,\"since\":%d,\"nether\":%b,\"at\":[%.2f,%.2f,%.2f],\"on\":\"%s\",\"stood\":\"%s\",\"lava\":%b,\"fire\":%b,\"dead\":%b,\"health\":%.1f}",
                    name, s.getTicks(), since, nether, p.getX(), p.getY(), p.getZ(), under, STOOD.getOrDefault(name, "-"), p.isInLava(), p.isOnFire(), dead, p.getHealth()));
            stepsOut.flush();
            if (ground) STOOD.put(name, under);
        }
    }
    static void total() {
        out.println(String.format(Locale.ROOT, "{\"total\":%d,\"late\":%d,\"think_ms\":%.0f,\"ticks_by_10ms\":\"%s\",\"think_by_5ms\":\"%s\"}", tick, late, thinkAll / 1e6, hist, think)); out.flush();
    }
    static void sample() {
        while (true) {
            try { Thread.sleep(4); } catch (InterruptedException e) { return; }
            long b = began;
            if (b == 0 || System.nanoTime() - b < FROM) continue;
            var st = server.getStackTrace();
            synchronized (LOCK) { if (began == b && samples.size() < 2000) samples.add(st); }
        }
    }
    /** The top two frames, then every frame of Kindred's, innermost first, sixteen at most. */
    static String frames(StackTraceElement[] st) {
        var l = new ArrayList<String>();
        for (int i = 0; i < Math.min(2, st.length); i++) l.add(name(st[i]));
        for (var f : st) if (f.getClassName().startsWith("dev.kindred") && l.size() < 18) l.add(name(f));
        if (l.size() <= 2) for (int i = 2; i < Math.min(14, st.length); i++) l.add(name(st[i]));
        return String.join(" < ", l);
    }
    static String name(StackTraceElement f) { String c = f.getClassName(); return c.substring(c.lastIndexOf('.') + 1) + "." + f.getMethodName() + ":" + f.getLineNumber(); }
}
