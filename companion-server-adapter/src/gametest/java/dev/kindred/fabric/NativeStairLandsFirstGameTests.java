package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * In plain terms: a player building stairs over a drop, a skeleton coming into its sight as it jumps to the next step, puts that step
 * down and lands on it, and turns to the skeleton then. It does not let go in the air and fall past its stairs.
 *
 * Technical: F-25c6l2a, STAGED from three falls on main `241d95675` (run 51965376966, 31102026's r8, r9 and r17): Echo building stairs up the fortress's wall, each step
 * set against the wall with none under it, a blaze come into sight one or two ticks into the jump. "A hostile mob is attacking; fight back first", the step's block not
 * set, and its own way on carried it past the block it left, into the lava. Here a player stands {@value #UP} up, its lit portal five up over a gap of four, a wall along the way,
 * and its own goal builds the stairs. In its third step's jump, {@value #HIGH} or more up and {@value #FORWARD} or more on, as the three were, a skeleton is put on a post after it.
 * (With no wall a step has a block set under it first, and a cut only drops the player on that.)
 *
 * Criteria, committed before any count:
 * <ul>
 *   <li>(a) Skeleton: it stands on the ground again no lower than where it jumped, within {@value #SOON} ticks of the jump, and its stair is given up for the fight
 *   within {@value #THEN} ticks of that. Without the change at least 7 of 10 fail, with it 40 of 40.</li>
 *   <li>(b) Hit, a guard: struck for two as well in that jump. The same. 40 of 40.</li>
 *   <li>(c) Reach, a guard: a zombie on the wall in the player's own reach instead. The same. 40 of 40.</li>
 *   <li>(d) Fuse, a guard: a creeper beside it instead, its fuse lit. The same, and alive. 40 of 40.</li>
 *   <li>(e) Falling, a guard: the skeleton, and its jump turned to a fall past its stairs. The stair is cut before it has fallen a block
 *   more. 40 of 40.</li>
 * </ul>
 */
public final class NativeStairLandsFirstGameTests implements FabricGameTest {
    static final double HIGH = 0.3, FORWARD = 0.44;
    static final int STEP = 3, UP = 20, SOON = 24, THEN = 3, RISE = 5, GAP = 4, SIDE = 11;
    /** The skeleton's post: from the third step's jump five on and {@value #SIDE} to the side, three over it, where it stays in the player's sight as it lands. */
    private static final BlockPos POST = new BlockPos(STEP - 1 + 5, STEP + 2, SIDE);

    private enum Kind { SKELETON, HIT, REACH, FUSE, FALLING }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stairLandsFirst", tickLimit = 900)
    public void aSkeletonSeenAsItJumpsItLandsItsStepAndFightsThen(TestContext context) { climb(context, "Lander", Kind.SKELETON); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stairLandsHit", tickLimit = 900)
    public void hitAsItJumpsItLandsItsStepAndStopsThen(TestContext context) { climb(context, "Struck", Kind.HIT); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stairLandsReach", tickLimit = 900)
    public void aZombieInItsReachAsItJumpsItLandsItsStepAndFightsThen(TestContext context) { climb(context, "Reached", Kind.REACH); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stairLandsFuse", tickLimit = 900)
    public void aCreepersLitFuseAsItJumpsItLandsItsStepAndStopsThen(TestContext context) { climb(context, "Fused", Kind.FUSE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stairLandsFalling", tickLimit = 900)
    public void fallingPastItsStairIsNotHeld(TestContext context) { climb(context, "Faller", Kind.FALLING); }

    private static void climb(TestContext context, String name, Kind kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 800);
        BlockPos[] at = {null};
        MobEntity[] mob = {null};
        int[] ticks = {0}, jumped = {-1}, landed = {-1}, cut = {-1};
        double[] from = {0}, ground = {0}, cutAt = {0}, low = {0};
        String[] told = {null};
        boolean[] alive = {false}, struck = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = at[0] = f.player().getBlockPos().up(UP).toImmutable();
                    FixtureGround.keep(context, o.add(-3, -UP, -4), o.add(GAP + 7, RISE + 7, SIDE + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-3, -UP + 1, -4), o.add(GAP + 7, RISE + 7, SIDE + 1))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    for (BlockPos cell : BlockPos.iterate(o.add(-1, -1, -1), o.add(0, -1, 1))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    for (BlockPos cell : BlockPos.iterate(o.add(GAP + 1, RISE - 1, -3), o.add(GAP + 5, RISE - 1, 3))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    world.setBlockState(o.add(POST), Blocks.STONE.getDefaultState());
                    // A wall along the stair, as the fortress's was: each step is set against it, no filler under it to come down on.
                    for (BlockPos cell : BlockPos.iterate(o.add(1, -1, -1), o.add(GAP, RISE - 2, -1))) world.setBlockState(cell, Blocks.NETHER_BRICKS.getDefaultState());
                    BlockPos frame = o.add(GAP + 4, RISE - 1, -1);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "On its ledge"))
                // Nothing hurts a player for 60 ticks after it joins: the blow of this case was lost to that (docs/simulation-fidelity/join-shield.md).
                .createAndAdd(() -> context.assertTrue(kind != Kind.HIT || f.player().age > 80, "Past the ticks after joining in which nothing hurts it"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    ticks[0]++;
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "In play");
                    String[] now = f.runtime.nativeTaskForTest(f.id);
                    boolean stair = "native_stair".equals(f.runtime.runningSkillForTest(f.id));
                    if (jumped[0] < 0) {
                        if (player.isOnGround()) from[0] = player.getY();
                        else if (stair && from[0] > at[0].getY() + STEP - 1.5 && player.getY() > from[0] + HIGH && player.getX() - (at[0].getX() + STEP - 0.5) >= FORWARD) {
                            jumped[0] = ticks[0];
                            low[0] = player.getY();
                            mob[0] = put(context, at[0], player, kind);
                            if (kind == Kind.HIT) struck[0] = player.damage(context.getWorld().getDamageSources().generic(), 2);
                            if (kind == Kind.FALLING) {
                                // STAGED: off to the side of its stair and on its way down.
                                player.refreshPositionAndAngles(player.getX(), from[0], player.getZ() + 2.5, -90, 0);
                                player.setVelocity(0, -0.4, 0);
                            }
                        }
                    } else {
                        low[0] = Math.min(low[0], player.getY());
                        if (landed[0] < 0 && player.isOnGround()) { landed[0] = ticks[0]; ground[0] = player.getY(); }
                        if (cut[0] < 0 && !stair) { cut[0] = ticks[0]; cutAt[0] = player.getY(); }
                    }
                    context.assertTrue(jumped[0] >= 0 && (landed[0] >= 0 && cut[0] >= 0 || ticks[0] >= jumped[0] + 60), "A stair of its own: " + ticks[0] + " " + String.join(" ", now) + " "
                            + f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress());
                })
                .createAndAdd(() -> {
                    if (told[0] == null) {
                        told[0] = String.format(java.util.Locale.ROOT, "jumped at %d, on the ground %d ticks on at %+.2f, its stair over %d ticks on at %+.2f, lowest %+.2f from where it jumped", jumped[0],
                                landed[0] - jumped[0], ground[0] - from[0], cut[0] - jumped[0], cutAt[0] - from[0], low[0] - from[0]);
                        if (kind == Kind.HIT) told[0] += struck[0] ? ", the blow landed" : ", the blow never landed";
                        KindredMod.LOGGER.info("Stair lands first fixture {}: {}", name, told[0]);
                        alive[0] = f.player() != null && f.player().isAlive();
                        if (mob[0] != null) mob[0].discard();
                        f.runtime.stop();
                    }
                    if (kind == Kind.HIT) context.assertTrue(struck[0], "STAGING, it is struck: " + told[0]);
                    if (kind == Kind.SKELETON || kind == Kind.HIT || kind == Kind.REACH || kind == Kind.FUSE) {
                        context.assertTrue(low[0] > from[0] - 0.5, "It does not fall past its stair: " + told[0]);
                        context.assertTrue(landed[0] >= 0 && landed[0] - jumped[0] <= SOON && ground[0] >= from[0] - 0.01, "It lands its step: " + told[0]);
                        context.assertTrue(cut[0] >= landed[0] - 1 && cut[0] - landed[0] <= THEN, "And fights then: " + told[0]);
                        context.assertTrue(alive[0], "Alive: " + told[0]);
                    }
                    else context.assertTrue(cut[0] >= 0 && cutAt[0] > from[0] - 1.5, "Not held as it falls: " + told[0]);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The skeleton on its post, or the creeper beside the ledge with its fuse lit, after the player. */
    private static MobEntity put(TestContext context, BlockPos o, net.minecraft.entity.player.PlayerEntity player, Kind kind) {
        var world = context.getWorld();
        MobEntity mob = kind == Kind.FUSE ? EntityType.CREEPER.create(world) : kind == Kind.REACH ? EntityType.ZOMBIE.create(world) : EntityType.SKELETON.create(world);
        // The zombie on the wall beside the step, two from where it lands.
        BlockPos stand = kind == Kind.FUSE ? o.west() : kind == Kind.REACH ? o.add(STEP + 1, RISE - 1, -1) : o.add(POST).up();
        mob.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 90, 0);
        mob.setPersistent();
        mob.setAiDisabled(true);
        if (mob instanceof CreeperEntity creeper) creeper.setFuseSpeed(1);
        else {
            if (kind != Kind.REACH) mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            mob.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        }
        world.spawnEntity(mob);
        mob.setTarget(player);
        return mob;
    }
}
