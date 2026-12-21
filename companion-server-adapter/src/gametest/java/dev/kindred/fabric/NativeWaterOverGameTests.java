package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.PortalRunPlanner;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player climbing up to find water, with one block of stone between it and a deep pool it has not
 * seen, does not turn away from the water when its climb comes to it; it digs on as it would, the water comes in, and it
 * fills its bucket. Hurt, or climbing for something else, it keeps away from the water as before.
 *
 * Technical, STAGED (F-25c4dz), after e40c10 505's Echo: at -88, 25, 19, one stone under source water 25 deep, its climb
 * for water turned "out from under the water" along its own level (1,567 such goal lines, 7 give-ups, one fill 40 minutes
 * later). Staged: a block of stone raised clear of the world's floor; the player in a closed pocket, its feet and head
 * cells open, one block of stone over its head; over that block a basin of source water {@value #DEEP} deep, walled in
 * stone, {@value #WIDE} by {@value #WIDE}; nothing of the water seen. The reserve-bound fixture's kit; daylight held; the
 * Nether portal goal. The climb for water does not turn away; it does not seek: the block it digs is its climb's own.
 * <ul>
 * <li>(a) The water fetch: two empty buckets, full health and air. Passes when within {@value #FILL_BY} ticks a water
 * bucket is in its inventory, the cell over its head that it broke is sealed again, and it is alive, dry in its pocket or
 * on its stair (touching no water, below the basin), with full air; and no "Get out of the water: up for air" was shown
 * after the fill. At the lead's word: fill, then seal, as a player does; never a swim up the open column.</li>
 * <li>(b) Control, the water fetch held under half health (9 of 20): for {@value #HOLD} ticks the stone over its head is
 * not broken into the water and no water enters its pocket, and a step "out from under the water" is shown.</li>
 * <li>(c) Control, a climb not the water fetch: a water bucket and an empty one, no wood, so the reserve turn's climb for
 * logs, full health and air; as (b). Not the climb for food: that is asked only under 10 health, under half, where the
 * guard alone keeps it.</li>
 * </ul>
 */
public final class NativeWaterOverGameTests implements FabricGameTest {
    /**
     * The basin's depth and width: wider than the climb's reach along under water ({@code Digger.UNDER_WATER_REACH}, 20)
     * each way from the pocket, as the water over Echo was ("too wide to get out from under"). Staging correction: at 7
     * wide, on main the climb went out from under it in three blocks, up its wall, and filled from the top.
     */
    static final int DEEP = 25, WIDE = 49;
    /** Ticks by which (a) must have filled its bucket and be out of the water with full air. */
    static final int FILL_BY = 2_400;
    /** Ticks (b) and (c) are watched for. */
    static final int HOLD = 1_200;
    /** Ticks it waits once the ground is set, for the light to settle. */
    static final int SETTLE = 60;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "waterOverFetch", tickLimit = FILL_BY + 1_000)
    public void climbingForWaterUnderAPoolItDigsOnAndFillsItsBucket(TestContext context) {
        run(context, Case.FETCH);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "waterOverHurt", tickLimit = HOLD + 1_000)
    public void hurtUnderHalfItKeepsAwayFromTheWaterAsBefore(TestContext context) {
        run(context, Case.HURT);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "waterOverLogs", tickLimit = HOLD + 1_000)
    public void climbingForLogsItKeepsAwayFromTheWaterAsBefore(TestContext context) {
        run(context, Case.LOGS);
    }

    private enum Case { FETCH, HURT, LOGS }

    private static void run(TestContext context, Case which) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] feetAt = new BlockPos[1];
        long[] built = {-1}, started = {-1}, filledAt = {-1};
        boolean[] staged = {false}, outFromUnder = {false};
        String[] broke = {null}, upForAir = {null};
        StringBuilder steps = new StringBuilder();
        String[] lastStep = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Welldigger"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos feet = feetAt[0] = f.player().getBlockPos().up(10).toImmutable();
                    BlockPos low = feet.add(-WIDE / 2 - 3, -4, -WIDE / 2 - 3), high = feet.add(WIDE / 2 + 3, DEEP + 6, WIDE / 2 + 3);
                    FixtureGround.keep(context, low, high);
                    int half = WIDE / 2;
                    for (BlockPos cell : BlockPos.iterate(low, high)) {
                        int x = cell.getX() - feet.getX(), y = cell.getY() - feet.getY(), z = cell.getZ() - feet.getZ();
                        var state = Blocks.STONE.getDefaultState();
                        if (y >= 3 && y <= DEEP + 2 && Math.abs(x) <= half && Math.abs(z) <= half) state = Blocks.WATER.getDefaultState();
                        else if (y > DEEP + 2 && Math.abs(x) <= half && Math.abs(z) <= half) state = Blocks.AIR.getDefaultState();
                        // The basin's rim level with the water: a shore a swimmer steps out onto, as a lake's is. Staging
                        // correction: a rim one block over the water held a swimmer in it, out of reach of any shore.
                        else if (y > DEEP + 2) state = Blocks.AIR.getDefaultState();
                        world.setBlockState(cell, state, net.minecraft.block.Block.NOTIFY_LISTENERS);
                    }
                    // The pocket: its feet and head cells open, one block of stone over its head, the basin over that.
                    world.setBlockState(feet, Blocks.AIR.getDefaultState());
                    world.setBlockState(feet.up(), Blocks.AIR.getDefaultState());
                    world.setTimeOfDay(1_000);
                    built[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - built[0] >= SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos feet = feetAt[0];
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
                    if (which == Case.LOGS) {
                        inventory.setStack(2, new ItemStack(Items.WATER_BUCKET));
                        inventory.setStack(6, new ItemStack(Items.BUCKET));
                    } else {
                        inventory.setStack(2, new ItemStack(Items.BUCKET, 2));
                    }
                    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 30));
                    inventory.setStack(4, new ItemStack(Items.IRON_INGOT, 2));
                    if (which != Case.HURT) inventory.setStack(5, new ItemStack(Items.BREAD, 16));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.setHealth(which == Case.HURT ? 9 : 20);
                    // (b): under half health, with no food and hungry: below 10 health with food in hand or full, it rests to
                    // heal before anything, and so never climbs at all.
                    player.getHungerManager().setFoodLevel(which == Case.HURT ? 6 : 20);
                    player.setAir(player.getMaxAir());
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 10);
                    player.setVelocity(Vec3d.ZERO);
                    world.setTimeOfDay(1_000);
                    f.runtime.campaignForTest(f.id).knowledge().scan(player);
                    started[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1_000);
                    var bots = f.runtime.panelBots(Actor.console());
                    var player = f.player();
                    context.assertTrue(!bots.isEmpty() && player != null && player.isAlive(), "Its panel and body, alive: " + steps);
                    // (b): held under half health, as staged.
                    if (which == Case.HURT && player.getHealth() > 9) player.setHealth(9);
                    String progress = bots.getFirst().goalProgress();
                    long at = context.getTick() - started[0];
                    BlockPos feet = feetAt[0];
                    if (!progress.equals(lastStep[0])) {
                        lastStep[0] = progress;
                        steps.append(" @").append(at).append(" ").append(player.getBlockPos().subtract(feet).toShortString()).append(" ").append(progress).append(";");
                    }
                    staged[0] |= switch (which) {
                        // The water fetch is its plan, latched on its own steps as they complete, not on the label a sample
                        // happens to read: on main its climb for water or its tunnel for water; with fill then seal, that
                        // climb's own first step taken by F-35g's steps ("Water over its head: open"). Measurement
                        // correction: polled, the label had already turned to "Water over its head: open" at the first sample
                        // in 1 run of 20 on the branch (run 19), every pass criterion held, the staging check alone failed.
                        case FETCH -> f.runtime.campaignForTest(f.id).completedForTest().stream().anyMatch(label ->
                                label.startsWith("Climb toward the surface for water") || label.startsWith("Water over its head: ")
                                        || label.startsWith("Tunnel for water") || label.startsWith("Fill a bucket at "));
                        case HURT -> progress.contains("Climb toward the surface");
                        case LOGS -> progress.contains(PortalRunPlanner.RESERVE_WHY);
                    };
                    outFromUnder[0] |= progress.contains("out from under the water");
                    boolean cover = world.getBlockState(feet.up(2)).isOf(Blocks.STONE);
                    boolean wet = !world.getFluidState(feet).isEmpty() || !world.getFluidState(feet.up()).isEmpty();
                    if (broke[0] == null && (!cover || wet)) broke[0] = "at " + at + " ticks: the cover " + (cover ? "stone" : "broken") + (wet ? ", water in its pocket" : "");
                    String tail = steps.length() > 1500 ? "..." + steps.substring(steps.length() - 1500) : steps.toString();
                    if (which == Case.FETCH) {
                        boolean filled = false;
                        for (int slot = 0; slot < player.getInventory().size(); slot++) filled |= player.getInventory().getStack(slot).isOf(Items.WATER_BUCKET);
                        if (filled && filledAt[0] < 0) filledAt[0] = at;
                        if (filledAt[0] >= 0 && progress.contains("Get out of the water: up for air") && upForAir[0] == null) upForAir[0] = "at " + at;
                        boolean sealed = !world.getBlockState(feet.up(2)).isAir() && world.getFluidState(feet.up(2)).isEmpty();
                        boolean dry = !player.isTouchingWater() && player.getAir() >= player.getMaxAir() && player.getBlockY() < feet.getY() + 3;
                        context.assertTrue(filled && sealed && dry || at > FILL_BY, "A water bucket, sealed again, dry below the basin at full air, or the limit: " + tail);
                    } else {
                        context.assertTrue(at > HOLD, "Watched " + HOLD + " ticks: " + tail);
                    }
                    KindredMod.LOGGER.info("Water over ({}): after {} ticks; filled at {}; broke {}; {}", which, at, filledAt[0], broke[0], tail);
                })
                .createAndAdd(() -> {
                    String tail = steps.length() > 1500 ? "..." + steps.substring(steps.length() - 1500) : steps.toString();
                    context.assertTrue(staged[0], "Staged as " + which + ": " + tail);
                    if (which == Case.FETCH) {
                        context.assertTrue(filledAt[0] >= 0 && filledAt[0] <= FILL_BY, "Its bucket filled within " + FILL_BY + " ticks: " + tail);
                        var player = f.player();
                        var world = context.getWorld();
                        BlockPos feet = feetAt[0];
                        context.assertTrue(!world.getBlockState(feet.up(2)).isAir() && world.getFluidState(feet.up(2)).isEmpty(),
                                "The cell it broke sealed again: " + world.getBlockState(feet.up(2)) + ": " + tail);
                        // Out of the water: not touching it, not only with its head above it (afloat in the pool's middle is
                        // still in the water); and in its pocket or on its stair, below the basin.
                        context.assertTrue(player.isAlive() && !player.isTouchingWater() && player.getAir() >= player.getMaxAir()
                                && player.getBlockY() < feet.getY() + 3, "Alive, dry below the basin, full air: " + tail);
                        context.assertTrue(upForAir[0] == null, "No \"up for air\" after the fill, " + upForAir[0] + ": " + tail);
                    } else {
                        context.assertTrue(broke[0] == null, "The cover over its head kept, no water in: " + broke[0] + ": " + tail);
                        context.assertTrue(outFromUnder[0], "Out from under the water, as before: " + tail);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
