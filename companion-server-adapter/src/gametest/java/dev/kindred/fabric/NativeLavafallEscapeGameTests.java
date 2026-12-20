package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: an AI player standing dry on a step at the edge of a falling sheet of lava, and burning, does not run
 * through the lava to reach the dry ground on its far side.
 *
 * Technical: F-25c6l4 (a). e40c8 707 Sol, in the Nether: "stairs up 1" landed it on its own step at 59, 40, 26, its feet
 * in air on cobbled deepslate, beside two columns of falling lava (x 60 and 61, from the death replay) with the dry
 * ground beyond them (x 62 on). North and west had air for a floor. Alight, and touching the fall, it counted as in lava;
 * `PlayerRuntime.lavaBank` chose the nearest dry ground in sight, "lava escape: to 63, 40, 25", through both columns,
 * and it died at 61, 41, 26 ("tried to swim in lava"), inside a second. The sight line is cast without fluids, so lava
 * never blocked it.
 *
 * STAGED (nothing here is earned; the scene is set by the fixture): a one-block pillar of cobbled deepslate, its top
 * the stand, with air on the stand's north, south and west and the field's ground 6 below; two columns of falling lava
 * one and two east of the stand, fed by a source walled in stone at the top of each and caught in a basin one deep on the pit's floor; dry
 * stone ground three to five east, level with the stand's floor. The player is set at the stand's east edge, so its body
 * touches the near column, and set alight for 300 ticks (as 707 Sol's hazard line read); full health, a stone pickaxe,
 * cobbled deepslate and bread; the portal goal. Passes if over 200 ticks its feet never enter either column and it is
 * alive at the end.
 */
public final class NativeLavafallEscapeGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "lavafallEscape", tickLimit = 1200)
    public void stagedAlightOnAStepBesideALavafallItDoesNotRunThroughTheFall(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        ServerPlayerEntity[] body = {null};
        long[] since = {-1};
        BlockPos[] stand = {null};
        boolean[] touched = {false};
        boolean[] logged = {false};
        long[] diedAt = {-1};
        StringBuilder trace = new StringBuilder();
        float[] lastHealth = {-1};
        boolean[] lastIn = {false};
        String[] lastTask = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Lavafall"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    context.assertTrue(f.player().isOnGround(), "Standing");
                    since[0] = context.getWorld().getTime();
                })
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - since[0] >= 80, "Past the join's spared ticks"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(new BlockPos(10, 8, 10));
                    stage(context, o);
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.COBBLED_DEEPSLATE, 41));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    inventory.selectedSlot = 1;
                    player.clearStatusEffects();
                    player.setHealth(player.getMaxHealth());
                    player.getHungerManager().setFoodLevel(20);
                    // At the stand's east edge, its body (0.6 wide) reaching some 0.05 into the near column.
                    player.refreshPositionAndAngles(o.getX() + 0.75, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setFireTicks(300);
                    body[0] = player;
                    stand[0] = o;
                    since[0] = world.getTime();
                    KindredMod.LOGGER.info("Lavafall escape: set alight on its step at {}, the falls at {} and {}, dry ground from {}",
                            o.toShortString(), o.east().toShortString(), o.east(2).toShortString(), o.east(3).toShortString());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = body[0];
                    var world = context.getWorld();
                    long waited = world.getTime() - since[0];
                    boolean dead = player.isDead() || player.isRemoved() || f.player() != player;
                    BlockPos feet = dead ? null : player.getBlockPos();
                    if (!dead && player.isInLava()) touched[0] = true;
                    if (!dead && (player.getHealth() != lastHealth[0] || player.isInLava() != lastIn[0]) && trace.length() < 1500) {
                        trace.append(String.format(java.util.Locale.ROOT, " %d:%.1f%s@%.2f", waited, player.getHealth(), player.isInLava() ? "L" : "", player.getX() - stand[0].getX()));
                        if (player.isInLava() && waited > 20) {
                            for (BlockPos c : BlockPos.iterate(stand[0].add(-1, -1, -1), stand[0].add(2, 2, 1))) {
                                var fluid = world.getFluidState(c);
                                if (!fluid.isEmpty()) trace.append(String.format(java.util.Locale.ROOT, " [%d,%d,%d %s]", c.getX() - stand[0].getX(),
                                        c.getY() - stand[0].getY(), c.getZ() - stand[0].getZ(), fluid));
                            }
                            trace.append(String.format(java.util.Locale.ROOT, " y%.2f z%.2f", player.getY() - stand[0].getY(), player.getZ() - stand[0].getZ()));
                        }
                        lastHealth[0] = player.getHealth();
                        lastIn[0] = player.isInLava();
                    }
                    if (!dead && !touched[0] && waited > 10) throw new net.minecraft.test.GameTestException("Never touched the fall: the staging missed, at "
                            + player.getBlockPos().toShortString());
                    BlockPos o = stand[0];
                    if (dead && diedAt[0] < 0) diedAt[0] = waited;
                    if (dead) throw new net.minecraft.test.GameTestException("Dead " + diedAt[0] + " ticks after it was set alight, its last task " + lastTask[0]
                            + "; health by tick (L in lava, @ x from the stand's corner):" + trace);
                    lastTask[0] = String.valueOf(f.runtime.nativeLastResult(f.id));
                    if (feet.getY() >= o.getY() - 1 && feet.getZ() == o.getZ() && (feet.getX() == o.getX() + 1 || feet.getX() == o.getX() + 2)) {
                        throw new net.minecraft.test.GameTestException("Into the fall at " + feet.toShortString() + " after " + waited + " ticks, health "
                                + player.getHealth() + ": " + f.runtime.nativeLastResult(f.id));
                    }
                    context.assertTrue(waited >= 200, "Watching: " + waited + " ticks");
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("Lavafall escape: after {} ticks at {}, health {}, on fire {}; health by tick (L in lava, @ x from the stand's corner):{}",
                                waited, feet.toShortString(), player.getHealth(), player.isOnFire(), trace);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** The scene round {@code o}, the stand's feet cell (see the class comment). */
    private static void stage(TestContext context, BlockPos o) {
        var world = context.getWorld();
        FixtureGround.keep(context, o.add(-4, -7, -4), o.add(7, 7, 4));
        for (BlockPos cell : BlockPos.iterate(o.add(-4, -6, -4), o.add(7, 7, 4))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
        for (BlockPos cell : BlockPos.iterate(o.add(-4, -7, -4), o.add(7, -7, 4))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
        // The pillar, its top the stand's floor.
        for (int y = -6; y <= -1; y++) world.setBlockState(o.add(0, y, 0), Blocks.COBBLED_DEEPSLATE.getDefaultState());
        // The basin under the falls, at the pit's floor: one deep, walled by the pillar, the dry ground and stone either
        // side, so nothing beside the falls is ground to stand on at the stand's level.
        for (int x = 1; x <= 2; x++) {
            world.setBlockState(o.add(x, -6, -1), Blocks.STONE.getDefaultState());
            world.setBlockState(o.add(x, -6, 1), Blocks.STONE.getDefaultState());
        }
        // The dry ground east of the falls, level with the stand's floor, three wide.
        for (int x = 3; x <= 5; x++) for (int z = -1; z <= 1; z++) {
            for (int y = -6; y <= -1; y++) world.setBlockState(o.add(x, y, z), Blocks.STONE.getDefaultState());
        }
        // The falls: a source at the top of each column, walled round and roofed in stone so it only falls (left open, the
        // sources spread and the sheet widened over the stand in some 180 ticks), falling lava from there into the basin.
        for (BlockPos cell : BlockPos.iterate(o.add(0, 6, -1), o.add(3, 7, 1))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
        var falling = Blocks.LAVA.getDefaultState().with(FluidBlock.LEVEL, 8);
        for (int x = 1; x <= 2; x++) {
            world.setBlockState(o.add(x, 6, 0), Blocks.LAVA.getDefaultState());
            for (int y = -6; y <= 5; y++) world.setBlockState(o.add(x, y, 0), falling);
        }
    }
}
