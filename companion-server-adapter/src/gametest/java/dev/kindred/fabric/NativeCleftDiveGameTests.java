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
import java.util.Map;

/**
 * In plain terms: on its way to lava deep below, a player doesn't dive down a flooded cleft with no air in it because its unfinished way ends
 * there; it gives that lava up for a while and digs down (F-25c4eo7).
 *
 * <ul>
 * <li>CLEFT, STAGED: 20261030 Echo at tick 216,880 of e40c19, its bag and what it knew as its recording kept them, on the recorded ground laid
 * over the ground its seed makes, at the game's own height. Water is held in by glass at the sides, the hour is held, and nine blocks of lava
 * lie at Y -55 that it is told of. {@value #AWAY} blocks from where it began, alive, within {@value #WITHIN} ticks.</li>
 * <li>AIR_BEYOND, STAGED: an unfinished way that leads under water to a dry room is swum, as ever: there within {@value #SWUM} ticks.</li>
 * <li>LAST_WAY, STAGED: afloat in a shaft with one way out, under water, a player takes it, as ever: there within {@value #SWUM} ticks.</li>
 * </ul>
 */
public final class NativeCleftDiveGameTests implements FabricGameTest {
    static final int WITHIN = 1800, AWAY = 16, SWUM = 400;
    private static final String SCENE = "cleft-20261030";

