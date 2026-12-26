package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** F-25c4eu: a column of bubbles that pulls down on magma, as the lake at 20, 1, 37 on seed 8675309 had. All STAGED. */
public final class NativeBubbleColumnGameTests implements FabricGameTest {
    private static final int R = 9, DEEP = 20;

    /**
     * STAGED as e40c13's 8675309 Echo and Kindred were: in a lake {@value #DEEP} deep, in the column four under its top, the shore
     * eight blocks off. On dry ground within 500 ticks, and never hurt: it left the column before the magma.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bubbleColumn", tickLimit = 1200)
    public void caughtInAColumnThatPullsDownItGoesOutToTheSideAndAshore(TestContext context) {
        run(context, "Caught", false, 500);
    }

    /**
     * STAGED as the same Kindred was at its second death there: on the shore, what it died with at the column's foot. It leaves
     * it there: alive and unhurt 900 ticks on, never in the column.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bubbleItems", tickLimit = 1600)
    public void itsThingsAtTheFootOfAColumnThatPullsDownAreLeft(TestContext context) {
        run(context, "Items", true, 900);
    }

    private static void run(TestContext context, String name, boolean items, int limit) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 700);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40)); // The column's foot, over the magma.
        int[] n = new int[2];
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Bather"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, o.add(-R, -3, -R), o.add(R, DEEP + 8, R));
                    FixtureGround.simulated(context, o.add(-R, -3, -R), o.add(R, -3, R));
                    for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -3; y <= DEEP + 8; y++) {
                        boolean lake = Math.abs(x) <= 7 && Math.abs(z) <= 7 && y >= 0;
                        // Shut in by obsidian to three over the shore: no walk off the scene's own edge, thirty over the ground.
                        boolean wall = (Math.abs(x) == R || Math.abs(z) == R) && y <= DEEP + 3;
                        world.setBlockState(o.add(x, y, z), (wall ? Blocks.OBSIDIAN : y > DEEP ? Blocks.AIR : lake ? Blocks.WATER : Blocks.STONE).getDefaultState());
                    }
                    world.setBlockState(o.down(), Blocks.MAGMA_BLOCK.getDefaultState());
                    world.setTimeOfDay(6000);
                })
                .createAndAdd(() -> context.assertTrue(NativeNavigatorBubbles.down(context.getWorld().getBlockState(o.up(DEEP))), "The bubbles not up yet"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.setAir(player.getMaxAir());
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos at = items ? o.add(-8, DEEP + 1, 0) : o.up(DEEP - 4);
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    if (items) for (var item : new net.minecraft.item.Item[] {Items.IRON_PICKAXE, Items.STICK, Items.IRON_INGOT}) {
                        var drop = new ItemEntity(world, o.getX() + 0.5, o.getY() + 0.2, o.getZ() + 0.5, new ItemStack(item, item == Items.STICK ? 11 : 1), 0, 0, 0);
                        drop.setNeverDespawn();
                        world.spawnEntity(drop);
                    }
                })
                .createAndAdd(() -> {
                    if (!items) context.assertTrue(f.player().isTouchingWater() && !f.player().isOnGround(), "In the column");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    if (!items) return;
                    var campaign = f.runtime.campaignForTest(f.id);
                    context.assertTrue(campaign != null, "Its goal not begun yet");
                    campaign.died(o, context.getWorld(), context.getWorld().getServer().getTicks(), false);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead() && player.getBlockPos().isWithinDistance(o, 60), "It died, or woke elsewhere: " + seen);
                    var bots = f.runtime.panelBots(Actor.console());
                    if (n[0]++ % 40 == 0) seen.append(n[0]).append(": ").append(bots.isEmpty() ? "" : bots.getFirst().goalProgress()).append(" @ ")
                            .append(player.getBlockPos().subtract(o).toShortString()).append(" air ").append(player.getAir()).append(" health ").append((int) player.getHealth()).append("; ");
                    context.assertTrue(player.getHealth() >= 20, "Hurt, health " + player.getHealth() + ": " + seen);
                    if (items) {
                        context.assertTrue(!NativeNavigatorBubbles.down(context.getWorld().getBlockState(player.getBlockPos())), "In the column after its things: " + seen);
                        context.assertTrue(n[0] >= limit, "Watching");
                        return;
                    }
                    context.assertTrue(n[0] <= limit, "Still in the water after " + limit + " ticks: " + seen);
                    context.assertTrue(player.isOnGround() && !player.isTouchingWater(), "In the water");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("F-25c4eu {}: passed at {} ticks, at {}", name, n[0], f.player().getBlockPos().subtract(o).toShortString());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** The fixture's own reading of such a column, the same on main and the branch. */
    private static final class NativeNavigatorBubbles {
        static boolean down(net.minecraft.block.BlockState state) {
            return state.isOf(Blocks.BUBBLE_COLUMN) && state.get(net.minecraft.block.BubbleColumnBlock.DRAG);
        }
    }
}
