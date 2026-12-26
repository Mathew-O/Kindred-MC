package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * F-22c130: a tunnel in a pocket whose walls all stand over a drop. In plain terms: dug into a little room on a thin floor
 * over a cave, a player looking for iron does not walk round the room's four cells for ever.
 *
 * Technical: on E-40 iteration 31 (`e40a31r-0f30534`, 8675309, replay Echo-12380) Echo stood in a 2 by 2 pocket at 16..17,
 * 42, 69..70, on a floor one block thick over a cave. Each wall round it stood over three blocks of air, so the tunnel
 * refused it ("a drop ahead"); its advance walked the pocket's own dug cells again for a face beyond them it would not dig
 * (`Digger.diggableFaceAhead` looked for a drop under the cells on the way, never under the face). For 38 seconds about ten
 * "Tunnel past liquid toward iron: advance" a second came back done, each a step across one cell's face, nothing broken.
 * Staged: stone, the pocket, its floor, the air under every wall, the cave lit so nothing spawns, the morning held, and its
 * kit as though made by the iron stage. Each test fails if it steps between the pocket's cells more than {@link #ROUNDS}
 * times while every wall still stands.
 */
public final class NativeTunnelPocketGameTests implements FabricGameTest {
    /** Steps between the pocket's own cells allowed with every wall standing: twice round it, and some. */
    private static final int ROUNDS = 12;

    /** Its own goal from the pocket: branch mining for iron, as Echo's tunnel for iron was. */
    @GameTest(templateName = FixtureGround.WIDE, batchId = "tunnelPocket", tickLimit = 2000)
    public void inAPocketWhoseWallsAllStandOverADropItDoesNotWalkItsCellsRoundForEver(TestContext context) {
        watch(context, "Pocketed", false);
    }

    /**
     * The watchdog's move elsewhere begun in the pocket, toward a place nine blocks east across the drop (its dig toward
     * elsewhere, `tunnelStraight`, one way, the tunnel's own advance under it): the move neither walks the pocket round nor
     * ends with it still in the pocket. A move's empty tunnel goes on to "make a way elsewhere" or a climb, as on main.
     */
    @GameTest(templateName = FixtureGround.WIDE, batchId = "tunnelPocketMove", tickLimit = 2000)
    public void movedElsewhereFromAPocketWhoseWallsStandOverADropItDoesNotWalkItsCellsRound(TestContext context) {
        watch(context, "Moved", true);
    }

