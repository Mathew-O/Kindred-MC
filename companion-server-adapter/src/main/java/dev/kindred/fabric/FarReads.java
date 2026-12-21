package dev.kindred.fabric;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * DIAGNOSTIC ONLY (F-22c135j2's census, on a branch never merged): counts, per call site, the knowledge-query predicates that
 * read a remembered cell's block from the world. Log only: {@link #note} returns the world's answer it is given, unchanged.
 * Per site: reads; far reads (the cell out of sight from the player's eyes, or past the perception radius, at the read);
 * disagreements (the world answer is not the remembered kind); far disagreements (a disagreement on a far read: what the
 * read told the player that it could not see). One summary line a minute of server time, since the server's start.
 */
final class FarReads {
    private FarReads() {}

    private static final java.util.Map<String, long[]> COUNTS = new java.util.concurrent.ConcurrentHashMap<>();
    private static long saidAt = Long.MIN_VALUE / 2;

    /** Counts the read and returns {@code answer}, unchanged. */
    static boolean note(String site, ServerPlayerEntity player, BlockPos pos, boolean answer) {
        try {
            boolean far = far(player, pos);
            long[] c = COUNTS.computeIfAbsent(site, k -> new long[4]);
            c[0]++;
            if (far) c[1]++;
            if (!answer) c[2]++;
            if (!answer && far) c[3]++;
            long now = player.getServer().getTicks();
            if (now - saidAt >= 1200) {
                saidAt = now;
                var lines = new StringBuilder();
                new java.util.TreeMap<>(COUNTS).forEach((s, n) -> lines.append(' ').append(s).append(" reads=").append(n[0]).append(" far=").append(n[1])
                        .append(" disagree=").append(n[2]).append(" farDisagree=").append(n[3]).append(';'));
                KindredMod.LOGGER.info("F-22c135j2 diag far reads since start:{}", lines);
            }
        } catch (RuntimeException ignored) {
            // A diagnostic never changes the answer.
        }
        return answer;
    }

    private static final java.util.Map<String, Long> BUCKETS = new java.util.concurrent.ConcurrentHashMap<>();
    private static long bucketsSaidAt = Long.MIN_VALUE / 2;

    /** Counts one event under {@code site.bucket}; one summary line a minute of server time. Log only. */
    static void count(net.minecraft.server.MinecraftServer server, String site, String bucket) {
        try {
            BUCKETS.merge(site + "." + bucket, 1L, Long::sum);
            long now = server.getTicks();
            if (now - bucketsSaidAt >= 1200) {
                bucketsSaidAt = now;
                var lines = new StringBuilder();
                new java.util.TreeMap<>(BUCKETS).forEach((k, n) -> lines.append(' ').append(k).append('=').append(n).append(';'));
                KindredMod.LOGGER.info("F-22c135 diag counts since start:{}", lines);
            }
        } catch (RuntimeException ignored) {
            // A diagnostic never changes anything.
        }
    }

    /** Out of sight from its eyes (a block in the way), or past the perception radius. */
    private static boolean far(ServerPlayerEntity player, BlockPos pos) {
        Vec3d eye = player.getEyePos();
        Vec3d to = Vec3d.ofCenter(pos);
        double r = dev.kindred.core.route.Sight.HORIZONTAL_RADIUS;
        if (eye.squaredDistanceTo(to) > r * r) return true;
        var hit = player.getServerWorld().raycast(new RaycastContext(eye, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK && !hit.getBlockPos().equals(pos);
    }
}
