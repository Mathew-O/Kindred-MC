package dev.kindred.fabric;

import net.minecraft.block.BlockState;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Locale;

/**
 * In plain terms: a line in the log when a player is hit standing on a block it set itself, over a drop or lava, and a second later whether it is still up there.
 *
 * Technical: F-25c6n37. Log only, read by no rule. The consoles tell of a hit on a bridge only when it hurts much or throws the player off, so how many hits a player on its bridge stands was not known. A blow a
 * shield takes whole is told as well: it pushes all the same.
 */
final class OwnFootingHits {
    /** The last blocks it set, how far down the ground is looked for, the least drop told of, and the ticks to the second line. */
    static final int SET = 64, DOWN = 64, OPEN = 4, AFTER = 20;

    private final ArrayDeque<BlockPos> set = new ArrayDeque<>();
    private long hitAt = -1;
    private double hitX, hitY, hitZ;

    /** Whether {@code at} is one of the last blocks it set (F-25c6n37's rest). */
    boolean own(BlockPos at) { return set.contains(at); }

    /** How near its own block it is told of a ghast, how far it looks for one, how often, and the ticks without a line to it that make it gone. */
    static final int GHAST_BY = 3, GHAST_LOOK = 64, GHAST_EVERY = 5, GHAST_GONE = 100;
    private long ghastSince = -1, ghastSeen;

    /** Log only (F-25c6n37): a ghast comes in sight of a player on or by a block of its own over a drop, and when it has been out of its sight for {@link #GHAST_GONE} ticks. */
    private void ghast(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        long now = world.getTime();
        if (now % GHAST_EVERY != 0 || world.getRegistryKey() != net.minecraft.world.World.NETHER) return;
        if (ghastSince < 0) {
            BlockPos under = player.getBlockPos().down();
            if (set.stream().noneMatch(at -> at.isWithinDistance(under, GHAST_BY) && below(player, at) != null)) return;
        }
        var seen = world.getEntitiesByClass(net.minecraft.entity.mob.GhastEntity.class, player.getBoundingBox().expand(GHAST_LOOK), mob -> mob.isAlive() && player.canSee(mob)).stream()
                .min(java.util.Comparator.comparingDouble(player::squaredDistanceTo));
        if (seen.isPresent()) {
            ghastSeen = now;
            if (ghastSince >= 0) return;
            ghastSince = now;
            KindredMod.LOGGER.info("F-25c6n37: {} has a ghast in sight, {} off, on or by its own blocks at {}", player.getName().getString(),
                    String.format(Locale.ROOT, "%.1f", Math.sqrt(player.squaredDistanceTo(seen.get()))), player.getBlockPos().toShortString());
        } else if (ghastSince >= 0 && (now - ghastSeen >= GHAST_GONE || player.isDead())) {
            KindredMod.LOGGER.info("F-25c6n37: {} has that ghast out of sight, {} ticks after it came", player.getName().getString(), ghastSeen - ghastSince);
            ghastSince = -1;
        }
    }

    /** A block of its own put down. */
    void placed(BlockPos at) {
        if (set.size() >= SET) set.removeFirst();
        set.addLast(at.toImmutable());
    }

    /** A hit, hurt or not: told once a second, on a block of its own with {@link #OPEN} or more open under it. */
    void hit(ServerPlayerEntity player, BlockPos support, DamageSource source, float taken) {
        var world = player.getServerWorld();
        long now = world.getTime();
        if (hitAt >= 0 && now - hitAt < AFTER || !set.contains(support) || source.getAttacker() == null) return;
        String below = below(player, support);
        if (below == null) return;
        hitAt = now;
        hitX = player.getX();
        hitY = player.getY();
        hitZ = player.getZ();
        var by = source.getAttacker();
        var with = source.getSource();
        KindredMod.LOGGER.info("F-25c6n37: {} hit on a block of its own at {}, {} under it: by {}{} {} off, {} health taken, {}{}", player.getName().getString(), support.toShortString(), below,
                Registries.ENTITY_TYPE.getId(by.getType()).getPath(), with == null || with == by ? "" : "'s " + Registries.ENTITY_TYPE.getId(with.getType()).getPath(),
                String.format(Locale.ROOT, "%.1f", Math.sqrt(player.squaredDistanceTo(by))), String.format(Locale.ROOT, "%.1f", taken), player.isSneaking() ? "crouched" : "standing", player.isBlocking() ? ", its shield up" : "");
    }

    /** Once a tick: a second after a hit told of, or at its death before that, where it is. */
    void tick(ServerPlayerEntity player) {
        if (ghastSince >= 0 || !set.isEmpty()) ghast(player);
        if (hitAt < 0) return;
        boolean dead = player.isDead();
        if (!dead && player.getServerWorld().getTime() - hitAt < AFTER) return;
        double fell = hitY - player.getY();
        KindredMod.LOGGER.info("F-25c6n37: {} {} after that hit: {} across, {} down{}", player.getName().getString(), dead ? "dead" : fell > 1.2 ? "off it" : "still up there",
                String.format(Locale.ROOT, "%.1f", Math.hypot(player.getX() - hitX, player.getZ() - hitZ)), String.format(Locale.ROOT, "%.1f", fell), player.isInLava() ? ", in lava" : "");
        hitAt = -1;
    }

    private static String below(ServerPlayerEntity player, BlockPos support) {
        var world = player.getServerWorld();
        for (int down = 1; down <= DOWN; down++) {
            BlockPos at = support.down(down);
            if (at.getY() < world.getBottomY()) return "no ground";
            if (!world.isChunkLoaded(at)) return null;
            if (world.getFluidState(at).isIn(FluidTags.LAVA)) return "lava " + down;
            BlockState state = world.getBlockState(at);
            if (!state.getCollisionShape(world, at).isEmpty() || !state.getFluidState().isEmpty()) return down > OPEN ? "a drop of " + (down - 1) : null;
        }
        return "a drop of over " + DOWN;
    }
}
