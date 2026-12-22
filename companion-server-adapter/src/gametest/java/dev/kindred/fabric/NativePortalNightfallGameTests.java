package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: an AI player that walks into its own lit portal at night, ready to go through, goes through. It does not
 * make its night's shelter in the portal.
 *
 * Technical: F-25c6j7a, STAGED on recorded ground (e40c12r, main 6927f5d8, seed 202 Kindred, tick 84,540): it walked into its
 * portal at night with a bed in its pack, sealed a shelter round the portal's cell, asked for room for its bed inside the
 * frame, refused, for more than 1,200 ticks, then went elsewhere. A body crosses only while its plan is to cross, so standing
 * in the portal took it nowhere; and its blocks then kept it out for 158 minutes ({@link NativePortalDoorstepGameTests}).
 * The scene is that class's, with those three blocks taken away again; the player stands in front of the portal.
 *
 * Not as recorded: no mobs, full health and food, and the End goal's crossing kit with two stone pickaxes and 9 flint.
 *
 * Criteria, fixed before any counted run: through to the Nether within {@value #WATCH} ticks of its plan first going for it
 * ("End: Nether"), the night held. Nightbed carries a bed; Nightbare none. Kept where main fails at least 7 of 10, and the
 * change needs 19 of 20 on it; one that main passes at least 9 of 10 is a guard, with the same 19 of 20.
 */
public final class NativePortalNightfallGameTests implements FabricGameTest {
    static final int WATCH = 1200;
    private static final long NIGHT = 14000;
    /** The portal's lowest cell of the scene in the test (a structure is placed one above the test's origin). */
    private static final BlockPos PORTAL = new BlockPos(10, 9, 10);

    @GameTest(templateName = "kindred_gametest:doorstep-202", batchId = "portalNightfallBed", tickLimit = WATCH + 1800)
    public void atNightWithABedItGoesThroughItsPortalAndMakesNoShelterInIt(TestContext context) {
        run(context, "Nightbed", PORTAL.add(0, -1, 2), PORTAL.add(2, -1, 0), Direction.WEST, Direction.NORTH, true);
    }

    @GameTest(templateName = "kindred_gametest:doorstep-202", batchId = "portalNightfallBare", tickLimit = WATCH + 1800)
    public void atNightWithNoBedItGoesThroughItsPortal(TestContext context) {
        run(context, "Nightbare", PORTAL.add(0, -1, 2), PORTAL.add(2, -1, 0), Direction.WEST, Direction.NORTH, false);
    }

    private static void run(TestContext context, String name, BlockPos stand, BlockPos corner, Direction along, Direction toward, boolean bed) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos feet = context.getAbsolutePos(stand), frame = context.getAbsolutePos(corner);
        var site = new PortalRunCampaign.PortalSite(frame, along, toward, feet);
        // The clock starts as its plan first says to go through.
        long[] started = {-1};
        Boolean[] verdict = {null};
        boolean[] logged = {false};
        int[] refused = {0}, shelters = {0};
        String[] last = {""};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(NIGHT);
                    context.assertTrue(context.getWorld().getBlockState(site.at(1, 1)).isOf(Blocks.NETHER_PORTAL), "Its portal stands lit in the scene");
                    var player = f.player();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    // Flint for the End fight, as each held: without it gravel in the scene took it off its way in.
                    player.getInventory().setStack(5, new net.minecraft.item.ItemStack(net.minecraft.item.Items.FLINT, 9));
                    if (bed) player.getInventory().setStack(6, new net.minecraft.item.ItemStack(net.minecraft.item.Items.WHITE_BED));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                    f.runtime.campaignForTest(f.id).followUps().spareGivenUpForTest();
                    // Its own shelter's blocks, put there after the moment staged, taken away again.
                    for (BlockPos own : List.of(PORTAL.add(1, 0, 1), PORTAL.add(0, 0, 1), PORTAL.add(0, 1, 1))) {
                        context.getWorld().setBlockState(context.getAbsolutePos(own), Blocks.AIR.getDefaultState());
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(feet), "Set in place: at " + f.player().getBlockPos().subtract(feet)))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).stronghold().ownPortalForTest(site.at(1, 1));
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(NIGHT);
                    context.assertTrue(f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("End: Nether"), "Ready to go through: "
                            + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    started[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(NIGHT);
                    var player = f.player();
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    long since = context.getTick() - started[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!logged[0] && !progress.equals(last[0])) {
                        last[0] = progress;
                        if (progress.contains("Walk into the portal")) refused[0]++;
                        if (progress.contains("Seal the shelter") || progress.contains("Room for its bed") || progress.contains("Dig in for the night")) shelters[0]++;
                        steps.append(since).append(" @").append(player.getBlockPos().subtract(frame).toShortString()).append(": ").append(progress).append("; ");
                    }
                    if (verdict[0] == null && !through && since < WATCH) throw new net.minecraft.test.GameTestException("Not through yet, " + since + " ticks");
                    // The verdict once: the timed runner asks a failed step again every tick, and a late way in is no pass.
                    if (verdict[0] == null) {
                        verdict[0] = through;
                        logged[0] = true;
                        KindredMod.LOGGER.info("Portal nightfall ({}): through {} at {} ticks; the walk in asked {} time(s), the shelter {}", name, through, since, refused[0], shelters[0]);
                        KindredMod.LOGGER.info("Portal nightfall ({}) steps, from the frame's corner: {}", name, steps);
                    }
                    context.assertTrue(verdict[0], GameTestMessages.cap(name + " not through its own portal in " + WATCH + " ticks: " + steps));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
