package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;

/**
 * In plain terms: water that comes back into a portal frame's cell each time it is filled in and dug out. The player does not go on with that
 * for ever, but gives that frame up and gets on with something else.
 *
 * Technical: F-22c221, from the corpus's {@code e40a20-79a9aad-404-kindred-99080} in gate 52046933990: "Cast: block the standing water", "Cast:
 * clear" and wet again, some sixty times a play. STAGED on 404 Kindred's own ground, NativePoolGameTests' pocket in rock with the water come in,
 * the player set down on the dry cell its walk through the pocket leads to, with its kit (and food enough that no errand after an apple that
 * falls out of the leaves comes into it), its frame's place there taken as its own. Passes once a cell has been filled in, none more than three
 * times, and it has since cast a block of obsidian or got six blocks off, within {@value #WATCH} ticks of the first fill.
 */
public final class NativeCastWaterBackGameTests implements FabricGameTest {
    private static final int WATCH = 1200, FILLS = 3;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "castWaterBack404", tickLimit = 3000)
    public void aFrameCellsWaterThatComesBackIntoEveryFillIsNotFilledForEver(TestContext context) {
        var ground = new NativePoolGameTests.Ground("gate-404-pocket", -12, 34, -12, 25, 19, 25);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2900);
        BlockPos[] shift = new BlockPos[1], from = new BlockPos[1];
        int[] n = {0, -1, 0, 0};
        String[] last = {""}, fault = {null}, site = {"none"};
        Map<String, Integer> fills = new HashMap<>();
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Waterback"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - ground.x0(), 0, (p.getZ() >> 4 << 4) - ground.z0());
                    NativePoolGameTests.lay(context, ground, shift[0]);
                    var player = f.player();
                    var bag = player.getInventory();
                    bag.clear();
                    bag.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(1, new ItemStack(Items.COOKED_COD, 16));
                    bag.setStack(2, new ItemStack(Items.STICK, 18));
                    bag.setStack(3, new ItemStack(Items.OAK_LOG));
                    bag.setStack(6, new ItemStack(Items.STONE_SWORD));
                    bag.setStack(7, new ItemStack(Items.COBBLESTONE, 17));
                    bag.setStack(8, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(9, new ItemStack(Items.IRON_INGOT, 3));
                    bag.setStack(14, new ItemStack(Items.WATER_BUCKET));
                    bag.setStack(18, new ItemStack(Items.FLINT, 10));
                    bag.setStack(21, new ItemStack(Items.LAVA_BUCKET));
                    bag.setStack(23, new ItemStack(Items.CRAFTING_TABLE));
                    bag.setStack(28, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(30, new ItemStack(Items.COBBLESTONE, 64));
                    bag.setStack(31, new ItemStack(Items.COBBLESTONE, 64));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(17);
                    player.refreshPositionAndAngles(shift[0].getX() - 0.5, 40, shift[0].getZ() + 1.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(shift[0].add(1, 40, 2), Direction.WEST, Direction.SOUTH, shift[0].up(40)));
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    if (fault[0] == null && (player == null || player.isDead())) fault[0] = "Dead or gone after " + n[0] + " ticks";
                    if (fault[0] != null) throw new GameTestException(fault[0] + ": " + seen);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress().replaceAll("^.* - ", "");
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (seen.length() < 3000) seen.append(n[0]).append(": ").append(progress.replaceAll("\\d{5,}", "~")).append("; ");
                        if (progress.startsWith("Cast: block the standing water at ")) {
                            if (n[1] < 0) {
                                n[1] = n[0];
                                seen.setLength(0);
                                from[0] = player.getBlockPos();
                            }
                            n[2] = Math.max(n[2], fills.merge(progress, 1, Integer::sum));
                            n[3] = n[0];
                        }
                    }
                    var at = f.runtime.campaignForTest(f.id).portalSiteForTest();
                    if (at != null) site[0] = at.origin().subtract(shift[0]).toShortString() + " facing " + at.toward();
                    n[0]++;
                    if (n[1] >= 0 && n[0] - n[1] > WATCH) fault[0] = "Not on with anything else " + WATCH + " ticks after its first fill: one cell filled in "
                            + n[2] + " times, the last " + (n[3] - n[1]) + " ticks after the first, its frame at " + site[0];
                    if (n[1] < 0 && n[0] > 1500) fault[0] = "Nothing filled in, the scene shows nothing";
                    boolean cast = false;
                    if (n[1] >= 0) for (BlockPos p : BlockPos.iterate(shift[0].add(-11, 35, -11), shift[0].add(11, 52, 11))) cast |= context.getWorld().getBlockState(p).isOf(Blocks.OBSIDIAN);
                    context.assertTrue(fault[0] == null && n[1] >= 0 && n[2] <= FILLS && (cast || !player.getBlockPos().isWithinDistance(from[0], 6)), "Not on yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("WATERBACK on after {} ticks, {} from its first fill, at most {} fills of one cell, its last frame at {}, now at {}; {}", n[0], n[0] - n[1], n[2], site[0],
                            f.player().getBlockPos().subtract(shift[0]).toShortString(), seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
