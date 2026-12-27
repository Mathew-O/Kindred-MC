package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * In plain terms: a hungry player by a pond, its hotbar full, takes its fishing rod out of its bag and fishes, and keeps its water
 * bucket to hand: it does not go on putting the one where the other was.
 *
 * Technical: F-25c4gk, STAGED, every case, after main-t74's 202 Sol: {@link NativeFishGameTests}' field, the player two blocks from its
 * pond at food 5 with nothing to eat, on its run. Asserted in each: its line is out within {@value #WITHIN} ticks of its goal, the rod
 * having been brought to hand once at the most, and the only water bucket is on the hotbar then.
 *
 * <p>BOTH: nine slots full as Sol's were, the bucket in the last, the rod in the bag. BAG: the bucket in the bag too, a flint in the
 * last slot. FREE, a guard: as BOTH with one slot empty, and the rod goes there.
 */
public final class NativeRodSlotGameTests implements FabricGameTest {
    static final int WITHIN = 600, EMPTY = 4;

    enum Scene { BOTH, BAG, FREE }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "rodSlotBoth", tickLimit = 1600)
    public void withItsBucketInTheLastSlotItsRodTakesAnotherAndItFishes(TestContext context) { run(context, "Rodder", Scene.BOTH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "rodSlotBag", tickLimit = 1600)
    public void withBothInItsBagBothComeToHandAndItFishes(TestContext context) { run(context, "Bagger", Scene.BAG); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "rodSlotFree", tickLimit = 1600)
    public void withASlotFreeItsRodGoesThere(TestContext context) { run(context, "Freer", Scene.FREE); }

    private static int slot(ServerPlayerEntity player, Item item) {
        for (int s = 0; s < 36; s++) if (player.getInventory().getStack(s).isOf(item)) return s;
        return -1;
    }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_swap COMPLETED ");
        BlockPos o = context.getAbsolutePos(new BlockPos(12, 0, 12));
        long[] began = {-1};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeFishGameTests.field(context, o);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    Item[] hotbar = {Items.OAK_PLANKS, Items.OAK_FENCE, Items.SUNFLOWER, Items.STONE_PICKAXE, Items.CHERRY_LOG, Items.STONE_SWORD, Items.WOODEN_PICKAXE,
                            Items.COBBLESTONE, scene == Scene.BAG ? Items.FLINT : Items.WATER_BUCKET};
                    for (int s = 0; s < 9; s++) if (scene != Scene.FREE || s != EMPTY) inventory.setStack(s, new ItemStack(hotbar[s], hotbar[s].getMaxCount() > 1 ? 7 : 1));
                    inventory.setStack(15, new ItemStack(Items.FISHING_ROD));
                    if (scene == Scene.BAG) inventory.setStack(16, new ItemStack(Items.WATER_BUCKET));
                    inventory.selectedSlot = 3;
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(5);
                    player.getHungerManager().setSaturationLevel(0);
                    player.refreshPositionAndAngles(o.getX() + 11.5, o.getY() + 7, o.getZ() + 4.5, -90, 0);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    began[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    // Set once: a later try of this step only repeats it (F-22c181).
                    if (verdict[0] == null) verdict[0] = judge(f.player(), scene, lines, context.getTick() - began[0]);
                    if (verdict[0] == null) throw new GameTestException("Watching: " + (context.getTick() - began[0]));
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Null while it is watched, empty when it did as meant, else what went wrong. */
    private static String judge(ServerPlayerEntity player, Scene scene, List<String> lines, long after) {
        long rods = lines.stream().filter(l -> l.contains("[Rod to hand]")).count(), buckets = lines.stream().filter(l -> l.contains("[Keep the water bucket to hand]")).count();
        int rod = slot(player, Items.FISHING_ROD), water = slot(player, Items.WATER_BUCKET);
        boolean cast = player.fishHook != null;
        String failure = rods > 1 ? "Its rod brought to hand again" : cast && (water < 0 || water > 8) ? "Its water bucket not to hand"
                : cast && scene == Scene.FREE && rod != EMPTY ? "Its rod not in the free slot" : cast ? "" : after >= WITHIN ? "No cast" : null;
        if (failure == null) return null;
        String told = String.format("%s: %d ticks after, rod to hand %d times, bucket %d, rod in %d, bucket in %d, line %s", scene, after, rods, buckets, rod, water, cast ? "out" : "in");
        KindredMod.LOGGER.info("Rod-slot fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
        return failure.isEmpty() ? "" : failure + ": " + told;
    }
}
