package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Locale;
import java.util.Map;

/**
 * In plain terms: can a player walk back to where it died, 150 blocks off: over open ground, and down the stair of its own mine?
 *
 * STAGED (F-25c4iq), a question put to main, no rule of its own. A field of grass {@value #HALF} each way, by day, no mob. The player is set at one corner, as if it had woken there, and is given one walk after
 * another to a place in the other corner, each as far as its planner gets it, until it is within {@value #AT} of it or {@value #NO_NEARER} walks running brought it no nearer.
 * <ul>
 *   <li><b>OPEN</b>: the place is on the grass.</li>
 *   <li><b>MINE</b>: it is {@value #DEEP} below, at the foot of a straight stair one wide and three high, as a player digs one, whose mouth is {@value #DEEP} blocks nearer. (NEAR)</li>
 *   <li><b>BEYOND</b>: the same stair from the other side: its mouth is farther off than the place, which lies under the grass between.</li>
 *   <li><b>BRANCH</b>: as BEYOND, and the place is at the end of a level tunnel {@value #BRANCH} long from the stair's foot, back toward where the player comes from.</li>
 * </ul>
 * The stair is laid by the fixture. A death clears what the player remembers of its ways, and the planner is given none of it.
 */
public final class NativeKitFarGameTests implements FabricGameTest {
    static final int HALF = 54, EDGE = 52, DEEP = 34, AT = 3, NO_NEARER = 4, BRANCH = 24, WITHIN = 3000, BEGINS = 60;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitFarOpen", tickLimit = WITHIN + 600)
    public void overOpenGroundItGetsThere(TestContext context) { run(context, "Faropen", Mine.OPEN); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitFarMine", tickLimit = WITHIN + 600)
    public void downItsOwnStairItGetsThere(TestContext context) { run(context, "Farmine", Mine.NEAR); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitFarBeyond", tickLimit = WITHIN + 600)
    public void downAStairWhoseMouthLiesBeyondThePlaceItGetsThere(TestContext context) { run(context, "Farbeyond", Mine.BEYOND); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitFarBranch", tickLimit = WITHIN + 600)
    public void downItsStairAndAlongItsTunnelItGetsThere(TestContext context) { run(context, "Farbranch", Mine.BRANCH); }

    enum Mine { OPEN, NEAR, BEYOND, BRANCH }

    private static void run(TestContext context, String name, Mine kind) {
        boolean mine = kind != Mine.OPEN;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 500);
        BlockPos o = context.getAbsolutePos(new BlockPos(60, 36, 60)), wake = o.add(EDGE, 0, EDGE);
        // The stair's foot and mouth; the place is at the foot, or at the end of a level tunnel from it.
        BlockPos foot = o.add(kind == Mine.BEYOND || kind == Mine.BRANCH ? -EDGE + DEEP : -EDGE, mine ? -DEEP : 0, -EDGE);
        int along = kind == Mine.BEYOND || kind == Mine.BRANCH ? -1 : 1;
        BlockPos mouth = foot.add(along * DEEP, mine ? DEEP : 0, 0), kit = kind == Mine.BRANCH ? foot.add(0, 0, BRANCH) : foot;
        int[] ticks = {0}, waited = {0}, walks = {0}, still = {0}, askedAt = {-1};
        boolean[] begun = {false}, neverBegan = {false};
        double[] best = {1e9};
        String[] verdict = {null};
        StringBuilder trail = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-HALF, -3, -HALF), o.add(HALF, 3, HALF));
                    FixtureGround.simulated(context, o.add(-HALF, 0, -HALF), o.add(HALF, 0, HALF));
                    for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) {
                        for (int y = -3; y < 0; y++) world.setBlockState(o.add(x, y, z), y == -1 ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.STONE.getDefaultState());
                        for (int y = 0; y <= 3; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    if (mine) {
                        BlockPos low = new BlockPos(Math.min(foot.getX(), mouth.getX()) - 2, foot.getY() - 1, foot.getZ() - 2), high = new BlockPos(Math.max(foot.getX(), mouth.getX()) + 2, o.getY() - 4, kit.getZ() + 2);
                        FixtureGround.keep(context, low, high);
                        for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                        // Each step one down and one along, three high; its foot two long.
                        for (int step = 0; step <= DEEP; step++) for (int up = 0; up <= 2; up++) world.setBlockState(foot.add(along * step, step + up, 0), Blocks.AIR.getDefaultState());
                        for (int up = 0; up <= 1; up++) world.setBlockState(foot.add(-along, up, 0), Blocks.AIR.getDefaultState());
                        for (int z = 0; kind == Mine.BRANCH && z <= BRANCH; z++) for (int up = 0; up <= 1; up++) world.setBlockState(foot.add(0, up, z), Blocks.AIR.getDefaultState());
                    }
                    NativeFoodStockGameTests.set(f.player(), wake);
                    f.player().getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(++waited[0] > 80 && f.player().isOnGround(), "Past its first ticks, in place"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    int now = ++ticks[0];
                    var player = f.player();
                    double off = Math.sqrt(player.getBlockPos().getSquaredDistance(kit));
                    if (verdict[0] == null && off > AT && now < WITHIN && still[0] < NO_NEARER && !neverBegan[0]) {
                        // A walk has ended only if it was seen running and is running no more: what is asked for takes some ticks to begin, and an ask refused meanwhile is no walk.
                        if (!f.runtime.runningSkillForTest(f.id).isEmpty()) {
                            if (!begun[0]) walks[0]++;
                            begun[0] = true;
                            askedAt[0] = -1;
                        } else {
                            if (begun[0]) {
                                still[0] = off < best[0] - 1 ? 0 : still[0] + 1;
                                if (trail.length() < 600) trail.append(String.format(Locale.ROOT, " @%d %s %.0f off;", now, player.getBlockPos().subtract(kit).toShortString(), off));
                                begun[0] = false;
                            }
                            best[0] = Math.min(best[0], off);
                            if (askedAt[0] < 0) askedAt[0] = now;
                            neverBegan[0] = now - askedAt[0] > BEGINS;
                            if (still[0] < NO_NEARER) f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(kit.getX()), "y", String.valueOf(kit.getY()),
                                    "z", String.valueOf(kit.getZ()), "range", "1.5", "partial", "true"));
                        }
                        throw new GameTestException("Watching: " + now);
                    }
                    if (verdict[0] == null) {
                        boolean there = off <= AT;
                        String told = String.format(Locale.ROOT, "%d ticks, %d walks, %.0f off at the end, from %.0f; where each ended, from the place:%s", now, walks[0], off, Math.sqrt(wake.getSquaredDistance(kit)), trail);
                        KindredMod.LOGGER.info("KIT FAR {} {}: {}", kind, there ? "held" : neverBegan[0] ? "FAILED: its walk never began in " + BEGINS + " ticks" : "FAILED: it did not get there", told);
                        verdict[0] = there ? "" : GameTestMessages.cap((neverBegan[0] ? "Its walk never began in " + BEGINS + " ticks: " : "It did not get there: ") + told);
                    }
                    if (!verdict[0].isEmpty()) FixtureGround.failNow(context, verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
