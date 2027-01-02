package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.eval.EvalRecord;
import dev.kindred.core.eval.EvalScenario;
import dev.kindred.persistence.StoredNativePlayer;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * In plain terms: an evaluation run with no one at the console. Given the {@code KINDRED_EVAL} setting, once the server
 * has started it does what an operator would type: it spawns the starters, sets their goal and the edits switch,
 * sprints the ticks asked for, and when they have run writes what happened to {@code logs/eval-result.json} and
 * stops the server.
 *
 * Technical: F-26. Read by {@link KindredMod} alone; the runtime does not know an evaluation from a game. It acts through
 * the runtime methods the operator's commands call (the edits switch, the roster spawn, the goal) and vanilla's own
 * commands (the game rules, {@code /tick sprint}), sees deaths and ended tasks through {@link RunObserver}, and once a
 * second looks at each starter's inventory, dimension and run state for the stages it reached. Everything runs on the
 * server thread; the file is written at the end (a temporary file moved over it whole).
 */
final class EvalBootstrap implements RunObserver {
    private static final int SPAWN_GAP = 40, ESTABLISH_WAIT = 1200, LOOK = 20;
    /** How far round its own spot a starter's ground is looked for, in blocks. */
    private static final int SPAWN_SEARCH = 16;

    private ViewRecorder view;
    private final EvalScenario scenario;
    private final EvalRecord record;
    private final Path out;
    private final Runnable finish;
    /** Where the starters are spawned round, on the ground; the world's spawn when null. */
    private final net.minecraft.util.math.BlockPos origin;
    /**
     * Whether it sets the world's game rules (keep inventory, the daylight cycle). Not in a fixture: the test server runs
     * every test in one world with the daylight cycle off, and a rule one test set would change the others.
     */
    private final boolean worldRules;
    private final Map<String, Integer> stuckSeen = new HashMap<>();
    /** The rescues of each player already in the record, by their lines' count (F-29). */
    private final Map<String, Integer> rescuesSeen = new HashMap<>();
    private int phase, spawned;
    private long phaseAt = -1, startTick = -1, lastTick;
    private boolean finished;
    private String note = "";

    EvalBootstrap(EvalScenario scenario, Path out, Runnable finish, net.minecraft.util.math.BlockPos origin, boolean worldRules) {
        this.scenario = scenario;
        this.record = new EvalRecord(scenario);
        this.out = out;
        this.finish = finish;
        this.origin = origin;
        this.worldRules = worldRules;
    }

    /** The run {@code KINDRED_EVAL} asks for, or none; a setting that cannot be read is logged and no run is made. */
    static Optional<EvalBootstrap> fromEnvironment() {
        String text = System.getenv("KINDRED_EVAL");
        if (text == null || text.isBlank()) return Optional.empty();
        try {
            var scenario = EvalScenario.parse(text);
            KindredMod.LOGGER.info("Evaluation run: {} ({})", scenario.asText(), scenario.earned() ? "earned" : "staged");
            return Optional.of(new EvalBootstrap(scenario, Path.of("logs", "eval-result.json").toAbsolutePath(), null, null, true));
        } catch (IllegalArgumentException refused) {
            KindredMod.LOGGER.error("KINDRED_EVAL not understood, no evaluation run: {}", refused.getMessage());
            return Optional.empty();
        }
    }

    EvalScenario scenario() { return scenario; }

    boolean finished() { return finished; }

