package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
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
import net.minecraft.world.World;

/**
 * In plain terms: GameTests of the End trip's Prepare stage with a lit portal and not the tools it wants for the crossing
 * (F-25c6k3j). The player has to go back for what they are made of: wood from the tree in sight, a table, stone.
 *
 * Technical: F-25c6k3j, STAGED from probe p11 (main f40904fc). All 14 latched "waiting for a feasible step (Prepare)"
 * spells on seeds 303 and 707 were in the Overworld with the portal lit, and every step "no task": CRAFT (A spare
 * pickaxe) or CRAFT (A sword) with no makings or no table, which {@code craftOrPlaceTable} does not gather. The counts
 * asked for are Prepare's own, {@code StrongholdRunPlanner.prepared()}: two pickaxes that mine stone ({@code pickaxes() >= 2},
 * as the trip counts them, tier 2 and up) and a sword of tier 2 or better ({@code swordTier() >= 2}). STAGED, and only these:
 * a slab of stone raised clear of the world (its own ground, twelve deep, to dig), an oak (five logs and its leaves) eight
 * off, a lit frame twelve off handed over as the player's own portal, the inventory p11's spell replay lists, and in
 * "Stripped" the crossing kit's 16 bread, so food is not what holds it. All else
 * is earned: no tool, plank, stick or table is given in "Stripped", and no table in "Tableless".
 */
