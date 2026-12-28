package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * In plain terms: a player has cast nine of its portal frame's ten obsidian, and over the last one is an ore its stone pickaxe gets nothing from. It breaks
 * the ore all the same and casts the last one, rather than leave the frame and begin another. A diamond ore it leaves standing.
 *
 * Technical: F-25c4du2, STAGED as {@link NativeCastOwnSiteGameTests}: a block of stone; the frame along east, facing north, its corners cobblestone, nine of its ten
 * obsidian in place, the first top cell open and the block of the case over it; the row in front open five high and the row behind it two; the frame taken as the
 * player's own; the cast's kit with a lava and a water bucket and a stone pickaxe only; daylight held.
 *
 * <p>ORE, after e40c17's 8675309 Kindred at tick 64,309 (deepslate gold ore, "nothing it holds harvests it"; 42,949 ticks more to its portal): the tenth cast in
 * that frame within {@value #BUDGET} ticks, its line said. DIAMOND, a guard: deepslate diamond ore, still there after {@value #BUDGET} ticks, no line. DEEPSLATE,
 * a guard: plain deepslate, the tenth cast as on main, no line.
 */
public final class NativeOreOverFrameGameTests implements FabricGameTest {
    static final int BUDGET = 1200;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "oreOverFrame", tickLimit = BUDGET + 600)
    public void anOreOverItsLastBlockIsBrokenAndTheFrameFinished(TestContext context) { over(context, "OreOver", Blocks.DEEPSLATE_GOLD_ORE, true); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "oreOverFrameDiamond", tickLimit = BUDGET + 600)
    public void aDiamondOreOverItsLastBlockIsLeftStanding(TestContext context) { over(context, "DiamondOver", Blocks.DEEPSLATE_DIAMOND_ORE, false); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "oreOverFrameDeepslate", tickLimit = BUDGET + 600)
    public void deepslateOverItsLastBlockIsClearedAsBefore(TestContext context) { over(context, "SlateOver", Blocks.DEEPSLATE, false); }

    private static void over(TestContext context, String name, Block block, boolean byRule) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, BUDGET + 500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c4du2", " gives up the frame site");
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 8, 40));
        var site = new PortalRunCampaign.PortalSite(o.add(-1, 0, 0), Direction.EAST, Direction.NORTH, o.add(0, 0, 2));
        BlockPos start = site.front(1, 0), last = site.at(1, 4), over = site.at(1, 5);
        int[] ticks = {0};
        String[] verdict = {null};
        boolean[] laid = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    if (laid[0]) return; // A step is asked again until it passes: the rock is laid once.
                    laid[0] = true;
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos min = o.add(-12, -6, -12), max = o.add(12, 10, 12);
                    FixtureGround.keep(context, min, max);
                    FixtureGround.simulated(context, min, max);
                    for (BlockPos p : BlockPos.iterate(min, max)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    for (int across = 0; across <= 3; across++) for (int up = 0; up <= 5; up++) world.setBlockState(site.front(across, up), Blocks.AIR.getDefaultState());
                    for (int across = 1; across <= 2; across++) for (int up = 1; up <= 3; up++) world.setBlockState(site.at(across, up), Blocks.AIR.getDefaultState());
                    for (int[] corner : new int[][]{{0, 0}, {3, 0}, {0, 4}, {3, 4}}) world.setBlockState(site.at(corner[0], corner[1]), Blocks.COBBLESTONE.getDefaultState());
                    for (int[] c : new int[][]{{1, 0}, {2, 0}, {0, 1}, {3, 1}, {0, 2}, {3, 2}, {0, 3}, {3, 3}, {2, 4}}) world.setBlockState(site.at(c[0], c[1]), Blocks.OBSIDIAN.getDefaultState());
                    world.setBlockState(last, Blocks.AIR.getDefaultState());
                    world.setBlockState(over, block.getDefaultState());
                    world.setBlockState(site.at(2, 5), Blocks.AIR.getDefaultState());
                    world.setBlockState(site.front(0, 5), Blocks.GLOWSTONE.getDefaultState());
                    world.setBlockState(site.front(3, 5), Blocks.GLOWSTONE.getDefaultState());
                    for (int across = 0; across <= 3; across++) for (int up = 0; up <= 1; up++) world.setBlockState(site.front(across, up).offset(Direction.SOUTH), Blocks.AIR.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    ItemStack[] kit = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.BREAD, 8), new ItemStack(Items.COBBLESTONE, 32),
                            new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.TORCH, 8), new ItemStack(Items.IRON_CHESTPLATE),
                            new ItemStack(Items.IRON_INGOT, 3), new ItemStack(Items.FLINT)};
                    for (int i = 0; i < kit.length; i++) inventory.setStack(i, kit[i]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start), "At its start"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    if (verdict[0] == null) verdict[0] = judge(context, f, name, block, byRule, site, last, over, lines, ticks[0]++);
                    if (verdict[0] == null) throw new GameTestException("Watching: " + ticks[0]);
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Null while it is watched, empty when it did as meant, else what went wrong; set once. */
    private static String judge(TestContext context, NativePaidSkillsGameTests.Fixture f, String name, Block block, boolean byRule, PortalRunCampaign.PortalSite site, BlockPos last,
                                BlockPos over, List<String> lines, int at) {
        var world = context.getWorld();
        var player = f.player();
        boolean said = lines.stream().anyMatch(l -> l.startsWith("F-25c4du2: ")), gone = !world.getBlockState(over).isOf(block);
        boolean cast = world.getBlockState(last).isOf(Blocks.OBSIDIAN);
        String failure = null;
        if (player == null || player.isDead()) failure = "Died";
        else if (block == Blocks.DEEPSLATE_DIAMOND_ORE) {
            if (gone || said) failure = "The diamond ore broken";
            else if (at >= BUDGET) failure = "";
        } else if (cast) failure = said == byRule ? "" : byRule ? "Cast, and its line not said" : "Its line said for a block it harvests";
        else if (at >= BUDGET) failure = "The tenth not cast";
        if (failure == null) return null;
        String told = name + ": at tick " + at + ", the block over it " + (gone ? "gone" : "there") + ", the tenth " + (cast ? "cast" : "not cast") + ", at "
                + (player == null ? "-" : player.getBlockPos().subtract(site.origin()).toShortString()) + "; " + String.join("; ", lines.stream().filter(l -> l.contains("F-25c4du2") || l.contains("gives up the frame")).toList());
        KindredMod.LOGGER.info("OREOVERFRAME {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
        return failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + told + "; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
    }
}
