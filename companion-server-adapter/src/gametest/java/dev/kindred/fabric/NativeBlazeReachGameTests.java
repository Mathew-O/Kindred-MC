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
 * for the Nether with a stone sword. In the Nether a closed hall of nether bricks is built at Y {@value #HALL_Y} over where
 * it came through, {@value #FLOOR} out each way and {@value #ROOF} high, any portal and obsidian there kept, and the player
 * set in its middle: where the portal came out by the lava sea, ground left as the world had it was a ledge, a drop or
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
    /** The hall's floor height in the Nether: well over the lava sea, under the bedrock roof. */
    static final int HALL_Y = 80;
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

    private static void run(TestContext context, int off) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, closed = {-1};
        boolean far = off > NativeFightAction.REACH;
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Blazer"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    // A closed hall of nether bricks at a fixed height over where it came through, the player set in its
                    // middle (STAGED): where the portal came out by the lava sea, ground left as the world had it was a
                    // ledge, a drop or lava running in, and on main the plan climbed above the lava sea instead.
                    BlockPos feet = new BlockPos(player.getBlockX(), HALL_Y, player.getBlockZ());
                    for (int x = -FLOOR - 1; x <= FLOOR + 1; x++) for (int z = -FLOOR - 1; z <= FLOOR + 1; z++) for (int y = -1; y <= ROOF; y++) {
                        var at = feet.add(x, y, z);
                        var state = nether.getBlockState(at);
                        if (state.isOf(Blocks.NETHER_PORTAL) || state.isOf(Blocks.OBSIDIAN)) continue;
                        boolean shell = y == -1 || y == ROOF || Math.abs(x) == FLOOR + 1 || Math.abs(z) == FLOOR + 1;
                        nether.setBlockState(at, (shell ? Blocks.NETHER_BRICKS : Blocks.AIR).getDefaultState());
                    }
                    // Only this case's blaze in it: a case that failed leaves its own, and the two cases' halls overlap.
                    nether.getEntitiesByClass(BlazeEntity.class, new net.minecraft.util.math.Box(feet).expand(FLOOR + 8, ROOF + 8, FLOOR + 8), e -> true)
                            .forEach(BlazeEntity::discard);
                    player.extinguish();
                    player.setVelocity(0, 0, 0);
                    player.fallDistance = 0;
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYaw(), 0);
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
                        context.assertTrue(!(progress.endsWith("Fight blaze") && distance > NativeFightAction.REACH + 1),
                                "No fight asked from beyond its reach: " + progress + " at " + String.format("%.1f", distance) + " blocks, " + since + " ticks in");
                        if (closed[0] < 0 && progress.contains("Close on the blaze")) closed[0] = since;
                        context.assertTrue(closed[0] >= 0 || since <= PLANNED, "Its plan closes on the blaze within " + PLANNED + " ticks: " + progress);
                    }
                    if (mob.getHealth() >= mob.getMaxHealth() || mob.isAlive() && mob.getHealth() <= 0) {
                        context.assertTrue(since <= BOUND, "The blaze hurt within " + BOUND + " ticks: " + progress + " at "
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
