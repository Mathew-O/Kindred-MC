package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import dev.kindred.persistence.StoredNativePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.test.CustomTestProvider;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.test.TestFunction;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * In plain terms: deaths from real runs played again. Every replay kept in the suite's resources is run three times,
 * from the ground it died in and the state it had, by the real runtime: it passes if the player is alive at the end. And
 * a GameTest that a death is captured within one server tick and reads back as a replay.
 *
 * Technical: F-27. {@link #replays()} is vanilla's generator ({@code @CustomTestProvider} in yarn 1.21.1; mojang's
 * {@code GameTestGenerator}), which {@code TestFunctions.register} calls on its own when Fabric registers this class from
 * the {@code fabric-gametest} entrypoint: each {@code data/kindred_gametest/gametest/replays/<id>.json} with its structure
 * {@code kindred_gametest:replays/<id>} gives three tests in a batch of their own. A replay is staged by definition: the
 * ground is the structure, the player is made from its state, with the fixtures' own runtime and edit policy.
 */
public final class ReplayGameTests implements FabricGameTest {
    static final String REPLAYS = "data/kindred_gametest/gametest/replays";
    /**
     * Each replay's runtime, with the server tick past which its test is over. A test that times out never reaches its
     * own stop, and its player lived on into later batches: it fell when its scene was cleared, respawned at the world's
     * spawn and kept acting (12 or 13 a run in the corpus gate on 7ec519c). A server tick listener stops each one as
     * soon as its test has ended, passed or failed, or its test's time is past: the test's finally.
     */
    private static final java.util.Map<PlayerRuntime, Long> LIVE = new java.util.concurrent.ConcurrentHashMap<>();
    /** Each replay runtime's test, to stop it as soon as its test has ended, passed or failed. */
    private static final java.util.Map<PlayerRuntime, net.minecraft.test.GameTestState> TESTS = new java.util.concurrent.ConcurrentHashMap<>();
    /** Each replay's mobs held still until its player is in place: given their AI back however the test ended. */
    private static final java.util.Map<PlayerRuntime, java.util.List<net.minecraft.entity.mob.MobEntity>> HELD = new java.util.concurrent.ConcurrentHashMap<>();

    private static void release(PlayerRuntime runtime) {
        var mobs = HELD.remove(runtime);
        if (mobs != null) for (var mob : mobs) if (mob.isAlive()) mob.setAiDisabled(false);
    }

    /** The chunks kept loaded for a replay staged in another dimension, let go once its test has ended (F-27a2). */
    private static final java.util.Map<PlayerRuntime, Runnable> FORCED = new java.util.concurrent.ConcurrentHashMap<>();

    /** The test a context belongs to: TestContext keeps it private, and its end is what a finally would follow. */
    static net.minecraft.test.GameTestState testOf(TestContext context) {
        for (var field : TestContext.class.getDeclaredFields()) {
            if (field.getType() != net.minecraft.test.GameTestState.class) continue;
            try {
                field.setAccessible(true);
                return (net.minecraft.test.GameTestState) field.get(context);
            } catch (ReflectiveOperationException | RuntimeException unreadable) {
                return null;
            }
        }
        return null;
    }

    private static final java.util.concurrent.atomic.AtomicBoolean WATCHING = new java.util.concurrent.atomic.AtomicBoolean();

