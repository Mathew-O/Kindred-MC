package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: an AI player walking and jumping by lava keeps out of it, does not slow down where there is none, and where
 * the only jump cannot be made safely, goes another way or gives the walk up.
 *
 * Technical: F-25c6n9. In e40c12r (main 6927f5d8) seven of the 39 crossings to the Nether ended within five minutes with the
 * player's own walk going into lava. Four of them at two spots, whose ground is cut here from the worlds that batch left:
 * <ul>
 * <li>Lavafall, seed 303, Sol and Echo at 97, 68, -81 (x 86 to 114, y 60 to 78, z -114 to -68): west along z -80, then north
 * by a jump over two blocks of ground with lava on both sides, which the route will not walk.</li>
 * <li>Lavarim, seed 606, Echo twice at 47, 89, 39 (x 36 to 60, y 82 to 98, z 26 to 66): over a hole one wide to a block one
 * wide, lava past it.</li>
 * </ul>
 * Not as recorded: overworld, day, no mobs, full health and food, the walk alone by its recorded target with no plan running;
 * blocks players had put there taken out; lava on the lowest layer kept, for the sea below; a shell of bedrock.
 *
 * STAGED besides, on a pool of lava: Detour, the short way by a jump over a dry hole two long, which needs a sprint, onto a block
 * of packed ice with lava straight on, where the way turns: its slide there is not one the walk reckons; a long way round by land. Nojump, the same with no way round. (A jump over
 * lava itself the route refuses already.) And the pace guards, a way three wide with two bends and a dry hole one long:
 * Lavalane over lava, Plainlane over a drop of three with none.
 *
 * And Interrupted: Lavafall's walk cut off as a fight cuts one off, once by its take-off, and asked again. Its end counts only once the walk asked for again has begun: until it is
 * admitted the record told is still the one cut off (F-22c272).
 *
 * The lead's two, from reading the code: Standing, at rest 0.2 behind the middle of the block it jumps from, a dry hole one long and
 * a block one wide with lava past it; Lowroof, the same from the middle, with a ceiling three above the floor.
 *
 * And Beside, from the change's own first counted run (Lavarim, into the lava): the same from the middle, turned 12 degrees off the jump
 * as that body was, with a block one high beside its landing on that side.
 *
 * Criteria, fixed before any counted run, over {@value #WATCH} ticks from the walk's start; none may touch lava:
 * <ul>
 * <li>Lavafall: through the gap (z -84 or beyond). Lavarim: the walk ends of itself. Each kept if main fails at least 7 of 10;
 * the change at least 19 of 20.</li>
 * <li>Interrupted: as Lavafall; the change at least 19 of 20 (its main fails as Lavafall's does).</li>
 * <li>Standing, Lowroof, Beside: at the far side (a fall into the hole ends there). The change at least 19 of 20; main's count reported.</li>
 * <li>Detour: at the far side. Nojump: the walk ends of itself, there or given up. The change at least 19 of 20 on each; main's
 * count reported.</li>
 * <li>Lavalane, Plainlane: at the far end; main at least 9 of 10, the change at least 19 of 20, and no run of the change longer
 * than main's slowest and a tenth.</li>
 * </ul>
 *
 * F-25c6n35: Drycorner, a guard. Seed 202, Kindred at -28, 55, 8 in the Nether (e40c12, the kept moment 265419), 18 by 13 by 18 of its ground with its lava taken out: off a step down it cuts a corner and touches the wall.
 * With the lavafall there, two blocks past its next step, it no longer hops; without it, it does as before. As it stood and with its food of 8. Not as recorded: overworld, day, no mobs, full health; the walk by itself to
 * a cell further along the recorded way. Criterion, fixed before any counted run: at that cell, and if it touched the wall on the ground, having hopped; whether it touched it is told, as in some runs the walk doesn't, on
 * either side. Main at least 9 of 10, the change 40 of 40.
 * (The same corner with its lava, laid here, took main into it in 6 of 10, each time it touched the wall. The bar for the suite was 7, so it isn't kept.)
 */
public final class NativeLavaSideWalkGameTests implements FabricGameTest {
    static final int WATCH = 600;

    private static BlockPos at303(int x, int y, int z) { return new BlockPos(x - 85, y - 58, z + 115); }

    private static BlockPos at606(int x, int y, int z) { return new BlockPos(x - 35, y - 80, z - 25); }

    /** What a walk came to: where it was at its best, whether it had ended, and touched lava. */

    record Walked(Vec3d at, double leastZ, boolean ended, boolean lava, int ticks, int rises, int brushed) { }

    @GameTest(templateName = "kindred_gametest:lavafall-303", batchId = "lavaSideFall", tickLimit = WATCH + 900)
    public void turningIntoAGapBesideALavafallItGoesThrough(TestContext context) {
        double gap = context.getAbsolutePos(at303(97, 68, -84)).getZ() + 1;
        run(context, "Lavafall", at303(101, 68, -78), at303(92, 71, -112), "2", true, walked -> walked.leastZ < gap);
    }

    @GameTest(templateName = "kindred_gametest:lavafall-303", batchId = "lavaSideInterrupted", tickLimit = WATCH + 900)
    public void cutOffAsItLinesUpAndAskedAgainItGoesThrough(TestContext context) {
        double gap = context.getAbsolutePos(at303(97, 68, -84)).getZ() + 1;
        run(context, "Interrupted", at303(101, 68, -78), at303(92, 71, -112), "2", true, walked -> walked.leastZ < gap);
    }

    @GameTest(templateName = "kindred_gametest:lavarim-606", batchId = "lavaSideRim", tickLimit = WATCH + 900)
    public void overAHoleOntoABlockWithLavaPastItItKeepsItsFooting(TestContext context) {
        run(context, "Lavarim", at606(44, 89, 38), at606(44, 89, 62), "2", true, Walked::ended);
    }

    private static BlockPos at202(int x, int y, int z) { return new BlockPos(x - 10, y - 3, z - 3); }

    @GameTest(templateName = "kindred_gametest:drycorner-202", batchId = "lavaSideDry", tickLimit = WATCH + 900)
    public void brushingTheSameCornerWithNoLavaItHopsAsBefore(TestContext context) {
        BlockPos to = at202(23, 7, 9);
        run(context, "Drycorner", at202(16, 8, 16), to, "0.6", false, walked -> Vec3d.ofBottomCenter(context.getAbsolutePos(to)).distanceTo(walked.at) < 1.0 && (walked.rises > 0 || walked.brushed == 0));
    }

    /** The pool's corner in the wide plot; the ways lie on its surface, {@link #Y}. */
    static final int X = 30, Z = 30, Y = 4;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaSideDetour", tickLimit = WATCH + 900)
    public void aJumpItCannotMakeSafelyItGoesRoundByLand(TestContext context) {
        pool(context, true, (x, z) -> x >= 0 && x <= 1 && z >= 6 && z <= 16 || x >= 0 && x <= 6 && z >= 15 && z <= 16 || x >= 4 && x <= 6 && z >= 10 && z <= 16 ? WAY : corner(x, z));
        BlockPos to = new BlockPos(X + 5, Y + 1, Z + 12);
        run(context, "Detour", new BlockPos(X + 1, Y + 1, Z + 7), to, "0.6", false, walked -> Vec3d.ofBottomCenter(context.getAbsolutePos(to)).distanceTo(walked.at) < 1.5);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaSideNojump", tickLimit = WATCH + 900)
    public void withNoOtherWayItGivesTheWalkUp(TestContext context) {
        pool(context, true, NativeLavaSideWalkGameTests::corner);
        run(context, "Nojump", new BlockPos(X + 1, Y + 1, Z + 7), new BlockPos(X + 5, Y + 1, Z + 12), "0.6", false, Walked::ended);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaSideLane", tickLimit = WATCH + 900)
    public void alongAWideWayOverLavaItKeepsItsPace(TestContext context) { lane(context, "Lavalane", true); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaSidePlain", tickLimit = WATCH + 900)
    public void whereThereIsNoLavaItKeepsItsPace(TestContext context) { lane(context, "Plainlane", false); }

    private static void lane(TestContext context, String name, boolean lava) {
        pool(context, lava, (x, z) -> x == 20 ? z >= 12 && z <= 14 ? HOLE : z == 11 || z == 15 ? WALL : 0 : z >= 0 && z <= 2 && x >= 0 && x <= 14 || x >= 12 && x <= 14 && z >= 0 && z <= 14 || z >= 12 && z <= 14 && x >= 12 && x <= 26 ? WAY : 0);
        BlockPos to = new BlockPos(X + 25, Y + 1, Z + 13);
        run(context, name, new BlockPos(X + 1, Y + 1, Z + 1), to, "0.6", false, walked -> Vec3d.ofBottomCenter(context.getAbsolutePos(to)).distanceTo(walked.at) < 1.5);
    }

    /** What stands at a place in the pool: lava (or a dry drop), the way, a dry hole three deep to jump, a wall three high by one, packed ice in the way. */
    static final int WAY = 1, HOLE = 2, WALL = 3, ICE = 4;

    /**
     * A pad, a dry hole two long east of it, a block of packed ice with lava straight on past it, and from that block a way one wide
     * south to another pad: the jump needs a sprint, and the block is where it must turn.
     */
    private static int corner(int x, int z) {
        if (x == 5 && z == 7) return ICE;
        if (x >= 0 && x <= 2 && z >= 6 && z <= 8 || x == 5 && z >= 8 && z <= 9 || x >= 4 && x <= 6 && z >= 10 && z <= 12) return WAY;
        return x == 3 || x == 4 ? z == 7 ? HOLE : z == 6 || z == 8 ? WALL : 0 : 0;
    }

    /** The same with a hole one long, and stone for the block: a jump a run makes. */
    private static int near(int x, int z) {
        if (x >= 0 && x <= 2 && z >= 6 && z <= 8 || x == 4 && z >= 7 && z <= 9 || x >= 3 && x <= 5 && z >= 10 && z <= 12) return WAY;
        return x == 3 ? z == 7 ? HOLE : z == 6 || z == 8 ? WALL : 0 : 0;
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaSideStanding", tickLimit = WATCH + 900)
    public void fromAStandstillBehindTheMiddleOfItsBlockItLandsItsJump(TestContext context) { near(context, "Standing", false); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaSideLowroof", tickLimit = WATCH + 900)
    public void underACeilingThreeUpItLandsItsJump(TestContext context) { near(context, "Lowroof", true); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaSideBeside", tickLimit = WATCH + 900)
    public void pastABlockBesideItsLandingItComesDownOnItsLanding(TestContext context) { near(context, "Beside", false); }

    private static void near(TestContext context, String name, boolean roof) {
        pool(context, true, NativeLavaSideWalkGameTests::near);
        if (roof) for (int x = 0; x <= 5; x++) for (int z = 6; z <= 9; z++) context.setBlockState(X + x, Y + 4, Z + z, Blocks.STONE);
        if (name.equals("Beside")) for (int y = Y; y <= Y + 1; y++) context.setBlockState(X + 4, y, Z + 6, Blocks.STONE);
        BlockPos to = new BlockPos(X + 4, Y + 1, Z + 11);
        run(context, name, new BlockPos(X + 2, Y + 1, Z + 7), to, "0.6", false, walked -> Vec3d.ofBottomCenter(context.getAbsolutePos(to)).distanceTo(walked.at) < 1.5);
    }

    interface Way { int at(int x, int z); }

    /** A pool walled round, 32 by 20, of lava or three deep and dry, and {@code way} in it, level with its surface. */
    static void pool(TestContext context, boolean lava, Way way) {
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(X - 3, 0, Z - 3)), context.getAbsolutePos(new BlockPos(X + 30, Y + 5, Z + 18)));
        for (int x = -3; x <= 30; x++) for (int z = -3; z <= 18; z++) for (int y = 0; y <= Y + 5; y++) {
            boolean wall = x == -3 || x == 30 || z == -3 || z == 18;
            int here = wall ? 0 : way.at(x, z);
            var state = y == 0 || wall ? Blocks.BEDROCK : here == WALL && y <= Y + 3 ? Blocks.STONE : y > Y ? Blocks.AIR : here == WAY ? Blocks.STONE : here == ICE ? Blocks.PACKED_ICE
                    : here == HOLE || !lava ? Blocks.AIR : y == Y ? Blocks.LAVA : Blocks.STONE;
            context.getWorld().setBlockState(context.getAbsolutePos(new BlockPos(X + x, y, Z + z)), state.getDefaultState());
        }
    }

    interface Done { boolean of(Walked walked); }

    static void run(TestContext context, String name, BlockPos start, BlockPos goal, String range, boolean partial, Done pass) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos from = context.getAbsolutePos(start), to = context.getAbsolutePos(goal);
        Walked[] walked = {null};
        int[] tick = {0}, waiting = {0}, rises = {0}, brushed = {0};
        double[] was = {Double.NaN};
        double[] least = {Double.MAX_VALUE};
        boolean[] logged = {false}, cut = {!name.equals("Interrupted")}, begun = {cut[0]};
        String[] cutOff = {""};
        // Where it takes off from on 303, a block round its middle: cut off there, still or slowing, once.
        Vec3d takeOff = Vec3d.ofBottomCenter(context.getAbsolutePos(at303(97, 68, -80)));
        Map<String, String> walk = Map.of("x", String.valueOf(to.getX()), "y", String.valueOf(to.getY()), "z", String.valueOf(to.getZ()), "range", range, "partial", String.valueOf(partial));
        StringBuilder trail = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    // Standing: at rest 0.2 behind the middle of the block it is to jump from, facing the jump.
                    boolean near = name.equals("Standing") || name.equals("Lowroof"), beside = name.equals("Beside"), home = name.equals("Drycorner");
                    player.refreshPositionAndAngles(from.getX() + (name.equals("Standing") ? 0.3 : home ? 0.97 : 0.5), from.getY(), from.getZ() + (home ? 0.47 : 0.5), home ? 174 : near ? -90 : beside ? -102 : 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(home ? 8 : 20);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", walk))
                .createAndAdd(() -> {
                    var player = f.player();
                    if (!cut[0] && player.isOnGround() && player.getPos().distanceTo(takeOff) < 0.4) {
                        cutOff[0] = f.runtime.nativeTaskForTest(f.id)[0];
                        cut[0] = f.runtime.interruptForFixtures(f.id, "A hostile mob is attacking; fight back first");
                        tick[0] = 0;
                        context.waitAndRun(20, () -> f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", walk));
                        waiting[0] = 26;
                    }
                    if (!begun[0] && cut[0]) {
                        String record = f.runtime.nativeTaskForTest(f.id)[0];
                        begun[0] = !record.isEmpty() && !record.equals(cutOff[0]);
                    }
                    if (waiting[0] > 0) waiting[0]--;
                    else if (walked[0] == null) {
                        tick[0]++;
                        boolean lava = player.isInLava() || !player.isAlive();
                        least[0] = Math.min(least[0], player.getZ());
                        if (player.getY() - was[0] > 0.3) rises[0]++;
                        was[0] = player.getY();
                        if (player.isOnGround() && player.horizontalCollision) brushed[0]++;
                        String state = f.runtime.nativeTaskForTest(f.id)[1];
                        boolean ended = tick[0] > 5 && begun[0] && player.isOnGround() && (state == null || Set.of("COMPLETED", "BLOCKED", "CANCELLED").contains(state));
                        if (trail.length() < 1500) trail.append(String.format(Locale.ROOT, "%.2f,%.2f,%.2f%s ", player.getX() - from.getX(), player.getY() - from.getY(), player.getZ() - from.getZ(), player.isSprinting() ? "s" : ""));
                        var now = new Walked(player.getPos(), least[0], ended, lava, tick[0], rises[0], brushed[0]);
                        if (lava || ended || tick[0] >= WATCH || pass.of(now)) walked[0] = now;
                    }
                    context.assertTrue(walked[0] != null, "Walking: " + tick[0]);
                })
                .createAndAdd(() -> {
                    boolean passed = !walked[0].lava && pass.of(walked[0]);
                    String said = String.format(Locale.ROOT, "passed %s, lava %s, ended %s, %d ticks, %d rises, %d at a wall, at %.2f, %.2f, %.2f from its start", passed, walked[0].lava, walked[0].ended, walked[0].ticks, walked[0].rises, walked[0].brushed,
                            walked[0].at.x - from.getX(), walked[0].at.y - from.getY(), walked[0].at.z - from.getZ());
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("Lava side ({}): {}", name, said);
                        KindredMod.LOGGER.info("Lava side ({}) trail: {}", name, trail);
                    }
                    context.assertTrue(passed, GameTestMessages.cap(name + ": " + said));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
