package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * In plain terms: digging its way out from under a lake with no pickaxe, a player that opens a step down takes it. It does not fill the
 * hole again, dig it out again, and so on for minutes (F-25c4gv).
 *
 * 606 Kindred at tick 280,300 of e40c15, as its spell's recording kept it: the ground 33 by 17 by 33, its bag, its hunger and its goal's memory.
 * In the game it stood at 177, 51, -74 and dug and filled 178, 50, -74 260 times in some 7,400 ticks. STAGED in four points: it stands where it
 * stood for the loop, two blocks from where the recording begins; the hour is held; the water on the box's outer faces is stone; what lay
 * dropped is left out.
 * Passes once it stands more than {@value #OFF} blocks from there within {@value #WITHIN} ticks, alive, no cell round it filled twice.
 */
public final class NativeLowerStepTrialGameTests implements FabricGameTest {
    static final int WITHIN = 7_200, OFF = 200;
    /** How far round where it stands each cell is watched. */
    private static final int ROUND = 4;

    @GameTest(templateName = "kindred_gametest:lower-step-505", skyAccess = true, batchId = "lowerStep505", tickLimit = WITHIN + 600)
    public void theStepDownItDigsUnderTheLakeIsTakenAndNotFilledAgain(TestContext context) {
        JsonObject state = read("lower-step-505");
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 500, ReplayGameTests.edits(state));
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        // 177, 51, -74 in the world.
        BlockPos stand = box.add(16, 8, 16);
        long hour = state.get("timeOfDay").getAsLong();
        long[] start = {0};
        int[] most = {0};
        Map<BlockPos, Boolean> open = new HashMap<>();
        Map<BlockPos, Integer> fills = new HashMap<>();
        String[] verdict = {null}, last = {""};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Trialled"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    long before = world.getTimeOfDay();
                    FixtureGround.whenDone(context, () -> world.setTimeOfDay(before));
                    world.setTimeOfDay(hour);
                    var player = f.player();
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 18);
                    player.setVelocity(Vec3d.ZERO);
                    ReplayGameTests.restore(player, state);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(stand), "Where it stood: at "
                        + f.player().getBlockPos().subtract(box).toShortString()))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) == 1, "Goal accepted");
                    var dropped = f.runtime.campaignForTest(f.id).restoreMemory(state.getAsJsonObject("memory"), box, DeathReplays.WIDTH, DeathReplays.HEIGHT,
                            world.getServer().getTicks(), state.get("dimension").getAsString());
                    KindredMod.LOGGER.info("LSTRIAL begins, {} of its memory dropped", dropped.size());
                    start[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(hour);
                    var player = f.player();
                    long t = context.getTick() - start[0];
                    if (player == null || !player.isAlive()) throw new GameTestException("Not alive any more; " + seen);
                    for (BlockPos cell : BlockPos.iterate(stand.add(-ROUND, -ROUND, -ROUND), stand.add(ROUND, 2, ROUND))) {
                        boolean now = world.getBlockState(cell).isAir();
                        Boolean was = open.put(cell.toImmutable(), now);
                        if (was != null && was && !now && world.getFluidState(cell).isEmpty()) most[0] = Math.max(most[0], fills.merge(cell.toImmutable(), 1, Integer::sum));
                    }
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    BlockPos at = player.getBlockPos();
                    if (!progress.equals(last[0]) && seen.length() < 90000) seen.append(t).append(": ").append(at.subtract(stand).toShortString()).append(' ').append(progress).append("; ");
                    last[0] = progress;
                    boolean off = player.isOnGround() && at.getSquaredDistance(stand) > OFF * OFF;
                    if (most[0] >= 3000) verdict[0] = "Filled one cell " + most[0] + " times by tick " + t + ": " + fills + "; " + seen;
                    else if (off && t <= WITHIN) verdict[0] = most[0] >= 2 ? "Filled a cell twice: " + fills + "; " + seen : "";
                    else if (t > WITHIN) verdict[0] = "There still, " + t + " ticks on, at " + at.subtract(stand).toShortString() + "; " + seen;
                    context.assertTrue(verdict[0] != null, "Under the lake, " + t + " ticks on, at " + at.subtract(stand).toShortString() + "; " + seen);
                    KindredMod.LOGGER.info("LSTRIAL {} after {} ticks at {}, one cell filled {} times at most; {}", verdict[0].isEmpty() ? "off" : "not off", t,
                            at.subtract(stand).toShortString(), most[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), verdict[0]))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static JsonObject read(String scene) {
        var file = FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/recorded/" + scene + ".json"))
                .orElseThrow(() -> new GameTestException("No recording for " + scene));
        try {
            return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new GameTestException("The recording does not read: " + unreadable);
        }
    }
}
