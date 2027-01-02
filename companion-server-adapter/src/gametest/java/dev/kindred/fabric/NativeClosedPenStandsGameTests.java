package dev.kindred.fabric;

import dev.kindred.core.construction.Blueprint;
import dev.kindred.core.construction.Generators;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a pen the player built and closed is still standing after it goes back to its goal and digs.
 *
 * Technical: F-22c250a. The ranch as the operator starts it (chickens, none about) builds its 7x7 pen and ends; the
 * player's goal goes on. No fence of the pen may go until 400 ticks after the goal's next digging step. Everything given
 * is the fixture's.
 */
public final class NativeClosedPenStandsGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, batchId = "closedPen", tickLimit = 9000)
    public void aClosedPenStillStandsAfterTheGoalDigs(TestContext context) {
        long[] closedAt = {-1}, dugAt = {-1};
        String[] first = {null}, asked = {null};
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> new dev.kindred.core.ActionAdmission.Writer() {
            @Override public java.util.concurrent.CompletableFuture<dev.kindred.core.ActionRecord> prepare(dev.kindred.core.ActionRecord intent) {
                if (closedAt[0] >= 0 && dugAt[0] < 0 && "native_break".equals(intent.kind())) dugAt[0] = context.getWorld().getTime();
                if (closedAt[0] >= 0 && "native_break".equals(intent.kind()) && intent.preconditions().contains("_fence")) {
                    KindredMod.LOGGER.info("F-22c250a break of a fence: {}", intent.preconditions());
                    asked[0] = intent.preconditions();
                }
                return writer.prepare(intent);
            }
            @Override public java.util.concurrent.CompletableFuture<dev.kindred.core.ActionRecord> transition(dev.kindred.core.ActionRecord next, long expectedRevision) {
                return writer.transition(next, expectedRevision);
            }
        }, true, 8800);
        Blueprint pen = Generators.pen(7, 7, "oak");
        BlockPos[] origin = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Keeper"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos o = context.getAbsolutePos(new BlockPos(8, 0, 8));
                    FixtureGround.keep(context, o.add(-8, -1, -8), o.add(24, 12, 24));
                    for (int x = -8; x <= 24; x++) for (int z = -8; z <= 24; z++) {
                        world.setBlockState(o.add(x, -1, z), Blocks.STONE.getDefaultState());
                        for (int y = 0; y <= 12; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    origin[0] = o.add(2, 0, 2);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.OAK_FENCE, 23));
                    inventory.setStack(1, new ItemStack(Items.OAK_FENCE_GATE, 1));
                    inventory.setStack(3, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(4, new ItemStack(Items.DIRT, 16));
                    inventory.setStack(5, new ItemStack(Items.OAK_PLANKS, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.startRanch(f.source, f.id, origin[0], dev.kindred.core.survival.Ranch.Kind.CHICKEN) == 1, "Ranch started");
                })
                .createAndAdd(() -> {
                    long now = context.getWorld().getTime();
                    int standing = 0;
                    for (var b : pen.placed(BuildRunner.pos(origin[0]), 0)) {
                        var state = context.getWorld().getBlockState(BuildRunner.blockPos(b.at()));
                        if (state.isIn(net.minecraft.registry.tag.BlockTags.FENCES) || state.isIn(net.minecraft.registry.tag.BlockTags.FENCE_GATES)) standing++;
                    }
                    if (closedAt[0] < 0 && standing == 24 && !f.runtime.said(f.id).isEmpty()) closedAt[0] = now;
                    if (closedAt[0] >= 0 && standing < 24 && first[0] == null) {
                        first[0] = "A fence of its closed pen gone, " + (now - closedAt[0]) + " ticks after it ended: " + standing + " of 24";
                        KindredMod.LOGGER.info("F-22c250a {}; {}", first[0], f.runtime.nativeActivityStatus(dev.kindred.core.Actor.console(), f.id).work());
                    }
                    context.assertTrue(first[0] != null || dugAt[0] >= 0 && now - dugAt[0] >= 400, "Watching: " + standing + ", said " + f.runtime.said(f.id));
                })
                .createAndAdd(() -> {
                    context.assertTrue(first[0] == null, String.valueOf(first[0]));
                    context.assertTrue(asked[0] == null, "It asked to break a fence of its own closed pen: " + asked[0]);
                    KindredMod.LOGGER.info("F-22c250a the pen stands 400 ticks past the goal's next digging");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
