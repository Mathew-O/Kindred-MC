package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a GameTest: in a real test world, a player told to walk to the far end of a long, straight, empty
 * hallway gets there. Nothing is in its way, so the walk is never "blocked".
 *
 * Technical: a walk's progress check (NativeGoToSkill) counts the ticks since the body last came nearer its next
 * waypoint than it had ever been to any waypoint of the route. Along a straight way each waypoint is passed at
 * the same distance, so a body walking steadily never beats its best, and the check counted it stuck about every
 * 41 ticks (some 12 blocks). Each such count used one of the walk's four replans, and the fifth ended the walk
 * BLOCKED some 60 blocks along an open way. This is NativeToldLavaGameTests' corner walk's BLOCKED partway along its
 * open passage (F-22c131).
 */
public final class NativeLongWalkGameTests implements FabricGameTest {
    /**
     * The hallway's length, within the 96 a whole route is searched over: at a walk (some 10 blocks to a miscounted 41-tick spell)
     * many times the five such spells that ended a walk BLOCKED. Its food is kept under the run's, as a hungry player's.
     */
    private static final int HALL = 95;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "longWalk", tickLimit = 1400)
    public void aLongStraightOpenHallwayIsWalkedToItsEndNotBlocked(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        BlockPos[] origin = new BlockPos[1];
        int[] logged = {0};
        // 95 blocks at a walk is some 450 ticks; the limit leaves room for the walk's own start.
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Strider"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(20).toImmutable();
                    var stone = Blocks.STONE.getDefaultState();
                    // A hallway of stone along +X from o, three wide and four high, its far end closed; put back as the
                    // test ends, passed or failed (F-22c75b). Its chunks kept loaded while the test runs.
                    FixtureGround.keep(context, o.add(-2, -1, -3), o.add(HALL + 2, 5, 3));
                    for (int x = (o.getX() - 2) >> 4; x <= (o.getX() + HALL + 2) >> 4; x++) for (int z = (o.getZ() - 3) >> 4; z <= (o.getZ() + 3) >> 4; z++) {
                        world.setChunkForced(x, z, true);
                    }
                    for (int x = -2; x <= HALL + 2; x++) for (int z = -3; z <= 3; z++) for (int y = -1; y <= 5; y++) {
                        boolean shell = Math.abs(z) <= 2 && (y == -1 || y == 4 || Math.abs(z) == 2 || x == -2 || x == HALL + 2);
                        world.setBlockState(o.add(x, y, z), shell ? stone : Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    // Too hungry to run (NativeGoToSkill runs on 7 and over), not so hungry it is hurt: it walks.
                    player.getHungerManager().setFoodLevel(6);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "In the hallway"))
                .createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.nativeGoto(f.source, f.id, origin[0].add(HALL, 0, 0), 0.8) == 1, "Route requested");
                })
                // The walk under way, then over: a few ticks for it to start before its end is waited for.
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeActivityStatus(Actor.console(), f.id).work().contains("native_goto"), "Walking"))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("IDLE"), "The walk ended"))
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    var player = f.player();
                    String where = String.format(java.util.Locale.ROOT, "%.1f of %d blocks along", player.getX() - origin[0].getX() - 0.5, HALL);
                    if (logged[0]++ == 0) KindredMod.LOGGER.info("Long walk: {}, {}", where, activity.work());
                    context.assertTrue(activity.work().startsWith("Completed native_goto"), "Walked to the end, not blocked: " + activity.work() + ", " + where);
                    context.assertTrue(player.getBlockPos().getSquaredDistance(origin[0].add(HALL, 0, 0)) <= 4, "At the far end: " + where);
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    for (int x = (origin[0].getX() - 2) >> 4; x <= (origin[0].getX() + HALL + 2) >> 4; x++)
                        for (int z = (origin[0].getZ() - 3) >> 4; z <= (origin[0].getZ() + 3) >> 4; z++) world.setChunkForced(x, z, false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
