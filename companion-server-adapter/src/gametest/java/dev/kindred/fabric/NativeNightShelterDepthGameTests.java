package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player a few blocks down a tunnel at night judges whether it is in a night's shelter (shallow,
 * waiting for daylight) or down in a mine from how far it came down from the open sky, not from the height of a hill over
 * its head that it never saw.
 *
 * Technical, STAGED (F-22c135a): {@link NativeWayUpDepthGameTests}'s ground: stone round it; its way in comes down a stair
 * from a cell under open sky ({@code e}), roofed from its second step, {@code down} blocks down, then east along a tunnel two high, under stone that
 * rises {@value #MOUNTAIN} over the tunnel's roof from a few blocks in: a hill over it it never saw. Its body set at the
 * tunnel's end, its way in set through the campaign's fixture setter, no shelter dug tonight, and asked through the
 * campaign's fixture hook whether it is in a night's shelter ({@code inNightShelter}, within
 * {@value PortalRunCampaign#NIGHT_SHELTER_DEPTH} of the ground's top over it on main). HILL: {@value #SHALLOW} down,
 * {@value #STEPS} steps in. Asserted, in a night's shelter (it came down {@value #SHALLOW}), its depth from its way in; on
 * main the hill's height made it a mine. DEEP, the control: {@value #DEEP} down, no hill over the tunnel; not in a night's
 * shelter on both.
 */
public final class NativeNightShelterDepthGameTests implements FabricGameTest {
    static final int SHALLOW = 3, DEEP = 10, MOUNTAIN = 14, STEPS = 12;
    /** Ticks it waits once the ground is set, for the sky light to settle. */
    static final int SETTLE = 60;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightShelterHill", tickLimit = 400)
    public void aFewBlocksDownUnderAHillItNeverSawItIsInANightsShelter(TestContext context) {
        run(context, SHALLOW, MOUNTAIN, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightShelterDeep", tickLimit = 400)
    public void deepDownItIsNotInANightsShelterAsBefore(TestContext context) {
        run(context, DEEP, 0, false);
    }

    private static void run(TestContext context, int down, int mountain, boolean shelter) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        BlockPos e = context.getAbsolutePos(new BlockPos(8, 16, 40));
        List<BlockPos> way = new ArrayList<>();
        long[] built = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Sheltered"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // Stone from below the tunnel up to e's floor, and the hill over the tunnel from a few blocks in.
                    BlockPos low = e.add(-3, -down - 3, -3), high = e.add(down + STEPS + 4, -1 + mountain, 3);
                    FixtureGround.keep(context, low, high.add(0, 6, 0));
                    for (BlockPos cell : BlockPos.iterate(low, e.add(down + STEPS + 4, -1, 3))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    // A roof over the stair from its second step on: only e and the first step are under open sky.
                    for (BlockPos cell : BlockPos.iterate(e.add(2, 0, -3), e.add(down + STEPS + 4, 0, 3))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    for (BlockPos cell : BlockPos.iterate(e.add(down + 3, 0, -3), high)) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    way.add(e);
                    for (int x = 1; x <= down; x++) {
                        for (int y = -x; y <= -x + 1; y++) world.setBlockState(e.add(x, y, 0), Blocks.AIR.getDefaultState());
                        way.add(e.add(x, -x, 0));
                    }
                    for (int x = down + 1; x <= down + STEPS; x++) {
                        BlockPos cell = e.add(x, -down, 0);
                        world.setBlockState(cell, Blocks.AIR.getDefaultState());
                        world.setBlockState(cell.up(), Blocks.AIR.getDefaultState());
                        way.add(cell);
                    }
                    world.setTimeOfDay(13_000);
                    built[0] = context.getTick();
                })
                // The light settles before it is asked: whether a cell is under open sky is its sky light, which lags a
                // block set on the same tick.
                .createAndAdd(() -> context.assertTrue(context.getTick() - built[0] >= SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos feet = way.getLast();
                    var player = f.player();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 10);
                    player.setVelocity(Vec3d.ZERO);
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.wayInForTest(feet, way);
                    boolean answer = campaign.inNightShelterForTest(player);
                    int top = world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
                    KindredMod.LOGGER.info("Night-shelter depth fixture (came down {}, {} steps in, the unseen ground's top {} over its feet): in a night's shelter {}",
                            down, STEPS, top - feet.getY(), answer);
                    context.assertTrue(answer == shelter, (shelter ? "In a night's shelter, " : "Not in a night's shelter, ") + "came down " + down
                            + " from open sky, the unseen ground's top " + (top - feet.getY()) + " over it: answered " + answer);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
