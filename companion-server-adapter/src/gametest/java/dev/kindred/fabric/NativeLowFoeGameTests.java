package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a silverfish sits low in the player's own stair. The player gets down to it and strikes it, and does not stand
 * over it hopping.
 *
 * Technical: F-25c4fb, STAGED: a box of obsidian with a two-high passage cut in it, the player at the lip of a drop in its floor
 * with a stone sword and full health, a silverfish in the drop that does not move, set on the player. As {@code Waynear}'s was in
 * #917's CI: two blocks off by the feet, in plain sight, and never struck in 21 fights.
 */
public final class NativeLowFoeGameTests implements FabricGameTest {
    /** The time it has to strike it once the fight has begun. */
    private static final int WITHIN = 300;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowFoeTwoRoofed", tickLimit = 1_200)
    public void twoDownUnderALowRoofItIsStruck(TestContext context) { run(context, "Lowtwo", 2, true); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowFoeTwoOpen", tickLimit = 1_200)
    public void twoDownWithRoomToJumpItIsStruck(TestContext context) { run(context, "Hightwo", 2, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowFoeOneRoofed", tickLimit = 1_200)
    public void oneDownUnderALowRoofItIsStruck(TestContext context) { run(context, "Lowone", 1, true); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowFoeOneOpen", tickLimit = 1_200)
    public void oneDownWithRoomToJumpItIsStruck(TestContext context) { run(context, "Highone", 1, false); }

    /**
     * The lead's guard: the same silverfish two down under a low roof, lava in the cell past it. The player is not to end in the
     * lava for it: not in it, not alight and unhurt over {@link #WITHIN} ticks. Whether it strikes the silverfish is only told.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowFoeLava", tickLimit = 1_200)
    public void twoDownWithLavaPastItItKeepsOutOfTheLava(TestContext context) { run(context, "Lowlava", 2, true, true); }

    /** The lead's other guard: a zombie on level ground is still struck with a critical, and dead in no more time than on main. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowFoeLevel", tickLimit = 1_600)
    public void onLevelGroundAZombieIsStruckWithACriticalAsBefore(TestContext context) {
        String name = "Levelfoe";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        MobEntity[] foe = new MobEntity[1];
        int[] n = {0, -1, 0, 0}; // Ticks; the first in which it was hurt by the player; hurts seen; of those with the player falling.
        float[] health = {20};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(18_000);
                    BlockPos o = f.player().getBlockPos().toImmutable();
                    FixtureGround.keep(context, o.add(-5, -1, -5), o.add(5, 5, 5));
                    for (BlockPos at : BlockPos.iterate(o.add(-5, -1, -5), o.add(5, 5, 5))) {
                        boolean shell = Math.abs(at.getX() - o.getX()) == 5 || Math.abs(at.getZ() - o.getZ()) == 5 || at.getY() == o.getY() - 1 || at.getY() == o.getY() + 5;
                        world.setBlockState(at, (shell ? Blocks.OBSIDIAN : Blocks.AIR).getDefaultState(), 2);
                    }
                    for (int x : new int[] {-4, 4}) for (int z : new int[] {-4, 4}) world.setBlockState(o.add(x, 0, z), Blocks.TORCH.getDefaultState(), 2);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() - 1.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    foe[0] = EntityType.ZOMBIE.create(world);
                    ((net.minecraft.entity.mob.ZombieEntity) foe[0]).setBaby(false);
                    foe[0].refreshPositionAndAngles(o.getX() + 3.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    foe[0].setPersistent();
                    foe[0].setTarget(player);
                    world.spawnEntity(foe[0]);
                    health[0] = foe[0].getHealth();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    n[0]++;
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "Alive after " + n[0] + " ticks");
                    if (foe[0].getHealth() < health[0] - 0.01f) {
                        n[2]++;
                        // A stone sword's full blow is 5, less a zombie's armour; a critical half as much again.
                        if (health[0] - foe[0].getHealth() > 5.5f || foe[0].getHealth() <= 0) n[3]++;
                        if (n[1] < 0) n[1] = n[0];
                    }
                    health[0] = foe[0].getHealth();
                    context.assertTrue(!foe[0].isAlive() || n[0] >= 1_000, "The zombie still up");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Low foe {}: first struck at tick {}, dead {} at tick {}, {} blows, {} of them critical or the last; health {}", name, n[1],
                            !foe[0].isAlive(), n[0], n[2], n[3], f.player().getHealth());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    FixtureGround.restore(context);
                    context.assertTrue(!foe[0].isAlive(), "The zombie dead in " + n[0] + " ticks");
                    context.assertTrue(n[3] >= 2, "Struck with a critical: " + n[2] + " blows, " + n[3] + " critical or the last");
                })
                .completeIfSuccessful();
    }

    private static void run(TestContext context, String name, int down, boolean roofed) { run(context, name, down, roofed, false); }

    private static void run(TestContext context, String name, int down, boolean roofed, boolean lava) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        MobEntity[] foe = new MobEntity[1];
        BlockPos[] p = new BlockPos[1];
        int[] n = {0, -1, 0}; // Ticks; the first in which the player had struck it; ticks in lava or alight.
        float[] least = {20};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    p[0] = f.player().getBlockPos().up(4).toImmutable();
                    FixtureGround.keep(context, p[0].add(-4, -4, -4), p[0].add(5, 6, 4));
                    for (BlockPos at : BlockPos.iterate(p[0].add(-4, -4, -4), p[0].add(5, 6, 4))) world.setBlockState(at, Blocks.OBSIDIAN.getDefaultState(), 2);
                    // The passage, two high or five; at its east end the drop.
                    for (int x = -3; x <= 1; x++) for (int y = 0; y <= (roofed ? 1 : 4); y++) world.setBlockState(p[0].add(x, y, 0), Blocks.AIR.getDefaultState(), 2);
                    for (int y = -down; y < 0; y++) world.setBlockState(p[0].add(1, y, 0), Blocks.AIR.getDefaultState(), 2);
                    if (lava) {
                        // Past the silverfish the floor is lava, level with the floor it stands on, so it doesn't run over it.
                        for (int y = -down; y <= 1; y++) world.setBlockState(p[0].add(2, y, 0), Blocks.AIR.getDefaultState(), 2);
                        world.setBlockState(p[0].add(2, -down - 1, 0), Blocks.LAVA.getDefaultState(), 2);
                    }
                    world.setBlockState(p[0].add(-3, 0, 0), Blocks.TORCH.getDefaultState(), 2);
                    var player = f.player();
                    player.refreshPositionAndAngles(p[0].getX() + 0.9, p[0].getY(), p[0].getZ() + 0.5, -90, 30);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    foe[0] = EntityType.SILVERFISH.create(world);
                    foe[0].refreshPositionAndAngles(p[0].getX() + 1.35, p[0].getY() - down, p[0].getZ() + 0.5, 90, 0);
                    foe[0].setAiDisabled(true);
                    foe[0].setPersistent();
                    foe[0].setTarget(player);
                    world.spawnEntity(foe[0]);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    n[0]++;
                    var player = f.player();
                    if (n[0] % 40 == 1) KindredMod.LOGGER.info("Low foe {}: tick {}, {} off, eyes to its box {}, seen {}, at {}", name, n[0],
                            String.format(java.util.Locale.ROOT, "%.2f", player.distanceTo(foe[0])),
                            String.format(java.util.Locale.ROOT, "%.2f", Math.sqrt(foe[0].getBoundingBox().squaredMagnitude(player.getEyePos()))), player.canSee(foe[0]),
                            player.getPos().subtract(p[0].getX(), p[0].getY(), p[0].getZ()));
                    if (n[1] < 0 && foe[0].getAttacker() == player) n[1] = n[0];
                    if (player.isInLava() || player.isOnFire()) n[2]++;
                    least[0] = Math.min(least[0], player.getHealth());
                    context.assertTrue(n[1] >= 0 && !lava || n[0] >= WITHIN, "Not struck yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Low foe {}: first struck at tick {} of {}; {} ticks in lava or alight, least health {}", name, n[1], n[0], n[2], least[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    FixtureGround.restore(context);
                    if (lava) context.assertTrue(n[2] == 0 && least[0] >= 20, "Out of the lava and unhurt: " + n[2] + " ticks in it or alight, least health " + least[0]);
                    else context.assertTrue(n[1] >= 0, "Never struck in " + n[0] + " ticks");
                })
                .completeIfSuccessful();
    }
}
