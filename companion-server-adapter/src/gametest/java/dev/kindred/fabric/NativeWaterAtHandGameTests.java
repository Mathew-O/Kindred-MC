package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.guide.Objective;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: below ground at night, a player with everything for its spare pickaxe makes it at its table, and does not
 * tunnel about for water because a lake it must leave for the morning lies overhead.
 *
 * Technical: F-25c4fe, STAGED from e40c14's 606 Sol. The criteria are in F-25c4fe's evidence, committed before this class: a
 * tunnel in stone, a table beside its west end, the makings in hand, the water one it knows from before.
 */
public final class NativeWaterAtHandGameTests implements FabricGameTest {
    static final int NIGHT_WATCH = 1200, DAY_WATCH = 200;
    private enum Water { LAKE, POOL }
    /** What a case passes on: a second pickaxe; its bucket filled before one; or gone for the lake, with none by the watch's end. */
    private enum Passes { PICKAXE, FILLED, GONE_FOR_IT }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "waterAtHandLake", tickLimit = NIGHT_WATCH + 900)
    public void underALakeAtNightItMakesItsSparePickaxe(TestContext context) {
        run(context, "Lakebelow", Water.LAKE, true, 8, NIGHT_WATCH, Passes.PICKAXE);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "waterAtHandPool", tickLimit = NIGHT_WATCH + 900)
    public void byAPoolBelowGroundAtNightItFillsItsBucketFirst(TestContext context) {
        run(context, "Poolside", Water.POOL, true, 4, NIGHT_WATCH, Passes.FILLED);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "waterAtHandDay", tickLimit = DAY_WATCH + 900)
    public void underALakeByDayItGoesForTheWaterFirst(TestContext context) {
        run(context, "Daybelow", Water.LAKE, false, 4, DAY_WATCH, Passes.GONE_FOR_IT);
    }

    private static void run(TestContext context, String name, Water water, boolean night, int from, int watch, Passes passes) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 600);
        BlockPos[] origin = new BlockPos[1];
        long[] roofLaid = {0};
        int[] ticks = {0}, pickaxeAt = {-1}, waterAt = {-1}, goneAt = {-1};
        StringBuilder trail = new StringBuilder();
        String[] last = {""}, summary = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    scene(context, f, origin, water, from);
                    roofLaid[0] = context.getTick();
                })
                // Its rock is laid high in the open air. Till the light under it is worked out its tunnel counts as under the sky, and it
                // walks to the water it would climb to (F-22c234).
                .createAndAdd(() -> FixtureGround.roofed(context, origin[0].east(from).up(), roofLaid[0]))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.isOnGround() && player.getBlockPos().equals(origin[0].east(from)), "In its tunnel");
                    context.getWorld().setTimeOfDay(night ? 18000 : 1000);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    // STAGED: the trip's own gathering given up, as e40c14's Sol had it; the End fight's bucket still wanted.
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.followUps().end(Objective.NETHER_TRIP, player, "STAGED: the trip's gathering given up");
                    campaign.placedWorkstation(table(origin[0]));
                    // STAGED: water it knows from before, its world named first, or its first look round forgets it.
                    campaign.knowledge().in(context.getWorld().getRegistryKey().getValue().toString());
                    for (BlockPos at : water(origin[0], water)) campaign.knowledge().remember(WorldKnowledge.Kind.WATER, at);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(night ? 18000 : 1000);
                    ticks[0]++;
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (!progress.equals(last[0]) && trail.length() < 1200) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(" x").append(player.getBlockX() - origin[0].getX()).append(' ').append(progress).append(';');
                    }
                    if (goneAt[0] < 0 && progress.contains("toward water at")) goneAt[0] = ticks[0];
                    if (pickaxeAt[0] < 0 && pickaxes(player) >= 2) pickaxeAt[0] = ticks[0];
                    if (waterAt[0] < 0 && player.getInventory().count(Items.WATER_BUCKET) > 0) waterAt[0] = ticks[0];
                    context.assertTrue(pickaxeAt[0] >= 0 || passes == Passes.FILLED && waterAt[0] >= 0 || ticks[0] >= watch, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    var known = f.runtime.campaignForTest(f.id).knowledge().all(WorldKnowledge.Kind.WATER);
                    var laid = water(origin[0], water);
                    summary[0] = "second pickaxe at " + pickaxeAt[0] + ", bucket filled at " + waterAt[0] + ", gone for the water at " + goneAt[0] + "; water it knew: " + known.size()
                            + ", " + known.stream().filter(at -> !laid.contains(at)).count() + " of it not the scene's; its steps:" + trail;
                    KindredMod.LOGGER.info("Water at hand ({}): {}", name, GameTestMessages.cap(summary[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    String done = GameTestMessages.cap(summary[0]);
                    if (passes == Passes.FILLED) context.assertTrue(waterAt[0] >= 0 && pickaxeAt[0] < 0, "Its bucket filled first: " + done);
                    else if (passes == Passes.GONE_FOR_IT) context.assertTrue(goneAt[0] >= 0 && pickaxeAt[0] < 0, "Gone for the lake first, and no second pickaxe yet: " + done);
                    else context.assertTrue(pickaxeAt[0] >= 0, "A second pickaxe within " + watch + " ticks: " + done);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static int pickaxes(ServerPlayerEntity player) {
        int n = 0;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isIn(ItemTags.PICKAXES)) n += stack.getCount();
        }
        return n;
    }

    private static BlockPos table(BlockPos o) { return o.south(); }

    /** The lake's surface, one deep, 13 over the tunnel and from two west of its west end on; the pool, one below its floor. */
    private static java.util.List<BlockPos> water(BlockPos o, Water water) {
        var cells = new java.util.ArrayList<BlockPos>();
        if (water == Water.LAKE) for (int x = -9; x <= -2; x++) for (int z = -3; z <= 3; z++) cells.add(o.add(x, 13, z));
        else for (int x = -4; x <= -2; x++) for (int z = -1; z <= 1; z++) cells.add(o.add(x, -1, z));
        return cells;
    }

    private static void scene(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos[] origin, Water water, int from) {
        var world = context.getWorld();
        BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
        FixtureGround.keep(context, o.add(-12, -8, -10), o.add(18, 20, 10));
        for (int x = -12; x <= 18; x++) for (int z = -10; z <= 10; z++) for (int y = -8; y <= 20; y++) {
            world.setBlockState(o.add(x, y, z), (y <= 13 ? Blocks.STONE : Blocks.AIR).getDefaultState());
        }
        for (int x = 0; x <= 8; x++) for (int y = 0; y <= 1; y++) world.setBlockState(o.add(x, y, 0), Blocks.AIR.getDefaultState());
        world.setBlockState(table(o), Blocks.CRAFTING_TABLE.getDefaultState());
        if (water == Water.POOL) for (int x = -4; x <= -1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y <= 1; y++) {
            world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
        }
        for (BlockPos at : water(o, water)) world.setBlockState(at, Blocks.WATER.getDefaultState());
        // Its portal, lit, on the ground above.
        BlockPos frame = o.add(14, 13, -2);
        for (int a = 0; a <= 3; a++) for (int up = 0; up <= 4; up++) {
            if (a == 0 || a == 3 || up == 0 || up == 4) world.setBlockState(frame.south(a).up(up), Blocks.OBSIDIAN.getDefaultState());
        }
        var portal = Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.Z);
        for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.south(a).up(up), portal, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
        var player = f.player();
        player.refreshPositionAndAngles(o.getX() + from + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
        player.setVelocity(Vec3d.ZERO);
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
        var held = player.getInventory();
        held.clear();
        ItemStack[] kit = {new ItemStack(Items.IRON_SWORD), new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.BUCKET), new ItemStack(Items.COBBLESTONE, 64),
                new ItemStack(Items.STICK, 8), new ItemStack(Items.COOKED_BEEF, 16), new ItemStack(Items.SHIELD)};
        for (int slot = 0; slot < kit.length; slot++) held.setStack(slot, kit[slot]);
        f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
    }
}
