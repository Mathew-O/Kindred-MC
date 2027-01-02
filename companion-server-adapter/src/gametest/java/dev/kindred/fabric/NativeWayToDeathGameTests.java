package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms: a player that wakes after a death has one line in the log saying how far off it died and whether it had a way of its own in there.
 *
 * STAGED (F-25c4iq's log line): on a stone floor by day, waking shut in one cell of bedrock, its way in put into its memory by the fixture, {@value #STEPS} steps with a side trip there and back in it, then killed at its end. Good: one
 * line on waking, with the steps without the side trip and where its daylight was, in the {@value #LIVES} ticks after it.
 */
public final class NativeWayToDeathGameTests implements FabricGameTest {
    static final int STEPS = 12, LIVES = 400;
    /** For the comparison: "off" takes the line out. */
    private static final boolean OFF = "off".equals(System.getenv("KINDRED_TEST_WAY_LINE"));

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "wayToDeath", tickLimit = 1200)
    public void wokenAfterADeathItsWayInIsToldOnce(TestContext context) {
        PortalRunCampaign.tellsWayToDeath = !OFF;
        FixtureGround.whenDone(context, () -> PortalRunCampaign.tellsWayToDeath = true);
        String name = "Waytold";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1100);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c4iq");
        BlockPos wake = context.getAbsolutePos(new BlockPos(20, 2, 20)), dies = wake.east(30);
        ServerPlayerEntity[] dead = {null};
        int[] after = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    NativeNightsGameTests.floor(context, 10, 60, 10, 30);
                    context.getWorld().setTimeOfDay(1000);
                    // It wakes shut in one cell of bedrock, where there is one thing to do: two plays can then be set side by side, with the line and without.
                    for (BlockPos p : BlockPos.iterate(wake.add(-1, -1, -1), wake.add(1, 2, 1))) if (p.getX() != wake.getX() || p.getZ() != wake.getZ() || p.getY() == wake.getY() - 1 || p.getY() == wake.getY() + 2)
                        context.getWorld().setBlockState(p, net.minecraft.block.Blocks.BEDROCK.getDefaultState());
                    NativeFoodStockGameTests.set(f.player(), dies);
                    f.player().setSpawnPoint(context.getWorld().getRegistryKey(), wake, 0, true, false);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.campaignForTest(f.id) != null, "Its campaign under way"))
                .createAndAdd(() -> {
                    dead[0] = f.player();
                    BlockPos at = dead[0].getBlockPos();
                    List<BlockPos> way = new ArrayList<>();
                    for (int i = STEPS; i >= 0; i--) {
                        way.add(at.add(i, 0, 0));
                        if (i == 5) for (int z : new int[] {1, 2, 3, 2, 1, 0}) way.add(at.add(i, 0, z));
                    }
                    f.runtime.campaignForTest(f.id).wayInForTest(at, way);
                    lines.clear();
                    dead[0].kill();
                    context.assertFalse(dead[0].isAlive(), "Killed");
                })
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player() != dead[0] && f.player().isAlive() && ++after[0] > LIVES, "Woken"))
                .createAndAdd(() -> {
                    var told = lines.stream().filter(l -> l.startsWith("F-25c4iq")).toList();
                    KindredMod.LOGGER.info("WAY TO DEATH (line {}): {}", OFF ? "out" : "in", told);
                    if (OFF) context.assertTrue(told.isEmpty(), "No line: " + told);
                    else context.assertTrue(told.size() == 1 && told.getFirst().contains("its own way in there " + STEPS + " steps from daylight at ") && told.getFirst().contains("by day"), "One line, its way in it: " + told);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
