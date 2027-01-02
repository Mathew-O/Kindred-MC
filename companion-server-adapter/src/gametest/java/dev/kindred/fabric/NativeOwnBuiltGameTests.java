package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.construction.BlockSpec;
import dev.kindred.core.construction.Blueprint;
import dev.kindred.core.construction.Generators;
import dev.kindred.core.construction.Pos;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * In plain terms: a player does not dig up what it built itself; it still digs what others built, clears its own for a
 * new build of its own, and gets out if it is shut in.
 *
 * Technical: F-22c250a1. Each case asks the player to break a block (as its own steps do) or gives it a goal, on a field
 * of stone laid by the fixture; everything given is the fixture's.
 */
public final class NativeOwnBuiltGameTests implements FabricGameTest {
    /** Ticks a break asked for is given to happen. */
    private static final int BREAKS = 80;

    private static final class Scene {
        final TestContext context;
        final NativePaidSkillsGameTests.Fixture f;
        BlockPos o;
        final List<Runnable> checks = new ArrayList<>();
        net.minecraft.test.TimedTaskRunner steps;
        private long from = -1;

        Scene(TestContext context, String name) {
            this.context = context;
            f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 8800);
            steps = context.createTimedTaskRunner()
                    .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                    .createAndAdd(() -> f.runtime.createNative(f.source, name))
                    .createAndAdd(() -> f.established(context))
                    .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                    .createAndAdd(() -> {
                        var world = context.getWorld();
                        world.setTimeOfDay(1000);
                        o = context.getAbsolutePos(new BlockPos(8, 0, 8));
                        FixtureGround.keep(context, o.add(-8, -3, -8), o.add(24, 12, 24));
                        for (int x = -8; x <= 24; x++) for (int z = -8; z <= 24; z++) {
                            for (int y = -3; y < 0; y++) world.setBlockState(o.add(x, y, z), Blocks.STONE.getDefaultState());
                            for (int y = 0; y <= 12; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                        }
                        var player = f.player();
                        player.getInventory().clear();
                        player.setHealth(20);
                        player.getHungerManager().setFoodLevel(20);
                        stand(0, 0);
                        f.runtime.nativeLifecycle(f.source, "resume", f.id);
                        f.runtime.holdAutonomyForTest(f.id, 100);
                    });
        }

        void stand(int x, int z) { f.player().refreshPositionAndAngles(o.getX() + x + 0.5, o.getY(), o.getZ() + z + 0.5, 0, 0); }

        void give(int slot, ItemStack stack) { f.player().getInventory().setStack(slot, stack); }

        Scene then(Runnable step) {
            steps = steps.createAndAdd(step);
            return this;
        }

        /** Waits {@code ticks} after the step before. */
        Scene pause(int ticks) {
            return then(() -> {
                if (from < 0) from = context.getTick();
                context.assertTrue(context.getTick() - from >= ticks, "Waiting");
                from = -1;
            });
        }

        /** Asks it to break {@code at} from where it stands, then sees whether it did. */
        Scene ask(java.util.function.Supplier<BlockPos> at, boolean breaks, String what) {
            then(() -> {
                f.runtime.holdAutonomyForTest(f.id, 100);
                BlockPos p = at.get();
                f.runtime.nativeTaskForFixtures(f.source, f.id, "native_break", Map.of("x", String.valueOf(p.getX()),
                        "y", String.valueOf(p.getY()), "z", String.valueOf(p.getZ()), "collect", "false"));
            });
            pause(BREAKS);
            return then(() -> context.assertTrue(context.getWorld().getBlockState(at.get()).isAir() == breaks,
                    what + (breaks ? " was not broken" : " was broken") + ": " + context.getWorld().getBlockState(at.get())));
        }

        void end() {
            steps.createAndAdd(() -> f.runtime.stop())
                    .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                    .completeIfSuccessful();
        }

