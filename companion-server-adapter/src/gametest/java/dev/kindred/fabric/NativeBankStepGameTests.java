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
 * In plain terms: a player floating at the edge of a waterfall, with rock right over its head, gets out onto the bank. It has to go one block back from the
 * edge first, where the roof is open (F-25c4eo11).
 *
 * STAGED: e40c21's 505, the two moments kept at the lip of its fall, the ground as recorded with the seed's own over and under it, the player set down
 * where it floated with its bag, health and hunger. Water is held in by glass at the sides, what would come down is stone, the hour and the difficulty are held.
 * On the same ground: set down in the middle of the open column, where the current has it off that before it is up; and two guards, the roof taken away, and
 * that column's water still, its way straight up.
 * Out: on ground at the bank's height or higher, not in water, {@value #STANDS} ticks on end.
 */
public final class NativeBankStepGameTests implements FabricGameTest {
    static final int OUT_BY = 600, STANDS = 10;
    private static final String ECHO = "lip-505-echo", KINDRED = "lip-505-kindred";
    /** How far over the scene's lowest layer the recording's begins, and its height. */
    private static final int UNDER = 16, TALL = 17;
    private static final BlockPos LIP = new BlockPos(16, 24, 16);

    @GameTest(templateName = "kindred_gametest:" + ECHO, skyAccess = true, batchId = "bankStepEcho", tickLimit = 2400)
    public void atTheLipOfAFallUnderARoofItGetsOut(TestContext context) {
        lip(context, ECHO, "Lipped", Lip.AS_KEPT);
    }

    @GameTest(templateName = "kindred_gametest:" + KINDRED, skyAccess = true, batchId = "bankStepKindred", tickLimit = 2400)
    public void atTheLipOfAFallUnderARoofTheOtherGetsOut(TestContext context) {
        lip(context, KINDRED, "Roofed", Lip.AS_KEPT);
    }

    /** A guard: the same current by the same bank, open to the sky over it. */
    @GameTest(templateName = "kindred_gametest:" + ECHO, skyAccess = true, batchId = "bankStepOpen", tickLimit = 2400)
    public void byTheSameBankWithNoRoofItGetsOut(TestContext context) {
        lip(context, ECHO, "Openbank", Lip.NO_ROOF);
    }

    /** Set down in the middle of the open column: the current takes it under the roof before it is up. */
    @GameTest(templateName = "kindred_gametest:" + ECHO, skyAccess = true, batchId = "bankStepDrifts", tickLimit = 2400)
    public void outOfTheMiddleOfTheOpenColumnByTheCurrentItGetsOut(TestContext context) {
        lip(context, ECHO, "Drifting", Lip.IN_THE_MIDDLE);
    }

    /** A guard: rock over the water on two sides, no current, its way straight up. The rule has nothing to say there, and it is no slower. */
    @GameTest(templateName = "kindred_gametest:" + ECHO, skyAccess = true, batchId = "bankStepStraight", tickLimit = 2400)
    public void inStillWaterBesideTheRoofItGoesStraightUp(TestContext context) {
        lip(context, ECHO, "Straight", Lip.STILL);
    }

    private enum Lip { AS_KEPT, NO_ROOF, IN_THE_MIDDLE, STILL }

