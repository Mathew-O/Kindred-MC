package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player on a Nether fortress searches the length of it for blazes, and stays by the spawner it
 * finds there, however far that is from the first brick of the fortress it saw (F-25c6n6), round a corner too (F-25c6n8).
 *
 * Technical, STAGED: e40c10 303 Kindred stood on a fortress for 65 s and was sent back to its first brick (76, 72, -112)
 * each of the eight times it came 24 blocks from it, at x 51 and 52 and at z -130; it never fought a blaze. Here the
 * player crosses into the Nether on its own End goal, stocked for it, and comes out on netherrack in a sealed stand built
 * before it sets out (as {@link NativeFortressWalkGameTests} builds its own). East of it a fortress bridge of nether
 * bricks begins at x {@value #WEST}: a deck five wide with a parapet one high, longer than 24, a spawner on it some 38
 * from its first brick. The spawner is empty (it brings no mob), so the case is about the search and nothing else; day,
 * no mobs. Three cases: Straight, the spawner down the one deck; Bend, the deck turning south at its end behind a wall,
 * the spawner on the second arm and out of sight from the first; Under, Bend's bridge with the player set on the ground
 * beside it, two below the deck, as most who come to a fortress will be (F-25c6n8, the lead's word).
 *
 * Criteria, fixed before any counted run: within {@value #REACH} ticks of being set on the stand it stands within
 * {@value #NEAR} of the spawner, and of the {@value #HOLD} ticks after it first does, it is within {@value #NEAR} of the
 * spawner for at least {@value #HELD}. In Under, only at the deck's height or over it: the ground beside the spawner is not by it.
 * And no brick picked whose top it cannot have seen, by {@link NativeBlazeSeekSeenGameTests#judge} (added after the counted
 * runs, at the lead's word).
 * A run whose plan never reaches "Blaze rods", or that dies, fails as not tested.
 */
public final class NativeFortressLeashGameTests implements FabricGameTest {
    /** The bridge's first brick, east of the stand. */
    static final int WEST = 3;
    /** How long it has to come to the spawner, how near counts, how long it is then watched, and how much of that is by it. */
    static final int REACH = 1200, NEAR = 8, HOLD = 300, HELD = 250;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fortressLeashStraight", tickLimit = 4400)
    public void theSpawnerDownALongBridgeIsFoundAndHeld(TestContext context) { run(context, "Longbridge", false, null); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fortressLeashBend", tickLimit = 4400)
    public void theSpawnerRoundTheBridgesBendIsFoundAndHeld(TestContext context) { run(context, "Bentbridge", true, null); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fortressLeashUnder", tickLimit = 4400)
    public void fromTheGroundBesideTheBridgeItGetsUpAndFindsTheSpawner(TestContext context) { run(context, "Underbridge", true, new BlockPos(12, -2, 6)); }

    /** The spawner, from the stand. */
    static BlockPos spawner(boolean bend) { return bend ? new BlockPos(32, 0, 22) : new BlockPos(41, 0, 0); }

    /** {@code low}: where it is set, from the stand, off the stand and below the deck; null for the stand itself. */
    private static void run(TestContext context, String name, boolean bend, BlockPos low) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] p = new BlockPos[1];
        int[] ticks = {0}, arrived = {-1}, by = {0}, turnedBack = {0};
        double[] farthest = {0};
        boolean[] rods = {false}, died = {false}, said = {false};
        String[] last = {""}, breach = {null};
        int[] picks = {0};
        StrongholdLeg.BrickPick[] judged = {null};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    BlockPos built = p[0];
                    FixtureGround.keep(context, nether, built.add(MIN_X, MIN_Y, MIN_Z), built.add(maxX(bend), MAX_Y, maxZ(bend)));
                    stand(nether, built, bend, true);
                    NativeFortressWalkGameTests.portal(context, nether, built);
                    FixtureGround.whenDone(context, () -> stand(nether, built, bend, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    var nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the stand: at " + player.getBlockPos() + ", the stand at " + p[0]);
                    stand(nether, p[0], bend, true);
                    nether.getEntitiesByClass(MobEntity.class, new Box(p[0]).expand(60, 16, 60), e -> true).forEach(MobEntity::discard);
                    BlockPos set = low == null ? p[0] : p[0].add(low);
                    player.refreshPositionAndAngles(set.getX() + 0.5, set.getY(), set.getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    BlockPos spawner = p[0].add(spawner(bend)), first = p[0].add(WEST, -1, 0);
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || arrived[0] >= 0 && ticks[0] > arrived[0] + HOLD) return;
                        ticks[0]++;
                        if (!pl.isAlive()) died[0] = true;
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        if (progress.contains("Blaze rods")) rods[0] = true;
                        // Each brick picked judged as it is given out, by the fixture's own sight line from the eyes at the pick.
                        var pick = f.runtime.campaignForTest(f.id).stronghold().brickPickForTest();
                        if (pick != null && pick != judged[0] && progress.contains(pick.label())) {
                            judged[0] = pick;
                            picks[0]++;
                            String why = NativeBlazeSeekSeenGameTests.judge(pl.getServerWorld(), pick);
                            if (why != null && breach[0] == null) breach[0] = pick.label() + ", " + ticks[0] + " ticks in: " + why;
                        }
                        if (!progress.equals(last[0])) {
                            last[0] = progress;
                            if (progress.contains(" to the fortress") && farthest[0] > 24) turnedBack[0]++;
                            steps.append(ticks[0]).append(" @").append(pl.getBlockPos().subtract(p[0]).toShortString()).append(": ").append(progress).append("; ");
                        }
                        farthest[0] = Math.max(farthest[0], Math.sqrt(first.getSquaredDistance(pl.getBlockPos())));
                        boolean near = pl.getBlockPos().isWithinDistance(spawner, NEAR) && (low == null || pl.getY() >= p[0].getY());
                        if (arrived[0] < 0 && near) arrived[0] = ticks[0];
                        else if (arrived[0] >= 0 && near) by[0]++;
                    });
                })
                .createAndAdd(() -> {
                    context.assertTrue(arrived[0] >= 0 ? ticks[0] > arrived[0] + HOLD : ticks[0] >= REACH, "Watched " + ticks[0] + " ticks");
                    String told = String.format(java.util.Locale.ROOT, "by the spawner at %d, then %d of %d ticks by it; farthest %.1f from its first brick; sent back to it %d time(s)",
                            arrived[0], by[0], HOLD, farthest[0], turnedBack[0]);
                    // Once: the timed runner asks a failed step again every tick.
                    if (!said[0]) {
                        said[0] = true;
                        KindredMod.LOGGER.info("Fortress leash ({}): {}", name, told);
                        KindredMod.LOGGER.info("Fortress leash ({}) picks: {} judged, {}", name, picks[0], breach[0] == null ? "each seen" : "a breach: " + breach[0]);
                        KindredMod.LOGGER.info("Fortress leash ({}) steps: {}", name, steps);
                    }
                    context.assertTrue(rods[0] && !died[0], GameTestMessages.cap(name + " not tested: Blaze rods " + rods[0] + ", died " + died[0] + "; " + steps));
                    context.assertTrue(breach[0] == null, GameTestMessages.cap(name + " asked for a brick's top it cannot have seen: " + breach[0]));
                    context.assertTrue(arrived[0] >= 0 && arrived[0] <= REACH && by[0] >= HELD, GameTestMessages.cap(name + " " + told + ": " + steps));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static final int MIN_X = -9, MIN_Y = -4, MIN_Z = -11, MAX_Y = 9;
    private static int maxX(boolean bend) { return bend ? 42 : 59; }
    private static int maxZ(boolean bend) { return bend ? 41 : 11; }

    /**
     * The stand round {@code p}, the player's feet (STAGED, in the Nether), sealed in bedrock: netherrack ground at the
     * feet's floor west of the bridge (x -6..{@value #WEST} less one, z -6..6), ground two lower elsewhere, air above. The
     * bridge's deck at the floor's level from x {@value #WEST}, z -2..2, its parapet one high at z -3 and 3: to x 57
     * straight; or, bent, to x 34, then south along x 30..34 to z 39, a wall to the roof along the inside of the bend
     * (x 29, z 3..39). The spawner on the deck. With {@code build} false the chunks are let go.
     */
    private static void stand(ServerWorld world, BlockPos p, boolean bend, boolean build) {
        int maxX = maxX(bend), maxZ = maxZ(bend);
        for (int cx = (p.getX() + MIN_X) >> 4; cx <= (p.getX() + maxX) >> 4; cx++)
            for (int cz = (p.getZ() + MIN_Z) >> 4; cz <= (p.getZ() + maxZ) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        BlockPos spawner = spawner(bend);
        for (BlockPos at : BlockPos.iterate(p.add(MIN_X, MIN_Y, MIN_Z), p.add(maxX, MAX_Y, maxZ))) {
            int x = at.getX() - p.getX(), y = at.getY() - p.getY(), z = at.getZ() - p.getZ();
            BlockState state = Blocks.AIR.getDefaultState();
            if (x == MIN_X || x == maxX || z == MIN_Z || z == maxZ || y == MIN_Y || y == MAX_Y) state = Blocks.BEDROCK.getDefaultState();
            else if (y <= -3) state = Blocks.NETHERRACK.getDefaultState();
            else if (y <= -1 && x >= -6 && x < WEST && Math.abs(z) <= 6) state = Blocks.NETHERRACK.getDefaultState();
            else if (new BlockPos(x, y, z).equals(spawner)) state = Blocks.SPAWNER.getDefaultState();
            else if (bend && x == 29 && z >= 3) state = Blocks.NETHER_BRICKS.getDefaultState();
            else if (y == -1 && deck(x, z, bend)) state = Blocks.NETHER_BRICKS.getDefaultState();
            else if (y >= -1 && y <= 0 && x >= WEST && !deck(x, z, bend) && beside(x, z, bend)) state = Blocks.NETHER_BRICKS.getDefaultState();
            world.setBlockState(at, state);
        }
    }

    private static boolean deck(int x, int z, boolean bend) {
        if (!bend) return x >= WEST && x <= 57 && Math.abs(z) <= 2;
        return x >= WEST && x <= 34 && Math.abs(z) <= 2 || x >= 30 && x <= 34 && z >= 3 && z <= 39;
    }

    private static boolean beside(int x, int z, boolean bend) {
        return deck(x, z - 1, bend) || deck(x, z + 1, bend) || deck(x - 1, z, bend) || deck(x + 1, z, bend);
    }
}
