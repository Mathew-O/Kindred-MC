package dev.kindred.fabric;

import net.minecraft.block.ShapeContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Where to step to see a block in reach (E-75a), as a person does round a corner of its own wall before using a furnace
 * or a chest. One for each thing that asks: it keeps the walk it gave until that walk ends, does not give one that
 * brought it no nearer again, and after {@value #TRIES} walks, or with nowhere to stand, sets the block aside a while.
 */
final class SightWalk {
    private static final int TRIES = 6;
    private static final long ASIDE = 2400;

    private BlockPos sought, stand;
    private final Set<Long> failed = new HashSet<>();
    private final Map<Long, Long> aside = new HashMap<>();
    private int walks, gaveUp;
    private double from;
    private boolean ended;
    private String why = "";

    /** The nearest cell it can stand in, in reach of {@code block}, from which the block is seen. */
    static Optional<BlockPos> stand(ServerWorld world, BlockPos at, BlockPos block, Set<Long> not) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos cell : BlockPos.iterate(block.add(-3, -2, -3), block.add(3, 1, 3))) {
            double d = cell.getSquaredDistance(at);
            if (d >= bestDistance || cell.equals(at) || not.contains(cell.asLong())
                    || !world.isChunkLoaded(cell) || !PortalRunCampaign.standable(world, cell)) continue;
            Vec3d eyes = Vec3d.ofBottomCenter(cell).add(0, 1.62, 0);
            if (eyes.squaredDistanceTo(Vec3d.ofCenter(block)) > 4.0 * 4.0
                    || !NativePlayerBody.seen(world, eyes, block, ShapeContext.absent())) continue;
            bestDistance = d;
            best = cell.toImmutable();
        }
        return Optional.ofNullable(best);
    }

    /**
     * The cell to walk to for a sight of {@code block}, or none: then it is set aside, {@link #why} says why, and what the
     * asker does without it has the turn.
     */
    Optional<BlockPos> next(ServerPlayerEntity player, BlockPos block, long tick) {
        if (aside(block, tick)) return Optional.empty();
        BlockPos at = player.getBlockPos();
        if (!block.equals(sought)) {
            sought = block.toImmutable();
            stand = null;
            failed.clear();
            walks = 0;
        }
        if (stand != null) {
            if (!ended) return Optional.of(stand);
            walks++;
            if (Math.sqrt(at.getSquaredDistance(stand)) > from - 0.5) failed.add(stand.asLong());
            stand = null;
        }
        ended = false;
        var found = walks < TRIES ? stand(player.getServerWorld(), at, block, failed) : Optional.<BlockPos>empty();
        if (found.isEmpty()) {
            why = walks < TRIES ? "nowhere in sight of it to stand" : "no sight of it after its walks";
            aside.put(block.asLong(), tick + ASIDE);
            gaveUp++;
            sought = null;
            KindredMod.LOGGER.info("E-75a: {} gives up {} for sight: {}", player.getGameProfile().getName(), block.toShortString(), why);
            return Optional.empty();
        }
        stand = found.get();
        from = Math.sqrt(at.getSquaredDistance(stand));
        if (walks == 0) KindredMod.LOGGER.info("E-75a: {} walks to see {}", player.getGameProfile().getName(), block.toShortString());
        return found;
    }

    /** The walk it gave has ended, however it went: the next ask judges it. */
    void ended() {
        ended = stand != null;
    }

    /** As {@link #ended()}, for a walk that has these arguments: any other walk is not this one. Whether it was. */
    boolean ended(Map<String, String> args) {
        if (stand == null || !String.valueOf(stand.getX()).equals(args.get("x")) || !String.valueOf(stand.getY()).equals(args.get("y"))
                || !String.valueOf(stand.getZ()).equals(args.get("z"))) return false;
        ended = true;
        return true;
    }

    /** It sees the block: nothing is sought. */
    void seen(BlockPos block) {
        gaveUp = 0;
        if (block.equals(sought)) {
            sought = null;
            stand = null;
        }
    }

    boolean aside(BlockPos block, long tick) {
        return tick < aside.getOrDefault(block.asLong(), 0L);
    }

    /** How often it has given up on a sight since it last had one. */
    int gaveUp() {
        return gaveUp;
    }

    String why() {
        return why;
    }

    /** The walk to a stand, as a task's arguments. */
    static Map<String, String> to(BlockPos stand) {
        return Map.of("x", String.valueOf(stand.getX()), "y", String.valueOf(stand.getY()), "z", String.valueOf(stand.getZ()), "range", "0.5");
    }
}
