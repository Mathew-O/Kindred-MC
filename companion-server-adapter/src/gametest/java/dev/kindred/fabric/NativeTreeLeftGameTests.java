package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a player after wood that turns from a tree it stands at says once why it cut nothing there; one that cuts its tree says nothing.
 *
 * Technical: F-25c4hm1, a line for the log that no decision reads. STAGED: a pen of bedrock thirteen across, open to the sky, so that it stays by its tree; the
 * portal goal, bread and some dirt in its bag. The crown: three logs with leaves round them, the lowest six over the ground, nothing under them, as a tree is
 * left whose lower trunk was cut. The whole tree: a trunk of five from the ground.
 */
public final class NativeTreeLeftGameTests implements FabricGameTest {
    /** Ticks after its line, or after its logs, in which another line would be one too many. */
    private static final int AFTER = 1_500;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "treeLeftCrown", tickLimit = 4_000)
    public void atACrownWhoseTrunkIsGoneItSaysOnceWhichRuleKeepsItFromTheLogs(TestContext context) {
        scene(context, "Crown", 6, 3);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "treeLeftWhole", tickLimit = 4_000)
    public void aTreeCutAsUsualHasNoLine(TestContext context) {
        scene(context, "Whole", 0, 5);
    }

    private static void scene(TestContext context, String name, int lowest, int logs) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        PortalRunCampaign[] campaign = new PortalRunCampaign[1];
        boolean crown = lowest > 0;
        int[] had = {0}, after = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos p = f.player().getBlockPos().toImmutable();
                    FixtureGround.keep(context, p.add(-10, -2, -10), p.add(10, 12, 10));
                    for (BlockPos c : BlockPos.iterate(p.add(-10, -2, -10), p.add(10, 12, 10))) {
                        int dx = Math.abs(c.getX() - p.getX()), dy = c.getY() - p.getY(), dz = Math.abs(c.getZ() - p.getZ()), ring = Math.max(dx, dz);
                        world.setBlockState(c, (ring == 6 && dy <= 4 || dy == -2 ? Blocks.BEDROCK : dy == -1 ? Blocks.GRASS_BLOCK : Blocks.AIR).getDefaultState());
                    }
                    BlockPos foot = p.add(3, 0, 0);
                    int top = lowest + logs - 1;
                    for (BlockPos c : BlockPos.iterate(foot.add(-1, top, -1), foot.add(1, top + 1, 1))) {
                        world.setBlockState(c, Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true));
                    }
                    for (int up = lowest; up <= top; up++) world.setBlockState(foot.up(up), Blocks.OAK_LOG.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, -90, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.BREAD, 16));
                    inventory.setStack(1, new ItemStack(Items.DIRT, 5));
                    campaign[0] = f.runtime.campaignForTest(f.id);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    had[0] = Math.max(had[0], f.player().getInventory().count(Items.OAK_LOG));
                    if (!crown) context.assertTrue(had[0] >= 3 || f.player().getInventory().contains(ItemTags.PLANKS), "It has cut its tree: " + had[0] + " logs");
                    else context.assertTrue(campaign[0].treesLeftSaidForTest() > 0, "Its line: none yet, " + f.runtime.campaignForTest(f.id).peek());
                })
                .createAndAdd(() -> context.assertTrue(++after[0] >= AFTER, "The time after it"))
                .createAndAdd(() -> {
                    int said = campaign[0].treesLeftSaidForTest();
                    String line = campaign[0].treeLeftLineForTest();
                    KindredMod.LOGGER.info("Tree left {}: {} line(s); {}", name, said, line);
                    context.assertTrue(said == (crown ? 1 : 0), said + " lines, the last: " + line);
                    if (crown) {
                        context.assertTrue(line.contains("above its trunk reach"), "The rule in it: " + line);
                        context.assertTrue(line.contains("the lowest 6 over its feet") && line.contains("no trunk under it: 6 open"), "Its height, and the trunk gone: " + line);
                        context.assertTrue(line.contains("blocks in its bag 5"), "The blocks it could set: " + line);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
