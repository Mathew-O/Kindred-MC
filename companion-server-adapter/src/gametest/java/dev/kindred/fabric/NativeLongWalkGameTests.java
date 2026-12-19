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
 *
 * The control: the same walk, its body held where it stands ten blocks in (the fixture puts it back each tick, as a body
 * jammed against what its route does not show would be). It never reaches another waypoint, so the check still counts it
 * stuck every 41 ticks, and its fifth count ends the walk BLOCKED: the same before the fix and after. A wall put down in
 * the hallway would not do for this control: the walk's look ahead sees a wall and plans round or gives up before the
 * stuck check is reached.
 */
public final class NativeLongWalkGameTests implements FabricGameTest {
    /**
     * The hallway's length, within the 96 a whole route is searched over: at a walk (some 10 blocks to a miscounted 41-tick spell)
     * many times the five such spells that ended a walk BLOCKED. Its food is kept under the run's, as a hungry player's.
     */
    private static final int HALL = 95;

    /** Where the control holds its body: this many blocks along the hallway. */
    private static final int HELD_AT = 10;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "longWalk", tickLimit = 1400)
    public void aLongStraightOpenHallwayIsWalkedToItsEndNotBlocked(TestContext context) {
        walk(context, "Strider", false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "longWalkHeld", tickLimit = 1400)
    public void aWalkHeldWhereItStandsIsStillCountedStuckAndEndsBlocked(TestContext context) {
        walk(context, "Holder", true);
    }

    /** The hallway walked; {@code held}, its body held where it stands {@link #HELD_AT} blocks in. */
    private static void walk(TestContext context, String name, boolean held) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        BlockPos[] origin = new BlockPos[1];
        int[] logged = {0}, heldFor = {-1};
        Vec3d[] holdAt = {null};
        // 95 blocks at a walk is some 450 ticks; the limit leaves room for the walk's own start.
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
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
                    // Let go as the test ends, passed or failed: a walk ended BLOCKED fails it before its last step.
                    FixtureGround.whenDone(context, () -> {
                        for (int x = (o.getX() - 2) >> 4; x <= (o.getX() + HALL + 2) >> 4; x++)
                            for (int z = (o.getZ() - 3) >> 4; z <= (o.getZ() + 3) >> 4; z++) world.setChunkForced(x, z, false);
                    });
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
                .createAndAdd(() -> {
                    var player = f.player();
                    // The control: from ten blocks in, put back where it was held each tick, its way still open ahead.
                    if (held && holdAt[0] == null && player.getX() - origin[0].getX() >= HELD_AT) holdAt[0] = player.getPos();
                    if (holdAt[0] != null) {
                        heldFor[0]++;
                        player.requestTeleport(holdAt[0].x, holdAt[0].y, holdAt[0].z);
                        player.setVelocity(Vec3d.ZERO);
                    }
                    context.assertTrue(f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("IDLE"), "The walk ended");
                })
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    var player = f.player();
                    String where = String.format(java.util.Locale.ROOT, "%.1f of %d blocks along", player.getX() - origin[0].getX() - 0.5, HALL);
                    if (logged[0]++ == 0) KindredMod.LOGGER.info("Long walk{}: {}, {}", held ? " (held after " + heldFor[0] + " ticks)" : "", where, activity.work());
                    if (held) {
                        context.assertTrue(holdAt[0] != null, "Held ten blocks in: " + where);
                        context.assertTrue(activity.work().startsWith("Blocked: Route to") && activity.work().contains("is blocked"),
                                "A held walk still ends BLOCKED by its stuck check: " + activity.work() + ", " + where);
                        // Its five counts of 41 ticks: the first may have begun before it was held (before the fix the count
                        // ran on through the waypoints it walked), the other four all while held. Well inside 400 in all.
                        context.assertTrue(heldFor[0] >= 4 * 41 && heldFor[0] <= 400, "Ended after its stuck counts, held " + heldFor[0] + " ticks");
                        return;
                    }
                    context.assertTrue(activity.work().startsWith("Completed native_goto"), "Walked to the end, not blocked: " + activity.work() + ", " + where);
                    context.assertTrue(player.getBlockPos().getSquaredDistance(origin[0].add(HALL, 0, 0)) <= 4, "At the far end: " + where);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
