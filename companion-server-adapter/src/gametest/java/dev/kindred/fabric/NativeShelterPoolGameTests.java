package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * A pool on world 505 whose edge a player's own night shelter stands on: the ground as e40c14 left it, its lit portal far below in
 * it, its outermost cells bedrock. STAGED.
 */
public final class NativeShelterPoolGameTests implements FabricGameTest {
    /** The recorded box: its least corner in the run's own coordinates, and its size. */
    private static final int X0 = -104, Y0 = -34, Z0 = -10, NX = 49, NY = 116, NZ = 57;
    private static final String BOX = "/fixtures/e40c14-505-pool";
    /** The gravel Kindred dug at the bank at 03:09 in the run, as its console has it. */
    private static final int[][] DUG = {{-77, 66, 39}, {-76, 65, 40}, {-77, 67, 38}, {-79, 66, 38}, {-80, 66, 39}, {-82, 65, 38}, {-82, 65, 39},
            {-82, 65, 40}, {-81, 66, 40}, {-79, 65, 38}, {-80, 64, 38}, {-80, 63, 37}, {-80, 63, 38}};
    /** The run's portal: its frame's bottom-left corner. */
    private static final BlockPos FRAME = new BlockPos(-81, -26, 2);
    /** Watched so long, and how much of it at most in the pool. */
    private static final int WATCH = 3000, IN_POOL_MOST = 1500;
    /** How often its two ways to the portal may take turns in that time (F-35c2): 71 to 439 before, in eight runs. */
    private static final int SWAPS_MOST = 40;

