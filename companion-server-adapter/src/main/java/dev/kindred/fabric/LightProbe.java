package dev.kindred.fabric;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;

/** THROWAWAY, never merged (F-22c236): the sky over a player as its goal begins, and over the same cell forty ticks on. */
final class LightProbe {
    private record Due(ServerWorld world, BlockPos cell, long at, String said) { }
    private static final java.util.List<Due> DUE = new java.util.ArrayList<>();
    private static boolean hooked;

    private static String test() {
        try {
            var name = Class.forName("dev.kindred.fabric.FixtureBounds").getMethod("currentTest").invoke(null);
            return String.valueOf(name);
        } catch (ReflectiveOperationException | LinkageError none) { return "none"; }
    }

    private static String read(ServerWorld world, BlockPos cell) {
        return "sky " + world.isSkyVisible(cell) + " light " + world.getLightLevel(LightType.SKY, cell) + " over "
                + (world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, cell.getX(), cell.getZ()) - cell.getY());
    }

    static void begun(ServerPlayerEntity player, String goal) {
        if (player == null) return;
        var world = player.getServerWorld();
        if (!world.getDimension().hasSkyLight()) return;
        if (!hooked) {
            hooked = true;
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
                for (var it = DUE.iterator(); it.hasNext(); ) {
                    var due = it.next();
                    if (server.getTicks() < due.at) continue;
                    it.remove();
                    KindredMod.LOGGER.info("LIGHT236 {}; then {}", due.said, due.world.isChunkLoaded(due.cell) ? read(due.world, due.cell) : "unloaded");
                }
            });
        }
        BlockPos cell = player.getBlockPos().up().toImmutable();
        DUE.add(new Due(world, cell, world.getServer().getTicks() + 40L, test() + " " + goal + " at " + cell.toShortString() + ": " + read(world, cell)));
    }
}