    /** Once a server tick, on the server thread, from the end of each tick. */
    void tick(MinecraftServer server, PlayerRuntime runtime) {
        if (finished || runtime == null) return;
        lastTick = server.getTicks();
        seed = server.getOverworld().getSeed();
        // Free travel or free items allowed at any point makes the run not earned (mod-support decision 6).
        record.policy(runtime.teleportAllowed(), runtime.freeItemsAllowed());
        EvalItemSources.tick(server);
        switch (phase) {
            case 0 -> { // The runtime's records loaded: set the world up as an operator would, then the starters one by one.
                if (!runtime.isReady()) return;
                runtime.observeRun(this);
                // Every item a player comes to hold checked for its source, from before the first player is made (M-06k).
                EvalItemSources.start();
                // The strategist and the voice are separate switches: strategist=off asks no stance, question or rescue of a
                // model whatever the voice is set to; voice=on alone gives the voice its lines (and the key) and nothing more.
                boolean rescueOn = scenario.askRescue(), adviceOn = scenario.askAdvice();
                KindredMod.LOGGER.info("Evaluation run: edits {}, lessons {}, atlas {}, rescue {}, advice {} (strategist {}, voice {})", scenario.edits() ? "on" : "off",
                        scenario.lessons() ? "on" : "off", scenario.atlas() ? "on" : "off", rescueOn ? "on" : "off", adviceOn ? "on" : "off",
                        scenario.strategist() ? "on" : "off", scenario.voice() ? "on" : "off");
                runtime.setWorldEdits(server.getCommandSource(), scenario.edits());
                // The dragon goal is refused while the server's dragon fight is off: an operator who sets it turns the fight
                // on first (/aiplayer dragonfight on), and so does a run with that goal. Off for any other goal, as a fresh
                // server has it.
                if (scenario.goal() == EvalScenario.Goal.DRAGON) {
                    KindredMod.LOGGER.info("Evaluation run: the dragon fight on, for the dragon goal");
                    runtime.setDragonFight(server.getCommandSource(), true);
                }
                runtime.lessons(scenario.lessons());
                runtime.atlas(scenario.atlas());
                runtime.rescue(rescueOn);
                runtime.advice(adviceOn);
                runtime.nights(scenario.sleep());
                if (worldRules) {
                    command(server, "gamerule keepInventory " + (scenario.keep() == EvalScenario.Keep.INVENTORY));
                    command(server, "gamerule doDaylightCycle true");
                }
                next(1);
            }
            case 1 -> { // Each a few blocks from the last, on the ground at the world's spawn.
                if (lastTick - phaseAt < SPAWN_GAP) return;
                if (spawned < scenario.everyone().size()) {
                    var base = origin != null ? origin : server.getOverworld().getSpawnPos();
                    var ground = spawnSpot(server, runtime, base.add(3 * spawned, 0, 3 * spawned));
                    String name = scenario.everyone().get(spawned);
                    KindredMod.LOGGER.info("Evaluation run: spawn {} at {}", name, ground.toShortString());
                    var at = server.getCommandSource().withPosition(net.minecraft.util.math.Vec3d.ofBottomCenter(ground));
                    // The starters from the canonical roster; any other player as a native player of that name, with no preset.
                    if (spawned < scenario.starters().size()) runtime.spawnCanonicalRoster(at, name);
                    else runtime.createNative(at, name);
                    spawned++;
                    phaseAt = lastTick;
                    return;
                }
                next(2);
            }
            case 2 -> { // Every starter in the world before its goal is set; a starter that never comes is noted, and the run goes on.
                var here = runtime.nativeStatuses(Actor.console()).stream()
                        .filter(s -> s.phase() == StoredNativePlayer.Phase.ESTABLISHED && s.connected()).toList();
                boolean all = scenario.everyone().stream().allMatch(n -> here.stream().anyMatch(s -> s.name().equalsIgnoreCase(n)));
                if (!all && lastTick - phaseAt < ESTABLISH_WAIT) return;
                if (!all) note = "not every starter came into the world: " + here.stream().map(PlayerRuntime.NativeStatus::name).toList();
                if (scenario.mode() == EvalScenario.Mode.FACTIONS) {
                    // A faction world the starters joined (M-06i), as an operator sets one up: the mode, then the spawn hub
                    // a safe zone, its lighthouse not built. Its locked rules are audited from the World Record at the end.
                    KindredMod.LOGGER.info("Evaluation run: a faction world");
                    runtime.factionsWorldForEval();
                    // Founders and joiners (founders=N): the first N players set, as their administrator may set a
                    // personality, to found at once and to invite; the rest to wait to be asked and to join.
                    if (scenario.founders() > 0) {
                        var everyone = scenario.everyone();
                        for (var status : here) {
                            int i = -1;
                            for (int k = 0; k < everyone.size(); k++) if (everyone.get(k).equalsIgnoreCase(status.name())) i = k;
                            if (i < 0) continue;
                            boolean founder = i < scenario.founders();
                            runtime.personalityForEval(status.id(), Map.of(dev.kindred.core.Personality.Trait.INITIATIVE, founder ? 80 : 20,
                                    dev.kindred.core.Personality.Trait.SOCIABILITY, founder ? 60 : 70));
                            KindredMod.LOGGER.info("Evaluation run: {} {}", status.name(), founder ? "a founder" : "waits to be asked");
                        }
                    }
                    if (runtime.factionsHub(server.getCommandSource(), false) != 1) note += (note.isEmpty() ? "" : "; ") + "the hub was not set";
                }
                // The daily activity cap the scenario sets (E-40c12a), through the operator's own command path (the store's
                // ordered writer), before any goal is set; the cap is read from the store at each dispatch. Not given, no cap
                // is touched and the players keep the product's default.
                if (scenario.capSet()) {
                    for (var status : here) {
                        if (scenario.everyone().stream().noneMatch(n -> n.equalsIgnoreCase(status.name()))) continue;
                        KindredMod.LOGGER.info("Evaluation run: daily activity cap {} h for {} (the eval's operator policy)", scenario.capHours(), status.name());
                        if (runtime.nativeSetCap(server.getCommandSource(), status.id(), scenario.capHours()) != 1) {
                            KindredMod.LOGGER.warn("Evaluation run: daily activity cap refused for {}", status.name());
                            note += (note.isEmpty() ? "" : "; ") + "activity cap refused for " + status.name();
                        }
                    }
                }
                // Each player resumed as its operator would (E-73): the resume command's own path, which takes a new player out
                // of idle observing into the playstyle the runtime gives it, and sets no goal. Not asked for, none is resumed.
                if (scenario.resume()) {
                    for (var status : here) {
                        if (scenario.everyone().stream().noneMatch(n -> n.equalsIgnoreCase(status.name()))) continue;
                        if (runtime.nativeLifecycle(server.getCommandSource(), "resume", status.id()) == 1) {
                            KindredMod.LOGGER.info("Evaluation run: resumed {} (the eval's operator policy); playstyle {}", status.name(), runtime.playstyleOf(status.id()));
                        } else {
                            KindredMod.LOGGER.warn("Evaluation run: resume refused for {}", status.name());
                            note += (note.isEmpty() ? "" : "; ") + "resume refused for " + status.name();
                        }
                    }
                }
                if (scenario.goal() != EvalScenario.Goal.NONE) {
                    var goal = switch (scenario.goal()) {
                        case NETHER -> dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL;
                        case END -> dev.kindred.core.survival.SurvivalGoal.STRONGHOLD;
                        case DRAGON -> dev.kindred.core.survival.SurvivalGoal.DRAGON;
                        case NONE -> dev.kindred.core.survival.SurvivalGoal.NONE;
                    };
                    for (var status : here) {
                        if (scenario.everyone().stream().noneMatch(n -> n.equalsIgnoreCase(status.name()))) continue;
                        KindredMod.LOGGER.info("Evaluation run: goal {} for {}", goal, status.name());
                        // A goal the runtime refuses is said in the run's record: a run with none set measures nothing.
                        if (runtime.startGoal(server.getCommandSource(), status.id(), goal) != 1) {
                            KindredMod.LOGGER.warn("Evaluation run: goal {} refused for {}", goal, status.name());
                            note += (note.isEmpty() ? "" : "; ") + "goal " + goal + " refused for " + status.name();
                        }
                    }
                }
                // The voice speaks through the strategist: either asked for with none configured is said, and the run goes on.
                if ((scenario.strategist() || scenario.voice()) && System.getenv("KINDRED_STRATEGIST") == null) {
                    note += (note.isEmpty() ? "" : "; ") + (scenario.strategist() ? "strategist" : "voice") + " asked for, the strategist not configured";
                }
                var playstyles = new java.util.TreeMap<String, String>();
                for (var status : here) {
                    if (scenario.everyone().stream().anyMatch(n -> n.equalsIgnoreCase(status.name()))) playstyles.put(status.name(), runtime.playstyleOf(status.id()));
                }
                record.playstyles(playstyles);
                startTick = lastTick;
                if (worldRules) view = ViewRecorder.open(scenario);
                if (view != null) view.capture(server, runtime, 0, false);
                attentionBefore = runtime.schedulerDiagnostics();
                startDayTime = server.getOverworld().getTimeOfDay();
                if (scenario.sprint()) command(server, "tick sprint " + scenario.ticks());
                next(3);
            }
            case 3 -> { // Running: a look once a second, the end when its ticks have run.
                long run = lastTick - startTick;
                if (run % LOOK == 0) {
                    look(server, runtime);
                    measure(server);
                    chunks(server);
                }
                if (view != null) view.capture(server, runtime, run, run >= scenario.ticks());
                if (run % ATTENTION_REPORT == 0 || run >= scenario.ticks()) attention(runtime, run);
                if (run == Math.min(CAPS_READ_AT, scenario.ticks() / 2)) readCaps(server, runtime);
                if (run >= scenario.ticks()) {
                    if (scenario.mode() == EvalScenario.Mode.FACTIONS) audit(server, runtime);
                    else end(server, true);
                }
            }
            default -> { }
        }
    }

