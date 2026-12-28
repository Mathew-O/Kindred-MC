package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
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
 * In plain terms: a player that fetches lava for its portal from a pocket under the rock, where one of the next two places is under obsidian it can't dig,
 * opens the one under stone and goes on casting, instead of scratching at the obsidian with its bare hand.
 *
 * Technical: F-25c4hs. STAGED after 303 Echo's cast in e40c18 (tick 203,000 on): an open hall of stone, a frame with seven of its ten cast, a source of lava open in
 * the floor, known to it as Echo knew its pocket, and two more beside it, a rock on each, on the nearer one obsidian; stone pickaxes only. OBSIDIAN passes as nine are cast within {@value #SOON} ticks, that is as
 * lava came from under the stone too. STONE, a guard: both under stone, the same. BOTH, a guard: both under obsidian: neither is dug at, to {@value #SOON} ticks.
 * GOLD_ORE, a guard: both under gold ore, which a stone pickaxe opens and does not harvest: opened all the same, nine cast.
 */
public final class NativeLavaUnderObsidianGameTests implements FabricGameTest {
    static final int SOON = 1200;

    private enum Case { OBSIDIAN, STONE, BOTH, GOLD_ORE }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "lavaObsidian", tickLimit = SOON + 600)
    public void theLavaUnderObsidianIsPassedOverForThatUnderStone(TestContext context) { staged(context, "LavaObsidian", Case.OBSIDIAN, SOON); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "lavaStone", tickLimit = SOON + 600)
    public void underStoneItIsOpenedAsBefore(TestContext context) { staged(context, "LavaStone", Case.STONE, SOON); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "lavaBoth", tickLimit = SOON + 600)
    public void obsidianOverBothIsNotDugByHand(TestContext context) { staged(context, "LavaBoth", Case.BOTH, SOON); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "lavaGoldOre", tickLimit = SOON + 600)
    public void oreItsPickaxeCantHarvestIsOpenedAsBefore(TestContext context) { staged(context, "LavaGoldOre", Case.GOLD_ORE, SOON); }

    private static final int BEFORE = 7;
    private static final int[][] CORNERS = {{0, 0}, {3, 0}, {0, 4}, {3, 4}}, RING = {{1, 0}, {2, 0}, {0, 1}, {3, 1}, {0, 2}, {3, 2}, {0, 3}, {3, 3}, {2, 4}, {1, 4}};

    private static int cast(TestContext context, PortalRunCampaign.PortalSite site) {
        int n = 0;
        for (int[] c : RING) if (context.getWorld().getBlockState(site.at(c[0], c[1])).isOf(Blocks.OBSIDIAN)) n++;
        return n;
    }

    private static void staged(TestContext context, String name, Case kind, int budget) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, budget + 500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_break ", "F-25c4hs", " gives up the frame site");
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 8, 40));
        var site = new PortalRunCampaign.PortalSite(o.add(-1, 0, 0), Direction.EAST, Direction.NORTH, o.add(0, 0, 2));
        BlockPos start = site.stand(), open = o.add(4, -1, 5), near = open.west(), far = open.east();
        int[] ticks = {0};
        boolean[] laid = {false};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    if (laid[0]) return; // A step is asked again until it passes: the ground is laid once.
                    laid[0] = true;
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos min = o.add(-13, -6, -13), max = o.add(13, 12, 13);
                    FixtureGround.keep(context, min, max);
                    FixtureGround.simulated(context, min, max);
                    for (BlockPos p : BlockPos.iterate(min, max)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    for (BlockPos p : BlockPos.iterate(o.add(-12, 0, -12), o.add(12, 11, 12))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    for (int[] c : CORNERS) world.setBlockState(site.at(c[0], c[1]), Blocks.COBBLESTONE.getDefaultState());
                    for (int i = 0; i < BEFORE; i++) world.setBlockState(site.at(RING[i][0], RING[i][1]), Blocks.OBSIDIAN.getDefaultState());
                    for (int across = 0; across <= 3; across++) for (int up = 0; up <= 5; up++) world.setBlockState(site.at(across, up).offset(site.toward()), Blocks.COBBLESTONE.getDefaultState());
                    for (int x : new int[]{-11, 11}) for (int z : new int[]{-11, 11}) world.setBlockState(o.add(x, 0, z), Blocks.GLOWSTONE.getDefaultState());
                    for (BlockPos p : List.of(open, near, far)) world.setBlockState(p, Blocks.LAVA.getDefaultState());
                    for (BlockPos p : List.of(near, far)) world.setBlockState(p.up(), Blocks.STONE.getDefaultState());
                    if (kind == Case.OBSIDIAN || kind == Case.BOTH) world.setBlockState(near.up(), Blocks.OBSIDIAN.getDefaultState());
                    if (kind == Case.GOLD_ORE) for (BlockPos p : List.of(near, far)) world.setBlockState(p.up(), Blocks.GOLD_ORE.getDefaultState());
                    if (kind == Case.BOTH) world.setBlockState(far.up(), Blocks.OBSIDIAN.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, -53, 20); // Facing the lava.
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    ItemStack[] kit = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.BREAD, 8), new ItemStack(Items.COBBLESTONE, 64),
                            new ItemStack(Items.BUCKET), new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.TORCH, 8), new ItemStack(Items.IRON_CHESTPLATE),
                            new ItemStack(Items.IRON_INGOT, 3), new ItemStack(Items.FLINT), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STICK, 16),
                            new ItemStack(Items.OAK_LOG, 16), new ItemStack(Items.CRAFTING_TABLE)};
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
                    ticks[0]++;
                    // Known to it from the start: what a new goal is told before its first step it forgets with it.
                    if (f.runtime.campaignForTest(f.id) != null && context.getWorld().getFluidState(open).isStill()) f.runtime.campaignForTest(f.id).knowledge().remember(WorldKnowledge.Kind.LAVA, open);
                    if (verdict[0] == null) {
                        verdict[0] = judge(context, f, kind, site, budget, lines, ticks[0]);
                        if (verdict[0] != null) KindredMod.LOGGER.info("LAVAROCK {}: {} at {}, {} cast, over the near {}, over the far {}; {}", name, verdict[0].isEmpty() ? "AS MEANT" : verdict[0], ticks[0],
                                cast(context, site), over(context, near), over(context, far), said(lines));
                    }
                    if (verdict[0] == null) throw new GameTestException("Watching: " + ticks[0]);
                    context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(verdict[0] + " at " + ticks[0] + "; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; " + said(lines)));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static String said(List<String> lines) { return String.join("; ", lines.stream().filter(l -> l.startsWith("F-25c4hs") || l.contains("gives up the frame")).toList()); }

    private static String over(TestContext context, BlockPos source) {
        return net.minecraft.registry.Registries.BLOCK.getId(context.getWorld().getBlockState(source.up()).getBlock()).getPath();
    }

    /** Null while it is watched, empty when it did as meant, else what went wrong. */
    private static String judge(TestContext context, NativePaidSkillsGameTests.Fixture f, Case kind, PortalRunCampaign.PortalSite site, int budget, List<String> lines, int at) {
        var player = f.player();
        if (player == null || player.isDead()) return "Died";
        if (lines.stream().anyMatch(l -> l.contains(" goal at ") && l.contains("open the rock over") && obsidianAt(context, l))) return "Dug at the obsidian";
        if (kind == Case.BOTH) return at < budget ? null : cast(context, site) == BEFORE ? "The open lava not cast" : "";
        return cast(context, site) >= BEFORE + 2 ? "" : at < budget ? null : "No lava from under the stone";
    }

    private static boolean obsidianAt(TestContext context, String line) {
        var at = java.util.regex.Pattern.compile("at (-?\\d+), (-?\\d+), (-?\\d+)").matcher(line.substring(line.indexOf("open the rock over")));
        return at.find() && context.getWorld().getBlockState(new BlockPos(Integer.parseInt(at.group(1)), Integer.parseInt(at.group(2)), Integer.parseInt(at.group(3)))).isOf(Blocks.OBSIDIAN);
    }
}
