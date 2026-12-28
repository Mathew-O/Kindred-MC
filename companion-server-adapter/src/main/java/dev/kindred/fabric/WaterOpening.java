package dev.kindred.fabric;

import dev.kindred.fabric.PortalRunCampaign.Task;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;

/**
 * In plain terms: a player that swam out of its tunnel, saw no air and came back shuts the hole it swam out by, and digs on in the dry. It
 * doesn't swim the same way again and again.
 *
 * Technical: F-25c4eo7. The walk out of the water is refused where it begins only together with this: with a pickaxe, blocks enough, and not a
 * second time from about one place ({@link #may}). Else nothing is refused, and it is as without it. 8675309 Echo, its coal mined out of the wall
 * to a flooded cave, swam 13 blocks up into it and back 280 times.
 */
final class WaterOpening {
    /** Blocks it has at least, and how far from the last place it shut one it may again. */
    static final int BLOCKS = 8, ELSEWHERE = 8;
    /** Ticks it may take, how far it may drift from where it began, and the breath at which its head goes before the hole: a bob over the top doesn't cost so much. */
    private static final int LIMIT = 200, DRIFT = 3, BREATH = 200;
    static final String LABEL = "Get out of the water: shut the opening at ";
    /** The walk's argument that lets it be refused where it begins, and the reason it then gives. */
    static final String ARGUMENT = "shuts", REFUSED = "Route to its goal is under water to air it turned back from; the opening is shut instead";

    private final PortalRunCampaign campaign;
    private BlockPos last;
    private List<BlockPos> cells = List.of();
    private long began;
    private int put;

    WaterOpening(PortalRunCampaign campaign) { this.campaign = campaign; }

    void died() {
        last = null;
        cells = List.of();
    }

    /** Whether it could shut one where it is. */
    boolean may(ServerPlayerEntity player) {
        return cells.isEmpty() && SeaWayOut.pickaxe(player) && campaign.wayBlocks(player) >= BLOCKS && (last == null || !last.isWithinDistance(player.getBlockPos(), ELSEWHERE));
    }

    /** Whether {@code into}, where its way first goes under, is an opening beside a body at {@code feet}. */
    static boolean beside(BlockPos feet, BlockPos into) {
        return into != null && Math.abs(into.getX() - feet.getX()) + Math.abs(into.getZ() - feet.getZ()) == 1 && Math.abs(into.getY() - feet.getY()) <= 1;
    }

    /** Its way by {@code into} was refused: that opening, its head's cell first. */
    void refused(ServerPlayerEntity player, BlockPos into, long now) {
        BlockPos feet = player.getBlockPos();
        if (!beside(feet, into)) return;
        BlockPos side = into.withY(feet.getY()).toImmutable();
        last = feet.toImmutable();
        cells = List.of(side.up(), side);
        began = now;
        put = 0;
    }

    Optional<Task> step(NativePlayerBody body, long now) {
        if (cells.isEmpty()) return Optional.empty();
        var player = body.entity();
        var world = player.getServerWorld();
        long open = cells.stream().filter(cell -> PortalRunCampaign.passable(world, cell)).count();
        boolean over = now - began > LIMIT || !player.getBlockPos().isWithinDistance(last, DRIFT) || player.getAir() <= BREATH;
        if (open == 0 || over) {
            KindredMod.LOGGER.info("F-25c4eo7: {} at {} {} the opening it swam out by at {}: {} block(s) put, {} left, {} other side(s) open to water, breath {} (tick {})", player.getName().getString(), player.getBlockPos().toShortString(),
                    open == 0 ? "has shut" : "lets be", cells.getLast().toShortString(), put, campaign.wayBlocks(player), otherSides(world, last, cells.getLast()),
                    player.getAir(), now);
            cells = List.of();
            return Optional.empty();
        }
        for (BlockPos cell : cells) {
            if (!PortalRunCampaign.passable(world, cell)) continue;
            Optional<Task> place = campaign.placeBlock(body, cell, LABEL + cell.toShortString());
            if (place.isPresent()) return place;
        }
        return Optional.empty();
    }

    /** Sides of its cell but {@code shut} with water at its feet or its head: an opening wider than one side. */
    private static long otherSides(net.minecraft.server.world.ServerWorld world, BlockPos feet, BlockPos shut) {
        return net.minecraft.util.math.Direction.Type.HORIZONTAL.stream().map(feet::offset).filter(side -> !side.equals(shut))
                .filter(side -> world.getFluidState(side).isIn(FluidTags.WATER) || world.getFluidState(side.up()).isIn(FluidTags.WATER)).count();
    }

    /** One of its blocks went in. */
    void placed(String label) { if (label.startsWith(LABEL)) put++; }
}
