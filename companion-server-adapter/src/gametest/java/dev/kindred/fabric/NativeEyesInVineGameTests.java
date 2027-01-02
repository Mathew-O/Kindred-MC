package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

/**
 * In plain terms: a player that shut itself into a small pocket to get its health back can dig itself out again, also with a plant hanging in front of its eyes.
 *
 * STAGED: 20261030 Echo of e40c22 as its recording kept it at tick 124,060: the ground, its bag with two pickaxes, health and hunger, in a pocket one wide
 * behind three blocks of its own dirt, a cave vine in both of its cells. It stood there from tick 120,300 to the end of the game at 288,000.
 * The vine is in its own head cell, so the line from its eyes to any block meets that vine first, and every dig is refused as "out of sight".
 * Water is held in by glass at the sides, what would come down is stone, the hour and the difficulty are held.
 * Out: more than {@value #AWAY} blocks from where it began at some tick of {@value #WATCHED}, and alive.
 */
public final class NativeEyesInVineGameTests implements FabricGameTest {
    static final int WATCHED = 2400, AWAY = 3;
    private static final String SCENE = "vine-pocket-20261030";
    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "eyesInVine", tickLimit = WATCHED + 700)
    public void withAVineBeforeItsEyesItDigsItselfOutOfItsPocket(TestContext context) {
        pocket(context, "Vined", true);
    }

    /** The control: the same pocket, bag and memory, the two vines taken out of its cells. */
    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "eyesInVineClear", tickLimit = WATCHED + 700)
    public void withNothingBeforeItsEyesItDigsItselfOutOfItsPocket(TestContext context) {
        pocket(context, "Clear", false);
    }

    private static void pocket(TestContext context, String name, boolean vine) {
        JsonObject state = read();
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, WATCHED + 600, ReplayGameTests.edits(state));
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        var at = state.getAsJsonArray("at");
        Vec3d from = Vec3d.of(box).add(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
        int[] watched = {0};
        double[] far = {0};
        String[] last = {""};
        long[] laid = {0};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // The corner the fixture made its body in, back to the recorded ground: what the recording leaves out is air.
                    var ground = world.getStructureTemplateManager().getTemplate(Identifier.of("kindred_gametest", SCENE)).orElseThrow();
                    var size = ground.getSize();
                    for (BlockPos p : BlockPos.iterate(box, box.add(8, 6, 8))) world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    ground.place(world, box, box, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);
                    ReplayGameTests.groundUnder(world, box, size.getX(), size.getZ(), SCENE);
                    if (!vine) for (int up = 0; up < 2; up++) world.setBlockState(box.add(16, 8 + up, 16), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    long hour = world.getTimeOfDay();
                    var difficulty = world.getDifficulty();
                    FixtureGround.whenDone(context, () -> {
                        world.setTimeOfDay(hour);
                        world.getServer().setDifficulty(difficulty, true);
                    });
                    world.getServer().setDifficulty(Difficulty.byName(state.get("difficulty").getAsString()), true);
                    world.setTimeOfDay(state.get("timeOfDay").getAsLong());
                    laid[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    player.refreshPositionAndAngles(from.x, from.y, from.z, state.get("yaw").getAsFloat(), state.get("pitch").getAsFloat());
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    context.assertTrue(context.getTick() - laid[0] >= 40, "Its light and its water settling");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    for (BlockPos own : new BlockPos[] {new BlockPos(16, 8, 17), new BlockPos(16, 9, 17), new BlockPos(15, 8, 16)})
                        context.assertTrue(world.getBlockState(box.add(own)).isOf(Blocks.DIRT), "Its own wall stands at " + own.toShortString());
                    context.assertTrue(world.getBlockState(box.add(16, 9, 16)).isOf(Blocks.CAVE_VINES_PLANT) == vine, "The vine before its eyes as staged");
                    ReplayGameTests.restore(f.player(), state);
                    if (f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) != 1) throw new GameTestException("Goal not accepted");
                    f.runtime.campaignForTest(f.id).restoreMemory(state.getAsJsonObject("memory"), box, 33, 17, context.getWorld().getServer().getTicks(), state.get("dimension").getAsString());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(state.get("timeOfDay").getAsLong());
                    var player = f.player();
                    int t = ++watched[0];
                    if (player == null || !player.isAlive()) FixtureGround.failNow(context, "It died after " + t + " ticks; last " + last[0]);
                    String step = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!step.equals(last[0]) && steps.length() < 1200) steps.append(t).append(' ').append(step.replaceAll("-?\\d{3,}", "#")).append("; ");
                    last[0] = step;
                    double off = player.getPos().distanceTo(from);
                    far[0] = Math.max(far[0], off);
                    String now = "after " + t + " ticks at " + player.getBlockPos().subtract(box).toShortString() + ", " + String.format(Locale.ROOT, "%.1f off, farthest %.1f", off, far[0])
                            + ", health " + player.getHealth() + ": " + step;
                    context.assertTrue(t >= WATCHED, now);
                    KindredMod.LOGGER.info("EYESINVINE {} {}: {}; steps {}", name, far[0] > AWAY ? "met" : "missed", now, steps);
                    if (far[0] <= AWAY) FixtureGround.failNow(context, "Still in its pocket, its eyes in " + player.getServerWorld().getBlockState(BlockPos.ofFloored(player.getEyePos())).getBlock() + ": " + now
                            + "; steps " + steps);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static JsonObject read() {
        var file = FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/recorded/" + SCENE + ".json"))
                .orElseThrow(() -> new GameTestException("No recording for " + SCENE));
        try {
            return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new GameTestException("The recording does not read: " + unreadable);
        }
    }
}