public final class NativePrepareMakingsGameTests implements FabricGameTest {
    /**
     * Stripped: 707 Sol's inventory at its first Prepare spell (dirt 34, flint 15, gravel 67: no tool, no wood, no stone),
     * and the crossing kit's bread so the Nether trip's food is not what holds it. Asked of it: by the limit, Prepare's own
     * counts reached, two pickaxes that mine stone and a sword of tier 2 or better, all its own make (none given); and after
     * that, the trip's stage on to the crossing ("End: Nether"). The limit, from the design: three logs by hand, some 60
     * ticks each with its walks, about 300; ten crafts and a table placed, about 300; three cobblestone with the wooden
     * pickaxe at some 23 ticks and five with a stone one at some 12, about 150; the trip's 48 blocks at some 12 ticks with
     * their walks, about 900; the walk to the portal, about 200; a pass's latency over some 150 tasks, about 1,500. Some
     * 3,400 in all; 8,000 leaves more than twice that.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "prepareMakingsStripped", tickLimit = 8000)
    public void strippedWithItsPortalLitItEarnsPreparesToolsFromTheTreeAndStone(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 8000);
        BlockPos[] origin = new BlockPos[1];
        int[] countsAt = {-1};
        int[] ticks = new int[1];
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> check(context, f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Stripped"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> check(context, f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    scene(context, f, origin);
                    var inventory = f.player().getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.DIRT, 34));
                    inventory.setStack(1, new ItemStack(Items.FLINT, 15));
                    inventory.setStack(2, new ItemStack(Items.GRAVEL, 64));
                    inventory.setStack(3, new ItemStack(Items.GRAVEL, 3));
                    inventory.setStack(4, new ItemStack(Items.BREAD, 16));
                })
                .createAndAdd(() -> check(context, f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On its slab"))
                .createAndAdd(() -> check(context, pickaxes(f.player()) == 0 && swordTier(f.player()) == 0, "No tool to begin with"))
                .createAndAdd(() -> check(context, f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    check(context, player != null, "Its body still there: " + trace);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (ticks[0]++ % 400 == 0) {
                        trace.append(ticks[0] - 1).append(": ").append(player.getBlockPos().subtract(origin[0]).toShortString()).append(' ')
                                .append(progress).append(" [picks ").append(pickaxes(player)).append(", sword ").append(swordTier(player)).append("]; ");
                    }
                    if (countsAt[0] < 0 && pickaxes(player) >= 2 && swordTier(player) >= 2) countsAt[0] = ticks[0];
                    boolean crossing = player.getServerWorld().getRegistryKey() == World.NETHER || progress.startsWith("End: Nether");
                    check(context, countsAt[0] >= 0 && crossing,
                            "Prepare's counts of its own make (" + pickaxes(player) + " pickaxes of 2, sword tier " + swordTier(player)
                                    + " of 2" + (countsAt[0] < 0 ? "" : ", reached at " + countsAt[0]) + "), then on to the crossing: " + progress
                                    + "; trace " + trace);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> check(context, f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * Tableless: 303 Kindred's inventory at its second to fourth Prepare spells, as far as the trip reads it: sticks 16, oak
     * planks 2, cobblestone 129, an iron sword, a shield, a furnace and coal, its food; no pickaxe and no table. Asked of it:
     * by the limit, a crafting table placed by it within 16 of where it began (none there before), and Prepare's two
     * pickaxes, its own make. The limit, from the design: a log by hand with its walk, about 150; planks, the table and
     * its placing, about 100; two pickaxes at the table, about 50; a pass's latency over some 20 tasks, about 200. Some 500
     * in all; 3,000 leaves several times that.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "prepareMakingsTableless", tickLimit = 3000)
    public void withSticksAndCobbleButNoTableItPlacesOneAndMakesPreparesPickaxes(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3000);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1];
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> check(context, f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Tableless"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> check(context, f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    scene(context, f, origin);
                    var inventory = f.player().getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STICK, 16));
                    inventory.setStack(2, new ItemStack(Items.OAK_PLANKS, 2));
                    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(5, new ItemStack(Items.COBBLESTONE, 1));
                    inventory.setStack(6, new ItemStack(Items.SHIELD));
                    inventory.setStack(7, new ItemStack(Items.FURNACE));
                    inventory.setStack(8, new ItemStack(Items.COAL, 7));
                    inventory.setStack(9, new ItemStack(Items.COOKED_BEEF, 3));
                    inventory.setStack(10, new ItemStack(Items.COOKED_MUTTON, 3));
                    inventory.setStack(11, new ItemStack(Items.MUTTON, 5));
                    inventory.setStack(12, new ItemStack(Items.BEEF, 1));
                    f.player().equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                })
                .createAndAdd(() -> check(context, f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On its slab"))
                .createAndAdd(() -> check(context, pickaxes(f.player()) == 0 && tables(context, origin[0]) == 0, "No pickaxe and no table to begin with"))
                .createAndAdd(() -> check(context, f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    check(context, player != null, "Its body still there: " + trace);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (ticks[0]++ % 200 == 0) {
                        trace.append(ticks[0] - 1).append(": ").append(player.getBlockPos().subtract(origin[0]).toShortString()).append(' ')
                                .append(progress).append(" [picks ").append(pickaxes(player)).append(", tables ").append(tables(context, origin[0])).append("]; ");
                    }
                    check(context, tables(context, origin[0]) >= 1 && pickaxes(player) >= 2,
                            "A table placed (" + tables(context, origin[0]) + ") and Prepare's two pickaxes of its own make (" + pickaxes(player)
                                    + "): " + progress + "; trace " + trace);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> check(context, f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * Ironbound (F-25c6k3l): 505 Sol's case, its iron sword asked for in Prepare with two ingots and no stick or table ("not
     * walking to its table for iron_sword: not the makings", 186 times). Prepare holds it for the trip's food (3 bread of
     * the 12 the Nether trip wants, no animal on the slab), so its own step, "An iron sword for blazes and endermen" ({@code
     * prepare()}: two ingots, sword tier under 3), is asked pass after pass. STAGED beyond the scene: two stone pickaxes, a
     * stone sword, two iron ingots, 64 cobblestone and 3 bread; no plank, stick, log or table. Asked of it: by the limit, an
     * iron sword of its own make, its two ingots spent on it (none given). The limit, from the design: a log by hand with
     * its walk, about 150; planks, sticks, the table and its placing, about 100; the sword, about 20; a pass's latency over
     * some 20 tasks, about 200. Some 500 in all; 2,000 leaves several times that.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "prepareMakingsIronbound", tickLimit = 2000)
    public void heldInPrepareWithTwoIngotsItMakesTheIronSwordsStickAndTable(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2000);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1];
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> check(context, f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Ironbound"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> check(context, f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    scene(context, f, origin);
                    var inventory = f.player().getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(3, new ItemStack(Items.IRON_INGOT, 2));
                    inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(5, new ItemStack(Items.BREAD, 3));
                })
                .createAndAdd(() -> check(context, f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On its slab"))
                .createAndAdd(() -> check(context, swordTier(f.player()) == 2 && f.player().getInventory().count(Items.IRON_INGOT) == 2, "A stone sword and two ingots to begin with"))
                .createAndAdd(() -> check(context, f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    check(context, player != null, "Its body still there: " + trace);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (ticks[0]++ % 200 == 0) {
                        trace.append(ticks[0] - 1).append(": ").append(player.getBlockPos().subtract(origin[0]).toShortString()).append(' ')
                                .append(progress).append(" [sword ").append(swordTier(player)).append(", ingots ")
                                .append(player.getInventory().count(Items.IRON_INGOT)).append("]; ");
                    }
                    check(context, player.getInventory().count(Items.IRON_SWORD) >= 1 && player.getInventory().count(Items.IRON_INGOT) == 0,
                            "An iron sword of its own make from its two ingots: swords " + player.getInventory().count(Items.IRON_SWORD) + ", ingots "
                                    + player.getInventory().count(Items.IRON_INGOT) + " - " + progress + "; trace " + trace);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> check(context, f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * Undermined (F-25c6k3j with F-25c6j5): #733's Bare with the stone under its feet staged, not left to the plot. One stone
     * pickaxe of the crossing kit's two, its cobblestone taken out, no plank, stick or log, and no tree anywhere: nothing to
     * make a spare of. STAGED: the slab of stone twelve deep it stands on (stone in reach just below its floor), the lit frame
     * twelve off handed over, the kit as said, and the trip's own gathering given up before it begins, as #733's Bare has it.
     * Asked of it, as of Bare: through to the Nether within {@value NativePrepareSpareGameTests#WATCH} ticks of the goal, its
     * spare given up first (a line of its with "spare pickaxe" and "(F-25c6j5)"). On #747 merged with #733 (b26cb070) the
     * spare's makings mined the stone under it and looked for logs never seen, and the give-up never came.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "prepareMakingsUndermined", tickLimit = 3000)
    public void withNothingToMakeASpareOfAndStoneBelowItGivesTheSpareUpAndGoesThrough(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = "Undermined";
        java.util.List<String> givenUp = new java.util.concurrent.CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("prepareMakings" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name) && line.contains("spare pickaxe") && line.contains("(F-25c6j5)")) givenUp.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = {0}, crossed = {-1};
        StringBuilder trail = new StringBuilder();
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> check(context, f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> check(context, f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    scene(context, f, origin, false);
                    var player = f.player();
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.getInventory().setStack(2, ItemStack.EMPTY);
                    player.getInventory().setStack(4, ItemStack.EMPTY);
                })
                .createAndAdd(() -> check(context, f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On its slab"))
                .createAndAdd(() -> {
                    var player = f.player();
                    check(context, pickaxes(player) == 1, "One stone pickaxe to begin with");
                    check(context, f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    // STAGED: the trip's own gathering given up before it began, as #733's Bare has it.
                    f.runtime.campaignForTest(f.id).followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, player,
                            "STAGED: the trip's gathering given up");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    check(context, player != null, "Its body still there: " + trail);
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0]) && trail.length() < 700) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    if (crossed[0] < 0 && player.getServerWorld().getRegistryKey() == World.NETHER) crossed[0] = ticks[0];
                    check(context, crossed[0] >= 0 || ticks[0] >= NativePrepareSpareGameTests.WATCH, "Watching for the crossing: " + ticks[0]);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> {
                    String done = "crossed at " + crossed[0] + "; given up " + givenUp.size() + "; its steps:" + trail;
                    check(context, crossed[0] >= 0, "Through to the Nether within " + NativePrepareSpareGameTests.WATCH + " ticks: "
                            + done);
                    check(context, !givenUp.isEmpty(), "Its spare given up first: " + done);
                })
                .createAndAdd(() -> check(context, f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * Splinter (F-25c6k3j): e40c11's seed 101 Echo, earned on main 97a9e8f7 (Echo-117240): about 700 cobblestone, 1 stick and 1
     * oak plank, one stone pickaxe of the crossing's two; latched on "CRAFT (A spare pickaxe): no task" for 141.8 minutes,
     * "not walking to its table for stone_pickaxe: not the makings" 8,545 times. No handle (one stick, one plank, no log),
     * plenty of stone. STAGED: the scene (slab, the oak eight off, the lit frame handed over) and the crossing kit with one of
     * its two stone picks taken out and 1 stick and 1 oak plank put in (its 64 cobblestone and 16 bread kept). Asked of it,
     * by the limit: through to the Nether holding two pickaxes that mine stone, the spare its own make (none given), and no
     * spare given up (no line of its with "spare pickaxe" and "(F-25c6j5)"). The limit, from the design: a log by hand with
     * its walk, about 150; planks, sticks, the table and its placing, the pickaxe, about 120; the walk to the portal and
     * the crossing, about 300; a pass's latency over some 20 tasks, about 200. Some 800; 3,000 leaves several times that.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "prepareMakingsSplinter", tickLimit = 3000)
    public void withOneStickOnePlankAndStoneItGetsAHandleMakesItsSpareAndGoesThrough(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3000);
        String name = "Splinter";
        java.util.List<String> givenUp = new java.util.concurrent.CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("prepareMakings" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name) && line.contains("spare pickaxe") && line.contains("(F-25c6j5)")) givenUp.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = {0}, crossedWith = {-1};
        StringBuilder trail = new StringBuilder();
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> check(context, f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> check(context, f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    scene(context, f, origin);
                    var player = f.player();
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.getInventory().setStack(2, ItemStack.EMPTY);
                    player.getInventory().setStack(5, new ItemStack(Items.STICK, 1));
                    player.getInventory().setStack(6, new ItemStack(Items.OAK_PLANKS, 1));
                })
                .createAndAdd(() -> check(context, f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On its slab"))
                .createAndAdd(() -> check(context, pickaxes(f.player()) == 1, "One stone pickaxe to begin with"))
                .createAndAdd(() -> check(context, f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    var player = f.player();
                    check(context, player != null, "Its body still there: " + trail);
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0]) && trail.length() < 500) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    if (crossedWith[0] < 0 && player.getServerWorld().getRegistryKey() == World.NETHER) crossedWith[0] = pickaxes(player);
                    check(context, crossedWith[0] >= 0, "Through to the Nether: picks " + pickaxes(player) + ", given up " + givenUp.size() + "; " + trail);
                })
                .createAndAdd(() -> {
                    check(context, crossedWith[0] >= 2, "Two pickaxes as it went through: " + crossedWith[0] + "; " + trail);
                    check(context, givenUp.isEmpty(), "No spare given up: " + givenUp);
                    f.runtime.stop();
                })
                .createAndAdd(() -> check(context, f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * An assertion whose message is held under {@value #MESSAGE_MAX} characters: GameTestMessages' cap and then shorter, as
     * vanilla's header on top of a capped message still went past the chunk save's 1,024 (the lead, 2026-12-22).
     */
    private static void check(TestContext context, boolean ok, String message) {
        if (ok) return;
        String capped = GameTestMessages.cap(message);
        context.assertTrue(false, capped.length() <= MESSAGE_MAX ? capped : capped.substring(0, MESSAGE_MAX - 12) + " ... (cut)");
    }

