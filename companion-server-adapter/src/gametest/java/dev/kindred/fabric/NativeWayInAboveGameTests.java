package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: a player in its own dig, a few blocks beside its portal and a little too high, digs its way in and goes through. It does not dig along over the
 * portal and then walk to and fro on top of the frame.
 *
 * Technical: F-25c6n51. In 3 of 60 plays of {@link NativeKnownWayGameTests}' BROKEN (F-22c280) the dig down to the portal was broken off with the player's feet three or
 * four over the portal's lowest cell. Its way in then began with a pillar up, went level over the chamber's top, and ended on the frame, two cells to and fro,
 * for the 3,500 ticks left. STAGED after run 2 of the count's second job: solid stone, the lit portal in its chamber with no way in, the player's feet 4 west, 3 up and
 * 2 south of the portal's lowest cell in the end of a stair of its own, two iron pickaxes. In the Nether within {@value #WITHIN} ticks.
 *
 * <p>Main fails it, so it runs apart from the suite until that is mended.
 */
public final class NativeWayInAboveGameTests implements FabricGameTest {
    static final int WITHIN = 1_200;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wayInAbove", tickLimit = WITHIN + 600)
    public void fromALittleTooHighItDigsInToItsPortalAndNotOverIt(TestContext context) {
        String name = "Overtop";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 500);
        // The portal's lowest cell, as 8721390, -14, -1371626 was; its frame one lower, its first foot two north.
        BlockPos p = context.getAbsolutePos(new BlockPos(30, 20, 40)), frame = p.add(0, -1, -2), start = p.add(-4, 3, 2);
        int[] ticks = {0};
        boolean[] laid = {false};
        String[] verdict = {null}, last = {""};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    if (laid[0]) return; // A step is asked again until it passes: the ground is laid once.
                    laid[0] = true;
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos min = p.add(-14, -6, -13), max = p.add(13, 20, 13);
                    FixtureGround.keep(context, min, max);
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    for (BlockPos at : BlockPos.iterate(min, max)) world.setBlockState(at, Blocks.STONE.getDefaultState(), quiet);
                    // The portal's chamber, as NativeKnownWayGameTests lays it.
                    for (BlockPos at : BlockPos.iterate(p.add(-1, -1, -2), p.add(1, 3, 1))) world.setBlockState(at, Blocks.AIR.getDefaultState(), quiet);
                    // The stair it dug, from the north down to where it stands, and the two cells it had cleared of the next step.
                    for (int i = 0; i <= 5; i++) for (int up = 0; up <= 2; up++) world.setBlockState(start.add(0, i + up, -i), Blocks.AIR.getDefaultState(), quiet);
                    for (int up = 0; up <= 1; up++) world.setBlockState(start.add(0, up, 1), Blocks.AIR.getDefaultState(), quiet);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    var player = f.player();
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    for (int slot : new int[] {1, 2}) player.getInventory().setStack(slot, new ItemStack(Items.IRON_PICKAXE));
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start), "At its start"))
                .createAndAdd(() -> {
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    NativeKnownWayGameTests.bound(f.runtime, f.id, f.player());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    int t = ticks[0]++;
                    boolean gone = player == null || !player.isAlive();
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress(), step = progress.replaceAll("-?\\d+, ?-?\\d+, ?-?\\d+", "@");
                    if (!gone && !step.equals(last[0]) && steps.length() < 1_200) {
                        last[0] = step;
                        steps.append(' ').append(t).append(" @").append(player.getBlockPos().subtract(p).toShortString().replace(" ", "")).append(' ').append(step).append(';');
                    }
                    if (verdict[0] == null) {
                        verdict[0] = gone ? "Died" : player.getServerWorld().getRegistryKey() == World.NETHER ? "" : t >= WITHIN ? "Not through" : null;
                        if (verdict[0] != null) KindredMod.LOGGER.info("WAYINABOVE {}: {} after {} ticks, {} from its portal;{}", name, verdict[0].isEmpty() ? "THROUGH" : verdict[0], t,
                                gone || verdict[0].isEmpty() ? "-" : player.getBlockPos().subtract(p).toShortString(), steps);
                    }
                    if (verdict[0] == null) throw new GameTestException("On its way: " + t);
                    context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(verdict[0] + " in " + WITHIN + " ticks;" + steps));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
