package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** F-25c4et: its head under and rock over it, it goes to air it knows before it digs. Every scene here is STAGED. */
public final class NativeAirFirstGameTests implements FabricGameTest {
    private static final int R = 9;

    /**
     * STAGED as e40c13's 31102026 Kindred drowned twice at 12, 61, 150: under an overhang of sandstone two over its feet, the
     * open water it dropped in at three blocks back and in plain sight, no pickaxe. Its head out within 200 ticks, and alive
     * and never under a third of its breath through 900.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "airOverhang", tickLimit = 1500)
    public void underAnOverhangItGoesBackToTheOpenWaterBeforeItDigs(TestContext context) {
        run(context, "Overhang", NativeAirFirstGameTests::overhang, List.of(new BlockPos(0, -1, 0)), 300, 200, 900, 100, null);
    }

    /**
     * STAGED: carried from open water down and round a corner of a flooded tunnel, a block a tick as a current would, its air
     * nine blocks back and out of sight, rock all round. Its head out within 260 ticks, and never under a third of its breath.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "airRemembered", tickLimit = 1200)
    public void roundACornerItGoesBackToTheAirItHadThoughItSeesNone(TestContext context) {
        run(context, "Remembered", NativeAirFirstGameTests::corner, List.of(new BlockPos(0, 0, 0), new BlockPos(0, -1, 0), new BlockPos(0, -2, 0),
                new BlockPos(0, -3, 0), new BlockPos(0, -3, 1), new BlockPos(0, -3, 2), new BlockPos(0, -3, 3), new BlockPos(1, -3, 3),
                new BlockPos(2, -3, 3), new BlockPos(3, -3, 3)), 300, 260, 300, 100, null);
    }

    /**
     * STAGED: the same tunnel, but set down in it with no memory of any air: the open water round the corner it has neither seen
     * nor swum through is not what it goes to. A roof of dirt over it, air above that: standing on the bottom, a block it can
     * dig by hand in a breath, it does. Its head out within 260 ticks, by the roof.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "airUnseen", tickLimit = 1200)
    public void withAirItHasNotSeenRoundTheCornerItDigsTheRoofItCan(TestContext context) {
        run(context, "Unseen", (world, o) -> {
            corner(world, o);
            world.setBlockState(o.add(3, -1, 3), Blocks.DIRT.getDefaultState());
            for (int y = 0; y <= 4; y++) world.setBlockState(o.add(3, y, 3), Blocks.AIR.getDefaultState());
        }, List.of(new BlockPos(3, -3, 3)), 300, 260, 300, 0, new BlockPos(3, -1, 3));
    }

    /**
     * STAGED: carried 21 blocks through a flooded tunnel, 140 ticks of breath left: the air it had is further than that swims,
     * the roof of dirt over the tunnel's last four is not, its feet on the bottom. Its head out within 135 ticks, which the way
     * back takes far longer than.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "airTooFar", tickLimit = 1200)
    public void withItsAirTooFarBackForItsBreathItDigsTheRoofItCan(TestContext context) {
        run(context, "TooFar", (world, o) -> {
            well(world, o);
            for (BlockPos at : LONG.subList(4, LONG.size())) flood(world, o.add(at));
            for (int z = 3; z <= 6; z++) {
                world.setBlockState(o.add(7, -1, z), Blocks.DIRT.getDefaultState());
                for (int y = 0; y <= 4; y++) world.setBlockState(o.add(7, y, z), Blocks.AIR.getDefaultState());
            }
        }, LONG, 140, 135, 300, 0, null);
    }

    /**
     * STAGED: its air ten blocks back, and the way there two down first, under a sill, and then up a well; breath for that swim and 25
     * ticks more, no more. Its head out before its breath is gone: a swim for air is not refused for the breath it wants (the lead's
     * reading of 84c59443).
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "airUnderSill", tickLimit = 1200)
    public void withItsAirUnderASillItSwimsDownForItOnTheBreathItHas(TestContext context) {
        run(context, "Sill", (world, o) -> {
            fill(world, o, Blocks.STONE);
            for (int y = -5; y <= -1; y++) world.setBlockState(o.up(y), Blocks.WATER.getDefaultState());
            for (int y = 0; y <= 8; y++) world.setBlockState(o.up(y), Blocks.AIR.getDefaultState());
            for (int z = 1; z <= 3; z++) flood(world, o.add(0, -5, z));
            for (int z = 3; z <= 4; z++) flood(world, o.add(0, -3, z));
        }, List.of(new BlockPos(0, -1, 0), new BlockPos(0, -2, 0), new BlockPos(0, -3, 0), new BlockPos(0, -4, 0), new BlockPos(0, -5, 0), new BlockPos(0, -5, 1),
                new BlockPos(0, -5, 2), new BlockPos(0, -5, 3), new BlockPos(0, -4, 3), new BlockPos(0, -3, 3), new BlockPos(0, -3, 4)), 145, 200, 300, 0, null);
    }

    /**
     * STAGED: under the overhang again, 280 ticks of breath, a swim for its air already given and its time gone, as when the walk it was
     * on carried it past (the overhang's case, one run in some thirty). No dig there is within its breath, so it swims for the air it
     * knows all the same: its head out within 100 ticks, not dug at sandstone by hand for 2,000.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "airSpent", tickLimit = 900)
    public void withItsSwimsTimeGoneAndNoDigInReachItSwimsAllTheSame(TestContext context) {
        run(context, "Spent", NativeAirFirstGameTests::overhang, List.of(new BlockPos(0, 0, -2), new BlockPos(0, -1, -2), new BlockPos(0, -1, -1), new BlockPos(0, -1, 0),
                new BlockPos(0, -1, 1)), 280, 100, 150, 100, null);
    }

    /** Down the well, seven south, seven east and four back north. */
    private static final List<BlockPos> LONG = longWay();