    /**
     * When the players' caps are read back from the store: a game minute in, the scenario's cap long since saved, or
     * halfway through a shorter run so that the read is back before its file is written.
     */
    private static final long CAPS_READ_AT = 1200;

    /**
     * Each player's daily activity cap as the store now holds it, logged and put in the record (E-40c12a): what the run
     * actually played under. Read off the server thread; the record is written back on it.
     */
    private void readCaps(MinecraftServer server, PlayerRuntime runtime) {
        var names = new HashMap<java.util.UUID, String>();
        for (var status : runtime.nativeStatuses(Actor.console())) {
            if (scenario.everyone().stream().anyMatch(n -> n.equalsIgnoreCase(status.name()))) names.put(status.id(), status.name());
        }
        runtime.nativeCaps(names.keySet()).thenAccept(caps -> server.execute(() -> {
            var byName = new java.util.TreeMap<String, Long>();
            caps.forEach((id, millis) -> byName.put(names.get(id), millis));
            KindredMod.LOGGER.info("Evaluation run: daily activity caps in the store, ms: {}", byName);
            record.capsStored(byName);
        }));
    }

    /** How often the shared thinking budget's use is put in the console: every ten game minutes. */
    private static final long ATTENTION_REPORT = 12_000;
    private dev.kindred.core.attention.SchedulerDiagnostics attentionBefore;
    /** The run's tick the last report was made at: 0 is the start of the run. */
    private long attentionAt;

