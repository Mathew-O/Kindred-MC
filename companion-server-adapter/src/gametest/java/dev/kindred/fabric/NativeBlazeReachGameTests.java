package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player in the Nether that sees a blaze too far off to fight closes on it first, over ground it can
 * stand on, then fights it, as a player walks up to a blaze before swinging at it (F-25c6m). One near enough is fought at
 * once, as before.
 *
 * Technical, STAGED: the End goal walks the player through a lit portal (as {@link NativeStrongholdGameTests}), stocked
 * for the Nether with a stone sword. In the Nether a closed hall of nether bricks is built round where it came through
 * ({@link NetherHall}, F-25c6m5): at the height it came out at (it was a fixed Y 80, under whose floor a portal left lower
 * by another test sealed it), the portal it came out of cleared from it, and all of it put back as the case ends, passed
 * or failed (a hall left standing was a fortress to the next test to come out in it), {@value #FLOOR} out each way and
 * {@value #ROOF} high, and the player set in its middle: where the portal came out by the lava sea, ground left as the world had it was a ledge, a drop or
 * lava running in, and the plan climbed above the lava sea instead (2 runs in 10 failed so, before and after alike). And
 * a blaze is set {@value #FAR} blocks off (or {@value #NEAR}, the control) and three up, in clear sight, held in place
 * with its AI off. In e40c7 on 303 the plan asked "Fight blaze" for a blaze it saw within the snapshot's 32 while the
 * fight breaks off at once beyond 24 ({@link NativeFightAction#REACH}): three fights broke off in one second, and no
 * rod was taken. FAR: asserted, its plan never "Fight blaze" while the blaze is beyond the fight's reach, and "Close on
 * the blaze" within {@value #PLANNED} ticks of the blaze being set; then within {@value #BOUND} ticks a fight with the
 * blaze in reach that hurts it. NEAR, the control: a fight that hurts it within {@value #BOUND} ticks, as before.
 */
public final class NativeBlazeReachGameTests implements FabricGameTest {
    /** The far blaze's distance, between the fight's reach and the snapshot's sight of a blaze. */
    static final int FAR = 28;
    /** The control's distance, within the fight's reach. */
    static final int NEAR = 16;
    /** Ticks within which, once the blaze is set, its plan closes on it (FAR). */
    static final int PLANNED = 100;
    /** Ticks within which, once the blaze is set, it has hurt the blaze. */
    static final int BOUND = 1000;
    /** The floor's reach round where it stands. */
    static final int FLOOR = 34;
    /** The hall's roof, over its floor. */
    static final int ROOF = 9;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeReachFar", tickLimit = 2600)
    public void aBlazeSeenBeyondTheFightsReachIsClosedOnThenFought(TestContext context) {
        run(context, FAR);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeReachNear", tickLimit = 2600)
    public void aBlazeWithinTheFightsReachIsFoughtAtOnceAsBefore(TestContext context) {
        run(context, NEAR);
    }

    /**
     * F-25c6m5, STAGED: as the near case, with a lit portal already standing in the Nether where it comes out, its inside
     * at y {@value #LOW_PORTAL}, as one another test left there (the Nether divides the plots' spacing by eight): it comes
     * out in that portal, as it did in CI run 50620973586's second attempt. A hall laid at a fixed y 80 sealed it under its
     * floor there ("Stuck in a wall"), the blaze never seen.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeReachLow", tickLimit = 2600)
    public void aBlazeWithinReachIsFoughtWhereItCameOutLowerThanBefore(TestContext context) {
        run(context, NEAR, LOW_PORTAL);
    }

    /**
     * STAGED: the far case, a portal standing in the Nether at y {@value #HIGH_PORTAL}, as CI's did: a hall would not fit under the
     * bedrock there, and none was built, so no blaze was ever set (F-22c203).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeReachHigh", tickLimit = 2600)
    public void aBlazeSeenBeyondReachIsClosedOnWhereItCameOutByTheRoof(TestContext context) {
        run(context, FAR, HIGH_PORTAL);
    }

    /** The inside's lowest cell of the portal the high case finds standing in the Nether. */
    static final int HIGH_PORTAL = 115;

    /** The inside's lowest cell of the portal the low case finds standing in the Nether. */
    static final int LOW_PORTAL = 78;

    private static void run(TestContext context, int off) {
        run(context, off, -1);
    }

    /**
     * A lit portal in {@code nether} at {@code target}, its inside two wide along X and three high from {@code y}, set in
     * netherrack all round it, as a portal stands in the Nether's ground, kept and put back as the case ends.
     */
    private static void portalAt(TestContext context, ServerWorld nether, BlockPos target, int y) {
        BlockPos o = new BlockPos(target.getX(), y, target.getZ());
        FixtureGround.keep(context, nether, o.add(-3, -2, -3), o.add(4, 4, 3));
        for (BlockPos at : BlockPos.iterate(o.add(-3, -2, -3), o.add(4, 4, 3))) {
            nether.setBlockState(at, Blocks.NETHERRACK.getDefaultState());
        }
        for (int x = -1; x <= 2; x++) {
            nether.setBlockState(o.add(x, -1, 0), Blocks.OBSIDIAN.getDefaultState());
            nether.setBlockState(o.add(x, 3, 0), Blocks.OBSIDIAN.getDefaultState());
        }
        for (int dy = 0; dy <= 2; dy++) {
            nether.setBlockState(o.add(-1, dy, 0), Blocks.OBSIDIAN.getDefaultState());
            nether.setBlockState(o.add(2, dy, 0), Blocks.OBSIDIAN.getDefaultState());
        }
        var portal = Blocks.NETHER_PORTAL.getDefaultState().with(net.minecraft.block.NetherPortalBlock.AXIS, net.minecraft.util.math.Direction.Axis.X);
        for (int x = 0; x <= 1; x++) for (int dy = 0; dy <= 2; dy++) {
            nether.setBlockState(o.add(x, dy, 0), portal, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    private static void run(TestContext context, int off, int portalY) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, closed = {-1};
        boolean far = off > NativeFightAction.REACH;
        var never = new KeptLimit();
        var limit = new KeptLimit();
        var limit2 = new KeptLimit();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Blazer"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    if (portalY > 0) {
                        // Where it will come out: the Nether's own scale of the portal it walks into.
                        var nether = context.getWorld().getServer().getWorld(World.NETHER);
                        portalAt(context, nether, BlockPos.ofFloored(lit.getX() / 8.0, portalY, lit.getZ() / 8.0), portalY);
                    }
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> KindredMod.LOGGER.info("Blaze-reach came out at {} (portal staged at {})", f.player().getBlockPos().toShortString(), portalY))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    // A closed hall of nether bricks round where it came through, the player set in its middle (STAGED):
                    // where the portal came out by the lava sea, ground left as the world had it was a ledge, a drop or
                    // lava running in, and on main the plan climbed above the lava sea instead. At the height it came out
                    // at, and put back as the case ends (F-25c6m5, {@link NetherHall}).
                    BlockPos feet = NetherHall.build(context, player, FLOOR, ROOF, 1, Blocks.NETHER_BRICKS.getDefaultState(), null, false);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    // Off to the east, three up: in clear sight over the open floor, held in place (STAGED).
                    mob.refreshPositionAndAngles(feet.getX() + 0.5 + off, feet.getY() + 3, feet.getZ() + 0.5, 0, 0);
                    mob.setAiDisabled(true);
                    mob.setNoGravity(true);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    blaze[0] = mob;
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var mob = blaze[0];
                    long since = context.getTick() - set[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    double distance = Math.sqrt(player.squaredDistanceTo(mob));
                    if (far) {
                        // The mechanism: never a fight asked from beyond its reach; a close on it first.
                        never.holds(context, !(progress.endsWith("Fight blaze") && distance > NativeFightAction.REACH + 1),
                                "No fight asked from beyond its reach: " + progress + " at " + String.format("%.1f", distance) + " blocks, " + since + " ticks in");
                        if (closed[0] < 0 && progress.contains("Close on the blaze")) closed[0] = since;
                        limit.holds(context, closed[0] >= 0 || since <= PLANNED, "Its plan closes on the blaze within " + PLANNED + " ticks: " + progress);
                    }
                    limit2.still(context);
                    if (mob.getHealth() >= mob.getMaxHealth() || mob.isAlive() && mob.getHealth() <= 0) {
                        limit2.holds(context, since <= BOUND, "The blaze hurt within " + BOUND + " ticks: " + progress + " at "
                                + String.format("%.1f", distance) + " blocks, its health " + mob.getHealth());
                        throw new net.minecraft.test.GameTestException("Not hurt yet: " + progress);
                    }
                    KindredMod.LOGGER.info("Blaze-reach fixture ({} blocks): closed on it {} ticks in, hurt {} ticks in, at {} blocks; {}",
                            off, closed[0], since, String.format("%.1f", distance), progress);
                    if (mob.isAlive()) mob.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
