package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * In plain terms: an AI player knows a lit portal it stands in, has just stepped out of or sees from the side, and not one behind a wall.
 *
 * Technical: F-22c214. A lit portal is remembered by a sight line ({@code Sight.needsSight}); its blocks stop no line, so each place asks whether one reaches a portal's cell.
 * STAGED: the player is set down at each place in one tick, a fresh {@link WorldKnowledge} sweeping twice round it there. Fixed before any count: known in the portal, a step in
 * front of it, and from its side past the frame's edge; not known behind a wall. 40 of 40. Straight along the frame its obsidian hides the pane from a person too: that place is
 * said and nothing asked of it.
 */
public final class NativePortalSightGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalSight", tickLimit = 400)
    public void aPortalIsKnownWhereItIsSeenAndNotBehindAWall(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Looker"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context); // Its pane x 3 and 4, y 3 to 5, z 3; its frame's sides at x 2 and 5.
                    Map<String, Boolean> known = new LinkedHashMap<>();
                    known.put("in it", knows(context, f, new BlockPos(3, 3, 3)));
                    known.put("a step in front", knows(context, f, new BlockPos(3, 2, 4)));
                    known.put("from its side", knows(context, f, new BlockPos(7, 2, 5)));
                    known.put("straight along its frame", knows(context, f, new BlockPos(7, 2, 3)));
                    // The player in a stone cell of its own; the pane's faces open to the air as before.
                    for (BlockPos c : BlockPos.iterate(new BlockPos(5, 2, 5), new BlockPos(7, 5, 7))) {
                        boolean inside = c.getX() == 6 && c.getZ() == 6 && c.getY() < 4;
                        context.setBlockState(c, inside ? Blocks.AIR : Blocks.STONE);
                    }
                    known.put("behind a wall", knows(context, f, new BlockPos(6, 2, 6)));
                    KindredMod.LOGGER.info("Portal sight: {}", known);
                    context.assertTrue(known.get("in it") && known.get("a step in front") && known.get("from its side"), "A portal in its sight not known: " + known);
                    context.assertTrue(!known.get("behind a wall"), "A portal known through a wall: " + known);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Whether, set down there and its surroundings swept twice, it knows of a lit portal of this plot. */
    private static boolean knows(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos at) {
        var player = f.player();
        BlockPos feet = context.getAbsolutePos(at);
        player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
        player.setVelocity(Vec3d.ZERO);
        var knowledge = new WorldKnowledge();
        for (int i = 0; i < 4000 && knowledge.sweeps() < 2; i++) knowledge.scan(player);
        context.assertTrue(knowledge.sweeps() >= 2, "Its surroundings swept twice");
        for (int x = 3; x <= 4; x++) for (int y = 3; y <= 5; y++) if (knowledge.knows(WorldKnowledge.Kind.PORTAL, context.getAbsolutePos(new BlockPos(x, y, 3)))) return true;
        return false;
    }
}
