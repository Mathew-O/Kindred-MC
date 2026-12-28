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

    /**
     * In plain terms: the same hole, but this zombie can come down it, and the player is already hurt. With no way to back off
     * it still turns to the zombie once that is on it, rather than work on with its back to it.
     *
     * Technical: F-25c4ev's guard, the lead's: after a refused walk no back-off is asked for 100 ticks. The zombie, its own AI on, stands
     * free at the shaft's mouth; its blow a third of its own, the player at 12 health with nothing in hand. Passes with the player alive {@link #WINDOW} ticks after
     * the zombie is first in reach, or the zombie dead. Its line says how long after that the first fight or cover was given.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffShaftFree", tickLimit = 2_400)
    public void inAHoleAMobCanComeDownItTurnsToIt(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = "Comesdown";
        BlockPos[] p = new BlockPos[1];
        ZombieEntity[] zombie = new ZombieEntity[1];
        long[] at = {-1, -1, -1, -1}; // Begun; in reach; a fight or cover given; dead.
        java.util.Set<String> doing = new java.util.LinkedHashSet<>();
        context.runAtEveryTick(() -> {
            if (at[0] < 0 || at[3] >= 0 || f.player() == null) return;
            if (!f.player().isAlive()) { at[3] = context.getTick(); return; }
            String label = f.runtime.campaignForTest(f.id).peek().map(PortalRunCampaign.Task::label).orElse("nothing");
            if (at[1] < 0 && zombie[0].isAlive() && zombie[0].distanceTo(f.player()) <= 3) at[1] = context.getTick();
            if (at[1] < 0) return;
            if (doing.size() < 8) doing.add(label);
            if (at[2] < 0 && (label.startsWith("Fight") || label.startsWith("Take cover") || label.startsWith("Hole up"))) at[2] = context.getTick();
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    p[0] = f.player().getBlockPos().toImmutable();
                    BlockPos stand = new BlockPos(1, 4, 0);
                    ground(context, p[0], stand, true);
                    // No pen: the bars and glass away, the rock under it back.
                    for (int y = 0; y <= 2; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) context.getWorld().setBlockState(p[0].add(1 + x, 4 + y, z), Blocks.AIR.getDefaultState());
                    context.getWorld().setBlockState(p[0].add(1, 3, 0), Blocks.STONE.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    player.getInventory().clear();
                    player.setHealth(12);
                    player.getHungerManager().setFoodLevel(17);
                    zombie[0] = zombie(context, p[0].add(stand), player);
                    // With its whole blow it beats bare fists at 12 health on main too, every time: a weak one, so the fight can be won.
                    zombie[0].getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(1);
                })
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    boolean over = at[3] >= 0 || at[1] >= 0 && (!zombie[0].isAlive() || context.getTick() - at[1] > WINDOW);
                    context.assertTrue(over, at[1] < 0 ? "The zombie in reach" : "The time after it");
                    KindredMod.LOGGER.info("Back-off level {}: {} after the zombie was in reach ({} ticks from the start); turned to it after {}; health {}, the zombie {}; asked: {}", name,
                            at[3] >= 0 ? "DEAD " + (at[1] < 0 ? "before" : at[3] - at[1] + " ticks") : "alive " + (context.getTick() - at[1]) + " ticks", at[1] - at[0],
                            at[2] < 0 ? "never" : String.valueOf(at[2] - at[1]), f.player().getHealth(), zombie[0].isAlive() ? "at " + zombie[0].getHealth() : "dead", doing);
                    if (at[3] >= 0) throw new net.minecraft.test.GameTestException("Killed; asked: " + doing);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static ZombieEntity zombie(TestContext context, BlockPos at, net.minecraft.server.network.ServerPlayerEntity player) {
        ZombieEntity zombie = EntityType.ZOMBIE.create(context.getWorld());
        zombie.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
        zombie.setBaby(false);
        zombie.setPersistent();
        zombie.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        context.getWorld().spawnEntity(zombie);
        zombie.setTarget(player);
        return zombie;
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
                    zombie[0] = zombie(context, p[0].add(at), player);
                })
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> {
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