        void set(Blueprint plan, BlockPos at) {
            for (var b : plan.placed(BuildRunner.pos(at), 0)) {
                var id = net.minecraft.util.Identifier.of(b.spec().block());
                context.getWorld().setBlockState(BuildRunner.blockPos(b.at()), net.minecraft.registry.Registries.BLOCK.get(id).getDefaultState());
            }
        }
    }

    private static Blueprint plan(String name, String block, int[]... cells) {
        var blocks = new ArrayList<Blueprint.Block>();
        for (int[] c : cells) blocks.add(new Blueprint.Block(new Pos(c[0], c[1], c[2]), BlockSpec.parse(block)));
        return new Blueprint(name, "F-22c250a1 fixture", "Kindred", "CC0-1.0", blocks);
    }

    /** A cell one wide and two high with walls on its four sides and a roof, its north-west post at the plan's origin. */
    private static Blueprint shell() {
        return plan("shell", "minecraft:cobblestone", new int[] {1, 0, 0}, new int[] {1, 1, 0}, new int[] {0, 0, 1},
                new int[] {0, 1, 1}, new int[] {2, 0, 1}, new int[] {2, 1, 1}, new int[] {1, 0, 2}, new int[] {1, 1, 2},
                new int[] {1, 2, 1});
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "ownBuilt", tickLimit = 2000)
    public void itsOwnPenAndPlotAreNotDugButAnyoneElsesFenceIs(TestContext context) {
        var s = new Scene(context, "BuiltPen");
        s.then(() -> {
            var world = context.getWorld();
            String here = world.getRegistryKey().getValue().toString();
            BlockPos pen = s.o.add(3, 0, 3), plot = s.o.add(-4, -1, 3);
            s.set(Generators.pen(7, 7, "oak"), pen);
            for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) world.setBlockState(plot.add(x, 0, z), Blocks.FARMLAND.getDefaultState());
            context.assertTrue(s.f.runtime.stagePenForTest(s.f.id, new PlayerMemoryStore.Pen(here, pen.getX(), pen.getY(), pen.getZ(), "CHICKEN", true))
                    && s.f.runtime.stagePlotForTest(s.f.id, new PlayerMemoryStore.Plot(here, plot.getX(), plot.getY(), plot.getZ())), "Staged");
            world.setBlockState(s.o.add(0, 0, -3), Blocks.OAK_FENCE.getDefaultState());
            world.setBlockState(s.o.add(3, 0, 5), Blocks.COBBLESTONE.getDefaultState());
            s.stand(2, 4);
        }).ask(() -> s.o.add(3, 0, 4), false, "A fence of its own pen")
                .ask(() -> s.o.add(3, 0, 5), true, "Another block where its pen's fence was")
                .then(() -> s.stand(-4, 2))
                .ask(() -> s.o.add(-4, -1, 3), false, "The soil of its own plot")
                .then(() -> s.stand(0, -2))
                .ask(() -> s.o.add(0, 0, -3), true, "A fence that is not of its pen")
                .end();
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "ownBuilt", tickLimit = 2000)
    public void itsOwnHouseIsNotDug(TestContext context) {
        var s = new Scene(context, "BuiltHouse");
        var wall = new BlockPos[1];
        s.then(() -> {
            String here = context.getWorld().getRegistryKey().getValue().toString();
            BlockPos at = s.o.add(4, 0, 4);
            var plan = dev.kindred.core.construction.Houses.of(dev.kindred.core.construction.Houses.Stage.CABIN,
                    dev.kindred.core.construction.BuildStyle.CLASSIC);
            s.set(plan, at);
            context.assertTrue(s.f.runtime.stageBaseForTest(s.f.id, new PlayerMemoryStore.Base("cabin", here, at.getX(), at.getY(), at.getZ(), true)), "Staged");
            var west = plan.placed(BuildRunner.pos(at), 0).stream().filter(b -> b.at().y() == at.getY() + 1)
                    .min(java.util.Comparator.<Blueprint.Block>comparingInt(b -> b.at().x()).thenComparingInt(b -> b.at().z())).orElseThrow();
            wall[0] = BuildRunner.blockPos(west.at());
            s.stand(wall[0].getX() - s.o.getX() - 1, wall[0].getZ() - s.o.getZ());
        }).pause(2).ask(() -> wall[0], false, "A wall of its own house").end();
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "ownBuilt", tickLimit = 3000)
    public void itsBuilderClearsAnEarlierBuildOfItsOwn(TestContext context) {
        var s = new Scene(context, "BuiltOver");
        s.then(() -> {
            s.give(0, new ItemStack(Items.DIRT, 2));
            context.assertTrue(s.f.runtime.startBuild(s.f.source, s.f.id, plan("first", "minecraft:dirt", new int[] {0, 0, 0}), s.o.add(2, 0, 0), 0) == 1, "First");
        }).then(() -> context.assertTrue(s.f.runtime.buildStatus(s.f.id).isEmpty() && context.getWorld().getBlockState(s.o.add(2, 0, 0)).isOf(Blocks.DIRT), "First built"))
                .then(() -> {
                    s.give(1, new ItemStack(Items.COBBLESTONE, 2));
                    context.assertTrue(s.f.runtime.startBuild(s.f.source, s.f.id, plan("second", "minecraft:cobblestone", new int[] {0, 0, 0}), s.o.add(2, 0, 0), 0) == 1, "Second");
                }).then(() -> context.assertTrue(context.getWorld().getBlockState(s.o.add(2, 0, 0)).isOf(Blocks.COBBLESTONE),
                        "Built over: " + s.f.runtime.buildStatus(s.f.id))).end();
    }

    /** The red seen in unstaged play: the build just finished, and its goal's next want is a block of it. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ownBuilt", tickLimit = 3000)
    public void whatItJustBuiltItsGoalDoesNotDig(TestContext context) {
        var s = new Scene(context, "BuiltLogs");
        s.then(() -> {
            s.give(0, new ItemStack(Items.OAK_LOG, 2));
            context.assertTrue(s.f.runtime.startBuild(s.f.source, s.f.id, plan("posts", "minecraft:oak_log[axis=y]", new int[] {0, 0, 0}, new int[] {2, 0, 0}),
                    s.o.add(3, 0, 0), 0) == 1, "Build");
        }).then(() -> context.assertTrue(s.f.runtime.buildStatus(s.f.id).isEmpty() && context.getWorld().getBlockState(s.o.add(5, 0, 0)).isOf(Blocks.OAK_LOG), "Built"))
                .then(() -> {
                    s.give(3, new ItemStack(Items.BREAD, 8));
                    s.f.runtime.holdAutonomyForTest(s.f.id, 0);
                    context.assertTrue(s.f.runtime.startGoal(s.f.source, s.f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal");
                }).pause(600)
                .then(() -> context.assertTrue(context.getWorld().getBlockState(s.o.add(3, 0, 0)).isOf(Blocks.OAK_LOG)
                        && context.getWorld().getBlockState(s.o.add(5, 0, 0)).isOf(Blocks.OAK_LOG), "Its own posts were felled")).end();
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "ownBuilt", tickLimit = 2000)
    public void shutInItsOwnBuildItBreaksOneWayOutAndNoMore(TestContext context) {
        var s = new Scene(context, "BuiltShut");
        s.then(() -> {
            BlockPos at = s.o.add(3, 0, 3);
            s.give(0, new ItemStack(Items.IRON_PICKAXE));
            context.assertTrue(s.f.runtime.startBuild(s.f.source, s.f.id, shell(), at, 0) == 1, "Build");
            s.set(shell(), at);
            s.f.runtime.startBuild(s.f.source, s.f.id, null, at, 0);
            s.stand(4, 4);
        }).pause(2)
                .ask(() -> s.o.add(5, 1, 4), true, "The head block of a way out, shut in")
                .ask(() -> s.o.add(5, 0, 4), true, "The foot block under it")
                .ask(() -> s.o.add(4, 1, 3), false, "A wall once the way out is open")
                .end();
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "ownBuilt", tickLimit = 2000)
    public void notShutInItsWallsAreKept(TestContext context) {
        var s = new Scene(context, "BuiltDoor");
        s.then(() -> {
            BlockPos at = s.o.add(3, 0, 3);
            s.give(0, new ItemStack(Items.IRON_PICKAXE));
            context.assertTrue(s.f.runtime.startBuild(s.f.source, s.f.id, shell(), at, 0) == 1, "Build");
            s.set(shell(), at);
            context.getWorld().setBlockState(s.o.add(5, 0, 4), Blocks.AIR.getDefaultState());
            context.getWorld().setBlockState(s.o.add(5, 1, 4), Blocks.AIR.getDefaultState());
            s.f.runtime.startBuild(s.f.source, s.f.id, null, at, 0);
            s.stand(4, 4);
        }).pause(2).ask(() -> s.o.add(4, 1, 3), false, "A wall with a doorway open").end();
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "ownBuilt", tickLimit = 4000)
    public void whatItBuiltIsStillKeptAfterARestart(TestContext context) {
        var s = new Scene(context, "BuiltKept");
        var hut = Generators.hut(5, 5, 3);
        var wall = new BlockPos[1];
        s.then(() -> {
            BlockPos at = s.o.add(4, 0, 4);
            context.assertTrue(s.f.runtime.startBuild(s.f.source, s.f.id, hut, at, 0, "hut-5x5x3") == 1, "Build");
            s.set(hut, at);
            s.f.runtime.startBuild(s.f.source, s.f.id, null, at, 0);
            var west = hut.placed(BuildRunner.pos(at), 0).stream().filter(b -> b.at().y() == at.getY() + 1)
                    .min(java.util.Comparator.<Blueprint.Block>comparingInt(b -> b.at().x()).thenComparingInt(b -> b.at().z())).orElseThrow();
            wall[0] = BuildRunner.blockPos(west.at());
        }).pause(20)
                .then(() -> s.f.runtime.stop())
                .then(() -> context.assertTrue(s.f.runtime.shutdownComplete(), "Stopped"))
                .then(() -> { s.f.runtime = new PlayerRuntime(context.getWorld().getServer(), s.f.directory); s.f.runtime.start(); })
                .then(() -> context.assertTrue(s.f.runtime.isReady(), "Reopened"))
                .then(() -> s.f.runtime.nativeLifecycle(s.f.source, "connect", s.f.id))
                .then(() -> context.assertTrue(s.f.runtime.nativeStatuses(Actor.console()).getFirst().connected(), "Back"))
                .pause(40)
                .then(() -> {
                    s.f.runtime.nativeLifecycle(s.f.source, "resume", s.f.id);
                    s.stand(wall[0].getX() - s.o.getX() - 1, wall[0].getZ() - s.o.getZ());
                }).pause(2).ask(() -> wall[0], false, "A wall of the hut built before the restart")
                .then(() -> {
                    // Every cell of it gone: the next thing it makes drops it from the file.
                    for (var b : hut.placed(BuildRunner.pos(s.o.add(4, 0, 4)), 0)) {
                        context.getWorld().setBlockState(BuildRunner.blockPos(b.at()), Blocks.AIR.getDefaultState());
                    }
                    context.assertTrue(s.f.runtime.startBuild(s.f.source, s.f.id, hut, s.o.add(14, 0, 14), 0, "hut-5x5x3") == 1, "Another");
                    s.f.runtime.startBuild(s.f.source, s.f.id, null, s.o, 0);
                }).pause(20)
                .then(() -> {
                    try {
                        var made = Files.walk(s.f.directory).filter(p -> p.toString().endsWith(".finished.json")).findFirst().orElseThrow();
                        String text = Files.readString(made);
                        context.assertTrue(text.split("\"plan\"", -1).length == 2 && text.contains(String.valueOf(s.o.getX() + 14)),
                                "One entry, the new one: " + text);
                    } catch (java.io.IOException unreadable) {
                        context.throwGameTestException(unreadable.toString());
                    }
                }).end();
    }
}
