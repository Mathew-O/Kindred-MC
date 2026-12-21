package dev.kindred.fabric;

import dev.kindred.core.ActionRecord;
import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a GameTest: in a real test world, a player fighting a hoglin with a lava trench at its back
 * is checked to step away from the edge within a second and never be thrown in. A player whose goal is under
 * way, with a hoglin coming at it from ten blocks off, is checked to keep out of its reach most of the time,
 * little hurt and never striking it; and a player the hoglin is already on is checked to fight back with its
 * sword, kill it and live.
 *
 * Technical: A fight with an edge at the player's back (F-25c6, from staged run 9, where a hoglin's toss
 * threw the player into the lava at a fortress's foot): a hoglin stands in reach in front of it, with a lava
 * trench right behind it. A player steps round the mob, off the edge, before trading hits; so must the native
 * player, and it never goes in.
 */
public final class NativeEdgeFightGameTests implements FabricGameTest {
    /** Past this age the player has none of vanilla's sixty ticks of join grace left: a blow on it lands. */
    private static final int JOINED = 80;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "edgeFight", tickLimit = 900)
    public void aHoglinWithLavaAtThePlayersBackNeverThrowsItIn(TestContext context) {
        edgeFight(context, false, 0);
    }

    /**
     * STAGED (E-07e2; first on the parked F-25c6o branch, 95073c59, from CI on #584 82f1cde1): as {@link #aHoglinWithLavaAtThePlayersBackNeverThrowsItIn}, with the fight
     * begun past vanilla's sixty ticks of join grace. The first test's fight starts the second the player joins, so a hoglin
     * blow before the step off the edge ends does no damage and tosses nothing (main ×20: swings at ticks 2 to 19, the first
     * hurt at tick 58 or later). In CI the body was past the grace: it took 2.3 damage within the first second and was
     * thrown into the trench. Past the grace locally every first swing lands, at ticks 6 to 20, while the walking step
     * off takes 8 to 11.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "edgeFightAged", tickLimit = 900)
    public void pastTheJoinGraceAHoglinWithLavaAtItsBackNeverThrowsItIn(TestContext context) {
        edgeFight(context, true, 0);
    }

    /**
     * STAGED (E-07e2, the third way in on the parked F-25c6o branch, 95073c59): as
     * {@link #pastTheJoinGraceAHoglinWithLavaAtItsBackNeverThrowsItIn}, with the player set four blocks east of the trench's
     * edge instead of at it, the hoglin in reach east of it, past the join grace. Counted at the heavy hitters' 3.6, a stance
     * there is safe, and it trades hits where it stands; a hoglin's toss runs 5.4 typically and 6.8 at most (F-25c6i1), so
     * a toss back toward the trench throws it in (on the parked branch: a stance 3.9 off, thrown in at tick 103).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "edgeFightStruck", tickLimit = 900)
    public void fourBlocksFromTheTrenchAHoglinsTossNeverThrowsItIn(TestContext context) {
        edgeFight(context, true, 4);
    }

    private static void edgeFight(TestContext context, boolean aged, int standX) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        HoglinEntity[] hoglin = new HoglinEntity[1];
        boolean[] burned = {false};
        int[] edgeTicks = {0}, hitsTaken = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Edgewise"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(!aged || f.player().age > JOINED, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    for (int x = -5; x <= 9; x++) for (int z = -3; z <= 9; z++) {
                        boolean trench = x >= -3 && x <= -1;
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 0, z)), Blocks.STONE.getDefaultState());
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), trench ? Blocks.LAVA.getDefaultState() : Blocks.STONE.getDefaultState());
                        for (int y = 2; y <= 5; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(standX, 2, 3));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 0);
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    // Within reach from the start: the player trades hits where it stands, its back to the lava.
                    BlockPos at = context.getAbsolutePos(new BlockPos(standX + 2, 2, 3));
                    hoglin[0].refreshPositionAndAngles(at.getX() + 0.3, at.getY(), at.getZ() + 0.5, 90, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    world.spawnEntity(hoglin[0]);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeFight(f.source, f.id, hoglin[0].getUuid(), 0) == 1, "Fight requested"))
                .createAndAdd(() -> {
                    var player = f.player();
                    burned[0] |= player.isInLava();
                    if (player.hurtTime == 9) hitsTaken[0]++;
                    if (player.getX() < context.getAbsolutePos(BlockPos.ORIGIN).getX() + 0.7) edgeTicks[0]++;
                    context.assertFalse(burned[0], "Thrown into the lava");
                    context.assertTrue(!hoglin[0].isAlive() || !player.isAlive(), "The fight goes on: hoglin health " + hoglin[0].getHealth()
                            + ", player " + player.getHealth());
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    KindredMod.LOGGER.info("Edgewise: hoglin dead {}, player health {}, hits taken {}, ticks with its back to the lava {}, in lava {}",
                            !hoglin[0].isAlive(), player.getHealth(), hitsTaken[0], edgeTicks[0], burned[0]);
                    context.assertTrue(player.isAlive() && !burned[0], "It never went into the lava");
                    // With the rule set aside it fought there for 81 ticks, its back to the lava, in three runs of three.
                    context.assertTrue(edgeTicks[0] <= 20, "Off the edge within a second, not trading hits there: " + edgeTicks[0] + " ticks");
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record == null || record.state() != ActionRecord.State.UNCERTAIN, "No uncertain action: " + record);
                    // The trench filled in: batches reuse the same ground, and lava left there burns the next tests.
                    for (int x = -3; x <= -1; x++) for (int z = -3; z <= 9; z++) {
                        context.getWorld().setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.STONE.getDefaultState());
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
    /**
     * A hoglin after the player is left alone where it can be (E-07e). On open ground with the Nether-portal goal under
     * way, a hoglin comes for the player. It pillars two blocks up with its own cobblestone, out of the hoglin's reach,
     * and waits there; it never strikes the hoglin.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinLeftAlone", tickLimit = 1200)
    public void aHoglinAfterThePlayerIsLeftBelowNotFought(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        HoglinEntity[] hoglin = new HoglinEntity[1];
        int[] hitsTaken = {0}, outOfReach = {0};
        long[] start = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Leaver"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    for (int x = -6; x <= 12; x++) for (int z = -6; z <= 16; z++) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.STONE.getDefaultState());
                        for (int y = 2; y <= 8; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 3));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    // Ten blocks off and after the player already, as a hoglin is that has seen it across the Nether.
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 13));
                    hoglin[0].refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    world.spawnEntity(hoglin[0]);
                    hoglin[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    start[0] = world.getTime();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (player.hurtTime == 9) hitsTaken[0]++;
                    if (PortalRunCampaign.outOfReach(player, hoglin[0])) outOfReach[0]++;
                    context.assertTrue(hoglin[0].getHealth() >= hoglin[0].getMaxHealth(), "The hoglin was struck: " + hoglin[0].getHealth());
                    context.assertTrue(context.getWorld().getTime() - start[0] >= 400, "Four hundred ticks with the hoglin about");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    KindredMod.LOGGER.info("Leaver: out of the hoglin's reach {} of 400 ticks, hits taken {}, health {}, hoglin health {}; {}",
                            outOfReach[0], hitsTaken[0], player.getHealth(), hoglin[0].getHealth(),
                            f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    context.assertTrue(player.isAlive() && player.getHealth() >= 12, "Little hurt: " + player.getHealth());
                    context.assertTrue(outOfReach[0] >= 250, "Out of its reach most of the time: " + outOfReach[0] + " of 400 ticks");
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record == null || record.state() != ActionRecord.State.UNCERTAIN, "No uncertain action: " + record);
                    hoglin[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
    /**
     * A hoglin already on the player is fought (E-07e): there is no time to get up out of its reach, and a pillar half
     * built is where its toss throws a player off. In reach and after it from the start, the hoglin is fought back
     * with the player's sword, not left to hit it.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinOnIt", tickLimit = 1200)
    public void aHoglinAlreadyOnThePlayerIsFoughtBack(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        HoglinEntity[] hoglin = new HoglinEntity[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Cornered"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    for (int x = -6; x <= 12; x++) for (int z = -6; z <= 12; z++) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.STONE.getDefaultState());
                        for (int y = 2; y <= 8; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 3));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(20);
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    BlockPos at = context.getAbsolutePos(new BlockPos(5, 2, 3));
                    hoglin[0].refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                    hoglin[0].setImmuneToZombification(true);
                    hoglin[0].setPersistent();
                    world.spawnEntity(hoglin[0]);
                    hoglin[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(!hoglin[0].isAlive() || !f.player().isAlive(), "The fight goes on: hoglin "
                        + hoglin[0].getHealth() + ", player " + f.player().getHealth()))
                .createAndAdd(() -> {
                    var player = f.player();
                    KindredMod.LOGGER.info("Cornered: hoglin dead {}, player health {}", !hoglin[0].isAlive(), player.getHealth());
                    context.assertTrue(player.isAlive() && !hoglin[0].isAlive(), "Fought back and lived: " + player.getHealth());
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record == null || record.state() != ActionRecord.State.UNCERTAIN, "No uncertain action: " + record);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