    /**
     * The thinking slices the players were given since the last report (ten game minutes, or what is left at the run's
     * end; the first from the run's start, F-27a17), by kind, the ticks whose two
     * milliseconds ran out, and the time the slices took: a goal plans its next step only in its slice, so a step
     * waits on it.
     */
    private void attention(PlayerRuntime runtime, long run) {
        var now = runtime.schedulerDiagnostics();
        var before = attentionBefore;
        attentionBefore = now;
        long ticks = run - attentionAt;
        attentionAt = run;
        if (before == null || ticks <= 0) return;
        var kinds = new java.util.TreeMap<String, Long>();
        now.slicesByKind().forEach((kind, n) -> kinds.put(kind.name(), n - before.slicesByKind().getOrDefault(kind, 0L)));
        long slices = now.totalSlicesStarted() - before.totalSlicesStarted();
        long nanos = now.totalOptionalNanos() - before.totalOptionalNanos();
        KindredMod.LOGGER.info("Evaluation run: thinking at tick {}: {} slices in {} ticks {}; slices refused for time {}; {} ms in all, {} us a slice; overruns {}",
                run, slices, ticks, kinds, now.softLimitExceededEvents() - before.softLimitExceededEvents(), nanos / 1_000_000,
                slices == 0 ? 0 : nanos / 1_000 / slices, now.overruns() - before.overruns());
    }

    /** The server is stopping before the ticks have run: what there is, marked incomplete. */
    void stopping(MinecraftServer server) {
        if (!finished && phase >= 3) {
            if (scenario.mode() == EvalScenario.Mode.FACTIONS && !auditing) record.factions(java.util.Map.of(), List.of(), "not run: the server stopped first");
            end(server, false);
        }
    }

    private boolean auditing;
    private double tickNanosSum;
    private long worstTickNanos, worstTickAt, heapMax;
    private int measured, over50, over200;
    /** The last server tick whose time is counted: each tick of the run counted once. */
    private long tallied = -1;
    private static final long MS = 1_000_000L;