    private static void watch(TestContext context, String name, boolean move) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1900);
        BlockPos o = context.getAbsolutePos(new BlockPos(60, 26, 60));
        List<BlockPos> pocket = List.of(o, o.add(1, 0, 0), o.add(0, 0, 1), o.add(1, 0, 1));
        int[] steps = {0};
        long[] start = {0};
        BlockPos[] last = {null};
        String[] seen = {""};
        boolean[] moving = {false};
        long[] moved = {-1, -1};
        var never = new KeptLimit();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> stage(context, f, o))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "In its pocket"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    start[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (!move) return;
                    context.assertFalse(f.runtime.panelBots(Actor.console()).getFirst().goalProgress().isEmpty(), "Planned");
                    // Its campaign has had a turn (F-22c183): a move begun before its first has its clock from tick 0, and ended at once where
                    // the test ran later than the watchdog's spell into the server's time, with no step of it taken.
                    context.assertTrue(f.runtime.campaignForTest(f.id).lastTickForTest() > 0, "Its campaign's first turn");
                    moved[0] = context.getTick();
                    moved[1] = f.runtime.campaignForTest(f.id).lastTickForTest();
                    f.runtime.campaignForTest(f.id).relocateForTest(o.add(9, 0, 0));
                    moving[0] = true;
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    var bots = f.runtime.panelBots(Actor.console());
                    context.assertTrue(!bots.isEmpty() && f.player() != null && f.player().isAlive(), "Its panel and body");
                    String progress = bots.getFirst().goalProgress();
                    if (!progress.equals(seen[0]) && seen[0].length() < 600) seen[0] += " | " + progress;
                    BlockPos feet = f.player().getBlockPos();
                    boolean walls = true;
                    for (int x = -1; x <= 2; x++) for (int z = -1; z <= 2; z++) {
                        if (x >= 0 && x <= 1 && z >= 0 && z <= 1) continue;
                        if (!world.getBlockState(o.add(x, 0, z)).isOf(Blocks.STONE)) walls = false;
                    }
                    if (walls && pocket.contains(feet) && last[0] != null && !feet.equals(last[0])) steps[0]++;
                    last[0] = feet;
                    context.assertTrue(steps[0] <= ROUNDS, "Round its pocket's cells " + steps[0] + " times, every wall standing, in "
                            + (context.getTick() - start[0]) + " ticks; at " + feet.toShortString() + ";" + seen[0]);
                    // The move ended (reached, timed out or given up) with it still in the pocket and every wall standing: stuck.
                    if (move && moving[0] && !f.runtime.campaignForTest(f.id).relocatingForTest()) {
                        moving[0] = false;
                        KindredMod.LOGGER.info("Tunnel pocket: its move ended {} ticks after it began, its campaign's clock at {} then, in the pocket {}, every wall standing {}",
                                context.getTick() - moved[0], moved[1], pocket.contains(feet), walls);
                        // Kept: asserted plainly it failed the one try it was asked at, and the next passed (F-22c182).
                        never.holds(context, !(walls && pocket.contains(feet)), "Its move ended in the pocket, every wall standing;" + seen[0]);
                    }
                    never.still(context);
                    context.assertTrue(context.getTick() - start[0] >= 1500, "Watching: " + steps[0] + " steps round the pocket; " + progress);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Tunnel pocket{}: {} steps round its cells with every wall standing in 1500 ticks; at {};{}",
                            move ? " (moved elsewhere)" : "", steps[0], f.player().getBlockPos().subtract(o).toShortString(), seen[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Stone; the 2 by 2 pocket two high on a floor one block thick; air under every wall round it and under the floor. */
    private static void stage(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos o) {
        var world = context.getWorld();
        world.setTimeOfDay(1000);
        FixtureGround.keep(context, o.add(-10, -6, -10), o.add(11, 5, 11));
        FixtureGround.simulated(context, o.add(-10, 0, -10), o.add(11, 0, 11));
        for (int x = -10; x <= 11; x++) for (int z = -10; z <= 11; z++) for (int y = -6; y <= 5; y++) {
            boolean room = x >= 0 && x <= 1 && z >= 0 && z <= 1;
            boolean ring = !room && x >= -1 && x <= 2 && z >= -1 && z <= 2;
            boolean air = room && (y == 0 || y == 1) || ring && y >= -4 && y <= -1 || room && y >= -4 && y <= -2;
            boolean lamp = (ring || room) && y == -5;
            world.setBlockState(o.add(x, y, z), air ? Blocks.AIR.getDefaultState()
                    : lamp ? Blocks.GLOWSTONE.getDefaultState() : Blocks.STONE.getDefaultState());
        }
        var player = f.player();
        player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
        player.setVelocity(Vec3d.ZERO);
        var inventory = player.getInventory();
        inventory.clear();
        for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
        inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
        inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
        inventory.setStack(2, new ItemStack(Items.BREAD, 16));
        inventory.setStack(3, new ItemStack(Items.TORCH, 32));
        inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 32));
        inventory.setStack(5, new ItemStack(Items.CRAFTING_TABLE));
        inventory.setStack(6, new ItemStack(Items.FURNACE));
        inventory.setStack(7, new ItemStack(Items.COAL, 8));
        inventory.setStack(8, new ItemStack(Items.STONE_PICKAXE));
        inventory.setStack(9, new ItemStack(Items.STICK, 8));
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }
}
