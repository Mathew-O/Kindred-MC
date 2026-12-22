package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * F-25c6y, STAGED. e40c11 (97a9e8f), seed 20261030, two deaths to a magma cube at the fortress. Sol (tick 64343): a fight
 * broke off at 9.6 health with the cube within 8, and it chose "Pick up lapis lazuli / iron pickaxe" and "inventory full -
 * Drop surplus …", walking toward the cube; it re-engaged at 9.6, fell to 2.9 and died backing off. Kindred (tick 42341):
 * it broke off at 3.2 health and ran twenty "Drop surplus" goals backing off; a failed "Take cover" place left cobblestone
 * in its hand, and it died in the tick it re-engaged, holding it. The drop's guard was {@code threats()}, which wants the
 * mob's target to be the player and is empty below six health.
 *
 * <p>Staged: level stone ground by day, a magma cube with no AI held each tick at a set distance from the player, in its
 * sight, its target nobody (so {@code threats()} reads nothing, as it read nothing in the scenes). The rule: while a hostile
 * it sees is within 6, no surplus drop and no walk to a loose drop; once none is, both as before; and a task that ends with
 * no weapon in hand and such a hostile within 4.5 has the weapon held again that tick.
 */
public class NativeDistractionGameTests implements FabricGameTest {
    private static final int MID = 60;
    /** Ticks the cube is held near before it is taken away. */
    private static final int HELD = 100;
    /** Ticks after the cube goes (or from the start, with none) for the drop or the pickup to happen. */
    private static final int AFTER = 200;

