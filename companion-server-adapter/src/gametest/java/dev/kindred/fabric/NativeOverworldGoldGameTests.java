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
import net.minecraft.world.World;

/**
 * In plain terms (F-25c6p8): a player with an iron pickaxe that sees gold ore near its way takes it, smelts it at the
 * furnace it has, and goes through its portal with golden boots on; never hunting for gold, never holding the crossing for
 * it, never putting gold over iron in the Overworld, and never taking its only gold piece off on the way to the portal.
 *
 * Technical: on e40c13 9 of 16 first crossings had four or more gold ore with an open face within 16 of where the player
 * had walked since its iron pickaxe, every one of them below Y 0; none went in with boots on, and nobody wore gold but one
 * player who looted two golden helmets. `WorldKnowledge` noticed no Overworld gold ore. STAGED, F-22c136's crossing (its lit
 * portal, the player stocked for the trip and set five blocks off it, the stronghold goal), plus an iron pickaxe, coal, a
 * furnace and a crafting table carried, and a stone wall 8 blocks past it with gold ore set in its face, in sight.
 * <ul>
 * <li>COUNTED, four gold ore in the wall: it crosses with golden boots worn. Main is to fail at least 7 of 10; the change
 * is to pass at least 19 of 20. Its crossing tick is reported beside main's (the cost, at most 1,800 ticks more).</li>
 * <li>NO GOLD: the wall without gold. It crosses, with no gold step said. At least 19 of 20, and its crossing tick beside
 * COUNTED's on main.</li>
 * <li>SHORT, two gold ore: the crossing is not held for gold; it crosses within the watch. At least 19 of 20.</li>
 * <li>IRON BOOTS, four gold ore, iron boots worn: at the crossing the iron boots are still worn (gold never over iron in
 * the Overworld). At least 19 of 20.</li>
 * <li>KEPT ON, golden boots worn and iron boots carried, no gold ore: at the crossing the golden boots are still worn. At
 * least 19 of 20.</li>
 * <li>COLD (the lead's review, before any counted run of the change): its own furnace beside it, gone out with four raw
 * gold in it (STAGED, marked as one it put down), no gold ore: the crossing is not held by a wait for that gold. It
 * crosses within the watch, at least 19 of 20.</li>
 * </ul>
 */
public final class NativeOverworldGoldGameTests implements FabricGameTest {
    /** The watch, in ticks: the crossing is to come within it. */
    private static final int WATCH = 4800;

