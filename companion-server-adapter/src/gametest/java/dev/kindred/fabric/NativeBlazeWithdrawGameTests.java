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
 * In plain terms: in the Nether, an AI player badly hurt by a blaze gets itself out of the blaze's sight and then goes on
 * with its plan: with nothing to eat it does not wait behind a block for ever, and a blaze that moves round the one block it
 * put up does not burn it to death where it rests.
 *
 * Technical: F-25c6i3a, from F-25c6i3 (#638). In a hurt spell with a blaze seen, F-25c6i3 keeps the player behind one
 * placed block for the rest of the spell. With nothing to eat the spell does not end: in F-25c6i3's NO FOOD case it held
 * about 590 ticks to the watch's end at 5.0 health. And in its CONTROL case on main with n5a, run 10, the blaze moved round
 * the one block, a new fireball reached it, and it burned to death resting.
 *
 * STAGED: as {@link NativeBlazeHurtGameTests} (the crossing on its own End goal; the hall built before it set out, where it
 * comes out, sealed in bedrock, kept and put back; its health and food set as it comes out; a blaze spawned on it,
 * persistent, its AI on, set on the player with {@code setTarget}), with a passage two wide off the hall's west end: five
 * blocks west, then north to the hall's side, so there is ground out of the blaze's sight. Its own portal, the one it came
 * out by, is staged in that passage's north arm and kept lit (its way home); {@value #SETTLE} ticks after it comes out, as
 * it would have looked about there, it is set in the hall's middle, 16 east and 7 south of it. WITHDRAW: health
 * {@value #HURT}, nothing to eat, the blaze {@value #OFF} east and three up. ROUND: health {@value #HURT} with bread, the
 * blaze moved (STAGED) a quarter turn round where the player came out every {@value #QUARTER} ticks, {@value #ARC} off and
 * three up. Watches {@value #WATCH} ticks. WITHDRAW fails on a death; on being, at the watch's end, in the blaze's sight (a
 * sight line from the blaze's eyes to the player's, read by the fixture only) or within {@value #NEAR} of it; or on
 * {@value #MAX_WAIT} or more ticks of any wait (its step "Wait…", "Rest…" or "Keep behind…"). ROUND fails on a death. Each
 * logs the first tick it was out of the blaze's sight and the steps after it, its waiting ticks, and how it ended.
 */
public final class NativeBlazeWithdrawGameTests implements FabricGameTest {
    static final int HURT = 5, FOOD = 16, OFF = 10, ARC = 8, QUARTER = 60, WATCH = 600, NEAR = 16, MAX_WAIT = 300;
    /** Ticks it is left in its portal as it comes out, before it is set in the hall. */
    static final int SETTLE = 10;
    /** The hall round the stand: this far west, east, north and south, and up to its roof; the passage's reach west. */
    private static final int WEST = 10, EAST = 16, SIDE = 9, ROOF = 9, PASS = 7;
    /** Where its own portal stands from the hall's centre: in the passage's north arm, out of the blaze's sight. */
    private static final int PORTAL_X = -WEST - 6, PORTAL_Z = -7;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeWithdraw", tickLimit = 3400)
    public void badlyHurtWithNothingToEatItGetsOutOfTheBlazesSightAndGoesOn(TestContext context) {
        run(context, "Blazeleave", false, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeWithdrawRound", tickLimit = 3400)
    public void badlyHurtWithABlazeMovingRoundItsCoverItIsNotBurnedToDeathResting(TestContext context) {
        run(context, "Blazeround", true, true);
    }

    private static void run(TestContext context, String name, boolean food, boolean round) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        // p: where it comes out, its own portal (kept, out of the blaze's sight at the passage's far end); c: the hall's centre.
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, outAt = {-1}, arrived = {-1};
        int[] waiting = {0};
        boolean[] died = {false};
        String[] verdict = {null}, progressAtOut = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    c[0] = p[0].add(-PORTAL_X, 0, -PORTAL_Z);
                    FixtureGround.keep(context, nether, c[0].add(-WEST - PASS - 1, -4, -SIDE - 1), c[0].add(EAST + 1, ROOF + 1, SIDE + 1));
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
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    if (!food) {
                        var inventory = player.getInventory();
                        for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    }
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    var start = round ? arc(c[0], 0) : new net.minecraft.util.math.Vec3d(c[0].getX() + 0.5 + OFF, c[0].getY() + 3, c[0].getZ() + 0.5);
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
                    if (!died[0] && t < WATCH) {
                        // STAGED: the blaze moved a quarter turn round where the player came out, as one that flies round a block.
                        if (round && mob.isAlive() && t > 0 && t % QUARTER == 0) {
                            var next = arc(c[0], (int) (t / QUARTER));
                            mob.refreshPositionAndAngles(next.x, next.y, next.z, mob.getYaw(), 0);
                            mob.setTarget(player);
                        }
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        if (waits(progress)) waiting[0]++;
                        if (outAt[0] < 0 && mob.isAlive() && (player.getServerWorld() != mob.getWorld() || !seen(mob, player))) {
                            outAt[0] = t;
                            progressAtOut[0] = progress;
                        }
                        throw new net.minecraft.test.GameTestException("Watching: " + t);
                    }
                    if (verdict[0] == null) {
                        boolean here = player.getServerWorld() == mob.getWorld();
                        boolean inSight = !died[0] && mob.isAlive() && here && seen(mob, player);
                        double off = mob.isAlive() && here ? Math.sqrt(player.squaredDistanceTo(mob)) : Double.NaN;
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: died %s; health %.1f; in the blaze's sight %s, %.1f off; waiting %d ticks; "
                                        + "first out of its sight at %d (%s); in %s; the blaze %s", name, t, died[0], player.getHealth(), inSight, off, waiting[0], outAt[0],
                                progressAtOut[0], player.getServerWorld().getRegistryKey().getValue().getPath(), mob.isAlive() ? "alive" : "dead");
                        KindredMod.LOGGER.info("Blaze-withdraw fixture: {}; its steps: {}", counts, GameTestMessages.cap(steps));
                        String failure = died[0] ? "Died"
                                : round ? ""
                                : inSight ? "Still in the blaze's sight"
                                : mob.isAlive() && off < NEAR ? "Still within " + NEAR + " of the blaze"
                                : waiting[0] >= MAX_WAIT ? waiting[0] + " ticks waiting" : "";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; " + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (mob.isAlive()) mob.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A wait of any kind, by its step: "Wait…", "Rest…" or "Keep behind…" (the lead's: not only behind cover). */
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

    /** The {@code quarter}th of four places round {@code p}, {@value #ARC} off and three up: east, south, west, north. */
    private static net.minecraft.util.math.Vec3d arc(BlockPos p, int quarter) {
        int[][] at = {{ARC, 0}, {0, ARC}, {-ARC, 0}, {0, -ARC}};
        int[] d = at[Math.floorMod(quarter, 4)];
        return new net.minecraft.util.math.Vec3d(p.getX() + 0.5 + d[0], p.getY() + 3, p.getZ() + 0.5 + d[1]);
    }

    /**
     * The hall round {@code p} (STAGED, in the Nether): nether bricks for its floor one below, air over it to its roof, from
     * {@value #WEST} west to {@value #EAST} east and {@value #SIDE} either side; west of it, solid bricks but for a passage two
     * wide and three high, five blocks west from the hall's west end at z 0 and 1, then north to z {@code -SIDE + 1}; all of it
     * sealed in bedrock one round. With {@code build} false the chunks are let go.
     */
    private static void hall(ServerWorld world, BlockPos p, boolean build) {
        int west = -WEST - PASS;
        for (int cx = (p.getX() + west - 1) >> 4; cx <= (p.getX() + EAST + 1) >> 4; cx++)
            for (int cz = (p.getZ() - SIDE - 1) >> 4; cz <= (p.getZ() + SIDE + 1) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(p.add(west - 1, -4, -SIDE - 1), p.add(EAST + 1, ROOF + 1, SIDE + 1))) {
            int dx = at.getX() - p.getX(), dy = at.getY() - p.getY(), dz = at.getZ() - p.getZ();
            var state = Blocks.AIR.getDefaultState();
            if (dx == west - 1 || dx == EAST + 1 || Math.abs(dz) == SIDE + 1 || dy == -4 || dy == ROOF + 1) state = Blocks.BEDROCK.getDefaultState();
            else if (dy < 0) state = Blocks.NETHER_BRICKS.getDefaultState();
            else if (dx < -WEST && !passage(dx, dy, dz)) state = Blocks.NETHER_BRICKS.getDefaultState();
            world.setBlockState(at, state);
        }
    }

    /** The passage's cells, west of the hall: five west at z 0 and 1, then north from there to the hall's side. */
    private static boolean passage(int dx, int dy, int dz) {
        if (dy > 2) return false;
        boolean along = dx >= -WEST - 5 && (dz == 0 || dz == 1);
        boolean north = (dx == -WEST - 5 || dx == -WEST - 6) && dz >= -SIDE + 1 && dz <= 1;
        return along || north;
    }
}