    @GameTest(templateName = FixtureGround.FIELD, batchId = "cleftDive", tickLimit = WITHIN + 700)
    public void itDoesNotDiveDownACleftWithNoAir(TestContext context) {
        JsonObject state = read();
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, WITHIN + 600, ReplayGameTests.edits(state));
        var made = state.getAsJsonArray("sceneOrigin");
        var kept = state.getAsJsonArray("origin");
        var at = state.getAsJsonArray("at");
        BlockPos plot = context.getAbsolutePos(BlockPos.ORIGIN);
        BlockPos box = new BlockPos(plot.getX() + 4000, made.get(1).getAsInt(), plot.getZ()).toImmutable();
        BlockPos old = box.add(kept.get(0).getAsInt() - made.get(0).getAsInt(), kept.get(1).getAsInt() - made.get(1).getAsInt(), kept.get(2).getAsInt() - made.get(2).getAsInt());
        Vec3d from = Vec3d.of(old).add(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
        // As far under it as the game's: farther than one leg of a walk.
        BlockPos lava = BlockPos.ofFloored(from).add(17, 0, 15).withY(-55);
        int[] watched = {0}, wet = {0};
        double[] far = {0};
        long[] laid = {0};
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Cleft"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var ground = world.getStructureTemplateManager().getTemplate(Identifier.of("kindred_gametest", SCENE)).orElseThrow();
                    BlockPos end = box.add(ground.getSize()).add(-1, -1, -1);
                    FixtureGround.farGround(context, box, end);
                    FixtureGround.farGround(context, lava.add(-2, -1, -2), lava.add(2, 1, 2));
                    for (BlockPos p : BlockPos.iterate(lava.add(-2, -1, -2), lava.add(2, 1, 2))) world.setBlockState(p, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    for (BlockPos p : BlockPos.iterate(lava.add(-1, 0, -1), lava.add(1, 0, 1))) world.setBlockState(p, Blocks.LAVA.getDefaultState(), Block.NOTIFY_LISTENERS);
                    ground.place(world, box, box, new StructurePlacementData(), world.getRandom(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
                    long hour = world.getTimeOfDay();
                    var difficulty = world.getDifficulty();
                    FixtureGround.whenDone(context, () -> {
                        world.setTimeOfDay(hour);
                        world.getServer().setDifficulty(difficulty, true);
                    });
                    // With no food left it stays at half its health on easy, as it did there.
                    world.getServer().setDifficulty(Difficulty.byName(state.get("difficulty").getAsString()), true);
                    world.setTimeOfDay(1_000);
                    laid[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    player.refreshPositionAndAngles(from.x, from.y, from.z, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    context.assertTrue(context.getTick() - laid[0] >= 100, "Its light and its water settling");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    ReplayGameTests.restore(f.player(), state);
                    if (f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) != 1) throw new GameTestException("Goal not accepted");
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.restoreMemory(state.getAsJsonObject("memory"), old, 33, 17, world.getServer().getTicks(), state.get("dimension").getAsString());
                    for (BlockPos p : BlockPos.iterate(lava.add(-1, 0, -1), lava.add(1, 0, 1))) campaign.knowledge().remember(WorldKnowledge.Kind.LAVA, p.toImmutable());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    var player = f.player();
                    int t = ++watched[0];
                    if (player == null || !player.isAlive()) FixtureGround.failNow(context, "It died after " + t + " ticks; last " + last[0]);
                    last[0] = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    double off = player.getPos().distanceTo(from);
                    far[0] = Math.max(far[0], off);
                    if (player.isSubmergedInWater()) wet[0]++;
                    String now = "after " + t + " ticks at " + player.getBlockPos().subtract(box).toShortString() + ", " + String.format(Locale.ROOT, "%.1f off, farthest %.1f", off, far[0])
                            + ", under water " + wet[0] + " ticks, health " + player.getHealth() + ": " + last[0];
                    if (t > WITHIN) FixtureGround.failNow(context, "Not away: " + now);
                    context.assertTrue(off >= AWAY, "Not away yet: " + now);
                    KindredMod.LOGGER.info("CLEFT away: {}", now);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "cleftAirBeyond", tickLimit = SWUM + 500)
    public void anUnfinishedWayToAirIsSwum(TestContext context) { walk(context, "Beyond", false); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "cleftLastWay", tickLimit = SWUM + 500)
    public void afloatItTakesItsOneWayOut(TestContext context) { walk(context, "Lastway", true); }

    /** A room, a passage two high under water three down and four along, and a dry room. Afloat: the first room is rock but for the air over the shaft. */
    private static void walk(TestContext context, String name, boolean afloat) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, SWUM + 400);
        BlockPos o = context.getAbsolutePos(new BlockPos(20, 6, 20)).toImmutable();
        // Unfinished: to a cell in the rock behind the dry room. Else to the dry room itself.
        BlockPos goal = afloat ? o.add(10, 4, 0) : o.add(20, 4, 0);
        int[] n = {0, 0};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos low = o.add(-3, -1, -4), high = o.add(24, 8, 4);
                    FixtureGround.keep(context, low, high);
                    for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    for (int x = 4; x <= 8; x++) for (int y = 1; y <= (x == 4 || x == 8 ? 3 : 2); y++) world.setBlockState(o.add(x, y, 0), Blocks.WATER.getDefaultState());
                    for (int x = afloat ? 4 : 1; x <= 11; x++) if (x <= 4 || x >= 8) for (int y = 4; y <= 6; y++) world.setBlockState(o.add(x, y, 0), Blocks.AIR.getDefaultState());
                    var player = f.player();
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + (afloat ? 4.5 : 1.5), o.getY() + (afloat ? 3.2 : 4), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (player == null || !player.isAlive()) FixtureGround.failNow(context, "Drowned: " + seen);
                    BlockPos at = player.getBlockPos().subtract(o);
                    String doing = String.valueOf(f.runtime.nativeActivityStatus(Actor.console(), f.id));
                    boolean there = at.getX() >= 9 && at.getY() >= 4 && player.isOnGround();
                    if (!there && n[0] % 20 == 0 && !doing.contains("native_goto")) f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(goal.getX()),
                            "y", String.valueOf(goal.getY()), "z", String.valueOf(goal.getZ()), "range", "1", "partial", "true"));
                    if (player.isSubmergedInWater()) n[1]++;
                    if (n[0]++ % 20 == 0) seen.append(n[0]).append(": ").append(at.toShortString()).append(" air ").append(player.getAir()).append("; ");
                    if (n[0] > SWUM) FixtureGround.failNow(context, "Not there: " + seen);
                    context.assertTrue(there, "On its way: " + seen);
                    context.assertTrue(n[1] > 0, "There, but not under water: " + seen);
                    KindredMod.LOGGER.info("CLEFT {}: there after {} ticks, {} under water", name, n[0], n[1]);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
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
