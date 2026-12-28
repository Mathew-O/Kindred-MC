package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.FluidTags;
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
 * In plain terms: with no pickaxe, a player puts no block under itself where it could not dig on from up there. It walled itself in that way for
 * the rest of a game (F-25c4hg).
 *
 * STAGED: 8675309 Kindred of e40c20 just before it put netherrack under itself at tick 100,740: the ground, its bag, health and hunger as its
 * recording kept them at tick 104,380, the netherrack out of the cell again and the player in it, one lower. The block over its head up there has
 * water beside it, the foot of a fall: over the recording stands the seed's own ground up to Y 26, where that fall begins. Water is held in by glass at
 * the sides, the hour and the difficulty are held. More than {@value #AWAY} blocks from where it began at some tick of {@value #WATCHED}, and alive at the end.
 */
public final class NativePillarLookUpGameTests implements FabricGameTest {
    static final int WATCHED = 3600, AWAY = 8;
    private static final String SCENE = "lookup-8675309";
    /** The water beside the block over its head up there, and beside the one west of it: with either gone the scene isn't the game's. */
    private static final BlockPos[] BESIDE = {new BlockPos(16, 10, 15), new BlockPos(15, 10, 15)};

    /** The scene itself, nobody in it: its fall still runs after a whole watch. */
    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "pillarLookUpWater", tickLimit = WATCHED + 100)
    public void itsWaterStands(TestContext context) {
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        ReplayGameTests.groundUnder(context.getWorld(), box, 33, 33, SCENE);
        context.runAtTick(40, () -> wet(context, box));
        context.runAtTick(WATCHED, () -> {
            wet(context, box);
            context.complete();
        });
    }

    private static void wet(TestContext context, BlockPos box) {
        for (BlockPos at : BESIDE) context.assertTrue(context.getWorld().getFluidState(box.add(at)).isIn(FluidTags.WATER), "Its water gone at " + at.toShortString());
    }

    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "pillarLookUp", tickLimit = WATCHED + 700)
    public void itPutsNoBlockUnderItselfBelowOneItMayNotDig(TestContext context) {
        JsonObject state = read();
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, WATCHED + 600, ReplayGameTests.edits(state));
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        var at = state.getAsJsonArray("at");
        Vec3d from = Vec3d.of(box).add(at.get(0).getAsDouble(), at.get(1).getAsDouble() - 1, at.get(2).getAsDouble());
        int[] watched = {0};
        double[] far = {0};
        String[] last = {""};
        long[] laid = {0};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Lookup"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // The corner the fixture made its body in, back to the recorded ground: what the recording leaves out is air.
                    var ground = world.getStructureTemplateManager().getTemplate(Identifier.of("kindred_gametest", SCENE)).orElseThrow();
                    var size = ground.getSize();
                    for (BlockPos p : BlockPos.iterate(box, box.add(8, 6, 8))) world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    ground.place(world, box, box, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);
                    ReplayGameTests.groundUnder(world, box, size.getX(), size.getZ(), SCENE);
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
                    wet(context, box);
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
                    KindredMod.LOGGER.info("LOOKUP {}: {}; steps {}", far[0] > AWAY ? "met" : "missed", now, steps);
                    if (far[0] <= AWAY) FixtureGround.failNow(context, "Still there: " + now + "; steps " + steps);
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
