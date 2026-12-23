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

    private static void run(TestContext context, String name, int down, boolean roofed) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        MobEntity[] foe = new MobEntity[1];
        BlockPos[] p = new BlockPos[1];
        int[] n = {0, -1}; // Ticks; the first in which the player had struck it.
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
                    context.assertTrue(n[1] >= 0 || n[0] >= WITHIN, "Not struck yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Low foe {}: first struck at tick {} of {}", name, n[1], n[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    FixtureGround.restore(context);
                    context.assertTrue(n[1] >= 0, "Never struck in " + n[0] + " ticks");
                })
                .completeIfSuccessful();
    }
}