    /** (a) A full inventory of surplus, the cube 4 off: no drop while it is there; once it is gone, a drop. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "distractionDropHeld", tickLimit = 500)
    public void aFullInventoryWithAMagmaCubeFourOffDropsNothingUntilItIsGone(TestContext context) {
        dropCase(context, "Dropheld", true);
    }

    /** (d) The control for (a): with no cube, the drop within {@link #AFTER} ticks, as before. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "distractionDropAlone", tickLimit = 500)
    public void aFullInventoryWithNothingNearDropsItsSurplus(TestContext context) {
        dropCase(context, "Dropalone", false);
    }

    /** (b) Diamonds on the floor 3 off, the cube 4 off: no walk to them while it is there; once it is gone, picked up. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "distractionPickupHeld", tickLimit = 500)
    public void aDropWithAMagmaCubeFourOffIsNotWalkedToUntilItIsGone(TestContext context) {
        pickupCase(context, "Pickheld", true);
    }

    /** (d) The control for (b): with no cube, the diamonds picked up within {@link #AFTER} ticks, as before. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "distractionPickupAlone", tickLimit = 500)
    public void aDropWithNothingNearIsPickedUp(TestContext context) {
        pickupCase(context, "Pickalone", false);
    }

    /**
     * (c) Cobblestone in hand, a stone sword on the hotbar, the cube 2.5 off: a place onto the cube's own cell ends, and
     * within a tick of its end the sword is in hand. Kindred died holding the block its failed cover place left there.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "distractionWeaponBack", tickLimit = 300)
    public void aPlaceThatEndsWithAMagmaCubeInReachLeavesTheSwordInHand(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        normal(context);
        MagmaCubeEntity[] cube = new MagmaCubeEntity[1];
        java.util.UUID[] before = {null};
        boolean[] asked = {false};
        long[] ended = {-1};
        String[] hand = {""};
        boolean[] said = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    arena(context);
                    f.runtime.createNative(f.source, "Weaponback");
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> stand(context, f))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var min = context.getAbsolutePos(new BlockPos(MID - 6, 1, MID - 6));
                    var max = context.getAbsolutePos(new BlockPos(MID + 6, 4, MID + 6));
                    f.runtime.nativePatch(f.source, f.id, min, max, "minecraft:stone");
                })
                .createAndAdd(() -> context.assertTrue(!f.runtime.nativeSetupStatus(Actor.console(), f.id).pending(), "Scope acknowledged"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 16));
                    player.getInventory().selectedSlot = 1;
                    player.setHealth(12);
                    context.getWorld().setTimeOfDay(6000);
                    cube[0] = cube(context, player, 2.5);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> {
                    hold(cube[0], f.player(), 2.5);
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    before[0] = record == null ? null : record.actionId();
                    // Onto the stone under the cube's own cell: the cell over it is the cube's, as Kindred's cover place was
                    // obstructed. Whether it is placed or not, the task ends with cobblestone in hand.
                    BlockPos under = BlockPos.ofFloored(cube[0].getX(), cube[0].getY() - 0.5, cube[0].getZ());
                    asked[0] = f.runtime.nativePlace(f.source, f.id, under, "up", 1) == 1;
                    context.assertTrue(asked[0], "Place accepted");
                })
                .createAndAdd(() -> {
                    hold(cube[0], f.player(), 2.5);
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    if (ended[0] < 0 && record != null && !record.actionId().equals(before[0]) && record.state().terminal()) ended[0] = context.getTick();
                    context.assertTrue(ended[0] >= 0 && context.getTick() > ended[0], "The place to end");
                    hand[0] = net.minecraft.registry.Registries.ITEM.getId(f.player().getMainHandStack().getItem()).getPath();
                })
                .createAndAdd(() -> {
                    if (!said[0]) KindredMod.LOGGER.info("F-25c6y fixture: Weaponback's place ended at tick {}; in hand the tick after: {}", ended[0], hand[0]);
                    said[0] = true;
                    context.assertTrue(hand[0].equals("stone_sword"), "The sword in hand within a tick of the place's end, with a magma cube 2.5 off; in hand: " + hand[0]);
                    cube[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The re-hold's pass lives inside the task's own lease (F-25c6y): a stop revokes it synchronously, and the re-hold called
     * after the stop (as a late callback would) changes nothing. A place runs with cobblestone in hand, a stone sword on the
     * hotbar and the cube 2.5 off; it is stopped, and in the same tick the re-hold is called: the slot is as it was, the pass
     * closed, and the tick after too.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "distractionWeaponStopped", tickLimit = 300)
    public void aStopBeforeTheReholdLeavesTheHandAsItWas(TestContext context) {
        reholdCase(context, "Stopheld", true);
    }

    /** The control: the same with no stop, the place still running under its lease: the re-hold holds the sword. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "distractionWeaponLeased", tickLimit = 300)
    public void underARunningTasksLeaseTheReholdHoldsTheSword(TestContext context) {
        reholdCase(context, "Leaseheld", false);
    }

    private static void reholdCase(TestContext context, String name, boolean stopped) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        normal(context);
        MagmaCubeEntity[] cube = new MagmaCubeEntity[1];
        boolean[] changed = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    arena(context);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> stand(context, f))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var min = context.getAbsolutePos(new BlockPos(MID - 6, 1, MID - 6));
                    var max = context.getAbsolutePos(new BlockPos(MID + 6, 4, MID + 6));
                    f.runtime.nativePatch(f.source, f.id, min, max, "minecraft:stone");
                })
                .createAndAdd(() -> context.assertTrue(!f.runtime.nativeSetupStatus(Actor.console(), f.id).pending(), "Scope acknowledged"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 16));
                    player.getInventory().selectedSlot = 1;
                    context.getWorld().setTimeOfDay(6000);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                // A task running first, with nothing near (a cube in reach is struck by its survival rules, which keeps it
                // busy): a place onto its own cell, which it stands in, refused after some ticks.
                .createAndAdd(() -> context.assertTrue(f.runtime.nativePlace(f.source, f.id, f.player().getBlockPos().down(), "up", 1) == 1, "Place accepted"))
                .createAndAdd(() -> {
                    // In one step, on the server thread, nothing else acting between: the cube 2.5 off, the stop (or not),
                    // then the re-hold as a late callback would call it, the place still running.
                    cube[0] = cube(context, f.player(), 2.5);
                    if (stopped) f.runtime.nativeLifecycle(f.source, "stop", f.id);
                    changed[0] = f.runtime.weaponBackForTest(f.id);
                    context.assertFalse(f.runtime.weaponBackPassOpenForTest(f.id), "The pass closed after the re-hold");
                    int slot = f.player().getInventory().selectedSlot;
                    if (stopped) context.assertTrue(!changed[0] && slot == 1, "After the stop, the slot as it was: " + slot);
                    else context.assertTrue(changed[0] && slot == 0, "Under the place's lease, the sword held: " + slot);
                })
                .createAndAdd(() -> {
                    int slot = f.player().getInventory().selectedSlot;
                    KindredMod.LOGGER.info("F-25c6y fixture: {} re-hold {}: changed {}, the slot the tick after {}", name,
                            stopped ? "after a stop" : "under the lease", changed[0], slot);
                    context.assertTrue(slot == (stopped ? 1 : 0), "The tick after, the slot " + slot);
                    context.assertFalse(f.runtime.weaponBackPassOpenForTest(f.id), "The pass still closed");
                    cube[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void dropCase(TestContext context, String name, boolean near) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        normal(context);
        MagmaCubeEntity[] cube = new MagmaCubeEntity[1];
        long[] started = {-1}, gone = {-1}, droppedAt = {-1};
        int[] surplus = {0};
        StringBuilder steps = new StringBuilder();
        String[] last = {""};
        boolean[] said = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    arena(context);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> stand(context, f))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    Item[] junk = {Items.COBBLESTONE, Items.ANDESITE, Items.DIORITE, Items.GRAVEL, Items.DIRT, Items.COBBLED_DEEPSLATE};
                    for (int slot = 1; slot < 36; slot++) inventory.setStack(slot, new ItemStack(junk[slot % junk.length], 64));
                    surplus[0] = count(player);
                    player.setHealth(12);
                    player.getHungerManager().setFoodLevel(20);
                    context.getWorld().setTimeOfDay(6000);
                    if (near) cube[0] = cube(context, player, 4);
                    started[0] = context.getTick();
                    if (!near) gone[0] = started[0];
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(6000);
                    long now = context.getTick() - started[0];
                    if (near && gone[0] < 0) {
                        if (now < HELD) {
                            stand(context, f);
                            hold(cube[0], player, 4);
                        } else {
                            cube[0].discard();
                            gone[0] = context.getTick();
                        }
                    }
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        steps.append(" @").append(now).append(" ").append(progress).append(";");
                    }
                    boolean dropping = progress.contains("inventory full") || count(player) < surplus[0];
                    if (dropping && droppedAt[0] < 0) droppedAt[0] = context.getTick();
                    // While the cube is held near, nothing dropped.
                    context.assertTrue(droppedAt[0] < 0 || gone[0] >= 0 && droppedAt[0] >= gone[0],
                            "A surplus drop with a magma cube 4 off, at " + (droppedAt[0] - started[0]) + " ticks; its steps:" + steps);
                    context.assertTrue(gone[0] >= 0 && droppedAt[0] >= 0 || gone[0] >= 0 && context.getTick() - gone[0] > AFTER,
                            "Waiting: the cube there or no drop yet");
                })
                .createAndAdd(() -> {
                    if (!said[0]) KindredMod.LOGGER.info("F-25c6y fixture: {} cube {}, dropped at {} ticks, the cube gone at {}; its steps:{}", name,
                            near ? "4 off" : "none", droppedAt[0] < 0 ? -1 : droppedAt[0] - started[0], gone[0] - started[0], steps);
                    said[0] = true;
                    context.assertTrue(droppedAt[0] >= 0, "A surplus drop within " + AFTER + " ticks of " + (near ? "the cube's going" : "the start") + "; its steps:" + steps);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void pickupCase(TestContext context, String name, boolean near) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        normal(context);
        MagmaCubeEntity[] cube = new MagmaCubeEntity[1];
        ItemEntity[] diamonds = new ItemEntity[1];
        long[] started = {-1}, gone = {-1}, walkedAt = {-1}, pickedAt = {-1};
        StringBuilder steps = new StringBuilder();
        String[] last = {""};
        boolean[] said = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    arena(context);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> stand(context, f))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.setHealth(12);
                    player.getHungerManager().setFoodLevel(20);
                    context.getWorld().setTimeOfDay(6000);
                    diamonds[0] = new ItemEntity(context.getWorld(), player.getX() + 3, player.getY(), player.getZ(), new ItemStack(Items.DIAMOND, 3));
                    diamonds[0].setVelocity(Vec3d.ZERO);
                    diamonds[0].setNeverDespawn();
                    context.getWorld().spawnEntity(diamonds[0]);
                    if (near) cube[0] = cube(context, player, 4);
                    started[0] = context.getTick();
                    if (!near) gone[0] = started[0];
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(6000);
                    long now = context.getTick() - started[0];
                    if (near && gone[0] < 0) {
                        if (now < HELD) {
                            stand(context, f);
                            hold(cube[0], player, 4);
                            // Staged: the diamonds held 3 off the player too, so its work does not walk it away from them
                            // before the cube goes (they stay a drop it would walk to, within its eight).
                            if (diamonds[0].isAlive()) {
                                diamonds[0].refreshPositionAndAngles(player.getX() + 3, player.getY(), player.getZ(), 0, 0);
                                diamonds[0].setVelocity(Vec3d.ZERO);
                            }
                        } else {
                            cube[0].discard();
                            gone[0] = context.getTick();
                        }
                    }
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        steps.append(" @").append(now).append(" ").append(progress).append(";");
                    }
                    if (progress.contains("Pick up") && walkedAt[0] < 0) walkedAt[0] = context.getTick();
                    if (player.getInventory().count(Items.DIAMOND) >= 3 && pickedAt[0] < 0) pickedAt[0] = context.getTick();
                    context.assertTrue(walkedAt[0] < 0 || gone[0] >= 0 && walkedAt[0] >= gone[0],
                            "A walk to the diamonds with a magma cube 4 off, at " + (walkedAt[0] - started[0]) + " ticks; its steps:" + steps);
                    context.assertTrue(gone[0] >= 0 && pickedAt[0] >= 0 || gone[0] >= 0 && context.getTick() - gone[0] > AFTER,
                            "Waiting: the cube there or the diamonds not yet picked up");
                })
                .createAndAdd(() -> {
                    if (!said[0]) KindredMod.LOGGER.info("F-25c6y fixture: {} cube {}, walked at {}, picked up at {} ticks, the cube gone at {}; its steps:{}", name,
                            near ? "4 off" : "none", walkedAt[0] < 0 ? -1 : walkedAt[0] - started[0], pickedAt[0] < 0 ? -1 : pickedAt[0] - started[0],
                            gone[0] - started[0], steps);
                    said[0] = true;
                    context.assertTrue(pickedAt[0] >= 0, "The diamonds picked up within " + AFTER + " ticks of " + (near ? "the cube's going" : "the start") + "; its steps:" + steps);
                    if (diamonds[0].isAlive()) diamonds[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Normal difficulty for the test, as before after it: on peaceful a magma cube is removed. */
    private static void normal(TestContext context) {
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
    }

