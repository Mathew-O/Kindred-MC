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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** A trial, not counted (F-25c4eo7): two waters of e40c19, each a kept moment laid over its seed's own ground. STAGED. */
public final class NativeTwoWatersGameTests implements FabricGameTest {
    static final int WITHIN = 3600;

    @GameTest(templateName = "kindred_gametest:waters-8675309", skyAccess = true, batchId = "watersCave", tickLimit = WITHIN + 1200)
    public void underTheShore(TestContext context) { run(context, "Shorecave", "waters-8675309", false); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "watersCleft", tickLimit = WITHIN + 1200)
    public void overTheCleft(TestContext context) { run(context, "Cleft", "waters-20261030", true); }

    private static void run(TestContext context, String name, String scene, boolean high) {
        JsonObject state = read(scene);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, WITHIN + 1100, ReplayGameTests.edits(state));
        BlockPos plot = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        var made = state.getAsJsonArray("sceneOrigin");
        var kept = state.getAsJsonArray("origin");
        // The cleft at the game's own height: its lava lies a hundred blocks under it.
        BlockPos box = high ? plot.withY(made.get(1).getAsInt()) : plot;
        BlockPos old = box.add(kept.get(0).getAsInt() - made.get(0).getAsInt(), kept.get(1).getAsInt() - made.get(1).getAsInt(), kept.get(2).getAsInt() - made.get(2).getAsInt());
        var at = state.getAsJsonArray("at");
        Vec3d start = Vec3d.of(old).add(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
        // Under the shore it stood at the wet end of its tunnel, a block over and two behind where the moment was kept.
        if (!high) start = Vec3d.ofBottomCenter(box.add(202 - 184, 47 - 36, 234 - 216));
        Vec3d from = start;
        int[] watched = {0}, laid = {0}, wet = {0};
        long[] placed = {0};
        String[] last = {""};
        double[] far = {0};
        int[] top = {-999}, low = {999};
        var lava = box.add(38, -85, 38);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var ground = world.getStructureTemplateManager().getTemplate(Identifier.of("kindred_gametest", scene)).orElseThrow();
                    var size = ground.getSize();
                    if (high) for (BlockPos p : BlockPos.iterate(box.add(-1, -90, -1), box.add(size.getX(), -1, size.getZ()))) world.setBlockState(p, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    if (high) for (BlockPos p : BlockPos.iterate(lava.add(-1, 0, -1), lava.add(1, 0, 1))) world.setBlockState(p, Blocks.LAVA.getDefaultState(), Block.NOTIFY_LISTENERS);
                    ground.place(world, box, box, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);
                    if (!high) ReplayGameTests.groundUnder(world, box, size.getX(), size.getZ(), scene);
                    world.setTimeOfDay(1_000);
                    placed[0] = context.getTick();
                    f.player().refreshPositionAndAngles(from.x, from.y, from.z, 0, 0);
                })
                .createAndAdd(() -> {
                    f.player().refreshPositionAndAngles(from.x, from.y, from.z, 0, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                    f.player().setAir(300);
                    context.assertTrue(context.getTick() - placed[0] >= 100, "Its light and water settling");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var player = f.player();
                    var before = world.getDifficulty();
                    FixtureGround.whenDone(context, () -> world.getServer().setDifficulty(before, true));
                    world.getServer().setDifficulty(net.minecraft.world.Difficulty.byName(state.get("difficulty").getAsString()), true);
                    ReplayGameTests.restore(player, state);
                    player.setAir(300);
                    if (f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) != 1) throw new GameTestException("Goal not accepted");
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.seaTopForTest(box.getY() + SeaWayOut.SEA_TOP - made.get(1).getAsInt());
                    var dropped = campaign.restoreMemory(state.getAsJsonObject("memory"), old, 33, 17, world.getServer().getTicks(), state.get("dimension").getAsString());
                    if (high) for (BlockPos p : BlockPos.iterate(lava.add(-1, 0, -1), lava.add(1, 0, 1))) campaign.knowledge().remember(WorldKnowledge.Kind.LAVA, p.toImmutable());
                    KindredMod.LOGGER.info("TWOWATERS {} begins at {} health {} food {}, {} of its memory dropped", scene, player.getBlockPos().subtract(box).toShortString(), player.getHealth(),
                            player.getHungerManager().getFoodLevel(), dropped.size());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    var player = f.player();
                    int t = ++watched[0];
                    if (player == null || !player.isAlive()) ReplayGameTests.failNow(context, scene + " died after " + t + " ticks; last " + last[0]);
                    BlockPos feet = player.getBlockPos();
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    last[0] = progress;
                    far[0] = Math.max(far[0], player.getPos().distanceTo(from));
                    top[0] = Math.max(top[0], feet.getY() - box.getY());
                    low[0] = Math.min(low[0], feet.getY() - box.getY());
                    if (player.isSubmergedInWater()) wet[0]++;
                    boolean out = player.isOnGround() && !player.isTouchingWater() && context.getWorld().isSkyVisible(feet.up());
                    String now = scene + " after " + t + " ticks at " + feet.subtract(box).toShortString() + ", " + String.format(java.util.Locale.ROOT, "%.1f", player.getPos().distanceTo(from))
                            + " off, farthest " + String.format(java.util.Locale.ROOT, "%.1f", far[0]) + ", Y " + low[0] + " to " + top[0] + ", under water " + wet[0] + " ticks, health " + player.getHealth() + ": " + progress;
                    if (t % 600 == 0) KindredMod.LOGGER.info("TWOWATERS so far: {}", now);
                    if (out) { KindredMod.LOGGER.info("TWOWATERS out: {}", now); return; }
                    if (t >= WITHIN) { KindredMod.LOGGER.info("TWOWATERS not out: {}", now); ReplayGameTests.failNow(context, "Not out: " + now); }
                    context.assertTrue(false, now);
                })
                .createAndAdd(() -> f.runtime.stop())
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
