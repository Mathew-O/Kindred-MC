package dev.kindred.core.survival;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In plain terms (F-25c4ey1, for log lines only): which mobs a player has seen on one errand, how far off each was when it first
 * came into sight, and how long after that it first hurt the player. No rule reads it.
 *
 * <p>Technical: pure. One is kept an errand; a mob that hurts the player before it was ever seen is told as such, once.
 */
public final class MobSightings {
    /** A first blow: ticks since the mob was first seen and how far off it was at the last look before, or both -1 if never seen. */
    public record Blow(long since, double lastOff) { }

    private static final class Mob {
        long first = -1;
        double off = -1;
        boolean struck;
    }

    private final Map<UUID, Mob> mobs = new HashMap<>();
    private int seen, struckBy;

    /** A look at {@code tick} finds {@code mob} in sight, {@code off} blocks away: true the first time. */
    public boolean looks(UUID mob, double off, long tick) {
        var known = mobs.computeIfAbsent(mob, id -> new Mob());
        known.off = off;
        if (known.first >= 0) return false;
        known.first = tick;
        seen++;
        return true;
    }

    /** It hurts the player at {@code tick}: told the first time. */
    public Optional<Blow> strikes(UUID mob, long tick) {
        var known = mobs.computeIfAbsent(mob, id -> new Mob());
        if (known.struck) return Optional.empty();
        known.struck = true;
        struckBy++;
        return Optional.of(known.first < 0 ? new Blow(-1, -1) : new Blow(tick - known.first, known.off));
    }

    /** How many it has seen, and by how many it was hurt. */
    public int seen() { return seen; }
    public int struckBy() { return struckBy; }
}
