package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.route.Digger;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: with no pickaxe and plenty of blocks, a player deep in rock goes up by digging the one block over its head and putting one of
 * its own under its feet, not by punching out a staircase of three blocks a step (F-25c4hg).
 *
 * STAGED: solid rock up to open sky; a pocket three long and two high in it, so that it isn't boxed in; no pickaxe, no way back it knows, no
 * logs; daylight held. {@value #UP} up to the top.
 * <ul>
 * <li>STONE: 101 blocks. On top, alive, within {@value #WITHIN} ticks.</li>
 * <li>DEEPSLATE: the same in deepslate, twice as long by hand. Told: when it is on top, within {@value #LONG}.</li>
 * <li>GRAVEL, WATER: gravel on, or water beside, the column over it at the fourth block. On top alive within {@value #LONG}.</li>
 * <li>NO_BLOCKS: nothing to stand on. PICKAXE: a stone pickaxe besides. The stair as ever: on top within {@value #LONG}, no pillar by hand.</li>
 * <li>FEW: eleven blocks. It keeps eight of them, and stone for a pickaxe among them, at every step.</li>
 * <li>CAVE: the column opens into a wide cave. Out of the rock into it, and no pillar by hand begun in the open.</li>
 * </ul>
 */
public final class NativeHandPillarGameTests implements FabricGameTest {
    static final int UP = 8, WITHIN = 2400, LONG = 7000;

    enum Case { STONE, DEEPSLATE, GRAVEL, WATER, NO_BLOCKS, PICKAXE, FEW, CAVE }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handPillarStone", tickLimit = LONG + 400)
    public void upThroughStoneOnItsOwnBlocks(TestContext context) { run(context, "Stacker", Case.STONE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handPillarDeepslate", tickLimit = LONG + 400)
    public void upThroughDeepslateOnItsOwnBlocks(TestContext context) { run(context, "Slatey", Case.DEEPSLATE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handPillarGravel", tickLimit = LONG + 400)
    public void gravelOverTheColumnDoesNotBuryIt(TestContext context) { run(context, "Graveller", Case.GRAVEL); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handPillarWater", tickLimit = LONG + 400)
    public void waterBesideTheColumnDoesNotDrownIt(TestContext context) { run(context, "Seeper", Case.WATER); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handPillarNone", tickLimit = LONG + 400)
    public void withNothingToStandOnItDigsItsStair(TestContext context) { run(context, "Bagless", Case.NO_BLOCKS); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handPillarPickaxe", tickLimit = LONG + 400)
    public void withAPickaxeItDigsItsStair(TestContext context) { run(context, "Pickman", Case.PICKAXE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handPillarFew", tickLimit = LONG + 400)
    public void withFewBlocksItKeepsSome(TestContext context) { run(context, "Sparing", Case.FEW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handPillarCave", tickLimit = LONG + 400)
    public void whereTheColumnOpensIntoACaveItWalksOn(TestContext context) { run(context, "Caver", Case.CAVE); }

    private static void run(TestContext context, String name, Case kase) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, LONG + 300);
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 6, 40)).toImmutable();
        int[] watched = {0}, waited = {0}, pillars = {0}, least = {Integer.MAX_VALUE}, inTheOpen = {0};
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos low = o.add(-7, -3, -7), high = o.add(7, UP + 8, 7);
                    FixtureGround.keep(context, low, high);
                    Block rock = kase == Case.DEEPSLATE ? Blocks.DEEPSLATE : Blocks.STONE;
                    for (BlockPos cell : BlockPos.iterate(low, high)) world.setBlockState(cell, (cell.getY() < o.getY() + UP ? rock : Blocks.AIR).getDefaultState());
                    // The pocket: three long, two high.
                    for (BlockPos cell : BlockPos.iterate(o.add(-1, 0, 0), o.add(1, 1, 0))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    if (kase == Case.GRAVEL) for (BlockPos cell : BlockPos.iterate(o.add(-1, 5, -1), o.add(1, 6, 1))) world.setBlockState(cell, Blocks.GRAVEL.getDefaultState());
                    if (kase == Case.WATER) world.setBlockState(o.add(0, 5, 1), Blocks.WATER.getDefaultState());
                    if (kase == Case.CAVE) for (BlockPos cell : BlockPos.iterate(o.add(-4, 4, -4), o.add(4, 6, 4))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    if (kase == Case.FEW) inventory.setStack(0, new ItemStack(Items.COBBLESTONE, 11));
                    else if (kase != Case.NO_BLOCKS) {
                        inventory.setStack(0, new ItemStack(Items.COBBLESTONE, 64));
                        inventory.setStack(1, new ItemStack(Items.DIRT, 37));
                    }
                    if (kase == Case.PICKAXE) inventory.setStack(3, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    inventory.selectedSlot = 0;
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(waited[0]++ >= 20 && !context.getWorld().isSkyVisible(o.up()), "The light settled"))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "In place"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    if (player == null || !player.isAlive()) ReplayGameTests.failNow(context, "The player died after " + watched[0] + " ticks");
                    int t = ++watched[0];
                    BlockPos at = player.getBlockPos().subtract(o);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0]) && progress.contains(Digger.HAND_PILLAR)) {
                        pillars[0]++;
                        if (kase == Case.CAVE && at.getY() >= 4 && at.getY() <= 6 && Math.abs(at.getX()) <= 4 && Math.abs(at.getZ()) <= 4) inTheOpen[0]++;
                    }
                    last[0] = progress;
                    int blocks = player.getInventory().count(Items.COBBLESTONE) + player.getInventory().count(Items.DIRT);
                    if (pillars[0] > 0) least[0] = Math.min(least[0], blocks);
                    int top = kase == Case.CAVE ? 4 : UP;
                    String now = kase + " after " + t + " ticks at " + at.toShortString() + ", " + pillars[0] + " pillar step(s) by hand, blocks " + blocks + ": " + progress;
                    if ((kase == Case.NO_BLOCKS || kase == Case.PICKAXE) && pillars[0] > 0) ReplayGameTests.failNow(context, "A pillar by hand: " + now);
                    if (kase == Case.FEW && pillars[0] > 0 && least[0] < PortalRunCampaign.HAND_PILLAR_KEEPS) ReplayGameTests.failNow(context, "Kept too few: " + now);
                    if (inTheOpen[0] > 0) ReplayGameTests.failNow(context, "Pillars in the open: " + now);
                    if (kase == Case.STONE && t > WITHIN) ReplayGameTests.failNow(context, "Not on top in " + WITHIN + " ticks: " + now);
                    context.assertTrue(at.getY() >= top && player.isOnGround(), "Not on top: " + now);
                    KindredMod.LOGGER.info("HANDPILLAR met: {}", now);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
