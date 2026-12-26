package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In plain terms (F-22c201): a builder whose next two blocks can each be placed only from the far end of a row it walks,
 * asked for its next step while it walks, as its routine asks, still places them; it never walks to and fro between the
 * two ends placing neither. In CI (#1001's run 51918025142, shard 4, main 69a580f0) the life-first cabin stopped at 36 of
 * 222: 1,396 walks between (1, 0, 7) and (4, 0, 7) from the cabin's origin, each to place the other floor plank, and no
 * placement tried to the end of its ticks.
 *
 * Technical: STAGED as the CI's cabin stood at 36 of 222, from its log: the oak cabin's blueprint (all 222 blocks); its 36
 * placed floor blocks laid (columns x = 0, 1, 5, 6; (2..4, 0..1); (4, 0, 5), (4, 0, 6)); stone ground under it to z = 7
 * and none from z = 8 on, more than three down (the field's edge, where the CI cow ran off). Its build's own state as the
 * log leaves it, put by reflection after the build starts: (2, 0, 6) and (3, 0, 6) given up (three refusals each with a
 * cow in them), and the spots (2, 0, 7) and (3, 0, 7) shunned (refused from there with the cow in A and B). The planner
 * then places A = (3, 0, 5) only from (1, 0, 7) and B = (2, 0, 5) only from (4, 0, 7), the nearer of the two to its feet
 * changing at the row's middle (core's {@code ToAndFroLayoutTest}). The player starts at (1, 0, 7) with the cabin's bill.
 * Every {@link #ASK} ticks while it moves, the fixture asks the build for its next step, by reflection, as the routine's
 * slices do in play (the runtime's own asks are too few to rely on in a fixture). Counted from the log: placements, and
 * the longest run of walks to place with no placement tried between them. Passes when A and B are placed within
 * {@link #BY} ticks and that run never passes {@link #TO_AND_FRO}. Logs "BuildMidWalk: PASS/FAIL; ..." once, at the
 * judging, and asserts it.
 */
public final class NativeBuildAskedMidWalkGameTests implements FabricGameTest {
    /** Ticks between the fixture's asks while it walks. */
    static final int ASK = 3;
    /** Walks to place in a row with no placement tried between them, the most allowed: a to-and-fro is many more. */
    static final int TO_AND_FRO = 6;
    /** The tick by which A and B must stand. */
    static final int BY = 2400;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "buildAskedMidWalk", tickLimit = 3000)
    public void twoBlocksPlacedFromOppositeSidesArePlacedNotWalkedBetweenWhenAskedMidWalk(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2900);
        String name = "Midwalker";
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = {0}, asks = {0};
        boolean[] said = {false}, verdict = {false};
        AtomicInteger walks = new AtomicInteger(), longest = new AtomicInteger(), placed = new AtomicInteger(), tried = new AtomicInteger(),
                walking = new AtomicInteger();
        List<String> loop = new ArrayList<>();
        var appender = new AbstractAppender("buildMidWalk", null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!line.startsWith(name + " native_")) return;
                if (line.startsWith(name + " native_goto") && line.contains(" to place ")) {
                    int now = walks.incrementAndGet();
                    longest.accumulateAndGet(now, Math::max);
                    if (now > TO_AND_FRO && loop.size() < 4) loop.add(line);
                } else if (line.startsWith(name + " native_place")) {
                    walks.set(0);
                    tried.incrementAndGet();
                    if (line.contains("COMPLETED")) placed.incrementAndGet();
                }
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> {
            root.removeAppender(appender.getName());
            logContext.updateLoggers();
            appender.stop();
        });
        var cabin = dev.kindred.core.construction.Houses.of(dev.kindred.core.construction.Houses.Stage.CABIN, "oak", "cobblestone");
        var laid = new java.util.HashSet<dev.kindred.core.construction.Pos>();
        for (int z = 0; z <= 6; z++) for (int x : new int[] {0, 1, 5, 6}) laid.add(new dev.kindred.core.construction.Pos(x, 0, z));
        for (int x = 2; x <= 4; x++) for (int z = 0; z <= 1; z++) laid.add(new dev.kindred.core.construction.Pos(x, 0, z));
        laid.add(new dev.kindred.core.construction.Pos(4, 0, 5));
        laid.add(new dev.kindred.core.construction.Pos(4, 0, 6));
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    origin[0] = o.add(4, 2, 4);
                    FixtureGround.keep(context, o.add(-8, -3, -8), o.add(24, 16, 24));
                    // Stone ground to the cabin's z = 7; from z = 8 on, none, more than three down.
                    for (int x = -8; x <= 24; x++) for (int z = -8; z <= 24; z++) {
                        boolean ground = z <= 4 + 7;
                        for (int y = -3; y <= 1; y++) world.setBlockState(o.add(x, y, z), ground && y == 1 ? Blocks.STONE.getDefaultState()
                                : ground ? world.getBlockState(o.add(x, y, z)) : Blocks.AIR.getDefaultState());
                        for (int y = 2; y <= 16; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    // STAGED: the 36 floor blocks the CI cabin had at 36 of 222.
                    for (var block : cabin.blocks()) {
                        if (!laid.contains(block.at())) continue;
                        try {
                            world.setBlockState(BuildRunner.blockPos(block.at().add(BuildRunner.pos(origin[0]))),
                                    net.minecraft.command.argument.BlockArgumentParser.block(net.minecraft.registry.Registries.BLOCK.getReadOnlyWrapper(),
                                            block.spec().toString(), false).blockState());
                        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                            throw new IllegalStateException(block.spec().toString(), e);
                        }
                    }
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    ItemStack[] bill = {
                            new ItemStack(Items.OAK_PLANKS, 64), new ItemStack(Items.OAK_PLANKS, 34), new ItemStack(Items.COBBLESTONE, 54),
                            new ItemStack(Items.OAK_LOG, 12), new ItemStack(Items.OAK_STAIRS, 42), new ItemStack(Items.OAK_SLAB, 7),
                            new ItemStack(Items.OAK_DOOR, 1), new ItemStack(Items.RED_BED, 1), new ItemStack(Items.CRAFTING_TABLE, 1),
                            new ItemStack(Items.FURNACE, 1), new ItemStack(Items.CHEST, 2), new ItemStack(Items.TORCH, 1),
                            new ItemStack(Items.DIRT, 64), new ItemStack(Items.BREAD, 8)};
                    for (int slot = 0; slot < bill.length; slot++) inventory.setStack(slot, bill[slot]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(origin[0].getX() + 1.5, origin[0].getY(), origin[0].getZ() + 7.5, 0, 0);
                    context.assertTrue(f.runtime.startBuild(f.source, f.id, cabin, origin[0], 0) == 1, "Build started");
                    // STAGED: its build's state as the CI log leaves it: two cells given up, two spots shunned.
                    var o0 = BuildRunner.pos(origin[0]);
                    buildSet(f, "givenUp").add(new dev.kindred.core.construction.Pos(2, 0, 6).add(o0));
                    buildSet(f, "givenUp").add(new dev.kindred.core.construction.Pos(3, 0, 6).add(o0));
                    buildSet(f, "shunned").add(new dev.kindred.core.construction.Pos(2, 0, 7).add(o0));
                    buildSet(f, "shunned").add(new dev.kindred.core.construction.Pos(3, 0, 7).add(o0));
                })
                .createAndAdd(() -> {
                    ticks[0]++;
                    // Asked for its next step while it walks, as the routine's slices ask.
                    if (ticks[0] % ASK == 0 && f.player().getVelocity().horizontalLengthSquared() > 1.0e-4) {
                        askNext(f);
                        asks[0]++;
                    }
                    var world = context.getWorld();
                    boolean a = !world.getBlockState(origin[0].add(3, 0, 5)).isAir();
                    boolean b = !world.getBlockState(origin[0].add(2, 0, 5)).isAir();
                    boolean over = ticks[0] >= BY;
                    if ((a && b || over || longest.get() > 3 * TO_AND_FRO) && !said[0]) {
                        said[0] = true;
                        verdict[0] = a && b && longest.get() <= TO_AND_FRO;
                        KindredMod.LOGGER.info("BuildMidWalk: {}; A {}, B {} at tick {}, placements {} of {} tried, asks in a walk {}, longest run of walks to place with none tried {}{}",
                                verdict[0] ? "PASS" : "FAIL", a ? "placed" : "open", b ? "placed" : "open", ticks[0], placed.get(), tried.get(), asks[0],
                                longest.get(), loop.isEmpty() ? "" : "; the walks " + loop);
                    }
                    context.assertTrue(said[0], "Building at tick " + ticks[0]);
                    context.assertTrue(verdict[0], "BuildMidWalk: A " + a + ", B " + b + ", longest run of walks with no placement " + longest.get() + "; " + loop);
                })
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** One of the running build's own sets, by reflection (the runtime keeping no hook for it). */
    @SuppressWarnings("unchecked")
    private static java.util.Set<dev.kindred.core.construction.Pos> buildSet(NativePaidSkillsGameTests.Fixture f, String name) {
        try {
            var entries = PlayerRuntime.class.getDeclaredField("entries");
            entries.setAccessible(true);
            Object entry = ((java.util.Map<?, ?>) entries.get(f.runtime)).get(f.id);
            var buildField = entry.getClass().getDeclaredField("build");
            buildField.setAccessible(true);
            var set = BuildRunner.class.getDeclaredField(name);
            set.setAccessible(true);
            return (java.util.Set<dev.kindred.core.construction.Pos>) set.get(buildField.get(entry));
        } catch (ReflectiveOperationException failed) {
            throw new IllegalStateException("The build's " + name + " could not be read", failed);
        }
    }

    /** The build asked for its next step, as {@code buildCandidates} asks it: by reflection, the runtime keeping no hook. */
    private static void askNext(NativePaidSkillsGameTests.Fixture f) {
        try {
            var entries = PlayerRuntime.class.getDeclaredField("entries");
            entries.setAccessible(true);
            Object entry = ((java.util.Map<?, ?>) entries.get(f.runtime)).get(f.id);
            var buildField = entry.getClass().getDeclaredField("build");
            buildField.setAccessible(true);
            var bodyField = entry.getClass().getDeclaredField("nativeBody");
            bodyField.setAccessible(true);
            var build = (BuildRunner) buildField.get(entry);
            var body = (NativePlayerBody) bodyField.get(entry);
            if (build != null && body != null) build.next(body);
        } catch (ReflectiveOperationException failed) {
            throw new IllegalStateException("The build could not be asked for its next step", failed);
        }
    }
}
