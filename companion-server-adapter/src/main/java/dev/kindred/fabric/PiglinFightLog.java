package dev.kindred.fabric;

import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * In plain terms (F-25c6p5, log only): two console lines for each fight with a piglin in the Nether, one when the fight is
 * chosen and one at the first blow a piglin lands on the player in it. Each says how many piglins it saw within 8, within 16
 * and at any distance, how many it remembers and does not see, and whether the way it came gives a way back; the second also
 * says whether the piglin that struck was one it saw. They are read for F-25c6p3's turn-back line; no rule reads them.
 *
 * Technical: the counts are {@link PiglinSight}'s memory as last brought up to date, never a second look: with gold worn the
 * memory is not kept and the line says so. The one count from the world itself, the piglins within 16 it never saw, is a
 * diagnostic for the corpus reader, marked so in the line; no rule may read it.
 */
final class PiglinFightLog {
    /** A fight chosen this soon after the last one told is the same fight: no second start line. */
    static final long SAME_FIGHT = 1200;

    private record Open(long startedAt, BooleanSupplier wayBack) { }

    private static final Map<UUID, Open> OPEN = new HashMap<>();
    private static final Map<UUID, Long> TOLD = new HashMap<>();

    private PiglinFightLog() {}

    /**
     * A fight with a piglin is chosen (the campaign's "Fight piglin"): said once a fight, with {@code wayBack} asked again at
     * its first blow.
     */
    static void started(ServerPlayerEntity player, BooleanSupplier wayBack) {
        if (!PiglinSight.nether(player)) return;
        long now = player.getServerWorld().getTime();
        Long told = TOLD.get(player.getUuid());
        if (told != null && now - told < SAME_FIGHT) return;
        TOLD.put(player.getUuid(), now);
        OPEN.put(player.getUuid(), new Open(now, wayBack));
        KindredMod.LOGGER.info("{} F-25c6p5: piglin fight starts: health {}, armour {}; {}; way back {}",
                player.getName().getString(), String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()), player.getArmor(),
                counts(player), wayBack.getAsBoolean() ? "on its trail" : "none on its trail");
    }

    /**
     * Each tick of its body, before the memory is brought up to date: a blow landed last tick by a piglin, the first in a fight
     * told, is said with what the memory held when it landed. A fight with no blow in {@link #SAME_FIGHT} ticks is let go.
     */
    static void tick(ServerPlayerEntity player) {
        Open open = OPEN.get(player.getUuid());
        if (open == null) return;
        long now = player.getServerWorld().getTime();
        if (now - open.startedAt() > SAME_FIGHT || !PiglinSight.nether(player) || !player.isAlive()) {
            OPEN.remove(player.getUuid());
            return;
        }
        if (player.maxHurtTime <= 0 || player.hurtTime != player.maxHurtTime) return;
        var source = player.getRecentDamageSource();
        if (source == null || !(source.getAttacker() instanceof PiglinEntity by)) return;
        OPEN.remove(player.getUuid());
        var memory = PiglinSight.memory(player);
        String hitter;
        if (!kept(player, memory)) hitter = "not looking";
        else if (memory.seenNow.contains(by.getUuid())) hitter = "one it saw";
        else if (memory.all().stream().anyMatch(s -> s.id().equals(by.getUuid()))) hitter = "one it remembered, not seen";
        else hitter = "one it never saw";
        KindredMod.LOGGER.info("{} F-25c6p5: first piglin blow, {} ticks in: health {}, armour {}; by {}; {}; way back {}",
                player.getName().getString(), now - open.startedAt(), String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()),
                player.getArmor(), hitter, counts(player), open.wayBack().getAsBoolean() ? "on its trail" : "none on its trail");
    }

    /** Whether the memory was brought up to date last tick or this one: kept, with no gold worn. */
    private static boolean kept(ServerPlayerEntity player, PiglinSightMemory memory) {
        return player.getServerWorld().getTime() - memory.updatedAt <= 1;
    }

    /** What the memory holds: seen within 8, 16 and at all, remembered unseen; and the never-seen diagnostic. */
    private static String counts(ServerPlayerEntity player) {
        var memory = PiglinSight.memory(player);
        if (!kept(player, memory)) return "not looking (gold worn); " + neverSeen(player, Set.of());
        int near = 0, mid = 0, seen = 0, remembered = 0;
        for (var s : memory.all()) {
            if (!memory.seenNow.contains(s.id())) { remembered++; continue; }
            double d = Math.sqrt(player.squaredDistanceTo(s.x(), s.y(), s.z()));
            seen++;
            if (d <= 8) near++;
            if (d <= 16) mid++;
        }
        var held = new java.util.HashSet<UUID>();
        for (var s : memory.all()) held.add(s.id());
        return "seen within 8 " + near + ", within 16 " + mid + ", at all " + seen + "; remembered unseen " + remembered + "; "
                + neverSeen(player, held);
    }

    /** Diagnostic only, never read by a rule: adult piglins within 16 that the memory does not hold. */
    private static String neverSeen(ServerPlayerEntity player, Set<UUID> held) {
        int n = player.getServerWorld().getEntitiesByClass(PiglinEntity.class, player.getBoundingBox().expand(16),
                piglin -> piglin.isAlive() && !piglin.isBaby() && player.squaredDistanceTo(piglin) <= 16 * 16
                        && !held.contains(piglin.getUuid())).size();
        return "[diagnostic, no rule reads it: never seen within 16 " + n + "]";
    }
}