    /**
     * Once a game second: the server's mean tick over its last hundred, the heap in use, and each tick of the run since
     * the last look counted once: its longest (and when, in ticks into the run), and how many took over 50 and over 200
     * ms. The server keeps each tick's time at its count modulo a hundred once the tick ends (an autosave's included), so
     * from within a tick the ninety-nine before it are there to read.
     */
    private void measure(MinecraftServer server) {
        tickNanosSum += server.getAverageNanosPerTick();
        long[] times = server.getTickTimes();
        long now = server.getTicks();
        for (long t = Math.max(Math.max(tallied + 1, now - (times.length - 1)), startTick + 1); t < now; t++) {
            long took = times[(int) (t % times.length)];
            if (took > worstTickNanos) {
                worstTickNanos = took;
                worstTickAt = t - startTick;
            }
            if (took > 50 * MS) over50++;
            if (took > 200 * MS) over200++;
        }
        tallied = Math.max(tallied, now - 1);
        var memory = Runtime.getRuntime();
        heapMax = Math.max(heapMax, memory.totalMemory() - memory.freeMemory());
        measured++;
    }

    /**
     * A faction world's end (M-06i): its whole history read back from the World Record, off the server thread, and
     * audited against the locked rules, then the result written. No further tick of the run counts meanwhile.
     */
    private void audit(MinecraftServer server, PlayerRuntime runtime) {
        if (auditing) return;
        auditing = true;
        phase = 4;
        runtime.factionsAudit().whenComplete((report, failure) -> server.execute(() -> {
            if (finished) return;
            if (failure != null || report == null) {
                record.factions(java.util.Map.of(), List.of(), "the Record could not be read: " + (failure == null ? "no report" : failure.getMessage()));
            } else {
                record.factions(report.counts(), report.violations(), "");
                KindredMod.LOGGER.info("Evaluation run: the faction world audited: {} {}", report.counts(),
                        report.clean() ? "no rule broken" : report.violations().size() + " rules broken: " + report.violations());
            }
            end(server, true);
        }));
    }

