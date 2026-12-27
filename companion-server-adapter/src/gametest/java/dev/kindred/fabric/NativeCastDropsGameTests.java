package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: things fall into the player's arms while it sets a corner of its portal's frame, and each spoils the try. It waits a moment and sets
 * the corner. When they never stop falling, it leaves that corner in the end and goes on with something else.
 *
 * Technical: F-22c221. STAGED: a frame in the open, three of its obsidian cast and three corners set as if it had, the fourth corner to set, the player on the
 * frame's stand with the cast's kit; a flint is put in its inventory as a placement of that corner takes its snapshot ({@code snapshotTakenForTest}), as the
 * bamboo it had cut was in NativeCastWaterBackGameTests' two red plays, three tries each: for {@value #FEW} tries, or for every one.
 */
public final class NativeCastDropsGameTests implements FabricGameTest {
    private static final int FEW = 3, SET_BY = 300, MOST = 12, ON_BY = 1200;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castDropsFew", tickLimit = 1000)
    public void thingsFallIntoItsArmsForAMomentAndItSetsTheCorner(TestContext context) {
        play(context, "Armful", FEW);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castDropsEver", tickLimit = 2400)
    public void thingsFallIntoItsArmsForGoodAndItLeavesTheCorner(TestContext context) {
        play(context, "Overladen", Integer.MAX_VALUE);
    }

    /**
     * In plain terms: the same by the count alone. A corner is passed over after twelve such refusals and not after three, any other block after three; and
     * its site goes with it, so there is no next round of waits.
     *
     * Technical: F-22c221, through {@link PortalRunCampaign#taskFinished}: a second count there set the task aside at the third refusal while {@link StaleRetry}
     * alone said to wait. A campaign cannot be made outside the game, so this is no unit test.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "castDropsCount", tickLimit = 20)
    public void aCornerIsPassedOverAfterTwelveRefusalsAndAnotherBlockAfterThree(TestContext context) {
        String stale = StaleRetry.PLACE + "; no block placed";
        int corner = refusals(context, "Cast: corner at 4, 64, 4", stale, true), wall = refusals(context, "Hole up: wall", stale, false),
                claimed = refusals(context, "Cast: corner at 4, 64, 4", "Another task holds this resource claim", false);
        context.assertTrue(corner == MOST, "A corner passed over after " + corner);
        context.assertTrue(wall == 3, "Another block passed over after " + wall);
        context.assertTrue(claimed == 1, "Refused for another reason, passed over after " + claimed);
        context.complete();
    }

    /** How many refusals, one every five ticks, until the block is passed over; whether its site is then gone is held to {@code siteGoes}. */
    private static int refusals(TestContext context, String label, String why, boolean siteGoes) {
        var campaign = new PortalRunCampaign();
        campaign.portalSiteForTest(new PortalRunCampaign.PortalSite(new BlockPos(4, 64, 4), Direction.NORTH, Direction.WEST, new BlockPos(6, 64, 3)));
        var task = new PortalRunCampaign.Task("native_place", java.util.Map.of("x", "4", "y", "64", "z", "4"), label);
        for (int n = 1; n <= 100; n++) {
            campaign.taskFinished(task, false, 5L * n, why);
            boolean over = campaign.passedOverForTest(task, 5L * n), gone = campaign.portalSiteForTest() == null;
            context.assertTrue(gone == (over && siteGoes), label + ": its site " + (gone ? "gone" : "kept") + " after " + n + " refusals");
            if (over) return n;
        }
        return -1;
    }

    private static void play(TestContext context, String name, int spoilt) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2300);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        var site = new PortalRunCampaign.PortalSite(o.offset(Direction.WEST, 2).offset(Direction.SOUTH, 1), Direction.NORTH, Direction.WEST, o);
        BlockPos corner = site.at(0, 0);
        String setting = "Cast: corner at " + corner.toShortString();
        int[] n = {0, 0, -1};
        String[] last = {""}, fault = {null};
        StringBuilder seen = new StringBuilder();
        FixtureGround.whenDone(context, () -> NativePlaceAction.snapshotTakenForTest = null);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-14, -4, -14), o.add(14, 10, 14));
                    FixtureGround.simulated(context, o.add(-14, -4, -14), o.add(14, -4, 14));
                    for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) for (int y = -4; y <= 10; y++) {
                        world.setBlockState(o.add(x, y, z), (y < 0 ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    }
                    world.setBlockState(site.at(3, 0), Blocks.COBBLESTONE.getDefaultState());
                    for (int[] cast : new int[][]{{1, 0}, {2, 0}}) world.setBlockState(site.at(cast[0], cast[1]), Blocks.OBSIDIAN.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var bag = player.getInventory();
                    bag.clear();
                    bag.setStack(0, new ItemStack(Items.IRON_PICKAXE));
                    bag.setStack(1, new ItemStack(Items.STONE_SWORD));
                    bag.setStack(3, new ItemStack(Items.BREAD, 16));
                    bag.setStack(4, new ItemStack(Items.COBBLESTONE, 64));
                    bag.setStack(5, new ItemStack(Items.LAVA_BUCKET));
                    bag.setStack(6, new ItemStack(Items.WATER_BUCKET));
                    bag.setStack(9, new ItemStack(Items.IRON_INGOT, 3));
                    bag.setStack(10, new ItemStack(Items.FLINT));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                    NativePlaceAction.snapshotTakenForTest = who -> {
                        if (!who.getName().getString().equals(name) || !last[0].equals(setting) || n[1] >= spoilt) return;
                        if (n[1]++ == 0) n[2] = n[0];
                        who.getInventory().insertStack(new ItemStack(Items.FLINT));
                    };
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    if (fault[0] == null && (player == null || player.isDead())) fault[0] = "Dead or gone";
                    if (fault[0] != null) throw new GameTestException(fault[0] + ": " + seen);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress().replaceAll("^.* - ", "");
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (seen.length() < 2500) seen.append(n[0]).append(": ").append(progress).append("; ");
                    }
                    n[0]++;
                    boolean set = !world.getBlockState(corner).isReplaceable();
                    boolean few = spoilt == FEW;
                    int since = n[2] < 0 ? 0 : n[0] - n[2];
                    if (n[2] < 0 && n[0] > 400) fault[0] = "STAGING ERROR: the corner not tried";
                    if (few && since > SET_BY) fault[0] = "The corner not set " + SET_BY + " ticks after its first try, " + n[1] + " spoilt";
                    if (!few && n[1] > MOST) fault[0] = "Tried " + n[1] + " times";
                    if (!few && since > ON_BY) fault[0] = "Nothing else begun " + ON_BY + " ticks after its first try, " + n[1] + " spoilt";
                    boolean on = false;
                    if (!few && n[1] == MOST) {
                        var now = f.runtime.campaignForTest(f.id).portalSiteForTest();
                        on = now != null && !now.origin().equals(site.origin()) && progress.startsWith("Cast");
                        for (int[] cell : new int[][]{{0, 1}, {3, 1}}) on |= world.getBlockState(site.at(cell[0], cell[1])).isOf(Blocks.OBSIDIAN);
                    }
                    context.assertTrue(fault[0] == null && (few ? set && n[1] == FEW : on), "Not yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("CASTDROPS {} {} ticks after its first try, {} spoilt; {}", name, n[0] - n[2], n[1], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