    private static void lip(TestContext context, String scene, String name, Lip lip) {
        JsonObject state = read(scene);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, OUT_BY + 600, ReplayGameTests.edits(state));
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable(), recorded = box.up(UNDER);
        var at = state.getAsJsonArray("at");
        Vec3d kept = Vec3d.of(recorded).add(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
        Vec3d from = lip == Lip.IN_THE_MIDDLE || lip == Lip.STILL ? Vec3d.ofBottomCenter(box.add(LIP).north()).add(0, 0.2, 0) : kept;
        int[] n = {0, 0, 0};
        StringBuilder seen = new StringBuilder();
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // The corner the fixture made its body in, back to the recorded ground: what the recording leaves out is air.
                    var ground = world.getStructureTemplateManager().getTemplate(Identifier.of("kindred_gametest", scene)).orElseThrow();
                    var size = ground.getSize();
                    for (BlockPos p : BlockPos.iterate(box, box.add(8, 6, 8))) world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    ground.place(world, box, box, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);
                    ReplayGameTests.groundUnder(world, box, size.getX(), size.getZ(), scene);
                    if (lip == Lip.NO_ROOF) for (BlockPos p : BlockPos.iterate(box.add(LIP).add(-3, 2, -3), box.add(LIP).add(3, 12, 1))) world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    if (lip == Lip.STILL) for (int x = -6; x <= 0; x++) world.setBlockState(box.add(LIP).add(x, 0, 0), Blocks.GLASS.getDefaultState(), Block.NOTIFY_LISTENERS);
                    long hour = world.getTimeOfDay();
                    var difficulty = world.getDifficulty();
                    FixtureGround.whenDone(context, () -> {
                        world.setTimeOfDay(hour);
                        world.getServer().setDifficulty(difficulty, true);
                    });
                    world.getServer().setDifficulty(Difficulty.byName(state.get("difficulty").getAsString()), true);
                    world.setTimeOfDay(state.get("timeOfDay").getAsLong());
                    n[2] = (int) context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    player.refreshPositionAndAngles(from.x, from.y, from.z, state.get("yaw").getAsFloat(), state.get("pitch").getAsFloat());
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    context.assertTrue(context.getTick() - n[2] >= 60, "Its light and its water settling");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // The three things that hold it, as recorded: the water it is in running, the roof over it, and the column beside it still and open.
                    int here = world.getFluidState(box.add(LIP)).getLevel(), north = world.getFluidState(box.add(LIP).north()).getLevel();
                    context.assertTrue((lip == Lip.STILL ? here == 0 : here > 0 && here < 8) && north == 8 && world.getBlockState(box.add(LIP).up(2)).isAir() == (lip == Lip.NO_ROOF) && world.getBlockState(box.add(LIP).north().up(2)).isAir(),
                            "Its lip as recorded: " + here + ", " + north);
                    ReplayGameTests.restore(f.player(), state);
                    if (f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) != 1) throw new GameTestException("Goal not accepted");
                    f.runtime.campaignForTest(f.id).restoreMemory(state.getAsJsonObject("memory"), recorded, 33, TALL, world.getServer().getTicks(), state.get("dimension").getAsString());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(state.get("timeOfDay").getAsLong());
                    var player = f.player();
                    int t = ++n[0];
                    if (player == null || !player.isAlive()) FixtureGround.failNow(context, "It died after " + t + " ticks: " + seen);
                    String step = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (seen.length() < 1500 && (t % 20 == 0 && t <= 400 || !step.equals(last[0]))) seen.append(t).append(": ").append(String.format(Locale.ROOT, "%.2f %.2f %.2f",
                            player.getX() - box.getX() - 29, player.getY() - box.getY() + 32, player.getZ() - box.getZ() - 46)).append(step.equals(last[0]) ? "" : " " + step.replaceAll("-?\\d{3,}", "#")).append("; ");
                    last[0] = step;
                    n[1] = player.isOnGround() && !player.isTouchingWater() && player.getBlockY() >= box.getY() + LIP.getY() + 1 ? n[1] + 1 : 0;
                    if (n[1] < STANDS && t >= OUT_BY) {
                        KindredMod.LOGGER.info("BANKSTEP missed: {} after {} ticks: {}", name, t, seen);
                        FixtureGround.failNow(context, "Not out after " + t + " ticks: " + seen);
                    }
                    context.assertTrue(n[1] >= STANDS, "Getting out");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("BANKSTEP met: {} out after {} ticks: {}", name, n[0], seen);
                    f.runtime.stop();
                })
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
