package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** A flooded cave between a player and its portal: dug down past, further off (F-25c6k24). */
public final class NativeRoundTheWaterGameTests implements FabricGameTest {
    /** The portal's foot this far below the ground; its goal begun this far from the portal's column; the watch: ten minutes. */
    private static final int UNDER = 88, INLAND = 96, WATCH = 12_000;
    /** The flooded cave: from its roof to its bed below the ground, and its reach either way from the portal's column. */
    private static final int ROOF = 17, BED = 37, LAKE = 30;
    /** The solid ground beyond the lake on the far side and along; the portal's dry cave toward the player, along, and high. */
    private static final int ROCK = 12, CAVE_TOWARD = 30, CAVE_ALONG = 8, CAVE_HIGH = 7;

    /**
     * In plain terms: digging down to its portal a player breaks into a flooded cave. It starts again well clear of the water,
     * goes down through dry rock, and across to the portal from there.
     *
     * Technical: F-25c6k24. In e40c14 505 two players stood 231 minutes over a portal at -79, -25, 2: water from 17 to 37 below
     * the ground they stood on, over 40 wide, and the portal in a dry cave below; each dig from within 12 across broke into
     * it, two were refused and the dig was given up. STAGED with those depths: solid ground, the flooded cave {@value #LAKE}
     * either way of the portal's column, the portal at the end of a dry cave {@value #UNDER} down; its goal begun
     * {@value #INLAND} off, so it has stood on dry ground all the way out. It has seen no water when it digs. Passes at the
     * portal's level and by it, or through, within {@value #WATCH} ticks.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWater", tickLimit = WATCH + 200)
    public void aFloodedCaveOverItsPortalIsDugDownPastFromFurtherOff(TestContext context) {
        run(context, "Rounder", LAKE);
    }

    /** The guard: the same ground with no water in it, dug straight down to the portal as without F-25c6k24. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWaterDry", tickLimit = WATCH + 200)
    public void withNoWaterMetItDigsDownByItsPortalAsBefore(TestContext context) {
        run(context, "Straightdown", 0);
    }

    private static void run(TestContext context, String name, int lake) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1], over = {-1}, furthest = {-1};
        StringBuilder trace = new StringBuilder();
        BlockPos begin = new BlockPos(INLAND, 0, 0);
        int back = -LAKE - ROCK, along = LAKE + ROCK, front = INLAND + 4, floor = -UNDER - 1;
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // Far off the test grid: its chunks are let go at the end, and the grid's own must not be.
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(40, 6, 40)).add(4000, 120, 0).toImmutable();
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    BlockPos low = o.add(back, floor - 2, -along), high = o.add(front, 4, along);
                    for (int x = low.getX() >> 4; x <= high.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= high.getZ() >> 4; z++) world.setChunkForced(x, z, true);
                    FixtureGround.whenDone(context, () -> {
                        for (BlockPos p : BlockPos.iterate(low, high)) if (!world.getBlockState(p).isAir()) world.setBlockState(p, Blocks.AIR.getDefaultState(), quiet);
                        for (int x = low.getX() >> 4; x <= high.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= high.getZ() >> 4; z++) world.setChunkForced(x, z, false);
                    });
                    var stone = Blocks.STONE.getDefaultState();
                    var water = Blocks.WATER.getDefaultState();
                    for (BlockPos p : BlockPos.iterate(low, o.add(front, -1, along))) {
                        int x = p.getX() - o.getX(), y = p.getY() - o.getY(), z = p.getZ() - o.getZ();
                        if (lake > 0 && y <= -ROOF && y >= -BED && Math.abs(x) <= lake && Math.abs(z) <= lake) {
                            world.setBlockState(p, water, quiet);
                        } else if (!(y >= floor && y < floor + CAVE_HIGH && x >= -4 && x <= CAVE_TOWARD && Math.abs(z) <= CAVE_ALONG)) {
                            world.setBlockState(p, stone, quiet);
                        }
                    }
                    BlockPos frame = o.add(0, floor, -1);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o.add(begin), new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    for (int slot = 1; slot <= 3; slot++) f.player().getInventory().setStack(slot, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0].add(begin)), "On the ground"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Not by the portal by the watch's end: over it at " + over[0] + "; " + trace);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos at = player.getBlockPos().subtract(origin[0]);
                    double across = Math.hypot(at.getX(), at.getZ());
                    if (!through && over[0] < 0 && across <= StrongholdLeg.PORTAL_BELOW_ACROSS) over[0] = ticks[0];
                    if (!through && over[0] >= 0) furthest[0] = Math.max(furthest[0], (int) across);
                    if (ticks[0]++ % 500 == 0 && !through) trace.append(ticks[0] - 1).append(": ").append(at.toShortString()).append(' ')
                            .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    context.assertTrue(ticks[0] <= WATCH && (through || at.getY() <= floor + 2 && across <= 8), "By the portal, " + UNDER + " down, in " + WATCH
                            + " ticks: over it at " + over[0] + ", then as far off as " + furthest[0] + "; " + trace);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("ROUND {} by its portal in {} ticks, over it at {}, then as far off as {}", name, ticks[0], over[0], furthest[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