    /**
     * In plain terms: a player swims in a small pool. Its own shelter's cobblestone stands on the water's edge, so the way out goes
     * a block under it. It dives under, or finds another way, and is not held bobbing at the surface.
     *
     * STAGED as Sol was held on world 505 in e40c14 at -82, 62, 35 for some 81 minutes: afloat there, fed, two pickaxes in hand, its
     * portal 87 below and 33 to the north. Out of the pool, and in it for no more than {@link #IN_POOL_MOST} of {@link #WATCH} ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "shelterPool", tickLimit = 3400)
    public void inAPoolItsOwnShelterStandsOnItIsNotHeld(TestContext context) {
        String name = "Bather";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 300);
        BlockPos[] shift = new BlockPos[1];
        int[] n = {0, 0, 0, 0, 0}; // Ticks; in the pool; last there; times it went back in; swaps between its two ways to the portal.
        String[] asks = {""};
        boolean[] was = {true};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    // Far off the test grid, the run's own heights kept.
                    shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - (X0 >> 4 << 4), 0, (p.getZ() >> 4 << 4) - (Z0 >> 4 << 4));
                    lay(context, shift[0]);
                    BlockPos frame = FRAME.add(shift[0]);
                    NativeSealedPortalGameTests.stage(context, f, new BlockPos(-82, 62, 35).add(shift[0]),
                            new PortalRunCampaign.PortalSite(frame, Direction.EAST, Direction.NORTH, frame.east().south()));
                    var inventory = f.player().getInventory();
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    // The End fight's own errands, which are not this scene's.
                    inventory.setStack(5, new ItemStack(Items.BOW));
                    inventory.setStack(6, new ItemStack(Items.ARROW, 64));
                    inventory.setStack(7, new ItemStack(Items.FLINT, 16));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "Drowned or gone after " + n[0] + " ticks: " + seen);
                    n[0]++;
                    BlockPos at = player.getBlockPos().subtract(shift[0]);
                    boolean there = at.getX() >= -84 && at.getX() <= -80 && at.getZ() >= 33 && at.getZ() <= 37 && at.getY() >= 57 && at.getY() <= 63;
                    if (there) {
                        n[1]++;
                        n[2] = n[0];
                        if (!was[0]) n[3]++;
                    }
                    was[0] = there;
                    var bots = f.runtime.panelBots(Actor.console());
                    String goal = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    String is = goal.contains("Walk to the portal") ? "walk" : goal.contains("Make a way to the portal") ? "make" : asks[0];
                    if (!asks[0].isEmpty() && !is.equals(asks[0])) n[4]++;
                    asks[0] = is;
                    if (n[0] % 100 == 1) seen.append(n[0]).append(": ").append(bots.isEmpty() ? "" : bots.getFirst().goalProgress()).append(" @ ")
                            .append(at.toShortString()).append(" air ").append(player.getAir()).append("; ");
                    context.assertTrue(n[0] >= WATCH, "Watching");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("SHELTER POOL {}: in the pool {} of {} ticks, last at {}, back in it {} times, {} swaps; {}", name, n[1], n[0], n[2], n[3], n[4], seen);
                    if (n[1] > IN_POOL_MOST) throw new net.minecraft.test.GameTestException("Held in the pool: " + n[1] + " of " + n[0] + " ticks; " + seen);
                    if (n[4] > SWAPS_MOST) throw new net.minecraft.test.GameTestException("To and fro between its walk and its made way: " + n[4] + " swaps, " + n[1] + " ticks in the pool; " + seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * One of its walks alone, given 675 times with no headway: up onto the bank past its shelter, whose route dips a block and cuts
     * a corner under the shelter's cobblestone. Out of the pool within {@link #WALK_OUT} ticks, asked again each time it ends.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "shelterPoolBank", tickLimit = 1800)
    public void theWalkUpOntoTheBankGetsOutOfThePool(TestContext context) {
        walk(context, "Banker", new BlockPos(-80, 65, 36), "0.4", "false");
    }

    private static final int WALK_OUT = 600;

    private static void walk(TestContext context, String name, BlockPos to, String range, String partial) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1500);
        BlockPos[] shift = new BlockPos[1];
        int[] n = {0, 0};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - (X0 >> 4 << 4), 0, (p.getZ() >> 4 << 4) - (Z0 >> 4 << 4));
                    lay(context, shift[0]);
                    BlockPos at = new BlockPos(-82, 62, 35).add(shift[0]);
                    var player = f.player();
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isTouchingWater() && !f.player().isOnGround(), "Afloat in the pool"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    BlockPos at = player.getBlockPos().subtract(shift[0]);
                    BlockPos goal = to.add(shift[0]);
                    if (n[0] % 5 == 0 && f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", java.util.Map.of("x", String.valueOf(goal.getX()), "y", String.valueOf(goal.getY()),
                            "z", String.valueOf(goal.getZ()), "range", range, "partial", partial)) == 1) n[1]++;
                    if (n[0] % 40 == 1) seen.append(n[0]).append(" @ ").append(at.toShortString()).append(" y ").append(String.format(java.util.Locale.ROOT, "%.1f", player.getY())).append(" air ").append(player.getAir()).append("; ");
                    n[0]++;
                    boolean in = at.getX() >= -85 && at.getX() <= -80 && at.getZ() >= 33 && at.getZ() <= 37 && player.isTouchingWater();
                    boolean out = !in && player.isOnGround();
                    if (n[0] > WALK_OUT) throw new net.minecraft.test.GameTestException("Still in the pool after " + n[0] + " ticks, " + n[1] + " walks: " + seen);
                    context.assertTrue(out, "Out of the pool");
                    KindredMod.LOGGER.info("SHELTER POOL {}: out after {} ticks, {} walk(s), at {}; {}", name, n[0], n[1], at.toShortString(), seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The recorded ground, its portal with it. */
    private static void lay(TestContext context, BlockPos shift) {
        var world = context.getWorld();
        BlockPos min = new BlockPos(X0, Y0, Z0).add(shift), max = new BlockPos(X0 + NX - 1, Y0 + NY - 1, Z0 + NZ - 1).add(shift);
        for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) world.setChunkForced(x, z, true);
        FixtureGround.whenDone(context, () -> {
            var air = Blocks.AIR.getDefaultState();
            for (BlockPos p : BlockPos.iterate(min, max)) if (!world.getBlockState(p).isAir()) world.setBlockState(p, air, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) world.setChunkForced(x, z, false);
        });
        try (var names = NativeShelterPoolGameTests.class.getResourceAsStream(BOX + ".txt");
             var cells = new java.util.zip.InflaterInputStream(NativeShelterPoolGameTests.class.getResourceAsStream(BOX + ".bin"))) {
            var states = new String(names.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().map(NativeShelterPoolGameTests::state).toArray(BlockState[]::new);
            byte[] b = cells.readAllBytes();
            var at = new BlockPos.Mutable();
            int i = 0;
            for (int y = 0; y < NY; y++) for (int z = 0; z < NZ; z++) for (int x = 0; x < NX; x++, i += 2) {
                var state = states[(b[i] & 255) << 8 | b[i + 1] & 255];
                at.set(X0 + x + shift.getX(), Y0 + y, Z0 + z + shift.getZ());
                if (world.getBlockState(at) != state) world.setBlockState(at, state, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
            // Walled round, so nobody swims or walks off the recorded ground's edge.
            for (BlockPos p : BlockPos.iterate(min, max)) {
                boolean rim = p.getX() == min.getX() || p.getX() == max.getX() || p.getZ() == min.getZ() || p.getZ() == max.getZ() || p.getY() == min.getY();
                if (rim) world.setBlockState(p, Blocks.BEDROCK.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
        } catch (java.io.IOException failed) {
            throw new AssertionError("The recorded ground could not be read", failed);
        }
        // The world was kept after a teammate had dug the bank's gravel for flint, which let the player out: put back where the console
        // says it was dug, down to the ground under it, and the piece the teammate set down taken away.
        var air = Blocks.AIR.getDefaultState();
        var gravel = Blocks.GRAVEL.getDefaultState();
        world.setBlockState(new BlockPos(-80, 65, 36).add(shift), air, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        for (int[] dug : DUG) {
            for (BlockPos cell = new BlockPos(dug[0], dug[1], dug[2]).add(shift); world.getBlockState(cell).isAir(); cell = cell.down()) {
                world.setBlockState(cell, gravel, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
        }
    }

    private static BlockState state(String name) {
        try {
            return BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), "minecraft:" + name, true).blockState();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failed) {
            throw new AssertionError(name, failed);
        }
    }
}
