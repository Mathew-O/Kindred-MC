package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * In plain terms: a GameTest: a player may use a furnace or a chest it can see, and not one behind a wall,
 * however close it is.
 *
 * Technical: E-75a. Each of {@code smelt}, {@code takeFromContainer} and {@code applyChestMove} twice: the block
 * within 4.5 of the eyes with a solid wall between, which must move nothing, and the same with no wall, which
 * must work.
 */
public final class NativeThroughWallGameTests implements FabricGameTest {
    private static final BlockPos TARGET = new BlockPos(6, 2, 3);
    private static final int SETTLE = 60;

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 350)
    public void aFurnaceBehindAWallIsNotUsed(TestContext context) { furnace(context, true, "WallSmelt"); }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 350)
    public void aFurnaceInSightIsUsed(TestContext context) { furnace(context, false, "SeenSmelt"); }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 350)
    public void aChestBehindAWallIsNotTakenFrom(TestContext context) { take(context, true, "WallTake"); }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 350)
    public void aChestInSightIsTakenFrom(TestContext context) { take(context, false, "SeenTake"); }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 350)
    public void aChestBehindAWallIsNotSorted(TestContext context) { sort(context, true, "WallSort"); }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 350)
    public void aChestInSightIsSorted(TestContext context) { sort(context, false, "SeenSort"); }

    private void furnace(TestContext context, boolean walled, String name) {
        run(context, walled, name, false,
                (world, at) -> {
                    world.setBlockState(at, Blocks.FURNACE.getDefaultState());
                    ((AbstractFurnaceBlockEntity) world.getBlockEntity(at)).setStack(2, new ItemStack(Items.IRON_INGOT, 1));
                },
                f -> context.assertTrue(f.runtime.nativeSmelt(f.source, f.id, context.getAbsolutePos(TARGET), "extract") == 1, "Extract requested"),
                f -> {
                    var furnace = (AbstractFurnaceBlockEntity) context.getWorld().getBlockEntity(context.getAbsolutePos(TARGET));
                    int held = f.player().getInventory().count(Items.IRON_INGOT);
                    context.assertTrue(walled ? held == 0 && furnace.getStack(2).getCount() == 1 : held == 1 && furnace.getStack(2).isEmpty(),
                            "Ingots held " + held + ", left " + furnace.getStack(2).getCount() + " / " + f.runtime.nativeLastResult(f.id));
                    if (walled) refused(context, f, "Furnace is out of sight");
                });
    }

    private void take(TestContext context, boolean walled, String name) {
        run(context, walled, name, true,
                (world, at) -> {
                    world.setBlockState(at, Blocks.CHEST.getDefaultState());
                    ((ChestBlockEntity) world.getBlockEntity(at)).setStack(0, new ItemStack(Items.COBBLESTONE, 3));
                },
                f -> context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_take",
                        Map.of("item", "minecraft:cobblestone", "count", "3")) == 1, "Take requested"),
                f -> {
                    int held = f.player().getInventory().count(Items.COBBLESTONE);
                    context.assertTrue(held == (walled ? 0 : 3), "Cobblestone held " + held + " / " + f.runtime.nativeLastResult(f.id));
                    if (walled) refused(context, f, "The storage is out of sight");
                });
    }

    private void sort(TestContext context, boolean walled, String name) {
        run(context, walled, name, true,
                (world, at) -> {
                    world.setBlockState(at, Blocks.CHEST.getDefaultState());
                    var chest = (ChestBlockEntity) world.getBlockEntity(at);
                    chest.setStack(5, new ItemStack(Items.COBBLESTONE, 10));
                    chest.setStack(9, new ItemStack(Items.COBBLESTONE, 10));
                },
                f -> {
                    BlockPos at = context.getAbsolutePos(TARGET);
                    context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_organize_chest",
                            Map.of("x", String.valueOf(at.getX()), "y", String.valueOf(at.getY()), "z", String.valueOf(at.getZ()))) == 1, "Sort requested");
                },
                f -> {
                    var chest = (ChestBlockEntity) context.getWorld().getBlockEntity(context.getAbsolutePos(TARGET));
                    boolean untouched = chest.getStack(5).getCount() == 10 && chest.getStack(9).getCount() == 10;
                    context.assertTrue(untouched == walled, "Slots 5 and 9 hold " + chest.getStack(5).getCount() + " and "
                            + chest.getStack(9).getCount() + " / " + f.runtime.nativeLastResult(f.id));
                    if (walled) refused(context, f, "Chest is out of sight");
                });
    }

    /** The refusal says why, so that a caller can act on it. */
    private void refused(TestContext context, NativePaidSkillsGameTests.Fixture f, String reason) {
        var status = f.runtime.nativeActivityStatus(Actor.console(), f.id);
        context.assertTrue(status.work().contains(reason), "Said: " + status.work());
    }

    private void run(TestContext context, boolean walled, String name, boolean storage,
                     BiConsumer<net.minecraft.server.world.ServerWorld, BlockPos> place,
                     Consumer<NativePaidSkillsGameTests.Fixture> ask, Consumer<NativePaidSkillsGameTests.Fixture> check) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var min = context.getAbsolutePos(new BlockPos(0, 0, 0));
        var max = context.getAbsolutePos(new BlockPos(7, 5, 7));
        long[] asked = {0};
        var steps = context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Runtime ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    place.accept(context.getWorld(), context.getAbsolutePos(TARGET));
                    if (walled) {
                        for (int z = 0; z <= 7; z++) for (int y = 2; y <= 5; y++) context.setBlockState(5, y, z, Blocks.STONE);
                    }
                    f.runtime.nativePatch(f.source, f.id, min, max, "minecraft:stone");
                })
                .createAndAdd(() -> context.assertTrue(!f.runtime.nativeSetupStatus(Actor.console(), f.id).pending(), "Patch acknowledged"));
        if (storage) {
            steps.createAndAdd(() -> context.assertTrue(f.runtime.nativeStorage(f.source, f.id, context.getAbsolutePos(TARGET)) == 1, "Storage given"))
                    .createAndAdd(() -> context.assertTrue(!f.runtime.nativeSetupStatus(Actor.console(), f.id).pending(), "Storage acknowledged"));
        }
        steps.createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    ask.accept(f);
                    asked[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - asked[0] >= SETTLE, "Settling"))
                .createAndAdd(() -> {
                    check.accept(f);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
