package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.Set;

/**
 * In plain terms: a player on the floor of a pocket under the sea walks for the surface, up a shaft one block wide with the sea falling down it. It
 * comes to the shaft's middle, fits, and is up.
 *
 * <p>Technical: F-25c4hc. STAGED, all of them, the walk alone ({@code native_goto}), nothing about it to break it off. THE SHAFT is 303 Kindred's own ground in e40c16
 * (run 52068583141, kept moment Kindred-226600: {@code fixtures/e40c16-303-shaft}), its water as it stood, the player on the pocket's floor; to a platform set on
 * the sea, or toward its portal 96 off. The guards: the same rise in still water, in a shaft one wide and in a pool five wide. Up is feet at the water's
 * top cell or over it within {@value #UP_IN} ticks. {@code past} counts how often it crossed the middle of the shaft by more than 0.15 of a block, to turn back.
 */
public final class NativeShaftMiddleGameTests implements FabricGameTest {
    private static final int UP_IN = 1_200;
    private static final NativePoolGameTests.Ground GROUND = new NativePoolGameTests.Ground("e40c16-303-shaft", -23, 50, -14, 33, 17, 33);

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "shaftMiddleNear", tickLimit = 1_900)
    public void upAShaftTheSeaFallsDownToAPlatformOnIt(TestContext context) { shaft(context, "Shaftnear", new BlockPos(-19, 63, 6), false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "shaftMiddleFar", tickLimit = 1_900)
    public void upAShaftTheSeaFallsDownTowardItsPortal(TestContext context) { shaft(context, "Shaftfar", new BlockPos(-96, 64, 30), true); }

    /** The guard: still water, one wide. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "shaftMiddleStill", tickLimit = 1_900)
    public void upAShaftOfStillWater(TestContext context) { still(context, "Shaftstill", 0); }

    /** The guard: still water, five wide, nothing to fit through. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "shaftMiddlePool", tickLimit = 1_900)
    public void upThroughAPoolFiveWide(TestContext context) { still(context, "Poolrise", 2); }

    private static void shaft(TestContext context, String name, BlockPos goal, boolean partial) {
        play(context, name, partial, 62, at -> {
            BlockPos shift = new BlockPos((at.getX() >> 4 << 4) + 4000, 0, at.getZ() >> 4 << 4);
            NativePoolGameTests.lay(context, GROUND, shift);
            for (BlockPos p : BlockPos.iterate(new BlockPos(-20, 58, 5).add(shift), new BlockPos(-18, 62, 7).add(shift))) context.getWorld().setBlockState(p, Blocks.STONE.getDefaultState());
            return new BlockPos[] {new BlockPos(-7, 58, 3).add(shift), goal.add(shift), new BlockPos(-7, 58, 1).add(shift)};
        });
    }

    /** Five of still water in stone, {@code wide} to each side of its middle, the player on its floor two off that middle (a way in under water, two high), a stand at the water's edge. */
    private static void still(TestContext context, String name, int wide) {
        play(context, name, false, 0, at -> {
            BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
            FixtureGround.keep(context, o.add(-6, -1, -6), o.add(6, 7, 6));
            FixtureGround.simulated(context, o.add(-6, -1, -6), o.add(6, -1, 6));
            for (BlockPos p : BlockPos.iterate(o.add(-6, -1, -6), o.add(6, 7, 6))) {
                int x = Math.abs(p.getX() - o.getX()), z = Math.abs(p.getZ() - o.getZ()), y = p.getY() - o.getY();
                boolean in = wide == 0 && p.getX() < o.getX() && x <= 2 && z == 0 && (y == 0 || y == 1);
                context.getWorld().setBlockState(p, (y > 4 ? Blocks.AIR : y >= 0 && x <= wide && z <= wide || in ? Blocks.WATER : Blocks.STONE).getDefaultState());
            }
            return new BlockPos[] {o.add(-2, 0, 0), o.add(wide + 2, 5, 0), o};
        });
    }

    /** {@code top}: the height that is up; 0, the goal's own less one. */
    private static void play(TestContext context, String name, boolean partial, int top, java.util.function.Function<BlockPos, BlockPos[]> stage) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1_800);
        BlockPos[][] set = new BlockPos[1][];
        int[] n = {0, 300, 0, 0, 0};
        String[] fault = {null}, last = {""};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    set[0] = stage.apply(f.player().getBlockPos());
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    player.refreshPositionAndAngles(set[0][0].getX() + 0.5, set[0][0].getY(), set[0][0].getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (fault[0] == null && (player == null || player.isDead())) fault[0] = "Dead or gone after " + n[0] + " ticks";
                    if (fault[0] != null) throw new GameTestException(fault[0] + ": " + seen);
                    String state = f.runtime.nativeTaskForTest(f.id)[1];
                    // Asked for again once it ends, as the plan asks.
                    if (n[0] % 5 == 0 && (n[0] == 0 || state == null || Set.of("COMPLETED", "BLOCKED", "CANCELLED").contains(state))) {
                        n[2]++;
                        BlockPos to = set[0][1];
                        f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(to.getX()), "y", String.valueOf(to.getY()), "z", String.valueOf(to.getZ()),
                                "range", "1.0", "partial", String.valueOf(partial)));
                    }
                    n[1] = Math.min(n[1], player.getAir());
                    BlockPos foot = set[0][2];
                    double off = player.getX() - foot.getX() - 0.5, side = player.getZ() - foot.getZ() - 0.5;
                    if (Math.abs(off) < 0.5 && Math.abs(side) < 0.5 && player.isTouchingWater()) {
                        double most = Math.abs(off) > Math.abs(side) ? off : side;
                        int where = Math.abs(most) <= 0.15 ? 0 : (most > 0 ? 1 : -1) * (most == off ? 1 : 2);
                        if (where != 0) {
                            if (n[4] == -where) n[3]++;
                            n[4] = where;
                        }
                    }
                    String cell = player.getBlockPos().subtract(set[0][0]).toShortString();
                    if (!cell.equals(last[0]) && seen.length() < 1500) seen.append(n[0]).append(": ").append(last[0] = cell).append("; ");
                    if (++n[0] > UP_IN) fault[0] = "Not up in " + UP_IN + " ticks, " + n[2] + " walks, least air " + n[1];
                    context.assertTrue(fault[0] == null && player.getBlockY() >= (top == 0 ? set[0][1].getY() - 1 : top), "Not up yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("SHAFTMIDDLE {} up after {} ticks, {} walk(s), least air {}, health {}, past the middle {} time(s); {}", name, n[0], n[2], n[1], f.player().getHealth(), n[3], seen);
                    context.assertTrue(f.player().getHealth() >= 20, "Never hurt: " + f.player().getHealth());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