    private static List<BlockPos> longWay() {
        var way = new java.util.ArrayList<BlockPos>();
        for (int y = 0; y >= -3; y--) way.add(new BlockPos(0, y, 0));
        for (int z = 1; z <= 7; z++) way.add(new BlockPos(0, -3, z));
        for (int x = 1; x <= 7; x++) way.add(new BlockPos(x, -3, 7));
        for (int z = 6; z >= 3; z--) way.add(new BlockPos(7, -3, z));
        return List.copyOf(way);
    }

    private interface Scene { void build(ServerWorld world, BlockPos o); }

    /** Water five deep under rock whose underside is a block over the water, open to the sky from two north of {@code o} on. */
    private static void overhang(ServerWorld world, BlockPos o) {
        fill(world, o, Blocks.SANDSTONE);
        for (int x = -3; x <= 5; x++) for (int z = -5; z <= 1; z++) {
            for (int y = -4; y <= 0; y++) world.setBlockState(o.add(x, y, z), Blocks.WATER.getDefaultState());
            if (z <= -2) for (int y = 1; y <= 8; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
        }
    }

    /** A well of open water at {@code o}, and from its foot a flooded tunnel two high, south and then east. */
    private static void corner(ServerWorld world, BlockPos o) {
        well(world, o);
        for (BlockPos at : List.of(new BlockPos(0, -3, 1), new BlockPos(0, -3, 2), new BlockPos(0, -3, 3), new BlockPos(1, -3, 3), new BlockPos(2, -3, 3), new BlockPos(3, -3, 3))) flood(world, o.add(at));
    }

    /** A well of water four deep in solid rock, open over it. */
    private static void well(ServerWorld world, BlockPos o) {
        fill(world, o, Blocks.STONE);
        for (int y = -3; y <= 0; y++) world.setBlockState(o.up(y), Blocks.WATER.getDefaultState());
        for (int y = 1; y <= 8; y++) world.setBlockState(o.up(y), Blocks.AIR.getDefaultState());
    }

    private static void flood(ServerWorld world, BlockPos at) {
        world.setBlockState(at, Blocks.WATER.getDefaultState());
        world.setBlockState(at.up(), Blocks.WATER.getDefaultState());
    }

    private static void fill(ServerWorld world, BlockPos o, Block block) {
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -7; y <= 8; y++) world.setBlockState(o.add(x, y, z), block.getDefaultState());
    }

    /** Set in the scene cell by cell along {@code way}, its goal then begun: its head out by {@code out}, alive to {@code end}. */
    private static void run(TestContext context, String name, Scene scene, List<BlockPos> way, int breath, int out, int end, int leastAir, BlockPos dug) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 700);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 12, 40));
        int[] n = {0, -1, 300};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Diver"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, o.add(-R, -7, -R), o.add(R, 8, R));
                    FixtureGround.simulated(context, o.add(-R, -7, -R), o.add(R, -7, R));
                    PortalRunCampaign.airSearchWorstNanos = 0;
                    scene.build(context.getWorld(), o);
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.BONE, 3));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    set(player, o.add(way.getFirst()));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    // Along the way it is carried, a block a tick; its first cell for a few, its head out where that is open.
                    int step = Math.max(0, n[0]++ - 5);
                    set(player, o.add(way.get(Math.min(step, way.size() - 1))));
                    context.assertTrue(step >= way.size() - 1 && player.isSubmergedInWater(), "Not there yet");
                    player.setAir(breath);
                    // A swim begun as it was carried, with breath for it then, is let end first: a step running is not replaced.
                    String doing = String.valueOf(f.runtime.nativeActivityStatus(Actor.console(), f.id));
                    context.assertTrue(breath == player.getMaxAir() || !doing.contains("native_goto") || step > way.size() + 200, "Its swim not over yet: " + doing);
                    n[0] = 0;
                    if (name.equals("Spent")) {
                        f.runtime.interruptForFixtures(f.id, "its swim's time gone"); // The plan's next choice alone, no swim under way.
                        f.runtime.campaignForTest(f.id).swimSpentForTest(4);
                    }
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "Drowned or gone: " + seen);
                    n[0]++;
                    n[2] = Math.min(n[2], player.getAir());
                    if (n[1] < 0 && !player.isSubmergedInWater()) n[1] = n[0];
                    var bots = f.runtime.panelBots(Actor.console());
                    if (n[0] % 40 == 1) seen.append(n[0]).append(": ").append(bots.isEmpty() ? "" : bots.getFirst().goalProgress()).append(" @ ")
                            .append(player.getBlockPos().subtract(o).toShortString()).append(" air ").append(player.getAir()).append("; ");
                    context.assertTrue(n[2] >= leastAir, "Down to " + n[2] + " air: " + seen);
                    context.assertTrue(n[1] >= 0 || n[0] <= out, "Its head still under after " + out + " ticks: " + seen);
                    context.assertTrue(n[1] >= 0 && n[0] >= end, "Watching");
                    if (dug != null) context.assertTrue(context.getWorld().getBlockState(o.add(dug)).isAir(), "Out by another way than the roof: " + seen);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("F-25c4et {}: head out after {} ticks, least air {}, its longest look for air {} us", name, n[1], n[2],
                            PortalRunCampaign.airSearchWorstNanos / 1000);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void set(net.minecraft.server.network.ServerPlayerEntity player, BlockPos at) {
        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
        player.setVelocity(Vec3d.ZERO);
    }
}
