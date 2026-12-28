package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * In plain terms: a player beside its lit portal with rock between goes through that rock, rather than again and again for a place in front of the
 * portal that no way leads to.
 *
 * Technical: F-25c6k52. The ground round e40c19's 606 Sol, as its kept moment has it (tick 135,980; 33 by 17 by 33), its lit portal with it, in stone. STAGED:
 * the player where it stood when it was first sent there, 253, -51, -132, the portal's foot at 248, -53, -130, six off; its kit the way-in cases'
 * ({@link NativeDeepWalkGameTests#stand}); by day. Judged by the ticks until it is through, {@value #WITHIN} at most.
 */
public final class NativeStandLetGoGameTests implements FabricGameTest {
    static final int WITHIN = 1_200;
    private static final String BOX = "/fixtures/e40c19-606-stand";
    private static final BlockPos CORNER = new BlockPos(235, -57, -148), PORTAL = new BlockPos(248, -53, -130), START = new BlockPos(253, -51, -132);
    private static final int WIDE = 33, HIGH = 17, ROCK = 10;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "standLetGo", tickLimit = WITHIN + 600)
    public void sixFromItsPortalWithRockBetweenItDigsItsWayIn(TestContext context) {
        String name = "Stander";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 400);
        BlockPos[] shift = new BlockPos[1];
        int[] ticks = {-1};
        boolean[] told = {false}, in = {false};
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    // Far off the test grid, as the other recorded grounds are, its own heights kept.
                    shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - CORNER.getX(), 0, (p.getZ() >> 4 << 4) - CORNER.getZ());
                    lay(context, shift[0]);
                    BlockPos frame = PORTAL.add(shift[0]).down().offset(Direction.SOUTH);
                    NativeDeepWalkGameTests.stand(context, f, START.add(shift[0]), new PortalRunCampaign.PortalSite(frame, Direction.NORTH, Direction.EAST, frame.north().east()));
                })
                .createAndAdd(() -> {
                    context.assertTrue(context.getWorld().getBlockState(PORTAL.add(shift[0])).isOf(Blocks.NETHER_PORTAL), "STAGING: its portal lit");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    if (!told[0]) ticks[0]++;
                    in[0] |= player != null && player.getServerWorld().getRegistryKey() == World.NETHER;
                    if (ticks[0] % 100 == 0 && !told[0] && player != null) trace.append(ticks[0]).append(": ").append(player.getBlockPos().subtract(shift[0]).toShortString()).append(' ')
                            .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    context.assertTrue(in[0] || ticks[0] > WITHIN, "Watched: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("STAND {}: through {} after {} ticks; {}", name, in[0], ticks[0], trace);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> context.assertTrue(in[0], "Through its portal within " + WITHIN + " ticks; " + trace))
                .completeIfSuccessful();
    }

    /** The recorded ground, with {@value #ROCK} of stone round it and over it. */
    private static void lay(TestContext context, BlockPos shift) {
        var world = context.getWorld();
        BlockPos corner = CORNER.add(shift), min = corner.add(-ROCK, -2, -ROCK), max = corner.add(WIDE - 1 + ROCK, HIGH - 1 + ROCK, WIDE - 1 + ROCK);
        FixtureGround.farGround(context, min, max);
        for (BlockPos cell : BlockPos.iterate(min, max)) world.setBlockState(cell, Blocks.STONE.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        try (var names = NativeStandLetGoGameTests.class.getResourceAsStream(BOX + ".txt");
             var cells = new java.util.zip.InflaterInputStream(NativeStandLetGoGameTests.class.getResourceAsStream(BOX + ".bin"))) {
            var states = new String(names.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().map(NativeDeepWalkGameTests::state).toArray(BlockState[]::new);
            byte[] b = cells.readAllBytes();
            int i = 0;
            for (int y = 0; y < HIGH; y++) for (int z = 0; z < WIDE; z++) for (int x = 0; x < WIDE; x++, i += 2) {
                world.setBlockState(corner.add(x, y, z), states[(b[i] & 255) << 8 | b[i + 1] & 255], Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
        } catch (java.io.IOException failed) {
            throw new AssertionError("The recorded ground could not be read", failed);
        }
    }
}
