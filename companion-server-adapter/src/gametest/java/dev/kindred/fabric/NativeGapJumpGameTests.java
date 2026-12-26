package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: a player whose way jumps a gap goes to the jump and makes it. It does not walk into the gap making for the block
 * after the landing, and a leaf it brushes on the way there does not make it hop into it.
 *
 * Technical: F-25c4fn. Two deaths of e40c14 (main 7e487ea), their ground cut from the worlds that batch left:
 * <ul>
 * <li>Canopy, seed 606, Echo at tick 221,230 (x 86 to 104, y 62 to 79, z 92 to 109): over tree tops, a jump two wide from
 * 99, 72, 101 to 99, 72, 98 and then back beside it to 98, 72, 99, which is nearer than the landing.</li>
 * <li>Treetops, seed 8675309, Echo at tick 220,043 (x -36 to -12, y 109 to 120, z 188 to 214): up a tree and over a gap one wide
 * from -24, 115, 199, a leaf block at its side on the way there. Hungry, so at no sprint.
 * From where its first fall left it, by its recorded goal, the way it fell the four times after.</li>
 * </ul>
 * Not as recorded: the walk alone, no plan running, day, no mobs, full health; its leaves kept from falling; bedrock under it.
 *
 * STAGED besides, stone ways three wide, twelve up, food to sprint: gaps of one and of two, straight on, and round a corner before the
 * jump and another at its landing.
 *
 * Criteria, fixed before any counted run: Canopy and Treetops each kept if main falls in at least 7 of 10, the change 40 of 40; the four
 * staged ways the change 40 of 40, and its median time on each at most 5% over main's; Soulside, STAGED (NETHER LAVA's, from reading the
 * code, for F-25c6n11's walk on soul sand; a guard, no fall of it was met), the change 40 of 40, main's count reported.
 */
public final class NativeGapJumpGameTests implements FabricGameTest {
    private static final int WATCH = 500;
    /** Where the staged ways are in the wide field, and how high. */
    private static final int X = 40, Z = 40, Y = 14;

    /** A walk: from and to in the structure's own cells, as it is asked for, its food, where the gap's level is, and when it is over it. */
    private record Walk(String name, BlockPos start, BlockPos goal, int range, boolean partial, int food, int level, Over over) { }

    private interface Over { boolean at(double x, double z); }

    @GameTest(templateName = "kindred_gametest:gapcanopy-606", batchId = "gapCanopy", tickLimit = WATCH + 500)
    public void overTheTreesItMakesItsJumpNotTheBlockAfterIt(TestContext context) {
        treesDown(context);
        run(context, new Walk("Canopy", new BlockPos(98 - 86, 74 - 61, 105 - 92), new BlockPos(88 - 86, 70 - 61, 96 - 92), 1, false, 11, 72 - 61, (x, z) -> z < 100 - 92));
    }

    @GameTest(templateName = "kindred_gametest:gaptreetops-8675309", batchId = "gapTreetops", tickLimit = WATCH + 500)
    public void aLeafBesideItsWayToAJumpDoesNotMakeItHopIntoTheGap(TestContext context) {
        treesDown(context);
        run(context, treetops("Treetops"));
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "gapOne", tickLimit = WATCH + 500)
    public void overAGapOfOneStraightOnItKeepsItsPace(TestContext context) { way(context, "Gapone", 1, false); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "gapTwo", tickLimit = WATCH + 500)
    public void overAGapOfTwoStraightOnItKeepsItsPace(TestContext context) { way(context, "Gaptwo", 2, false); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "gapCornerOne", tickLimit = WATCH + 500)
    public void overAGapOfOneRoundACornerItKeepsItsPace(TestContext context) { way(context, "Cornerone", 1, true); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "gapCornerTwo", tickLimit = WATCH + 500)
    public void overAGapOfTwoRoundACornerItKeepsItsPace(TestContext context) { way(context, "Cornertwo", 2, true); }

