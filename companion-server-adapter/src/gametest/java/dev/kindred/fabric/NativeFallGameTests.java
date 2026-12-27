package dev.kindred.fabric;

import dev.kindred.core.ActionRecord;
import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a GameTest: in a real test world, a player dropped twenty-two blocks with a water bucket is
 * checked to pour the water where it is about to land, land unhurt and scoop the water back up, and a player
 * stepping off a sixteen-block pillar onto end stone is checked to do the same. A player with no bucket,
 * dropped twelve blocks, is checked to take exactly the damage the game's own fall rules give.
 *
 * Technical: A long fall broken with a water bucket (E-07d), as a player knocked off a pillar would break it:
 * the native player, idle, is put twenty-two blocks above stone, falls, pours its water on the block it is
 * about to land on, lands in it unhurt and scoops it back up. The control falls twelve blocks with no bucket
 * and is hurt as vanilla reckons it. Both drop only after vanilla's sixty ticks of grace for a player that
 * has just joined, in which it takes no fall damage.
 */
public final class NativeFallGameTests implements FabricGameTest {
    /** Ticks after joining past which vanilla's join invulnerability (sixty ticks) is over. */
    private static final int JOINED = 80;

    private static void shaft(TestContext context) {
        var world = context.getWorld();
        // Its shaft and the ledges set in it, outside the plot: put back as the test ends (F-22c75b).
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(0, 1, 0)), context.getAbsolutePos(new BlockPos(7, 28, 7)));
        for (int x = 0; x <= 7; x++) for (int z = 0; z <= 7; z++) {
            world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.STONE.getDefaultState());
            for (int y = 2; y <= 28; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
        }
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fallClutch", tickLimit = 600)
    public void aLongFallIsBrokenWithWaterAndTheWaterTakenBack(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        boolean[] dropped = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Faller"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                // Vanilla spares a player that has just joined from harm for sixty ticks: the fall comes after that.
                .createAndAdd(() -> context.assertTrue(f.player().age > JOINED, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    shaft(context);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.BREAD, 4));
                    inventory.setStack(3, new ItemStack(Items.WATER_BUCKET));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    player.refreshPositionAndAngles(o.getX() + 3.5, o.getY() + 24, o.getZ() + 3.5, 0, 0);
                    player.fallDistance = 0;
                    dropped[0] = true;
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(player.isOnGround() && activity.work().startsWith("Completed native_clutch"),
                            "Down and the clutch done: " + activity + " " + f.runtime.nativeLastResult(f.id));
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    KindredMod.LOGGER.info("Faller: landed at {} with health {}; {}", player.getBlockPos().toShortString(), player.getHealth(), f.runtime.nativeLastResult(f.id));
                    context.assertTrue(player.isAlive() && player.getHealth() >= 19.5, "Unhurt by a twenty-two block fall: " + player.getHealth());
                    context.assertTrue(player.getInventory().count(Items.WATER_BUCKET) == 1 && player.getInventory().count(Items.BUCKET) == 0,
                            "The water taken back into its bucket");
                    boolean left = false;
                    for (BlockPos pos : BlockPos.iterate(o.add(0, 2, 0), o.add(7, 3, 7))) left |= context.getWorld().getFluidState(pos).isIn(FluidTags.WATER);
                    context.assertFalse(left, "No water left behind");
                    context.assertTrue(record != null && record.kind().equals("native_clutch") && record.state() == ActionRecord.State.VERIFIED,
                            "A verified clutch: " + record);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Feet heights above the test's origin of the zombies down the shaft's side: six apart, two blocks off the way down. */
    private static final int[] LEDGES = {22, 16, 10, 4};

    /**
     * A fall to break with water comes before the goal's fight with the mobs about it (F-25c4p). In the long run on
     * `a286cc8`, Echo jumped twenty-four blocks down to break the fall with water, a zombie by it and a creeper below.
     * A goal's steps are ranked with its player's liking for the work, and Echo likes mining best of the three: its
     * goal's fight with each outranked the water. Each fight was cut short for the fall and chosen again, and the fall
     * killed it. Staged: the shaft; four zombies on ledges down its side, each within four blocks of the way down so
     * that none is left alone after a fight that failed, after the player but without AI and unhurt by blows; the
     * player's liking for mining set to Echo's; its goal running. The sword, the bread and the water are given.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fallFight", tickLimit = 900)
    public void aFallIsBrokenWithWaterBeforeTheGoalsFightWithTheMobsAboutIt(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var zombies = new java.util.ArrayList<net.minecraft.entity.mob.ZombieEntity>();
        // The least health from the drop on: health comes back as it eats, and the last check is tried each tick.
        float[] lowest = {20};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Leaper"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.player().age > JOINED, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> context.assertTrue(f.runtime.socialSetting(f.source, f.id, null, false,
                        dev.kindred.core.Personality.Trait.MINING, 95) == 1, "Its liking for mining set to Echo's"))
                .createAndAdd(() -> context.assertTrue(f.runtime.personalityForFixtures(f.id).mining() == 95, "Mining at 95"))
                .createAndAdd(() -> {
                    shaft(context);
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    for (int y : LEDGES) context.getWorld().setBlockState(o.add(1, y - 1, 3), Blocks.STONE.getDefaultState());
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 4));
                    inventory.setStack(3, new ItemStack(Items.WATER_BUCKET));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1,
                        "Goal accepted"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    var player = f.player();
                    for (int y : LEDGES) {
                        var zombie = net.minecraft.entity.EntityType.ZOMBIE.create(world);
                        if (zombie == null) continue;
                        zombie.refreshPositionAndAngles(o.getX() + 1.5, o.getY() + y, o.getZ() + 3.5, -90, 0);
                        zombie.setAiDisabled(true);
                        zombie.setInvulnerable(true);
                        zombie.setPersistent();
                        world.spawnEntity(zombie);
                        zombie.setTarget(player);
                        zombies.add(zombie);
                    }
                    player.refreshPositionAndAngles(o.getX() + 3.5, o.getY() + 24, o.getZ() + 3.5, 0, 0);
                    player.fallDistance = 0;
                })
                .createAndAdd(() -> context.assertTrue(zombies.size() == LEDGES.length, "Zombies down the shaft"))
                .createAndAdd(() -> {
                    var player = f.player();
                    if (player != null) lowest[0] = Math.min(lowest[0], player.getHealth());
                    context.assertTrue(player != null && player.isOnGround() && player.getY() < context.getAbsolutePos(BlockPos.ORIGIN).getY() + 2.5,
                            "Down the shaft");
                    KindredMod.LOGGER.info("Leaper: down at {} with health {}; {}", player.getBlockPos().toShortString(), player.getHealth(),
                            f.runtime.nativeLastResult(f.id));
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null, "Its body");
                    lowest[0] = Math.min(lowest[0], player.getHealth());
                    context.assertTrue(player.isAlive() && lowest[0] >= 19.5, "Unhurt by a twenty-two block fall: " + lowest[0]);
                    zombies.forEach(net.minecraft.entity.Entity::discard);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fallBare", tickLimit = 600)
    public void withoutABucketAFallHurtsAsVanillaSays(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        float[] fell = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Tumbler"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                // Vanilla spares a player that has just joined from harm for sixty ticks: the fall comes after that.
                .createAndAdd(() -> context.assertTrue(f.player().age > JOINED, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    shaft(context);
                    var player = f.player();
                    player.getInventory().clear();
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    player.refreshPositionAndAngles(o.getX() + 3.5, o.getY() + 14, o.getZ() + 3.5, 0, 0);
                    player.fallDistance = 0;
                })
                .createAndAdd(() -> {
                    fell[0] = Math.max(fell[0], f.player().fallDistance);
                    context.assertTrue(f.player().isOnGround() && f.player().getBlockY() == context.getAbsolutePos(BlockPos.ORIGIN).getY() + 2, "Landed");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    // Vanilla's point a block past three, of the fall it counted (from where the drop began to move).
                    int hurt = dev.kindred.core.tactics.FallClutch.damage(fell[0]);
                    KindredMod.LOGGER.info("Tumbler: a fall of {} blocks left health {}, {} points as vanilla reckons it",
                            String.format(java.util.Locale.ROOT, "%.2f", fell[0]), player.getHealth(), hurt);
                    context.assertTrue(fell[0] > 10 && hurt >= 7, "A long fall counted: " + fell[0]);
                    context.assertTrue(Math.abs(player.getHealth() - (20 - hurt)) < 0.5, "Hurt as vanilla reckons a fall: " + player.getHealth() + " for " + hurt);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * Stranded on a pillar's top in the End's way (E-39f, E-07d) with a water bucket and no pearls: it steps off the
     * edge onto end stone sixteen blocks down and breaks the fall with water, keeping its pearls for the eyes. The
     * route's drop starts the fall; the clutch takes over from it mid-air.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fallStepOff", tickLimit = 900)
    public void offAPillarTheFallIsBrokenWithWaterNotAPearl(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] landing = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Stepper"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.player().age > JOINED, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    // Its field and pillar, outside the plot: put back as the test ends (F-22c75b).
                    FixtureGround.keep(context, o.add(-8, 1, -8), o.add(12, 22, 12));
                    for (int x = -8; x <= 12; x++) for (int z = -8; z <= 12; z++) {
                        world.setBlockState(o.add(x, 1, z), Blocks.END_STONE.getDefaultState());
                        for (int y = 2; y <= 22; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    for (int x = 2; x <= 4; x++) for (int z = 2; z <= 4; z++) for (int y = 2; y <= 17; y++) {
                        world.setBlockState(o.add(x, y, z), Blocks.OBSIDIAN.getDefaultState());
                    }
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(2, new ItemStack(Items.WATER_BUCKET));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    player.refreshPositionAndAngles(o.getX() + 3.5, o.getY() + 18, o.getZ() + 3.5, 0, 0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockY() == context.getAbsolutePos(BlockPos.ORIGIN).getY() + 18, "On the pillar's top"))
                .createAndAdd(() -> {
                    var off = EndFightLeg.stepOff(f.player(), pos -> false);
                    context.assertTrue(off.isPresent(), "End stone to step down onto");
                    landing[0] = off.get().getKey();
                    KindredMod.LOGGER.info("Stepper: off the pillar to {}, {} blocks down", landing[0].toShortString(), off.get().getValue());
                    context.assertTrue(f.runtime.nativeGotoDropping(f.source, f.id, landing[0], 0.8, off.get().getValue()) == 1, "Step off requested");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(player.isOnGround() && player.getBlockY() == context.getAbsolutePos(BlockPos.ORIGIN).getY() + 2
                            && activity.work().startsWith("Completed native_clutch"), "Down by the clutch: " + activity);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    KindredMod.LOGGER.info("Stepper: down at {} with health {}; {}", player.getBlockPos().toShortString(), player.getHealth(), f.runtime.nativeLastResult(f.id));
                    context.assertTrue(player.getHealth() >= 19.5, "Unhurt by a sixteen block drop: " + player.getHealth());
                    context.assertTrue(player.getInventory().count(Items.WATER_BUCKET) == 1, "The water taken back into its bucket");
                    context.assertTrue(record != null && record.kind().equals("native_clutch") && record.state() == ActionRecord.State.VERIFIED,
                            "A verified clutch: " + record);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Blocks of the fall with the bucket in the bag (F-25c4fs): 404 Echo's in e40c14. It takes eight health. */
    private static final int BAG_FALL = 11;
    /** Ticks its goal has, standing, before the fall. */
    private static final int BAG_READY = 100;

    /**
     * In plain terms: a player with its water bucket in its bag and a hotbar slot free, doing its goal, is dropped eleven blocks at
     * six health; it has the bucket to hand by then, breaks the fall with water and lives.
     *
     * Technical: F-25c4fs. STAGED: the shaft; a hundred ticks standing at its foot with its goal running, then the drop, its health set to six.
     * A fall is broken from the hotbar only ({@code PlayerRuntime.clutchSlot}).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fallBagFree", tickLimit = 900)
    public void withItsBucketInTheBagAndASlotFreeAFallIsBroken(TestContext context) {
        bagFall(context, false);
    }

    /** As above, with every hotbar slot holding something, none of it needed: the bucket takes one, never the sword's or the only food's. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fallBagFull", tickLimit = 900)
    public void withItsBucketInTheBagAndTheHotbarFullAFallIsBroken(TestContext context) {
        bagFall(context, true);
    }

    private static void bagFall(TestContext context, boolean full) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = full ? "Fullbar" : "Freebar";
        int[] ticks = {0};
        String[] end = {null}, bar = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.player().age > JOINED, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    shaft(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 4));
                    inventory.setStack(3, new ItemStack(Items.TORCH, 8));
                    if (full) {
                        inventory.setStack(4, new ItemStack(Items.STONE_AXE));
                        inventory.setStack(5, new ItemStack(Items.STONE_SHOVEL));
                        inventory.setStack(6, new ItemStack(Items.COBBLESTONE, 32));
                        inventory.setStack(7, new ItemStack(Items.SHEARS));
                        inventory.setStack(8, new ItemStack(Items.STONE_HOE));
                    }
                    inventory.setStack(20, new ItemStack(Items.WATER_BUCKET));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    player.refreshPositionAndAngles(o.getX() + 3.5, o.getY() + 2, o.getZ() + 3.5, 0, 0);
                    player.fallDistance = 0;
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1,
                        "Goal accepted"))
                .createAndAdd(() -> context.assertTrue(++ticks[0] >= BAG_READY, "Its goal under way"))
                .createAndAdd(() -> {
                    // The shaft whole again, whatever its goal dug in the meantime.
                    shaft(context);
                    var player = f.player();
                    var inventory = player.getInventory();
                    for (int s = 0; s < 9; s++) bar[0] += (s > 0 ? ", " : "") + net.minecraft.registry.Registries.ITEM.getId(inventory.getStack(s).getItem()).getPath();
                    player.setHealth(6);
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    player.refreshPositionAndAngles(o.getX() + 3.5, o.getY() + 2 + BAG_FALL, o.getZ() + 3.5, 0, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    player.fallDistance = 0;
                    ticks[0] = 0;
                })
                .createAndAdd(() -> {
                    ticks[0]++;
                    var player = f.player();
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    if (end[0] == null && (player == null || player.isDead())) end[0] = "died";
                    if (end[0] == null && ticks[0] > 5 && (player.isOnGround() || player.isTouchingWater()) && player.getY() < o.getY() + 3) {
                        end[0] = "lived, health " + player.getHealth();
                    }
                    context.assertTrue(end[0] != null, "Down the shaft");
                    KindredMod.LOGGER.info("Bag fall {}: {}, hotbar {}; {}", name, end[0], bar[0], f.runtime.nativeLastResult(f.id));
                })
                .createAndAdd(() -> {
                    context.assertTrue(end[0].startsWith("lived"), "The fall killed it, its hotbar " + bar[0]);
                    context.assertTrue(bar[0].contains("stone_sword") && bar[0].contains("bread"), "Its sword and its only food still to hand: " + bar[0]);
                })
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
