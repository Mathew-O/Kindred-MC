package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player still under its own roof, a few blocks below the trees it knows, does not give those trees
 * up because it cannot walk to them yet; it climbs out and goes to them.
 *
 * Technical, STAGED (F-25c4cr3), after F-25c4cr2's slow fixture runs: at y=-7, three below the top under its own roof,
 * its walks to all three known trees were refused ("No walkable route") in one tick, each set aside with its column, and
 * at the top it explored away from them. Staged: a wide plateau of stone raised clear of the world's floor, open ground
 * on top under the sky, no edge near; the player in a covered pocket {@value #BELOW} below the top's first air layer (its
 * feet and head cells open, one block of stone over its head), a short covered stair it came down behind it; no way in
 * recorded, so its climb digs a staircase up, its heading set away from the stair. Three oak trees on top, 20 to 28 off,
 * their logs remembered as seen before it went down (set through the campaign's knowledge; trees it saw, not a
 * hidden-world read). The kit: a stone pickaxe and bread, no sticks, planks or logs. Daylight held. Passes when it holds
 * a log with no step looking elsewhere for logs ("Explore … for logs", "Cut through … for logs") shown before it. Fails
 * when such a step is shown before it holds a log, or no log within {@value #LOG_BY} ticks. The staging check: a "Walk to
 * logs" step shown while it is still in its pocket, before any climb step.
 *
 * With F-25c4gs1's log line, STAGED: the same ground, and once its climb has begun a plank is set against each trunk, as if
 * somebody had built there, so its gather's own rule ("built in") keeps out all three at the top. Passes when the line is
 * said once, naming that rule for each of the three; the first case passes only with the line never said.
 */
public final class NativeCoveredWalkGameTests implements FabricGameTest {
    /** How far below the top's first air layer its feet stand. */
    static final int BELOW = 3;
    /** The plateau's half width and its stone's depth below the top. */
    static final int HALF = 30, DEEP = 10;
    /** Ticks from the goal's start by which it must hold a log. */
    static final int LOG_BY = 3_000;
    /** Ticks it plays on after F-25c4gs1's line, to see it said once. */
    static final int SAID_ONCE_FOR = 200;
    /** Ticks it waits once the ground is set, for the sky light to settle. */
    static final int SETTLE = 60;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "coveredWalk", tickLimit = LOG_BY + 1_000)
    public void underItsOwnRoofARefusedWalkToATreeItKnowsDoesNotGiveTheTreeUp(TestContext context) {
        climbsTowardItsTrees(context, "Rooftree", false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "coveredWalkBuiltIn", tickLimit = LOG_BY + 1_000)
    public void upAndAskingForNoneOfItsTreesItSaysOnceWhichRuleKeepsThemOut(TestContext context) {
        climbsTowardItsTrees(context, "Rooflog", true);
    }

    /** The scene; {@code builtIn}: planks set against its trees' trunks once it climbs, so it asks for none at the top. */
    private static void climbsTowardItsTrees(TestContext context, String name, boolean builtIn) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] top = new BlockPos[1];
        long[] built = {-1}, started = {-1};
        boolean[] walkedFromPocket = {false}, climbed = {false};
        String[] lookedAway = {null};
        boolean[] planked = {false};
        long[] said = {-1};
        StringBuilder steps = new StringBuilder();
        String[] lastStep = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // t: the top's first air layer over the pocket; the plateau's stone from DEEP below it.
                    BlockPos t = top[0] = f.player().getBlockPos().up(DEEP + 6).toImmutable();
                    BlockPos low = t.add(-HALF, -DEEP, -HALF), high = t.add(HALF, 10, HALF);
                    FixtureGround.keep(context, low, high);
                    for (BlockPos cell : BlockPos.iterate(low, high)) {
                        world.setBlockState(cell, cell.getY() < t.getY() ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState(),
                                net.minecraft.block.Block.NOTIFY_LISTENERS);
                    }
                    // The pocket: feet and head open, one block of stone over its head.
                    BlockPos feet = t.down(BELOW);
                    world.setBlockState(feet, Blocks.AIR.getDefaultState());
                    world.setBlockState(feet.up(), Blocks.AIR.getDefaultState());
                    // The covered stair it came down, behind it to the east: feet a step lower each block, head room over.
                    for (int x = 1; x <= 3; x++) for (int y = -x; y <= -x + 2; y++) world.setBlockState(feet.add(x, y, 0), Blocks.AIR.getDefaultState());
                    // Three oaks on top, west, 20 to 28 off.
                    for (BlockPos foot : List.of(t.add(-20, 0, -6), t.add(-24, 0, 7), t.add(-28, 0, 0))) tree(world, foot);
                    world.setTimeOfDay(1_000);
                    built[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - built[0] >= SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos t = top[0];
                    BlockPos feet = t.down(BELOW);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 90, 10);
                    player.setVelocity(Vec3d.ZERO);
                    world.setTimeOfDay(1_000);
                    var campaign = f.runtime.campaignForTest(f.id);
                    // STAGED: the trees it saw before it went down, of this world, or its first look round forgets them (F-22c215).
                    campaign.knowledge().in(world.getRegistryKey().getValue().toString());
                    for (BlockPos foot : List.of(t.add(-20, 0, -6), t.add(-24, 0, 7), t.add(-28, 0, 0))) {
                        for (int y = 0; y < 5; y++) campaign.knowledge().remember(WorldKnowledge.Kind.LOG, foot.up(y));
                    }
                    started[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    // STAGED: its digs heading west, away from the stair it came down.
                    campaign.groundStoodInForTest(feet, feet, Direction.WEST);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    var bots = f.runtime.panelBots(Actor.console());
                    var player = f.player();
                    context.assertTrue(!bots.isEmpty() && player != null && player.isAlive(), "Its panel and body");
                    String progress = bots.getFirst().goalProgress();
                    long at = context.getTick() - started[0];
                    int up = player.getBlockY() - top[0].getY();
                    if (!progress.equals(lastStep[0])) {
                        lastStep[0] = progress;
                        steps.append(" @").append(at).append(" y").append(up).append(" ").append(progress).append(";");
                    }
                    if (progress.contains("Climb")) climbed[0] = true;
                    if (!climbed[0] && progress.contains("Walk to logs")) walkedFromPocket[0] = true;
                    if (builtIn && climbed[0] && !planked[0]) {
                        // STAGED: a plank against each trunk, at its foot.
                        for (BlockPos foot : List.of(top[0].add(-20, 0, -6), top[0].add(-24, 0, 7), top[0].add(-28, 0, 0))) {
                            for (int y = 0; y < 5; y++) context.getWorld().setBlockState(foot.add(1, y, 0), Blocks.OAK_PLANKS.getDefaultState());
                        }
                        planked[0] = true;
                    }
                    var lines = f.runtime.campaignForTest(f.id);
                    if (builtIn) {
                        if (said[0] < 0 && lines.treesNotAskedLinesForTest() > 0) said[0] = at;
                        String shown = steps.length() > 1500 ? "..." + steps.substring(steps.length() - 1500) : steps.toString();
                        // A while on after it is said, to see it said once.
                        context.assertTrue(said[0] >= 0 && at - said[0] >= SAID_ONCE_FOR || at > LOG_BY, "The line, or the limit: " + shown);
                        KindredMod.LOGGER.info("Covered walk, built in: {} line(s), the first at {}; {}", lines.treesNotAskedLinesForTest(), said[0], shown);
                        return;
                    }
                    int logs = 0;
                    for (int slot = 0; slot < player.getInventory().size(); slot++) {
                        ItemStack stack = player.getInventory().getStack(slot);
                        if (stack.isIn(ItemTags.LOGS)) logs += stack.getCount();
                    }
                    boolean looking = progress.contains("for logs") && (progress.contains("Explore ") || progress.contains("Cut through "));
                    if (logs == 0 && lookedAway[0] == null && looking) lookedAway[0] = "at " + at + " ticks, " + up + " from the top: " + progress;
                    String tail = steps.length() > 1500 ? "..." + steps.substring(steps.length() - 1500) : steps.toString();
                    context.assertTrue(logs > 0 || lookedAway[0] != null || at > LOG_BY,
                            "A log, a look elsewhere for logs, or the limit: " + tail);
                    KindredMod.LOGGER.info("Covered walk: {} after {} ticks; {}", logs > 0 ? "a log" : lookedAway[0] != null ? "looked away" : "no log", at, tail);
                })
                .createAndAdd(() -> {
                    String tail = steps.length() > 1500 ? "..." + steps.substring(steps.length() - 1500) : steps.toString();
                    context.assertTrue(walkedFromPocket[0], "A walk to logs from its pocket first, as staged: " + tail);
                    var campaign = f.runtime.campaignForTest(f.id);
                    int lines = campaign.treesNotAskedLinesForTest();
                    String line = campaign.treesNotAskedLastForTest();
                    if (builtIn) {
                        context.assertTrue(lines == 1, "The line said once, not " + lines + " times: " + line + "; " + tail);
                        context.assertTrue(line.split("\\) built in", -1).length == 4, "Its rule for each of the three trees: " + line);
                        f.runtime.stop();
                        return;
                    }
                    context.assertTrue(lines == 0, "No line where it asks for its trees: " + line);
                    context.assertTrue(lookedAway[0] == null, "To the trees it knew, not a look elsewhere " + lookedAway[0] + ": " + tail);
                    int logs = 0;
                    for (int slot = 0; slot < f.player().getInventory().size(); slot++) {
                        ItemStack stack = f.player().getInventory().getStack(slot);
                        if (stack.isIn(ItemTags.LOGS)) logs += stack.getCount();
                    }
                    context.assertTrue(logs > 0, "A log within " + LOG_BY + " ticks: " + tail);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** An oak: five logs and persistent leaves round its top. */
    private static void tree(net.minecraft.server.world.ServerWorld world, BlockPos foot) {
        var leaves = Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 3; y <= 5; y++) {
            if (Math.abs(x) + Math.abs(z) <= (y == 5 ? 1 : 3)) world.setBlockState(foot.add(x, y, z), leaves);
        }
        for (int y = 0; y < 5; y++) world.setBlockState(foot.up(y), Blocks.OAK_LOG.getDefaultState());
    }
}
