package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.ActionRecord;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a player hurt and out of food below ground, at the end of a tunnel with no way back, puts a block up
 * between itself and a zombie after it, and keeps it there while the zombie is about; it climbs on for food some other
 * way or once the zombie is gone, rather than digging its own cover out at once and letting the zombie in.
 *
 * Technical: F-25c4cy. In ReplayGameTests' echo-73670 on #83's CI (run 42583923691) the player, at four health with no
 * food and the way off refused, took cover from a zombie; with the zombie out of sight the goal's next step was the
 * hungry climb, which dug that same block ("Climb toward the surface for food: clear" the cell "Take cover from zombie"
 * had just filled), three times over, and the zombie killed it. Staged: the end of a cut, a step up from it into a passage
 * two high, the cut's other sides obsidian but for a niche one deep, stone over the player's head and obsidian over that, so
 * that from where it stands its only staircase up is the step toward the zombie, whose landing is where its cover goes, as
 * the replay's was (from the niche another goes up into the stone beside the passage);
 * the player hurt and hungry with no food, cobblestone and a stone pickaxe, a zombie set on it from five blocks off along the
 * passage. Once the cover has held for half a minute the zombie is removed, as though it gave up.
 */
public final class NativeCoverClimbGameTests implements FabricGameTest {

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "coverClimb", tickLimit = 2400)
    public void itKeepsItsCoverFromAZombieAndClimbsForFoodOnceItIsGone(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        net.minecraft.entity.mob.ZombieEntity[] zombie = new net.minecraft.entity.mob.ZombieEntity[1];
        // Its cover: the first of the cut's cells toward the zombie (x 2 to 5 along z 3, y 2 to 4) filled with cobblestone.
        BlockPos[] cover = new BlockPos[1];
        long[] coveredAt = {-1};
        boolean[] gone = {false};
        int[] startY = {0};
        // Once dug out with the zombie about, the test has failed, whatever comes after.
        String[] failed = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Covered"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null, "Its body");
                    // The player's cell at x 1 (y 2 and 3) at the end of the cut, a step up east (x 2, y 2) into a passage two
                    // high (x 2 to 7, y 3 and 4) where the zombie is. Round the player's cell obsidian, which its stone
                    // pickaxe cannot break, but a niche one deep to the north, the stone over its head, and obsidian over
                    // that: from where it stands its only staircase up is the step east, whose landing is where its cover
                    // from the zombie goes, as the replay's was. From the niche, another goes up east into the stone.
                    for (int x = 0; x <= 7; x++) for (int z = 0; z <= 6; z++) for (int y = 1; y <= 6; y++) {
                        boolean open = x == 1 && (z == 3 || z == 2) && (y == 2 || y == 3)
                                || x >= 2 && z == 3 && (y == 3 || y == 4);
                        boolean hard = x <= 1 && (y <= 3 || y == 5);
                        context.setBlockState(x, y, z, open ? Blocks.AIR : hard ? Blocks.OBSIDIAN : Blocks.STONE);
                    }
                    var at = context.getAbsolute(new net.minecraft.util.math.Vec3d(1.5, 2, 3.5));
                    player.refreshPositionAndAngles(at.x, at.y, at.z, 90, 0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.selectedSlot = 0;
                    // Hurt and out of food, in daylight: the goal's hungry climb is what comes after any fight.
                    player.setHealth(4);
                    player.getHungerManager().setFoodLevel(8);
                    context.getWorld().setTimeOfDay(1000);
                    startY[0] = player.getBlockY();
                    zombie[0] = FixtureGround.hostile(context, net.minecraft.entity.EntityType.ZOMBIE, new net.minecraft.util.math.Vec3d(6.5, 3, 3.5));
                    zombie[0].setTarget(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var world = context.getWorld();
                    context.assertTrue(failed[0] == null, failed[0] == null ? "" : failed[0]);
                    context.assertTrue(player != null && player.isAlive(), "Its body, alive; cover " + cover[0] + ", "
                            + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    if (cover[0] == null) {
                        for (int x = 2; x <= 5 && cover[0] == null; x++) for (int y = 3; y <= 4 && cover[0] == null; y++) {
                            BlockPos cell = context.getAbsolutePos(new BlockPos(x, y, 3));
                            if (world.getBlockState(cell).isOf(Blocks.COBBLESTONE)) {
                                cover[0] = cell;
                                coveredAt[0] = world.getTime();
                            }
                        }
                    }
                    if (cover[0] != null && !gone[0]) {
                        boolean standing = !world.getBlockState(cover[0]).isAir();
                        boolean near = zombie[0].isAlive() && zombie[0].squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(cover[0])) <= 6 * 6;
                        if (!standing && near) {
                            failed[0] = "Its cover at " + cover[0].toShortString() + " dug out with the zombie "
                                    + String.format("%.1f", Math.sqrt(zombie[0].squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(cover[0]))))
                                    + " blocks off; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                            context.assertTrue(false, failed[0]);
                        }
                        // Held for half a minute: the zombie removed, as though it gave up (staged).
                        if (world.getTime() - coveredAt[0] >= 600) {
                            zombie[0].discard();
                            gone[0] = true;
                        }
                    }
                    context.assertTrue(gone[0], "Cover " + (cover[0] == null ? "not yet taken" : "held at " + cover[0].toShortString()) + "; "
                            + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                })
                .createAndAdd(() -> {
                    // With the zombie gone, on with the climb for food: up from where it stood.
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), "Its body, alive");
                    context.assertTrue(player.getBlockY() > startY[0], "Climbing on once the zombie is gone: at " + player.getBlockPos().toShortString()
                            + "; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                })
                .createAndAdd(() -> {
                    f.runtime.stop();
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record == null || record.state() != ActionRecord.State.UNCERTAIN, "No uncertain action: " + record);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
    /**
     * The same cut with no zombie: hurt and out of food, it climbs for food out of the cut, and once up through the stone,
     * the sky over it, it does not walk back down to the cut's floor to look for animals there; it goes on up to the top.
     * In #194's CI (attempt 1) and in every run of the first test since, the climb reached two up (−56), the goal took
     * that for the surface and looked for animals instead, and the look's walks took it back down to the floor (−58),
     * where, the sky three blocks off, it still counted as up: north, south, north, south, the climb never taken again
     * (F-22c65). Staged: as the first, the zombie left out.
     */
    /** How long "In reach" is watched, in ticks after its scene is set: the half-minute Covered's cover is held for. */
    static final int IN_REACH_WATCH = 600;

    /**
     * In plain terms: the same cut, at the moment its climb for food has brought the player out beside the passage with the
     * zombie in reach on the diagonal and no way off: it lives through it.
     *
     * Technical: F-25c4dh12, "In reach", copied from CoverClimb's recorded moment on 2b2652d6 (Actions 51049304786, half 2,
     * run 2), relative to that plot (10599188, -60, -1453257): its cover put up at (2, 3, 3) ("Take cover from zombie"); its
     * climb for food cleared (1, 4, 3), (1, 4, 2), (2, 3, 2), (2, 4, 2), (2, 5, 2) and (3, 4, 2), stepped up to (2, 3, 2), and
     * was clearing (3, 5, 2) when "Back off from zombie" was refused ("No walkable route") with the zombie 1.8 off in reach
     * ("F-25c4eb: Covered passed over (3, 4, 3): zombie"), at 4.0 health, food 8, saturation 5.0, a stone pickaxe in hand
     * ("fight starts with zombie: health 4.0, food 8, saturation 5.0, armour 0, weapon stone_pickaxe"). STAGED: that cut, that
     * cover and those cleared cells; the player at (2, 3, 2), the stone pickaxe and 32 cobblestone (Covered's 32, one put up,
     * one picked up), health 4, food 8, saturation 5, day; a zombie, its own AI on, its target the player, at (4.0, 3, 3.5),
     * 1.8 off on the diagonal; the goal started. Passes if the player is alive {@value #IN_REACH_WATCH} ticks on; fails on
     * its death. The zombie is not removed.
     *
     * <p>Amended (the lead's word, for F-25c4dh12's exception: no hold while its own way out makes headway): as first staged
     * it began at the refusal with no history, so no headway could be seen and it could not show the exception. Now it
     * begins before the recording's last climb clear, as recorded: (3, 4, 2) not yet cleared (the recording's "Climb toward
     * the surface for food: clear (3, 4, 2)" came next, then "(3, 5, 2)" cancelled for the zombie, then the refusal), the
     * other cleared cells as before; and the zombie two along the passage, at (5.5, 3, 3.5), out of reach (2.85 off), coming
     * on (STAGED: the recording does not give where the zombie was a step before; it was in reach at the refusal that
     * followed). Copied, not tuned: the same cut, cover, items, health and food; criteria unchanged.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "coverClimbInReach", tickLimit = 1200)
    public void outOfItsCutWithTheZombieInReachAndNoWayOffItLives(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        net.minecraft.entity.mob.ZombieEntity[] zombie = new net.minecraft.entity.mob.ZombieEntity[1];
        long[] setAt = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Reached"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null, "Its body");
                    for (int x = 0; x <= 7; x++) for (int z = 0; z <= 6; z++) for (int y = 1; y <= 6; y++) {
                        boolean open = x == 1 && (z == 3 || z == 2) && (y == 2 || y == 3)
                                || x >= 2 && z == 3 && (y == 3 || y == 4);
                        boolean hard = x <= 1 && (y <= 3 || y == 5);
                        context.setBlockState(x, y, z, open ? Blocks.AIR : hard ? Blocks.OBSIDIAN : Blocks.STONE);
                    }
                    // As recorded: its cover, and the cells its climb for food had cleared.
                    context.setBlockState(2, 3, 3, Blocks.COBBLESTONE);
                    // Amended: (3, 4, 2), the recording's last climb clear before the refusal, left for the scene to clear.
                    for (int[] c : new int[][] {{1, 4, 3}, {1, 4, 2}, {2, 3, 2}, {2, 4, 2}, {2, 5, 2}}) context.setBlockState(c[0], c[1], c[2], Blocks.AIR);
                    var at = context.getAbsolute(new net.minecraft.util.math.Vec3d(2.5, 3, 2.5));
                    player.refreshPositionAndAngles(at.x, at.y, at.z, 90, 0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.selectedSlot = 0;
                    player.setHealth(4);
                    player.getHungerManager().setFoodLevel(8);
                    player.getHungerManager().setSaturationLevel(5);
                    context.getWorld().setTimeOfDay(1000);
                    zombie[0] = FixtureGround.hostile(context, net.minecraft.entity.EntityType.ZOMBIE, new net.minecraft.util.math.Vec3d(5.5, 3, 3.5));
                    zombie[0].setTarget(player);
                    setAt[0] = context.getWorld().getTime();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long ticks = context.getWorld().getTime() - setAt[0];
                    context.assertTrue(player != null && player.isAlive(), "Alive through the zombie in reach: dead at " + ticks + " ticks; "
                            + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    context.assertTrue(ticks >= IN_REACH_WATCH, "Watching: " + ticks);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("In reach fixture: alive at {} health after {} ticks, the zombie {}", f.player().getHealth(), IN_REACH_WATCH,
                            zombie[0].isAlive() ? "alive" : "dead");
                    if (zombie[0].isAlive()) zombie[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "cutHungryUp", tickLimit = 2400)
    public void upOutOfTheCutForFoodItDoesNotWalkBackDownToItsFloor(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        int[] startY = {0};
        int[] highest = {Integer.MIN_VALUE};
        String[] backDown = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Covered"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null, "Its body");
                    for (int x = 0; x <= 7; x++) for (int z = 0; z <= 6; z++) for (int y = 1; y <= 6; y++) {
                        boolean open = x == 1 && (z == 3 || z == 2) && (y == 2 || y == 3)
                                || x >= 2 && z == 3 && (y == 3 || y == 4);
                        boolean hard = x <= 1 && (y <= 3 || y == 5);
                        context.setBlockState(x, y, z, open ? Blocks.AIR : hard ? Blocks.OBSIDIAN : Blocks.STONE);
                    }
                    var at = context.getAbsolute(new net.minecraft.util.math.Vec3d(1.5, 2, 3.5));
                    player.refreshPositionAndAngles(at.x, at.y, at.z, 90, 0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                // The cover as built, its light too: built a tick before, the light not yet worked out, one copy of
                // three read the sky over its floor and took the floor for where it was last under the sky.
                .createAndAdd(() -> context.assertTrue(!context.getWorld().isSkyVisible(f.player().getBlockPos().up()), "Under its cover"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.selectedSlot = 0;
                    player.setHealth(4);
                    player.getHungerManager().setFoodLevel(8);
                    context.getWorld().setTimeOfDay(1000);
                    startY[0] = player.getBlockY();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    context.assertTrue(player != null && player.isAlive(), "Its body, alive");
                    highest[0] = Math.max(highest[0], player.getBlockY());
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    // Up two or more and then back on the cut's floor, still hungry: the walk back down the climb was for.
                    if (backDown[0] == null && highest[0] >= startY[0] + 2 && player.getBlockY() <= startY[0] && player.isOnGround()) {
                        backDown[0] = "Back down on the cut's floor after climbing to " + highest[0] + ": at " + player.getBlockPos().toShortString() + "; " + progress;
                    }
                    context.assertTrue(backDown[0] == null, String.valueOf(backDown[0]));
                    // On top of the stone, under the sky: up out of it.
                    context.assertTrue(player.getBlockY() >= startY[0] + 5 && player.isOnGround(), "Not up on top yet: at "
                            + player.getBlockPos().toShortString() + ", highest " + highest[0] + "; " + progress);
                })
                .createAndAdd(() -> {
                    f.runtime.stop();
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record == null || record.state() != ActionRecord.State.UNCERTAIN, "No uncertain action: " + record);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
