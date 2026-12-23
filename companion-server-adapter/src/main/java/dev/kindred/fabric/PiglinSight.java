package dev.kindred.fabric;

import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * In plain terms (F-25c6p2 (i)): a piglin an AI player in the Nether has seen and lost sight of is still one it keeps clear
 * of, where it last saw it, until it can see that spot empty, sees the piglin dead, or 600 ticks pass
 * ({@link PiglinSightMemory}). F-25c6p's hold on the steps toward the fortress and its blazes, and F-25c6p1's stop of one
 * under way, read a piglin seen or remembered, so a step on is not given the moment a piglin drops out of sight.
 *
 * Technical: the world's side of the memory, read from its own eyes only (adults, {@code canSee}; a spot's patch by rays
 * from its eyes), brought up to date once a tick from the body's tick in the Nether.
 */
final class PiglinSight {
    /** How far it looks for piglins, as F-25c6p1 looks. */
    private static final double LOOK = 32;
    private static final Map<UUID, PiglinSightMemory> MEMORIES = new HashMap<>();

    private PiglinSight() {}

    static PiglinSightMemory memory(ServerPlayerEntity player) {
        return MEMORIES.computeIfAbsent(player.getUuid(), id -> new PiglinSightMemory());
    }

    /** Whether it is in the Nether, where piglins are kept clear of. */
    static boolean nether(ServerPlayerEntity player) {
        return player.getServerWorld().getRegistryKey() == net.minecraft.world.World.NETHER;
    }

    /**
     * The memory brought up to date with what its eyes see now, once a tick, in the Nether: each adult piglin seen is kept
     * where it is; one remembered and seen dead, or whose spot and the blocks around it are all in sight with no piglin
     * there, or unseen {@link PiglinSightMemory#CAP} ticks, is let go. Returns the ids seen now.
     */
    static Set<UUID> update(ServerPlayerEntity player) {
        var memory = memory(player);
        long now = player.getServerWorld().getTime();
        // Once a tick: a second read the same tick gives the first's sightings, with no second look.
        if (memory.updatedAt == now) return memory.seenNow;
        Set<UUID> seenNow = new HashSet<>();
        memory.updatedAt = now;
        memory.seenNow = seenNow;
        if (!nether(player)) {
            memory.clear();
            return seenNow;
        }
        var visible = player.getServerWorld().getEntitiesByClass(PiglinEntity.class, player.getBoundingBox().expand(LOOK, 16, LOOK),
                piglin -> piglin.isAlive() && !piglin.isBaby() && player.canSee(piglin));
        for (var piglin : visible) seenNow.add(piglin.getUuid());
        for (var piglin : visible) {
            memory.seen(piglin.getUuid(), piglin.getX(), piglin.getY(), piglin.getZ(), StrongholdLeg.followRange(piglin), now);
        }
        var forgotten = new ArrayList<PiglinSightMemory.Forgotten>();
        for (var s : memory.all()) {
            if (seenNow.contains(s.id())) continue;
            if (player.getServerWorld().getEntity(s.id()) instanceof PiglinEntity piglin && !piglin.isAlive() && player.canSee(piglin)) {
                var gone = memory.seenDead(s.id());
                if (gone != null) forgotten.add(gone);
            }
        }
        forgotten.addAll(memory.refresh(now, seenNow, s -> patchSeenEmpty(player, s, visible)));
        for (var f : forgotten) {
            KindredMod.LOGGER.info("{} F-25c6p2: forgets the piglin it saw at {}, {}", player.getName().getString(),
                    BlockPos.ofFloored(f.sighting().x(), f.sighting().y(), f.sighting().z()).toShortString(), f.why());
        }
        return seenNow;
    }

    /**
     * What the memory holds, as last brought up to date (no second look), for a log line (F-25c6p3): piglins seen within 8,
     * within 16 and at all, and remembered unseen; with gold worn, "not looking".
     */
    static String counts(ServerPlayerEntity player) {
        var memory = memory(player);
        if (player.getServerWorld().getTime() - memory.updatedAt > 1) return "not looking (gold worn)";
        int near = 0, mid = 0, seen = 0, remembered = 0;
        for (var s : memory.all()) {
            if (!memory.seenNow.contains(s.id())) { remembered++; continue; }
            double d = Math.sqrt(player.squaredDistanceTo(s.x(), s.y(), s.z()));
            seen++;
            if (d <= 8) near++;
            if (d <= 16) mid++;
        }
        return "seen within 8 " + near + ", within 16 " + mid + ", at all " + seen + "; remembered unseen " + remembered;
    }

    /** The nearest piglin it perceives within that piglin's follow range of it: how far, and whether seen now or remembered. */
    record Nearest(double distance, boolean seen) {
        String how() { return seen ? "seen" : "remembered"; }
    }

    /**
     * The nearest piglin it perceives with no gold worn within that piglin's follow range of it, seen now or remembered
     * (F-25c6p2 (i)); null when none, with gold worn, or outside the Nether. The memory's own bounds (its spot seen empty,
     * seen dead, {@link PiglinSightMemory#CAP} ticks) end a hold on a remembered one.
     */
    static Nearest nearestWithinReach(ServerPlayerEntity player) {
        if (!nether(player) || StrongholdLeg.wearsGold(player)) return null;
        Set<UUID> seenNow = update(player);
        Nearest best = null;
        for (var s : memory(player).all()) {
            double d = Math.sqrt(player.squaredDistanceTo(s.x(), s.y(), s.z()));
            if (d > s.range()) continue;
            boolean seen = seenNow.contains(s.id());
            if (best == null || d < best.distance() || d == best.distance() && seen) best = new Nearest(d, seen);
        }
        return best;
    }

    /**
     * The spot a remembered piglin was last seen at and the blocks around it, at its height: every one in sight from its
     * eyes (a block with no room for a piglin counts as seen) and no piglin it sees there.
     */
    static boolean patchSeenEmpty(ServerPlayerEntity player, PiglinSightMemory.Sighting s, List<PiglinEntity> visible) {
        var world = player.getServerWorld();
        BlockPos spot = BlockPos.ofFloored(s.x(), s.y() + 0.2, s.z());
        Vec3d eyes = player.getEyePos();
        return PiglinSightMemory.patchSeenEmpty(spot.getX(), spot.getY(), spot.getZ(), new PiglinSightMemory.Patch() {
            @Override public PiglinSightMemory.Sight sight(int x, int y, int z) {
                BlockPos cell = new BlockPos(x, y, z);
                Vec3d middle = Vec3d.ofCenter(cell);
                if (eyes.squaredDistanceTo(middle) > LOOK * LOOK) return PiglinSightMemory.Sight.UNSEEN;
                var hit = world.raycast(new RaycastContext(eyes, middle, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
                if (hit.getType() == HitResult.Type.MISS) return PiglinSightMemory.Sight.OPEN;
                // Its own face is the first thing the line meets: a solid cell, seen.
                return hit instanceof net.minecraft.util.hit.BlockHitResult block && block.getBlockPos().equals(cell)
                        ? PiglinSightMemory.Sight.SOLID : PiglinSightMemory.Sight.UNSEEN;
            }
            @Override public boolean piglinAt(int x, int y, int z) {
                for (var piglin : visible) {
                    var at = piglin.getBlockPos();
                    if (at.getX() == x && at.getZ() == z && Math.abs(at.getY() - y) <= 1) return true;
                }
                return false;
            }
        });
    }
}
