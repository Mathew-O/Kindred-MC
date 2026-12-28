package dev.kindred.fabric;

import dev.kindred.core.ActionRecord;
import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a GameTest: a player falling twenty blocks into a shallow pool, one or two blocks deep and too
 * shallow to break the fall, saves itself with its water bucket as over dry ground. The water it pours lands on the
 * pool's water and the bucket comes back full, so nothing is lost and the player must not be held for a reconcile.
 *
 * Technical: The clutch's inventory check over water (E-07d1). On 31102026 in E-40's iteration 27, second batch,
 * Sol fell from Y=73 into shallow water at Y=61 with its water bucket. The clutch ended in "Clutch conservation check
 * failed; reconcile", and Sol was held for reconciliation for the run's last 10.1 minutes, while the run's item
 * sources balanced (8032 against 8032). {@code NativeClutchAction.landing} reads the pool's bed as the ground, since
 * water has no collision shape. The pour lands on water, and the scoop's own raycast takes a bucket of the pool's
 * water. The fixture stages that: an eight-by-eight pool over stone, the player put twenty blocks above it with a
 * water bucket, bread and a pack of cobblestone. It must end the clutch with its bucket full and nothing lost, and
 * not blocked for reconciliation.
 */
public final class NativeClutchPoolGameTests implements FabricGameTest {
    /** Ticks after joining past which vanilla's join invulnerability (sixty ticks) is over. */
    private static final int JOINED = 80;

    private static void pool(TestContext context, int depth) {
        pool(context, depth, Blocks.STONE.getDefaultState());
    }

