package dev.kindred.fabric;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Ground a fixture lays put back as it found it when the fixture ends, and the animals and items left on it taken
 * away. The test server keeps whatever a test changed, so the field one fixture laid lay under the tests placed there
 * after it, and its animals wandered on into them: a ranch went after a cow on ground another had raised above its
 * pen, and penned a cow not its own (full run 20 on 2026-10-24). A fixture that fails is put back as its test ends: its
 * field left laid lay under the next test placed beside it (a failed bring left its hall and line where the pit test
 * after it stood, full run 53 on 2026-10-29).
 *
 * <p>A fixture that kills its player to stage a later life: what it holds on waking is not what it held at the death. The
 * game copies the inventory into the new body only if keepInventory holds when the body respawns, a tick or more after
 * the death; set and put back within the death's own step, the pack is lost (F-25c4gz). keepInventory is the whole
 * server's rule, so it is not set at all: the pack is given on waking, and what the player began before that is cut short
 * with {@code PlayerRuntime.interruptForFixtures} ({@code NativeTableAlongGameTests}).
 */
final class FixtureGround {
    /**
     * Test structures of empty ground, as wide as a fixture's field: the test server spaces its tests by their
     * structures and runs several at once, so a fixture that lays ground wider than its structure laid it over another
     * running beside it (the night fixture and the repair fixture, two players called Mason, on one field). The server
     * also clears a test's structure, keeps it loaded while it runs, and walls it round with barriers, which keep its
     * players and animals on its own field; with sky access, as these fixtures ask, it puts no barrier over it, which
     * over a structure this wide shut its whole field from the sky ("No flat open ground for a cabin"). {@link #WIDE}
     * is 120 by 120 and 40 high, {@link #FIELD} 80 by 80 and 32 high; a fixture's origin is put in from the
     * structure's corner as far as its field runs the other way.
     */
    static final String WIDE = "kindred_gametest:wide", FIELD = "kindred_gametest:field";

    private record Kept(net.minecraft.server.world.ServerWorld world, BlockPos min, BlockPos max, BlockState[] states, Shell shell) { }

    /**
     * How far round a kept box, each way, its fluid shell runs (F-22c111): still water spreads seven blocks on flat
     * ground, so a fluid that ran out past a box's edge, or fell from it and spread where it landed, lies within eight.
     */
    static final int SHELL = 8;
    /**
     * The same round ground laid far off and high up (F-22c232): water runs seven out from its edge, falls to the world's floor and runs seven
     * more. By a probe 5 to 155 cells lay 9 to 12 out once eight had been cleared.
     */
    static final int FAR_SHELL = 16;

    /**
     * The fluid round a kept box as it was when kept (F-22c111): from {@link #SHELL} out each way and from the box's top
     * down to the world's floor, the cells outside the box that held a fluid, and the chunks loaded then (a chunk not
     * loaded is not known, and nothing in it is cleared).
     */
    private record Shell(BlockPos min, BlockPos max, java.util.Set<Long> fluid, java.util.Set<Long> chunks) { }

    /** Every box each test keeps, in the order kept: a test that keeps two (a pad and a floor) gets both back. */
    private static final Map<TestContext, java.util.List<Kept>> KEPT = Collections.synchronizedMap(new IdentityHashMap<>());

    /**
     * The chunks of a kept box held loaded, but not ticked, until it is put back (F-22c75b): a fixture that let go of
     * the chunks it forced as it ended had its chunks unloaded before its ground was put back, and the drops left on it
     * went unseen, then came back as a later test nearby loaded them (a raw chicken by the arena of the crash test,
     * "Nothing dropped"). At this level a chunk's entities are loaded, so the restore finds them, and none of them tick.
     */
    private static final net.minecraft.server.world.ChunkTicketType<net.minecraft.util.math.ChunkPos> HELD =
            net.minecraft.server.world.ChunkTicketType.create("kindred_fixture_ground", java.util.Comparator.comparingLong(net.minecraft.util.math.ChunkPos::toLong));

    private FixtureGround() { }

