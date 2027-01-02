package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import java.util.UUID;

/**
 * In plain terms: which want a player takes turns on how it is, not only on what is nearest or listed first, and one it
 * has begun is taken up again after a fight.
 *
 * Technical: E-73 slice 2's state pairs with their two controls and its commitment pair, as
 * docs/proposals/wants-first-slice.md judges them. Authored choices. Everything placed, given and set is the fixture's.
 */
public final class NativeWantsBarsGameTests implements FabricGameTest {
    /** Half a day on with night hardly a worry, and 3,000 ticks before dusk. */
    private static final long EARLY = 6600, DUSK_NEAR = 9000;
    /** A bed's need 0.27 against a weapon's 0.3, both with nothing in sight: scores 10.7 and 12. */
    private static final long NEAR_EVEN = 7600;

    // A sheep is meat too, so the sheep and the cow both stand 24 blocks off: food's way is the nearest of either.
    // The hurt pair: health 10 against 20 at food 12, dusk near, a sword held.
    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsHurt", tickLimit = 600)
    public void hurtItTakesTheCow(TestContext context) {
        pair(context, "", 10, DUSK_NEAR, true, false, "food");
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsWell", tickLimit = 600)
    public void wellItSeesToTheNight(TestContext context) {
        pair(context, "", 20, DUSK_NEAR, true, false, "night");
    }

    // The dusk pair: early against dusk near, well and unarmed, oaks 20 blocks off.
    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsEarly", tickLimit = 600)
    public void earlyItArmsItself(TestContext context) {
        pair(context, "", 20, EARLY, false, true, "defence");
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsLate", tickLimit = 600)
    public void nearDuskItSeesToTheNight(TestContext context) {
        pair(context, "", 20, DUSK_NEAR, false, true, "night");
    }

    // Each control gets one side of each pair wrong, so neither passes a pair.
    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsFixedWell", tickLimit = 600)
    public void controlFixedOrderGetsTheWellSideWrong(TestContext context) {
        pair(context, "fixed", 20, DUSK_NEAR, true, false, "food");
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsFixedEarly", tickLimit = 600)
    public void controlFixedOrderGetsTheEarlySideWrong(TestContext context) {
        pair(context, "fixed", 20, EARLY, false, true, "night");
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsNearestWell", tickLimit = 600)
    public void controlNearestFirstGetsTheWellSideWrong(TestContext context) {
        pair(context, "nearest", 20, DUSK_NEAR, true, false, "food");
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsNearestLate", tickLimit = 600)
    public void controlNearestFirstGetsTheLateSideWrong(TestContext context) {
        pair(context, "nearest", 20, DUSK_NEAR, false, true, "defence");
    }

    // The commitment pair: both end hurt with dusk near; what differs is what was begun before the zombie came.
    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsKeptNight", tickLimit = 900)
    public void theNightBegunIsTakenUpAfterTheFight(TestContext context) {
        commitment(context, "", false, "night");
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsKeptFood", tickLimit = 900)
    public void theFoodBegunIsTakenUpAfterTheFight(TestContext context) {
        commitment(context, "", true, "food");
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsForgetful", tickLimit = 900)
    public void controlWithWhatWasBegunHiddenLosesTheNight(TestContext context) {
        commitment(context, "forgetful", false, "food");
    }

    // Staying: a bed and a weapon wanted within 5 of each other, nothing of either in sight, for 2,000 ticks.
    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsStaying", tickLimit = 2600)
    public void twoWantsNearEachOtherKeepTheirPlace(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2500);
        long[] set = {0}, from = {0};
        int[] changes = {0};
        String[] held = {"none"};
        var seen = new java.util.ArrayList<String>();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Wanter"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(NEAR_EVEN);
                    BlockPos o = ground(context);
                    var player = f.player();
                    player.getInventory().clear();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 2.5, 0, 0);
                    f.runtime.wantsForTest(true);
                })
                .createAndAdd(() -> play(context, f, set))
                .createAndAdd(() -> {
                    if (from[0] == 0) from[0] = context.getWorld().getTime();
                    String now = f.runtime.wantBegunForTest(f.id);
                    if (!now.equals("none") && !now.equals(held[0])) {
                        if (!held[0].equals("none")) changes[0]++;
                        held[0] = now;
                        seen.add(now + " at " + (context.getWorld().getTime() - from[0]));
                    }
                    context.assertTrue(context.getWorld().getTime() - from[0] >= 2000, "Watching");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("E-73 staying: {} changes of mind; {}; time of day {}", changes[0], seen, context.getWorld().getTimeOfDay());
                    context.assertTrue(!seen.isEmpty(), "It wanted something");
                    context.assertTrue(changes[0] <= 1, "At most one change of mind: " + seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    // Pens: hunger takes a free cow and leaves a penned one, though the penned one is nearer, whoever's pen it is.
    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsOwnPen", tickLimit = 1600)
    public void itsOwnPensCowIsLeftAndTheFreeOneTaken(TestContext context) {
        pen(context, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsOtherPen", tickLimit = 1600)
    public void anothersPensCowIsLeftAndTheFreeOneTaken(TestContext context) {
        pen(context, true);
    }

    private static void pen(TestContext context, boolean anothers) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1500);
        net.minecraft.entity.passive.CowEntity[] cows = new net.minecraft.entity.passive.CowEntity[2];
        UUID[] keeper = {null};
        long[] set = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Wanter"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    if (anothers) f.runtime.createNative(f.source, "Keeper");
                })
                .createAndAdd(() -> {
                    keeper[0] = anothers ? f.runtime.playerIdForTest("Keeper") : f.id;
                    context.assertTrue(keeper[0] != null && f.runtime.basesReadyForTest(keeper[0]), "Its record read");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos o = ground(context);
                    // A 7 by 7 ring of fences, its corner 5 east of the player, as the ranch builds one; the free cow 16 south.
                    BlockPos corner = o.add(5, 0, -1);
                    for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
                        if (x == 0 || x == 6 || z == 0 || z == 6) world.setBlockState(corner.add(x, 0, z), Blocks.OAK_FENCE.getDefaultState()
                                .with(net.minecraft.block.FenceBlock.NORTH, z > 0 && (x == 0 || x == 6)).with(net.minecraft.block.FenceBlock.SOUTH, z < 6 && (x == 0 || x == 6))
                                .with(net.minecraft.block.FenceBlock.WEST, x > 0 && (z == 0 || z == 6)).with(net.minecraft.block.FenceBlock.EAST, x < 6 && (z == 0 || z == 6)));
                    }
                    cows[0] = still(context, EntityType.COW, corner.add(1, 0, 3)); // Against its west fence, within a blow from outside.
                    cows[1] = still(context, EntityType.COW, o.add(0, 0, 18));
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.IRON_SWORD));
                    player.setHealth(10);
                    player.getHungerManager().setFoodLevel(12);
                    player.getHungerManager().setSaturationLevel(0);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 2.5, -90, 0);
                    f.runtime.penForTest(keeper[0], corner, "COW");
                    f.runtime.wantsForTest(true);
                })
                .createAndAdd(() -> play(context, f, set))
                .createAndAdd(() -> {
                    context.assertTrue(cows[0].getHealth() == cows[0].getMaxHealth() && cows[0].isAlive(), "The penned cow is left: " + cows[0].getHealth());
                    context.assertTrue(!cows[1].isAlive(), "The free cow is taken: " + cows[1].getHealth());
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("E-73 pen ({}): penned cow {}, free cow {}", anothers ? "another's" : "its own", cows[0].getHealth(), cows[1].getHealth());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static BlockPos ground(TestContext context) {
        var world = context.getWorld();
        BlockPos o = context.getAbsolutePos(new BlockPos(8, 0, 24));
        FixtureGround.keep(context, o.add(-8, -1, -24), o.add(32, 12, 32));
        for (int x = -8; x <= 32; x++) for (int z = -24; z <= 32; z++) {
            world.setBlockState(o.add(x, -1, z), Blocks.GRASS_BLOCK.getDefaultState());
            for (int y = 0; y <= 12; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
        }
        return o;
    }

    private static <E extends MobEntity> E still(TestContext context, EntityType<E> type, BlockPos at) {
        E mob = type.create(context.getWorld());
        mob.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        mob.setAiDisabled(true);
        mob.setPersistent();
        context.getWorld().spawnEntity(mob);
        return mob;
    }

    private static void scene(TestContext context, NativePaidSkillsGameTests.Fixture f, String control, float health, long time, boolean armed, boolean oaks) {
        var world = context.getWorld();
        world.setTimeOfDay(time);
        BlockPos o = ground(context);
        still(context, EntityType.SHEEP, o.add(0, 0, 26));
        still(context, EntityType.COW, o.add(24, 0, 2));
        if (oaks) for (int y = 0; y <= 3; y++) world.setBlockState(o.add(0, y, -18), Blocks.OAK_LOG.getDefaultState());
        var player = f.player();
        player.getInventory().clear();
        if (armed) player.getInventory().setStack(0, new ItemStack(Items.IRON_SWORD));
        player.setHealth(health);
        player.getHungerManager().setFoodLevel(oaks ? 20 : 12); // The dusk pair is fed: food is no want on either side.
        player.getHungerManager().setSaturationLevel(0);
        player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 2.5, 0, 0);
        f.runtime.wantsForTest(true);
        f.runtime.wantControlForTest(control);
    }

    /** Set playing once it has had five seconds to look about, so that its first want is chosen knowing what stands near. */
    private static void play(TestContext context, NativePaidSkillsGameTests.Fixture f, long[] set) {
        if (set[0] == 0) set[0] = context.getWorld().getTime();
        context.assertTrue(context.getWorld().getTime() - set[0] >= 100, "Looking about");
        f.runtime.nativeLifecycle(f.source, "resume", f.id);
        context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
    }

    private static void pair(TestContext context, String control, float health, long time, boolean armed, boolean oaks, String expected) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 550);
        String[] first = {"none"};
        long[] set = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Wanter"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> scene(context, f, control, health, time, armed, oaks))
                .createAndAdd(() -> play(context, f, set))
                .createAndAdd(() -> {
                    if (first[0].equals("none")) first[0] = f.runtime.wantBegunForTest(f.id);
                    context.assertTrue(!first[0].equals("none"), "It wants something");
                })
                .createAndAdd(() -> {
                    String begun = first[0];
                    KindredMod.LOGGER.info("E-73 bar: control '{}', health {}, time {}: {}", control, health, time, begun);
                    context.assertTrue(begun.equals(expected), "Takes " + expected + ", took " + begun);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** {@code food} first: begun hurt by day, then dusk draws near. Else the night first: begun well, then it is hurt. */
    private static void commitment(TestContext context, String control, boolean food, String expected) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 850);
        ZombieEntity[] zombie = new ZombieEntity[1];
        long[] dead = {0};
        long[] set = {0};
        String[] began = {"none"}, after = {"none"};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Wanter"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> scene(context, f, control, food ? 13 : 20, food ? 1000 : DUSK_NEAR, true, false))
                .createAndAdd(() -> play(context, f, set))
                .createAndAdd(() -> {
                    if (began[0].equals("none")) began[0] = f.runtime.wantBegunForTest(f.id);
                    context.assertTrue(began[0].equals(food ? "food" : "night"), "Begun: " + began[0]);
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(DUSK_NEAR);
                    f.player().setHealth(13);
                    zombie[0] = EntityType.ZOMBIE.create(world);
                    var at = f.player().getPos();
                    zombie[0].refreshPositionAndAngles(at.x - 2, at.y, at.z, 0, 0);
                    zombie[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    zombie[0].setPersistent();
                    zombie[0].setHealth(2);
                    zombie[0].setTarget(f.player());
                    world.spawnEntity(zombie[0]);
                })
                .createAndAdd(() -> context.assertTrue(!zombie[0].isAlive(), "It fights the zombie off"))
                .createAndAdd(() -> {
                    if (dead[0] == 0) dead[0] = context.getWorld().getTime();
                    context.assertTrue(context.getWorld().getTime() - dead[0] >= 20, "The fight over");
                    if (after[0].equals("none")) after[0] = f.runtime.wantBegunForTest(f.id);
                })
                .createAndAdd(() -> {
                    String begun = after[0];
                    KindredMod.LOGGER.info("E-73 commitment: control '{}', began {}, health {}: {}", control, food ? "food" : "night", f.player().getHealth(), begun);
                    context.assertTrue(begun.equals(expected), "Takes " + expected + ", took " + begun);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
