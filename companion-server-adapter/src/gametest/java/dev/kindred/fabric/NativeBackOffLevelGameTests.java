package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * A back-off goes along the ground, whatever the height of the mob it is from: with one nearly overhead it is not a walk to
 * where the player already stands (F-25c4ev).
 *
 * <p>STAGED: a lit stone hall, the player with nothing in hand; a zombie in a cage of iron bars it cannot leave, set on the
 * player.
 */
public final class NativeBackOffLevelGameTests implements FabricGameTest {
    /** The time looked at once the first back-off is given, and how many of them may end where they began in it. */
    private static final int WINDOW = 600, IN_PLACE_MOST = 5;

    /**
     * In plain terms: a zombie is penned nearly over the player's head. The player moves off from under it, or finds something
     * else to do. It does not "back off" to its own feet over and over.
     *
     * Technical: F-25c4ev, from 101 in E-40's iteration 13: Echo backed off from a spider 3,268 times running and 1,698 more,
     * unhurt, each walk done in the tick it was given. The way off kept the height between them, so with the mob four up and
     * one aside its end was within the walk's own range of three.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffOverhead", tickLimit = 2_000)
    public void fromAMobNearlyOverheadItGoesAlongTheGround(TestContext context) {
        play(context, "Under", new BlockPos(1, 4, 0));
    }

    /**
     * In plain terms: the same in a hole a block wide, with nowhere to go. It says so and does something else.
     *
     * Technical: F-25c4ev: Echo's own ground, near enough, the bottom of its climb: the walk off is refused, once every 100 ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffShaft", tickLimit = 2_000)
    public void inAHoleUnderAMobItDoesNotBackOffToItsOwnFeet(TestContext context) {
        play(context, "Shaft", null);
    }

    /**
     * In plain terms: the zombie is penned nearly under the player's feet, seen through glass. The player moves off.
     *
     * Technical: F-25c4ev, the lead's second case: the way off's height upward this time.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffBelow", tickLimit = 2_000)
    public void fromAMobNearlyBelowItGoesAlongTheGround(TestContext context) {
        play(context, "Above", new BlockPos(1, -4, 0));
    }

    /**
     * In plain terms: the guard. The zombie is penned on the player's own level: it backs off as it always has.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffLevel", tickLimit = 2_000)
    public void fromAMobOnItsOwnLevelItBacksOffAsBefore(TestContext context) {
        play(context, "Level", new BlockPos(4, 0, 0));
    }

    private static void play(TestContext context, String name, BlockPos pen) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] p = new BlockPos[1];
        ZombieEntity[] zombie = new ZombieEntity[1];
        long[] first = {-1};
        int[] inPlace = new int[1], seen = new int[1];
        double[] farthest = new double[1];
        net.minecraft.util.math.Vec3d[] from = new net.minecraft.util.math.Vec3d[1];
        context.runAtEveryTick(() -> {
            if (p[0] == null || f.player() == null || zombie[0] == null || first[0] >= 0 && context.getTick() - first[0] > WINDOW) return;
            var done = f.runtime.campaignForTest(f.id).completedForTest();
            long backs = done.stream().filter(l -> l.startsWith("Back off")).count();
            var at = f.player().getPos();
            boolean backing = f.runtime.campaignForTest(f.id).peek().filter(t -> t.label().startsWith("Back off")).isPresent();
            if (first[0] < 0 && (backing || backs > 0)) first[0] = context.getTick();
            if (backs > seen[0]) {
                // Two in one tick, or one begun and done where the player was as it was given.
                if (from[0] == null || Math.hypot(at.x - from[0].x, at.z - from[0].z) < 1) inPlace[0] += (int) (backs - seen[0]);
                seen[0] = (int) backs;
                from[0] = null;
            }
            if (backing && from[0] == null) from[0] = at;
            if (!backing) from[0] = null;
            farthest[0] = Math.max(farthest[0], Math.hypot(at.x - p[0].getX() - 0.5, at.z - p[0].getZ() - 0.5));
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    // With the zombie below, the player stands on a floor four up.
                    p[0] = f.player().getBlockPos().up(pen != null && pen.getY() < 0 ? 4 : 0).toImmutable();
                    BlockPos at = pen == null ? new BlockPos(1, 4, 0) : pen;
                    ground(context, p[0], at, pen == null);
                    var player = f.player();
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    player.getInventory().clear();
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    zombie[0] = EntityType.ZOMBIE.create(context.getWorld());
                    zombie[0].refreshPositionAndAngles(p[0].getX() + at.getX() + 0.5, p[0].getY() + at.getY(), p[0].getZ() + at.getZ() + 0.5, 90, 0);
                    zombie[0].setBaby(false);
                    zombie[0].setPersistent();
                    zombie[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    context.getWorld().spawnEntity(zombie[0]);
                    zombie[0].setTarget(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(first[0] >= 0, "A back-off given: " + f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress());
                    context.assertTrue(context.getTick() - first[0] > WINDOW, "The time after it");
                    KindredMod.LOGGER.info("Back-off level {}: {} back-off(s) done in {} ticks, {} of them where it stood; at most {} from where it began, health {}", name,
                            seen[0], WINDOW, inPlace[0], String.format(java.util.Locale.ROOT, "%.1f", farthest[0]), f.player().getHealth());
                    int work = (int) f.runtime.campaignForTest(f.id).completedForTest().stream()
                            .filter(l -> !PortalRunCampaign.combatTask(new PortalRunCampaign.Task("", java.util.Map.of(), l)) && !l.startsWith("Hole up")).count();
                    if (pen == null) KindredMod.LOGGER.info("Back-off level {}: {} step(s) of its work done", name, work);
                    if (inPlace[0] > IN_PLACE_MOST) throw new net.minecraft.test.GameTestException(inPlace[0] + " back-offs in " + WINDOW + " ticks ended where they began");
                    if (pen != null && farthest[0] < 3) throw new net.minecraft.test.GameTestException("Never more than " + farthest[0] + " from under it");
                    if (pen == null && work < 1) throw new net.minecraft.test.GameTestException("No step of its work done");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * The hall, eleven by eleven, or with {@code shaft} rock with one cell to stand in up to the pen's height; the pen of bars at
     * {@code pen}. With the pen below, the player's floor is stone with glass over the pen and round it.
     */
    private static void ground(TestContext context, BlockPos p, BlockPos pen, boolean shaft) {
        var world = context.getWorld();
        boolean below = pen.getY() < 0;
        int low = below ? -6 : -2, high = below ? 4 : 7;
        FixtureGround.keep(context, p.add(-5, low, -5), p.add(5, high, 5));
        for (BlockPos at : BlockPos.iterate(p.add(-5, low, -5), p.add(5, high, 5))) {
            int x = at.getX() - p.getX(), y = at.getY() - p.getY(), z = at.getZ() - p.getZ();
            boolean shell = Math.abs(x) == 5 || Math.abs(z) == 5 || y == high || (below ? y < pen.getY() : y < 0);
            boolean floor = below && y == -1, glass = floor && Math.abs(x - pen.getX()) <= 1 && Math.abs(z - pen.getZ()) <= 1;
            boolean rock = shaft && y < 4 && !(x == 0 && z == 0);
            world.setBlockState(at, (rock && !shell ? Blocks.STONE : shell || floor && !glass ? Blocks.OBSIDIAN : glass ? Blocks.GLASS : Blocks.AIR).getDefaultState(), 2);
        }
        for (int x : new int[] {-4, 4}) for (int z : new int[] {-4, 4}) world.setBlockState(p.add(x, shaft ? 4 : 0, z), Blocks.TORCH.getDefaultState());
        BlockPos in = p.add(pen);
        for (int y = 0; y <= 1; y++) for (var side : net.minecraft.util.math.Direction.Type.HORIZONTAL) world.setBlockState(in.up(y).offset(side), Blocks.IRON_BARS.getDefaultState(), 3);
        if (pen.getY() > 0) world.setBlockState(in.down(), Blocks.GLASS.getDefaultState());
        world.setBlockState(in.up(2), Blocks.GLASS.getDefaultState());
    }
}