    /** STAGED on Treetops' ground: soul sand for the two leaf blocks it stands on before its jump (F-25c6n11's walk on it). */
    @GameTest(templateName = "kindred_gametest:gaptreetops-8675309", batchId = "gapSoul", tickLimit = WATCH + 500)
    public void aLeafBesideItsWayOnSoulSandDoesNotMakeItHopIntoTheGap(TestContext context) {
        for (int z = 198; z <= 199; z++) {
            context.getWorld().setBlockState(context.getAbsolutePos(new BlockPos(-24 + 36, 114 - 108, z - 188)), Blocks.SOUL_SAND.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
        treesDown(context);
        run(context, treetops("Soulside"));
    }

    private static Walk treetops(String name) {
        return new Walk(name, new BlockPos(-24 + 36, 111 - 108, 200 - 188), new BlockPos(-23 + 36, 117 - 108, 209 - 188), 3, true, 5, 115 - 108, (x, z) -> z >= 200.7 - 188 && x < -23 + 36);
    }

    /** Three wide: along x to the gap and on; or first along z, turning toward the gap, and along z again from its landing. */
    private static void way(TestContext context, String name, int gap, boolean corner) {
        int from = X + 8, land = from + gap + 1;
        if (corner) floor(context, X + 4, X + 6, Z - 9, Z + 1);
        floor(context, corner ? X + 4 : X, from, Z - 1, Z + 1);
        floor(context, land, corner ? land + 2 : land + 8, Z - 1, Z + 1);
        if (corner) floor(context, land, land + 2, Z - 1, Z + 9);
        BlockPos start = corner ? new BlockPos(X + 5, Y, Z - 8) : new BlockPos(X + 1, Y, Z);
        BlockPos goal = corner ? new BlockPos(land + 1, Y, Z + 8) : new BlockPos(land + 7, Y, Z);
        run(context, new Walk(name, start, goal, 1, false, 20, Y, (x, z) -> x >= land - 0.3));
    }

    private static void floor(TestContext context, int x0, int x1, int z0, int z1) {
        for (BlockPos at : BlockPos.iterate(new BlockPos(x0, Y - 1, z0), new BlockPos(x1, Y - 1, z1))) {
            context.getWorld().setBlockState(context.getAbsolutePos(at), Blocks.STONE.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
    }

    /**
     * The trees taken away as the case ends, its whole plot down to the air (F-22c204): left standing, they were in sight of the test placed
     * beside it next, whose player went for their logs instead of casting its portal.
     */
    private static void treesDown(TestContext context) {
        var world = context.getWorld();
        Box plot = context.getTestBox();
        FixtureGround.whenDone(context, () -> {
            for (BlockPos at : BlockPos.iterate(BlockPos.ofFloored(plot.minX, plot.minY, plot.minZ), BlockPos.ofFloored(plot.maxX - 1, plot.maxY - 1, plot.maxZ - 1))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
            }
        });
    }

    private static void run(TestContext context, Walk walk) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos from = context.getAbsolutePos(walk.start), to = context.getAbsolutePos(walk.goal), zero = context.getAbsolutePos(BlockPos.ORIGIN);
        int[] tick = {0};
        boolean[] over = {false}, fell = {false}, stood = {false}, done = {false};
        String[] ended = {null};
        Map<String, String> asked = Map.of("x", String.valueOf(to.getX()), "y", String.valueOf(to.getY()), "z", String.valueOf(to.getZ()), "range", String.valueOf(walk.range), "partial", String.valueOf(walk.partial));
        StringBuilder trail = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, walk.name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    player.refreshPositionAndAngles(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(walk.food);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", asked))
                .createAndAdd(() -> {
                    var player = f.player();
                    if (!done[0]) {
                        tick[0]++;
                        Vec3d at = player.getPos().subtract(Vec3d.of(zero));
                        String state = f.runtime.nativeTaskForTest(f.id)[1];
                        // Up at the gap's level; then either it stands past the gap, or it is down in it.
                        stood[0] |= player.isOnGround() && at.y > walk.level - 0.2;
                        over[0] |= stood[0] && player.isOnGround() && at.y > walk.level - 1.1 && walk.over.at(at.x, at.z);
                        fell[0] |= stood[0] && !over[0] && at.y < walk.level - 1.6;
                        if (trail.length() < 2500) trail.append(String.format(Locale.ROOT, "%.2f,%.2f,%.2f%s ", at.x, at.y, at.z, player.isSprinting() ? "s" : ""));
                        if (tick[0] > 5 && (state == null || Set.of("COMPLETED", "BLOCKED", "CANCELLED").contains(state))) ended[0] = String.valueOf(state);
                        done[0] = ended[0] != null && player.isOnGround() || fell[0] || tick[0] >= WATCH || !player.isAlive();
                        if (done[0]) {
                            KindredMod.LOGGER.info("GAPJUMP {}: over {}, fell {}, ended {}, {} ticks", walk.name, over[0], fell[0], ended[0], tick[0]);
                            KindredMod.LOGGER.info("GAPJUMP {} trail: {}", walk.name, trail);
                        }
                    }
                    context.assertTrue(done[0], "Walking: " + tick[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(over[0] && !fell[0] && "COMPLETED".equals(ended[0]), walk.name + ": over the gap " + over[0] + ", fell into it " + fell[0] + ", ended " + ended[0] + " after " + tick[0] + " ticks");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
