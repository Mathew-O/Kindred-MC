package dev.kindred.fabric;

import dev.kindred.core.ActionRecord;
import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Map;

/**
 * In plain terms: a GameTest: a player filling a bucket at water while something else changes what it holds (a gravel picked
 * up off the ground, a source that fills itself again at once) carries on, rather than freezing for good as though it
 * could not tell what it had done. Only when something it held is gone does it still stop to be reconciled.
 *
 * Technical (F-25c4bp2): in E-40 rung c's e40c8 (`2933f74`), 606 Kindred, in deep water digging gravel for flint, filled
 * a bucket at 293, 16, 28 as it picked up the drop of the dig before; `NativeBucketAction` found the cell still a source
 * and the inventory changed, settled "Bucket outcome requires reconciliation", and the body was stopped for the last 216.5
 * game minutes of its run. Each case is STAGED: a stone floor with a source set in it two blocks ahead, walled, the player
 * holding one empty bucket and four cobblestone; the fill asked for directly.
 */
public class NativeBucketOutcomeGameTests implements FabricGameTest {
    /** Ticks after the fill is asked for by which its outcome has settled (the skill's own settle is three). */
    private static final int SETTLED = 60;

    /**
     * The fill taken and the source at once a source again, as deep water fills a cell it is taken from: the fill is the
     * player's own, settled so (its bucket of water held), not left to reconcile.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bucketRefilled", tickLimit = 400)
    public void aFillWhoseSourceIsASourceAgainAtOnceIsSettledAsFilledNotLeftToReconcile(TestContext context) {
        run(context, "Refiller", Stage.REFILLED);
    }

    /**
     * A fill at a source its bucket cannot take (water standing in kelp), with a gravel lying at its feet picked up meanwhile:
     * the fill did nothing and the gravel was picked up, settled so (its bucket empty, the gravel held), not left to
     * reconcile.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bucketMissPickup", tickLimit = 400)
    public void aFillThatTakesNothingWhileAGravelIsPickedUpIsSettledAsNoEffectNotLeftToReconcile(TestContext context) {
        run(context, "Misser", Stage.MISSED);
    }

    /**
     * The control: the fill taken and the source a source again, as in the first case, but a cobblestone it held is gone
     * too. Something held is gone that no fill explains, so the outcome is still left to reconcile (AGENTS.md).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bucketSomethingGone", tickLimit = 400)
    public void aFillWithSomethingHeldGoneIsStillLeftToReconcile(TestContext context) {
        run(context, "Loser", Stage.GONE);
    }

    /**
     * A second control: the fill taken at water and the source set back, but the bucket that comes of it is one of lava.
     * No fill of that water explains a bucket of lava, so the outcome is still left to reconcile.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bucketWrongFluid", tickLimit = 400)
    public void aFillAtWaterThatGainsABucketOfLavaIsStillLeftToReconcile(TestContext context) {
        run(context, "Mixer", Stage.WRONG_FLUID);
    }

    private enum Stage { REFILLED, MISSED, GONE, WRONG_FLUID }

    private static void run(TestContext context, String name, Stage stage) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        BlockPos[] water = new BlockPos[1];
        long[] asked = {-1};
        boolean[] staged = {false};
        long[] gravelAt = {-1};
        String[] gravelPhase = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var player = f.player();
                    BlockPos feet = player.getBlockPos();
                    BlockPos source = water[0] = feet.add(0, -1, 2);
                    for (BlockPos at : BlockPos.iterate(source.add(-1, -1, -1), source.add(1, 0, 1))) {
                        if (!at.equals(source)) world.setBlockState(at, Blocks.STONE.getDefaultState());
                    }
                    // Kelp stands in water as a source to the eye and to a bucket's ray, and no bucket takes it.
                    world.setBlockState(source, stage == Stage.MISSED ? Blocks.KELP_PLANT.getDefaultState() : Blocks.WATER.getDefaultState());
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 30);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.BUCKET));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 4));
                })
                .createAndAdd(() -> {
                    BlockPos source = water[0];
                    f.runtime.nativeTaskForFixtures(f.source, f.id, "native_bucket", Map.of("x", String.valueOf(source.getX()),
                            "y", String.valueOf(source.getY()), "z", String.valueOf(source.getZ()), "mode", "fill"));
                    asked[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    // A body stopped for reconciliation leaves the world; the outcome is read then, as an assertion, not a crash.
                    if (player == null) {
                        context.assertTrue(context.getTick() - asked[0] >= SETTLED, "Settled");
                        return;
                    }
                    var inventory = player.getInventory();
                    // The fill taken: the source set back at once, as the deep water round it fills the cell again; for the
                    // control, a cobblestone held is gone with it.
                    if (!staged[0] && stage != Stage.MISSED && ItemMoves.count(inventory, Items.WATER_BUCKET) > 0) {
                        staged[0] = true;
                        context.getWorld().setBlockState(water[0], Blocks.WATER.getDefaultState());
                        if (stage == Stage.GONE) inventory.removeStack(1, 1);
                        if (stage == Stage.WRONG_FLUID) {
                            for (int slot = 0; slot < inventory.size(); slot++) {
                                if (inventory.getStack(slot).isOf(Items.WATER_BUCKET)) inventory.setStack(slot, new ItemStack(Items.LAVA_BUCKET));
                            }
                        }
                        KindredMod.LOGGER.info("Bucket outcome ({}): the fill taken {} ticks after it was asked for; the source set back{}", name,
                                context.getTick() - asked[0], stage == Stage.GONE ? ", and a cobblestone held gone" : stage == Stage.WRONG_FLUID ? ", and the bucket made one of lava" : "");
                    }
                    // A gravel at its feet once the use has taken its evidence of what it held, picked up then, before it settles
                    // (F-22c144): staged on a fixed delay from the ask, the gravel was sometimes held before the use took that
                    // evidence (its dispatch slower than the delay), and there was no pickup between for the case to settle.
                    if (stage == Stage.MISSED && gravelAt[0] < 0) {
                        String phase = f.runtime.nativeActionStatus(Actor.console(), f.id).phase();
                        if (java.util.Set.of("PREPARING", "DISPATCHING", "READY", "ISSUED").contains(phase)) {
                            var gravel = new ItemEntity(context.getWorld(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.GRAVEL));
                            gravel.setVelocity(Vec3d.ZERO);
                            gravel.setPickupDelay(0);
                            context.getWorld().spawnEntity(gravel);
                            gravelAt[0] = context.getTick() - asked[0];
                            gravelPhase[0] = phase;
                        } else if (!"NOT_PREPARED".equals(phase) && !"NONE".equals(phase)) {
                            gravelAt[0] = Long.MAX_VALUE; // Past the window: the staging missed, said below.
                            gravelPhase[0] = phase;
                        }
                    }
                    if (stage == Stage.MISSED && !staged[0] && ItemMoves.count(inventory, Items.GRAVEL) > 0) {
                        staged[0] = true;
                        KindredMod.LOGGER.info("Bucket outcome ({}): the gravel picked up {} ticks after the fill was asked for; {} empty bucket, {} water",
                                name, context.getTick() - asked[0], ItemMoves.count(inventory, Items.BUCKET), ItemMoves.count(inventory, Items.WATER_BUCKET));
                    }
                    context.assertTrue(context.getTick() - asked[0] >= SETTLED, "Settled");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    var inventory = player == null ? null : player.getInventory();
                    String held = inventory == null ? "nothing: its body is out of the world" : ItemMoves.count(inventory, Items.BUCKET) + " empty, " + ItemMoves.count(inventory, Items.WATER_BUCKET)
                            + " water, " + ItemMoves.count(inventory, Items.GRAVEL) + " gravel, " + ItemMoves.count(inventory, Items.COBBLESTONE) + " cobblestone";
                    KindredMod.LOGGER.info("Bucket outcome ({}): {}; holds {}", name, record, held);
                    if (stage == Stage.GONE || stage == Stage.WRONG_FLUID) {
                        context.assertTrue(record != null && record.state() == ActionRecord.State.UNCERTAIN,
                                "Still left to reconcile: " + record + "; holds " + held);
                    } else {
                        context.assertTrue(record != null && record.state() != ActionRecord.State.UNCERTAIN, "Not left to reconcile: " + record + "; holds " + held);
                        context.assertTrue(inventory != null, "Its body still in the world: " + record);
                        // Settled by what it holds, with the outcome's own marker in its evidence.
                        var settled = stage == Stage.REFILLED ? ActionRecord.State.VERIFIED : ActionRecord.State.FAILED;
                        if (stage == Stage.MISSED) context.assertTrue(gravelAt[0] >= 0 && gravelAt[0] != Long.MAX_VALUE,
                                "Staged: the gravel set at its feet once the use had taken its evidence (its phase " + gravelPhase[0] + ")");
                        String marker = stage == Stage.REFILLED ? "settled as filled: the cell a source again" : "settled as no effect: loose items picked up";
                        context.assertTrue(record.state() == settled && String.valueOf(record).contains(marker),
                                "Settled " + settled + ", \"" + marker + "\": " + record);
                        if (stage == Stage.REFILLED) {
                            context.assertTrue(staged[0], "The fill was taken");
                            context.assertTrue(ItemMoves.count(inventory, Items.WATER_BUCKET) == 1 && ItemMoves.count(inventory, Items.BUCKET) == 0,
                                    "Its bucket of water held: " + held);
                        } else {
                            context.assertTrue(ItemMoves.count(inventory, Items.BUCKET) == 1 && ItemMoves.count(inventory, Items.GRAVEL) == 1,
                                    "Its empty bucket and the gravel held: " + held);
                        }
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
