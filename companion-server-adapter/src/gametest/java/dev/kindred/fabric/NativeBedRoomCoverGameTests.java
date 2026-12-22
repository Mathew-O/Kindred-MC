package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MultifaceGrowthBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** A cover on the line to its bed's room is cleared first, not refused every tick (F-25c4di1k). */
public final class NativeBedRoomCoverGameTests implements FabricGameTest {
    /** How long a night it is watched for its bed set down: the torch test's watch (F-22c127). */
    private static final int WATCH = 600;

    /**
     * In plain terms: an AI player sealed in for the night with its bed, digging room for the bed beside it, finds a sculk
     * vein on the face of the block it wants to dig; it brushes the vein away and digs, rather than giving up on that
     * block every tick and never setting its bed down.
     *
     * Technical: F-25c4di1k, from F-25c4di1i's census (p11 at `308c4aea`, seed 303, Echo, about 00:00:15 to 00:00:33): "Room
     * for its bed at -26, -52, 99" refused about once a tick for about 1,090 ticks, "the line to its middle meets
     * Block{minecraft:sculk_vein}[…east=true…] at -27, -52, 99", its own head cell. STAGED: the torch test's pocket
     * (F-22c127): rock round it with no sky, its feet in a cell one wide and two high, sealed, obsidian north, its bed's room
     * east; its bed, torches and stone tools in its hotbar; no home bed; night held; the portal goal under way. One change: a
     * sculk vein in its head cell on the east face, the face of the room's upper cell. The staging check: the vein in place
     * at the start, and a "Room for its bed" step given within the watch, else "STAGING". Passes once its bed is down in its
     * room within {@value #WATCH} ticks, alive; fails when the watch ends with none.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "bedRoomVein", tickLimit = WATCH + 800)
    public void aSculkVeinOnTheLineToItsBedsRoomIsClearedAndItsBedGoesDown(TestContext context) {
        night(context, "Veiner", Blocks.SCULK_VEIN);
    }

    /**
     * In plain terms: the same, with glow lichen where the vein was.
     *
     * Technical: F-25c4di1k, the lead's second case: glow lichen, a cover of the same kind (replaceable, broken by hand at
     * once), in the same place. STAGED as above. Pass and fail as above.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "bedRoomLichen", tickLimit = WATCH + 800)
    public void glowLichenOnTheLineToItsBedsRoomIsClearedAndItsBedGoesDown(TestContext context) {
        night(context, "Lichener", Blocks.GLOW_LICHEN);
    }

    private static void night(TestContext context, String name, Block cover) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 700);
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 14, 40));
        var room = java.util.List.of(o.add(1, 0, 0), o.add(1, 1, 0), o.add(2, 0, 0), o.add(2, 1, 0));
        BlockPos coverAt = o.up();
        int[] watched = new int[1];
        boolean[] roomAsked = {false};
        String[] last = {""};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, o.add(-6, -2, -5), o.add(8, 6, 5));
                    for (BlockPos cell : BlockPos.iterate(o.add(-6, -2, -5), o.add(8, 6, 5))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    // Its feet's cell only, the bed's room east of it rock it digs; obsidian north, as in the torch test.
                    world.setBlockState(o, Blocks.AIR.getDefaultState());
                    world.setBlockState(o.up(), Blocks.AIR.getDefaultState());
                    world.setBlockState(o.add(0, 0, -1), Blocks.OBSIDIAN.getDefaultState());
                    world.setBlockState(o.add(0, 1, -1), Blocks.OBSIDIAN.getDefaultState());
                    // The cover in its head cell, on the east face: the face of the room's upper cell, as 303 Echo's vein was.
                    world.setBlockState(coverAt, cover.getDefaultState().with(MultifaceGrowthBlock.getProperty(Direction.EAST), true));
                    context.assertTrue(world.getBlockState(coverAt).isOf(cover), "STAGING: the cover not in place");
                    var player = f.player();
                    player.getInventory().clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    player.getInventory().setStack(0, new ItemStack(Items.WHITE_BED));
                    player.getInventory().setStack(1, new ItemStack(Items.TORCH, 8));
                    player.getInventory().setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    player.getInventory().setStack(3, new ItemStack(Items.STONE_AXE));
                    player.getInventory().setStack(4, new ItemStack(Items.STONE_SWORD));
                    player.getInventory().setStack(5, new ItemStack(Items.STONE_SHOVEL));
                    player.getInventory().setStack(6, new ItemStack(Items.BREAD, 8));
                    player.getInventory().setStack(7, new ItemStack(Items.CRAFTING_TABLE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    world.setWeather(12_000, 0, false, false);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 10);
                    player.setVelocity(Vec3d.ZERO);
                    world.setTimeOfDay(14_000);
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(14_000);
                    var world = context.getWorld();
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), "The player died; " + seen);
                    String note = String.valueOf(f.runtime.nativeLastResult(f.id));
                    // The goal's own step, as its progress names it (the last result names only the action's phase).
                    roomAsked[0] |= f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress().contains("Room for its bed");
                    if (!note.equals(last[0])) seen.append(watched[0]).append(": ").append(note).append(" @ ")
                            .append(player.getBlockPos().subtract(o).toShortString()).append("; ");
                    last[0] = note;
                    String tail = seen.length() > 900 ? "..." + seen.substring(seen.length() - 900) : seen.toString();
                    boolean bed = room.stream().anyMatch(cell -> world.getBlockState(cell).isIn(BlockTags.BEDS));
                    if (!bed && ++watched[0] > WATCH) {
                        throw new net.minecraft.test.GameTestException((roomAsked[0] ? "" : "STAGING: no room for its bed asked; ")
                                + "no bed down in " + WATCH + " ticks, the cover " + (world.getBlockState(coverAt).isOf(cover) ? "still there" : "gone") + ": " + tail);
                    }
                    context.assertTrue(bed, "Its bed down in its room");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Bed room cover ({}): its bed down after {} ticks; {}", name, watched[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
