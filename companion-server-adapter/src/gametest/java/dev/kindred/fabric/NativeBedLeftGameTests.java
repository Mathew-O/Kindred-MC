package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * The bed it carries is taken up before it leaves the pocket it slept in (F-25c6k8, part a). In e40c12 202 Echo set its bed
 * down 84 deep, woke hurt and out of food with the bed in reach, and climbed for food without it: its five respawns after
 * were all at that bed, with nothing, and none got out. In e40c11 202 Sol woke hurt by its bed and dug on toward its
 * portal; its next respawn was there, 99 deep. Over e40c10, e40c11 and e40c12, 108 of 116 beds were taken up.
 *
 * <p>Criteria, set before any run. Each case STAGED: rock round it with no sky, solid to below the plot's own floor (the air
 * layer the test server leaves under a plot is filled); a sealed pocket; its bed, a stone pickaxe and a stone sword in its
 * pack; the portal goal; night held until it lies in the bed it set down itself; then morning, and on the tick it wakes the
 * case's own staging.
 * <ul>
 *   <li>Hungry (Echo's case): health 8, hunger 10, nothing to eat. Passes if its bed is back in its pack before its feet are
 *   more than {@value #LEFT} from where the bed stood, within {@value #MORNING} ticks of morning, and it is alive.</li>
 *   <li>Neighbour (the walled-off mob): full health and hunger, a zombie in its own closed cell in the rock 8 west. Passes
 *   as Hungry does. Main has to fail this one at least 7 of 10 on its own for that part to be built.</li>
 *   <li>Intruder (a guard): full health and hunger, a zombie in the pocket with it, in a cell opened beside it. Passes if
 *   its bed stands for as long as the zombie lives, the zombie dies within {@value #MORNING} ticks, and it is alive.</li>
 *   <li>Corner: as Hungry, and on the tick it wakes a passage is opened from beside its bed's head, round the corner from where
 *   it stands, its near cell out of its sight. Passes as Hungry does: it has not seen that opening, so its pocket is shut as far
 *   as it knows. Added at the lead's review, after the first count; the change as counted then leaves its bed here.</li>
 * </ul>
 */
public final class NativeBedLeftGameTests implements FabricGameTest {
    /** How long a night it has to set its bed down and lie in it. */
    private static final int NIGHT = 2400;
    /** How long a morning it has. */
    private static final int MORNING = 600;
    /** Farther than this from where its bed stood, it has left it. */
    private static final double LEFT = 4.5;

    private enum Case { HUNGRY, NEIGHBOUR, INTRUDER, CORNER }

    private static BlockPos low(BlockPos o) { return o.add(-12, -8, -8); }

    private static BlockPos high(BlockPos o) { return o.add(10, 8, 8); }

    /** Its bed's head in the staged rock; null while there is none. */
    private static BlockPos bed(TestContext context, BlockPos o) {
        for (BlockPos cell : BlockPos.iterate(low(o), high(o))) {
            var state = context.getWorld().getBlockState(cell);
            if (state.isIn(BlockTags.BEDS) && state.get(BedBlock.PART) == BedPart.HEAD) return cell.toImmutable();
        }
        return null;
    }

    private static void air(TestContext context, BlockPos feet) {
        context.getWorld().setBlockState(feet, Blocks.AIR.getDefaultState());
        context.getWorld().setBlockState(feet.up(), Blocks.AIR.getDefaultState());
    }

    private static void fail(String name, String[] failed, String why) {
        failed[0] = why;
        KindredMod.LOGGER.info("Bed left ({}): failed: {}", name, why);
    }

    private static void morning(TestContext context, String name, Case which) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, NIGHT + MORNING + 400);
        // Its feet 8 over the plot's lowest layer, so the rock round it goes down through that layer.
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 8, 40));
        int[] ticks = new int[2];
        BlockPos[] stood = new BlockPos[1];
        ZombieEntity[] zombie = new ZombieEntity[1];
        // Once failed, failed: a step is asked again each tick, so what it saw go wrong is kept to the time limit.
        String[] failed = new String[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, low(o), high(o));
                    for (BlockPos cell : BlockPos.iterate(low(o), high(o))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    air(context, o);
                    // The bed's room it digs itself, as in play.
                    for (BlockPos cell : BlockPos.iterate(o.add(1, 0, 0), o.add(2, 1, 0))) world.setBlockState(cell, Blocks.DIRT.getDefaultState());
                    var player = f.player();
                    player.getInventory().clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    player.getInventory().setStack(0, new ItemStack(Items.WHITE_BED));
                    player.getInventory().setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    player.getInventory().setStack(2, new ItemStack(Items.STONE_SWORD));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    world.setWeather(12_000, 0, false, false);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 10);
                    player.setVelocity(Vec3d.ZERO);
                    world.setTimeOfDay(14_000);
                })
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    context.assertTrue(f.runtime.nativeLifecycle(f.source, "resume", f.id) == 1, "Its own play resumed");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(14_000);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), "The player died in the night");
                    context.assertTrue(++ticks[0] <= NIGHT, "No bed set down and slept in within " + NIGHT + " ticks of night: " + f.runtime.bedChoreForTest(f.id));
                    BlockPos head = bed(context, o), spawn = player.getSpawnPointPosition();
                    context.assertTrue(head != null && spawn != null && spawn.getSquaredDistance(head) <= 1, "Waiting for it to lie in its bed");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    var player = f.player();
                    context.assertTrue(!player.isSleeping(), "Waiting for it to wake");
                    stood[0] = bed(context, o);
                    context.assertTrue(stood[0] != null, "Its bed still down");
                    if (which == Case.HUNGRY || which == Case.CORNER) {
                        player.setHealth(8);
                        player.getHungerManager().setFoodLevel(10);
                        player.getHungerManager().setSaturationLevel(0);
                        if (which == Case.CORNER) {
                            // The bed runs away from the pocket's cell: its head's side cell is round the corner from there.
                            var along = context.getWorld().getBlockState(stood[0]).get(BedBlock.FACING);
                            var aside = along.rotateYClockwise();
                            for (int n = 1; n <= 5; n++) air(context, stood[0].offset(aside, n));
                            var line = context.getWorld().raycast(new net.minecraft.world.RaycastContext(player.getEyePos(), Vec3d.ofCenter(stood[0].offset(aside)),
                                    net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
                            KindredMod.LOGGER.info("Bed left ({}): the passage is {} from where it stands", name,
                                    line.getType() == net.minecraft.util.hit.HitResult.Type.MISS ? "SEEN" : "out of sight");
                        }
                    } else {
                        // Its cell in the rock, closed all round; the intruder's opens on the pocket's own.
                        BlockPos cell = o.add(which == Case.NEIGHBOUR ? -8 : -1, 0, 0);
                        air(context, cell);
                        zombie[0] = FixtureGround.hostile(context, EntityType.ZOMBIE, context.getRelative(Vec3d.ofBottomCenter(cell)));
                    }
                    KindredMod.LOGGER.info("Bed left ({}): woke at {}, its bed's head at {} (from the pocket)", name,
                            player.getBlockPos().subtract(o).toShortString(), stood[0].subtract(o).toShortString());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    var player = f.player();
                    if (failed[0] == null && (player == null || !player.isAlive())) fail(name, failed, "The player died in the morning");
                    context.assertTrue(failed[0] == null, failed[0]);
                    boolean carried = player.getInventory().count(Items.WHITE_BED) == 1 && bed(context, o) == null;
                    if (which == Case.INTRUDER) {
                        if (zombie[0].isAlive() && bed(context, o) == null) fail(name, failed, "Its bed taken up with the zombie still in its pocket");
                        context.assertTrue(failed[0] == null, failed[0]);
                        context.assertTrue(++ticks[1] <= MORNING, "The zombie in its pocket not killed within " + MORNING + " ticks");
                        context.assertTrue(!zombie[0].isAlive(), "Waiting for the zombie's end");
                        return;
                    }
                    double away = Math.sqrt(player.getBlockPos().getSquaredDistance(stood[0]));
                    if (!carried && away > LEFT) fail(name, failed, "Left its bed behind: " + String.format(java.util.Locale.ROOT, "%.1f", away)
                            + " away, " + ticks[1] + " ticks into the morning; " + f.runtime.bedChoreForTest(f.id));
                    context.assertTrue(failed[0] == null, failed[0]);
                    context.assertTrue(++ticks[1] <= MORNING, "Its bed not taken up within " + MORNING + " ticks of morning: " + f.runtime.bedChoreForTest(f.id));
                    context.assertTrue(carried, "Waiting for its bed back in its pack");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Bed left ({}): passed, {} ticks into the morning; {}", name, ticks[1], f.runtime.bedChoreForTest(f.id));
                    if (zombie[0] != null) zombie[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: an AI player that wakes hurt and hungry by the bed it carries takes the bed with it before it climbs for
     * food, so a death later doesn't wake it back down there.
     *
     * Technical: F-25c6k8 (a), Hungry above; e40c12 202 Echo and 303 Echo.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "bedLeftHungry", tickLimit = NIGHT + MORNING + 600)
    public void wokenHurtAndHungryItTakesItsBedBeforeItClimbs(TestContext context) {
        morning(context, "Hungry", Case.HUNGRY);
    }

    /**
     * In plain terms: a zombie somewhere behind the rock doesn't stop an AI player in its closed pocket taking its bed up.
     *
     * Technical: F-25c6k8 (a), Neighbour above: the chore's check counts a hostile within 16 through walls.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "bedLeftNeighbour", tickLimit = NIGHT + MORNING + 600)
    public void withAZombieBehindTheRockItStillTakesItsBed(TestContext context) {
        morning(context, "Neighbour", Case.NEIGHBOUR);
    }

    /**
     * In plain terms: with a zombie in its pocket, an AI player fights it before it sees to its bed.
     *
     * Technical: F-25c6k8 (a), Intruder above: a guard, expected to pass on main too.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "bedLeftIntruder", tickLimit = NIGHT + MORNING + 600)
    public void withAZombieInItsPocketItFightsBeforeItsBed(TestContext context) {
        morning(context, "Intruder", Case.INTRUDER);
    }

    /**
     * In plain terms: an opening into its pocket that it hasn't seen, round a corner, doesn't make it leave its bed.
     *
     * Technical: F-25c6k8 (a), Corner above.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "bedLeftCorner", tickLimit = NIGHT + MORNING + 600)
    public void anOpeningItHasNotSeenDoesNotKeepItFromItsBed(TestContext context) {
        morning(context, "Corner", Case.CORNER);
    }
}