    private static final int MESSAGE_MAX = 700;

    /** Pickaxes that mine stone, as the trip counts them ({@code PortalRunCampaign}'s snapshot: tier 2 and up). */
    static int pickaxes(ServerPlayerEntity player) {
        int n = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isIn(ItemTags.PICKAXES) && PortalRunCampaign.tier(stack.getItem()) >= 2) n += stack.getCount();
        }
        return n;
    }

    /** The best sword it holds, by the same tiers (0 for none). */
    static int swordTier(ServerPlayerEntity player) {
        int best = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isIn(ItemTags.SWORDS)) best = Math.max(best, PortalRunCampaign.tier(stack.getItem()));
        }
        return best;
    }

    /** Crafting tables standing within 16 of {@code o}. */
    private static int tables(TestContext context, BlockPos o) {
        int n = 0;
        for (BlockPos at : BlockPos.iterate(o.add(-16, -12, -16), o.add(16, 8, 16))) {
            if (context.getWorld().getBlockState(at).isOf(Blocks.CRAFTING_TABLE)) n++;
        }
        return n;
    }

    /**
     * The scene, STAGED: a slab of stone twelve deep raised 105 over the plot, clear air over it; an oak, five logs and
     * its leaves, eight off; a lit frame twelve off, handed over as the player's own portal; the player on the slab.
     */
    private static void scene(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos[] origin) {
        scene(context, f, origin, true);
    }

    private static void scene(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos[] origin, boolean tree) {
        var world = context.getWorld();
        BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
        FixtureGround.keep(context, new BlockPos(o.getX() - 10, o.getY() - 12, o.getZ() - 10), new BlockPos(o.getX() + 16, o.getY() + 8, o.getZ() + 10));
        for (int x = -10; x <= 16; x++) for (int z = -10; z <= 10; z++) {
            for (int y = o.getY() - 12; y <= o.getY() - 1; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.STONE.getDefaultState());
            for (int y = o.getY(); y <= o.getY() + 8; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
        }
        BlockPos trunk = o.add(-6, 0, 5);
        if (tree) {
        var leaves = Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 3; y <= 6; y++) {
            if (Math.abs(x) + Math.abs(z) > (y >= 5 ? 1 : 3)) continue;
            world.setBlockState(trunk.add(x, y, z), leaves);
        }
        for (int y = 0; y <= 4; y++) world.setBlockState(trunk.up(y), Blocks.OAK_LOG.getDefaultState());
        }
        // Sunk a block into the slab, its portal's foot at the player's level, as the sealed scene's control has it.
        BlockPos frame = new BlockPos(o.getX() + 12, o.getY() - 1, o.getZ() - 2);
        for (int a = 0; a <= 3; a++) {
            world.setBlockState(frame.south(a), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(a).up(4), Blocks.OBSIDIAN.getDefaultState());
        }
        for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.up(up), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(3).up(up), Blocks.OBSIDIAN.getDefaultState());
        }
        var portal = Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.Z);
        for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.south(a).up(up), portal, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        var player = f.player();
        context.getWorld().setTimeOfDay(1000);
        player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
        player.setVelocity(Vec3d.ZERO);
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
        f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
    }
}
