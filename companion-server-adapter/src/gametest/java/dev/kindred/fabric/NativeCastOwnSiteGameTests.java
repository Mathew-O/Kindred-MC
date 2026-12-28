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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A frame site holding its own cast obsidian is let go only by a give-up, and no site it takes after puts its frame, interior, front
 * row or the row over its top on obsidian it cast (F-25c4du1). In E-40 iteration 31 the five "cannot clear … (obsidian)" give-ups
 * were each the player's own cast, in the front row of a site re-chosen one row back from the frame it was building: on 606's
 * second batch Kindred's walk to its stand was refused and its frame, 8 of 10 cast, was dropped with no line; on 505 Sol, its site
 * given up for another cell, took the next one block over, six sites in 17 seconds (F-25c4du).
 */
public final class NativeCastOwnSiteGameTests implements FabricGameTest {
    /** How long it has: its stand, the row in front, a give-up and the next site's first step. */
    private static final int BUDGET = 2400;
    /** The most of a failure's text kept: a failed test's text goes onto one lectern page, which holds 1,024 characters. */
    private static final int MESSAGE_MOST = 900;

    private static String within(String message) {
        return message.length() <= MESSAGE_MOST ? message : message.substring(0, MESSAGE_MOST - 3) + "...";
    }

    /**
     * In plain terms: an AI player has cast eight of its portal frame's ten obsidian. The block over the next one is an ore its
     * stone pickaxe cannot break, and the spot it would stand on to reach it is rock it cannot walk to. It does not drop the
     * frame and start another on top of the obsidian it has just cast; if it gives the frame up it says so, and its next frame is
     * clear of its own obsidian.
     *
     * Technical: F-25c4du1, from 606's second batch in iteration 31 (Kindred, "No walkable route" to its stand, its frame dropped
     * by `taskFinished` with 8 of 10 cast, the next site one row back, given up for its own obsidian 21 seconds later). STAGED:
     * a block of stone; the frame along east, facing north, its four corners cobblestone and eight of its ten obsidian cast, its
     * two top cells open; over the first top cell deepslate diamond ore, which its stone pickaxe does not harvest and which it leaves standing (gold ore
     * till F-25c4du2, which has it break that one, its drop lost, so that no frame is given up for it); the row in front
     * open five high, the row behind stone, so the stand is rock; the frame taken as the player's own, its obsidian STAGED as its
     * own cast; the cast route's kit with a stone pickaxe only; daylight held; the player in the front row, the ore in its reach.
     * Fails at once if the frame is let go without being given up (its key not in the given-up sites), or if any site it holds
     * after puts its frame, interior, front row or the row over its top on that obsidian; passes once it holds another site clear
     * of it, its goal's step a cast's.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castOwnSiteRefused", tickLimit = BUDGET + 400)
    public void itsWalkToTheStandRefusedItKeepsItsFrameOrGivesItUpAndNeverSitesOverItsOwnObsidian(TestContext context) {
        own(context, false, true, "Refused");
    }

    /**
     * In plain terms: the same, the spot it would stand on open: it gives the frame up for the ore, and its next frame is not one
     * block over on top of the obsidian it cast.
     *
     * Technical: F-25c4du1, from 505 in iteration 31 (Sol: a site given up for another cell, the next one block over on its own
     * obsidian, six sites in 17 seconds). STAGED as the test above, the row behind open two high: the stand walkable. Fails and
     * passes as above.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castOwnSiteResite", tickLimit = BUDGET + 400)
    public void givenUpForAnOreItsNextSiteIsNotOverItsOwnObsidian(TestContext context) {
        own(context, true, true, "Resite");
    }

    /**
     * In plain terms: the same frame, after the server has restarted: the player no longer remembers that the frame is its
     * own, and with no pickaxe that breaks obsidian it still does not start a frame on top of that obsidian.
     *
     * Technical: F-25c4du1. A campaign keeps no frame site across a restart (its sites and given-up sites are not saved), so
     * the frame is STAGED as never held: no site set, the rest as the test above. Fails if any site it takes puts its frame,
     * interior, front row or the row over its top on that obsidian; passes once it holds a site clear of it, its goal's step a
     * cast's.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castOwnSiteForgot", tickLimit = BUDGET + 400)
    public void afterARestartItsFrameForgottenItsNextSiteIsNotOverThatObsidian(TestContext context) {
        own(context, true, false, "Forgot");
    }

    private void own(TestContext context, boolean standOpen, boolean heldAtStart, String name) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, BUDGET + 300);
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 8, 40));
        BlockPos stand = o.add(0, 0, 2);
        var site = new PortalRunCampaign.PortalSite(o.add(-1, 0, 0), Direction.EAST, Direction.NORTH, stand);
        BlockPos start = site.front(1, 0);
        // Its own cast: the two bottom cells and three of each side.
        int[][] cast = {{1, 0}, {2, 0}, {0, 1}, {3, 1}, {0, 2}, {3, 2}, {0, 3}, {3, 3}};
        List<BlockPos> owned = new ArrayList<>();
        for (int[] c : cast) owned.add(site.at(c[0], c[1]));
        long key = site.origin().asLong() * 4 + site.toward().getHorizontal();
        int[] watched = new int[1];
        String[] verdict = {null};
        boolean[] letGo = {false};
        StringBuilder seen = new StringBuilder();
        var limit = new KeptLimit();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos min = o.add(-12, -6, -12), max = o.add(12, 10, 12);
                    FixtureGround.keep(context, min, max);
                    FixtureGround.simulated(context, min, max);
                    for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) for (int y = -6; y <= 10; y++) {
                        world.setBlockState(o.add(x, y, z), Blocks.STONE.getDefaultState());
                    }
                    // The row in front, open five high; the frame's opening and its two top cells.
                    for (int across = 0; across <= 3; across++) for (int up = 0; up <= 4; up++) world.setBlockState(site.front(across, up), Blocks.AIR.getDefaultState());
                    for (int across = 1; across <= 2; across++) for (int up = 1; up <= 4; up++) world.setBlockState(site.at(across, up), Blocks.AIR.getDefaultState());
                    for (int[] corner : new int[][]{{0, 0}, {3, 0}, {0, 4}, {3, 4}}) world.setBlockState(site.at(corner[0], corner[1]), Blocks.COBBLESTONE.getDefaultState());
                    for (BlockPos cell : owned) world.setBlockState(cell, Blocks.OBSIDIAN.getDefaultState());
                    // Over the first top cell, an ore its stone pickaxe does not harvest; over the second, the cell open.
                    world.setBlockState(site.at(1, 5), Blocks.DEEPSLATE_DIAMOND_ORE.getDefaultState());
                    world.setBlockState(site.at(2, 5), Blocks.AIR.getDefaultState());
                    world.setBlockState(site.front(1, 5), Blocks.AIR.getDefaultState());
                    world.setBlockState(site.front(2, 5), Blocks.AIR.getDefaultState());
                    world.setBlockState(site.front(0, 5), Blocks.GLOWSTONE.getDefaultState());
                    world.setBlockState(site.front(3, 5), Blocks.GLOWSTONE.getDefaultState());
                    // The row behind: rock, or open two high.
                    if (standOpen) for (int across = 0; across <= 3; across++) for (int up = 0; up <= 1; up++) {
                        world.setBlockState(site.front(across, up).offset(Direction.SOUTH), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    // The cast route's kit, its lava refilled and a bucket of water; a stone pickaxe only.
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(4, new ItemStack(Items.LAVA_BUCKET));
                    inventory.setStack(5, new ItemStack(Items.WATER_BUCKET));
                    inventory.setStack(6, new ItemStack(Items.TORCH, 8));
                    inventory.setStack(7, new ItemStack(Items.IRON_CHESTPLATE));
                    inventory.setStack(8, new ItemStack(Items.IRON_INGOT, 3));
                    inventory.setStack(9, new ItemStack(Items.FLINT));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start), "At its start: at "
                        + f.player().getBlockPos().subtract(o).toShortString()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    if (heldAtStart) f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), within("The player died; " + seen));
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    String at = player.getBlockPos().subtract(o).toShortString();
                    var campaign = f.runtime.campaignForTest(f.id);
                    var held = campaign.portalSiteForTest();
                    if (watched[0]++ % 100 == 0) seen.append(watched[0]).append(": ").append(progress.replaceAll("^.* - ", "")).append(" @ ").append(at).append("; ");
                    if (verdict[0] == null && heldAtStart && held != site && !letGo[0]) {
                        letGo[0] = true;
                        if (!given(campaign).contains(key)) {
                            verdict[0] = within("Its frame, 8 of 10 cast, was let go without being given up, at " + at + " after " + watched[0] + " ticks: " + seen + " now " + progress);
                        }
                    }
                    if (verdict[0] == null && held != null && held != site) {
                        for (BlockPos cell : over(held)) if (owned.contains(cell) && world.getBlockState(cell).isOf(Blocks.OBSIDIAN)) {
                            verdict[0] = within("It took a site over its own obsidian at " + cell.subtract(o).toShortString() + " (site at "
                                    + held.origin().subtract(o).toShortString() + " facing " + held.toward() + "), at " + at + " after " + watched[0] + " ticks: " + seen + " now " + progress);
                            break;
                        }
                    }
                    context.assertTrue(verdict[0] == null, String.valueOf(verdict[0]));
                    String step = progress.contains(" - ") ? progress.substring(progress.lastIndexOf(" - ") + 3) : progress;
                    boolean anew = held != null && held != site && step.startsWith("Cast") && !step.startsWith("Cast: fill") && !step.contains("lava") && !step.contains("water");
                    limit.holds(context, watched[0] <= BUDGET || anew, within("No other site clear of its own obsidian after " + BUDGET + " ticks: " + seen + " now " + progress + " @ " + at));
                    context.assertTrue(anew, "Not on another site yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Cast own site ({}): done after {} ticks; {}", name, watched[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** The cells a site's cast and clearing put to use: its frame and opening, the row in front, and the row over its top. */
    private static List<BlockPos> over(PortalRunCampaign.PortalSite site) {
        var cells = new ArrayList<BlockPos>();
        for (int across = 0; across <= 3; across++) for (int up = 0; up <= 5; up++) {
            cells.add(site.at(across, up));
            cells.add(site.front(across, up));
        }
        return cells;
    }

    /** The sites it has given up, by key: read from the campaign as it keeps them (STAGED read, no hook in main code). */
    @SuppressWarnings("unchecked")
    private static Set<Long> given(PortalRunCampaign campaign) {
        try {
            var field = PortalRunCampaign.class.getDeclaredField("abandonedSites");
            field.setAccessible(true);
            return (Set<Long>) field.get(campaign);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("abandonedSites", e);
        }
    }
}
