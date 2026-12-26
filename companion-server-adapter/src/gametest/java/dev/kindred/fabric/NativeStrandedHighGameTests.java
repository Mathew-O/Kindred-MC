package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * In plain terms: a player that needs logs and stands stranded up high under the open sky, on a tree's top or on a ledge, gets
 * down or gets its log; it does not pace the few cells up there (F-25c6k32).
 *
 * Two moments of main-t72c as their recordings kept them: the ground 33 by 17 by 33 round the player, its bag, health, food and
 * the goal's memory. STAGED in three points: how long ago its last walk was refused is set back to {@value #AGO} ticks, for both
 * were recorded some 1,100 into the 1,200 that a stranding lasts; the hour is held; and stone lies under the recorded ground.
 * Passes once it stands four or more below where it began, or has a log, alive, within {@value #WITHIN} ticks: by where it is
 * and what it holds, never by what its task is called.
 */
public final class NativeStrandedHighGameTests implements FabricGameTest {
    static final int WITHIN = 3600, AGO = 60, LOWER = 4;

    /** 404 Echo at tick 269,520: on the leaves of a jungle tree at Y 95, nothing in its bag, the logs under the leaves. */
    @GameTest(templateName = "kindred_gametest:stranded-404", skyAccess = true, batchId = "strandedHigh404", tickLimit = 4400)
    public void onATreesTopItGetsDownOrGetsItsLog(TestContext context) {
        play(context, "stranded-404", "Treetop");
    }

    /**
     * 505 Sol at tick 81,900: on the pillar of andesite it stands on, five over the ground, health 10, food 2, too hurt to jump.
     * Without the change it fails here in another way than the game: there it paced the pillar's top, here it mostly stands and waits.
     */
    @GameTest(templateName = "kindred_gametest:stranded-505", skyAccess = true, batchId = "strandedHigh505", tickLimit = 4400)
    public void onALedgeFiveUpItGetsDownOrGetsItsLog(TestContext context) {
        play(context, "stranded-505", "Ledge");
    }

    private static void play(TestContext context, String scene, String name) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, 4300, ReplayGameTests.edits(read(scene)));
        JsonObject state = read(scene);
        state.getAsJsonObject("memory").addProperty("strandedAgo", AGO);
        // The structure stands one above the test's origin.
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        var at = state.getAsJsonArray("at");
        Vec3d start = Vec3d.of(box).add(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
        long hour = state.get("timeOfDay").getAsLong();
        int[] watched = {0}, turns = {0}, lowest = {Integer.MAX_VALUE};
        BlockPos[] feet = new BlockPos[1];
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // The corner the fixture made its body in, back to the recorded ground.
                    var ground = world.getStructureTemplateManager().getTemplate(Identifier.of("kindred_gametest", scene)).orElseThrow();
                    ground.place(world, box, box, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);
                    ReplayGameTests.groundUnder(world, box, ground.getSize().getX(), ground.getSize().getZ(), scene);
                    world.setTimeOfDay(hour);
                    var player = f.player();
                    player.refreshPositionAndAngles(start.x, start.y, start.z, state.get("yaw").getAsFloat(), state.get("pitch").getAsFloat());
                    player.setVelocity(Vec3d.ZERO);
                    ReplayGameTests.restore(player, state);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) == 1, "Goal accepted");
                    var campaign = f.runtime.campaignForTest(f.id);
                    var size = ground.getSize();
                    var dropped = campaign.restoreMemory(state.getAsJsonObject("memory"), box, size.getX(), size.getY(), world.getServer().getTicks(),
                            state.get("dimension").getAsString());
                    KindredMod.LOGGER.info("STRANDED {} begins at {}, {} of its memory dropped", scene, player.getBlockPos().subtract(box).toShortString(), dropped.size());
                    feet[0] = player.getBlockPos().toImmutable();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(hour);
                    var player = f.player();
                    if (player == null || !player.isAlive()) throw new GameTestException("The player died; " + seen);
                    BlockPos now = player.getBlockPos();
                    int down = (int) Math.floor(start.y) - now.getY();
                    lowest[0] = Math.min(lowest[0], -down);
                    if (!now.equals(feet[0])) turns[0]++;
                    feet[0] = now.toImmutable();
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    if (watched[0]++ % 200 == 0) seen.append(watched[0]).append(": ").append(bots.isEmpty() ? "" : bots.getFirst().goalProgress()).append(" @ ")
                            .append(now.subtract(box).toShortString()).append("; ");
                    boolean log = player.getInventory().contains(stack -> stack.isIn(ItemTags.LOGS));
                    if (watched[0] <= WITHIN && (log || player.isOnGround() && down >= LOWER)) {
                        KindredMod.LOGGER.info("STRANDED {} out after {} ticks, {} lower, log {}, health {}, {} cells changed", scene, watched[0], down, log, player.getHealth(), turns[0]);
                        return;
                    }
                    if (watched[0] == WITHIN) KindredMod.LOGGER.info("STRANDED {} still up there after {} ticks: {} cells changed, lowest {}, health {}; {}", scene, WITHIN,
                            turns[0], lowest[0], player.getHealth(), seen);
                    context.assertTrue(false, "Still up there after " + Math.min(watched[0], WITHIN) + " ticks, " + turns[0] + " cells changed: "
                            + (seen.length() > 500 ? "..." + seen.substring(seen.length() - 500) : seen));
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static JsonObject read(String scene) {
        var file = FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/stranded/" + scene + ".json"))
                .orElseThrow(() -> new GameTestException("No recording for " + scene));
        try {
            return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new GameTestException("The recording does not read: " + unreadable);
        }
    }
}
