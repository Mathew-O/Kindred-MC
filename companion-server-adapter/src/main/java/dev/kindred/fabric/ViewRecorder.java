package dev.kindred.fabric;

import com.google.gson.Gson;
import dev.kindred.core.eval.EvalScenario;
import net.minecraft.block.Block;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.zip.GZIPOutputStream;

/**
 * E-48-view. A passive sampler for unattended runs. Only the server thread sees game
 * objects. A bounded queue carries copied values to a single compression worker.
 * Every segment begins with fresh volumes, so a lost segment never breaks seeking.
 */
final class ViewRecorder {
    private record Event(long tick, String player, String kind) {}
    private record Nearby(String type, double x, double y, double z) {}
    private record Slot(int slot, String type, int count) {}
    record Intent(String stage, String skill, int[] target, int stuck) {}
    private record Player(String name, String dimension, double x, double y, double z, double eye,
                          float yaw, float pitch, float health, int food, int armor, int xp,
                          long day, boolean rain, String hand, List<Slot> inventory, List<Nearby> nearby, Intent intent) {}
    private record Volume(String dimension, int x, int y, int z, int size, int[] cells) {}
    private record Frame(long tick, long time, int dropped, List<Player> players,
                         List<Event> events, Map<String, Volume> volumes) {}
    private record Sample(long tick, long time, int dropped, List<Player> players, List<Event> events,
                          Map<String, Object> terrain) {}
    private record Segment(int version, long sequence, String profile, String goal, long budget,
                           List<String> palette, List<Sample> frames, boolean complete) {}
    private static final int SEGMENT = 200;
    private final ArrayBlockingQueue<Frame> queue = new ArrayBlockingQueue<>(64);
    private final List<Event> pending = new ArrayList<>();
    private final Map<String, Float> health = new HashMap<>();
    private final Map<String, String> dimensions = new HashMap<>();
    private final Set<String> dead = new HashSet<>();
    private final Set<String> reached = new HashSet<>();
    private final Map<Block,Integer> ids = new IdentityHashMap<>();
    private final List<String> palette = new ArrayList<>(List.of("unknown", "air"));
    private final EvalScenario scenario;
    private final String profile;
    private final int stride, radius;
    private volatile boolean stopped, complete, failed;
    private int dropped;
    private long last = -1;

    static ViewRecorder open(EvalScenario scenario) {
        String mode = System.getenv("KINDRED_VIEW");
        if (mode == null || !Set.of("events", "light", "standard", "diagnostic").contains(mode)) return null;
        try {
            return new ViewRecorder(scenario, mode);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private ViewRecorder(EvalScenario scenario, String mode) {
        this.scenario = scenario;
        profile = mode;
        stride = switch (mode) { case "diagnostic" -> 2; case "standard" -> 5; case "light" -> 10; default -> 20; };
        radius = switch (mode) { case "diagnostic" -> 12; case "standard" -> 9; case "light" -> 6; default -> 0; };
        var worker = Thread.ofPlatform().name("kindred-view").daemon(true).start(this::write);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            stopped = true;
            try { worker.join(2000); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
        }));
    }

    void event(String player, String kind, long tick) {
        if (stopped || failed || !List.of("Kindred","Sol","Echo").contains(player)) return;
        if ("death".equals(kind)) dead.add(player);
        if (pending.size() < 64) pending.add(new Event(tick, player, kind));
        else dropped++;
    }

    void milestone(String player, String kind, long tick) {
        if (reached.add(player + ":" + kind)) event(player, kind, tick);
    }

    void capture(MinecraftServer server, PlayerRuntime runtime, long tick, boolean ending) {
        if (failed || stopped || last == tick || (!ending && tick % stride != 0)) return;
        try {
            if (queue.remainingCapacity() == 0) { dropped++; return; }
            var players = new ArrayList<Player>();
            var volumes = new LinkedHashMap<String,Volume>();
            for (String name : scenario.everyone()) {
                if (!List.of("Kindred","Sol","Echo").contains(name)) continue;
                var p = server.getPlayerManager().getPlayer(name);
                if (p == null) continue;
                var world = p.getServerWorld();
                String dim = world.getRegistryKey().getValue().getPath();
                var previous = dimensions.put(name, dim);
                boolean changed = previous != null && !dim.equals(previous);
                if (changed) event(name, "dimension", tick);
                var prior = health.put(name, p.getHealth());
                if (prior != null && prior > p.getHealth()) event(name, "damage", tick);
                if (p.isAlive() && dead.remove(name)) event(name, "respawn", tick);
                var inventory = new ArrayList<Slot>();
                for (int i = 0; i < p.getInventory().size(); i++) {
                    var item = p.getInventory().getStack(i);
                    if (!item.isEmpty()) inventory.add(new Slot(i, Registries.ITEM.getId(item.getItem()).getPath(), item.getCount()));
                }
                var nearby = new ArrayList<Nearby>();
                if (radius > 0) {
                    for (var entity : world.getOtherEntities(p, p.getBoundingBox().expand(radius))) {
                        if (nearby.size() >= 32) break;
                        if (entity instanceof MobEntity || entity instanceof ItemEntity)
                            nearby.add(new Nearby(Registries.ENTITY_TYPE.getId(entity.getType()).getPath(), entity.getX(), entity.getY(), entity.getZ()));
                    }
                    if (changed || previous == null || tick % (stride * 4) == 0 || tick / SEGMENT != last / SEGMENT || last < 0 || ending)
                        volumes.put(name, volume(p, dim));
                }
                players.add(new Player(name, dim, p.getX(), p.getY(), p.getZ(), p.getEyeY(), p.getHeadYaw(), p.getPitch(),
                        p.getHealth(), p.getHungerManager().getFoodLevel(), p.getArmor(), p.experienceLevel,
                        world.getTimeOfDay(), world.isRaining(), Registries.ITEM.getId(p.getMainHandStack().getItem()).getPath(), inventory, nearby, runtime.viewIntent(name)));
            }
            if (queue.offer(new Frame(tick, System.currentTimeMillis(), dropped, players, List.copyOf(pending), volumes))) {
                pending.clear();
                last = tick;
            } else dropped++;
        } catch (RuntimeException ignored) {
            failed = true;
            KindredMod.LOGGER.warn("View recording disabled after sampling error");
        }
    }

