package dev.kindred.fabric;

import dev.kindred.core.Actor;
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

import java.util.Map;

/**
 * Inside a wall in deep water, it digs out before it goes up for air (F-25c4ed).
 *
 * The death: gate scene `e40a15-dbf4e5c-8675309-echo-87839` (main's own: gate runs 50917651107 and 50867719103, at ticks
 * 615, 655 and 758, y -52). On "Cast the portal frame from lava and water" it dug down beside a pocket of flowing water,
 * mined a coal ore with gravel over it, and the gravel came down into the cell its eyes reached: "Mine coal ore ...
 * CANCELLED: Stuck in a wall; dig out first", then "Dig out of the wall at ... CANCELLED: In deep water; up for air first",
 * then "in deep water with no way out it can reach", and it suffocated. The kept world (run 50867719103, run 2) shows water
 * at its feet and head and gravel in the cells beside it. `PortalRunCampaign.stopFor` let the dig-out past its wall rule
 * and stopped it at its deep-water rule, whose exemptions are the walk, the climb, the gather, the bucket and the fight.
 */
public final class NativeWallInWaterGameTests implements FabricGameTest {

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        var bots = f.runtime.panelBots(Actor.console());
        return bots.isEmpty() ? "stopped" : bots.getFirst().goalProgress();
    }

    /** A block of stone 17 by 17 round {@code o}, from 3 under it to 12 over, air above. */
    private static void stone(TestContext context, BlockPos o) {
        var world = context.getWorld();
        FixtureGround.keep(context, o.add(-8, -3, -8), o.add(8, 16, 8));
        FixtureGround.simulated(context, o.add(-8, -3, -8), o.add(8, -3, 8));
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) for (int y = -3; y <= 16; y++) {
            world.setBlockState(o.add(x, y, z), (y <= 12 ? Blocks.STONE : Blocks.AIR).getDefaultState());
        }
    }

    private static void kit(net.minecraft.server.network.ServerPlayerEntity player) {
        var inventory = player.getInventory();
        inventory.clear();
        for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
        inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
        inventory.setStack(1, new ItemStack(Items.BREAD, 8));
        inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 16));
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    /**
     * STAGED, the wall and the water, not the failure: a shaft one wide and four deep in the stone, full of water, open to the
     * sky over it; gravel in the cell north of its head, on stone; the player at the shaft's bottom 0.36 north of its cell's
     * middle, its eyes in the gravel, under water; a stone pickaxe and food, full health; daylight held. Passes once the same
     * body has been out of the wall and alive for forty ticks, within 400; a death fails it.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wallInWater", tickLimit = 800)
    public void insideAWallUnderWaterItDigsOutBeforeAir(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        int[] watched = new int[1], out = new int[1];
        net.minecraft.server.network.ServerPlayerEntity[] held = new net.minecraft.server.network.ServerPlayerEntity[1];
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Walled"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    stone(context, o);
                    // The shaft, open to the sky over the stone's top (y 12), full of water from its bottom to y 3.
                    for (int y = 0; y <= 12; y++) world.setBlockState(o.up(y), (y <= 3 ? Blocks.WATER : Blocks.AIR).getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.14, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    kit(player);
                })
                .createAndAdd(() -> {
                    // The gravel beside its head, on stone, its eyes in it: as 87839's came down from over the coal it mined.
                    var world = context.getWorld();
                    held[0] = f.player();
                    world.setBlockState(o.north().up(1), Blocks.GRAVEL.getDefaultState());
                    context.assertTrue(f.player().isInsideWall(), "Its eyes in the gravel");
                    context.assertTrue(PlayerRuntime.inDeepWater(f.player()), "In deep water");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = held[0];
                    String progress = progress(f);
                    if (watched[0]++ % 20 == 0) seen.append(watched[0]).append(": ").append(progress).append("; ");
                    context.assertTrue(player.isAlive() && !player.isRemoved() && f.player() == player, "It died in the wall: " + seen);
                    context.assertTrue(watched[0] <= 400, "Still in the wall after 400 ticks: " + seen + " now " + progress);
                    out[0] = player.isInsideWall() ? 0 : out[0] + 1;
                    context.assertTrue(out[0] >= 40, "Not out of the wall for long enough yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Wall in water: out after {} ticks; {}", watched[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * NATURAL, the geometry only (kept only if main fails it 7 of 10, at the lead's word): the player standing in flowing
     * water at the bottom of a pit, a coal ore beside its feet with two of gravel over it and stone over those; its own
     * mine of the coal brings the gravel down. Passes when it has the coal and has been alive and out of any wall for
     * forty ticks, within 1200; a death fails it.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wallInWaterNatural", tickLimit = 1600)
    public void miningCoalUnderGravelBesideWaterItDoesNotSuffocate(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        int[] watched = new int[1], out = new int[1];
        net.minecraft.server.network.ServerPlayerEntity[] held = new net.minecraft.server.network.ServerPlayerEntity[1];
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Collier"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    stone(context, o);
                    // A pit two wide, open to the sky, its floor at o: the player's cell and the one west of it, water flowing
                    // in from a source west of that.
                    for (int y = 0; y <= 12; y++) {
                        world.setBlockState(o.up(y), Blocks.AIR.getDefaultState());
                        world.setBlockState(o.west().up(y), Blocks.AIR.getDefaultState());
                    }
                    world.setBlockState(o.west(2), Blocks.WATER.getDefaultState());
                    // The coal ore east of its feet, two of gravel over it, stone over those.
                    world.setBlockState(o.east(), Blocks.COAL_ORE.getDefaultState());
                    world.setBlockState(o.east().up(1), Blocks.GRAVEL.getDefaultState());
                    world.setBlockState(o.east().up(2), Blocks.GRAVEL.getDefaultState());
                    var player = f.player();
                    held[0] = player;
                    player.refreshPositionAndAngles(o.getX() + 0.8, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    kit(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = held[0];
                    String progress = progress(f);
                    if (watched[0]++ % 20 == 0) seen.append(watched[0]).append(": ").append(progress).append("; ");
                    context.assertTrue(player.isAlive() && !player.isRemoved() && f.player() == player, "It died: " + seen);
                    context.assertTrue(watched[0] <= 1200, "No coal, or still in a wall, after 1200 ticks: " + seen + " now " + progress);
                    out[0] = player.isInsideWall() ? 0 : out[0] + 1;
                    context.assertTrue(player.getInventory().count(Items.COAL) >= 1 && out[0] >= 40, "The coal, out of any wall, not yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Wall in water, natural: done after {} ticks; {}", watched[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * CONTROL: in deep water and not inside a wall, a break is still stopped for air: the exemption is the dig-out's alone.
     * The player under water in the same shaft, nothing in its way; `stopFor` asked of a running "Clear the way to ..." break
     * at full breath (not a gather: stopped), then of a "Mine ..." gather short of breath (stopped, as gathers are below
     * two thirds of their air).
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wallInWaterControl", tickLimit = 400)
    public void inDeepWaterOutOfAnyWallAPlainBreakIsStillStoppedForAir(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Diver"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    stone(context, o);
                    for (int y = 0; y <= 12; y++) world.setBlockState(o.up(y), (y <= 3 ? Blocks.WATER : Blocks.AIR).getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    kit(player);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(!player.isInsideWall() && PlayerRuntime.inDeepWater(player), "Under water, out of any wall");
                    BlockPos stone = o.north();
                    var at = Map.of("x", String.valueOf(stone.getX()), "y", String.valueOf(stone.getY()), "z", String.valueOf(stone.getZ()));
                    var campaign = f.runtime.campaignForTest(f.id);
                    // A break that is not a gather, at full breath: stopped for air.
                    String clear = campaign.stopFor(player, new PortalRunCampaign.Task("native_break", at, "Clear the way to stone at " + stone.toShortString()));
                    context.assertTrue(PortalRunCampaign.DEEP_WATER_STOP.equals(clear), "A plain break under water stopped for air: " + clear);
                    // A gather ("Mine ... at"), short of breath: stopped for air.
                    player.setAir(player.getMaxAir() / 3);
                    String mine = campaign.stopFor(player, new PortalRunCampaign.Task("native_break", at, "Mine stone at " + stone.toShortString()));
                    context.assertTrue(PortalRunCampaign.DEEP_WATER_STOP.equals(mine), "A mine under water, short of breath, stopped for air: " + mine);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