    private static void held(net.minecraft.server.world.ServerWorld world, BlockPos min, BlockPos max, boolean held) {
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) {
                var chunk = new net.minecraft.util.math.ChunkPos(cx, cz);
                if (held) world.getChunkManager().addTicket(HELD, chunk, 0, chunk);
                else world.getChunkManager().removeTicket(HELD, chunk, 0, chunk);
            }
        }
    }

    /**
     * The chunks from {@code min} to {@code max} kept simulated while the test runs. The test server sets no simulation
     * distance, so a player keeps entities moving only in the chunk it stands in, and the server only the chunk of a
     * test's own structure: a villager by a chunk's edge stopped ticking when the player beside it stepped over into
     * the next (it never let go of a job whose lectern was gone), and a minecart rolling out of the player's chunk
     * stopped dead. A server with a simulation distance of its own keeps them moving. The test server releases what is
     * forced when the batch ends.
     */
    static void simulated(TestContext context, BlockPos min, BlockPos max) {
        var world = context.getWorld();
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) world.setChunkForced(cx, cz, true);
        }
    }

    /**
     * A hostile mob that acts as in a live world, at {@code relative} (F-22c80). {@link TestContext#spawnMob} clears
     * every goal and task of the mob it spawns: a zombie told {@code setTarget(player)} keeps its target and stands where
     * it spawned (0 blows in 300 ticks, 7 blocks off), where one spawned here closes in and strikes (8 blows). A fixture
     * whose mob is to come at the player spawns it here; one that wants it still keeps {@code spawnMob} or turns its AI
     * off. Persistent, so it never despawns mid-test.
     */
    static <E extends net.minecraft.entity.mob.MobEntity> E hostile(TestContext context, net.minecraft.entity.EntityType<E> type,
                                                                     net.minecraft.util.math.Vec3d relative) {
        E mob = context.spawnEntity(type, relative);
        mob.setPersistent();
        return mob;
    }

    /** What lies from {@code min} to {@code max} now, to be put back by {@link #restore}. */
    static void keep(TestContext context, BlockPos min, BlockPos max) {
        keep(context, context.getWorld(), min, max);
    }

    /**
     * What lies from {@code min} to {@code max} in {@code world} now, to be put back by {@link #restore}: the ground a
     * test lays in another dimension than its own, its nether's, as much its own to put back as its overworld field
     * (F-22c75b).
     */
    static void keep(TestContext context, net.minecraft.server.world.ServerWorld world, BlockPos min, BlockPos max) {
        keep(context, world, min, max, true, SHELL);
    }

    /**
     * As {@link #keep}, for a box far off the test grid (F-22c232): the chunks round it loaded before it is kept, and held till it is put back. A test
     * that lets go of the chunks it forced a few ticks before its end had the one past its box unloaded by then, what ran into it passed over: a row of
     * the boat's sea stayed so, and ran on over the next test's ground.
     */
    static void keepFar(TestContext context, BlockPos min, BlockPos max) {
        var world = context.getWorld();
        BlockPos from = min.add(-FAR_SHELL, 0, -FAR_SHELL), to = max.add(FAR_SHELL, 0, FAR_SHELL);
        held(world, from, to, true);
        loaded(world, from, to);
        keep(context, world, min, max, true, FAR_SHELL);
        whenDone(context, () -> held(world, from, to, false)); // After its putting back, hooked before it.
    }

    /** As above; {@code own} false for what an earlier test left standing, put back as well but no ground of this test's own (F-22c185). */
    private static void keep(TestContext context, net.minecraft.server.world.ServerWorld world, BlockPos min, BlockPos max, boolean own, int round) {
        int dx = max.getX() - min.getX() + 1, dy = max.getY() - min.getY() + 1, dz = max.getZ() - min.getZ() + 1;
        var states = new BlockState[dx * dy * dz];
        var at = new BlockPos.Mutable();
        int i = 0;
        for (int x = 0; x < dx; x++) for (int y = 0; y < dy; y++) for (int z = 0; z < dz; z++) {
            states[i++] = world.getBlockState(at.set(min.getX() + x, min.getY() + y, min.getZ() + z));
        }
        // A second box kept by the same test once replaced the first, which was then never put back (F-22c75b).
        var boxes = KEPT.computeIfAbsent(context, c -> Collections.synchronizedList(new java.util.ArrayList<>()));
        var shellNow = shell(world, min, max, round);
        boxes.add(new Kept(world, min.toImmutable(), max.toImmutable(), states, shellNow));
        held(world, min, max, true);
        // Its putting back hooked first, on the test's own end, passed, failed, timed out or retried: a keep the reach
        // refuses below (F-22c151) throws, and the box already kept and its chunks held must still be put back.
        if (boxes.size() == 1) whenDone(context, () -> restore(context));
        if (!own) return;
        if (world == context.getWorld()) FixtureBounds.kept(stateOf(context), min, max);
        else FixtureBounds.kept(stateOf(context), world.getRegistryKey(), min, max);
    }

    /**
     * Every nether portal block within {@code across} each way of {@code at} (any height) in {@code world} kept and taken
     * away, to be put back as the case ends (F-25c6n4a1): a portal the game made where an earlier test came out on raw
     * Nether, which no fixture keeps, lay within the 16 across the game searches round where the next test's crossing
     * comes out, lower than the stand's and so nearer the crossing's own height. That crossing came out by it, 48 blocks
     * under its stand ("Came out in the stand"), whenever a Nether test had crossed unstaged earlier in the same run.
     * Taken away without updates to its neighbours, so the frame stands as it was. Returns how many blocks were taken.
     */
    static int otherPortalsCleared(TestContext context, net.minecraft.server.world.ServerWorld world, BlockPos at, int across) {
        var cells = new java.util.ArrayList<BlockPos>();
        world.getPointOfInterestStorage().getInSquare(t -> t.matchesKey(net.minecraft.world.poi.PointOfInterestTypes.NETHER_PORTAL), at, across,
                net.minecraft.world.poi.PointOfInterestStorage.OccupationStatus.ANY).forEach(poi -> cells.add(poi.getPos().toImmutable()));
        for (BlockPos cell : cells) {
            if (!world.getBlockState(cell).isOf(net.minecraft.block.Blocks.NETHER_PORTAL)) continue;
            // An earlier test's, left standing: its cell is not measured against this test's recorded reach (F-22c185). One in the ground
            // of a test still running is, as before: that would be a neighbour's portal taken from under it.
            boolean leftover = world == context.getWorld() && !FixtureBounds.liveElsewhere(stateOf(context), cell);
            keep(context, world, cell, cell, !leftover, SHELL);
            world.setBlockState(cell, net.minecraft.block.Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
        if (!cells.isEmpty()) KindredMod.LOGGER.info("Fixture took away {} portal block(s) within {} of {} before its crossing (F-25c6n4a1)",
                cells.size(), across, at.toShortString());
        return cells.size();
    }

    /**
     * {@code action} run as the test ends, passed or failed (once a test is done the test server ticks nothing it
     * scheduled, its own clean-up steps included).
     */
    static void whenDone(TestContext context, Runnable action) {
        try {
            var field = TestContext.class.getDeclaredField("test");
            field.setAccessible(true);
            ((net.minecraft.test.GameTestState) field.get(context)).addListener(new net.minecraft.test.TestListener() {
                @Override public void onStarted(net.minecraft.test.GameTestState test) { }
                @Override public void onPassed(net.minecraft.test.GameTestState test, net.minecraft.test.TestRunContext run) { action.run(); }
                @Override public void onFailed(net.minecraft.test.GameTestState test, net.minecraft.test.TestRunContext run) { action.run(); }
                @Override public void onRetry(net.minecraft.test.GameTestState previous, net.minecraft.test.GameTestState next,
                                              net.minecraft.test.TestRunContext run) { action.run(); }
            });
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            KindredMod.LOGGER.warn("A fixture cannot act as its test ends: {}", unavailable.toString());
        }
    }

    /**
     * Waits until no sky is seen from {@code pos}: the light under a roof just laid is worked out on the server's own light thread, a
     * tick or more behind. A goal begun in the tick the roof is laid now and then found the sky still open over it, took itself to be on
     * top, and looked about for animals instead of climbing (2 of 40 counted runs of F-25c6k23's room). Says how long it took.
     */
    static void roofed(TestContext context, BlockPos pos, long laid) {
        context.assertTrue(!context.getWorld().isSkyVisible(pos), "The light under the roof");
        KindredMod.LOGGER.info("Fixture ground: no sky from {} {} tick(s) after its roof was laid", pos.toShortString(), context.getTick() - laid);
    }

    /** The light asked after by {@link #lightSettled}, by test, with the tick it was asked in. */
    private static final java.util.Map<TestContext, Settling> SETTLING = new java.util.WeakHashMap<>();

    private record Settling(java.util.concurrent.CompletableFuture<?> done, long asked) { }

    /**
     * In plain terms: waits until the light in a room just built is as it will stay, so that a player in it doesn't start out seeing sky.
     *
     * <p>Technical: a step of its own between the ground laid and the goal begun (F-22c236). The server works light out on a thread of its own,
     * a tick or more behind the blocks. Asked of that thread's own queue: done once all light changed before now is worked out, under open sky
     * as under a roof. Changes no block and no light itself.
     */
    static void lightSettled(TestContext context, BlockPos pos) {
        var settling = SETTLING.computeIfAbsent(context, test -> {
            var chunk = new net.minecraft.util.math.ChunkPos(pos);
            return new Settling(context.getWorld().getChunkManager().getLightingProvider().enqueue(chunk.x, chunk.z), context.getTick());
        });
        context.assertTrue(settling.done().isDone(), "The light worked out");
        SETTLING.remove(context);
        KindredMod.LOGGER.info("Fixture ground: light at {} settled {} tick(s) after its ground was laid, sky seen from the head {}", pos.toShortString(),
                context.getTick() - settling.asked(), context.getWorld().isSkyVisible(pos.up()));
    }

    /**
     * Every block kept put back, without updates to its neighbours, then everything on the ground but players taken
     * away: animals, mobs, and the items a container put back scattered. What lies in another test's plot is left as
     * it is (F-22c75b): the server places the next batch within the tick that ends this one, before this test's own
     * listeners run, and the tests of a batch run side by side, so a box kept past this test's plot held cells that
     * are now a neighbour's, its barriers, its ground and its animals among them.
     */
    static void restore(TestContext context) {
        var boxes = KEPT.remove(context);
        if (boxes == null) return;
        var self = stateOf(context);
        var plots = FixtureBounds.othersPlots(self);
        // The ground a live neighbour keeps is as much its own as its plot (F-22c75b): left as it is, and counted apart.
        var keptHere = FixtureBounds.othersKept(self);
        int left = 0, spared = 0, leftKept = 0, sparedKept = 0;
        // The last kept first: a box kept after the fixture laid ground over an earlier one holds that ground, and the
        // earlier box what was there before it.
        for (int k = boxes.size() - 1; k >= 0; k--) {
            var kept = boxes.get(k);
            var world = kept.world();
            // In another world than the test's own: no plot of any test's there, only the ground live tests keep there.
            boolean home = world == context.getWorld();
            var others = home ? plots : java.util.List.<Box>of();
            var othersKept = home ? keptHere : FixtureBounds.othersKept(self, world.getRegistryKey());
            var min = kept.min();
            var max = kept.max();
            int dx = max.getX() - min.getX() + 1, dy = max.getY() - min.getY() + 1, dz = max.getZ() - min.getZ() + 1;
            var at = new BlockPos.Mutable();
            int i = 0;
            for (int x = 0; x < dx; x++) for (int y = 0; y < dy; y++) for (int z = 0; z < dz; z++) {
                var state = kept.states()[i++];
                at.set(min.getX() + x, min.getY() + y, min.getZ() + z);
                if (world.getBlockState(at) == state) continue;
                if (within(others, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5)) {
                    left++;
                    continue;
                }
                if (within(othersKept, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5)) {
                    leftKept++;
                    continue;
                }
                world.setBlockState(at, state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS);
            }
            // The fluid that ran out of the box while the test ran, cleared (F-22c111): put back without updates, the box
            // never tells the fluid outside it to drain, and the open-water test's sea, run out past its edge and fallen
            // below it, lay on BuildBattle's walkway in the next batch ("Nobody voted", CI runs 44918551355, 43782657628).
            clearSpilled(context, self, boxes, kept, others, othersKept);
            var box = new Box(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 8, max.getZ() + 1);
            for (Entity entity : world.getEntitiesByClass(Entity.class, box, e -> !(e instanceof PlayerEntity))) {
                if (within(others, entity.getX(), entity.getY(), entity.getZ())) spared++;
                else if (within(othersKept, entity.getX(), entity.getY(), entity.getZ())) sparedKept++;
                else entity.discard();
            }
            held(world, min, max, false);
        }
        if (left > 0 || spared > 0) {
            KindredMod.LOGGER.info("{}: its ground put back but {} blocks and {} entities within another test's plot left as they are",
                    self == null ? "A fixture" : self.getTemplatePath(), left, spared);
        }
        if (leftKept > 0 || sparedKept > 0) {
            KindredMod.LOGGER.info("{}: its ground put back but {} blocks and {} entities within ground a live test keeps left as they are",
                    self == null ? "A fixture" : self.getTemplatePath(), leftKept, sparedKept);
        }
    }

    /**
     * Ground a test lays far off the test grid, where nothing stood, {@code min} to {@code max}: its chunks forced while the test runs, and as it
     * ends all of it made air again, and the fluid that ran out of it with it, as {@link #restore} does for a kept box (F-22c232). Asked before the
     * ground is laid. Each such test cleared its own box by hand, without updates, so water that had run past its edge was never told to drain:
     * 707's pools stood one block outside theirs as the wood trip's case was laid beside it, and lifted its player off its way.
     *
     * @return what is done as the test ends, once only: for a test that asks for it sooner
     */
    static Runnable farGround(TestContext context, BlockPos min, BlockPos max) {
        var world = context.getWorld();
        BlockPos low = min.toImmutable(), high = max.toImmutable();
        BlockPos from = low.add(-FAR_SHELL, 0, -FAR_SHELL), to = high.add(FAR_SHELL, 0, FAR_SHELL);
        forced(world, low, high, true);
        // The chunks round it loaded and held: in one that is not, what stood there is not known and what ran in would not be cleared.
        held(world, from, to, true);
        loaded(world, from, to);
        var ground = new Kept(world, low, high, null, shell(world, low, high, FAR_SHELL));
        boolean[] done = {false};
        Runnable clear = () -> {
            if (done[0]) return;
            done[0] = true;
            for (BlockPos at : BlockPos.iterate(low, high)) {
                if (!world.getBlockState(at).isAir()) world.setBlockState(at, net.minecraft.block.Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
            var self = stateOf(context);
            var boxes = KEPT.get(context);
            clearSpilled(context, self, boxes == null ? java.util.List.of() : java.util.List.copyOf(boxes), ground, FixtureBounds.othersPlots(self), FixtureBounds.othersKept(self));
            held(world, from, to, false);
            forced(world, low, high, false);
        };
        whenDone(context, clear);
        return clear;
    }

    /** A test's own plot as the server placed it: its lowest layer, which some structures lay, and the fluid that stood round it (F-22c204). */
    private record Plot(net.minecraft.server.world.ServerWorld world, BlockPos min, BlockPos max, BlockState[] floor, Shell shell) { }

    private static final Map<net.minecraft.test.GameTestState, Plot> PLOTS = Collections.synchronizedMap(new IdentityHashMap<>());

    /** {@code test}'s structure laid by the server, before its first step. Told each tick; only the first counts. */
    static void plotPlaced(net.minecraft.test.GameTestState test) {
        if (PLOTS.containsKey(test)) return;
        Box box;
        try {
            box = test.getBoundingBox();
        } catch (RuntimeException unplaced) {
            return;
        }
        var world = test.getWorld();
        var min = new BlockPos((int) box.minX, (int) box.minY, (int) box.minZ);
        var max = new BlockPos((int) box.maxX - 1, (int) box.maxY - 1, (int) box.maxZ - 1);
        var floor = new BlockState[(max.getX() - min.getX() + 1) * (max.getZ() - min.getZ() + 1)];
        int i = 0;
        var at = new BlockPos.Mutable();
        for (int x = min.getX(); x <= max.getX(); x++) for (int z = min.getZ(); z <= max.getZ(); z++) floor[i++] = world.getBlockState(at.set(x, min.getY(), z));
        var round = shell(world, min, max, SHELL);
        // The structure's own fluid has run out below it by now: that didn't stand there before it (F-22c240).
        if (java.util.Arrays.stream(floor).anyMatch(state -> !state.getFluidState().isEmpty())) round.fluid().clear();
        PLOTS.put(test, new Plot(world, min, max, floor, round));
    }

    /**
     * As a test ends that keeps no ground of its own (F-22c204): all it left in its plot made air, its lowest layer as the server laid it, and the fluid that
     * ran out of the plot cleared, without updates to neighbours. The test server never clears a plot once its test is done, so what one left standing
     * stood beside a later one: the gap jump's trees had the cast fixture's player climb after logs (#1015). A test that keeps its ground
     * ({@code keeps}) puts it back itself.
     */
    static void plotEnded(net.minecraft.test.GameTestState test, boolean keeps) {
        var plot = PLOTS.remove(test);
        if (plot == null || keeps) return;
        var world = plot.world();
        BlockPos min = plot.min(), max = plot.max();
        int taken = 0, laid = 0, i = 0;
        var kinds = new java.util.TreeMap<String, Integer>();
        var at = new BlockPos.Mutable();
        var air = net.minecraft.block.Blocks.AIR.getDefaultState();
        for (int x = min.getX(); x <= max.getX(); x++) for (int z = min.getZ(); z <= max.getZ(); z++) {
            var chunk = world.getChunk(x >> 4, z >> 4);
            for (int y = min.getY(); y <= max.getY(); y++) {
                var section = chunk.getSection(world.getSectionIndex(y));
                boolean floor = y == min.getY(); // The lowest layer: air, but where its structure lays one.
                if (!floor && section.isEmpty()) {
                    y |= 15;
                    continue;
                }
                var is = section.getBlockState(x & 15, y & 15, z & 15);
                var was = floor ? plot.floor()[i++] : air;
                if (!was.getFluidState().isEmpty()) was = air; // A structure's own water runs on once the test is gone (F-22c240).
                if (is == was || !floor && is.isAir()) continue;
                at.set(x, y, z);
                world.removeBlockEntity(at); // First, or what a chest holds is scattered as it goes.
                world.setBlockState(at, was, Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS);
                if (floor) laid++;
                else {
                    taken++;
                    kinds.merge(net.minecraft.registry.Registries.BLOCK.getId(is.getBlock()).getPath(), 1, Integer::sum);
                }
            }
        }
        clearSpilled(null, test, java.util.List.of(), new Kept(world, min, max, null, plot.shell()), FixtureBounds.othersPlots(test), FixtureBounds.othersKept(test));
        if (taken + laid > 0) {
            KindredMod.LOGGER.info("Fixture plot cleared (F-22c204): {}: {} block(s) over its lowest layer, {} in it; {}", test.getTemplatePath(), taken, laid,
                    kinds.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(6).map(e -> e.getKey() + " " + e.getValue())
                            .collect(java.util.stream.Collectors.joining(", ")));
        }
    }

    private static void loaded(net.minecraft.server.world.ServerWorld world, BlockPos min, BlockPos max) {
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) world.getChunk(cx, cz);
    }

    private static void forced(net.minecraft.server.world.ServerWorld world, BlockPos min, BlockPos max, boolean forced) {
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) world.setChunkForced(cx, cz, forced);
    }

    /** The shell round a box kept from {@code min} to {@code max}: its fluid cells now, outside the box. */
    private static Shell shell(net.minecraft.server.world.ServerWorld world, BlockPos min, BlockPos max, int out) {
        var smin = new BlockPos(min.getX() - out, world.getBottomY(), min.getZ() - out);
        var smax = new BlockPos(max.getX() + out, max.getY(), max.getZ() + out);
        var fluid = new java.util.HashSet<Long>();
        var chunks = new java.util.HashSet<Long>();
        fluidIn(world, smin, smax, min, max, null, chunks, fluid::add);
        return new Shell(smin, smax, fluid, chunks);
    }

    /**
     * Every cell from {@code smin} to {@code smax}, but those from {@code min} to {@code max}, holding a fluid, given to
     * {@code out}; in loaded chunks only (those in {@code known}, when given; each loaded one added to {@code loaded},
     * when given). A section with no fluid in its palette is passed over without reading its cells.
     */
    private static void fluidIn(net.minecraft.server.world.ServerWorld world, BlockPos smin, BlockPos smax, BlockPos min, BlockPos max,
                                java.util.Set<Long> known, java.util.Set<Long> loaded, java.util.function.LongConsumer out) {
        var manager = world.getChunkManager();
        for (int cx = smin.getX() >> 4; cx <= smax.getX() >> 4; cx++) for (int cz = smin.getZ() >> 4; cz <= smax.getZ() >> 4; cz++) {
            long key = net.minecraft.util.math.ChunkPos.toLong(cx, cz);
            if (known != null && !known.contains(key)) continue;
            if (!manager.isChunkLoaded(cx, cz)) continue;
            var chunk = manager.getWorldChunk(cx, cz);
            if (chunk == null) continue;
            if (loaded != null) loaded.add(key);
            for (int sy = smin.getY() >> 4; sy <= smax.getY() >> 4; sy++) {
                int index = world.sectionCoordToIndex(sy);
                if (index < 0 || index >= chunk.getSectionArray().length) continue;
                var section = chunk.getSection(index);
                if (section.isEmpty() || !section.hasAny(state -> !state.getFluidState().isEmpty())) continue;
                int x0 = Math.max(smin.getX(), cx << 4), x1 = Math.min(smax.getX(), (cx << 4) + 15);
                int z0 = Math.max(smin.getZ(), cz << 4), z1 = Math.min(smax.getZ(), (cz << 4) + 15);
                int y0 = Math.max(smin.getY(), sy << 4), y1 = Math.min(smax.getY(), (sy << 4) + 15);
                for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) {
                    if (x >= min.getX() && x <= max.getX() && y >= min.getY() && y <= max.getY() && z >= min.getZ() && z <= max.getZ()) continue;
                    if (section.getFluidState(x & 15, y & 15, z & 15).isEmpty()) continue;
                    out.accept(BlockPos.asLong(x, y, z));
                }
            }
        }
    }

    /**
     * The fluid in {@code kept}'s shell that was not there when it was kept, cleared without updates, but in another
     * test's plot, in ground a live test keeps, or in another box this test keeps (put back already). Logged, so a
     * fixture that lets its fluid out is named in every run it does; its test's pass or failure is not touched.
     */
    private static void clearSpilled(TestContext context, net.minecraft.test.GameTestState self, java.util.List<Kept> boxes, Kept kept,
                                     java.util.List<Box> others, java.util.List<Box> othersKept) {
        var shell = kept.shell();
        if (shell == null) return;
        var world = kept.world();
        long start = System.nanoTime();
        var spilled = new java.util.ArrayList<Long>();
        fluidIn(world, shell.min(), shell.max(), kept.min(), kept.max(), shell.chunks(), null, pos -> {
            if (!shell.fluid().contains(pos)) spilled.add(pos);
        });
        int cleared = 0;
        BlockPos first = null;
        var at = new BlockPos.Mutable();
        for (long pos : spilled) {
            at.set(pos);
            double x = at.getX() + 0.5, y = at.getY() + 0.5, z = at.getZ() + 0.5;
            if (within(others, x, y, z) || within(othersKept, x, y, z)) continue;
            boolean ours = false;
            for (var box : boxes) {
                if (box != kept && box.world() == world && at.getX() >= box.min().getX() && at.getX() <= box.max().getX()
                        && at.getY() >= box.min().getY() && at.getY() <= box.max().getY() && at.getZ() >= box.min().getZ() && at.getZ() <= box.max().getZ()) {
                    ours = true;
                    break;
                }
            }
            if (ours) continue;
            var state = world.getBlockState(at);
            BlockState dry = state.contains(net.minecraft.state.property.Properties.WATERLOGGED)
                    ? state.with(net.minecraft.state.property.Properties.WATERLOGGED, false)
                    : net.minecraft.block.Blocks.AIR.getDefaultState();
            world.setBlockState(at, dry, Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS);
            if (first == null) first = at.toImmutable();
            cleared++;
        }
        if (cleared > 0) {
            KindredMod.LOGGER.info("{}: {} fluid cells outside its kept ground cleared, the first at {} (its box {} to {}; {} ms)",
                    self == null ? "A fixture" : self.getTemplatePath(), cleared, first.toShortString(), kept.min().toShortString(),
                    kept.max().toShortString(), (System.nanoTime() - start) / 1_000_000);
        }
    }

    private static boolean within(java.util.List<Box> plots, double x, double y, double z) {
        for (var plot : plots) if (plot.contains(x, y, z)) return true;
        return false;
    }

    /** {@code context}'s test failed now, with {@code why}: an assertion in a timed step is only tried again, tick after tick, to the test's limit (F-22c238). */
    static void failNow(TestContext context, String why) {
        var failure = new net.minecraft.test.GameTestException(why);
        var test = stateOf(context);
        if (test != null) test.fail(failure);
        throw failure;
    }

    private static net.minecraft.test.GameTestState stateOf(TestContext context) {
        try {
            var field = TestContext.class.getDeclaredField("test");
            field.setAccessible(true);
            return (net.minecraft.test.GameTestState) field.get(context);
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            return null;
        }
    }
}
