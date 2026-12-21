package dev.kindred.fabric;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/**
 * A closed hall staged in the Nether round where a fixture's player came out of its portal (F-25c6m5), for the Nether
 * fixtures that stage one: blaze reach, the lava rim. Built at the height the player came out at, never a fixed one: a
 * portal another test left, its inside at y 78, had the blaze-reach player come out under a floor laid at y 80 and
 * sealed there ("Stuck in a wall", CI run 50620973586, attempt 2). Every block it sets is kept and put back as the case
 * ends, passed or failed ({@link FixtureGround#keep}): a hall left standing was read as a fortress by the next test to come
 * out in it (the crossing test, "End: Blaze rods" where it asserts "End: Fortress", the same run, both attempts). The
 * portal it came out of, and its obsidian, are cleared with the rest unless the fixture keeps them (put back as the case
 * ends either way): a hall built at the height it came out at holds that portal, and a player left standing in it had
 * every dig refused, the sight line meeting the portal ("the line to its middle meets Block{minecraft:nether_portal}",
 * the same run's near case), and its view of the blaze cut by the frame.
 */
final class NetherHall {
    /** How far above the bedrock floor the hall's floor stays, and below the bedrock roof its roof. */
    static final int BEDROCK = 5;

    /** The block a fixture puts at a cell of the hall in place of the hall's own, or null to leave the hall's. */
    @FunctionalInterface
    interface Fill {
        BlockState at(int x, int y, int z);
    }

    private NetherHall() { }

    /**
     * A closed hall round {@code player}'s feet where it stands in the Nether, and the player set in its middle. Its
     * inside, air, runs {@code reach} out each way from the feet and from the feet's height up to under {@code roof}; its
     * shell, of {@code shell}, is the floor's {@code depth} layers under the feet, the roof {@code roof} up, and the walls
     * one past {@code reach}. {@code fill}, if not null, gives the block at a cell (x, y, z from the feet) in place of
     * the hall's own, or null to leave it (a lava floor, an inner wall). A nether portal and obsidian in it are left only
     * with {@code keepPortal}. The fixture's mobs already in it are taken away.
     * Fails the test if the hall would not fit between the bedrock floor and roof. Returns the feet.
     */
    static BlockPos build(TestContext context, ServerPlayerEntity player, int reach, int roof, int depth, BlockState shell, Fill fill,
                          boolean keepPortal) {
        ServerWorld nether = player.getServerWorld();
        BlockPos feet = build(context, nether, player.getBlockPos(), reach, roof, depth, shell, fill, keepPortal);
        player.extinguish();
        player.setVelocity(0, 0, 0);
        player.fallDistance = 0;
        player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYaw(), 0);
        return feet;
    }

    /**
     * As {@link #build(TestContext, ServerPlayerEntity, int, int, int, BlockState, Fill, boolean)}, round {@code feet} in
     * {@code nether} with no player yet: built before it sets out, where it will come out (F-25c6n4a's pre-staging), so its
     * first tick in the Nether is in the hall. Every block kept and put back. Returns the feet.
     */
    static BlockPos build(TestContext context, ServerWorld nether, BlockPos feet, int reach, int roof, int depth, BlockState shell, Fill fill,
                          boolean keepPortal) {
        context.assertTrue(feet.getY() - depth > nether.getBottomY() + BEDROCK && feet.getY() + roof < nether.getLogicalHeight() - BEDROCK,
                "The hall fits between the bedrock floor and roof: its floor at " + (feet.getY() - depth) + ", its roof at " + (feet.getY() + roof));
        BlockPos min = feet.add(-reach - 1, -depth, -reach - 1), max = feet.add(reach + 1, roof, reach + 1);
        FixtureGround.keep(context, nether, min, max);
        for (BlockPos at : BlockPos.iterate(min, max)) {
            var state = nether.getBlockState(at);
            if (keepPortal && (state.isOf(Blocks.NETHER_PORTAL) || state.isOf(Blocks.OBSIDIAN))) continue;
            int x = at.getX() - feet.getX(), y = at.getY() - feet.getY(), z = at.getZ() - feet.getZ();
            boolean wall = y < 0 || y == roof || Math.abs(x) == reach + 1 || Math.abs(z) == reach + 1;
            BlockState put = fill == null ? null : fill.at(x, y, z);
            // Without updates to neighbours: a portal block cleared with them breaks the rest of its portal as it goes.
            nether.setBlockState(at, put != null ? put : wall ? shell : Blocks.AIR.getDefaultState(),
                    net.minecraft.block.Block.NOTIFY_LISTENERS | net.minecraft.block.Block.FORCE_STATE);
        }
        nether.getEntitiesByClass(MobEntity.class, new Box(feet).expand(reach + 8, roof + 8, reach + 8), e -> true).forEach(MobEntity::discard);
        return feet;
    }
}
