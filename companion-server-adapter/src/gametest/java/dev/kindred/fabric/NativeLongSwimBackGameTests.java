package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Locale;

/**
 * In plain terms: a player far out in the water swims back to the dry ground it last stood on, and climbs out there; it is not led out to sea again as it arrives.
 *
 * Technical: F-25c4if, after e40c21's 31102026 Kindred. STAGED: {@link NativeSwimBackGameTests}' pool, a pad of bedrock at its west edge the player has stood on; set {@value #OUT} out, some 700 ticks of swimming.
 */
public final class NativeLongSwimBackGameTests implements FabricGameTest {
    static final int R = NativeSwimBackGameTests.R, OUT = 70, BOUND = 1200;

    @GameTest(templateName = NativeSwimBackGameTests.SEA, skyAccess = true, batchId = "longSwimBack", tickLimit = 2400)
    public void atTheEndOfALongSwimBackItClimbsOut(TestContext context) {
        String name = "Longswim";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2300);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_goto", " swim back set out", "F-25c4fp", "F-25c4if", " starts moving");
        BlockPos[] at = {null};
        long[] set = {-1}, onPad = {-1}, firstDry = {-1}, planned = {-1};
        int[] dry = {0}, left = {0}, empty = {0};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos p = at[0] = context.getAbsolutePos(NativeSwimBackGameTests.MIDDLE).toImmutable();
                    FixtureGround.keep(context, p.add(-R - 1, -5, -R - 1), p.add(R + 1, 4, R + 1));
                    for (int x = -R - 1; x <= R + 1; x++) for (int z = -R - 1; z <= R + 1; z++) for (int y = -5; y <= 4; y++) {
                        boolean pool = Math.abs(x) <= R && Math.abs(z) <= R && y >= -3 && y <= 0, rim = (Math.abs(x) > R || Math.abs(z) > R) && y <= 3;
                        boolean pad = x >= -R && x <= -R + 2 && Math.abs(z) <= 1 && y >= -3 && y <= 0;
                        world.setBlockState(p.add(x, y, z), (pad || rim || y < -3 ? Blocks.BEDROCK : pool ? Blocks.WATER : Blocks.AIR).getDefaultState());
                    }
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    player.getInventory().setStack(1, new ItemStack(Items.CRAFTING_TABLE));
                    player.getInventory().setStack(2, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    place(f, p.add(-R + 1, 1, 0), false);
                    onPad[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    // On the pad for as long as its tick needs to note it.
                    place(f, at[0].add(-R + 1, 1, 0), false);
                    context.assertTrue(context.getTick() - onPad[0] >= 60, "On the pad a while");
                    place(f, at[0].add(-R + 1 + OUT, 0, 0), true);
                    lines.clear();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"); // Only now: no walk of its goal's under way out there.
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long t = context.getTick() - set[0];
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        if (planned[0] < 0 && progress.contains(NativeSwimBackGameTests.SWIM_BACK)) planned[0] = t;
                        if (progress.contains("waiting for a feasible step")) empty[0]++;
                        boolean stands = t >= 20 && player.isOnGround() && !player.isTouchingWater();
                        if (stands) { dry[0]++; if (firstDry[0] < 0) firstDry[0] = t; }
                        if (t < BOUND) throw new GameTestException("Watching: " + t);
                        String told = String.format(Locale.ROOT, "swim back planned at %d; %d ticks with no step in its plan; first dry at %d, dry for %d ticks of %d; at the end at %s from the pool's middle; %s", planned[0], empty[0], firstDry[0], dry[0], t,
                                player.getBlockPos().subtract(at[0]).toShortString(), String.join("; ", lines.stream().filter(l -> !l.contains(" goal at ")).limit(14).toList()));
                        String end = firstDry[0] < 0 ? "Not out" : "";
                        KindredMod.LOGGER.info("Long-swim-back fixture: {}; {}", end.isEmpty() ? "PASS" : "FAIL " + end, told);
                        verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void place(NativePaidSkillsGameTests.Fixture f, BlockPos cell, boolean water) {
        var player = f.player();
        player.refreshPositionAndAngles(cell.getX() + 0.5, cell.getY() - (water ? 0.4 : 0), cell.getZ() + 0.5, player.getYaw(), player.getPitch());
        player.setVelocity(0, 0, 0);
        player.setAir(player.getMaxAir());
    }
}
