package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: afloat in its own shaft, one block wide, its tunnels' floor two blocks over the water, a player gets out by a block of its
 * own under a wall it can dig; and where every wall has water behind it, it spends nothing and waits.
 *
 * Technical: F-25c4gq, STAGED after 707 Sol in e40c15: solid stone, a flooded cave, a shaft one wide over it, a tunnel to the north and one
 * to the south, both two over the water's top cell. The wall under the north tunnel has the cave's water behind it. Cases and bars are in its evidence.
 */
public final class NativeOneWideShaftGameTests implements FabricGameTest {
    private static final int WITHIN = 1200;

    private enum Scene { ONE_WIDE, LAID_WRONG, ALL_BY_WATER, BARE, BY_HAND, SUNK }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "shaftOneWide", tickLimit = WITHIN + 400)
    public void inAShaftOneWideItGetsOutByAWallItCanDig(TestContext context) { run(context, "Shafter", Scene.ONE_WIDE); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "shaftLaidWrong", tickLimit = WITHIN + 400)
    public void withABlockAlreadyUnderTheWrongWallItGetsOutByAnother(TestContext context) { run(context, "Layer", Scene.LAID_WRONG); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "shaftAllByWater", tickLimit = WITHIN + 400)
    public void withWaterBehindEveryWallItSpendsNothingAndWaits(TestContext context) { run(context, "Walled", Scene.ALL_BY_WATER); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "shaftBare", tickLimit = WITHIN + 400)
    public void withNothingToPutDownItWaits(TestContext context) { run(context, "Bareshaft", Scene.BARE); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "shaftByHand", tickLimit = WITHIN + 400)
    public void withNoPickaxeItDigsAWallOfEarthByHand(TestContext context) { run(context, "Hander", Scene.BY_HAND); }

    /** F-25c4eo9: sunk a few ticks before its goal begins, it drifts under the rock beside the shaft, and straight up from there its head stays under. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "shaftSunk", tickLimit = WITHIN + 400)
    public void sunkBesideTheShaftItComesUpOverItsMiddleAndGetsOut(TestContext context) { run(context, "Sinker", Scene.SUNK); }

    /** Ticks SUNK is in the water before its goal: with 2 or 3 it drowned on main each time, with 0, 1 or 4 and more it got out. */
    private static final int SINKS_FOR = 3;

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 300);
        BlockPos o = context.getAbsolutePos(new BlockPos(20, 12, 20)).toImmutable();
        boolean out = scene == Scene.ONE_WIDE || scene == Scene.LAID_WRONG || scene == Scene.BY_HAND || scene == Scene.SUNK;
        long[] begins = {0};
        int[] n = {0}, dry = {0}, lines = {0}, spent = {0};
        StringBuilder seen = new StringBuilder();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("oneWide" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                if (event.getMessage().getFormattedMessage().startsWith("F-25c4gq: " + name)) lines[0]++;
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> {
            root.removeAppender(appender.getName());
            logContext.updateLoggers();
            appender.stop();
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, o.add(-8, -8, -10), o.add(8, 8, 10));
                    build(context.getWorld(), o, scene);
                })
                // Before it is set in the water: waiting in it, it sank half a block, its head under (F-22c236).
                .createAndAdd(() -> FixtureGround.lightSettled(context, o))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().clear();
                    // BARE has no pickaxe either: with one it mines itself a stone to put down.
                    if (scene != Scene.BARE) {
                        if (scene != Scene.BY_HAND) player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                        player.getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 7));
                    }
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY() - 0.5, o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    begins[0] = context.getTick() + SINKS_FOR;
                    if (scene != Scene.SUNK) context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    if (scene != Scene.SUNK) return;
                    context.assertTrue(context.getTick() >= begins[0], "Sinking");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "Drowned or gone after " + n[0] + " ticks: " + seen);
                    BlockPos rel = player.getBlockPos().subtract(o);
                    if (n[0]++ % 40 == 0) seen.append(n[0]).append(": ").append(rel.toShortString()).append(" air ").append(player.getAir()).append("; ");
                    dry[0] = player.isOnGround() && !player.isTouchingWater() && rel.getY() >= 1 ? dry[0] + 1 : 0;
                    // Its own blocks in the water's top cells, while it is in the shaft.
                    if (dry[0] == 0) {
                        int blocks = scene == Scene.LAID_WRONG ? -1 : 0;
                        for (BlockPos at : BlockPos.iterate(o.add(-3, -1, -3), o.add(3, 0, 3))) if (!context.getWorld().getFluidState(at).isStill()) blocks++;
                        spent[0] = Math.max(spent[0], blocks);
                    }
                    context.assertTrue(player.getHealth() >= 20, "Hurt: " + seen);
                    if (out) context.assertTrue(dry[0] >= 20, "Not out of the water after " + n[0] + ", " + spent[0] + " blocks spent: " + seen);
                    else {
                        context.assertTrue(dry[0] < 20, "Out, where every way was shut: " + seen);
                        context.assertTrue(n[0] >= WITHIN, "Waiting, " + n[0] + " ticks so far");
                    }
                    context.assertTrue(n[0] <= WITHIN + 20, "Out, but only after " + n[0] + " ticks: " + seen);
                    context.assertTrue(spent[0] <= (out ? 2 : 0), spent[0] + " blocks spent: " + seen);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("ONE WIDE {}: {} after {} ticks, {} blocks in the water, its line {} time(s)", name, dry[0] >= 20 ? "out" : "waiting", n[0], spent[0], lines[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** The water's top cell at the origin's height, the shaft over it; each tunnel's floor a block over that, its wall at the height between. */
    private static void build(ServerWorld world, BlockPos o, Scene scene) {
        for (BlockPos at : BlockPos.iterate(o.add(-8, -8, -10), o.add(8, 8, 10))) world.setBlockState(at, Blocks.STONE.getDefaultState());
        for (BlockPos at : BlockPos.iterate(o.add(-4, -5, -4), o.add(4, 0, 4))) world.setBlockState(at, Blocks.WATER.getDefaultState());
        for (BlockPos at : BlockPos.iterate(o.add(0, 1, 0), o.add(0, 5, 0))) world.setBlockState(at, Blocks.AIR.getDefaultState());
        for (BlockPos at : BlockPos.iterate(o.add(0, 2, -6), o.add(0, 3, 6))) world.setBlockState(at, Blocks.AIR.getDefaultState());
        world.setBlockState(o.add(0, 1, -2), Blocks.WATER.getDefaultState());
        world.setBlockState(o.add(0, 2, -2), Blocks.STONE.getDefaultState());
        if (scene == Scene.ALL_BY_WATER) {
            world.setBlockState(o.add(0, 1, 2), Blocks.WATER.getDefaultState());
            world.setBlockState(o.add(0, 2, 2), Blocks.STONE.getDefaultState());
        }
        if (scene == Scene.BY_HAND) world.setBlockState(o.add(0, 1, 1), Blocks.DIRT.getDefaultState());
        if (scene == Scene.LAID_WRONG) world.setBlockState(o.add(0, 0, -1), Blocks.DIRT.getDefaultState());
    }
}
