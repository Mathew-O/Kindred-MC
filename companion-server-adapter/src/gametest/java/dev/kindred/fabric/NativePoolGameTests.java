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
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Two pools of one flooded cave on world 707 (F-25c4et, F-25c4eo): the run's own ground as e40c11r left it, its own lit portal
 * far below in it, its outermost cells bedrock. Every scene here is STAGED.
 */
public final class NativePoolGameTests implements FabricGameTest {
    /** The recorded box: its least corner in the run's own coordinates, and its size. */
    private static final int X0 = -16, Y0 = -58, Z0 = 48, NX = 57, NY = 143, NZ = 49;
    private static final String BOX = "/fixtures/e40c11r-707-pools";
    /** The run's portal: its frame's bottom-left corner. */
    private static final BlockPos FRAME = new BlockPos(-7, -54, 62);

    /**
     * STAGED as Sol drowned on world 707 at 7, 55, 77: on the way to the End, its leg's move elsewhere under way toward -5, 54, 86,
     * it has swum eleven blocks down a pool from the air at 9, 62, 79, and has 198 ticks of breath left. Its head out before
     * its breath is gone, and alive 600 ticks on.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "poolMove", tickLimit = 1400)
    public void onAMoveElsewhereItsBreathShortItGoesUpForAir(TestContext context) {
        run(context, "Pooler", List.of(new BlockPos(9, 62, 79), new BlockPos(9, 61, 79), new BlockPos(9, 60, 79), new BlockPos(9, 59, 79), new BlockPos(9, 58, 79),
                new BlockPos(8, 58, 79), new BlockPos(8, 57, 79), new BlockPos(8, 57, 78), new BlockPos(7, 57, 78), new BlockPos(7, 57, 77), new BlockPos(7, 56, 77),
                new BlockPos(7, 55, 77)), 198, new BlockPos(-5, 54, 86), 600, false);
    }

    /**
     * STAGED as Sol was held for 2,900 ticks about a pool on the same world, at 22, 61, 73: afloat in it, its portal far below and
     * to the west, the cave's way on under water. Out of the pool and not back in it within 1,500 ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "poolPortal", tickLimit = 3400)
    public void aboutAPoolOnTheWayToItsPortalItIsNotHeldThere(TestContext context) {
        run(context, "Holder", List.of(new BlockPos(23, 62, 73)), 300, null, 3000, true);
    }

    private static void run(TestContext context, String name, List<BlockPos> way, int breath, BlockPos move, int end, boolean pool) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, end + 300);
        BlockPos[] shift = new BlockPos[1];
        int[] n = {0, -1, 300, 0, 0};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    // Far off the test grid, the run's own heights kept.
                    shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - X0, 0, (p.getZ() >> 4 << 4) - Z0);
                    lay(context, shift[0]);
                    BlockPos frame = FRAME.add(shift[0]);
                    NativeSealedPortalGameTests.stage(context, f, way.getFirst().add(shift[0]),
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
                    var player = f.player();
                    // Along the way it is carried, a block a tick, its first cell for a few.
                    int step = Math.max(0, n[0]++ - 5);
                    BlockPos at = way.get(Math.min(step, way.size() - 1)).add(shift[0]);
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    if (step == 1 && move != null) f.runtime.campaignForTest(f.id).legMoveForTest(player, move.add(shift[0]));
                    context.assertTrue(step >= way.size() - 1, "Not there yet");
                    player.setAir(breath);
                    n[0] = 0;
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "Drowned or gone after " + n[0] + " ticks: " + seen);
                    n[0]++;
                    n[2] = Math.min(n[2], player.getAir());
                    if (n[1] < 0 && !player.isSubmergedInWater()) n[1] = n[0];
                    BlockPos at = player.getBlockPos().subtract(shift[0]);
                    boolean there = at.getX() >= 20 && at.getX() <= 27 && at.getZ() >= 69 && at.getZ() <= 75 && at.getY() >= 58 && at.getY() <= 66;
                    if (there) {
                        n[3]++;
                        n[4] = n[0];
                    }
                    var bots = f.runtime.panelBots(Actor.console());
                    if (n[0] % 40 == 1) seen.append(n[0]).append(": ").append(bots.isEmpty() ? "" : bots.getFirst().goalProgress()).append(" @ ")
                            .append(at.toShortString()).append(" air ").append(player.getAir()).append("; ");
                    if (pool) context.assertTrue(n[3] <= 1500, "Held about the pool: " + n[3] + " of " + n[0] + " ticks there; " + seen);
                    else context.assertTrue(n[2] > 0, "Its breath gone after " + n[0] + " ticks: " + seen);
                    context.assertTrue(n[0] >= end, "Watching");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("POOL {}: head out after {} ticks, least air {}; about the pool {} ticks, last at {}", name, n[1], n[2], n[3], n[4]);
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
        try (var names = NativePoolGameTests.class.getResourceAsStream(BOX + ".txt");
             var cells = new java.util.zip.InflaterInputStream(NativePoolGameTests.class.getResourceAsStream(BOX + ".bin"))) {
            var states = new String(names.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().map(NativePoolGameTests::state).toArray(BlockState[]::new);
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
    }

    private static BlockState state(String name) {
        try {
            return BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), "minecraft:" + name, true).blockState();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failed) {
            throw new AssertionError(name, failed);
        }
    }
}
