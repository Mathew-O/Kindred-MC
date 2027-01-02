package dev.kindred.fabric;

import dev.kindred.core.construction.BlockSpec;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What each player knows it built (F-22c250a1): the cells of its own plans, each kept from its own digging for as long
 * as the block there is still the plan's. Asked by the one break rule, {@link RoamingEdits#breakDenial}, so a step never
 * chooses such a cell and the action never breaks it. Another player's blocks are no business of this. Game thread only.
 *
 * <p>Two things let it through, both read from where the player is and neither from which step asks: the block is where
 * its body is, or it is shut in, and then only a way out two blocks high beside it.
 */
final class OwnBuilt {
    private OwnBuilt() { }

    /** A kept cell: the plan it is of, and what must stand there ({@code spec} null: any fence or gate, or farmland). */
    record Claim(String plan, BlockSpec spec, boolean soil) {
        boolean matches(net.minecraft.block.BlockState state) {
            if (spec != null) return BuildRunner.spec(state).sameAs(spec);
            return soil ? state.getBlock() instanceof FarmlandBlock : state.isIn(BlockTags.FENCES) || state.isIn(BlockTags.FENCE_GATES);
        }
    }

    /** One player's record: its kept cells by dimension, made again whenever what they come from changes, and the step it is on. */
    interface Record {
        Claim at(String dimension, long cell);
        String step();
    }

    private static final Map<UUID, Record> RECORDS = new HashMap<>();
    /** The cells already said, so each is said once. */
    private static final Set<String> SAID = new HashSet<>();
    /** Cells a pocket may hold and still be one it is shut in. */
    private static final int POCKET = 64;

    static void register(UUID player, Record record) { RECORDS.put(player, record); }

    static void forget(UUID player) {
        RECORDS.remove(player);
        SAID.removeIf(line -> line.startsWith(player.toString()));
    }

    /** Null when the player may break {@code pos} as far as its own building goes; otherwise why not. */
    static String denial(ServerPlayerEntity player, BlockPos pos) {
        Record record = RECORDS.get(player.getUuid());
        if (record == null) return null;
        ServerWorld world = player.getServerWorld();
        Claim claim = record.at(world.getRegistryKey().getValue().toString(), pos.asLong());
        var state = world.getBlockState(pos);
        if (claim == null || !claim.matches(state)) return null;
        var shape = state.getCollisionShape(world, pos);
        if (!shape.isEmpty() && shape.getBoundingBox().offset(pos).intersects(player.getBoundingBox().contract(0.001))) {
            say(player, pos, "breaks", claim, "it is where its body is");
            return null;
        }
        if (wayOut(world, record, player.getBlockPos(), pos)) {
            say(player, pos, "breaks", claim, "it is shut in");
            return null;
        }
        say(player, pos, "keeps", claim, record.step());
        return "It built this";
    }

    private static void say(ServerPlayerEntity player, BlockPos pos, String what, Claim claim, String why) {
        if (!SAID.add(player.getUuid() + what + pos.asLong())) return;
        String at = pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
        if (what.equals("keeps")) KindredMod.LOGGER.info("F-22c250a1: {} keeps {} at {} from {}", player.getName().getString(), claim.plan(), at, why);
        else KindredMod.LOGGER.info("F-22c250a1: {} breaks its own {} at {}: {}", player.getName().getString(), claim.plan(), at, why);
    }

    private static boolean open(ServerWorld world, BlockPos at) {
        var state = world.getBlockState(at);
        // A door or a gate is a way out already: it is opened, not broken.
        return state.getBlock() instanceof DoorBlock || state.getBlock() instanceof FenceGateBlock || state.getCollisionShape(world, at).isEmpty();
    }

    private static boolean room(ServerWorld world, BlockPos feet) { return open(world, feet) && open(world, feet.up()); }

    /** The places it can walk to from {@code feet}, or null once there are more than a pocket holds. */
    private static Set<BlockPos> pocket(ServerWorld world, BlockPos feet) {
        var seen = new HashSet<BlockPos>();
        var next = new ArrayDeque<BlockPos>();
        seen.add(feet.toImmutable());
        next.add(feet.toImmutable());
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos to = at.offset(side), found = null;
                if (room(world, to)) {
                    // Straight on, dropping as far as a player does unhurt.
                    for (int down = 0; down <= 3 && found == null; down++) {
                        BlockPos under = to.down(down + 1);
                        if (!open(world, under) || !world.getFluidState(to.down(down)).isEmpty()) found = to.down(down);
                        else if (!open(world, to.down(down + 1))) break;
                    }
                } else if (open(world, at.up(2)) && room(world, to.up())
                        && world.getBlockState(to).getCollisionShape(world, to).getMax(Direction.Axis.Y) <= 1) {
                    found = to.up(); // A step up; never onto a fence or a wall.
                }
                if (found != null && seen.add(found)) {
                    if (seen.size() > POCKET) return null;
                    next.add(found);
                }
            }
        }
        return seen;
    }

    /**
     * Whether {@code cell} is a block of the way out of the pocket it is shut in: at foot or head height beside a place it
     * can walk to, and once one of such a pair is open, the other one of that pair and no more; with no wall beside it at
     * all (it stands high on its own roof), the block under its feet.
     */
    private static boolean wayOut(ServerWorld world, Record record, BlockPos feet, BlockPos cell) {
        Set<BlockPos> pocket = pocket(world, feet);
        if (pocket == null) return false;
        String dimension = world.getRegistryKey().getValue().toString();
        var beside = new HashSet<BlockPos>();
        var begun = new HashSet<BlockPos>();
        for (BlockPos at : pocket) {
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos foot = at.offset(side), head = foot.up();
                if (pocket.contains(foot)) continue;
                for (BlockPos each : new BlockPos[] {foot, head}) {
                    if (record.at(dimension, each.asLong()) != null && !open(world, each)) beside.add(each);
                }
                if (open(world, foot) != open(world, head)) {
                    BlockPos other = open(world, foot) ? head : foot;
                    if (record.at(dimension, other.asLong()) != null) begun.add(other);
                }
            }
        }
        if (!begun.isEmpty()) return begun.contains(cell);
        if (!beside.isEmpty()) return beside.contains(cell);
        return cell.equals(feet.down());
    }
}
