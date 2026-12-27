package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * In plain terms: shut in under the sea with no pickaxe, too hurt to have been let swim and with nothing to heal it, a player opens a way
 * into the water and swims up, and stays up, instead of sitting there to the end of its game.
 *
 * Technical: F-25c4eo6, three kept moments: e40c15's 404 Sol, e40c16's 8675309 Kindred and 505 Echo, each the ground 33 by 17 by 33, its bag,
 * its health and hunger and its goal's memory. STAGED: the water goes on to the sea's top, Y 62, as 8675309's ground shows it; round the box
 * stone, and from the sea's top a shore of grass; the hour is held at noon; what lay dropped is left out.
 * Passes once it has stood on the shore or swum at the sea's top for {@value #STAYS} ticks on end within {@value #WITHIN}, alive.
 */
public final class NativeUnderTheSeaGameTests implements FabricGameTest {
    static final int WITHIN = 2_400, STAYS = 200, SEA = 62, SHORE = 4;

    @GameTest(templateName = "kindred_gametest:undersea-404", skyAccess = true, batchId = "underSea404", tickLimit = WITHIN + STAYS + 600)
    public void underTheLakesBedItOpensItsRoofAndSwimsUp(TestContext context) { play(context, "Seasol", "undersea-404"); }

    @GameTest(templateName = "kindred_gametest:undersea-8675309", skyAccess = true, batchId = "underSea867", tickLimit = WITHIN + STAYS + 600)
    public void atTwoHealthItSwimsUpToo(TestContext context) { play(context, "Seakin", "undersea-8675309"); }

    @GameTest(templateName = "kindred_gametest:undersea-505", skyAccess = true, batchId = "underSea505", tickLimit = WITHIN + STAYS + 600)
    public void withRockOverItsRoofItOpensASideWall(TestContext context) { play(context, "Seaecho", "undersea-505"); }

    private static void play(TestContext context, String name, String scene) {
        JsonObject state = read(scene);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + STAYS + 500, ReplayGameTests.edits(state));
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        var at = state.getAsJsonArray("at");
        Vec3d stand = new Vec3d(box.getX() + at.get(0).getAsDouble(), box.getY() + at.get(1).getAsDouble(), box.getZ() + at.get(2).getAsDouble());
        int top = SEA - state.getAsJsonArray("origin").get(1).getAsInt();
        long[] start = {0};
        int[] up = {0}, first = {-1}, opened = {-1}, air = {300}, back = {0};
        float[] least = {20};
        String[] verdict = {null}, last = {""};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    int high = Math.max(top + 4, DeathReplays.HEIGHT);
                    FixtureGround.keep(context, box.add(-SHORE, -1, -SHORE), box.add(DeathReplays.WIDTH - 1 + SHORE, high, DeathReplays.WIDTH - 1 + SHORE));
                    for (int x = -SHORE; x < DeathReplays.WIDTH + SHORE; x++) for (int z = -SHORE; z < DeathReplays.WIDTH + SHORE; z++) {
                        boolean out = x < 0 || z < 0 || x >= DeathReplays.WIDTH || z >= DeathReplays.WIDTH;
                        for (int y = -1; y <= high; y++) {
                            BlockPos cell = box.add(x, y, z);
                            if (out || y < 0) world.setBlockState(cell, (y < top ? Blocks.STONE : y == top ? Blocks.GRASS_BLOCK : Blocks.AIR).getDefaultState());
                            // Over the recorded ground the sea to its top.
                            else if (y >= DeathReplays.HEIGHT) world.setBlockState(cell, (y <= top ? Blocks.WATER : Blocks.AIR).getDefaultState());
                        }
                    }
                    long before = world.getTimeOfDay();
                    FixtureGround.whenDone(context, () -> world.setTimeOfDay(before));
                    world.setTimeOfDay(6_000);
                    var player = f.player();
                    player.refreshPositionAndAngles(stand.x, stand.y, stand.z, state.get("yaw").getAsFloat(), 0);
                    player.setVelocity(Vec3d.ZERO);
                    ReplayGameTests.restore(player, state);
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) == 1, "Goal accepted");
                    var dropped = f.runtime.campaignForTest(f.id).restoreMemory(state.getAsJsonObject("memory"), box, DeathReplays.WIDTH, DeathReplays.HEIGHT,
                            world.getServer().getTicks(), state.get("dimension").getAsString());
                    KindredMod.LOGGER.info("UNDERSEA {} begins at {} health, {} of its memory dropped", name, f.player().getHealth(), dropped.size());
                    start[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6_000);
                    var player = f.player();
                    int t = (int) (context.getTick() - start[0]);
                    if (player == null || !player.isAlive()) verdict[0] = "Died at tick " + t;
                    else {
                        var bots = f.runtime.panelBots(Actor.console());
                        String progress = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                        if (!progress.equals(last[0]) && seen.length() < 2_800) seen.append(' ').append(t).append(" @").append(player.getBlockPos().subtract(box).toShortString().replace(" ", "")).append(' ').append(progress).append(';');
                        last[0] = progress;
                        if (opened[0] < 0 && progress.contains("swim up")) opened[0] = t;
                        air[0] = Math.min(air[0], player.getAir());
                        least[0] = Math.min(least[0], player.getHealth());
                        boolean high = player.getBlockY() - box.getY() >= top - 1;
                        if (high && first[0] < 0) first[0] = t;
                        if (!high && up[0] > 0) back[0]++;
                        up[0] = high ? up[0] + 1 : 0;
                        if (up[0] >= STAYS) verdict[0] = "";
                        else if (t > WITHIN && up[0] == 0) verdict[0] = first[0] < 0 ? "Still under after " + t + " ticks" : "Up at " + first[0] + " and down again " + back[0] + " time(s)";
                    }
                    context.assertTrue(verdict[0] != null, "Under the sea, " + t + " ticks on;" + seen);
                    KindredMod.LOGGER.info("UNDERSEA ({}): {}; {} ticks, its way opened from {}, up at {}, down again {} time(s), least breath {}, least health {}, at {}; steps:{}", name,
                            verdict[0].isEmpty() ? "passed" : "failed: " + verdict[0], t, opened[0], first[0], back[0], air[0], least[0], player == null ? "-" : player.getBlockPos().subtract(box).toShortString(), seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(name + ": " + verdict[0] + ";" + seen)))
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