    enum Case { COUNTED, NO_GOLD, SHORT, IRON_BOOTS, KEPT_ON, COLD }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "owGoldCounted", tickLimit = 6000)
    public void seeingGoldOreNearItsWayItCrossesWithGoldenBootsOn(TestContext context) { run(context, "Goldwise", Case.COUNTED); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "owGoldNone", tickLimit = 6000)
    public void withNoGoldOreSeenItCrossesAsBefore(TestContext context) { run(context, "Goldless", Case.NO_GOLD); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "owGoldShort", tickLimit = 6000)
    public void withTooLittleGoldTheCrossingIsNotHeld(TestContext context) { run(context, "Goldshort", Case.SHORT); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "owGoldIron", tickLimit = 6000)
    public void ironBootsWornStayOnInTheOverworld(TestContext context) { run(context, "Ironfoot", Case.IRON_BOOTS); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "owGoldCold", tickLimit = 6000)
    public void aFurnaceGoneColdWithItsGoldInItDoesNotHoldTheCrossing(TestContext context) { run(context, "Goldcold", Case.COLD); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "owGoldKept", tickLimit = 6000)
    public void itsGoldenBootsStayOnToTheCrossing(TestContext context) { run(context, "Goldfoot", Case.KEPT_ON); }

    private static void run(TestContext context, String name, Case kase) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 5600);
        int[] ticks = {0}, crossedAt = {-1};
        String[] feetAtCross = {"-"}, last = {""};
        boolean[] said = {false};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    stage(context, kase == Case.COUNTED || kase == Case.IRON_BOOTS ? 4 : kase == Case.SHORT ? 2 : 0);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    inventory.setStack(2, new ItemStack(Items.IRON_PICKAXE));
                    inventory.setStack(5, new ItemStack(Items.COAL, 8));
                    // Its own furnace and table, carried (amended before any counted run of the change: the smelt and the
                    // craft use only the workstations it put down itself, as a player's own).
                    inventory.setStack(7, new ItemStack(Items.FURNACE));
                    inventory.setStack(8, new ItemStack(Items.CRAFTING_TABLE));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    if (kase == Case.IRON_BOOTS) player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    if (kase == Case.KEPT_ON) {
                        player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
                        inventory.setStack(6, new ItemStack(Items.IRON_BOOTS));
                    }
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    if (kase == Case.COLD) {
                        // COLD: its own furnace beside it, gone out with four raw gold still in it (STAGED, marked its own as a
                        // furnace it put down is); no fuel in it, nothing burning.
                        BlockPos furnace = context.getAbsolutePos(new BlockPos(7, 2, 9));
                        context.getWorld().setBlockState(furnace, Blocks.FURNACE.getDefaultState());
                        if (context.getWorld().getBlockEntity(furnace) instanceof net.minecraft.block.entity.AbstractFurnaceBlockEntity block)
                            block.setStack(0, new ItemStack(Items.RAW_GOLD, 4));
                        f.runtime.campaignForTest(f.id).placedWorkstation(furnace);
                    }
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0]) && steps.length() < 1500) {
                        last[0] = progress;
                        steps.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    if (crossedAt[0] < 0 && player.getServerWorld().getRegistryKey() == World.NETHER) {
                        crossedAt[0] = ticks[0];
                        feetAtCross[0] = net.minecraft.registry.Registries.ITEM.getId(player.getEquippedStack(EquipmentSlot.FEET).getItem()).getPath();
                    }
                    context.assertTrue(crossedAt[0] >= 0 || ticks[0] >= WATCH, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    boolean pass = switch (kase) {
                        case COUNTED -> crossedAt[0] >= 0 && feetAtCross[0].equals("golden_boots");
                        case NO_GOLD, SHORT, COLD -> crossedAt[0] >= 0;
                        case IRON_BOOTS -> crossedAt[0] >= 0 && feetAtCross[0].equals("iron_boots");
                        case KEPT_ON -> crossedAt[0] >= 0 && feetAtCross[0].equals("golden_boots");
                    };
                    String done = "crossed @" + crossedAt[0] + " with " + feetAtCross[0] + " on its feet; its steps:" + steps;
                    if (!said[0]) KindredMod.LOGGER.info("{} F-25c6p8 {}: {}; {}", name, kase, pass ? "PASS" : "FAIL", done);
                    said[0] = true;
                    // Counted across runs from the line above (the lead's bars); asserted here only what every run must show.
                    if (kase != Case.COUNTED) context.assertTrue(pass, kase + ": " + done);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * STAGED: past the portal's floor, stone floor x 0 to 7, z 8 to 10 at y 1, open above; a stone wall at z 11, y 1 to 5,
     * with {@code gold} gold ore set in its face toward the open ground, in sight from where the player stands.
     */
    private static void stage(TestContext context, int gold) {
        var world = context.getWorld();
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(0, -1, 8)), context.getAbsolutePos(new BlockPos(7, 7, 12)));
        for (int x = 0; x <= 7; x++) {
            // Two courses of stone under the floor and the wall: in a world there is rock there, not the harness's air
            // under the plot, which a player digging at the wall's foot dropped through (count 2's two failures).
            for (int z = 8; z <= 11; z++) for (int y = -1; y <= 0; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.STONE.getDefaultState());
            for (int z = 8; z <= 10; z++) {
                world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.STONE.getDefaultState());
                for (int y = 2; y <= 7; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
            }
            for (int y = 1; y <= 5; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, 11)), Blocks.STONE.getDefaultState());
        }
        BlockPos[] ores = {new BlockPos(1, 2, 11), new BlockPos(3, 3, 11), new BlockPos(5, 2, 11), new BlockPos(6, 3, 11)};
        for (int i = 0; i < gold; i++) world.setBlockState(context.getAbsolutePos(ores[i]), Blocks.GOLD_ORE.getDefaultState());
    }
}
