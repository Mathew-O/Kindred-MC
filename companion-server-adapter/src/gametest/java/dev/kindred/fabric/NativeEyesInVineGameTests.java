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
    /** For a count: which of the forty starts, and "off" for main's rule in the same build. As it stands in CI: the first start, the rule on. */
    private static final int START = System.getenv("KINDRED_TEST_VINE_START") == null ? 0 : Integer.parseInt(System.getenv("KINDRED_TEST_VINE_START").trim());
    private static final boolean OFF = "off".equals(System.getenv("KINDRED_TEST_OWN_PLANT"));

    /** Where in its cell it begins, and which way it looks: ten places, four ways. The first is as kept. */
    private static Vec3d shifted(Vec3d kept, int start) {
        double[][] by = {{0, 0}, {-0.1, 0}, {0.2, 0}, {0, -0.1}, {0.2, 0.2}, {-0.1, 0.2}, {0.1, -0.1}, {0.25, 0.1}, {-0.1, -0.15}, {0.1, 0.1}};
        return kept.add(by[start % 10][0], 0, by[start % 10][1]);
    }

    private static void rule(TestContext context) {
        PortalRunCampaign.ownPlantOff = !OFF;
        FixtureGround.whenDone(context, () -> PortalRunCampaign.ownPlantOff = true);
    }
    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "eyesInVine", tickLimit = WATCHED + 700)
    public void withAVineBeforeItsEyesItDigsItselfOutOfItsPocket(TestContext context) {
        pocket(context, "Vined", true);
    }

    /** The control: the same pocket, bag and memory, the two vines taken out of its cells. */
    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "eyesInVineClear", tickLimit = WATCHED + 700)
    public void withNothingBeforeItsEyesItDigsItselfOutOfItsPocket(TestContext context) {
        pocket(context, "Clear", false);
    }

    /**
     * A guard: hanging on a vine over a drop, it never cuts what it hangs on to see a block better. Forty heights on its way down a column of vine, a stone behind the
     * vine asked for at each.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "eyesInVineHangs", tickLimit = 600)
    public void hangingOnAVineItCutsNothing(TestContext context) { column(context, "Hanger", false, 40); }

    /** A guard: on its way up a vine on purpose, neither its walk nor a dig asked for meanwhile is turned into a cut. Twenty heights. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "eyesInVineClimbs", tickLimit = 600)
    public void climbingAVineItCutsNothing(TestContext context) { column(context, "Climber", true, 20); }

    private static void column(TestContext context, String name, boolean up, int asks) {
        rule(context);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 500);
        int high = 24;
        BlockPos foot = context.getAbsolutePos(new BlockPos(20, 4, 20)).toImmutable();
        int[] asked = {0}, hidden = {0}, planCuts = {0};
        double[] last = {Double.NaN};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, foot.add(-3, -2, -3), foot.add(3, high + 4, 3));
                    for (BlockPos at : BlockPos.iterate(foot.add(-2, -1, -2), foot.add(2, high + 2, 2)))
                        world.setBlockState(at, (at.getY() < foot.getY() || at.getZ() < foot.getZ() ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    for (int k = 0; k < high; k++) world.setBlockState(foot.up(k), Blocks.VINE.getDefaultState().with(net.minecraft.block.VineBlock.NORTH, true), Block.NOTIFY_LISTENERS);
                    var player = f.player();
                    player.getInventory().setStack(0, new net.minecraft.item.ItemStack(net.minecraft.item.Items.STONE_PICKAXE));
                    if (f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) != 1) throw new GameTestException("Goal not accepted");
                    player.refreshPositionAndAngles(foot.getX() + 0.5, foot.getY() + (up ? 1 : high - 4), foot.getZ() + 0.4, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var world = context.getWorld();
                    // Carried up or let down at a climber's own pace, its plan's other steps kept from moving it aside.
                    double y = Double.isNaN(last[0]) ? player.getY() : last[0] + (up ? 0.1176 : -0.15);
                    last[0] = y;
                    player.setPosition(foot.getX() + 0.5, y, foot.getZ() + 0.4);
                    player.setVelocity(0, up ? 0.1176 : -0.15, 0);
                    player.setOnGround(false);
                    context.assertTrue(player.isClimbing(), "On the vine");
                    var campaign = f.runtime.campaignForTest(f.id);
                    BlockPos stone = player.getBlockPos().up().north();
                    var dig = new PortalRunCampaign.Task("native_break", java.util.Map.of("x", "" + stone.getX(), "y", "" + stone.getY(), "z", "" + stone.getZ()), "STAGED: a stone behind the vine");
                    var walk = new PortalRunCampaign.Task("native_goto", java.util.Map.of("x", "" + foot.getX(), "y", "" + (foot.getY() + high), "z", "" + foot.getZ()), "STAGED: up the vine");
                    var body = f.runtime.nativeBodyForTest(f.id);
                    // Its plan has a rule of its own that cuts a vine in the way of a stone it mines, hanging on it or not, on main too: put back, and told.
                    for (int k = 0; k < high; k++) if (!world.getBlockState(foot.up(k)).isOf(Blocks.VINE)) {
                        planCuts[0]++;
                        world.setBlockState(foot.up(k), Blocks.VINE.getDefaultState().with(net.minecraft.block.VineBlock.NORTH, true), Block.NOTIFY_LISTENERS);
                    }
                    // Not for nothing: there is a vine in the line, and it is one the rule would take off, were it not hung on.
                    boolean could = campaign.coverOnLineForTest(body, stone) != null;
                    if (could) hidden[0]++;
                    if (campaign.coverFirstForTest(body, dig) != dig || campaign.coverFirstForTest(body, walk) != walk) FixtureGround.failNow(context, "It would cut its vine at ask " + asked[0]);
                    ++asked[0];
                    // Only an ask with a vine it could cut counts for one.
                    if (asked[0] > asks + 10) FixtureGround.failNow(context, "A vine in the line in only " + hidden[0] + " of " + asked[0]);
                    context.assertTrue(hidden[0] >= asks, "Asking");
                    KindredMod.LOGGER.info("EYESINVINE {} held: {} asks, a vine it could have cut in the line in {}; its plan's own cuts {}", name, asked[0], hidden[0], planCuts[0]);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void pocket(TestContext context, String name, boolean vine) {
        rule(context);
        JsonObject state = read();
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, WATCHED + 600, ReplayGameTests.edits(state));
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        var at = state.getAsJsonArray("at");
        Vec3d from = shifted(Vec3d.of(box).add(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble()), START);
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
                    player.refreshPositionAndAngles(from.x, from.y, from.z, state.get("yaw").getAsFloat() + 90 * (START / 10), state.get("pitch").getAsFloat());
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
                    KindredMod.LOGGER.info("EYESINVINE {} (start " + START + ", rule " + (OFF ? "off" : "on") + ") {}: {}; steps {}", name, far[0] > AWAY ? "met" : "missed", now, steps);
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