    /** Level stone ground 61 across, open to the sky, inside the plot: room for its work to walk on for the five seconds the cube is held (25 across, it walked off the edge). */
    private static void arena(TestContext context) {
        for (int x = MID - 30; x <= MID + 30; x++) for (int z = MID - 30; z <= MID + 30; z++) {
            context.setBlockState(x, 0, z, Blocks.STONE);
            context.setBlockState(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 8; y++) context.setBlockState(x, y, z, Blocks.AIR);
        }
    }

    /**
     * Where it stands, as staged, held there each tick while the cube is held near: its work's walks covered thirty blocks in
     * the five seconds (to the edge of the ground), and what is judged is what it chooses with the cube and the drop beside it.
     */
    private static void stand(TestContext context, NativePaidSkillsGameTests.Fixture f) {
        var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
        f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        f.player().setVelocity(Vec3d.ZERO);
    }

    /** A medium magma cube with no AI (it neither targets nor strikes), kept from despawning, {@code off} south of the player. */
    private static MagmaCubeEntity cube(TestContext context, net.minecraft.server.network.ServerPlayerEntity player, double off) {
        var cube = EntityType.MAGMA_CUBE.create(context.getWorld());
        cube.setSize(2, true);
        cube.setAiDisabled(true);
        cube.setPersistent();
        cube.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ() + off, 180, 0);
        context.getWorld().spawnEntity(cube);
        return cube;
    }

    /** Staged: held {@code off} south of the player each tick, where it stands, in its sight. */
    private static void hold(MagmaCubeEntity cube, net.minecraft.server.network.ServerPlayerEntity player, double off) {
        cube.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ() + off, 180, 0);
        cube.setVelocity(Vec3d.ZERO);
    }

    /** Everything it carries but its sword: the surplus. */
    private static int count(net.minecraft.server.network.ServerPlayerEntity player) {
        int n = 0;
        var inventory = player.getInventory();
        for (int slot = 1; slot < 36; slot++) n += inventory.getStack(slot).getCount();
        return n;
    }
}
