package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: where an AI player twice walked down to a lava shore and died in it, does it still go in?
 *
 * Technical: F-25c6n11b, a question and not a case for CI. STAGED on the ground of a death kept by its replay (seed 707, build 375d9a5f, Sol
 * at 36, 30, 5, tick 13309), 33 by 17 by 33, its blocks as they were then, a shell of bedrock at its sides and foot. The walk alone, with no
 * plan running: "Explore east for a fortress" as that log has it, from 38, 37, 9, the
 * highest place of that walk the kept ground holds, to 34, 32, 6. In both deaths one walk was under way from about 10, 34, 6 to the end, and its
 * target is the stand 24 east of where it was given, which on this ground is that one. As in the log: food 18, the iron
 * chestplate, a shield, a stone pickaxe, food in the bag. Not as recorded: overworld, day, no mobs. It says whether it touched lava, whether it
 * died, and the block it last stood on before; never fails for either.
 */
public final class NativeShore707GameTests implements FabricGameTest {
    static final int WATCH = 900;

    private static BlockPos at(int x, int y, int z) { return new BlockPos(x - 20, y - 21, z + 11); }

    @GameTest(templateName = "kindred_gametest:soulshore-707", batchId = "shore707", tickLimit = WATCH + 900)
    public void downToTheShoreOf707(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos from = context.getAbsolutePos(at(38, 37, 9)), to = context.getAbsolutePos(at(34, 32, 6));
        BlockPos zero = context.getAbsolutePos(at(0, 0, 0));
        int[] tick = {0}, touched = {-1}, quiet = {0};
        String[] stood = {"nothing"}, steppedOff = {"-"}, said = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Shoreman"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    player.refreshPositionAndAngles(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    player.getInventory().setStack(9, new ItemStack(Items.BREAD, 30));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(18);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(to.getX()), "y", String.valueOf(to.getY()),
                        "z", String.valueOf(to.getZ()), "range", "2", "partial", "true")))
                .createAndAdd(() -> {
                    if (said[0] != null) return;
                    var player = f.player();
                    tick[0]++;
                    boolean dead = !player.isAlive() || player.getHealth() <= 0;
                    if (touched[0] < 0 && player.isOnGround() && !player.isInLava()) {
                        var on = player.getSteppingPos();
                        stood[0] = Registries.BLOCK.getId(player.getServerWorld().getBlockState(on).getBlock()).getPath() + " at " + on.subtract(zero).toShortString();
                    }
                    if (touched[0] < 0 && (player.isInLava() || dead)) {
                        touched[0] = tick[0];
                        var pos = player.getPos();
                        steppedOff[0] = String.format(Locale.ROOT, "%s, in at %.1f, %.1f, %.1f", stood[0], pos.x - zero.getX(), pos.y - zero.getY(), pos.z - zero.getZ());
                    }
                    String state = f.runtime.nativeTaskForTest(f.id)[1];
                    boolean over = state == null || Set.of("COMPLETED", "BLOCKED", "CANCELLED").contains(state);
                    quiet[0] = tick[0] > 5 && over && player.isOnGround() && !player.isInLava() && !player.isOnFire() ? quiet[0] + 1 : 0;
                    context.assertTrue(dead || quiet[0] >= 20 || tick[0] >= WATCH, "Walking: " + tick[0]);
                    var end = player.getPos();
                    said[0] = String.format(Locale.ROOT, "died %s; touched lava %s; stepped off %s; ended at %.1f, %.1f, %.1f, %d ticks, last stood on %s", dead,
                            touched[0] < 0 ? "never" : "at tick " + touched[0], steppedOff[0], end.x - zero.getX(), end.y - zero.getY(), end.z - zero.getZ(), tick[0], stood[0]);
                    KindredMod.LOGGER.info("Shore 707: {}", said[0]);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
