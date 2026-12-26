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
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Far from its frame site with every stand refused, the cast goes back to it rather than standing with no task (F-25c4bx4).
 * In E-40 iteration 31, seed 404's Sol had "Cast: step closer" refused "No walkable route" to the stands of its frame site:
 * `stepCloser` offers only the front row's and the row behind's stands, F-25c4bx2 and F-25c4bx3 dig only near the frame's
 * floor, and beyond them CAST_PORTAL gave out nothing. It stood on the surface, its site far below, moved only by its
 * watchdog's moves elsewhere along turned headings. Iteration 30 batch 1's 505 Sol so stayed 20 minutes and more on the
 * surface with its site 120 below.
 */
public final class NativeCastWalkBackGameTests implements FabricGameTest {
    /**
     * How long it has to cast its frame's next cell: the watchdog's spell, 3,600 ticks, which the change leaves as it is, then
     * the walk and the dig back.
     */
    private static final int BUDGET = 6400;
    /** The most of a failure's text kept: a failed test's text goes onto one lectern page, which holds 1,024 characters. */
    private static final int MESSAGE_MOST = 900;
    /** What the tick it gives its frame site up on says (F-25c4bx4). */
    private static final String GIVES_UP = "gives up its frame site, which it cannot get back to";

    private static String within(String message) {
        return message.length() <= MESSAGE_MOST ? message : message.substring(0, MESSAGE_MOST - 3) + "...";
    }

    /** What each case stages beyond the frame in its block of stone. */
    private enum Scene {
        /** On the rock's top, 11 above its frame's floor and 42 across from its stand, no walk down. */
        FAR,
        /** On top of the rock, 29 above its frame's floor and 4 across, no walk down. */
        BELOW,
        /** As BELOW but 10 across, the frame shut in a box of bedrock no tool breaks. */
        SHUT_IN,
        /**
         * Out on open ground at the frame's level, 42 across, a corridor open from its ground to the row behind the frame: a stand
         * it can walk to.
         */
        OPEN
    }

