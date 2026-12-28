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
 * Passes once it is at the sea's top or on the shore within {@value #WITHIN} ticks and, never more than three lower in between, still up
 * {@value #STAYS} later, alive.
 */
public final class NativeUnderTheSeaGameTests implements FabricGameTest {
    static final int WITHIN = 2_400, STAYS = 1_200, SEA = 62, SHORE = 4;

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
        int[] up = {0}, first = {-1}, opened = {-1}, air = {300}, back = {0}, low = {0};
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
                    f.runtime.campaignForTest(f.id).seaTopForTest(box.getY() + top);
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
                        if (first[0] >= 0) low[0] = Math.min(low[0], player.getBlockY() - box.getY() - top);
                        if (first[0] >= 0 && low[0] >= -3 && t >= first[0] + STAYS) verdict[0] = "";
                        else if (t > WITHIN && first[0] < 0 || low[0] < -3) verdict[0] = first[0] < 0 ? "Still under after " + t + " ticks" : "Up at " + first[0] + " and down again " + back[0] + " time(s), " + -low[0] + " under the top";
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

    /** What is behind the one roof block, stone everywhere else. */
    private enum Behind { ROCK, CAVE, DROWNED, GRAVEL }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underSeaRock", tickLimit = 2_600)
    public void rockBehindItsRoofItClosesItAgain(TestContext context) { looks(context, "Searock", Behind.ROCK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underSeaCave", tickLimit = 2_600)
    public void aDryCaveBehindItsRoofItClosesItAgain(TestContext context) { looks(context, "Seacave", Behind.CAVE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underSeaDrowned", tickLimit = 2_600)
    public void aDrownedBehindItsRoofItClosesItAgain(TestContext context) { looks(context, "Seamob", Behind.DROWNED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underSeaGravel", tickLimit = 2_600)
    public void gravelOverItsRoofComesDownAndItLives(TestContext context) { looks(context, "Seagravel", Behind.GRAVEL); }

    /**
     * STAGED: a room of three by three, two high, in stone, twelve under the sea's top as it is told, by day; five health, food for no
     * healing, nothing to eat, cobblestone and no pickaxe. Its roof one block; behind it stone, a dry room, the sea with a drowned in it, or gravel
     * four high with the sea over it, then at 2.6 health and with walls of deepslate, so that the roof is the quickest.
     * Passes 1,800 ticks after its goal: it opened to look at least once, closed each that let it nowhere again, and is alive. What its
     * climb by hand digs besides, before and after its tries, is as on main.
     */
    private static void looks(TestContext context, String name, Behind behind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2_500);
        BlockPos o = context.getAbsolutePos(new BlockPos(24, 4, 24));
        int half = 6, top = 12;
        long[] start = {0};
        int[] opened = {0};
        var room = new java.util.HashSet<BlockPos>();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y <= 1; y++) room.add(o.add(x, y, z));
        String[] verdict = {null};
        var mob = new net.minecraft.entity.mob.DrownedEntity[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, o.add(-half, -3, -half), o.add(half, top + 2, half));
                    for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) for (int y = -3; y <= top + 2; y++) {
                        BlockPos at = o.add(x, y, z);
                        boolean edge = Math.max(Math.abs(x), Math.abs(z)) >= half - 1;
                        var state = Blocks.STONE.getDefaultState();
                        if (room.contains(at)) state = Blocks.AIR.getDefaultState();
                        else if (y > top) state = Blocks.AIR.getDefaultState();
                        else if (!edge && y >= 3 && behind == Behind.DROWNED) state = Blocks.WATER.getDefaultState();
                        else if (!edge && y >= 3 && y <= 5 && behind == Behind.CAVE) state = Blocks.AIR.getDefaultState();
                        if (behind == Behind.GRAVEL && !room.contains(at)) {
                            if (y <= 1) state = Blocks.DEEPSLATE.getDefaultState();
                            else if (!edge && y >= 3 && y <= top) state = (y <= 6 ? Blocks.GRAVEL : Blocks.WATER).getDefaultState();
                        }
                        world.setBlockState(at, state);
                    }
                    long before = world.getTimeOfDay();
                    FixtureGround.whenDone(context, () -> world.setTimeOfDay(before));
                    world.setTimeOfDay(6_000);
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new net.minecraft.item.ItemStack(net.minecraft.item.Items.COBBLESTONE, 64));
                    player.setHealth(behind == Behind.GRAVEL ? 2.6f : 5);
                    player.getHungerManager().setFoodLevel(12);
                    player.getHungerManager().setSaturationLevel(0);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                // The light of the open ground it was: gone before it plans, or it takes its room for a place under the sky.
                .createAndAdd(() -> context.assertTrue(!context.getWorld().isSkyVisible(o.up()), "Dark in its room"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).seaTopForTest(o.getY() + top);
                    start[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6_000);
                    var player = f.player();
                    int t = (int) (context.getTick() - start[0]);
                    if (behind == Behind.DROWNED && t >= 300 && (mob[0] == null || !mob[0].isAlive())) {
                        mob[0] = net.minecraft.entity.EntityType.DROWNED.create(world);
                        mob[0].refreshPositionAndAngles(o.getX() + 0.5, o.getY() + 4, o.getZ() + 0.5, 0, 0);
                        mob[0].setPersistent();
                        world.spawnEntity(mob[0]);
                    }
                    if (player == null || !player.isAlive()) verdict[0] = "Died at tick " + t;
                    else {
                        if (t >= 1_800) {
                            int[] tries = f.runtime.campaignForTest(f.id).seaTriesForTest();
                            opened[0] = tries[0];
                            verdict[0] = tries[0] == 0 ? "Nothing opened" : tries[2] > 0 ? "Left open" : tries[1] == 0 && behind != Behind.GRAVEL ? "Nothing closed" : "";
                        }
                    }
                    context.assertTrue(verdict[0] != null, "Looks behind its blocks, " + t);
                    KindredMod.LOGGER.info("UNDERSEA LOOKS ({}, {}): {}; {} tries, health {}, at {}", name, behind, verdict[0].isEmpty() ? "passed" : "failed: " + verdict[0], opened[0],
                            player == null ? 0 : player.getHealth(), player == null ? "-" : player.getBlockPos().subtract(o).toShortString());
                    if (mob[0] != null) mob[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(name + ": " + verdict[0])))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: just up out of the sea, it falls into flooded ground whose only air is lower than the sea's top. It swims there.
     *
     * STAGED: the room of the others with the sea over its roof; up for 40 ticks, it is put into one end of a corridor in the rock beside,
     * full of water, two high and six long, bedrock over it; at the other end, straight ahead, two cells of air over the water, four under
     * the sea's top. Passes when its head is in that air; the corridor holds no other.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underSeaAirBelow", tickLimit = 3_200)
    public void upAndUnderAgainItSwimsToTheAirBelow(TestContext context) {
        String name = "Sealow";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3_100);
        BlockPos o = context.getAbsolutePos(new BlockPos(24, 4, 24));
        int half = 6, top = 12;
        BlockPos in = o.add(8, top - 7, -3), pocket = in.south(6);
        long[] start = {0}, up = {-1}, put = {-1};
        int[] least = {300};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, o.add(-half, -3, -half), o.add(half + 4, top + 2, half));
                    for (int x = -half; x <= half + 4; x++) for (int z = -half; z <= half; z++) for (int y = -3; y <= top + 2; y++) {
                        BlockPos at = o.add(x, y, z);
                        boolean sea = Math.max(Math.abs(x), Math.abs(z)) < half - 1 && y >= 3;
                        boolean room = Math.max(Math.abs(x), Math.abs(z)) <= 1 && y >= 0 && y <= 1;
                        world.setBlockState(at, (y > top || room ? Blocks.AIR : sea ? Blocks.WATER : Blocks.STONE).getDefaultState());
                    }
                    for (int z = -1; z <= 7; z++) for (int x = -1; x <= 1; x++) for (int y = -1; y <= 4; y++) world.setBlockState(in.add(x, y, z), Blocks.BEDROCK.getDefaultState());
                    for (int z = 0; z <= 6; z++) for (int y = 0; y <= 1; y++) world.setBlockState(in.add(0, y, z), Blocks.WATER.getDefaultState());
                    for (int y = 2; y <= 3; y++) world.setBlockState(pocket.up(y), Blocks.AIR.getDefaultState());
                    long before = world.getTimeOfDay();
                    FixtureGround.whenDone(context, () -> world.setTimeOfDay(before));
                    world.setTimeOfDay(6_000);
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new net.minecraft.item.ItemStack(net.minecraft.item.Items.COBBLESTONE, 64));
                    player.setHealth(5);
                    player.getHungerManager().setFoodLevel(12);
                    player.getHungerManager().setSaturationLevel(0);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(!context.getWorld().isSkyVisible(o.up()), "Dark in its room"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).seaTopForTest(o.getY() + top);
                    start[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6_000);
                    var player = f.player();
                    long now = context.getTick();
                    if (player == null || !player.isAlive()) verdict[0] = "Died " + (put[0] < 0 ? "before it was put there" : (now - put[0]) + " ticks after it was put there");
                    else if (put[0] < 0) {
                        if (up[0] < 0 && player.getBlockY() >= o.getY() + top - 1) up[0] = now;
                        if (up[0] >= 0 && now - up[0] >= 40) {
                            put[0] = now;
                            player.refreshPositionAndAngles(in.getX() + 0.5, in.getY(), in.getZ() + 0.5, 0, 0);
                            player.setVelocity(Vec3d.ZERO);
                        } else if (now - start[0] > 2_000) verdict[0] = "Not up after 2,000 ticks";
                    } else {
                        least[0] = Math.min(least[0], player.getAir());
                        if (!player.isSubmergedInWater() && player.getBlockPos().withY(0).equals(pocket.withY(0))) verdict[0] = "";
                        else if (now - put[0] > 900) verdict[0] = "Not at the air after 900 ticks";
                    }
                    context.assertTrue(verdict[0] != null, "Air below, " + (now - start[0]));
                    KindredMod.LOGGER.info("UNDERSEA AIR BELOW ({}): {}; {} ticks after it was put there, least breath {}, health {}", name, verdict[0].isEmpty() ? "passed" : "failed: " + verdict[0],
                            put[0] < 0 ? -1 : now - put[0], least[0], player == null ? 0 : player.getHealth());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(name + ": " + verdict[0])))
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
