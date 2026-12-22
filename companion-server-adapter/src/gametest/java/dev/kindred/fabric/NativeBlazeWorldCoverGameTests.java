package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: in the Nether, an AI player badly hurt by a blaze, with nothing to eat and its way home in the blaze's
 * sight, gets behind a wall of the fortress, out of the blaze's sight, not behind the one block it put up itself.
 *
 * Technical: F-25c6i3c, from F-25c6i3a (#678). Hurt, unfed, with its portal in the blaze's sight, F-25c6i3a keeps
 * F-25c6i3's cover: one placed block between it and the blaze, a shadow one cell wide that a blaze moving round it sweeps.
 * The withdraw F-25c6i3a built and took out (its code at {@code 6634775d}) is to a cell the world hides from the blaze.
 *
 * STAGED: as {@link NativeBlazeWithdrawGameTests} (the crossing on its own End goal; the hall built before it set out,
 * where it comes out, sealed in bedrock, kept and put back; {@value #SETTLE} ticks in its portal as it comes out, then set
 * in the hall's middle at health {@value #HURT} and food {@value #FOOD} with nothing to eat; a blaze {@value #OFF} east
 * and three up, persistent, its AI on, set on the player with {@code setTarget}), with no passage: its own portal is
 * staged {@value #PORTAL_BACK} west of the hall's middle, in the open hall, in the blaze's sight. A wall of nether bricks
 * stands {@value #WALL_X} east of the middle, from {@value #WALL_NEAR} to {@value #WALL_FAR} south and from the floor
 * {@value #WALL_HIGH} high, so cells just west of it are hidden from the blaze by the world; the player sees them open.
 * Watches {@value #WATCH} ticks.
 *
 * WORLD COVER fails on a death; or, at the watch's end with the blaze alive in its world, on being in the blaze's sight (a
 * sight line from the blaze's eyes to the player's, read by the fixture only), or on that line being stopped by a block
 * that was not there when the hall was staged (a block it put up). It logs the first tick it was out of the blaze's sight
 * and the steps then, its waiting ticks, what stopped the line at the end, and how it ended. Its waiting is reported, not
 * judged: with its way home in the blaze's sight it is meant to stay (F-25c6i3b).
 */
public final class NativeBlazeWorldCoverGameTests implements FabricGameTest {
    static final int HURT = 5, FOOD = 16, OFF = 10, WATCH = 600;
    /** Ticks it is left in its portal as it comes out, before it is set in the hall. */
    static final int SETTLE = 10;
    /** The hall round the stand: this far west, east, north and south, and up to its roof. */
    private static final int WEST = 10, EAST = 16, SIDE = 9, ROOF = 9;
    /** Its own portal, this far west of the hall's middle, in the open hall. */
    static final int PORTAL_BACK = 6;
    /** The wall: this far east of the middle, from this far south to this far south, this high. */
    static final int WALL_X = 3, WALL_NEAR = 3, WALL_FAR = 5, WALL_HIGH = 4;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeWorldCover", tickLimit = 3400)
    public void badlyHurtWithNothingToEatAndItsWayHomeInSightItGetsBehindAWallOfTheFortress(TestContext context) {
        run(context, "Blazewall", false);
    }

    /**
     * In plain terms: hurt, unfed, out of the blaze's sight behind a wall of the fortress, the AI player stays hidden when the
     * blaze comes round the wall's end as blazes do; it is not caught in the open before it moves again.
     *
     * Technical: F-25c6i3f1, shape 1. CI's failures of the case above (runs 50874850291, 50988682629, 50991572163) were each
     * a one-instant check landing in a window after the blaze came round the wall and before the player stepped again (7 to
     * 26 ticks, median 20, in main's ×20 at 5395c9f0; 2.4% of watched ticks). The CI logs hold the player's cells only:
     * (0,0,4) then (1,0,4) from the hall's middle, the cell west of the wall's north end. STAGED as the case above, then the
     * move copied from main's recording at 5395c9f0 (×20, 11 re-views, 7 in one cluster, the player at those same cells):
     * {@value #MOVE_AFTER} ticks after it is first out of the blaze's sight (that cluster's median: 112, 137, 156, 186, 280,
     * 360, 410), the blaze set at ({@value #MOVE_X_TENTHS} tenths, floor height, {@value #MOVE_Z_TENTHS} tenths) from the
     * hall's middle (the cluster's median place: x 7.6 to 12.9, z -2.0 to -4.6), its AI off from then so it holds there.
     * MOVE fails on: a STAGING ERROR when it is never out of the blaze's sight before the watch ends, or dies before the
     * move; a death; or being in the blaze's line (the case above's own reading) {@value #MOVE_CHECK} ticks after the move.
     * {@value #MOVE_CHECK} is under the shortest recorded window (7 ticks): one seen and stepping again is still in line
     * then; one whose cover held against that place never was. Its precondition is out of the blaze's sight once before
     * the move: a STAGING ERROR (a death before its first withdraw, F-25c6i3f3's shape, 2 of 23 locally) is reported, not
     * counted and replaced, the same on main and the branch, more than 4 on the branch going to the lead. Its bar (main
     * failing at least 7 of 10) was missed, 6 of 10 at 3a38c27f, the split at (1,0,4) by where the body stood in the cell; so
     * it is parked as a bar and reported only, on main and the branch; not restaged (the lead's ruling). The counted proof is
     * the case above ×40, branch against main (F-25c6i3f1's evidence).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeWorldCoverMove", tickLimit = 3400)
    public void outOfTheBlazesSightBehindAWallItStaysHiddenWhenTheBlazeComesRoundTheWallsEnd(TestContext context) {
        run(context, "Blazeround", true);
    }

    /** The move (F-25c6i3f1): ticks after it is first out of sight, the blaze's place from the hall's middle in tenths, the check. */
    static final int MOVE_AFTER = 186, MOVE_X_TENTHS = 80, MOVE_Z_TENTHS = -26, MOVE_CHECK = 5;
    /** The exposure measure's check (F-25c6i3f1): MOVE's, on every real re-view. */
    static final int EXPOSURE_CHECK = MOVE_CHECK;

    private static void run(TestContext context, String name, boolean move) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        // p: where it comes out, its own portal (kept, in the open hall, in the blaze's sight); c: the hall's centre.
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, outAt = {-1}, arrived = {-1}, movedAt = {-1}, reviewAt = {-1};
        int[] reviews = {0}, stillInLine = {0};
        boolean[] wasInLine = {false};
        int[] waiting = {0};
        boolean[] died = {false};
        String[] verdict = {null}, progressAtOut = {null};
        // The hall's blocks as staged: a line stopped by any other was stopped by a block it put up.
        java.util.Set<Long> staged = new java.util.HashSet<>();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    c[0] = p[0].add(PORTAL_BACK, 0, 0);
                    FixtureGround.keep(context, nether, c[0].add(-WEST - 1, -4, -SIDE - 1), c[0].add(EAST + 1, ROOF + 1, SIDE + 1));
                    hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                            "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    arrived[0] = context.getTick();
                })
                // A moment in its portal as it comes out, as any crossing has, so it notes the portal it came out by before it
                // is set in the hall (moved on its first tick there, it noted the hall's middle as its portal).
                .createAndAdd(() -> {
                    if (context.getTick() - arrived[0] < SETTLE) throw new net.minecraft.test.GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + p[0]);
                    // The hall as staged, and its own portal lit again in it, where it came out (its way home).
                    hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    staged.clear();
                    for (BlockPos at : BlockPos.iterate(c[0].add(-WEST - 1, -4, -SIDE - 1), c[0].add(EAST + 1, ROOF + 1, SIDE + 1))) {
                        if (!nether.getBlockState(at).isAir()) staged.add(at.asLong());
                    }
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    {
                        var inventory = player.getInventory();
                        for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    }
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    var start = new net.minecraft.util.math.Vec3d(c[0].getX() + 0.5 + OFF, c[0].getY() + 3, c[0].getZ() + 0.5);
                    mob.refreshPositionAndAngles(start.x, start.y, start.z, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    if (!died[0] && (player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at ")))) died[0] = true;
                    var mob = blaze[0];
                    if (move) {
                        if (verdict[0] == null) {
                            boolean here = player.getServerWorld() == mob.getWorld();
                            if (outAt[0] < 0 && !died[0] && mob.isAlive() && (!here || !seen(mob, player))) outAt[0] = t;
                            if (movedAt[0] < 0 && outAt[0] >= 0 && !died[0] && t >= outAt[0] + MOVE_AFTER) {
                                mob.setAiDisabled(true);
                                mob.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                                mob.refreshPositionAndAngles(c[0].getX() + 0.5 + MOVE_X_TENTHS / 10.0, c[0].getY(), c[0].getZ() + 0.5 + MOVE_Z_TENTHS / 10.0, 90, 0);
                                movedAt[0] = t;
                            }
                            boolean due = died[0] || movedAt[0] >= 0 && t >= movedAt[0] + MOVE_CHECK || t >= WATCH;
                            if (!due) throw new net.minecraft.test.GameTestException("Watching: " + t);
                            boolean inSight = !died[0] && mob.isAlive() && here && seen(mob, player);
                            String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: died %s; health %.1f; first out of its sight at %d; moved at %d; "
                                            + "in the blaze's line %s at the check, %.1f off; at %s from the middle", name, t, died[0], player.getHealth(), outAt[0], movedAt[0],
                                    inSight, here ? Math.sqrt(player.squaredDistanceTo(mob)) : Double.NaN, player.getBlockPos().subtract(c[0]).toShortString());
                            String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                            KindredMod.LOGGER.info("Blaze-world-cover move fixture: {}; its steps: {}", counts, GameTestMessages.cap(steps));
                            String failure = outAt[0] < 0 ? "STAGING ERROR: never out of the blaze's sight" + (died[0] ? ", died" : "")
                                    : movedAt[0] < 0 ? (died[0] ? "STAGING ERROR: died before the move" : "STAGING ERROR: no move")
                                    : died[0] ? "Died"
                                    : inSight ? "In the blaze's line " + MOVE_CHECK + " ticks after it came round the wall's end" : "";
                            verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; " + steps);
                        }
                        context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                        if (mob.isAlive()) mob.discard();
                        f.runtime.stop();
                        return;
                    }
                    if (!died[0] && t < WATCH) {
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        if (waits(progress)) waiting[0]++;
                        if (outAt[0] < 0 && mob.isAlive() && (player.getServerWorld() != mob.getWorld() || !seen(mob, player))) {
                            outAt[0] = t;
                            progressAtOut[0] = progress;
                        } else if (outAt[0] >= 0 && mob.isAlive() && player.getServerWorld() == mob.getWorld()) {
                            // Exposure (F-25c6i3f1, measured only): each time the blaze sees it again after its first withdraw,
                            // whether it is still in the blaze's line EXPOSURE_CHECK ticks on (MOVE's check, on every real re-view).
                            boolean inLine = seen(mob, player);
                            if (inLine && !wasInLine[0]) { reviews[0]++; reviewAt[0] = t; }
                            if (reviewAt[0] >= 0 && t == reviewAt[0] + EXPOSURE_CHECK && inLine) stillInLine[0]++;
                            wasInLine[0] = inLine;
                        }
                        throw new net.minecraft.test.GameTestException("Watching: " + t);
                    }
                    if (verdict[0] == null) {
                        boolean here = player.getServerWorld() == mob.getWorld();
                        boolean inSight = !died[0] && mob.isAlive() && here && seen(mob, player);
                        double off = mob.isAlive() && here ? Math.sqrt(player.squaredDistanceTo(mob)) : Double.NaN;
                        BlockPos stop = !died[0] && mob.isAlive() && here && !inSight ? stoppedAt(mob, player) : null;
                        boolean ownBlock = stop != null && !staged.contains(stop.asLong());
                        String stopped = stop == null ? "nothing" : player.getServerWorld().getBlockState(stop).getBlock().getTranslationKey()
                                + (ownBlock ? ", a block it put up" : ", the hall's");
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: died %s; health %.1f; in the blaze's sight %s, %.1f off; the line stopped by %s; "
                                        + "waiting %d ticks; first out of its sight at %d (%s); in %s; the blaze %s", name, t, died[0], player.getHealth(), inSight, off, stopped, waiting[0], outAt[0],
                                progressAtOut[0], player.getServerWorld().getRegistryKey().getValue().getPath(), mob.isAlive() ? "alive" : "dead");
                        KindredMod.LOGGER.info("Blaze-world-cover fixture: {}; its steps: {}", counts, GameTestMessages.cap(steps));
                        KindredMod.LOGGER.info("Blaze-world-cover exposure (F-25c6i3f1): {}: re-seen {} times after its first withdraw, still in the blaze's line {} ticks on {} times",
                                name, reviews[0], EXPOSURE_CHECK, stillInLine[0]);
                        String failure = died[0] ? "Died"
                                : inSight ? "Still in the blaze's sight"
                                : ownBlock ? "Hidden from the blaze only by a block it put up" : "";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; " + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (mob.isAlive()) mob.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A wait of any kind, by its step: "Wait…", "Rest…" or "Keep behind…" (reported only). */
    private static boolean waits(String progress) {
        String step = progress.contains(" - ") ? progress.substring(progress.lastIndexOf(" - ") + 3) : progress.substring(progress.lastIndexOf(": ") + 2);
        return step.startsWith("Wait") || step.startsWith("Rest") || step.startsWith("Keep behind");
    }

    /** Whether a sight line from the blaze's eyes reaches the player's (the fixture's own reading; the player is never told). */
    private static boolean seen(BlazeEntity mob, ServerPlayerEntity player) {
        var hit = mob.getWorld().raycast(new RaycastContext(mob.getEyePos(), player.getEyePos(), RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, mob));
        return hit.getType() == HitResult.Type.MISS;
    }

    /** Where the line from the blaze's eyes to the player's is stopped (the fixture's own reading). */
    private static BlockPos stoppedAt(BlazeEntity mob, ServerPlayerEntity player) {
        var hit = mob.getWorld().raycast(new RaycastContext(mob.getEyePos(), player.getEyePos(), RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, mob));
        return hit.getType() == HitResult.Type.BLOCK ? ((net.minecraft.util.hit.BlockHitResult) hit).getBlockPos() : null;
    }

    /**
     * The hall round {@code p} (STAGED, in the Nether): nether bricks for its floor one below, air over it to its roof, from
     * {@value #WEST} west to {@value #EAST} east and {@value #SIDE} either side, with the wall ({@value #WALL_X} east, from
     * {@value #WALL_NEAR} to {@value #WALL_FAR} south, {@value #WALL_HIGH} high); all of it sealed in bedrock one round.
     * With {@code build} false the chunks are let go.
     */
    static void hall(ServerWorld world, BlockPos p, boolean build) {
        for (int cx = (p.getX() - WEST - 1) >> 4; cx <= (p.getX() + EAST + 1) >> 4; cx++)
            for (int cz = (p.getZ() - SIDE - 1) >> 4; cz <= (p.getZ() + SIDE + 1) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(p.add(-WEST - 1, -4, -SIDE - 1), p.add(EAST + 1, ROOF + 1, SIDE + 1))) {
            int dx = at.getX() - p.getX(), dy = at.getY() - p.getY(), dz = at.getZ() - p.getZ();
            var state = Blocks.AIR.getDefaultState();
            if (dx == -WEST - 1 || dx == EAST + 1 || Math.abs(dz) == SIDE + 1 || dy == -4 || dy == ROOF + 1) state = Blocks.BEDROCK.getDefaultState();
            else if (dy < 0) state = Blocks.NETHER_BRICKS.getDefaultState();
            else if (dx == WALL_X && dz >= WALL_NEAR && dz <= WALL_FAR && dy < WALL_HIGH) state = Blocks.NETHER_BRICKS.getDefaultState();
            world.setBlockState(at, state);
        }
    }
}