    /**
     * The ground nearest {@code near} where a starter can be made, as the roster spawn takes it, looked for outward to
     * {@link #SPAWN_SEARCH} blocks: the spot itself first, so that a starter whose spot was taken is made where it always
     * was. In a jungle the ground at the spot was a trunk's top in its leaves, which the spawn refuses, and the run went
     * on without two of its three starters (seed 404 in each ten-seed run). The spot itself when nothing round it is taken.
     */
    private static net.minecraft.util.math.BlockPos spawnSpot(MinecraftServer server, PlayerRuntime runtime, net.minecraft.util.math.BlockPos near) {
        var world = server.getOverworld();
        for (int r = 0; r <= SPAWN_SEARCH; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                var ground = world.getTopPosition(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, near.add(dx, 0, dz));
                if (runtime.nativeSpawnable(server.getCommandSource().withPosition(net.minecraft.util.math.Vec3d.ofBottomCenter(ground)))) return ground;
            }
        }
        return world.getTopPosition(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, near);
    }

    private void next(int to) {
        phase = to;
        phaseAt = lastTick;
    }

    private static void command(MinecraftServer server, String line) {
        KindredMod.LOGGER.info("Evaluation run: /{}", line);
        server.getCommandManager().executeWithPrefix(server.getCommandSource(), line);
    }

    private void reached(String name, String stage, long tick) {
        record.reached(name, stage, tick);
        if (view != null) view.milestone(name, stage, tick);
    }

    private void look(MinecraftServer server, PlayerRuntime runtime) {
        for (String name : scenario.everyone()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(name);
            if (player == null || !player.isAlive()) continue;
            var inventory = player.getInventory();
            long at = runTick(lastTick);
            if (holds(inventory, WOODEN)) reached(name, "wooden_tool", at);
            if (holds(inventory, STONE)) reached(name, "stone_tools", at);
            if (holds(inventory, IRON)) reached(name, "iron_ingot", at);
            if (holds(inventory, Set.of(Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE))) reached(name, "iron_pickaxe", at);
            if (holds(inventory, Set.of(Items.DIAMOND, Items.DIAMOND_PICKAXE, Items.DIAMOND_SWORD, Items.DIAMOND_AXE))) reached(name, "diamond", at);
            if (holds(inventory, Set.of(Items.OBSIDIAN))) reached(name, "obsidian", at);
            if (holds(inventory, Set.of(Items.BLAZE_ROD, Items.BLAZE_POWDER))) reached(name, "blaze_rods", at);
            if (holds(inventory, Set.of(Items.ENDER_EYE))) reached(name, "eyes", at);
            var dimension = player.getWorld().getRegistryKey();
            if (dimension == World.NETHER) reached(name, "nether_entered", at);
            if (dimension == World.END) reached(name, "end", at);
            if (dimension == World.END && server.getWorld(World.END) != null && server.getWorld(World.END).getEnderDragonFight() != null
                    && server.getWorld(World.END).getEnderDragonFight().hasPreviouslyKilled()) reached(name, "dragon", at);
            runtime.runState(name).ifPresent(state -> {
                int seen = stuckSeen.getOrDefault(name, 0);
                if (state.stuckSpells() > seen) {
                    for (int i = seen; i < state.stuckSpells(); i++) {
                        if (view != null) view.event(name, "stuck", at);
                        record.stuck(name, new EvalRecord.Stuck(at, state.at().getX(), state.at().getY(), state.at().getZ(), state.stuckLevel()));
                    }
                    stuckSeen.put(name, state.stuckSpells());
                }
                // The goal keeps its last fifty rescues; the record keeps each once, in order.
                int known = rescuesSeen.getOrDefault(name, 0), held = state.rescues().size();
                if (held < known) known = 0; // A new goal: its rescues start again.
                for (int i = known; i < held; i++) record.rescued(name, new EvalRecord.Rescue(at, state.rescues().get(i)));
                if (view != null && held > known) view.event(name, "rescue", at);
                rescuesSeen.put(name, held);
                if (STRONGHOLD_FOUND.contains(state.endStage())) reached(name, "stronghold", at);
                record.tokens(name, state.modelTokens());
                record.latched(name, state.legLatchedTicks());
            });
        }
    }

    /** At the stronghold: its portal room sought, or found. */
    private static final Set<String> STRONGHOLD_FOUND = Set.of("PORTAL_ROOM", "DONE");
    private static final Set<Item> WOODEN = Set.of(Items.WOODEN_PICKAXE, Items.WOODEN_AXE, Items.WOODEN_SHOVEL, Items.WOODEN_SWORD, Items.WOODEN_HOE);
    private static final Set<Item> STONE = Set.of(Items.STONE_PICKAXE, Items.STONE_AXE, Items.STONE_SHOVEL, Items.STONE_SWORD, Items.STONE_HOE);
    /** An iron ingot, or what it was made into straight away. */
    private static final Set<Item> IRON = Set.of(Items.IRON_INGOT, Items.IRON_PICKAXE, Items.IRON_SWORD, Items.IRON_AXE, Items.IRON_SHOVEL,
            Items.IRON_CHESTPLATE, Items.IRON_HELMET, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.BUCKET, Items.WATER_BUCKET,
            Items.LAVA_BUCKET, Items.SHIELD, Items.FLINT_AND_STEEL);

    private static boolean holds(net.minecraft.entity.player.PlayerInventory inventory, Set<Item> items) {
        for (int slot = 0; slot < inventory.size(); slot++) if (items.contains(inventory.getStack(slot).getItem())) return true;
        return false;
    }

    @Override
    public void died(String player, ServerPlayerEntity body, String cause, String stage, String stance, String habits, String task) {
        var world = body.getServerWorld();
        var at = body.getBlockPos();
        if (view != null) view.event(player, "death", runTick(world.getServer().getTicks()));
        record.died(player, new EvalRecord.Death(runTick(world.getServer().getTicks()), cause, at.getX(), at.getY(), at.getZ(), world.getLightLevel(at),
                world.getTimeOfDay() % 24_000, world.getRegistryKey().getValue().toString(), body.getHungerManager().getFoodLevel(),
                world.isSkyVisible(at.up()), stage, stance, habits, task));
    }

    @Override
    public void ended(String player, String skill, String state, String label) {
        if (view != null && ("BLOCKED".equals(state) || "COMPLETED".equals(state))) {
            view.event(player, "BLOCKED".equals(state) ? "blocked" : "task_complete", runTick(lastTick));
        }
        if (!"COMPLETED".equals(state)) return;
        // A frame's obsidian is cast where it stands and never held.
        if ("native_cast".equals(skill)) reached(player, "obsidian", runTick(lastTick));
        if ("native_ignite_portal".equals(skill)) reached(player, "portal_lit", runTick(lastTick));
    }

    @Override
    public void bridged(String player, long blocks, long ticks) {
        record.bridged(player, blocks, ticks);
    }

    /** A server tick as ticks into the run: from when the goals were set, none before. */
    private long runTick(long serverTick) {
        return startTick < 0 ? 0 : Math.max(0, serverTick - startTick);
    }

    /** The Overworld's time of day as the run began, to tell the days that passed over it; negative before. */
    private long startDayTime = -1;
    /** Each player's chunk at the last look, by its world: the world's key, then x and z. */
    private final java.util.Map<String, Object[]> chunkAt = new java.util.HashMap<>();

    /**
     * Once a game second (E-70a's measure): each player's loaded area, the square of chunks the server's view distance
     * keeps round the chunk it stands in, as the server keeps it. The chunks that came into it since the last look are
     * its chunk-loads (all of them on its first look, after a death and in another world); the area times the second
     * is its chunk-ticks. A player not in the world holds none.
     */
    private void chunks(MinecraftServer server) {
        int r = server.getPlayerManager().getViewDistance(), side = 2 * r + 1;
        long area = (long) side * side;
        for (String name : scenario.everyone()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(name);
            if (player == null || !player.isAlive()) {
                chunkAt.remove(name);
                continue;
            }
            var key = player.getWorld().getRegistryKey();
            int x = player.getChunkPos().x, z = player.getChunkPos().z;
            Object[] last = chunkAt.get(name);
            long loads = area;
            if (last != null && last[0] == key) {
                long overlap = (long) Math.max(0, side - Math.abs(x - (int) last[1])) * Math.max(0, side - Math.abs(z - (int) last[2]));
                loads = area - overlap;
            }
            record.chunks(name, loads, area * LOOK);
            chunkAt.put(name, new Object[] {key, x, z});
        }
    }

    private void end(MinecraftServer server, boolean complete) {
        if (view != null) view.close(complete);
        finished = true;
        if (startDayTime >= 0) record.days((server.getOverworld().getTimeOfDay() - startDayTime) / 24_000.0);
        if (measured > 0) record.server(tickNanosSum / measured / 1e6, worstTickNanos / 1e6, worstTickAt, over50, over200, heapMax / (1024 * 1024), measured);
        if (EvalItemSources.on) {
            EvalItemSources.snapshot(server);
            EvalItemSources.stop();
            var items = EvalItemSources.result();
            record.items(items.report(), items.origins(), items.untaggedPickups(), items.forgottenDrops(), items.snapshotMicrosMean(), items.snapshotMicrosMax(),
                    items.tagMicrosMean(), items.tagMicrosMax());
            KindredMod.LOGGER.info("Evaluation run: item sources: {} gained, {} paid by a source, {} with none{}", items.report().gained(), items.report().paid(),
                    items.report().violationCount(), items.report().clean() ? "" : ": " + items.report().violations());
        }
        long run = startTick < 0 ? 0 : lastTick - startTick;
        String build = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
        String json = record.toJson(build + (note.isEmpty() ? "" : " (" + note + ")"), server.getOverworld().getSeed(), run, complete);
        try {
            Files.createDirectories(out.getParent());
            Path partial = out.resolveSibling(out.getFileName() + ".partial");
            Files.writeString(partial, json, StandardCharsets.UTF_8);
            Files.move(partial, out, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            KindredMod.LOGGER.info("Evaluation run: {} ticks run, result written to {}", run, out);
        } catch (IOException failure) {
            KindredMod.LOGGER.error("Evaluation run: the result could not be written to {}", out, failure);
        }
        if (finish != null) finish.run();
        else if (complete) server.stop(false);
    }

    /** For a fixture: a run on its own runtime, round {@code origin}, the file where it says, and what to do at the end in place of stopping. */
    static EvalBootstrap forTest(String scenario, Path out, Runnable finish, net.minecraft.util.math.BlockPos origin) {
        return new EvalBootstrap(EvalScenario.parse(scenario), out, finish, origin, false);
    }

    /** The world's seed, read on the server thread as the run goes. */
    private long seed;

    /** The record so far, as the file will hold it, for the watch page (E-48); read on the server thread. */
    @Override
    public String resultSoFar() {
        return record.toJson("running", seed, startTick < 0 ? 0 : lastTick - startTick, finished);
    }

    /** For a fixture: the stages and deaths recorded so far, as the file would hold them. */
    String recordForTest(MinecraftServer server) {
        return record.toJson("test", server.getOverworld().getSeed(), startTick < 0 ? 0 : lastTick - startTick, finished);
    }

    List<String> startersForTest() { return scenario.starters(); }
}
