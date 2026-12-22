package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;
import java.util.Map;

/**
 * In plain terms: an AI player walking by lava keeps out of it.
 *
 * Technical: F-25c6n9. TRACE ONLY as yet, no criteria: the walk that took 303 Sol and Echo into the lava at 97, 68, -81
 * (e40c12r, main 6927f5d8), on that ground cut from the world the run left (x 86 to 114, y 60 to 78, z -114 to -68, in a shell
 * of bedrock), logged each tick.
 */
public final class NativeLavaSideWalkGameTests implements FabricGameTest {
    private static BlockPos at303(int x, int y, int z) { return new BlockPos(x - 85, y - 58, z + 115); }

    @GameTest(templateName = "kindred_gametest:lavafall-303", batchId = "lavaSide303a", tickLimit = 1500)
    public void pastTheLavafallA(TestContext context) { run(context, "Lavasidea", at303(101, 68, -78)); }

    @GameTest(templateName = "kindred_gametest:lavafall-303", batchId = "lavaSide303b", tickLimit = 1500)
    public void pastTheLavafallB(TestContext context) { run(context, "Lavasideb", at303(99, 68, -80)); }

    @GameTest(templateName = "kindred_gametest:lavafall-303", batchId = "lavaSide303c", tickLimit = 1500)
    public void pastTheLavafallC(TestContext context) { run(context, "Lavasidec", at303(103, 68, -77)); }

    private static BlockPos at606(int x, int y, int z) { return new BlockPos(x - 35, y - 80, z - 25); }

    @GameTest(templateName = "kindred_gametest:lavarim-606", batchId = "lavaSide606a", tickLimit = 1500)
    public void ontoTheRimA(TestContext context) { run(context, "Lavarima", at606(44, 89, 38), at606(44, 89, 62), at606(0, 0, 0)); }

    @GameTest(templateName = "kindred_gametest:lavarim-606", batchId = "lavaSide606b", tickLimit = 1500)
    public void ontoTheRimB(TestContext context) { run(context, "Lavarimb", at606(44, 89, 39), at606(46, 89, 63), at606(0, 0, 0)); }

    @GameTest(templateName = "kindred_gametest:lavarim-606", batchId = "lavaSide606c", tickLimit = 1500)
    public void ontoTheRimC(TestContext context) { run(context, "Lavarimc", at606(43, 89, 37), at606(68, 89, 39), at606(0, 0, 0)); }

    private static void run(TestContext context, String name, BlockPos start) { run(context, name, start, at303(92, 71, -112), at303(0, 0, 0)); }

    private static void run(TestContext context, String name, BlockPos start, BlockPos goal, BlockPos origin) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos from = context.getAbsolutePos(start), to = context.getAbsolutePos(goal);
        BlockPos zero = context.getAbsolutePos(origin);
        int[] tick = {0};
        boolean[] over = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.refreshPositionAndAngles(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(to.getX()), "y", String.valueOf(to.getY()),
                            "z", String.valueOf(to.getZ()), "range", "2", "partial", "true", "avoid", "true", "engage", "minecraft:blaze"));
                    context.runAtEveryTick(() -> {
                        var p = f.player();
                        if (p == null || over[0] || tick[0] > 300) return;
                        var v = p.getVelocity();
                        KindredMod.LOGGER.info(String.format(Locale.ROOT, name + " t=%d x=%.2f y=%.2f z=%.2f v=(%.3f,%.3f,%.3f) ground=%s sprint=%s lava=%s fire=%d", tick[0]++,
                                p.getX() - zero.getX(), p.getY() - zero.getY(), p.getZ() - zero.getZ(), v.x, v.y, v.z, p.isOnGround(), p.isSprinting(), p.isInLava(), p.getFireTicks()));
                    });
                })
                .createAndAdd(() -> context.assertTrue(tick[0] > 300, "Walking: " + tick[0]))
                .createAndAdd(() -> { over[0] = true; f.runtime.stop(); })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
