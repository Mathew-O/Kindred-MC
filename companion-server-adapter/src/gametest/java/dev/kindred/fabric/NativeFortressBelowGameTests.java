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
 * In plain terms: an AI player far below a Nether fortress it knows gets back up onto it, instead of searching the ground
 * under it for blazes (F-25c6n10).
 *
 * Technical, STAGED: in e40c12r, seed 303, four visits to the Nether spent 94,731 ticks under Y 60 with the fortress's deck at
 * 73 over them ({@code docs/evidence/e40c12r-fortress-stops.md}). The search counts a player as at the fortress within 24
 * blocks of any brick it knows, straight up included. The scene is shaped as that ground was (Kindred, about 102, 50, -117): a
 * bridge in the open air, its deck five wide with a parapet one high, and an open netherrack hillside under it. The player
 * crosses into the Nether on its own End goal, stocked for it, and comes out on the hill's top, level with the deck, in a
 * sealed stand built before it sets out. Once its goal says "Blaze rods", so it knows the fortress, it is set down on the
 * ground {@value #DOWN} below the deck and {@value #ASIDE} aside of its middle, {@value #ALONG} east. From there the hill's
 * side is in the open: one step up for each step west, walkable to its top; from there the deck's near end is {@value #GAP} blocks off
 * through the air, a bridge's work for the blocks it holds. No brick's top is in sight from the ground; its sides and underside are. Day, no mobs (any that comes is taken away), no spawner: the case is about getting up.
 *
 * Criteria, fixed before any run: within {@value #UP} ticks of being set down it stands on the deck, and of the
 * {@value #HOLD} ticks after it first does it is at the deck's height or over for at least {@value #HELD}. A run whose plan never
 * reaches "Blaze rods", that dies, or that is set down with a brick's top in sight fails as not tested. Kept only if main fails
 * at least 7 of 10. Four cases, each to that same measure (the last three added before any counted run of them, the first counted
 * before): Lowground, as above; Pier, a brick leg of the bridge beside it from the ground to the deck, so that it is level with
 * a brick it knows; Emptyhand, no blocks to bridge with; Strayed, its memory of having stood level with the deck taken away as it
 * is set down (STAGED), as for a player that has only seen the fortress from elsewhere. Staging amended after one uncounted trial, the criteria as they were: the deck began where the hill's top
 * ended, and main walked up the hill onto it in 248 ticks. On the real ground no hill meets the deck. The guard, a player a few blocks under a deck, is {@code NativeFortressLeashGameTests}' Under (F-25c6n8).
 */
public final class NativeFortressBelowGameTests implements FabricGameTest {
    static final int DOWN = 20, ALONG = 36, ASIDE = 8, UP = 2400, HOLD = 300, HELD = 250;
    /** The bridge's first brick and last, east of the stand. */
    static final int WEST = 12, EAST = 57;
    /** The hill's flat top reaches this far east; the air from there to the deck. */
    private static final int TOP = 2, GAP = WEST - TOP - 1;
    private static final int MIN_X = -9, MAX_X = 59, MIN_Y = -DOWN - 4, MAX_Y = 9, SIDE = 16;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fortressBelow", tickLimit = 6000)
    public void fromFarBelowTheDeckItGetsBackUpOntoTheFortress(TestContext context) { run(context, "Lowground", false, false, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fortressBelowPier", tickLimit = 6000)
    public void besideALegOfTheBridgeFarBelowItGetsBackUp(TestContext context) { run(context, "Pier", true, false, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fortressBelowEmpty", tickLimit = 6000)
    public void withNoBlocksFarBelowItGetsBackUp(TestContext context) { run(context, "Emptyhand", false, true, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fortressBelowStrayed", tickLimit = 6000)
    public void neverHavingStoodLevelWithTheDeckItGetsUp(TestContext context) { run(context, "Strayed", false, false, true); }

    private static void run(TestContext context, String name, boolean pier, boolean empty, boolean strayed) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] p = new BlockPos[1];
        int[] ticks = {0}, up = {-1}, high = {0};
        int[] highest = {-99};
        boolean[] died = {false}, said = {false};
        String[] last = {""}, top = {null};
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
                    FixtureGround.keep(context, nether, built.add(MIN_X, MIN_Y, -SIDE), built.add(MAX_X, MAX_Y, SIDE));
                    stand(nether, built, true, pier);
                    NativeFortressWalkGameTests.portal(context, nether, built);
                    FixtureGround.whenDone(context, () -> stand(nether, built, false, pier));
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
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the stand: at " + player.getBlockPos() + ", the stand at " + p[0]);
                    stand(player.getServerWorld(), p[0], true, pier);
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("Blaze rods"),
                        "It knows the fortress: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    BlockPos set = p[0].add(ALONG, -DOWN, pier ? 2 : ASIDE);
                    if (empty) for (int slot = 0; slot < 36; slot++) if (player.getInventory().getStack(slot).isOf(net.minecraft.item.Items.COBBLESTONE)) player.getInventory().setStack(slot, net.minecraft.item.ItemStack.EMPTY);
                    if (strayed) f.runtime.campaignForTest(f.id).stronghold().forgetLevelForTest();
                    player.refreshPositionAndAngles(set.getX() + 0.5, set.getY(), set.getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    top[0] = topInSight(player.getServerWorld(), player, p[0]);
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || up[0] >= 0 && ticks[0] > up[0] + HOLD) return;
                        if (ticks[0]++ % 20 == 0) pl.getServerWorld().getEntitiesByClass(MobEntity.class, new Box(p[0]).expand(70, 40, 40), e -> true).forEach(MobEntity::discard);
                        if (!pl.isAlive()) died[0] = true;
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        BlockPos at = pl.getBlockPos().subtract(p[0]);
                        if (!progress.equals(last[0])) {
                            last[0] = progress;
                            if (steps.length() < 6000) steps.append(ticks[0]).append(" @").append(at.toShortString()).append(": ").append(progress).append("; ");
                        }
                        highest[0] = Math.max(highest[0], at.getY());
                        boolean on = pl.isOnGround() && at.getY() >= 0 && pl.getServerWorld().getBlockState(pl.getBlockPos().down()).isOf(Blocks.NETHER_BRICKS);
                        if (up[0] < 0 && on) up[0] = ticks[0];
                        else if (up[0] >= 0 && at.getY() >= 0) high[0]++;
                    });
                })
                .createAndAdd(() -> {
                    context.assertTrue(died[0] || (up[0] >= 0 ? ticks[0] > up[0] + HOLD : ticks[0] >= UP), "Watched " + ticks[0] + " ticks");
                    String told = String.format(java.util.Locale.ROOT, "on the deck at %d, then %d of %d ticks at its height; highest %d of 0", up[0], high[0], HOLD, highest[0]);
                    if (!said[0]) {
                        said[0] = true;
                        KindredMod.LOGGER.info("Fortress below ({}): {}", name, told);
                        KindredMod.LOGGER.info("Fortress below ({}) steps: {}", name, steps);
                    }
                    context.assertTrue(!died[0] && top[0] == null, GameTestMessages.cap(name + " not tested: died " + died[0] + ", a brick's top in sight " + top[0] + "; " + steps));
                    context.assertTrue(up[0] >= 0 && up[0] <= UP && high[0] >= HELD, GameTestMessages.cap(name + " " + told + ": " + steps));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A cell over one of the deck's bricks that a line from the player's eyes reaches, or null: the fixture's own look. */
    private static String topInSight(ServerWorld world, net.minecraft.server.network.ServerPlayerEntity player, BlockPos p) {
        var eyes = player.getEyePos();
        for (int x = WEST; x <= EAST; x++) for (int z = -3; z <= 3; z++) {
            BlockPos over = p.add(x, Math.abs(z) == 3 ? 1 : 0, z);
            var to = net.minecraft.util.math.Vec3d.ofBottomCenter(over).add(0, 0.05, 0);
            var hit = world.raycast(new net.minecraft.world.RaycastContext(eyes, to, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
            if (hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS) return over.subtract(p).toShortString();
        }
        return null;
    }

    /**
     * The stand round {@code p}, the player's feet as it comes out (STAGED, in the Nether), sealed in bedrock: the hill's flat top
     * west of the bridge, its side going down a block for each block east to the ground {@value #DOWN} below, over the whole
     * width; the bridge in the air from x {@value #WEST} to {@value #EAST}, z -2..2, its parapet at z -3 and 3. With {@code pier}
     * a leg of bricks three square under it, from the deck to the ground at x {@value #ALONG}. With {@code build} false the chunks are let go.
     */
    private static void stand(ServerWorld world, BlockPos p, boolean build, boolean pier) {
        for (int cx = (p.getX() + MIN_X) >> 4; cx <= (p.getX() + MAX_X) >> 4; cx++)
            for (int cz = (p.getZ() - SIDE) >> 4; cz <= (p.getZ() + SIDE) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(p.add(MIN_X, MIN_Y, -SIDE), p.add(MAX_X, MAX_Y, SIDE))) {
            int x = at.getX() - p.getX(), y = at.getY() - p.getY(), z = at.getZ() - p.getZ();
            BlockState state = Blocks.AIR.getDefaultState();
            if (x == MIN_X || x == MAX_X || Math.abs(z) == SIDE || y == MIN_Y || y == MAX_Y) state = Blocks.BEDROCK.getDefaultState();
            else if (y == -1 && x >= WEST && x <= EAST && Math.abs(z) <= 2 || (y == -1 || y == 0) && x >= WEST && x <= EAST && Math.abs(z) == 3) state = Blocks.NETHER_BRICKS.getDefaultState();
            else if (pier && y < -1 && y >= -DOWN && Math.abs(x - ALONG) <= 1 && Math.abs(z) <= 1) state = Blocks.NETHER_BRICKS.getDefaultState();
            else if (y <= -1 - Math.clamp(x - TOP, 0, DOWN)) state = Blocks.NETHERRACK.getDefaultState();
            if (world.getBlockState(at) != state) world.setBlockState(at, state);
        }
    }
}
