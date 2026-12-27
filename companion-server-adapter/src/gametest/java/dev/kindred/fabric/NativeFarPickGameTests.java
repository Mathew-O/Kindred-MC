package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: a fortress or a warped forest it remembers far off, a player goes toward without looking all the way there; once it
 * is in view, it looks and picks where to go.
 *
 * Technical: F-25c4eo2, part 3. STAGED, on the Nether's flat roof, where nothing stands in a line: small pads of nether brick or
 * warped nylium put there and in its memory, the player set on the roof by them on its own End goal, its search for a fortress or for
 * pearls. On main the room over a remembered block was looked at from wherever the player was, and every chunk between was loaded or made.
 */
public final class NativeFarPickGameTests implements FabricGameTest {
    private static final int ROOF = 128, FAR = 320, WATCH = 60;

    /** Main loads the ground between. The fortress 320 off: none is loaded, and it goes toward it; set 40 off, it picks its cell by it. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "farPickFortress", tickLimit = 1_500)
    public void aFortressFarOffItGoesTowardAndPicksItsCellOnceInView(TestContext context) {
        run(context, "Farfort", new Scene(Blocks.NETHER_BRICKS, WorldKnowledge.Kind.NETHER_BRICK, 0, new int[] {FAR}, 40), "fortress at ", ": walks to ");
    }

    /** Main loads the ground between. A warped forest 320 off: none is loaded, and the walk to it is asked for, as main asks. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "farPickForest", tickLimit = 1_500)
    public void aWarpedForestFarOffItAsksToWalkTo(TestContext context) {
        run(context, "Farforest", new Scene(Blocks.WARPED_NYLIUM, WorldKnowledge.Kind.WARPED, 16, new int[] {FAR}, 0), "Walk into the warped forest for endermen", "");
    }

    /** One forest 40 off and one 320 off. The near one first, looked at; none is loaded for the far one, which comes next: main loads there too. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "farPickNearer", tickLimit = 1_500)
    public void ofTwoWarpedForestsItWalksToTheNearerOne(TestContext context) {
        run(context, "Nearforest", new Scene(Blocks.WARPED_NYLIUM, WorldKnowledge.Kind.WARPED, 16, new int[] {40, FAR}, 0), "Walk into the warped forest for endermen", "");
    }

    /** A guard, main passes it: the fortress 40 off in plain sight. It picks its cell by it, as ever. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "farPickInView", tickLimit = 1_500)
    public void aFortressInViewItPicksItsCellByAsEver(TestContext context) {
        run(context, "Nearfort", new Scene(Blocks.NETHER_BRICKS, WorldKnowledge.Kind.NETHER_BRICK, 0, new int[] {40}, 0), "fortress at ", ": walks to ");
    }

    /** Pads of {@code block} at each of {@code off} west of it, {@code rods} on it; {@code then}, how far from the first pad it is set after a while, 0 to leave it. */
    private record Scene(Block block, WorldKnowledge.Kind kind, int rods, int[] off, int then) { }

    private static void run(TestContext context, String name, Scene scene, String says, String and) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1_400);
        List<String> lines = NativeLoadedLookGameTests.watch(context, name);
        BlockPos[] stand = new BlockPos[1], first = new BlockPos[1];
        long[] at = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    BlockPos in = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    f.player().refreshPositionAndAngles(in.getX() + 0.5, in.getY(), in.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(f.player());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.getServerWorld().getRegistryKey() == World.NETHER, "Through to the Nether");
                    var nether = player.getServerWorld();
                    stand[0] = player.getBlockPos().withY(ROOF);
                    first[0] = stand[0].west(scene.off[0]);
                    if (scene.rods > 0) player.getInventory().setStack(8, new ItemStack(Items.BLAZE_ROD, scene.rods));
                    for (int off : scene.off) {
                        BlockPos pad = stand[0].west(off);
                        FixtureGround.keep(context, nether, pad.add(-2, 0, -2), pad.add(2, 0, 2));
                        for (BlockPos p : BlockPos.iterate(pad.add(-2, 0, -2), pad.add(2, 0, 2))) nether.setBlockState(p, scene.block.getDefaultState());
                    }
                    set(player, stand[0]);
                    lines.clear();
                    NativeLoadedLookGameTests.LOADED.clear();
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    // After its first look round in the Nether: that one begins its sight afresh, forgetting anything staged before it.
                    if (context.getTick() - at[0] < 25) throw new GameTestException("Looking round");
                })
                .createAndAdd(() -> {
                    set(f.player(), stand[0]);
                    var knowledge = f.runtime.campaignForTest(f.id).knowledge();
                    for (int off : scene.off) knowledge.remember(scene.kind, stand[0].west(off));
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (context.getTick() - at[0] < WATCH) throw new GameTestException("Watching");
                })
                .createAndAdd(() -> {
                    int far = scene.off[scene.off.length - 1], from = stand[0].getX() - far + 48, to = stand[0].getX() - 48, z = stand[0].getZ() >> 4;
                    var between = NativeLoadedLookGameTests.LOADED.stream().map(ChunkPos::new).filter(p -> p.z == z && p.getStartX() >= from && p.getEndX() <= to).distinct().toList();
                    KindredMod.LOGGER.info("FARPICK {}: {} chunks loaded past its view, {} on; {}", name, between.size(), stand[0].getX() - f.player().getBlockX(), said(lines));
                    context.assertTrue(between.isEmpty(), "Ground loaded for a look: " + between.size() + " chunks past its view; " + said(lines));
                    // Not for a forest: that walk is asked for and then, its forest taken for visited, another given in its place, here and on main.
                    context.assertTrue(scene.off[0] < FAR || scene.kind == WorldKnowledge.Kind.WARPED || stand[0].getX() - f.player().getBlockX() > 4, "On its way there: " + (stand[0].getX() - f.player().getBlockX()) + " blocks; " + said(lines));
                    if (scene.then > 0) set(f.player(), first[0].east(scene.then));
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    boolean picked = lines.stream().anyMatch(l -> l.contains(says) && l.contains(and) && (!l.contains("goal at") || scene.kind == WorldKnowledge.Kind.WARPED));
                    if (!picked && context.getTick() - at[0] < 200) throw new GameTestException("Not picked yet");
                    KindredMod.LOGGER.info("FARPICK {}: picked {}, {} ticks on; {}", name, picked, context.getTick() - at[0], said(lines));
                    context.assertTrue(picked, "It says \"" + says + and + "\": " + said(lines));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static String said(List<String> lines) {
        return String.join("; ", lines.stream().filter(l -> !l.startsWith("FARPICK") && (l.contains("F-25c4eo2") || l.contains(" fortress at ") || l.contains("goal at")))
                .map(l -> l.replaceFirst(" goal at -?\\d+ -?\\d+ -?\\d+", "")).distinct().limit(8).toList());
    }

    private static void set(net.minecraft.server.network.ServerPlayerEntity player, BlockPos at) {
        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
    }
}