    /** Every server tick, any replay past its test's time is stopped: the finally of a test that timed out. */
    private static void watch() {
        if (WATCHING.compareAndSet(false, true))
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
                stopFinished(server.getTicks());
                restoreIfNoneLeft(server);
            });
    }

    /**
     * The server's difficulty, weather and time of day as they were before the replays now running set theirs, put back once the last
     * of them has ended. A replay sets both server-wide to its record; left so, the contract suite's later batches ran on
     * a replay's easy difficulty or in its rain, and a shield fixture and a crystal's blast fixture failed (CI on #164).
     */
    private static net.minecraft.world.Difficulty difficultyBefore;
    private static boolean rainingBefore, thunderingBefore;
    private static int clearBefore, rainBefore;
    private static long timeBefore;

    static void remember(net.minecraft.server.MinecraftServer server, net.minecraft.server.world.ServerWorld world) {
        if (!LIVE.isEmpty() || difficultyBefore != null) return;
        difficultyBefore = server.getSaveProperties().getDifficulty();
        rainingBefore = world.isRaining();
        thunderingBefore = world.isThundering();
        var properties = server.getSaveProperties().getMainWorldProperties();
        clearBefore = properties.getClearWeatherTime();
        rainBefore = properties.getRainTime();
        timeBefore = world.getTimeOfDay();
    }

    static void restoreIfNoneLeft(net.minecraft.server.MinecraftServer server) {
        if (!LIVE.isEmpty() || difficultyBefore == null) return;
        server.setDifficulty(difficultyBefore, true);
        server.getOverworld().setWeather(clearBefore, rainBefore, rainingBefore, thunderingBefore);
        server.getOverworld().setTimeOfDay(timeBefore);
        difficultyBefore = null;
    }

    private static void stopFinished(long tick) {
        for (var it = LIVE.entrySet().iterator(); it.hasNext(); ) {
            var live = it.next();
            var test = TESTS.get(live.getKey());
            if (live.getValue() >= tick && (test == null || !test.isCompleted())) continue;
            it.remove();
            TESTS.remove(live.getKey());
            release(live.getKey());
            var forced = FORCED.remove(live.getKey());
            if (forced != null) forced.run();
            if (live.getKey().running()) live.getKey().stop();
        }
    }

    /** Three tests for every replay in the suite's resources; none when there are none. */
    @CustomTestProvider
    public Collection<TestFunction> replays() {
        var tests = new ArrayList<TestFunction>();
        var folder = FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath(REPLAYS));
        if (folder.isEmpty() || !Files.isDirectory(folder.get())) return tests;
        try (var files = Files.list(folder.get())) {
            for (Path file : files.filter(f -> f.getFileName().toString().endsWith(".json")).sorted().toList()) {
                String id = file.getFileName().toString().replace(".json", "");
                JsonObject replay = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                int ticks = replay.has("ticks") ? replay.get("ticks").getAsInt() : 1200;
                for (int n = 1; n <= 3; n++) {
                    int run = n;
                    tests.add(new TestFunction("replay_" + id, "replaygametests." + id + "_" + n, "kindred_gametest:replays/" + id,
                            BlockRotation.NONE, ticks + 600, 0L, true, false, 1, 1, true, context -> play(context, replay, id, run, ticks)));
                }
            }
        } catch (Exception unreadable) {
            throw new IllegalStateException("A replay in " + REPLAYS + " could not be read", unreadable);
        }
        return tests;
    }

    /**
     * The replay's own server policy, in its own runtime's edits.properties: world edits on, and the dragon fight on only
     * for a replay whose recorded goal is the dragon, as its recording server had it (the goal is refused otherwise: all 26
     * of the corpus's dragon scenes failed "Its goal, DRAGON, accepted" in every run up to #157's gate). The fight is
     * the runtime's own setting, read from this file when it starts, so no other replay's runtime ever sees it on.
     */
    static String edits(JsonObject state) {
        boolean dragon = state.has("goal") && "DRAGON".equals(state.get("goal").getAsString());
        return "autonomousEdits=true\nprotectionKnown=true\n" + (dragon ? "dragonFight=true\n" : "");
    }

    /** A stand's hand-over (F-25c4ih), by the player's name: laid with its memory put back, and asked each tick: null while it goes on, else its verdict, "ok" first if good. */
    interface HandOverStand { void lay(PlayerRuntime runtime, ServerCommandSource source, UUID giver); String verdict(PlayerRuntime runtime, UUID giver, long in); }
    static final java.util.Map<String, HandOverStand> HAND_OVER = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * One run of a replay: the player made from its state where it died, its goal given, the ticks run. Staged: the
     * scene's mobs are held still (no AI) from the structure's placing until the player is in place, then all let go on
     * the same tick, so each run starts from the recorded positions; no mob is moved and none given a target. The
     * world's time of day, weather and difficulty are set to the record.
     */
    /** For fixtures: called with a replay's goal and what was dropped once its memory is put back, by the replay's player. */
    static final java.util.Map<String, java.util.function.BiConsumer<PortalRunCampaign, java.util.List<String>>> ON_RESTORE =
            new java.util.concurrent.ConcurrentHashMap<>();
    /** For fixtures: the replays' players whose scene's memory must be put back, or the replay fails at its start. */
    static final java.util.Set<String> MUST_RESTORE = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** For fixtures: the replays' players that must be made in their scene's recorded dimension, or the replay fails at its start. */
    static final java.util.Set<String> MUST_STAGE_IN_DIMENSION = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * The world a scene was recorded in, when it is not the test world's own dimension (F-27a2): the Nether or the End, from
     * the recorder's {@code dimension}. Null for an Overworld scene, or one recorded before scenes kept their dimension.
     */
    static net.minecraft.server.world.ServerWorld recordedWorld(net.minecraft.server.MinecraftServer server, JsonObject state,
            net.minecraft.server.world.ServerWorld test) {
        if (!state.has("dimension")) return null;
        var key = net.minecraft.registry.RegistryKey.of(RegistryKeys.WORLD, Identifier.of(state.get("dimension").getAsString()));
        if (key.equals(test.getRegistryKey())) return null;
        var world = server.getWorld(key);
        if (world == null) throw new net.minecraft.test.GameTestException("Its dimension, " + key.getValue() + ", is not on this server");
        return world;
    }

    /**
     * In plain terms: a scene from a real run is replayed with ground under it, as the world it came from had, not on a
     * layer of air the test framework leaves.
     *
     * Technical: F-27a10. Vanilla 1.21.1's {@code StructureTestUtil.clearArea} clears from one below the structure up to
     * air (its altitude is the box's minY − 1; stone below that), so an Overworld scene, set one above its structure
     * block, stands on a one-block gap: a dig-down from its lowest layer was refused for no landing, and its water drained
     * into the gap. Every cell of that layer under the scene's footprint ({@code corner} + (dx, −1, dz)) is set to stone,
     * vanilla's own fill raised one layer: not the lowest layer copied down, which would duplicate ore and items the
     * recorded world never had. The structure block's own cell is left. Fluid that leaked in is replaced with the rest.
     * Test infrastructure only. Returns {cells under the lowest layer's solid cells, under its air or fluid, leaked fluid}.
     */
    static int[] groundUnder(net.minecraft.server.world.ServerWorld world, BlockPos corner, int w, int d, String scene) {
        int underSolid = 0, underOpen = 0, leaked = 0;
        var stone = Blocks.STONE.getDefaultState();
        for (int dx = 0; dx < w; dx++)
            for (int dz = 0; dz < d; dz++) {
                BlockPos above = corner.add(dx, 0, dz), gap = above.down();
                var under = world.getBlockState(gap);
                if (under.isOf(Blocks.STRUCTURE_BLOCK)) continue;
                if (!under.getFluidState().isEmpty()) leaked++;
                var lowest = world.getBlockState(above);
                if (lowest.isAir() || !lowest.getFluidState().isEmpty() && lowest.getCollisionShape(world, above).isEmpty()) underOpen++;
                else underSolid++;
                world.setBlockState(gap, stone, net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
        KindredMod.LOGGER.info("Replay ground (F-27a10): the gap under {} filled with stone, {} cells: {} under its lowest layer's solid cells, {} under its air or fluid; {} held fluid that had leaked in",
                scene, underSolid + underOpen, underSolid, underOpen, leaked);
        return new int[] {underSolid, underOpen, leaked};
    }

    /**
     * The scene the test placed, copied into the dimension it was recorded in (F-27a2): its blocks, their data and its
     * mobs, at the test's own x and z and the height it was recorded at (64 for a scene with none), the copies left in the
     * test world taken out. Walled round with barrier as the test world walls every test, and roofed, so that the
     * dimension's own lava and mobs beyond the scene stay out as the test world's open ground does. Its chunks are kept
     * loaded until its test has ended, and the dimension's own ground there is put back then. STAGED as every replay is;
     * nothing is given.
     */
    private static BlockPos stageIn(net.minecraft.server.world.ServerWorld to, TestContext context, BlockPos testBox, JsonObject state, PlayerRuntime runtime) {
        int w = sizeOf(state, 0, DeathReplays.WIDTH), h = sizeOf(state, 1, DeathReplays.HEIGHT), d = sizeOf(state, 2, DeathReplays.WIDTH);
        int y = state.has("origin") && state.get("origin").isJsonArray() ? state.getAsJsonArray("origin").get(1).getAsInt() : 64;
        y = Math.max(to.getBottomY() + 1, Math.min(y, to.getTopY() - h - 2));
        BlockPos at = new BlockPos(testBox.getX(), y, testBox.getZ());
        var chunks = new java.util.ArrayList<net.minecraft.util.math.ChunkPos>();
        for (int cx = (at.getX() - 1) >> 4; cx <= (at.getX() + w) >> 4; cx++)
            for (int cz = (at.getZ() - 1) >> 4; cz <= (at.getZ() + d) >> 4; cz++) {
                to.setChunkForced(cx, cz, true);
                chunks.add(new net.minecraft.util.math.ChunkPos(cx, cz));
            }
        var shell = new net.minecraft.util.math.Box(at.getX() - 1, at.getY() - 1, at.getZ() - 1, at.getX() + w + 1, at.getY() + h + 1, at.getZ() + d + 1);
        for (var left : to.getOtherEntities(null, shell, e -> !(e instanceof net.minecraft.entity.player.PlayerEntity))) left.discard();
        // The dimension's own ground under the scene and its walls, put back as its test ends, its mobs taken out: nothing of
        // the replay is left there for a later one (F-22c75b's audit).
        BlockPos corner = at.add(-1, 0, -1);
        var ground = new StructureTemplate();
        ground.saveFromWorld(to, corner, new Vec3i(w + 2, h + 1, d + 2), false, null);
        FixtureBounds.kept(testOf(context), corner, corner.add(w + 1, h, d + 1));
        FORCED.put(runtime, () -> {
            for (var left : to.getOtherEntities(null, shell, e -> !(e instanceof net.minecraft.entity.player.PlayerEntity))) left.discard();
            ground.place(to, corner, corner, new net.minecraft.structure.StructurePlacementData(), to.getRandom(), net.minecraft.block.Block.NOTIFY_LISTENERS);
            chunks.forEach(c -> to.setChunkForced(c.x, c.z, false));
        });
        var template = new StructureTemplate();
        var test = context.getWorld();
        template.saveFromWorld(test, testBox, new Vec3i(w, h, d), true, null);
        template.place(to, at, at, new net.minecraft.structure.StructurePlacementData(), to.getRandom(), net.minecraft.block.Block.NOTIFY_LISTENERS);
        var barrier = Blocks.BARRIER.getDefaultState();
        for (int dx = -1; dx <= w; dx++)
            for (int dz = -1; dz <= d; dz++) {
                boolean side = dx == -1 || dx == w || dz == -1 || dz == d;
                if (side) for (int dy = 0; dy <= h; dy++) to.setBlockState(at.add(dx, dy, dz), barrier, net.minecraft.block.Block.NOTIFY_LISTENERS);
                to.setBlockState(at.add(dx, h, dz), barrier, net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
        var placed = new net.minecraft.util.math.Box(testBox.getX(), testBox.getY(), testBox.getZ(), testBox.getX() + w, testBox.getY() + h, testBox.getZ() + d);
        for (var copied : test.getOtherEntities(null, placed, e -> !(e instanceof net.minecraft.entity.player.PlayerEntity))) copied.discard();
        KindredMod.LOGGER.info("Replay staged in {} at {}, as recorded", to.getRegistryKey().getValue(), at.toShortString());
        return at;
    }

    /** Ticks from a death to its respawn when a waking's record does not say: the body lies its last twenty ticks first. */
    static final long WAKE_AGO = 20;

    /**
     * A waking's campaign told of the death it follows (F-27a5), as its own {@code died} learned it in the run: where it
     * died (the record's {@code death}, at its place in the staged scene), the cause, whether a mob killed it, and how long
     * before the waking. Nothing else: no drop's place and no item is read from the scene for it, and nothing the player did
     * not know. The drops themselves are the scene's own item entities, placed with its structure. Only when the death lies
     * in the scene's box, and only for a player with a goal (no goal, no campaign).
     */
    static void tellOfItsDeath(PlayerRuntime runtime, UUID id, JsonObject state, BlockPos boxOrigin, net.minecraft.server.world.ServerWorld world,
                                       long now, int run, String name) {
        if (!state.has("deathInside") || !state.get("deathInside").getAsBoolean() || !state.has("death") || !state.get("death").isJsonArray()) return;
        var campaign = runtime.campaignForTest(id);
        if (campaign == null) return;
        var death = state.getAsJsonArray("death");
        var origin = state.getAsJsonArray("origin");
        BlockPos at = boxOrigin.add(death.get(0).getAsInt() - origin.get(0).getAsInt(), death.get(1).getAsInt() - origin.get(1).getAsInt(),
                death.get(2).getAsInt() - origin.get(2).getAsInt());
        long ago = state.has("deathAgo") ? state.get("deathAgo").getAsLong() : WAKE_AGO;
        String cause = deathCause(state.has("cause") ? state.get("cause").getAsString() : "");
        boolean byMob = state.has("deathByMob") ? state.get("deathByMob").getAsBoolean() : byAMob(cause);
        campaign.died(at, world, now - ago, byMob, cause);
        KindredMod.LOGGER.info("Replay {} of {}: its campaign told of its death at {}, {} ticks before, {} ({}), as it learned it in the run", run, name,
                at.toShortString(), ago, byMob ? "by a mob" : "not by a mob", cause);
    }

    /** The death's own words in a waking's cause, "respawned after its death at x, y, z (Sol was slain by Zombie)…". */
    static String deathCause(String cause) {
        int open = cause.indexOf('('), close = cause.lastIndexOf(')');
        return open >= 0 && close > open ? cause.substring(open + 1, close) : "died";
    }

    /** Whether a death's words name a mob as its killer, for a waking recorded before its record said (F-27a5). */
    static boolean byAMob(String cause) {
        return cause.matches(".*\\b(slain|shot|blown up|killed|fireballed|stung|impaled|squashed|frozen to death) by [A-Z].*");
    }

    /** How long on end a no-step replay's player must have stood before its return is judged (F-25c4fp): the rule's own time. */
    static final int STOOD = 190;
    /** The watchdog's move, by its steps' words: none of them is a step of the plan. */
    private static final java.util.regex.Pattern MOVE = java.util.regex.Pattern.compile("^(try elsewhere|dig toward elsewhere|make a way elsewhere|climb away from here|Ready a block)");

    /** The scene box's size along {@code axis} as recorded, or the recorder's own when the scene has none. */
    private static int sizeOf(JsonObject state, int axis, int otherwise) {
        return state.has("size") && state.get("size").isJsonArray() && state.getAsJsonArray("size").size() > axis
                ? state.getAsJsonArray("size").get(axis).getAsInt() : otherwise;
    }

    static void play(TestContext context, JsonObject replay, int run, int ticks) {
        play(context, replay, null, run, ticks);
    }

    /**
     * The name a replay's player is made under, at most 16 letters, digits and underscores, as a player's profile name
     * must be: one of its own for each scene ({@code scene}, its id) and run. With none, a scene staged by a fixture, it
     * is the recorded player's and tick's.
     */
    static String replayName(String scene, String player, long tick, int run) {
        // The scene's id, not its player and tick: two worlds' Kindred caught at tick 99080 were one name (F-27a).
        int key = scene != null ? scene.hashCode() : player.hashCode() * 31 + (int) tick;
        return "R" + Integer.toHexString(key & 0xfffffff) + "_" + run;
    }

    /**
     * Whether a stuck player got out by leaving the {@value #ROUND} blocks round where it was caught (F-27a, F-27a21): to the
     * budget's end it has been out of them for half the budget, not counting the ticks it stood out there with no step to take.
     * Seventeen of eighteen passes of two scenes were a player at the box's wall, waiting for a feasible step to the end.
     *
     * <p>It passes nothing that being out for half the budget did not pass: what is taken off is never less than nothing.
     */
    static final class Out {
        static final double ROUND = 8;
        private final Vec3d from;
        private long since = -1, noStep;

        Out(Vec3d from) { this.from = from; }

        /** Once a tick: where it stands, and whether it has no step ({@link #withoutStep}). Back within the blocks, both begin anew. */
        void tick(Vec3d at, long tick, boolean withoutStep) {
            if (at.distanceTo(from) <= ROUND) {
                since = -1;
                noStep = 0;
                return;
            }
            if (since < 0) since = tick;
            else if (withoutStep) noStep++;
        }

        /** How long it has now been out without a break; 0 when it is not. */
        long ticks(long tick) { return since < 0 ? 0 : tick - since; }

        /** How many of those it stood with no step. */
        long noStep() { return noStep; }

        boolean passes(long tick, int budget) { return since >= 0 && ticks(tick) - noStep >= budget / 2; }

        /**
         * The verdict {@code played} ticks into the scene: out by a gain at any tick up to the budget's last, by being out on that
         * last tick alone, and else failed there. It falls once (F-27a22): a step that failed was tried again each tick for as long
         * as the test had left, and a player out for 1,400 ticks at the end of its budget passed 400 ticks after it.
         */
        Verdict verdict(long tick, long played, boolean gained, int budget) {
            if (played <= budget && gained) return Verdict.GAINED;
            if (played < budget) return Verdict.RUNNING;
            return passes(tick, budget) ? Verdict.OUT : Verdict.FAILED;
        }
    }

    enum Verdict { RUNNING, GAINED, OUT, FAILED }

    /** For fixtures: a spell scene's player put where it is to be, its goal's gain told, and the verdict heard in place of a failure. */
    interface Staged {
        void tick(ServerPlayerEntity body, long played);
        boolean gained(long played);
        void judged(Verdict verdict, long played);
    }

    static final java.util.Map<String, Staged> STAGED = new java.util.concurrent.ConcurrentHashMap<>();

    /** Fails the test at once and for good: a step that throws is tried again each tick until the test's time is up (F-27a22). */
    static void failNow(TestContext context, String why) {
        var failed = new net.minecraft.test.GameTestException(why);
        var test = testOf(context);
        if (test != null) test.fail(failed);
        throw failed;
    }

    /** A skill's runner at work; its other states are of one that has ended, or of none begun. */
    private static final java.util.Set<String> STEP_UNDER_WAY = java.util.Set.of("RUNNING", "PAUSING", "PAUSED", "COMPLETING");

    /**
     * Whether a player stands with nothing to do (F-27a21): its goal's own state is "waiting for a feasible step" and no skill is under way.
     * A rest, a wait for daylight, a meal or a fight is a skill, or has words of its own, and is not this.
     */
    static boolean withoutStep(PlayerRuntime runtime, UUID id) {
        var campaign = runtime.campaignForTest(id);
        return campaign != null && campaign.progress() != null && campaign.progress().contains(PortalRunCampaign.WAITING_FOR_A_STEP)
                && !STEP_UNDER_WAY.contains(runtime.nativeTaskForTest(id)[1]);
    }

    /** As {@link #play(TestContext, JsonObject, int, int)}, for the scene {@code scene} (its id; null for one staged). */
    static void play(TestContext context, JsonObject replay, String scene, int run, int ticks) {
        play(context, replay, scene, run, ticks, BlockPos.ORIGIN, null, null);
    }

    /** As above, the scene's box standing {@code inset} from its plot's corner: for one laid into wider ground by its fixture. */
    static void play(TestContext context, JsonObject replay, String scene, int run, int ticks, BlockPos inset) {
        play(context, replay, scene, run, ticks, inset, null, null);
    }

    /** As below, the box where the replay's own stands. */
    static void play(TestContext context, JsonObject replay, String scene, int run, int ticks,
                     java.util.function.Consumer<ServerPlayerEntity> staged, java.util.function.Function<ServerPlayerEntity, String> own) {
        play(context, replay, scene, run, ticks, BlockPos.ORIGIN, staged, own);
    }

    /**
     * As above, for a fixture's own case on a replay's scene (F-25c6p14). {@code staged}, given the body, runs once its
     * scene's mobs are let go and before its goal starts: what the fixture stages there it says so. {@code own}, given the
     * body each tick, replaces the replay's own pass: null while undecided, "" once passed, else what is wrong; still
     * undecided at the replay's budget, it fails.
     */
    private static void play(TestContext context, JsonObject replay, String scene, int run, int ticks, BlockPos inset,
                             java.util.function.Consumer<ServerPlayerEntity> staged, java.util.function.Function<ServerPlayerEntity, String> own) {
        var testWorld = context.getWorld();
        var server = testWorld.getServer();
        JsonObject state = replay;
        var at = state.getAsJsonArray("at");
        // When its scene began, for the line that says how long after it the body was made (F-27a10's re-base, timing).
        int begun = server.getTicks();
        int[] settleTries = {0};
        // A test's own position is its structure block's, one below the structure, so the structure's corner is (0, 1, 0).
        BlockPos testBox = context.getAbsolutePos(BlockPos.ORIGIN.up()).add(inset).toImmutable();
        // Played in the dimension it was recorded in (F-27a2): a Nether scene in the Nether, with its heat, its water that
        // boils away and its own mobs, not on Overworld ground.
        var recorded = recordedWorld(server, state, testWorld);
        var world = recorded != null ? recorded : testWorld;
        Path directory = server.getSavePath(WorldSavePath.ROOT).resolve("kindred-replay-" + UUID.randomUUID());
        // Made where it can stand, the nearest such cell, then set where it died: one that died falling, swimming or
        // knocked back died where no player can be made ("Make room on solid ground").
        // Where it is made, chosen once its ground has settled (below).
        ServerCommandSource[] made = new ServerCommandSource[1];
        Vec3d[] settling = new Vec3d[1];
        int[] settled = {0};
        var runtime = new PlayerRuntime(server, directory, NativePlayerSaves::read, writer -> writer);
        // An Overworld scene stands on vanilla's cleared gap until its ground is put under it (F-27a10).
        if (recorded == null) groundUnder(testWorld, testBox, sizeOf(state, 0, DeathReplays.WIDTH), sizeOf(state, 2, DeathReplays.WIDTH), scene);
        BlockPos boxOrigin = recorded == null ? testBox : stageIn(recorded, context, testBox, state, runtime);
        Vec3d start = Vec3d.of(boxOrigin).add(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
        // Made in the test world, beside the scene as placed there, whichever dimension the scene plays in: a native player
        // is made only in the Overworld (its new save's dimension, which a body made elsewhere does not match), and is moved
        // into the scene's own dimension once established, as staging moves every replay's body to where it was recorded.
        Vec3d makeNear = Vec3d.of(testBox).add(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
        try {
            Files.createDirectories(directory);
            Files.writeString(directory.resolve("edits.properties"), edits(state));
        } catch (java.io.IOException error) {
            throw new RuntimeException("Replay edit policy could not be saved", error);
        }
        runtime.start();
        watch();
        remember(server, testWorld);
        LIVE.put(runtime, (long) server.getTicks() + ticks + 600 + 20);
        var test = testOf(context);
        if (test != null) TESTS.put(runtime, test);
        // The scene's mobs held still until the player is in it (below): with their AI on from the structure's placing,
        // they moved for the 40 ticks the ground settles and the seconds the player takes to be made, different each
        // run, and the player's first choice (fight this one, back off from that one) differed with them.
        var held = new java.util.concurrent.CopyOnWriteArrayList<net.minecraft.entity.mob.MobEntity>();
        HELD.put(runtime, held);
        var mobsSaid = new java.util.HashSet<UUID>();
        // A name of its own for each replay and run: with one name for every replay of a player, the next batch's clashed
        // with a player a failed run had left in the world.
        String name = replayName(scene, state.get("player").getAsString(), state.get("tick").getAsLong(), run);
        UUID[] id = new UUID[2];
        Vec3d[] from = new Vec3d[1];
        int[] completed = {0}, dry = {-1};
        boolean[] died = {false}, stopped = {false};
        String[] ownSaid = {null};
        String[] by = {null};
        long[] began = {-1};
        NativeTelemetry.Session[] tel = { NativeTelemetry.DISABLED };
        boolean stuck = "stuck".equals(state.get("kind").getAsString());
        // A stuck spell kept by the watchdog (F-27a): out of it within the spell's budget, by its goal's own progress, or by
        // leaving the 8 blocks round where it was caught and staying out for half the budget, to its end, ticks with no step at
        // all not counted (Out, F-27a21). Moving alone was not
        // out: a loop walking between two places ("to the wall", "back the way it came") moved it 8 blocks and passed.
        boolean spell = "spell".equals(state.get("kind").getAsString());
        // A waking kept as it respawned (F-27a4): it passes as a death's scene does, alive at its budget's end; whether its
        // armour is back on by then is reported beside the pass, not part of it.
        boolean waking = "respawn".equals(state.get("kind").getAsString());
        // A stand with no step in its plan (F-25c4fp): having stood so for STOOD ticks on end, it passes once a step of its
        // plan ends completed, not a step of the watchdog's move. Before it has stood so, nothing is judged.
        boolean noStep = "noStep".equals(state.get("kind").getAsString());
        // Walled in by itself (F-25c4ft): its wall's cells, the pocket behind it, the first cell it left that into.
        var wall = new java.util.LinkedHashSet<BlockPos>();
        if (state.has("shelter")) for (var cell : state.getAsJsonObject("memory").getAsJsonArray("wall")) {
            var c = cell.getAsJsonArray();
            wall.add(boxOrigin.add(c.get(0).getAsInt(), c.get(1).getAsInt(), c.get(2).getAsInt()));
        }
        var pocket = new java.util.HashSet<BlockPos>();
        long[] standing = {-1};
        boolean[] stood = {false};
        String[] back = {null};
        int[] spells = {-1};
        String[] lastHold = {null};
        Out[] spellOut = new Out[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> {
                    context.assertTrue(runtime.isReady(), "Ready");
                    var box = new net.minecraft.util.math.Box(boxOrigin.down()).stretch(sizeOf(state, 0, DeathReplays.WIDTH), sizeOf(state, 1, DeathReplays.HEIGHT),
                            sizeOf(state, 2, DeathReplays.WIDTH));
                    for (var mob : world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, box, m -> !m.isAiDisabled())) {
                        mob.setAiDisabled(true);
                        held.add(mob);
                    }
                })
                // Its ground settled before a cell to make it in is chosen: a structure just placed settles for some
                // ticks, its gravel falling and its water spreading. The cell chosen at once was checked again by the
                // runtime as the player was made a few ticks on, no longer one to be made in by then, and the third
                // run of echo-50149 was never made ("Creation area is no longer available", CI run 387) (F-22c6).
                .createAndAdd(() -> {
                    settleTries[0]++;
                    var box = new net.minecraft.util.math.Box(boxOrigin.down()).stretch(sizeOf(state, 0, DeathReplays.WIDTH), sizeOf(state, 1, DeathReplays.HEIGHT),
                            sizeOf(state, 2, DeathReplays.WIDTH));
                    boolean falling = !world.getEntitiesByClass(net.minecraft.entity.FallingBlockEntity.class, box, e -> true).isEmpty();
                    Vec3d cell = standNear(testWorld, makeNear);
                    settled[0] = !falling && cell.equals(settling[0]) ? settled[0] + 1 : 0;
                    settling[0] = cell;
                    context.assertTrue(settled[0] >= 40, "Its ground settled: " + (falling ? "gravel falling" : "the cell to make it in " + cell + " for " + settled[0] + " ticks"));
                    made[0] = server.getCommandSource().withWorld(testWorld).withPosition(cell);
                })
                .createAndAdd(() -> runtime.createNative(made[0], name))
                .createAndAdd(() -> {
                    var statuses = runtime.nativeStatuses(Actor.console());
                    context.assertTrue(statuses.size() == 1 && statuses.getFirst().phase() == StoredNativePlayer.Phase.ESTABLISHED && statuses.getFirst().connected(),
                            "Established: " + statuses + "; made from " + made[0].getPosition() + ", " + creationCells(testWorld, made[0].getPosition()));
                    id[0] = statuses.getFirst().id();
                    id[1] = statuses.getFirst().nativeId();
                    // "dryTicks", a fixture's own (F-25c6n36): that long beside the scene first, as nothing hurts a player for 60 ticks after it is made. None for a replay as kept.
                    if (dry[0] < 0) dry[0] = server.getTicks();
                    context.assertTrue(server.getTicks() - dry[0] >= (state.has("dryTicks") ? state.get("dryTicks").getAsInt() : 0), "Past the ticks in which nothing hurts it");
                })
                .createAndAdd(() -> {
                    ServerPlayerEntity body = server.getPlayerManager().getPlayer(id[1]);
                    if (body.getServerWorld() != world) body.teleport(world, start.x, start.y, start.z, state.get("yaw").getAsFloat(), state.get("pitch").getAsFloat());
                    body.refreshPositionAndAngles(start.x, start.y, start.z, state.get("yaw").getAsFloat(), state.get("pitch").getAsFloat());
                    restore(body, state);
                    if (state.has("dimension") && body.getServerWorld().getRegistryKey().getValue().toString().equals(state.get("dimension").getAsString()))
                        MUST_STAGE_IN_DIMENSION.remove(state.get("player").getAsString());
                    KindredMod.LOGGER.info("Replay {} of {}: made in {}", run, name, body.getServerWorld().getRegistryKey().getValue());
                    long dayBefore = testWorld.getTimeOfDay();
                    testWorld.setTimeOfDay(state.get("timeOfDay").getAsLong());
                    KindredMod.LOGGER.info("Replay timing (F-27a10): {} run {}: made {} ticks after its scene began, {} of them settling its ground; world time {} before it was set, {} as recorded",
                            scene, run, server.getTicks() - begun, settleTries[0], dayBefore, testWorld.getTimeOfDay());
                    // Its weather and difficulty as recorded (the corpus batches scenes that share them, F-27a).
                    if (state.has("raining")) {
                        boolean raining = state.get("raining").getAsBoolean(), thundering = state.has("thundering") && state.get("thundering").getAsBoolean();
                        testWorld.setWeather(raining ? 0 : 24000, raining ? 24000 : 0, raining, thundering);
                    }
                    if (state.has("difficulty")) {
                        var difficulty = net.minecraft.world.Difficulty.byName(state.get("difficulty").getAsString());
                        if (difficulty != null) server.setDifficulty(difficulty, true);
                    }
                    release(runtime);
                    if (staged != null) staged.accept(body);
                    runtime.observeRun(new RunObserver() {
                        @Override public void died(String p, ServerPlayerEntity b, String cause, String stage, String stance, String habits, String task) { if (!died[0]) by[0] = cause; died[0] = true; }
                        @Override public void ended(String p, String skill, String result, String label) { if ("COMPLETED".equals(result)) completed[0]++;
                            if ("COMPLETED".equals(result) && stood[0] && back[0] == null && label != null && !MOVE.matcher(label).find()) back[0] = label; }
                    });
                    var goal = SurvivalGoal.valueOf(state.get("goal").getAsString());
                    if (goal != SurvivalGoal.NONE) context.assertTrue(runtime.startGoal(made[0], id[0], goal) == 1, "Its goal, " + goal + ", accepted");
                    // The sea's top where its box stands here: a player knows that level (F-25c4eo6).
                    if (goal != SurvivalGoal.NONE && state.has("origin")) runtime.campaignForTest(id[0]).seaTopForTest(boxOrigin.getY() + SeaWayOut.SEA_TOP - state.getAsJsonArray("origin").get(1).getAsInt());
                    // Its goal's own memory of the box, as the recorder kept it (F-27a): what it had set aside, given up and
                    // known. Put back into this replay's own goal, nothing else; what does not fit is dropped and logged.
                    if (state.has("memory") && state.get("memory").isJsonObject()) {
                        var campaign = runtime.campaignForTest(id[0]);
                        var dropped = campaign.restoreMemory(state.getAsJsonObject("memory"), boxOrigin, sizeOf(state, 0, DeathReplays.WIDTH),
                                sizeOf(state, 1, DeathReplays.HEIGHT), server.getTicks(), body.getServerWorld().getRegistryKey().getValue().toString());
                        KindredMod.LOGGER.info("Replay {} of {}: its goal's memory put back, {} entries dropped{}", run, name, dropped.size(),
                                dropped.isEmpty() ? "" : ": " + String.join("; ", dropped.subList(0, Math.min(8, dropped.size()))));
                        var hook = ON_RESTORE.get(state.get("player").getAsString());
                        if (hook != null) hook.accept(campaign, dropped);
                        if (state.has("offeredHandOver")) runtime.handOverOfferedForTest(id[0]);
                        if (state.has("handOver")) HAND_OVER.get(state.get("handOver").getAsString()).lay(runtime, made[0], id[0]);
                        MUST_RESTORE.remove(state.get("player").getAsString());
                    }
                    if (waking) tellOfItsDeath(runtime, id[0], state, boxOrigin, body.getServerWorld(), server.getTicks(), run, name);
                    from[0] = body.getPos();
                    began[0] = context.getTick();
                    tel[0] = NativeTelemetry.begin(scene, run, state, boxOrigin);
                    tel[0].tick(body, 0);
                })
                // Its own step, changing nothing: a timed task that fails is tried again each tick until the test's time.
                .createAndAdd(() -> context.assertFalse(MUST_RESTORE.contains(state.get("player").getAsString()), "Its scene's memory put back"))
                .createAndAdd(() -> context.assertFalse(MUST_STAGE_IN_DIMENSION.contains(state.get("player").getAsString()),
                        "Made in " + (state.has("dimension") ? state.get("dimension").getAsString() : "its dimension") + ", as recorded"))
                .createAndAdd(() -> {
                    ServerPlayerEntity body = server.getPlayerManager().getPlayer(id[1]);
                    // A fixture's own case already decided keeps its own words when its step is tried again (F-25c6p14).
                    if (own != null && ownSaid[0] != null) throw new net.minecraft.test.GameTestException(ownSaid[0]);
                    if (body != null) sayMobsNear(body, held, mobsSaid, boxOrigin, name, context.getTick() - began[0]);
                    if (tel[0].active() && body != null && began[0] >= 0) tel[0].tick(body, context.getTick() - began[0]);
                    if (died[0] || body == null) {
                        if (!stopped[0]) {
                            stopped[0] = true;
                            runtime.stop();
                        }
                        tel[0].markDead();
                        tel[0].end("fail", by[0], false);
                        // This run's own death first; in the brackets the recorded one (tools/corpus/death_count.py reads it there).
                        // The test ends with it (F-27a22): it stays dead, and was asked again each tick until the test's time was up.
                        failNow(context, "Replay " + run + ": " + (by[0] == null ? "" : by[0] + "; ") + "died again, as it did (" + state.get("cause").getAsString() + ")");
                    }
                    if (own != null) {
                        // A fixture's own case on this scene: its own verdict, the replay's own pass not asked.
                        // Stopped once: a failing step is tried again each tick, and a stopped runtime is not stopped twice.
                        String verdict = own.apply(body);
                        if (verdict == null && context.getTick() - began[0] < ticks) throw new net.minecraft.test.GameTestException("Still running");
                        if (!stopped[0]) {
                            stopped[0] = true;
                            runtime.stop();
                        }
                        if (verdict == null) ownSaid[0] = "Replay " + run + ": undecided after " + ticks + " ticks";
                        else if (!verdict.isEmpty()) ownSaid[0] = "Replay " + run + ": " + verdict;
                        tel[0].end(ownSaid[0] == null ? "pass" : "fail", ownSaid[0], true);
                        if (ownSaid[0] != null) throw new net.minecraft.test.GameTestException(ownSaid[0]);
                        return;
                    }
                    if (state.has("shelter")) {
                        long in = context.getTick() - began[0];
                        BlockPos feet = body.getBlockPos();
                        java.util.function.Predicate<BlockPos> open = cell -> world.getBlockState(cell).getCollisionShape(world, cell).isEmpty();
                        if (pocket.isEmpty()) {
                            pocket.add(feet);
                            var next = new java.util.ArrayDeque<>(pocket);
                            while (!next.isEmpty()) {
                                BlockPos cell = next.removeFirst();
                                for (var side : net.minecraft.util.math.Direction.values()) if (open.test(cell.offset(side)) && pocket.add(cell.offset(side))) next.add(cell.offset(side));
                                if (pocket.size() > 12) throw new IllegalStateException("NOT TESTED: its pocket is open");
                            }
                            KindredMod.LOGGER.info("Own shelter {} of {}: a pocket of {} cells behind {} of its own", run, name, pocket.size(), wall.size());
                        }
                        String progress = runtime.panelBots(Actor.console()).stream().findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
                        long dug = wall.stream().filter(open).count();
                        String told = String.format(java.util.Locale.ROOT, "%d of its wall's %d dug after %d ticks, health %.1f, dirt %d, at %s; %s", dug, wall.size(), in,
                                body.getHealth(), body.getInventory().count(net.minecraft.item.Items.DIRT), feet.toShortString(), progress);
                        String wanted = state.get("shelter").getAsString();
                        Boolean ok = switch (wanted) {
                            // Out, the first cell it leaves its pocket into one of its wall's, and by no move elsewhere.
                            case "out" -> !pocket.contains(feet) ? Boolean.valueOf(wall.contains(feet) && !progress.contains("no progress here")) : in >= ticks ? Boolean.FALSE : null;
                            // The one cell set aside again stands to the end, and it opened its wall elsewhere.
                            case "other" -> {
                                BlockPos kept = wall.iterator().next();
                                yield open.test(kept) ? Boolean.FALSE : in >= ticks ? Boolean.valueOf(dug > 0) : null;
                            }
                            // Never out on the side it opened, over the lava there; the player's death fails it before this.
                            case "lava" -> feet.getY() <= wall.iterator().next().getY() - 1 && wall.contains(new BlockPos(feet.getX(), wall.iterator().next().getY() - 1, feet.getZ()))
                                    ? Boolean.FALSE : in >= ticks ? Boolean.valueOf(dug > 0) : null;
                            // Its wall stands until it is well.
                            case "healing" -> body.getHealth() >= 18 ? Boolean.valueOf(dug == 0) : dug > 0 || in >= ticks ? Boolean.FALSE : null;
                            // Its wall stands to the end.
                            default -> dug > 0 ? Boolean.FALSE : in >= ticks ? Boolean.TRUE : null;
                        };
                        if (ok == null) throw new net.minecraft.test.GameTestException("Watching: " + in);
                        // Nor its wall opened twice within 1,200 ticks and 8 blocks.
                        int again = runtime.campaignForTest(id[0]).wallOpenedAgainForTest();
                        told = "opened again " + again + "; " + told;
                        ok = ok && again == 0;
                        KindredMod.LOGGER.info("Own shelter {} {} of {}: {}; {}", wanted, run, name, ok ? "ok" : "wrong", told);
                        runtime.stop();
                        tel[0].end(ok ? "pass" : "fail", ok ? null : told, true);
                        if (!ok) throw new net.minecraft.test.GameTestException("Its own shelter, " + wanted + ": " + told);
                        return;
                    }
                    if (noStep) {
                        String progress = runtime.panelBots(Actor.console()).stream().findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
                        if (!progress.contains("waiting for a feasible step")) standing[0] = -1;
                        else if (standing[0] < 0) standing[0] = context.getTick();
                        else if (!stood[0] && context.getTick() - standing[0] >= STOOD) {
                            stood[0] = true;
                            KindredMod.LOGGER.info("No step replay {} of {}: has stood {} ticks with no step, {} ticks in", run, name, STOOD, context.getTick() - began[0]);
                        }
                        long in = context.getTick() - began[0];
                        if (state.has("handOver")) {
                            String verdict = HAND_OVER.get(state.get("handOver").getAsString()).verdict(runtime, id[0], in);
                            if (verdict == null) throw new net.minecraft.test.GameTestException("Watching: " + in);
                            boolean ok = verdict.startsWith("ok");
                            KindredMod.LOGGER.info("No step hand-over {} of {}: {}; {}", run, name, verdict, progress);
                            runtime.stop();
                            tel[0].end(ok ? "pass" : "fail", ok ? null : verdict, true);
                            if (!ok) throw new net.minecraft.test.GameTestException(verdict);
                            return;
                        }
                        // A guard (F-25c4fp): held where it stands by the purpose named, no early move made, for the whole time.
                        if (state.has("hold")) {
                            var stand = runtime.campaignForTest(id[0]).noStepForTest();
                            if (stand.moves() == 0 && stand.held() != null) lastHold[0] = stand.held().name();
                            if (stand.moves() == 0 && in < ticks) throw new net.minecraft.test.GameTestException("Watching: " + in);
                            String heldFor = String.valueOf(stand.held());
                            // One that heals moves on once it is well, and not before (untilWell).
                            boolean well = state.has("untilWell") && body.getHealth() >= body.getMaxHealth() - 1 && state.get("hold").getAsString().equals(lastHold[0]);
                            boolean ok = well || stand.moves() == 0 && heldFor.equals(state.get("hold").getAsString());
                            String told = "held for " + heldFor + " (last " + lastHold[0] + "), " + stand.moves() + " early moves after " + in + " ticks, health " + body.getHealth() + "; " + progress;
                            KindredMod.LOGGER.info("No step guard {} of {}: {}; {}", run, name, ok ? "ok" : "wrong", told);
                            runtime.stop();
                            tel[0].end(ok ? "pass" : "fail", ok ? null : told, true);
                            if (!ok) throw new net.minecraft.test.GameTestException("Wanted held for " + state.get("hold").getAsString() + ": " + told);
                            return;
                        }
                        // The watchdog's clock through an early move (F-25c4fp): its spell counted when its time is up, no later.
                        if (state.has("clock")) {
                            var campaign = runtime.campaignForTest(id[0]);
                            int bound = state.get("clock").getAsInt();
                            if (spells[0] < 0) {
                                spells[0] = campaign.stuckSpells();
                                runtime.stuckTicksForFixtures(id[0], bound);
                            }
                            boolean counted = campaign.stuckSpells() > spells[0];
                            if (!counted && in < ticks) throw new net.minecraft.test.GameTestException("Watching: " + in);
                            boolean ok = counted && in >= bound - 20 && in <= bound + 100 && campaign.noStepForTest().moves() == 1;
                            String told = (counted ? "its spell counted" : "no spell counted") + " after " + in + " ticks, of " + bound + ", " + campaign.noStepForTest().moves() + " early moves; " + progress;
                            KindredMod.LOGGER.info("No step clock {} of {}: {}; {}", run, name, ok ? "ok" : "wrong", told);
                            runtime.stop();
                            tel[0].end(ok ? "pass" : "fail", ok ? null : told, true);
                            if (!ok) throw new net.minecraft.test.GameTestException(told);
                            return;
                        }
                        if (back[0] != null || in >= ticks) {
                            String told = String.format(java.util.Locale.ROOT, "%s after %d ticks, %.1f from where it stood; %s", back[0] == null ? "no step of its plan done" : "\"" + back[0] + "\" done",
                                    in, body.getPos().distanceTo(from[0]), progress);
                            KindredMod.LOGGER.info("No step replay {} of {}: {}; {}", run, name, back[0] != null ? "ok" : stood[0] ? "wrong" : "NOT TESTED, it never stood", told);
                            runtime.stop();
                            tel[0].end(back[0] != null ? "pass" : "fail", back[0] == null ? told : null, true);
                            if (back[0] == null) {
                                by[0] = null;
                                throw new net.minecraft.test.GameTestException((stood[0] ? "Still standing: " : "NOT TESTED, it never stood: ") + told);
                            }
                            return;
                        }
                        throw new net.minecraft.test.GameTestException("Watching: " + in);
                    }
                    if (spell) {
                        if (spellOut[0] == null) spellOut[0] = new Out(from[0]);
                        long since = context.getTick() - began[0];
                        var fixture = STAGED.get(state.get("player").getAsString());
                        if (fixture != null) fixture.tick(body, since);
                        spellOut[0].tick(body.getPos(), context.getTick(), withoutStep(runtime, id[0]));
                        // Its goal's own progress: something gained since the scene began.
                        boolean gained = fixture != null ? fixture.gained(since) : runtime.goalProgressTick(id[0]) > 0;
                        var verdict = spellOut[0].verdict(context.getTick(), since, gained, ticks);
                        context.assertTrue(verdict != Verdict.RUNNING, "Still running");
                        String how = switch (verdict) {
                            case GAINED -> "out of its stuck spell, its goal gained something after " + since + " ticks";
                            case OUT -> "out of its stuck spell, out of its 8 blocks for the last " + spellOut[0].ticks(context.getTick()) + " ticks, "
                                    + spellOut[0].noStep() + " of them with no step";
                            default -> "still in its stuck spell after " + ticks + " ticks" + (spellOut[0].ticks(context.getTick()) > 0
                                    ? " (out of its 8 blocks only for the last " + spellOut[0].ticks(context.getTick())
                                            + (spellOut[0].noStep() > 0 ? ", " + spellOut[0].noStep() + " of them with no step" : "") + ")" : "");
                        };
                        KindredMod.LOGGER.info("Replay {} of {}: {}", run, name, how);
                        runtime.stop();
                        tel[0].end(verdict == Verdict.FAILED ? "fail" : "pass", verdict == Verdict.FAILED ? how : null, true);
                        if (fixture != null) fixture.judged(verdict, since);
                        else if (verdict == Verdict.FAILED) failNow(context, "Replay " + run + ": " + how);
                        return;
                    }
                    context.assertTrue(context.getTick() - began[0] >= ticks, "Still running");
                    if (stuck) {
                        context.assertTrue(body.getPos().distanceTo(from[0]) > 8 || completed[0] > 0, "Replay " + run + ": stuck where it was");
                    }
                    if (waking) {
                        int worn = 0;
                        for (var slot : net.minecraft.entity.EquipmentSlot.values()) {
                            if (slot.getType() == net.minecraft.entity.EquipmentSlot.Type.HUMANOID_ARMOR && !body.getEquippedStack(slot).isEmpty()) worn++;
                        }
                        KindredMod.LOGGER.info("Replay {} of {}: its armour back on: {} ({} of 4 armour slots; reported, not the pass)", run, name,
                                worn > 0 ? "yes" : "no", worn);
                    }
                    runtime.stop();
                    tel[0].end("pass", null, true);
                })
                .createAndAdd(() -> context.assertTrue(runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * Each hostile mob that comes within 16 blocks of a replay's player, said once (F-22c266, log only): its kind, its place in the kept box, and whether it is the
     * kept moment's own, one of {@code own}, those there as the moment was laid. One that isn't came from elsewhere: another scene's, or spawned.
     */
    private static void sayMobsNear(ServerPlayerEntity body, java.util.List<net.minecraft.entity.mob.MobEntity> own, java.util.Set<UUID> said, BlockPos box, String name, long tick) {
        if (tick % 10 != 0) return;
        for (var mob : body.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, body.getBoundingBox().expand(16),
                m -> m instanceof net.minecraft.entity.mob.Monster && m.isAlive() && m.distanceTo(body) <= 16)) {
            if (!said.add(mob.getUuid())) continue;
            BlockPos at = mob.getBlockPos().subtract(box);
            KindredMod.LOGGER.info("Replay mob (F-22c266): a {} {} within 16 of {} at tick {}, at {} of its box, {} off", net.minecraft.registry.Registries.ENTITY_TYPE.getId(mob.getType()).getPath(),
                    own.contains(mob) ? "of the kept moment" : "NOT of the kept moment", name, tick, at.toShortString(), String.format(java.util.Locale.ROOT, "%.1f", mob.distanceTo(body)));
        }
    }

    /**
     * Where to make the player from: one cell west of the nearest cell to {@code at}, anywhere in the scene, where the runtime
     * makes a native player (a solid block under it, room, no mob and no water), the first of the cells round it the
     * runtime tries. A player that drowned in a flooded cave may have none in the scene at all: then it is made on the test
     * world's ground beside the scene, and moved.
     */
    /** What stands in each cell a player may be made in beside {@code from}, as the runtime checks them, for a failure's words. */
    private static String creationCells(net.minecraft.server.world.ServerWorld world, Vec3d from) {
        var cells = new ArrayList<String>();
        for (int[] offset : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            BlockPos cell = BlockPos.ofFloored(Math.floor(from.x) + offset[0] + 0.5, from.y, Math.floor(from.z) + offset[1] + 0.5);
            var bounds = new net.minecraft.util.math.Box(cell.getX() + .2, from.y, cell.getZ() + .2, cell.getX() + .8, from.y + 1.8, cell.getZ() + .8);
            cells.add(cell.toShortString() + " " + world.getBlockState(cell).getBlock().getTranslationKey().replace("block.minecraft.", "")
                    + (world.getFluidState(cell).isEmpty() ? "" : " fluid " + world.getFluidState(cell).getLevel())
                    + " on " + world.getBlockState(cell.down()).getBlock().getTranslationKey().replace("block.minecraft.", "")
                    + (world.isSpaceEmpty(null, bounds) ? "" : " not empty")
                    + world.getOtherEntities(null, bounds).stream().map(e -> " " + e.getType().getUntranslatedName()).reduce("", String::concat));
        }
        return "cells " + cells;
    }

    private static Vec3d standNear(net.minecraft.server.world.ServerWorld world, Vec3d at) {
        for (BlockPos cell : BlockPos.iterateOutwards(BlockPos.ofFloored(at), DeathReplays.WIDTH / 2 + 4, DeathReplays.HEIGHT, DeathReplays.WIDTH / 2 + 4)) {
            var bounds = new net.minecraft.util.math.Box(cell.getX() + .2, cell.getY(), cell.getZ() + .2, cell.getX() + .8, cell.getY() + 1.8, cell.getZ() + .8);
            if (world.isSpaceEmpty(null, bounds) && world.getOtherEntities(null, bounds).isEmpty() && world.getFluidState(cell).isEmpty()
                    && world.getBlockState(cell.down()).isSolidBlock(world, cell.down())) {
                return Vec3d.ofBottomCenter(cell.west());
            }
        }
        return at;
    }

    /** Its state as the replay holds it: where it stood, its vitals ten seconds before, what it held, its effects. */
    static void restore(ServerPlayerEntity body, JsonObject state) {
        var world = body.getServerWorld();
        var ops = world.getRegistryManager().getOps(JsonOps.INSTANCE);
        var inventory = body.getInventory();
        inventory.clear();
        for (var element : state.getAsJsonArray("inventory")) {
            var item = element.getAsJsonObject();
            ItemStack.CODEC.parse(ops, item.get("stack")).result().ifPresent(stack -> inventory.setStack(item.get("slot").getAsInt(), stack));
        }
        inventory.selectedSlot = state.get("selected").getAsInt();
        body.clearStatusEffects();
        for (var element : state.getAsJsonArray("effects")) {
            var effect = element.getAsJsonObject();
            Registries.STATUS_EFFECT.getEntry(Identifier.of(effect.get("id").getAsString())).ifPresent(entry ->
                    body.addStatusEffect(new StatusEffectInstance(entry, effect.get("duration").getAsInt(), effect.get("amplifier").getAsInt())));
        }
        body.setHealth(Math.max(1, state.get("health").getAsFloat()));
        body.getHungerManager().setFoodLevel(state.get("food").getAsInt());
        body.getHungerManager().setSaturationLevel(state.get("saturation").getAsFloat());
        body.setAir(state.get("air").getAsInt());
        body.setAbsorptionAmount(state.get("absorption").getAsFloat());
    }

    /**
     * A death captured within one server tick, its files written off the tick, and the capture read back as a replay:
     * the structure 33 by 17 by 33 with the mob that killed it, and its state with what it held and its vitals ten
     * seconds before. Staged: stone to stand on, a zombie with its AI off beside it, a stone pickaxe and bread; health 14
     * when its vitals are noted; then killed by the zombie.
     */
    /**
     * In plain terms: two scenes of the same player caught at the same tick in two worlds play as two players, never one
     * name for both.
     *
     * Technical: {@link #replayName} (F-27a). Named from the recorded player and tick alone, the corpus's
     * {@code e40a20-79a9aad-404-kindred-99080} and {@code diag-factions303-079bdc2-303-kindred-99080} were both made as
     * {@code R2d3924b_1}, in batches one after the other, and the two {@code 123080} scenes as one name in the same
     * batch; the report counted a player acting after its own batch in every run. Passes if each scene's name is its
     * own, the same scene's runs differ, and each is a valid profile name.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "replayNames", tickLimit = 20)
    public void twoScenesOfOnePlayerAtOneTickGetNamesOfTheirOwn(TestContext context) {
        String[][] pairs = {
                {"e40a20-79a9aad-404-kindred-99080", "diag-factions303-079bdc2-303-kindred-99080"},
                {"e40a20-79a9aad-20261030-kindred-123080", "e40a20-79a9aad-404-kindred-123080"}};
        long[] ticks = {99080, 123080};
        for (int i = 0; i < pairs.length; i++) {
            String a = replayName(pairs[i][0], "Kindred", ticks[i], 1), b = replayName(pairs[i][1], "Kindred", ticks[i], 1);
            context.assertTrue(!a.equals(b), "One name for two scenes: " + pairs[i][0] + " and " + pairs[i][1] + " both " + a);
            context.assertTrue(!a.equals(replayName(pairs[i][0], "Kindred", ticks[i], 2)), "One name for two runs: " + a);
            for (String name : new String[] {a, b}) {
                context.assertTrue(name.length() <= 16 && name.matches("[A-Za-z0-9_]+"), "Not a profile name: " + name);
            }
        }
        context.complete();
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "replayCapture", tickLimit = 1200)
    public void aDeathIsCapturedWithinOneTickAndReadsBackAsAReplay(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var replays = new DeathReplays(f.directory.resolve("replays"), null);
        ServerPlayerEntity[] dead = new ServerPlayerEntity[1];
        net.minecraft.entity.mob.ZombieEntity[] zombie = new net.minecraft.entity.mob.ZombieEntity[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Replayed"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 5));
                    player.setHealth(14);
                    f.runtime.captureReplays(replays);
                    replays.note("Replayed", player, world.getServer().getTicks());
                    var made = net.minecraft.entity.EntityType.ZOMBIE.create(world);
                    zombie[0] = made;
                    made.refreshPositionAndAngles(player.getX() + 2, player.getY(), player.getZ(), 0, 0);
                    made.setPersistent();
                    made.setAiDisabled(true);
                    made.setInvulnerable(true);
                    world.spawnEntity(made);
                })
                // Retried until the blow lands: a player that has just joined takes no damage for a moment.
                .createAndAdd(() -> {
                    dead[0] = f.player();
                    dead[0].damage(context.getWorld().getDamageSources().mobAttack(zombie[0]), 1000f);
                    context.assertTrue(!dead[0].isAlive(), "Killed by the zombie");
                })
                .createAndAdd(() -> {
                    var capture = replays.latestForTest();
                    context.assertTrue(capture.isPresent(), "No capture at its death");
                    // The capture's own work on the server thread, in its CPU time: its wall time also counts the pauses of
                    // a collector or of other servers on the same cores, which no capture causes.
                    double ms = capture.get().nanosOnThread() / 1e6, cpu = capture.get().cpuNanosOnThread() / 1e6;
                    context.assertTrue(cpu <= 50, "The capture took " + cpu + " ms of the server thread's time, more than a tick (" + ms + " ms by the clock)");
                    try {
                        capture.get().written().get(10, TimeUnit.SECONDS);
                    } catch (Exception late) {
                        throw new net.minecraft.test.GameTestException("The replay's files not written: " + late);
                    }
                    Path folder = capture.get().folder();
                    try {
                        JsonObject state = JsonParser.parseString(Files.readString(folder.resolve("replay.json"))).getAsJsonObject();
                        context.assertTrue("death".equals(state.get("kind").getAsString()) && "Replayed".equals(state.get("player").getAsString()), "Its kind and player: " + state);
                        context.assertTrue(state.get("health").getAsFloat() == 14f, "Its vitals ten seconds before: " + state.get("health"));
                        context.assertTrue(state.get("inventory").toString().contains("stone_pickaxe"), "What it held: " + state.get("inventory"));
                        context.assertTrue(state.get("cause").getAsString().contains("Zombie"), "Its cause: " + state.get("cause"));
                        var template = new StructureTemplate();
                        var nbt = NbtHelper.fromNbtProviderString(Files.readString(folder.resolve("replay.snbt")));
                        template.readNbt(context.getWorld().getRegistryManager().getWrapperOrThrow(RegistryKeys.BLOCK), nbt);
                        context.assertTrue(template.getSize().equals(new Vec3i(DeathReplays.WIDTH, DeathReplays.HEIGHT, DeathReplays.WIDTH)), "Its size: " + template.getSize());
                        context.assertTrue(nbt.getList("entities", 10).size() >= 1, "The zombie in it");
                        KindredMod.LOGGER.info("Replay capture fixture: {} ms of the server thread's time, {} ms by the clock, {} KB", String.format(java.util.Locale.ROOT, "%.1f", cpu),
                                String.format(java.util.Locale.ROOT, "%.1f", ms), Files.size(folder.resolve("replay.snbt")) / 1024);
                    } catch (java.io.IOException | com.mojang.brigadier.exceptions.CommandSyntaxException unreadable) {
                        throw new net.minecraft.test.GameTestException("The replay does not read back: " + unreadable);
                    }
                    zombie[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * A scene made here as the recorder writes one, in a bedrock pen on the field: the player at (16, 4, 16) in the box with
     * bread, a jungle log three high four east, day, the portal goal; with {@code memory} when given (STAGED).
     */
    static JsonObject pennedScene(TestContext context, String player, long tick, String memory) {
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up());
        BlockPos feet = box.add(16, 4, 16);
        var world = context.getWorld();
        FixtureGround.keep(context, feet.add(-8, -3, -8), feet.add(8, 8, 8));
        for (BlockPos c : BlockPos.iterate(feet.add(-8, -3, -8), feet.add(8, 8, 8))) {
            int dx = c.getX() - feet.getX(), dy = c.getY() - feet.getY(), dz = c.getZ() - feet.getZ();
            boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == 6 && dy <= 4, floor = Math.max(Math.abs(dx), Math.abs(dz)) <= 6 && dy < 0;
            world.setBlockState(c, (wall || floor ? net.minecraft.block.Blocks.BEDROCK : net.minecraft.block.Blocks.AIR).getDefaultState());
        }
        for (int dy = 0; dy < 3; dy++) world.setBlockState(feet.add(4, dy, 0), net.minecraft.block.Blocks.JUNGLE_LOG.getDefaultState());
        String json = "{\"kind\":\"death\",\"player\":\"" + player + "\",\"tick\":" + tick + ",\"size\":[33,17,33],\"at\":[16.5,4.0,16.5],"
                + "\"yaw\":-90,\"pitch\":0,\"health\":20,\"food\":20,\"saturation\":5,\"air\":300,\"absorption\":0,\"effects\":[],"
                + "\"inventory\":[{\"slot\":0,\"stack\":{\"id\":\"minecraft:bread\",\"count\":8}}],\"selected\":0,\"timeOfDay\":1000,"
                + "\"raining\":false,\"thundering\":false,\"difficulty\":\"peaceful\",\"goal\":\"NETHER_PORTAL\",\"stage\":\"staged\","
                + "\"task\":\"nothing\",\"stance\":\"PRESS_ON\",\"habits\":\"[]\",\"cause\":\"staged\",\"ticks\":300"
                + (memory == null ? "" : ",\"memory\":" + memory) + "}";
        return JsonParser.parseString(json).getAsJsonObject();
    }

    /**
     * In plain terms: a replay of a scene whose goal had set a tree aside starts with that tree still set aside, as the
     * player had it, not with a fresh goal that would walk straight to it.
     *
     * Technical: F-27a, the harness half of the goal's memory. STAGED: a scene made as the recorder writes one (above), its
     * memory setting the tree's three logs aside; passes if the replay's goal has each set aside once its memory is put
     * back (a replay that puts back nothing fails at its start), nothing dropped, and the player lives the scene's 300 ticks.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "replayMemory", tickLimit = 1400)
    public void aScenesMemoryIsPutBackIntoItsReplaysGoal(TestContext context) {
        String memory = "{\"version\":1,\"blocked\":[{\"at\":[20,4,16],\"left\":1000000},{\"at\":[20,5,16],\"left\":1000000},{\"at\":[20,6,16],\"left\":1000000}]}";
        var scene = pennedScene(context, "Minded", 4242, memory);
        BlockPos log = context.getAbsolutePos(BlockPos.ORIGIN.up()).add(20, 4, 16).toImmutable();
        MUST_RESTORE.add("Minded");
        ON_RESTORE.put("Minded", (campaign, dropped) -> {
            ON_RESTORE.remove("Minded");
            for (int dy = 0; dy < 3; dy++) context.assertTrue(campaign.blocked(log.up(dy)), "The tree's log " + dy + " up set aside again");
            context.assertTrue(dropped.isEmpty(), "Nothing dropped: " + dropped);
        });
        play(context, scene, 1, 300);
    }

    /**
     * In plain terms: a replayed player still knows, a second into its scene, the ore it knew when the scene was recorded, though it
     * cannot see it from where it stands.
     *
     * Technical: F-27a14. {@code restoreMemory} puts a scene's {@code known} blocks into a goal whose knowledge has no dimension yet, and the
     * first scan took the player's own for a new one and forgot them all; {@link #aScenesMemoryIsPutBackIntoItsReplaysGoal} looks at
     * set-aside logs, and in the tick they are put back. STAGED: a scene made as the recorder writes one (above), one iron ore on open
     * ground two blocks behind the pen's bedrock wall, in its memory's {@code known}. Passes if the goal knows it as it is put back and
     * still {@link #KNOWN_FOR} ticks on, nothing dropped, and the player lives the scene's 300 ticks.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "replayKnown", tickLimit = 1400)
    public void anOreItKnewOutOfItsSightIsStillKnownASecondOn(TestContext context) {
        var scene = pennedScene(context, "Knowing", 4747, "{\"version\":1,\"known\":{\"IRON_ORE\":[[24,4,16]]}}");
        BlockPos ore = context.getAbsolutePos(BlockPos.ORIGIN.up()).add(24, 4, 16).toImmutable();
        context.getWorld().setBlockState(ore, net.minecraft.block.Blocks.IRON_ORE.getDefaultState());
        MUST_RESTORE.add("Knowing");
        PortalRunCampaign[] goal = new PortalRunCampaign[1];
        long[] since = {-1};
        ON_RESTORE.put("Knowing", (campaign, dropped) -> {
            ON_RESTORE.remove("Knowing");
            context.assertTrue(dropped.isEmpty(), "Nothing dropped: " + dropped);
            context.assertTrue(campaign.knowledge().all(WorldKnowledge.Kind.IRON_ORE).contains(ore), "The ore known as it is put back");
            goal[0] = campaign;
            since[0] = context.getTick();
        });
        for (int tick = 1; tick < 1100; tick++) context.runAtTick(tick, () -> {
            if (since[0] < 0 || context.getTick() != since[0] + KNOWN_FOR) return;
            var ores = goal[0].knowledge().all(WorldKnowledge.Kind.IRON_ORE);
            KindredMod.LOGGER.info("Knowing: {} ticks after its memory was put back it knows iron ore at {} (F-27a14)", KNOWN_FOR, ores);
            context.assertTrue(ores.contains(ore), "The ore still known " + KNOWN_FOR + " ticks on; it knows " + ores);
        });
        play(context, scene, 1, 300);
    }

    /** How long after a scene's memory is put back a block it knew is looked for: a second, many sweeps' steps past the first. */
    private static final int KNOWN_FOR = 20;

    /**
     * In plain terms: a scene recorded before replays kept their goal's memory plays as it always did.
     *
     * Technical: F-27a. STAGED as above with no {@code memory}: passes if nothing is put back and the player lives the
     * scene's 300 ticks, as every scene in the corpus so far.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "replayNoMemory", tickLimit = 1400)
    public void aSceneWithoutMemoryPlaysAsBefore(TestContext context) {
        var scene = pennedScene(context, "Plain", 4343, null);
        ON_RESTORE.put("Plain", (campaign, dropped) -> {
            ON_RESTORE.remove("Plain");
            throw new net.minecraft.test.GameTestException("A memory put back for a scene that has none");
        });
        play(context, scene, 1, 300);
    }
    /**
     * In plain terms: a stall caught in the Nether is played again in the Nether, not on Overworld ground where its heat,
     * its boiling water and its mobs are missing.
     *
     * Technical: F-27a2. The recorder keeps each scene's {@code dimension}, and {@link #play} staged every scene in the test
     * world, the Overworld: e40c3's Nether stalls (303's blaze fight, 8675309's reconciliation hold) could not enter the inner
     * loop as Nether scenes. STAGED: a scene made as the recorder writes one (above), recorded in the Nether; passes if its
     * player is made in the Nether and lives the scene's 300 ticks there.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "replayNether", tickLimit = 1400)
    public void aSceneRecordedInTheNetherIsPlayedInTheNether(TestContext context) {
        var scene = pennedScene(context, "Netherbound", 4545, null);
        scene.addProperty("dimension", "minecraft:the_nether");
        MUST_STAGE_IN_DIMENSION.add("Netherbound");
        play(context, scene, 1, 300);
    }

    /**
     * In plain terms: a player caught getting ready for the Nether, its portal already lit, is played again getting ready for
     * the Nether, not starting over for iron and wood as if it had no portal.
     *
     * Technical: F-27a13. {@code StrongholdLeg.active} needs a portal the leg remembers, and a scene's memory kept none: all
     * seven scenes recorded in "End: Prepare" were replayed without it. STAGED: a scene made as the recorder writes one
     * (above), its leg remembering a portal 300 blocks outside the box. Passes if the replay's goal says "End: Prepare" within
     * the scene's 300 ticks, nothing dropped.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "replayPrepare", tickLimit = 1400)
    public void aSceneRecordedInPrepareIsPlayedInPrepare(TestContext context) {
        String memory = "{\"version\":1,\"leg\":{\"dimension\":\"minecraft:overworld\",\"overworldPortal\":[316,4,16],\"netherPortal\":[40,70,-25]}}";
        var scene = pennedScene(context, "Prepared", 4646, memory);
        scene.addProperty("goal", "STRONGHOLD");
        scene.addProperty("stage", "End: Prepare: staged");
        MUST_RESTORE.add("Prepared");
        PortalRunCampaign[] goal = new PortalRunCampaign[1];
        java.util.Set<String> said = new java.util.LinkedHashSet<>();
        ON_RESTORE.put("Prepared", (campaign, dropped) -> {
            ON_RESTORE.remove("Prepared");
            goal[0] = campaign;
            if (!dropped.isEmpty()) said.add("dropped " + dropped);
        });
        for (int tick = 20; tick < 300; tick += 5) context.runAtTick(tick, () -> { if (goal[0] != null) said.add(goal[0].progress()); });
        context.runAtTick(300, () -> {
            KindredMod.LOGGER.info("Prepared replay said: {}", said);
            context.assertTrue(said.stream().anyMatch(s -> s.startsWith("End: Prepare")) && said.stream().noneMatch(s -> s.startsWith("dropped")),
                    "Recorded in End: Prepare, its replay said " + said);
        });
        play(context, scene, 1, 300);
    }

    /**
     * In plain terms: a player's portals, and where it is, come back from a scene as it knew them, wherever the scene is
     * played; in the Nether it does not take the spot it stands on for its way home.
     *
     * Technical: F-27a13. The leg's {@code memoryIn} and {@code restoreMemory}, both ways and in both dimensions: a place in the
     * scene's own dimension moves with the box, one in the other does not. A portal site partly outside the box is left out.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "replayLegMemory", tickLimit = 20)
    public void aLegsPlacesMoveWithTheBoxInItsOwnDimensionOnly(TestContext context) {
        BlockPos was = new BlockPos(1000, 60, -2000), now = new BlockPos(-500, -59, 7000);
        for (String in : new String[] {"minecraft:overworld", "minecraft:the_nether"}) {
            var kept = new PortalRunCampaign();
            boolean over = in.equals("minecraft:overworld");
            BlockPos here = new BlockPos(1400, 64, -2050), there = new BlockPos(150, 70, -260);
            String own = over ? "overworldPortal" : "netherPortal", other = over ? "netherPortal" : "overworldPortal";
            String leg = "{\"dimension\":\"" + in + "\",\"" + own + "\":[400,4,-50],\"" + other + "\":[150,70,-260],\"flights\":[[10,20,0.6,0.8]],\"stronghold\":[900,-40],\"pinned\":true}";
            var dropped = kept.restoreMemory(JsonParser.parseString("{\"version\":1,\"leg\":" + leg + "}").getAsJsonObject(), was, 33, 17, 0);
            context.assertTrue(dropped.isEmpty(), "Nothing dropped: " + dropped);
            var again = kept.memoryIn(was, 33, 17, 0).getAsJsonObject("leg");
            context.assertTrue(again.get(own).toString().equals("[400,4,-50]") && again.get(other).toString().equals("[150,70,-260]"), "Kept as it was: " + again);
            var moved = new PortalRunCampaign();
            moved.restoreMemory(kept.memoryIn(was, 33, 17, 0), now, 33, 17, 0);
            var from = moved.memoryIn(was, 33, 17, 0).getAsJsonObject("leg");
            BlockPos at = here.subtract(was).add(now).subtract(was);
            context.assertTrue(from.get(own).toString().equals("[" + at.getX() + "," + at.getY() + "," + at.getZ() + "]"), "Moved with the box: " + from);
            context.assertTrue(from.get(other).toString().equals("[" + there.getX() + "," + there.getY() + "," + there.getZ() + "]"), "The other dimension's as it was: " + from);
            context.assertTrue(from.get("dimension").getAsString().equals(in) && from.get("pinned").getAsBoolean(), "Its dimension and pin: " + from);
        }
        context.complete();
    }
}
