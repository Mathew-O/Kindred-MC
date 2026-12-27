package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * Steps up a player has climbed before are steps up again, however often it is back at the bottom (F-25c6k23).
 *
 * <p>STAGED: a pit in obsidian that its stone pickaxe cannot dig, roofed and lit, with two open flights of three steps up from one
 * foot; every step of its plan refused, so it climbs "to find another way". Each time it has come out at the top the test
 * sets it back at the foot, as the walk toward its portal took 505 Echo back down in e40c14.
 */
public final class NativePitFootGameTests implements FabricGameTest {
    /** How often it is at the foot, how long it may take to leave it (the lead's), and how long at most it may stand there at all. */
    private static final int TIMES = 5, OFF_IN = 100, AT_FOOT_MOST = 200;
    private static final int TOP = 3;
    private static final String CLIMB = "Climb to find another way";

    /**
     * In plain terms: a player at the bottom of its own pit, open steps on two sides, climbs out, and does so again each time it is
     * back at the bottom. It does not stand there because it has used those steps before.
     *
     * Technical: F-25c6k23, from e40c14: 505 Echo stood at one such foot 146 times, 104 minutes, both steps up set aside as "a dead
     * end: do not step back down into it" for having been climbed from.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "pitFoot", tickLimit = 3_600)
    public void backAtTheFootOfItsPitItClimbsOutAgainEveryTime(TestContext context) {
        String name = "Pitfoot";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] p = new BlockPos[1];
        long[] laid = new long[1];
        long[] at = {-1, -1}; // At the foot since; out at the top since.
        int[] times = new int[1], worst = new int[1];
        String[] bad = new String[1];
        boolean[] begun = new boolean[1];
        context.runAtEveryTick(() -> {
            // Looked at from the first of its climbs "to find another way".
            if (begun[0] && f.runtime.campaignForTest(f.id).peek().filter(t -> t.label().startsWith(CLIMB)).isPresent()) {
                begun[0] = false;
                at[0] = context.getTick();
            }
            if (p[0] == null || f.player() == null || at[0] < 0 && at[1] < 0 || bad[0] != null || times[0] >= TIMES) return;
            var feet = f.player().getBlockPos();
            long now = context.getTick();
            if (at[0] >= 0) {
                int here = (int) (now - at[0]);
                if (feet.equals(p[0])) {
                    worst[0] = Math.max(worst[0], here);
                    if (here > AT_FOOT_MOST) bad[0] = "At the foot " + here + " ticks, time " + (times[0] + 1) + " of " + TIMES;
                }
                if (f.player().isOnGround() && feet.getY() >= p[0].getY() + TOP) {
                    KindredMod.LOGGER.info("Pit foot {}: time {}, at the top after {} ticks", name, times[0] + 1, here);
                    at[0] = -1;
                    at[1] = now;
                    times[0]++;
                } else if (here > OFF_IN + 300) bad[0] = "Not at the top in " + here + " ticks, time " + (times[0] + 1) + ", at " + feet.subtract(p[0]).toShortString();
            } else if (now - at[1] >= 20) {
                f.player().refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, 0, 0);
                at[0] = now;
                at[1] = -1;
            }
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    p[0] = f.player().getBlockPos().toImmutable();
                    ground(context, p[0]);
                    var player = f.player();
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, 0, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    var held = new ItemStack[] {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STONE_PICKAXE),
                            new ItemStack(Items.BREAD, 32), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.FURNACE), new ItemStack(Items.CRAFTING_TABLE),
                            new ItemStack(Items.STICK, 32), new ItemStack(Items.COAL, 32), new ItemStack(Items.TORCH, 32), new ItemStack(Items.STONE_AXE),
                            new ItemStack(Items.STONE_SHOVEL), new ItemStack(Items.SHIELD), new ItemStack(Items.OAK_PLANKS, 32), new ItemStack(Items.RED_BED)};
                    for (int i = 0; i < held.length; i++) inventory.setStack(i, held[i]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    laid[0] = context.getTick();
                })
                .createAndAdd(() -> FixtureGround.roofed(context, f.player().getBlockPos().up(), laid[0]))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    begun[0] = true;
                })
                .createAndAdd(() -> {
                    if (bad[0] != null) throw new net.minecraft.test.GameTestException(bad[0] + ": " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    context.assertTrue(times[0] >= TIMES, "Out " + times[0] + " of " + TIMES + " times");
                    KindredMod.LOGGER.info("Pit foot {}: out {} times, at the foot at most {} ticks", name, times[0], worst[0]);
                    if (worst[0] > OFF_IN) throw new net.minecraft.test.GameTestException("Off the foot only after " + worst[0] + " ticks");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Obsidian, the foot at {@code p}, and from it a flight west and a flight north, each step a block up, open three high. */
    private static void ground(TestContext context, BlockPos p) {
        var world = context.getWorld();
        FixtureGround.keep(context, p.add(-5, -2, -5), p.add(5, 9, 5));
        for (BlockPos at : BlockPos.iterate(p.add(-5, -2, -5), p.add(5, 9, 5))) world.setBlockState(at, Blocks.OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS);
        for (int k = 0; k <= TOP; k++) for (int y = k; y <= k + 3; y++) {
            world.setBlockState(p.add(-k, y, 0), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(p.add(0, y, -k), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        world.setBlockState(p.add(-4, TOP, 0), Blocks.GLOWSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(p.add(0, TOP, -4), Blocks.GLOWSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(p.add(0, 0, 1), Blocks.GLOWSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
    }
}