    private static void pool(TestContext context, int depth, net.minecraft.block.BlockState bed) {
        var world = context.getWorld();
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(0, 1, 0)), context.getAbsolutePos(new BlockPos(7, 28, 7)));
        for (int x = 0; x <= 7; x++) for (int z = 0; z <= 7; z++) {
            world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), bed);
            for (int y = 2; y <= 28; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)),
                    y < 2 + depth ? Blocks.WATER.getDefaultState() : Blocks.AIR.getDefaultState());
        }
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchPool1", tickLimit = 600)
    public void fallingIntoAPoolOneDeepItsClutchIsNotHeldForAReconcile(TestContext context) {
        fall(context, "Pooled", 1);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchPool2", tickLimit = 600)
    public void fallingIntoAPoolTwoDeepItsClutchIsNotHeldForAReconcile(TestContext context) {
        fall(context, "Pooled", 2);
    }

    /**
     * Pinned unchanged (the lead's word): over dry stone, its pour not to be scooped back (staged: the poured source turned
     * to flowing water as soon as it is poured, as water that runs off would), the clutch verifies as "poured, water left",
     * its bucket empty and nothing else lost, before the fix and after.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchPool3", tickLimit = 600)
    public void overDryStoneAPourNotScoopedBackStillVerifiesAsWaterLeft(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        boolean[] ran = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Spilt"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.player().age > JOINED, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    pool(context, 0);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.BREAD, 4));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(3, new ItemStack(Items.WATER_BUCKET));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    player.refreshPositionAndAngles(o.getX() + 3.5, o.getY() + 22, o.getZ() + 3.5, 0, 0);
                    player.fallDistance = 0;
                })
                .createAndAdd(() -> {
                    // Staged: poured (its bucket empty), the source on the stone is made to run off at once.
                    context.assertTrue(f.player().getInventory().getStack(3).isOf(Items.BUCKET), "Poured");
                    var world = context.getWorld();
                    for (int x = 0; x <= 7; x++) for (int z = 0; z <= 7; z++) {
                        var at = context.getAbsolutePos(new BlockPos(x, 2, z));
                        if (world.getFluidState(at).isStill()) {
                            world.setBlockState(at, Blocks.WATER.getDefaultState().with(net.minecraft.block.FluidBlock.LEVEL, 1));
                            ran[0] = true;
                        }
                    }
                    context.assertTrue(ran[0], "Its poured source found and made to run off");
                })
                .createAndAdd(() -> {
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record != null && record.kind().equals("native_clutch") && record.state() != ActionRecord.State.PREPARED
                            && record.state() != ActionRecord.State.DISPATCHED, "The clutch settled: " + record);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    KindredMod.LOGGER.info("Spilt: {}", record);
                    context.assertTrue(player != null, "Not held for a reconcile: " + record);
                    context.assertTrue(record.state() == ActionRecord.State.VERIFIED && "Native clutch: poured, water left".equals(record.detail()),
                            "Verified as poured, water left: " + record);
                    var inventory = player.getInventory();
                    context.assertTrue(inventory.count(Items.WATER_BUCKET) == 0 && inventory.count(Items.BUCKET) == 1, "Its bucket empty");
                    context.assertTrue(inventory.count(Items.BREAD) == 4 && inventory.count(Items.COBBLESTONE) == 64, "Nothing else lost");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The check is not loosened (the lead's negative case): over dry stone, its cobblestone taken from the pack while it
     * falls, the clutch still ends held for a reconcile, as it does before the fix.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchPool0", tickLimit = 600)
    public void aStackLostInTheFallStillHoldsTheClutchForAReconcile(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        boolean[] taken = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Lost"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.player().age > JOINED, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    pool(context, 0);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.BREAD, 4));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(3, new ItemStack(Items.WATER_BUCKET));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    player.refreshPositionAndAngles(o.getX() + 3.5, o.getY() + 22, o.getZ() + 3.5, 0, 0);
                    player.fallDistance = 0;
                })
                .createAndAdd(() -> {
                    // Staged: once the clutch is under way, its cobblestone goes from the pack, as an item lost would.
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record != null && record.kind().equals("native_clutch"), "The clutch under way: " + record);
                    f.player().getInventory().setStack(1, ItemStack.EMPTY);
                    taken[0] = true;
                })
                .createAndAdd(() -> {
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(taken[0] && record.state() != ActionRecord.State.PREPARED && record.state() != ActionRecord.State.DISPATCHED,
                            "The clutch settled: " + record + " " + f.runtime.nativeLastResult(f.id));
                })
                .createAndAdd(() -> {
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    KindredMod.LOGGER.info("Lost: {}; {}; {}", record, activity, f.runtime.nativeLastResult(f.id));
                    context.assertTrue(record.state() != ActionRecord.State.VERIFIED && String.valueOf(record.detail()).contains("conservation"),
                            "Held for a reconcile, the stack lost: " + record + " " + activity + " " + f.runtime.nativeLastResult(f.id));
                    // What was lost is named for the reconcile: the item, its count and its slot.
                    context.assertTrue(String.valueOf(record.detail()).contains("64 minecraft:cobblestone from slot 1"),
                            "The loss named: " + record.detail());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: a player falling onto leaves pours its water, and the leaves soak it up. It still knows where its water
     * went, takes it back if it can, and plays on. The water there does not soften the landing.
     *
     * Technical: F-22c228. Leaves, slabs and their kind are waterloggable: vanilla puts the bucket's water into the block
     * clicked, not over it. STAGED: as the falls above, onto a floor of leaves that do not decay. Passes if the clutch is
     * VERIFIED, the player is not held, its one bucket is kept and nothing else is gone.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchPool6", tickLimit = 600)
    public void ontoLeavesThatTakeItsWaterItsClutchIsNotHeldForAReconcile(TestContext context) {
        fall(context, "Leafed", 0, LEAVES, false);
    }

    /** As above, onto slabs. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchPool7", tickLimit = 600)
    public void ontoASlabThatTakesItsWaterItsClutchIsNotHeldForAReconcile(TestContext context) {
        fall(context, "Slabbed", 0, Blocks.OAK_SLAB.getDefaultState(), false);
    }

    /** The check is not loosened: onto leaves, its cobblestone gone from the pack as it falls, the clutch still ends held. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchPool8", tickLimit = 600)
    public void ontoLeavesAStackLostInTheFallStillHoldsTheClutchForAReconcile(TestContext context) {
        fall(context, "Leaflost", 0, LEAVES, true);
    }

    /**
     * In plain terms: a player falling onto ground with grass on it saves itself with its water bucket and plays on, though the water stands on the grass and not on the ground.
     *
     * Technical: F-22c265. 20261030 Sol in e40c19 at tick 166,993, over the moss floor of a lush cave, short grass on it (the seed's own ground, made again): "Clutch conservation check
     * failed; reconcile: water buckets 1 to 0, empty buckets 1 to 2, nothing poured seen", and it was out of the game for good. A bucket's look meets what has an outline and no
     * collision, as grass, so its water went over that; the clutch looked for it over the block it lands on, and in that block. STAGED: the drop above onto moss with the plant on it.
     * Passes as the cases above: the clutch VERIFIED, the player not held, its one bucket and all else kept; and unhurt.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchGrass1", tickLimit = 600)
    public void ontoShortGrassItsClutchIsNotHeldForAReconcile(TestContext context) {
        fall(context, "Grassed", 0, Blocks.MOSS_BLOCK.getDefaultState(), Blocks.SHORT_GRASS.getDefaultState(), false);
    }

    /** As above, onto grass two high. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchGrass2", tickLimit = 600)
    public void ontoTallGrassItsClutchIsNotHeldForAReconcile(TestContext context) {
        fall(context, "Tallgrassed", 0, Blocks.MOSS_BLOCK.getDefaultState(), Blocks.TALL_GRASS.getDefaultState(), false);
    }

    /**
     * As above, onto sponge, which drinks the water as it is poured: nowhere to be found, and the bucket says all the same that it was poured. The fall isn't broken there.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchGrass4", tickLimit = 600)
    public void ontoSpongeThatDrinksItsWaterItsClutchIsNotHeldForAReconcile(TestContext context) {
        fall(context, "Sponged", 0, Blocks.SPONGE.getDefaultState(), false);
    }

    /** The check is not loosened: onto grass, its cobblestone gone from the pack as it falls, the clutch still ends held. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchGrass3", tickLimit = 600)
    public void ontoGrassAStackLostInTheFallStillHoldsTheClutchForAReconcile(TestContext context) {
        fall(context, "Grasslost", 0, Blocks.MOSS_BLOCK.getDefaultState(), Blocks.SHORT_GRASS.getDefaultState(), true);
    }

    private static final net.minecraft.block.BlockState LEAVES = Blocks.OAK_LEAVES.getDefaultState().with(net.minecraft.block.LeavesBlock.PERSISTENT, true);

    private static void fall(TestContext context, String name, int depth) {
        fall(context, name, depth, Blocks.STONE.getDefaultState(), false);
    }

    private static void fall(TestContext context, String name, int depth, net.minecraft.block.BlockState bed, boolean lose) {
        fall(context, name, depth, bed, null, lose);
    }

    private static void fall(TestContext context, String name, int depth, net.minecraft.block.BlockState bed, net.minecraft.block.BlockState plant, boolean lose) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.player().age > JOINED, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    pool(context, depth, bed);
                    // A plant on every cell of the bed, set without updates; the two-high one with its upper half.
                    if (plant != null) for (int x = 0; x <= 7; x++) for (int z = 0; z <= 7; z++) {
                        BlockPos at = context.getAbsolutePos(new BlockPos(x, 2, z));
                        int quiet = net.minecraft.block.Block.NOTIFY_LISTENERS | net.minecraft.block.Block.FORCE_STATE;
                        context.getWorld().setBlockState(at, plant, quiet);
                        if (plant.isOf(Blocks.TALL_GRASS)) context.getWorld().setBlockState(at.up(), plant.with(net.minecraft.block.TallPlantBlock.HALF, net.minecraft.block.enums.DoubleBlockHalf.UPPER), quiet);
                    }
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.BREAD, 4));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(3, new ItemStack(Items.WATER_BUCKET));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    player.refreshPositionAndAngles(o.getX() + 3.5, o.getY() + 22, o.getZ() + 3.5, 0, 0);
                    player.fallDistance = 0;
                })
                .createAndAdd(() -> {
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record != null && record.kind().equals("native_clutch"), "The clutch not yet under way: " + record);
                    if (lose) f.player().getInventory().setStack(1, ItemStack.EMPTY);
                })
                .createAndAdd(() -> {
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record != null && record.kind().equals("native_clutch") && record.state() != ActionRecord.State.PREPARED
                                    && record.state() != ActionRecord.State.DISPATCHED,
                            "The clutch settled: " + record + " " + f.runtime.nativeLastResult(f.id));
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    KindredMod.LOGGER.info("{} (pool {} deep): {}; {}; {}; {}", name, depth, player == null ? "its body gone" : "in at "
                            + player.getBlockPos().toShortString() + " with health " + player.getHealth(), record, activity, f.runtime.nativeLastResult(f.id));
                    if (lose) {
                        context.assertTrue(record.state() == ActionRecord.State.UNCERTAIN && String.valueOf(record.detail()).contains("64 minecraft:cobblestone from slot 1"),
                                "Held for a reconcile, the stack lost and named: " + record);
                        f.runtime.stop();
                        return;
                    }
                    context.assertTrue(player != null, "Not held for a reconcile, its body gone: " + record + " " + activity + " " + f.runtime.nativeLastResult(f.id));
                    if (plant != null) context.assertTrue(player.getHealth() >= 20, "The fall broken by its water: " + player.getHealth());
                    var inventory = player.getInventory();
                    context.assertTrue(inventory.count(Items.WATER_BUCKET) + inventory.count(Items.BUCKET) == 1, "Its one bucket kept");
                    context.assertTrue(inventory.count(Items.BREAD) == 4 && inventory.count(Items.COBBLESTONE) == 64, "Nothing else lost");
                    context.assertTrue(record.state() == ActionRecord.State.VERIFIED,
                            "A verified clutch, not held for a reconcile: " + record + " " + activity + " " + f.runtime.nativeLastResult(f.id));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: a player falling onto lava pours its water, and its scoop takes a bucket of the lava instead. It knows
     * exactly what it holds, so it plays on, or dies and comes back, rather than leaving the game for good.
     *
     * Technical: F-22c228. The evaluation run of seed 505, Sol at tick 47,583: a fall of some thirty blocks into lava two
     * deep (its replay's ground: the water poured on the bed, the lava's upper layer between it and the scoop), an empty
     * bucket carried beside the water bucket; "Clutch conservation check failed; reconcile: water buckets 1
     * to 0, empty buckets 1 to 1, poured, not scooped", a lava bucket in its hand, and it left the player list for good.
     * STAGED: the pool above with lava two deep, twenty blocks under it. Passes if the clutch is recorded VERIFIED with the
     * lava taken said in its detail, the player is not held, and a lava bucket stands for the one empty bucket.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchPool4", tickLimit = 600)
    public void overLavaAScoopThatTakesLavaIsNotHeldForAReconcile(TestContext context) {
        overLava(context, "Lavascoop", false);
    }

    /** The check is not loosened: the same scoop of lava, its cobblestone gone from the pack as it falls, still ends held. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "clutchPool5", tickLimit = 600)
    public void overLavaAStackLostInTheFallStillHoldsTheClutchForAReconcile(TestContext context) {
        overLava(context, "Lavalost", true);
    }

    private static void overLava(TestContext context, String name, boolean lose) {
        var clutch = new java.util.concurrent.atomic.AtomicReference<ActionRecord>();
        java.util.function.UnaryOperator<dev.kindred.core.ActionAdmission.Writer> watch = writer -> new dev.kindred.core.ActionAdmission.Writer() {
            @Override public java.util.concurrent.CompletableFuture<ActionRecord> prepare(ActionRecord intent) {
                if ("native_clutch".equals(intent.kind())) clutch.set(intent);
                return writer.prepare(intent);
            }

            @Override public java.util.concurrent.CompletableFuture<ActionRecord> transition(ActionRecord next, long expectedRevision) {
                if ("native_clutch".equals(next.kind())) clutch.set(next);
                return writer.transition(next, expectedRevision);
            }
        };
        var f = new NativePaidSkillsGameTests.Fixture(context, watch, true);
        net.minecraft.server.network.ServerPlayerEntity[] body = {null};
        int[] lava = {0};
        boolean[] taken = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.player().age > JOINED, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    pool(context, 0);
                    // Walled in, so the lava stays where it is put.
                    for (int y = 2; y <= 3; y++) for (int x = 0; x <= 7; x++) for (int z = 0; z <= 7; z++) context.getWorld().setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)),
                            x == 0 || x == 7 || z == 0 || z == 7 ? Blocks.STONE.getDefaultState() : Blocks.LAVA.getDefaultState());
                    var player = body[0] = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.BREAD, 4));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(3, new ItemStack(Items.WATER_BUCKET));
                    inventory.setStack(6, new ItemStack(Items.BUCKET));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    player.refreshPositionAndAngles(o.getX() + 3.5, o.getY() + 22, o.getZ() + 3.5, 0, 0);
                    player.fallDistance = 0;
                })
                .createAndAdd(() -> {
                    context.assertTrue(clutch.get() != null, "The clutch not yet under way");
                    if (lose && !taken[0]) body[0].getInventory().setStack(1, ItemStack.EMPTY);
                    taken[0] = true;
                })
                .createAndAdd(() -> {
                    lava[0] = Math.max(lava[0], body[0].getInventory().count(Items.LAVA_BUCKET));
                    var state = clutch.get().state();
                    context.assertTrue(state != ActionRecord.State.PREPARED && state != ActionRecord.State.DISPATCHED, "The clutch settled: " + clutch.get());
                })
                .createAndAdd(() -> {
                    var record = clutch.get();
                    boolean held = f.runtime.reconciliationBlockedForFixtures(f.id);
                    KindredMod.LOGGER.info("{}: {} ({}); held for reconciliation {}; lava buckets {}; health {}; {}", name, record.state(), record.detail(), held,
                            lava[0], body[0].getHealth(), f.runtime.nativeLastResult(f.id));
                    context.assertTrue(lava[0] == 1, "Its scoop took lava: " + lava[0]);
                    if (lose) {
                        context.assertTrue(record.state() == ActionRecord.State.UNCERTAIN && String.valueOf(record.detail()).contains("64 minecraft:cobblestone from slot 1"),
                                "Held for a reconcile, the stack lost and named: " + record);
                    } else {
                        context.assertTrue(record.state() == ActionRecord.State.VERIFIED && String.valueOf(record.detail()).contains("lava"),
                                "Verified, the lava taken said: " + record);
                        context.assertTrue(!held, "Held for reconciliation: " + f.runtime.nativeLastResult(f.id));
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
