package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * F-25c4eo5: up at the surface over a dry pocket under the water, it does not dive down into it. Every scene here is STAGED: a square basin
 * of still water, land round it level with the water's top, a pocket of air under its bed with a way in from the water, the player set
 * afloat over that, its head just out, no walk under way, with no tools and no wood, on its own goal, told by a teammate of trees far to the
 * west. As 101 Kindred was in main-t76 when it had just come up, on its way to trees Echo had found: sent down, it stayed to the game's end.
 */
public final class NativePocketBelowGameTests implements FabricGameTest {
    /** Half the basin; its water's depth over its bed. */
    static final int HALF = 24, DEEP = 3, TREES = 120;

    /** The shore 15 off, inside its search's 16; the pocket nearer. It gets to the shore, and never goes down. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pocketShoreNear", tickLimit = 1600)
    public void overADryPocketTheShoreInReachItGoesAshore(TestContext context) {
        run(context, "Overpocket", -HALF + 14, 1200);
    }

    /** The shore 25 off every way, past its search and in its sight. It gets there, and never goes down. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pocketShoreFar", tickLimit = 1600)
    public void overADryPocketTheShoreInSightItSwimsForTheShore(TestContext context) {
        run(context, "Farpocket", 0, 1200);
    }

    /** A guard: under water in the way into the pocket, rock over it, its breath short. It goes in, and breathes. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pocketUnder", tickLimit = 1200)
    public void underWaterByADryPocketItsBreathShortItGoesIn(TestContext context) {
        run(context, "Inpocket", 0, 0);
    }

    /** @param pocket the pocket this far east of the basin's middle; {@code limit}, by when it is ashore, 0 for the guard */
    private static void run(TestContext context, String name, int pocket, int limit) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1500);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 16, 40)), at = o.add(pocket, 0, 0);
        boolean guard = limit == 0;
        int[] n = {0, 0, 300};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-30, -DEEP - 8, -30), o.add(30, 6, 30));
                    FixtureGround.simulated(context, o.add(-30, -DEEP - 8, -30), o.add(30, -DEEP - 8, 30));
                    basin(context, o, at);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    if (guard) {
                        player.refreshPositionAndAngles(at.getX() + 1.5, at.getY() - DEEP - 4, at.getZ() + 0.5, -90, 0);
                        player.setAir(140);
                    } else player.refreshPositionAndAngles(at.getX() + 0.5, at.getY() - 0.6, at.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    f.runtime.campaignForTest(f.id).forgetDry();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    if (!guard) f.runtime.campaignForTest(f.id).toldOfTrees(o.add(-TREES, 1, 0), "Echo", context.getWorld().getServer().getTicks());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), "Dead or gone after " + n[0] + " ticks: " + seen);
                    BlockPos now = player.getBlockPos().subtract(o);
                    if (n[0]++ % 40 == 0) seen.append(n[0]).append(": ").append(now.toShortString()).append(' ')
                            .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    n[1] = Math.min(n[1], now.getY());
                    n[2] = Math.min(n[2], player.getAir());
                    if (guard) {
                        if (n[0] > 200) throw new GameTestException("Not in the pocket's air after 200 ticks, at " + now.toShortString() + ", " + player.getAir() + " air: " + seen);
                        context.assertTrue(now.getY() <= -DEEP && !player.isSubmergedInWater() && player.getAir() > 140, "On its way in");
                        return;
                    }
                    // Once down is a failure for good, whatever it does after.
                    if (n[1] <= -4) throw new GameTestException("Down under the water, to " + n[1] + ", at " + now.toShortString() + " after " + n[0] + " ticks: " + seen);
                    if (n[0] > limit) throw new GameTestException("Not ashore after " + limit + " ticks, at " + now.toShortString() + ": " + seen);
                    context.assertTrue(player.isOnGround() && !player.isTouchingWater() && now.getY() >= 1, "Not ashore yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("POCKETBELOW {}: there after {} ticks, lowest {}, least air {}; {}", name, n[0], n[1], n[2], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** The basin, its top cell of water at {@code o}'s height, and the pocket under its bed at {@code at}. */
    static void basin(TestContext context, BlockPos o, BlockPos at) {
        var world = context.getWorld();
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) {
            boolean water = Math.abs(x) <= HALF && Math.abs(z) <= HALF;
            for (int y = -DEEP - 8; y <= 6; y++) world.setBlockState(o.add(x, y, z), (y > 0 ? Blocks.AIR : water && y > -DEEP ? Blocks.WATER
                    : y == 0 ? Blocks.GRASS_BLOCK : Blocks.STONE).getDefaultState());
        }
        pocket(world, at);
    }

    /** The pocket: a shaft down from the water at {@code at}, the flooded cell beside its foot two high, and up from that into air, a floor beside. */
    static void pocket(net.minecraft.server.world.ServerWorld world, BlockPos at) {
        BlockPos bed = at.down(DEEP);
        for (int y = 0; y >= -4; y--) world.setBlockState(bed.up(y), Blocks.WATER.getDefaultState());
        for (int y = -4; y <= -3; y++) world.setBlockState(bed.add(1, y, 0), Blocks.WATER.getDefaultState());
        for (int x = 1; x <= 3; x++) for (int y = -2; y <= -1; y++) world.setBlockState(bed.add(x, y, 0), Blocks.AIR.getDefaultState());
    }
}
