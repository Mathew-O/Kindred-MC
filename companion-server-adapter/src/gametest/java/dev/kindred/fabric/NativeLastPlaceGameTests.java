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
     * The same, a danger marked right below its place for {@value #LAPSE} ticks (as a death there marks one, F-25c6k20) and rock it cannot dig {@value #NEAR} off on every side,
     * so no way aside: refused for that first, and dug from there once it has lapsed. A place is used up by a dig refused for good only (the lead's review).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lastPlaceDanger", tickLimit = WATCH + 200)
    public void overADangerItDigsThereOnceThatHasLapsed(TestContext context) { run(context, "Lastdanger", false); }

    private static final int LAPSE = 1200, NEAR = 10;

    /**
     * A guard, water all the way across {@value #SHEET} below the pocket, three deep: it tries it, meets the water and marks it, and does not try there again. It
     * is alive at the watch's end, never in the water, and has let none of it out.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lastPlaceWet", tickLimit = WATCH + 200)
    public void overWaterItTriesOnceAPlaceAndLetsNoneOfItIn(TestContext context) { run(context, "Lastwet", true); }

    /** tenR6's ground, west, low and north corner and how far it goes, and the cells of its circle, its marks and its portal. */
    private static final int X0 = -26, Y0 = -60, Z0 = 41, NX = 42, NY = 126, NZ = 42, DEEP = 8000;
    private static final String GROUND = "/fixtures/ten-707-circle";
    private static final BlockPos CIRCLE = new BlockPos(-5, 53, 62), MARK = new BlockPos(-12, 58, 62), OTHER = new BlockPos(18, 58, 76), PORTAL = new BlockPos(-5, -53, 62);

    /**
     * tenR6's own ground, from the world kept of it at tick 24,000 (`707-shaft/circle-tenR6` on CI SPEED's data branch), the portal in it: x -26 to 15, y -60 to 65, z 41 to 82.
     * It stands where it circled, with the marks and the used-up starts of then. STAGED: its bag is the fixtures' kit. At its portal's level, 106 below, within {@value #DEEP} ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lastPlaceTenR6", tickLimit = DEEP + 200)
    public void whereItCircledOver707sPortalItDigsDownToIt(TestContext context) {
        String name = "Circled";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, DEEP + 100);
        var lines = new java.util.concurrent.CopyOnWriteArrayList<String>();
        NativeUnderSnowGameTests.listen(context, name + " dig down to the portal: no farther start left", lines);
        BlockPos[] shift = new BlockPos[1];
        int[] ticks = new int[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    // Far off the test grid, the run's own heights kept.
                    BlockPos s = shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - X0, 0, (p.getZ() >> 4 << 4) - Z0);
                    lay(context, s);
                    BlockPos frame = PORTAL.add(s).east().down();
                    NativeSealedPortalGameTests.stage(context, f, CIRCLE.add(s), new PortalRunCampaign.PortalSite(frame, Direction.WEST, Direction.NORTH, frame.west().south()));
                    for (int slot : new int[] {1, 2, 20}) f.player().getInventory().setStack(slot, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(CIRCLE.add(shift[0])), "Where it circled"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).stronghold().farStartsSpentForTest(World.OVERWORLD, PORTAL.add(shift[0]), java.util.List.of(MARK.add(shift[0]), OTHER.add(shift[0])));
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    ticks[0]++;
                    context.assertTrue(player != null, "Not at the portal's level by the watch's end; " + lines);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos off = player.getBlockPos().subtract(PORTAL.add(shift[0]));
                    context.assertTrue(through || off.getY() <= 1 && Math.hypot(off.getX(), off.getZ()) <= 8, "Down at its portal's level in " + DEEP + " ticks: now " + off.toShortString()
                            + " from it, " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; " + lines);
                    KindredMod.LOGGER.info("LASTPLACE {} at its portal's level in {} ticks; tries {}", name, ticks[0], lines);
                    context.assertTrue(!lines.isEmpty(), "STAGING: by a dig from where it stood, with no start left");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void lay(TestContext context, BlockPos shift) {
        var world = context.getWorld();
        int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
        BlockPos min = new BlockPos(X0, Y0, Z0).add(shift), max = min.add(NX - 1, NY - 1, NZ - 1);
        for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) world.setChunkForced(x, z, true);
        FixtureGround.whenDone(context, () -> {
            for (BlockPos p : BlockPos.iterate(min, max)) if (!world.getBlockState(p).isAir()) world.setBlockState(p, Blocks.AIR.getDefaultState(), quiet);
            for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) world.setChunkForced(x, z, false);
        });
        try (var names = NativeLastPlaceGameTests.class.getResourceAsStream(GROUND + ".txt");
             var cells = new java.util.zip.InflaterInputStream(NativeLastPlaceGameTests.class.getResourceAsStream(GROUND + ".bin"))) {
            var states = new String(names.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().map(NativeDeepWalkGameTests::state).toArray(net.minecraft.block.BlockState[]::new);
            byte[] b = cells.readAllBytes();
            int i = 0;
            for (int y = 0; y < NY; y++) for (int z = 0; z < NZ; z++) for (int x = 0; x < NX; x++, i += 2) {
                world.setBlockState(min.add(x, y, z), states[(b[i] & 255) << 8 | b[i + 1] & 255], quiet);
            }
        } catch (java.io.IOException failed) {
            throw new AssertionError("The recorded ground could not be read", failed);
        }
    }

    private static void run(TestContext context, String name, boolean wet) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        var lines = new java.util.concurrent.CopyOnWriteArrayList<String>();
        NativeUnderSnowGameTests.listen(context, name + " dig down to the portal: no farther start left", lines);
        boolean danger = name.equals("Lastdanger");
        var held = new java.util.concurrent.CopyOnWriteArrayList<String>();
        if (danger) NativeUnderSnowGameTests.listen(context, name + " dig down to the portal: danger below at", held);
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
                        shell |= danger && Math.max(Math.abs(d.getX()), Math.abs(d.getZ())) == NEAR && d.getY() > 6 - UNDER;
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
                    // From the server's own clock: its campaign's stands at 0 until its first tick, and late in a whole run a mark by that one had lapsed before it began.
                    var campaign = f.runtime.campaignForTest(f.id);
                    if (danger) campaign.markDangerForTest(at[0].down(5), context.getWorld().getServer().getTicks() + LAPSE - campaign.lastTick());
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
                        context.assertTrue(danger ? held.stream().anyMatch(l -> l.contains("no way aside")) && lines.size() >= 2 : lines.size() == 1, danger ? "STAGING: refused for the danger first, then asked again: " + held + lines
                                : "By one such try: " + lines);
                    } else {
                        context.assertTrue(ticks[0] >= WATCH, "Watching on: " + ticks[0]);
                        var campaign = f.runtime.campaignForTest(f.id);
                        long now = wetCells(context.getWorld(), ends[0], ends[1]);
                        if (!said[0]) KindredMod.LOGGER.info("LASTPLACE {} watched {} ticks: at {} from its pocket, health {}, {} mark(s) more, wet cells {} of {}, in the water {}; tries {}", name, ticks[0],
                                player.getBlockPos().subtract(at[0]).toShortString(), player.getHealth(), campaign.waterMarks().size() - marks[0], now, water[0], swum[0], lines);
                        said[0] = true;
                        context.assertTrue(!lines.isEmpty(), "It tried from where it stood");
                        context.assertTrue(campaign.waterMarks().size() > marks[0], "The water it met marked");
                        // A dig left for something else does not use its place up, so it may be asked near there again; one refused does.
                        var tried = campaign.stronghold().lastTriedForTest();
                        context.assertTrue(!tried.isEmpty() && tried.size() <= dev.kindred.core.route.WaterMarks.LAST_TRIES && lines.size() <= 2 * tried.size() + 2, "A place or more used up, six at most, and the asking "
                                + "does not run on: " + tried.size() + " used up, asked " + lines.size() + " times");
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

    private static long wetCells(World world, BlockPos low, BlockPos top) {
        long n = 0;
        for (BlockPos cell : BlockPos.iterate(low, top)) if (world.getFluidState(cell).isIn(FluidTags.WATER)) n++;
        return n;
    }
}
