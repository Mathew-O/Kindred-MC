package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;

/**
 * A move elsewhere whose new place is straight above or below the player goes up or down to it, and does not dig to and
 * fro across the new place's column (F-25c4do2).
 */
public final class NativeRelocateColumnGameTests implements FabricGameTest {

    /**
     * In plain terms: an AI player sent by the watchdog to a place straight below it, in solid rock, digs down to it,
     * rather than stepping one block one way and back again until its time runs out.
     *
     * Technical: F-25c4do2, E-40 iteration 31: "dig toward elsewhere: advance" was 573 completions that each came at once,
     * the largest busy-work family. Where the move's new place is in the player's own column (404 Sol, 5 below; 606
     * Kindred, 6 below), {@code relocateStep}'s dig along takes EAST for dx = dz = 0, advances to x+1, then WEST for
     * dx = -1, and back, until it is within 4 or out of time. STAGED: a player in a two-high pocket in solid stone with a
     * stone pickaxe, its cobblestone already at the plan's target and no wood (a gain ends a move elsewhere, and the
     * stone it digs would be one, as a sword crafted from logs was), by day, on the Nether-portal goal; a move elsewhere begun by the fixture toward the cell six below its
     * feet, as the watchdog begins one. Passes once the move has ended with its feet within four of the new place; fails if
     * it stands in any one cell three times (the flip), or the move ends short.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "relocateColumnDown", tickLimit = 2400)
    public void aMoveElsewhereStraightBelowDigsDownNotToAndFro(TestContext context) {
        column(context, "Columndown", 0, -6, false, false);
    }

    /**
     * In plain terms: an AI player sent by the watchdog to a place straight above it, in solid rock, climbs to it, rather
     * than stepping one block one way and back again until its time runs out.
     *
     * Technical: F-25c4do2, E-40 iteration 31 (`e40a31-0f30534`), 8675309 Sol at 06:12:25: a move elsewhere toward
     * 20, 64, 83 came to its column at Y=32 digging along, and dug to and fro across it, about 300 "advance"s a minute.
     * Its climb had been refused once, and after that {@code relocateStep} digs along only, not up. STAGED: as the case
     * above, with the new place three east and twelve up, and obsidian over the pocket and the cells about it, so the
     * move's first climb is refused and it tunnels along to the new place's column. Passes once the move has ended with its
     * feet within four of the new place; fails if it stands in any one cell three times, or the move ends short.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "relocateColumnUp", tickLimit = 2400)
    public void aMoveElsewhereStraightAboveClimbsNotToAndFro(TestContext context) {
        column(context, "Columnup", 3, 12, true, false);
    }

    /**
     * In plain terms: as the case straight below, but with the new place a block to one side of it: beside the column
     * counts as in it.
     *
     * Technical: F-25c4do2. "In or beside the column" is the new place's own column or a cell from it either way; a
     * staircase down moves a block along at each step, so the move is beside the column as often as in it. STAGED: as the
     * case straight below, the new place one east and six below. Passes and fails as that case does.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "relocateColumnBeside", tickLimit = 2400)
    public void aMoveElsewhereBesideAndBelowDigsDownNotToAndFro(TestContext context) {
        column(context, "Columnside", 1, -6, false, false);
    }

    /**
     * In plain terms: an AI player sent by the watchdog to a place straight below it, with lava in the way between, does
     * not dig down into the lava nor over it: the move ends.
     *
     * Technical: F-25c4do2's control. Up or down in the column is {@code Digger.vertical}, whose staircase down refuses a
     * step with liquid under it or by a cell it would clear (water as lava). STAGED: as the case straight below, with a
     * layer of lava three above the new place across the whole room, held in the stone, so no staircase gets past it (a
     * single lava cell in the column, the staircase went round, safely, and reached the new place). Passes once the move
     * has ended and the player was never in lava nor on fire, the lava still there; fails if it stands in any one cell
     * three times.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "relocateColumnLava", tickLimit = 2400)
    public void aMoveElsewhereStraightBelowPastLavaEndsRatherThanDiggingToIt(TestContext context) {
        column(context, "Columnlava", 0, -6, false, true);
    }

    private static void column(TestContext context, String name, int east, int rise, boolean capped, boolean lava) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] feet = new BlockPos[1];
        BlockPos[] target = new BlockPos[1];
        boolean[] begun = new boolean[1];
        Map<BlockPos, Integer> stood = new HashMap<>();
        BlockPos[] last = new BlockPos[1];
        StringBuilder trail = new StringBuilder();
        String[] flipped = {null};
        boolean[] burnt = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    // Eight in from the plot's corner where the player stands, so the whole room lies inside its field: the field runs
                    // the other way from there, and a room reaching out past the plot was not there to dig in when tests ran beside it.
                    BlockPos p = f.player().getBlockPos().add(8, rise < 0 ? 10 : 1, 8).toImmutable();
                    feet[0] = p;
                    target[0] = p.add(east, rise, 0);
                    int low = Math.min(rise, 0) - 3, high = Math.max(rise, 0) + 4;
                    FixtureGround.keep(context, p.add(-6, low, -6), p.add(9, high, 6));
                    for (BlockPos at : BlockPos.iterate(p.add(-6, low, -6), p.add(9, high, 6))) {
                        boolean pocket = at.getX() == p.getX() && at.getZ() == p.getZ() && (at.getY() == p.getY() || at.getY() == p.getY() + 1);
                        world.setBlockState(at, (pocket ? Blocks.AIR : Blocks.STONE).getDefaultState());
                    }
                    // A layer of lava three above the new place across the whole room, held in the stone: no staircase gets past it.
                    if (lava) for (BlockPos at : BlockPos.iterate(p.add(-5, rise + 3, -5), p.add(8, rise + 3, 5))) world.setBlockState(at, Blocks.LAVA.getDefaultState());
                    // Obsidian over its pocket and the cells about it: the move's first climb is refused, and the move digs along.
                    if (capped) for (BlockPos at : BlockPos.iterate(p.add(-1, 2, -1), p.add(1, 2, 1))) world.setBlockState(at, Blocks.OBSIDIAN.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, -90, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(2, new ItemStack(Items.TORCH, 16));
                    // Its cobblestone already at the plan's target: the stone it digs is no gain, and a gain ends the move. No
                    // wood: with logs its plan crafted a stone sword, a gain, and the move ended there.
                    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 64));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertFalse(f.runtime.panelBots(Actor.console()).getFirst().goalProgress().isEmpty(), "Planned"))
                // Its campaign has had a turn: a move begun before its first has its clock from tick 0, and ended at once where
                // the test ran later than the watchdog's spell into the server's time.
                .createAndAdd(() -> context.assertTrue(f.runtime.campaignForTest(f.id).lastTickForTest() > 0, "Its campaign's first turn"))
                .createAndAdd(() -> {
                    f.runtime.campaignForTest(f.id).relocateForTest(target[0]);
                    begun[0] = true;
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    BlockPos at = player.getBlockPos().toImmutable();
                    if (!at.equals(last[0])) {
                        last[0] = at;
                        int times = stood.merge(at, 1, Integer::sum);
                        if (trail.length() < 1500) trail.append(at.subtract(feet[0]).toShortString().replace(" ", "")).append("; ");
                        if (times >= 3 && flipped[0] == null) flipped[0] = "To and fro: stood at " + at.subtract(feet[0]).toShortString() + " "
                                + times + " times, the new place " + target[0].subtract(feet[0]).toShortString() + ": " + trail;
                    }
                    context.assertTrue(flipped[0] == null, String.valueOf(flipped[0]));
                    var campaign = f.runtime.campaignForTest(f.id);
                    BlockPos to = campaign == null ? null : campaign.relocateTargetForTest();
                    double off = Math.sqrt(at.getSquaredDistance(target[0]));
                    burnt[0] |= player.isInLava() || player.isOnFire();
                    context.assertTrue(!burnt[0], "In the lava at " + at.subtract(feet[0]).toShortString() + ": " + trail);
                    if (to == null && lava) {
                        context.assertTrue(context.getWorld().getFluidState(target[0].up(3)).isStill(), "The lava gone: " + trail);
                        KindredMod.LOGGER.info("Relocate column, lava: ended at {} from the new place; {}", String.format(java.util.Locale.ROOT, "%.1f", off), trail);
                        return;
                    }
                    if (to == null) {
                        context.assertTrue(off < 4.5, "The move ended " + String.format(java.util.Locale.ROOT, "%.1f", off)
                                + " from its new place, at " + at.subtract(feet[0]).toShortString() + ": " + trail);
                        return;
                    }
                    context.assertTrue(false, "On the way: at " + at.subtract(feet[0]).toShortString() + ", "
                            + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; " + trail);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Relocate column {}: reached; {}", rise, trail);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
