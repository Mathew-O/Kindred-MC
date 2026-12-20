package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player down a tunnel that wants the surface judges how deep it is from what it has seen (the
 * open sky where it came down), not from the height of ground above its head that it cannot see, when it chooses
 * between walking back the way it came and digging a staircase up.
 *
 * Technical, STAGED (F-22c135): stone round it; its way in comes down a stair from a cell under open sky ({@code e}),
 * {@value #DOWN} blocks down, then east along a tunnel two high, under stone that rises {@value #MOUNTAIN} over the
 * tunnel's roof from a few blocks in: a hill over it it never saw. Its body set at the tunnel's cell, its way in set
 * through the campaign's fixture setter, and its way up asked as the climb asks it (the campaign's fixture hook),
 * holding a pickaxe. {@code wayUpBy} weighs the steps back to daylight against three times the depth. On main the depth
 * is the heightmap's over its own column, through the hill; seen, it is the {@value #DOWN} it came down. DEEP: 20 steps
 * back. Asserted, the staircase first (20 more than three times 4), not the walk back that the hill's height (about
 * {@value #MOUNTAIN} more) made cheaper on main. SHORT, the control: 8 steps back, within three times 4, so the walk
 * back first, as before.
 */
public final class NativeWayUpDepthGameTests implements FabricGameTest {
    /** How far its way in came down from open sky, and how high the unseen hill rises over the tunnel's roof. */
    static final int DOWN = 4, MOUNTAIN = 14;
    /** Ticks it waits once the ground is set, for the sky light to settle. */
    static final int SETTLE = 60;

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wayUpDepthDeep", tickLimit = 400)
    public void deepInUnderAHillItNeverSawItsDepthIsTheWayItCameDown(TestContext context) {
        run(context, 20, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wayUpDepthShort", tickLimit = 400)
    public void aFewStepsInItsWayBackIsFirstAsBefore(TestContext context) {
        run(context, 8, true);
    }

    private static void run(TestContext context, int steps, boolean back) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        BlockPos e = context.getAbsolutePos(new BlockPos(8, 14, 40));
        List<BlockPos> way = new ArrayList<>();
        long[] built = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Delver"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos low = e.add(-3, -DOWN - 3, -3), high = e.add(steps + 4, -DOWN + 2 + MOUNTAIN, 3);
                    FixtureGround.keep(context, low, high.add(0, 4, 0));
                    for (BlockPos cell : BlockPos.iterate(low, high)) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    // Open sky over e, and over the stair's first cells; the hill only from the tunnel on.
                    for (int x = -3; x <= DOWN; x++) for (int z = -3; z <= 3; z++) for (int y = 0; y <= -DOWN + 2 + MOUNTAIN + 4; y++)
                        world.setBlockState(e.add(x, y, z), Blocks.AIR.getDefaultState());
                    for (int x = 1; x <= DOWN; x++) for (int y = -x; y <= -x + 1; y++) world.setBlockState(e.add(x, y, 0), Blocks.AIR.getDefaultState());
                    for (int x = 1; x <= DOWN; x++) world.setBlockState(e.add(x, 0, 0).up(-x + 2), Blocks.STONE.getDefaultState());
                    way.add(e);
                    for (int x = 1; x <= DOWN; x++) way.add(e.add(x, -x, 0));
                    for (int x = DOWN + 1; way.size() <= steps; x++) {
                        BlockPos cell = e.add(x, -DOWN, 0);
                        world.setBlockState(cell, Blocks.AIR.getDefaultState());
                        world.setBlockState(cell.up(), Blocks.AIR.getDefaultState());
                        way.add(cell);
                    }
                    world.setTimeOfDay(1_000);
                    built[0] = context.getTick();
                })
                // The light settles before it is asked: whether a cell is under open sky is its sky light, which lags a
                // block set on the same tick.
                .createAndAdd(() -> context.assertTrue(context.getTick() - built[0] >= SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos feet = way.getLast();
                    var player = f.player();
                    player.getInventory().setStack(0, new ItemStack(Items.IRON_PICKAXE));
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 10);
                    player.setVelocity(Vec3d.ZERO);
                    var campaign = f.runtime.campaignForTest(f.id);
                    var body = f.runtime.nativeBodyForTest(f.id);
                    campaign.wayInForTest(feet, way);
                    var up = campaign.wayUpByForTest(body);
                    String label = up.map(PortalRunCampaign.Task::label).orElse("none");
                    boolean walkedBack = label.endsWith(": back the way it came");
                    int top = world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
                    KindredMod.LOGGER.info("Way-up depth fixture ({} steps back, came down {}, the unseen ground over it {} up): {}; the staircase's refusal, if any: {}",
                            way.size() - 1, DOWN, top - feet.getY(), label, campaign.digRefusal());
                    context.assertTrue(up.isPresent(), "A way up");
                    context.assertTrue(walkedBack == back, (back ? "The walk back first, " : "The staircase first, not the walk back the unseen hill made cheaper, ")
                            + (way.size() - 1) + " steps back, came down " + DOWN + ": " + label);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
