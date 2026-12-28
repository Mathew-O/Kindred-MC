package dev.kindred.fabric;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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
import net.minecraft.util.BlockRotation;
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
    private static final int SIDE = 33;
    /** For a count, which of the twenty starts, and how many quarter turns the ground is given; the first and none as it stands. */
    private static final int START = number("KINDRED_TEST_BANK_START"), TURNS = number("KINDRED_TEST_BANK_TURNS");
    /** What a body left to a current comes to, blocks a tick; the moments kept no speed. */
    private static final double PUSH = 0.07;

    private static int number(String name) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? 0 : Integer.parseInt(value.trim());
    }

    /**
     * How far the start is moved: away from the stone it is pressed to, across the current; along the current; and the speed it comes with, along it.
     * Sixteen by twentieths of a block, every second one with the push, and the four corners once more the other way about.
     */
    static double[] start(int i) {
        int[] corner = {0, 3, 12, 15};
        int at = i < 16 ? i : corner[i - 16];
        boolean push = (at / 4 + at % 4) % 2 == 1 ^ i >= 16;
        return new double[] {-0.05 * (at / 4), 0.05 * (at % 4), push ? PUSH : 0};
    }

    /** A place in the scene after a quarter turn, its corner kept: for the middle of a cell and for a cell. */
    private static Vec3d turned(Vec3d at, int turns) {
        for (int k = 0; k < turns; k++) at = new Vec3d(SIDE - at.z, at.y, at.x);
        return at;
    }

    private static BlockPos turned(BlockPos at, int turns) {
        for (int k = 0; k < turns; k++) at = new BlockPos(SIDE - 1 - at.getZ(), at.getY(), at.getX());
        return at;
    }

    /** What it remembers turned with the ground: every three numbers in it are a place. */
    private static JsonElement turned(JsonElement memory, int turns) {
        if (turns == 0) return memory;
        if (memory.isJsonObject()) {
            var out = new JsonObject();
            for (var entry : memory.getAsJsonObject().entrySet()) out.add(entry.getKey(), turned(entry.getValue(), turns));
            return out;
        }
        if (!memory.isJsonArray()) return memory;
        var from = memory.getAsJsonArray();
        var out = new JsonArray();
        if (from.size() == 3 && from.get(0).isJsonPrimitive() && from.get(0).getAsJsonPrimitive().isNumber()) {
            BlockPos at = turned(new BlockPos(from.get(0).getAsInt(), from.get(1).getAsInt(), from.get(2).getAsInt()), turns);
            out.add(at.getX());
            out.add(at.getY());
            out.add(at.getZ());
        } else for (var each : from) out.add(turned(each, turns));
        return out;
    }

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
        // Only the two moments are moved and turned; the other cases stand as they are.
        int turns = lip == Lip.AS_KEPT ? TURNS : 0;
        double[] moved = start(lip == Lip.AS_KEPT ? START : 0);
        Vec3d kept = new Vec3d(at.get(0).getAsDouble() + moved[0], at.get(1).getAsDouble() + UNDER, at.get(2).getAsDouble() + moved[1]);
        Vec3d from = Vec3d.of(box).add(turned(lip == Lip.IN_THE_MIDDLE || lip == Lip.STILL ? Vec3d.ofBottomCenter(LIP.north()).add(0, 0.2, 0) : kept, turns));
        Vec3d push = new Vec3d(0, 0, moved[2]).rotateY((float) (-Math.PI / 2 * turns));
        BlockPos lipAt = box.add(turned(LIP, turns)), north = box.add(turned(LIP.north(), turns));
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
                    // A turned ground is laid from the corner that comes to lie where its own did.
                    BlockPos corner = box.add(turns == 1 || turns == 2 ? SIDE - 1 : 0, 0, turns == 2 || turns == 3 ? SIDE - 1 : 0);
                    ground.place(world, corner, corner, new StructurePlacementData().setRotation(BlockRotation.values()[turns]), world.getRandom(), Block.NOTIFY_LISTENERS);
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
                    player.refreshPositionAndAngles(from.x, from.y, from.z, state.get("yaw").getAsFloat() + 90 * turns, state.get("pitch").getAsFloat());
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    context.assertTrue(context.getTick() - n[2] >= 60, "Its light and its water settling");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // The three things that hold it, as recorded: the water it is in running, the roof over it, and the column beside it still and open.
                    int here = world.getFluidState(lipAt).getLevel(), beside = world.getFluidState(north).getLevel();
                    context.assertTrue((lip == Lip.STILL ? here == 0 : here > 0 && here < 8) && beside == 8 && world.getBlockState(lipAt.up(2)).isAir() == (lip == Lip.NO_ROOF) && world.getBlockState(north.up(2)).isAir(),
                            "Its lip as recorded: " + here + ", " + beside);
                    context.assertTrue(world.isSpaceEmpty(f.player(), f.player().getBoundingBox().contract(0.001)), "A start the ground holds");
                    ReplayGameTests.restore(f.player(), state);
                    if (f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) != 1) throw new GameTestException("Goal not accepted");
                    f.runtime.campaignForTest(f.id).restoreMemory(turned(state.get("memory"), turns).getAsJsonObject(), recorded, 33, TALL, world.getServer().getTicks(), state.get("dimension").getAsString());
                    f.player().setVelocity(push);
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
                        KindredMod.LOGGER.info("BANKSTEP missed: {} (start " + START + ", turns " + turns + ") after {} ticks: {}", name, t, seen);
                        FixtureGround.failNow(context, "Not out after " + t + " ticks: " + seen);
                    }
                    context.assertTrue(n[1] >= STANDS, "Getting out");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("BANKSTEP met: {} (start " + START + ", turns " + turns + ") out after {} ticks: {}", name, n[0], seen);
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
