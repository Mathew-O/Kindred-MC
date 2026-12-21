package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: on the way to the End, a player getting ready for the Nether whose gathering for the trip gets it
 * nothing is counted stuck once after a while, sets that work aside, and goes on; it is not counted stuck again and again.
 *
 * Technical: F-25c6k3h. A step of the End leg with no headway of its own (gathering for the way, the PREPARE and
 * PROVISION gates' chunks, crafting) paused the leg's clock, and the campaign's watchdog is off on the leg, so nothing
 * bounded it. STAGED: raised 105 above the test's floor, a closed box of barrier round a floor of grass, no animal in it,
 * its own lit portal inside handed over (the leg under way); the Nether trip's kit but for its food.
 */
public final class NativeEndStageGameTests implements FabricGameTest {
    static final int TICKS = NativeStrongholdTravelGameTests.TICKS;
    /** Half the inside of the box, each way across: its walls one past this. */
    static final int REACH = 6;

    /**
     * PREPARE, gathering food for the Nether trip with none to be had: the criterion, fixed before any code, a stuck
     * spell on "the stage (Prepare)" within {@link PortalRunCampaign#STUCK_TICKS} + 2,400 ticks of the goal; then, over two
     * more clocks, exactly one, one set-aside, one move elsewhere.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "endStagePrepare", tickLimit = TICKS)
    public void gatheringForTheNetherTripThatNeverGainsStillEndsInOneStuckSpell(TestContext context) {
        String name = "Hungry";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, TICKS - 200);
        java.util.List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        NativeStrongholdTravelGameTests.watch(context, name, lines);
        BlockPos[] origin = new BlockPos[1];
        var clocks = new NativeStrongholdTravelGameTests.Clocks();
        String spellLine = name + " leg made no headway: the stage (Prepare), ";
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = REACH + 1;
                    FixtureGround.keep(context, o.add(-r - 1, -3, -r - 1), o.add(r + 1, 9, r + 1));
                    var barrier = Blocks.BARRIER.getDefaultState();
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 8, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean face = y == -2 || y == 8 || Math.abs(x) == r || Math.abs(z) == r;
                        world.setBlockState(cell, face ? barrier : y == -1 ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.AIR.getDefaultState());
                    }
                    BlockPos frame = o.add(5, -1, -2);
                    NativeStrongholdTravelGameTests.litFrame(world, frame);
                    var site = new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1));
                    world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, new net.minecraft.util.math.Box(o).expand(r + 32), e -> true)
                            .forEach(net.minecraft.entity.mob.MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.getInventory().setStack(3, new ItemStack(Items.BREAD, 2)); // Short of the trip's twelve.
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its box"))
                .createAndAdd(() -> {
                    clocks.start(f);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    clocks.tick(context, f, World.OVERWORLD);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    clocks.firstSpell(context, f, lines, spellLine, "PREPARE");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    clocks.twoMore(context, f, lines, spellLine);
                })
                .createAndAdd(() -> clocks.report(context, f, lines, spellLine, "the stage (Prepare)", name, "F-25c6k3h: Prepare no headway in", origin[0],
                        REACH + 4, ""))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
