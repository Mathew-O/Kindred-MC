package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * In plain terms: an AI player shut in for the night with its bed, where no room can be made for the bed, leaves the bed in its pack and spends
 * the night as it is, rather than asking every tick to dig what can't be dug.
 *
 * Technical: F-25c4gw, STAGED, every case: {@link NativeBedRoomCoverGameTests}' pocket, one wide and two high in rock with no sky, night held, its bed
 * and stone tools in its hotbar, no home bed, the portal goal under way.
 *
 * <p>WET, after main-t72c's 505 Sol and main-t76's 101 Kindred: water runs into its own cell along a tunnel one high, and so into any room dug beside it.
 * GATE, after main-t72c's 505 Echo and main-t73's 606 Echo: it stands in its lit portal, rock on both faces of it, and does not see the cell past the
 * portal's blocks. FILL: a dry pocket, and the fixture sets water in the first cell it digs for the bed.
 *
 * <p>Each is watched {@value #WATCH} ticks, and passes when it is alive, its bed is down or it said why it stays in its pack, and no more breaks for its bed's
 * room were refused than {@link Scene#most}: GATE's two faces from each of its two columns at sixty ticks each, else hardly one. What it does after is the night as it is without a
 * bed's room: below ground it works on, and may set its bed down elsewhere. DRY, the guard: the bed is down in its room within the watch.
 */
public final class NativeBedWetRoomGameTests implements FabricGameTest {
    private static final int WATCH = 600, RUN_IN = 40;

    private enum Scene {
        WET, GATE, FILL, DRY;
        int most() { return this == GATE ? 260 : 5; }
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "bedRoomWet", tickLimit = WATCH + 800)
    public void withWaterInItsPocketItsBedStaysInItsPack(TestContext context) { night(context, "Wetter", Scene.WET); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "bedRoomGate", tickLimit = WATCH + 800)
    public void inItsPortalWithTheRoomOutOfSightItsBedStaysInItsPack(TestContext context) { night(context, "Gater", Scene.GATE); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "bedRoomFill", tickLimit = WATCH + 800)
    public void withItsBedsRoomFilledAsItIsDugItsBedStaysInItsPack(TestContext context) { night(context, "Filler", Scene.FILL); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "bedRoomDry", tickLimit = WATCH + 800)
    public void inADryPocketItsBedGoesDown(TestContext context) { night(context, "Dryer", Scene.DRY); }

    private static void night(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 700);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_break ", "F-25c4gw", "F-25c4ge1");
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 14, 40));
        int[] watched = new int[1];
        long[] laid = {0};
        boolean[] filled = {false};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, o.add(-7, -2, -6), o.add(8, 6, 6));
                    for (BlockPos cell : BlockPos.iterate(o.add(-7, -2, -6), o.add(8, 6, 6))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    if (scene == Scene.GATE) {
                        for (BlockPos cell : BlockPos.iterate(o.add(-1, -1, 0), o.add(2, 3, 0))) world.setBlockState(cell, Blocks.OBSIDIAN.getDefaultState());
                        // No update as they go in, or the first, with no frame filled, goes out.
                        for (BlockPos cell : BlockPos.iterate(o, o.add(1, 2, 0)))
                            world.setBlockState(cell, Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.X), 18);
                    } else {
                        world.setBlockState(o, Blocks.AIR.getDefaultState());
                        world.setBlockState(o.up(), Blocks.AIR.getDefaultState());
                    }
                    if (scene == Scene.WET) {
                        for (int x = -1; x >= -2; x--) world.setBlockState(o.add(x, 0, 0), Blocks.AIR.getDefaultState());
                        world.setBlockState(o.add(-3, 0, 0), Blocks.WATER.getDefaultState());
                    }
                    laid[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (context.getTick() - laid[0] < RUN_IN) throw new GameTestException("Its ground laid, the water running in");
                    var world = context.getWorld();
                    context.assertTrue(world.getFluidState(o).isEmpty() == (scene != Scene.WET), "STAGING ERROR: its own cell holds " + world.getBlockState(o));
                    var player = f.player();
                    player.getInventory().clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    player.getInventory().setStack(0, new ItemStack(Items.WHITE_BED));
                    player.getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 32));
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
                    player.resetPortalCooldown(); // As one just come through: it is not taken back while it stands in it.
                    world.setTimeOfDay(14_000);
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    lines.clear();
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(14_000);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), "The player died");
                    context.assertTrue(verdict[0] == null, verdict[0]); // Once it has failed, it has failed.
                    context.assertTrue(player.getServerWorld() == world, "STAGING ERROR: gone through its portal");
                    boolean bed = false;
                    for (BlockPos cell : BlockPos.iterate(o.add(-3, -1, -3), o.add(3, 2, 3))) bed |= world.getBlockState(cell).isIn(BlockTags.BEDS);
                    if (scene == Scene.FILL && !filled[0]) {
                        for (Direction way : Direction.Type.HORIZONTAL) if (!filled[0] && world.getBlockState(o.offset(way)).isAir()) {
                            world.setBlockState(o.offset(way), Blocks.WATER.getDefaultState());
                            filled[0] = true;
                        }
                    }
                    long refused = lines.stream().filter(l -> l.startsWith(name + " native_break refused") && l.contains("[Room for its bed")).count();
                    boolean said = lines.stream().anyMatch(l -> l.contains("keeps its bed in its pack") && l.contains("(F-25c4gw)"));
                    watched[0]++;
                    boolean over = watched[0] >= WATCH;
                    String failure = scene == Scene.DRY ? bed ? "" : over ? "No bed down" : null
                            : refused > scene.most() && over ? "Asked for the same room again and again" : !over ? null
                            : scene == Scene.FILL && !filled[0] ? "STAGING ERROR: nothing dug to fill" : !said && !bed ? "Neither its bed down nor said why it stays in its pack" : "";
                    if (failure == null) throw new GameTestException("Watching: " + watched[0]);
                    String told = scene + ": " + watched[0] + " ticks, " + refused + " breaks for its bed's room refused, at " + player.getBlockPos().subtract(o).toShortString()
                            + " of its pocket, health " + player.getHealth();
                    KindredMod.LOGGER.info("Bed wet-room fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
                    if (!failure.isEmpty()) verdict[0] = GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.subList(Math.max(0, lines.size() - 5), lines.size())));
                    context.assertTrue(failure.isEmpty(), verdict[0]);
                })
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