    /**
     * In plain terms: an AI player that has wandered off from its half-built portal frame, with rock between it and every
     * spot it could pour from, goes back to the frame, digging the last of the way, and pours the next block, rather than
     * standing about with nothing to do.
     *
     * Technical: F-25c4bx4. STAGED as `NativeCastFloorAlongGameTests` (F-25c4bx2): a block of stone, the frame along north and
     * south facing west, its bottom corners cobblestone and three of its ten obsidian cast as if it had cast them, the row in
     * front of it open five high and lit, the row behind it open two high; the frame taken as the player's own; the cast
     * route's kit, its lava refilled; daylight held. The block reaching 42 east of the stand, and the player on its top, 11
     * above the frame's floor and 42 across: out of F-25c4bx3's reach (four above, eight across), every stand refused "No
     * walkable route", and no walk down. At the floor's level F-25c4bx2's dig along already goes any distance; above it, not.
     * One leg away: two legs, 96 and more, do not fit in the test's ground. Fails at once, and stays failed, if it climbs away
     * to find another way or gives the site up; fails if within {@value #BUDGET} ticks the next cell is not obsidian.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castWalkBack", tickLimit = BUDGET + 400)
    public void farFromItsFrameWithEveryStandThroughRockItGoesBackAndCasts(TestContext context) {
        back(context, Scene.FAR, "Far");
    }

    /**
     * In plain terms: the same, the player on the ground right over its frame, the frame 29 blocks below in the rock; it digs
     * its way down to the frame and pours the next block.
     *
     * Technical: F-25c4bx4. STAGED as the test above, the block of stone 29 higher and no open ground beside it, the player on
     * its top 29 above the frame's floor and 4 across: out of F-25c4bx3's reach (four above, eight across), and no walk down.
     * The watchdog's move elsewhere, on main, never steps down to a place below it (`relocateStep`'s tunnel keeps its level).
     * Fails and passes as above.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castWalkBackBelow", tickLimit = BUDGET + 400)
    public void overItsFrameFarBelowWithNoWalkDownItDigsDownAndCasts(TestContext context) {
        back(context, Scene.BELOW, "Below");
    }

    /**
     * In plain terms: when the way back to its frame turns out to be shut for good, it gives that frame up and starts a new
     * one where it is, keeping what it holds, rather than going off to hunt lava or water it already has.
     *
     * Technical: F-25c4bx4. STAGED as the second test, the player 10 across, and the frame and its rows shut in a box of
     * bedrock, set by the fixture, which no tool breaks. Its move back to its stand ends at that wall. Fails if it never gives the site up within
     * {@value #BUDGET} ticks; fails if, once it has, its next goal line is anything but the cast's (a lava or water hunt
     * included), if its bucket of lava is gone, or if an obsidian it had cast at the old frame is gone. Passes once a new
     * frame site is chosen and the goal is casting there.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castWalkBackShut", tickLimit = BUDGET + 400)
    public void itsWayBackShutItGivesTheFrameUpAndCastsAnewWithWhatItHolds(TestContext context) {
        back(context, Scene.SHUT_IN, "Shut");
    }

    /**
     * In plain terms: far from its frame with a walk open to it, it walks to the frame as before.
     *
     * Technical: F-25c4bx4's negative case. STAGED as the first test, but the player out on open lit ground east of the block
     * at the frame's level, 42 across, and a corridor two high open from that ground to the row behind the frame, so a stand
     * is one it can walk to. Fails if its watchdog's move elsewhere is ever taken, or if within
     * {@value #BUDGET} ticks the next cell is not obsidian. Passes on main and with the change.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castWalkBackOpen", tickLimit = BUDGET + 400)
    public void farFromItsFrameWithAWalkToAStandItWalksThereAsBefore(TestContext context) {
        back(context, Scene.OPEN, "Open");
    }

    private void back(TestContext context, Scene scene, String name) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, BUDGET + 300);
        boolean below = scene == Scene.BELOW || scene == Scene.SHUT_IN, open = scene == Scene.OPEN;
        BlockPos o = context.getAbsolutePos(new BlockPos(30, below ? 2 : 8, 40));
        BlockPos stand = o.add(-8, 0, 0);
        var site = new PortalRunCampaign.PortalSite(stand.offset(Direction.WEST, 2).offset(Direction.SOUTH, 1), Direction.NORTH, Direction.WEST, stand);
        int top = below ? 28 : 10;
        BlockPos start = scene == Scene.BELOW ? o.add(-4, top + 1, 0) : scene == Scene.SHUT_IN ? o.add(2, top + 1, 0)
                : o.add(34, open ? 0 : top + 1, 0);
        BlockPos next = site.at(3, 1);
        int[][] cast = {{1, 0}, {2, 0}, {0, 1}};
        int[] watched = new int[1];
        String[] verdict = {null};
        boolean[] gaveUp = {false}, afterHold = {false};
        StringBuilder seen = new StringBuilder();
        var limit = new KeptLimit();
        var limit2 = new KeptLimit();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos min = o.add(-16, -6, -10), max = o.add(below ? 4 : 38, top + 4, 10);
                    FixtureGround.keep(context, min, max);
                    FixtureGround.simulated(context, min, max);
                    // The block of stone; for the walk case, east of it ground at the frame's level, open and lit.
                    for (int x = -16; x <= (below ? 4 : 38); x++) for (int z = -10; z <= 10; z++) for (int y = -6; y <= top + 4; y++) {
                        boolean rock = x <= 4 || !open ? y <= top : y < 0;
                        world.setBlockState(o.add(x, y, z), (rock ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    }
                    if (open) for (int x = 8; x <= 36; x += 7) for (int z = -8; z <= 8; z += 8) world.setBlockState(o.add(x, -1, z), Blocks.GLOWSTONE.getDefaultState());
                    // The row in front of the frame, open five high, the frame's opening and top row, and the row behind
                    // the front, its stands, open two high.
                    for (int across = 0; across <= 3; across++) {
                        for (int up = 0; up <= 4; up++) world.setBlockState(site.front(across, up), Blocks.AIR.getDefaultState());
                        for (int up = 0; up <= 1; up++) world.setBlockState(site.front(across, up).offset(Direction.EAST), Blocks.AIR.getDefaultState());
                    }
                    for (int across = 0; across <= 3; across++) for (int up = 1; up <= 4; up++) {
                        world.setBlockState(site.at(across, up), Blocks.AIR.getDefaultState());
                    }
                    world.setBlockState(site.at(0, 0), Blocks.COBBLESTONE.getDefaultState());
                    world.setBlockState(site.at(3, 0), Blocks.COBBLESTONE.getDefaultState());
                    for (int[] c : cast) world.setBlockState(site.at(c[0], c[1]), Blocks.OBSIDIAN.getDefaultState());
                    world.setBlockState(site.front(1, 5), Blocks.GLOWSTONE.getDefaultState());
                    world.setBlockState(site.front(2, 5), Blocks.GLOWSTONE.getDefaultState());
                    // STAGED: the frame and its rows shut in a box of bedrock, which no tool breaks: from the block's west face to
                    // three east of the stand, from under the floor to over the frame's top, its north and south sides the block's.
                    if (scene == Scene.SHUT_IN) {
                        for (int x = -16; x <= -4; x++) for (int z = -10; z <= 10; z++) for (int y = -6; y <= 8; y++) {
                            if (x == -16 || x == -4 || z == -10 || z == 10 || y == -6 || y == 8) world.setBlockState(o.add(x, y, z), Blocks.BEDROCK.getDefaultState());
                        }
                    }
                    // A corridor two high from its ground to the row behind: a stand it can walk to.
                    if (scene == Scene.OPEN) {
                        for (int x = -7; x <= 4; x++) for (int y = 0; y <= 1; y++) world.setBlockState(o.add(x, y, 0), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    // The cast route's kit, its lava refilled for the next cell and a bucket of water.
                    inventory.setStack(0, new ItemStack(Items.IRON_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(3, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(5, new ItemStack(Items.LAVA_BUCKET));
                    inventory.setStack(6, new ItemStack(Items.WATER_BUCKET));
                    inventory.setStack(7, new ItemStack(Items.TORCH, 8));
                    inventory.setStack(8, new ItemStack(Items.IRON_CHESTPLATE));
                    inventory.setStack(9, new ItemStack(Items.IRON_INGOT, 3));
                    inventory.setStack(10, new ItemStack(Items.FLINT));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start), "At its start: at "
                        + f.player().getBlockPos().subtract(o).toShortString()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), within("The player died; " + seen));
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    String at = player.getBlockPos().subtract(o).toShortString();
                    var held = f.runtime.campaignForTest(f.id).portalSiteForTest();
                    if (watched[0]++ % 100 == 0) seen.append(watched[0]).append(": ").append(progress.replaceAll("^.* - ", "")).append(" @ ").append(at).append("; ");
                    // Kept: a step retried each tick would pass on a later tick.
                    if (verdict[0] == null && progress.contains("Climb to find another way")) {
                        verdict[0] = within("It climbed away from its frame at " + at + " after " + watched[0] + " ticks: " + seen + " now " + progress);
                    }
                    if (scene == Scene.OPEN && verdict[0] == null && progress.contains(PortalRunCampaign.NO_PROGRESS_HERE)) {
                        verdict[0] = within("With a walk to a stand open, its watchdog moved it, at " + at + " after " + watched[0] + " ticks: " + seen + " now " + progress);
                    }
                    if (scene != Scene.SHUT_IN) {
                        if (verdict[0] == null && held == null) {
                            verdict[0] = within("It gave the frame site up at " + at + " after " + watched[0] + " ticks: " + seen + " now " + progress);
                        }
                        context.assertTrue(verdict[0] == null, String.valueOf(verdict[0]));
                        limit.holds(context, watched[0] <= BUDGET || world.getBlockState(next).isOf(Blocks.OBSIDIAN),
                                within("The next cell not cast after " + BUDGET + " ticks: " + seen + " now " + progress + " @ " + at));
                        context.assertTrue(world.getBlockState(next).isOf(Blocks.OBSIDIAN), "Not cast yet");
                        return;
                    }
                    // Given up: on that tick nothing is given out, and it says so; from the next, its goal is a new frame's cast. What
                    // it held is still its own, and the obsidian it cast stays where it was.
                    // Given up when its site is gone or another: its site is unset only within the tick it gives it up on, and the
                    // next tick may choose a new one before this check runs (a run on c1b4816c saw only the new site).
                    boolean sawHold = false;
                    if ((held == null || held != site) && !gaveUp[0]) {
                        gaveUp[0] = true;
                        // Seen on the tick itself, its line is the hold's, by name.
                        sawHold = held == null;
                        if (sawHold && verdict[0] == null && !progress.endsWith(": " + GIVES_UP)) {
                            verdict[0] = within("The tick it gave the frame up on was not its hold: " + progress + " @ " + at + "; " + seen);
                        }
                    }
                    if (sawHold) {
                        // The hold, checked above.
                    } else if (verdict[0] == null && gaveUp[0] && !afterHold[0] && progress.endsWith(": " + GIVES_UP)) {
                        // The panel shows its line until its next decision: the same hold, seen again, nothing in between.
                    } else if (verdict[0] == null && gaveUp[0]) {
                        afterHold[0] = true;
                        for (int[] c : cast) if (!world.getBlockState(site.at(c[0], c[1])).isOf(Blocks.OBSIDIAN)) {
                            verdict[0] = within("Its cast obsidian at the old frame is gone, at " + site.at(c[0], c[1]).subtract(o).toShortString() + ": " + seen);
                        }
                        if (player.getInventory().count(Items.LAVA_BUCKET) == 0) {
                            verdict[0] = within("Its bucket of lava is gone once the frame was given up, at " + at + ": " + seen + " now " + progress);
                        }
                        // The goal's own step, after its stage and the stage's name.
                        String step = progress.contains(" - ") ? progress.substring(progress.lastIndexOf(" - ") + 3) : progress;
                        if (!step.startsWith("Cast") || step.startsWith("Cast: fill") || step.contains("lava") || step.contains("water")) {
                            verdict[0] = within("Its next goal once the frame was given up is not a new frame's cast: " + progress + " @ " + at + "; " + seen);
                        }
                    }
                    context.assertTrue(verdict[0] == null, String.valueOf(verdict[0]));
                    limit2.holds(context, watched[0] <= BUDGET || gaveUp[0], within("The shut-in frame not given up after " + BUDGET + " ticks: " + seen + " now " + progress + " @ " + at));
                    context.assertTrue(gaveUp[0] && held != null && !held.equals(site), "Not cast anew yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Cast walk back ({}): done after {} ticks; {}", name, watched[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
