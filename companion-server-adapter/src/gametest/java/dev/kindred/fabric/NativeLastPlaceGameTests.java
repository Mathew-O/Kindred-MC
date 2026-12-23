package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * In plain terms: a player over its portal, all the places it had looked for to dig from used up, digs down from where it stands instead of going round there.
 *
 * Technical: F-25c6k25, after CI SPEED's tenR6 and tenR9 (seed 707). Their digs had met a pond some 7 across from the portal's column; its mark bars a dig
 * within 24 across at any height, so in the column, 5 and 10 below it and dry down to the portal, none was tried. STAGED: a block of rock, the player in a
 * small pocket in the portal's column, a pond 7 across and 5 up from it, closed in rock; that mark and another, and every farther start used up
 * ({@link StrongholdLeg#farStartsSpentForTest}); its portal lit in a chamber {@value #UNDER} below.
 */
public final class NativeLastPlaceGameTests implements FabricGameTest {
    private static final int UNDER = 40, WATCH = 5000, OUT = 18, SHEET = 8;

    /** Dry below: at its portal's level within {@value #WATCH} ticks. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lastPlaceDry", tickLimit = WATCH + 200)
    public void withNoStartLeftItDigsDownFromUnderTheWater(TestContext context) { run(context, "Lastplace", false); }

    /**
     * A guard, water all the way across {@value #SHEET} below the pocket, three deep: it tries it, meets the water and marks it, and does not try there again. It
     * is alive at the watch's end, never in the water, and has let none of it out.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lastPlaceWet", tickLimit = WATCH + 200)
    public void overWaterItTriesOnceAPlaceAndLetsNoneOfItIn(TestContext context) { run(context, "Lastwet", true); }

    private static void run(TestContext context, String name, boolean wet) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        var lines = new java.util.concurrent.CopyOnWriteArrayList<String>();
        NativeUnderSnowGameTests.listen(context, name + " dig down to the portal: no farther start left", lines);
        BlockPos[] at = new BlockPos[1], foot = new BlockPos[1], ends = new BlockPos[2];
        int[] ticks = new int[1], marks = new int[1];
        long[] water = new long[1];
        boolean[] swum = new boolean[1], said = new boolean[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos p = f.player().getBlockPos();
                    // Far off the test grid: its chunks are let go at the end, and the grid's own must not be.
                    BlockPos o = at[0] = new BlockPos((p.getX() >> 4 << 4) + 4008, 40, (p.getZ() >> 4 << 4) + 8);
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    BlockPos low = ends[0] = o.add(-OUT, -UNDER - 4, -OUT), top = ends[1] = o.add(OUT, 20, OUT);
                    for (int x = low.getX() >> 4; x <= top.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= top.getZ() >> 4; z++) world.setChunkForced(x, z, true);
                    FixtureGround.whenDone(context, () -> {
                        for (BlockPos cell : BlockPos.iterate(low, top)) if (!world.getBlockState(cell).isAir()) world.setBlockState(cell, Blocks.AIR.getDefaultState(), quiet);
                        for (int x = low.getX() >> 4; x <= top.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= top.getZ() >> 4; z++) world.setChunkForced(x, z, false);
                    });
                    for (BlockPos cell : BlockPos.iterate(low, top)) {
                        BlockPos d = cell.subtract(o);
                        boolean pocket = Math.abs(d.getX()) <= 1 && Math.abs(d.getZ()) <= 1 && d.getY() >= 0 && d.getY() <= 2;
                        boolean pond = d.getX() >= -12 && d.getX() <= -8 && Math.abs(d.getZ()) <= 3 && d.getY() >= 3 && d.getY() <= 5;
                        boolean sheet = wet && d.getY() <= -SHEET && d.getY() > -SHEET - 3 && Math.max(Math.abs(d.getX()), Math.abs(d.getZ())) < OUT;
                        boolean shell = Math.max(Math.abs(d.getX()), Math.abs(d.getZ())) == OUT || d.getY() == -UNDER - 4 || d.getY() == 20;
                        world.setBlockState(cell, (pocket ? Blocks.AIR : pond || sheet ? Blocks.WATER : shell ? Blocks.BEDROCK : Blocks.STONE).getDefaultState(), quiet);
                    }
                    BlockPos frame = o.add(0, -UNDER, -1);
                    for (BlockPos cell : BlockPos.iterate(frame.add(-2, 1, -1), frame.add(2, 4, 4))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    foot[0] = frame.south().up();
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    for (int slot : new int[] {1, 2, 20}) f.player().getInventory().setStack(slot, new ItemStack(Items.IRON_PICKAXE));
                    water[0] = wetCells(world, low, top);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "In its pocket"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).stronghold().farStartsSpentForTest(World.OVERWORLD, foot[0], java.util.List.of(at[0].add(-7, 5, 0), at[0].add(23, 5, 14)));
                    marks[0] = f.runtime.campaignForTest(f.id).waterMarks().size();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    ticks[0]++;
                    context.assertTrue(player != null, "Not at the portal's level by the watch's end; " + lines);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    swum[0] |= !through && player.isTouchingWater();
                    BlockPos off = player.getBlockPos().subtract(foot[0]);
                    if (!wet) {
                        context.assertTrue(through || off.getY() <= 1 && Math.hypot(off.getX(), off.getZ()) <= 8, "Down at its portal's level in " + WATCH + " ticks: now " + off.toShortString()
                                + " from it, " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; " + lines);
                        KindredMod.LOGGER.info("LASTPLACE {} at its portal's level in {} ticks; tries {}", name, ticks[0], lines);
                        context.assertTrue(lines.size() == 1, "By one such try: " + lines);
                    } else {
                        context.assertTrue(ticks[0] >= WATCH, "Watching on: " + ticks[0]);
                        var campaign = f.runtime.campaignForTest(f.id);
                        long now = wetCells(context.getWorld(), ends[0], ends[1]);
                        if (!said[0]) KindredMod.LOGGER.info("LASTPLACE {} watched {} ticks: at {} from its pocket, health {}, {} mark(s) more, wet cells {} of {}, in the water {}; tries {}", name, ticks[0],
                                player.getBlockPos().subtract(at[0]).toShortString(), player.getHealth(), campaign.waterMarks().size() - marks[0], now, water[0], swum[0], lines);
                        said[0] = true;
                        context.assertTrue(!lines.isEmpty(), "It tried from where it stood");
                        context.assertTrue(campaign.waterMarks().size() > marks[0], "The water it met marked");
                        var tried = lines.stream().map(NativeLastPlaceGameTests::place).toList();
                        for (int i = 0; i < tried.size(); i++) for (int j = 0; j < i; j++) {
                            context.assertTrue(!tried.get(i).isWithinDistance(tried.get(j), 7.99), "Never twice in one place: " + tried.get(j) + " and " + tried.get(i));
                        }
                        context.assertTrue(!through && player.isAlive() && !swum[0], "Alive, and never in the water: health " + player.getHealth() + ", in it " + swum[0]);
                        context.assertTrue(now == water[0], "None of the water let out or in: " + now + " wet cells of " + water[0]);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static final java.util.regex.Pattern PLACE = java.util.regex.Pattern.compile("where it stands, (-?\\d+), (-?\\d+), (-?\\d+), ");

    private static BlockPos place(String line) {
        var m = PLACE.matcher(line);
        if (!m.find()) throw new AssertionError(line);
        return new BlockPos(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
    }

    private static long wetCells(World world, BlockPos low, BlockPos top) {
        long n = 0;
        for (BlockPos cell : BlockPos.iterate(low, top)) if (world.getFluidState(cell).isIn(FluidTags.WATER)) n++;
        return n;
    }
}