    // Direct reads of loaded chunks only, with no world lookup that could load terrain.
    private Volume volume(ServerPlayerEntity p, String dim) {
        var world = p.getServerWorld();
        int n = radius * 2, x = p.getBlockX() - radius, y = p.getBlockY() - radius, z = p.getBlockZ() - radius;
        int[] cells = new int[n*n*n];
        var pos = new BlockPos.Mutable();
        for (int i = 0; i < n; i++) for (int k = 0; k < n; k++) {
            var chunk = world.getChunkManager().getWorldChunk((x+i)>>4, (z+k)>>4);
            if (chunk == null) continue;
            for (int j = 0; j < n; j++) {
                pos.set(x+i,y+j,z+k);
                if (world.isOutOfHeightLimit(pos)) continue;
                var state = chunk.getBlockState(pos);
                int id = 1;
                if (!state.isAir()) {
                    var block = state.getBlock();
                    Integer known = ids.get(block);
                    if (known == null) {
                        synchronized (palette) {
                            known = palette.size();
                            palette.add(Registries.BLOCK.getId(block).getPath());
                        }
                        ids.put(block, known);
                    }
                    id = known;
                }
                cells[i+n*(k+n*j)] = id;
            }
        }
        return new Volume(dim,x,y,z,n,cells);
    }

    void close(boolean success) {
        complete = success;
        stopped = true;
    }

    // Fixed-duration keyframes. Store only changes when the sampled box didn't move.
    private void write() {
        var path = Path.of("view");
        try {
            Files.createDirectories(path);
            var gson = new Gson();
            var samples = new ArrayList<Sample>();
            var before = new HashMap<String, Volume>();
            long seq = -1;
            while (!failed && (!stopped || !queue.isEmpty())) {
                Frame f = queue.poll(100, java.util.concurrent.TimeUnit.MILLISECONDS);
                if (f == null) continue;
                if (seq != f.tick / SEGMENT) {
                    if (!samples.isEmpty()) flush(gson, path, seq, samples, false);
                    seq = f.tick / SEGMENT;
                    before.clear();
                    samples.clear();
                }
                var changes = new HashMap<String,Object>();
                for (var entry : f.volumes.entrySet()) {
                    var v = entry.getValue();
                    var old = before.put(entry.getKey(), v);
                    if (old == null || !v.dimension.equals(old.dimension) || v.x != old.x || v.y != old.y || v.z != old.z) {
                        changes.put(entry.getKey(), v);
                    } else {
                        var delta = new ArrayList<Integer>();
                        for (int i = 0; i < v.cells.length; i++) if (v.cells[i] != old.cells[i]) {
                            delta.add(i); delta.add(v.cells[i]);
                        }
                        if (!delta.isEmpty()) changes.put(entry.getKey(), delta);
                    }
                }
                samples.add(new Sample(f.tick, f.time, f.dropped, f.players, f.events, changes));
            }
            if (!samples.isEmpty()) flush(gson, path, seq, samples, complete && !failed);
        } catch (Exception ignored) {
            failed = true;
            KindredMod.LOGGER.warn("View recording stopped after writer error");
        }
    }

    private void flush(Gson gson, Path path, long seq, List<Sample> samples, boolean done) throws Exception {
        List<String> colors;
        synchronized (palette) { colors = List.copyOf(palette); }
        var part = path.resolve(seq + ".part");
        try (var writer = new OutputStreamWriter(new GZIPOutputStream(Files.newOutputStream(part)), StandardCharsets.UTF_8)) {
            gson.toJson(new Segment(1, seq, profile, scenario.goal().name(), scenario.ticks(), colors, samples, done), writer);
        }
        Files.move(part, path.resolve(seq + ".json.gz"), StandardCopyOption.ATOMIC_MOVE);
    }
}
