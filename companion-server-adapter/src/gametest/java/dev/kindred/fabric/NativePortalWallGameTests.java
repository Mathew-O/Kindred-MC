package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * A climb begun in a portal does not take the portal's other cell for its wall: it gets out of the portal and climbs
 * (F-25c6k22).
 *
 * <p>STAGED, on the ground CI SPEED read round the portal at 59, -53, 75 in its kept world of seed 8675309: a lit portal two wide in
 * rock, solid behind it, before it a room four by two whose floor is a step below the portal's foot; rock over all of it. A way
 * two wide leads west out of the room, through the test's fence, onto the test world's open ground, for the cave there: with the room shut, the walk to the portal's
 * other cell runs out of other ground and goes through. The player with a stone pickaxe, eight health, food at five and nothing to eat, by day, so it climbs for food.
 */
public final class NativePortalWallGameTests implements FabricGameTest {
    /** Out of the portal, a block above the room's floor and not back in it within this; watched on to {@link #STILL_IN} to say where it was then. */
    private static final int CLIMBING_IN = 200, STILL_IN = 600;

    /**
     * In plain terms: just home through its portal, hungry with nothing to eat, a player goes up to look for food. It steps out of
     * the portal and digs its way up, rather than ask over and over to walk to the portal's other half.
     *
     * Technical: F-25c6k22. In e40c12r's seed 202 Echo and Sol were each held so for some three minutes, 2,331 refusals between
     * them, and in CI SPEED's runs Sol and Echo. The player is set in the portal with its cooldown on it, as one just come through.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalWall", tickLimit = 1_200)
    public void hungryInThePortalItCameHomeByItGetsOutAndClimbs(TestContext context) {
        play(context, "Homecome", true);
    }

    /**
     * In plain terms: the guard. The same room with no portal: it climbs as it always has.
     *
     * Technical: F-25c6k22 changes nothing for a climb with no portal's cell about.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalWallNone", tickLimit = 1_200)
    public void inTheSameRoomWithNoPortalItClimbsAsBefore(TestContext context) {
        play(context, "Caveborn", false);
    }

    private static void play(TestContext context, String name, boolean portal) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        long[] at = {-1, -1};
        BlockPos[] p = new BlockPos[1];
        long[] laid = new long[1];
        int[] in = new int[3];
        context.runAtEveryTick(() -> {
            if (at[0] < 0 || at[1] >= 0 || f.player() == null) return;
            boolean now = context.getWorld().getBlockState(f.player().getBlockPos()).isOf(Blocks.NETHER_PORTAL);
            if (now) in[0]++;
            if (now && in[1] > 0) in[2]++; // Back in it.
            if (!now) in[1]++;
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    p[0] = f.player().getBlockPos().toImmutable();
                    ground(context, p[0], portal);
                    var player = f.player();
                    player.resetPortalCooldown();
                    BlockPos stand = portal ? p[0] : p[0].add(0, -1, 1);
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    player.getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    player.setHealth(8);
                    player.getHungerManager().setFoodLevel(5);
                    player.getHungerManager().setSaturationLevel(0);
                    laid[0] = context.getTick();
                })
                .createAndAdd(() -> FixtureGround.roofed(context, f.player().getBlockPos().up(), laid[0]))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    long since = context.getTick() - at[0];
                    boolean out = !context.getWorld().getBlockState(f.player().getBlockPos()).isOf(Blocks.NETHER_PORTAL);
                    var climbs = f.runtime.campaignForTest(f.id).completedForTest().stream()
                            .filter(l -> l.startsWith("Climb") && !l.contains(": to the wall") && !l.contains(": out of the portal")).toList();
                    if (in[2] > 0) throw new net.minecraft.test.GameTestException("Back into the portal it had got out of: " + climbs);
                    boolean climbing = out && !climbs.isEmpty() && f.player().isOnGround() && f.player().getBlockY() >= p[0].getY();
                    if (climbing && since > CLIMBING_IN || since > STILL_IN) throw new net.minecraft.test.GameTestException((climbing ? "Climbing only after " + since
                            : out ? "Out, not climbing, after " + since : "Still in the portal after " + since) + " ticks, " + in[0] + " of them in it: "
                            + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    context.assertTrue(climbing, "Out of the portal and climbing");
                    at[1] = since;
                    KindredMod.LOGGER.info("Portal wall {}: out and climbing after {} ticks, {} of them in the portal: {}", name, since, in[0], climbs.getFirst());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Rock, the room and its way west cut in it, and the portal at {@code p} and one east of it, its frame round them; or rock in its place. */
    private static void ground(TestContext context, BlockPos p, boolean portal) {
        var world = context.getWorld();
        FixtureGround.keep(context, p.add(-5, -2, -3), p.add(4, 7, 4));
        // Out through the test's own fence of barriers, put back after.
        for (BlockPos at : BlockPos.iterate(p.add(-5, -1, 1), p.add(-4, 0, 2))) world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        for (BlockPos at : BlockPos.iterate(p.add(-3, -2, -3), p.add(4, 7, 4))) {
            int x = at.getX() - p.getX(), y = at.getY() - p.getY(), z = at.getZ() - p.getZ();
            boolean room = x >= -1 && x <= 2 && z >= 1 && z <= 2 && y >= -1 && y <= 2 || x < -1 && z >= 1 && z <= 2 && y >= -1 && y <= 0;
            world.setBlockState(at, (room ? Blocks.AIR : Blocks.STONE).getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        if (!portal) return;
        for (int x = -1; x <= 2; x++) for (int y = -1; y <= 3; y++) {
            boolean inside = x >= 0 && x <= 1 && y >= 0 && y <= 2;
            world.setBlockState(p.add(x, y, 0), inside ? Blocks.AIR.getDefaultState() : Blocks.OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        var lit = Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.X);
        for (int x = 0; x <= 1; x++) for (int y = 0; y <= 2; y++) world.setBlockState(p.add(x, y, 0), lit, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
    }
}
