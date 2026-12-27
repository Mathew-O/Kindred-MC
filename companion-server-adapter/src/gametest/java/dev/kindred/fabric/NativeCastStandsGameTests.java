package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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

/**
 * In plain terms: a player casting its portal's frame, with a block to clear that shows from none of the places it can stand, tries
 * each place once and gets on with its frame; it does not walk from the one to the other for good (F-25c4ga).
 *
 * 303 Kindred at tick 90,080 of main-t72c, as its recording kept it: the ground 33 by 17 by 33, its bag with a bucket of lava and one of
 * water, its half-cast frame, and a sculk vein in a mould's cell behind it. In the game it stepped closer 712 times. STAGED in two points:
 * the hour is held, and stone lies under the recorded ground.
 * Passes once it has cast one more block of the frame, alive, within {@value #WITHIN} ticks.
 */
public final class NativeCastStandsGameTests implements FabricGameTest {
    static final int WITHIN = 1200;

    @GameTest(templateName = "kindred_gametest:cast-303", skyAccess = true, batchId = "castStands303", tickLimit = 2400)
    public void aMouldNoStandSeesDoesNotKeepItWalkingBetweenThem(TestContext context) {
        JsonObject state = read("cast-303");
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, 2300, ReplayGameTests.edits(state));
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        var at = state.getAsJsonArray("at");
        Vec3d start = Vec3d.of(box).add(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
        long hour = state.get("timeOfDay").getAsLong();
        int[] watched = {0}, frame = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Caster"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // The corner the fixture made its body in, back to the recorded ground.
                    var ground = world.getStructureTemplateManager().getTemplate(Identifier.of("kindred_gametest", "cast-303")).orElseThrow();
                    ground.place(world, box, box, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);
                    var size = ground.getSize();
                    ReplayGameTests.groundUnder(world, box, size.getX(), size.getZ(), "cast-303");
                    long before = world.getTimeOfDay();
                    FixtureGround.whenDone(context, () -> world.setTimeOfDay(before));
                    world.setTimeOfDay(hour);
                    var player = f.player();
                    player.refreshPositionAndAngles(start.x, start.y, start.z, state.get("yaw").getAsFloat(), state.get("pitch").getAsFloat());
                    player.setVelocity(Vec3d.ZERO);
                    ReplayGameTests.restore(player, state);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) == 1, "Goal accepted");
                    var dropped = f.runtime.campaignForTest(f.id).restoreMemory(state.getAsJsonObject("memory"), box, size.getX(), size.getY(),
                            world.getServer().getTicks(), state.get("dimension").getAsString());
                    frame[0] = obsidian(context, box, size.getX(), size.getY(), size.getZ());
                    KindredMod.LOGGER.info("CASTSTANDS begins, {} obsidian, {} of its memory dropped", frame[0], dropped.size());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(hour);
                    var player = f.player();
                    if (player == null || !player.isAlive()) throw new GameTestException("The player died");
                    watched[0]++;
                    int now = watched[0] % 5 == 0 && watched[0] <= WITHIN ? obsidian(context, box, 33, 17, 33) : 0;
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    context.assertTrue(now > frame[0], "No block of its frame cast in " + Math.min(watched[0], WITHIN) + " ticks: "
                            + (bots.isEmpty() ? "" : bots.getFirst().goalProgress()) + " @ " + player.getBlockPos().subtract(box).toShortString());
                    KindredMod.LOGGER.info("CASTSTANDS cast on after {} ticks", watched[0]);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static int obsidian(TestContext context, BlockPos box, int w, int h, int d) {
        int count = 0;
        for (BlockPos at : BlockPos.iterate(box, box.add(w - 1, h - 1, d - 1))) if (context.getWorld().getBlockState(at).isOf(Blocks.OBSIDIAN)) count++;
        return count;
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
