package dev.kindred.core.tactics;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In plain terms: a foe an AI player fought to no effect, neither of them once touching the other, is left alone for a
 * while so the player gets on with its work. It is fought again if it hurts the player, if it is in reach of a blow, if it
 * comes nearer by itself, or once the while is over; each fight to no effect after that makes the while longer.
 *
 * Technical: F-25c4er. In E-40's iteration 13 Sol fought one creeper, on a ledge across lava 4.2 off, 771 times in 198 game
 * minutes with no hit either way: the foe a failed fight leaves alone was fought all the same within five blocks. Kept by
 * foe; {@link #FIRST} ticks, doubled each time up to {@link #LONGEST}. Coming nearer is the foe's own move, never the
 * player's: it must have left the spot it was given up at and be {@link #NEARER} nearer than any fight with it has ended
 * at, or have gone {@link #LOOSE} from that spot, so not be held there after all, twice as far each time. A foe pacing its
 * ledge, a short one or a long, so ends it a bounded number of times.
 */
public final class Standoffs {
    public static final long FIRST = 600, LONGEST = 6_000;
    /** One given up for the edge between them (F-25c6i18): an edge does not go away as a foe behind a corner does. */
    public static final long EDGE_FIRST = 1_200;
    /** And how much nearer it must have come: a blaze hovers a block to and fro where it is. */
    public static final double EDGE_NEARER = 3.0;
    /** How far the foe must have come, and how much nearer it must be, to be fought again before its time. */
    public static final double NEARER = 1.0;
    /** How far from where it was given up the foe must have gone to count as free to come, doubled with each fight to no effect. */
    public static final double LOOSE = 3.0;
    /** This long after its time was up with no fight to no effect since, the next is a first one again. */
    public static final long FORGOTTEN = 12_000;
    private static final int KEPT = 64;

    /** Why a foe left alone is fought again. */
    public enum Again { TIME_UP, CAME_NEARER, IN_REACH, HURT_BY_IT }

    /** A foe left alone: since and until when, after how many fights, how far off it was, and the nearest any ended at. */
    public record Aside(long since, long until, int count, double distance, double nearest, double x, double y, double z) { }

    private final Map<UUID, Aside> kept = new HashMap<>();

    /** A fight with {@code foe} ended by itself with no hit either way, the foe at x, y, z and {@code distance} off. */
    public Aside toNoEffect(UUID foe, double distance, double x, double y, double z, long tick) {
        return toNoEffect(foe, distance, x, y, z, FIRST, tick);
    }

    /** As the last, left alone for {@code first} ticks the first time: across an edge, {@link #EDGE_FIRST}. */
    public Aside toNoEffect(UUID foe, double distance, double x, double y, double z, long first, long tick) {
        kept.values().removeIf(a -> tick - a.until() > FORGOTTEN);
        if (kept.size() >= KEPT && !kept.containsKey(foe)) return new Aside(tick, tick, 0, distance, distance, x, y, z);
        Aside before = kept.get(foe);
        int count = before == null ? 1 : before.count() + 1;
        long time = Math.min(LONGEST, first << Math.min(count - 1, 10));
        var aside = new Aside(tick, tick + time, count, distance, before == null ? distance : Math.min(before.nearest(), distance), x, y, z);
        kept.put(foe, aside);
        return aside;
    }

    /** A hit landed, on it or by it: it is a fight like any other, with nothing held against it. */
    public void touched(UUID foe) {
        kept.remove(foe);
    }

    /** Whether {@code foe} is left alone at {@code tick}. */
    public boolean aside(UUID foe, long tick) {
        Aside a = kept.get(foe);
        return a != null && tick < a.until();
    }

    /** What is kept of {@code foe}, left alone or not. */
    public Optional<Aside> of(UUID foe) {
        return Optional.ofNullable(kept.get(foe));
    }

    /**
     * A look at {@code foe}, now {@code distance} off at x, y, z: why it is to be fought again, said once, or empty while it
     * is left alone still, or was not. {@code inReach}: seen, and near enough for a blow to land, so an ordinary fight.
     */
    public Optional<Again> look(UUID foe, double distance, double x, double y, double z, boolean hurtByIt, boolean inReach, long tick) {
        return look(foe, distance, x, y, z, hurtByIt, inReach, false, tick);
    }

    /**
     * As the last; {@code acrossAnEdge}: given up for the edge between them (F-25c6i18). How far it has gone from its spot then says nothing: a blaze
     * flies where it likes, and the edge is still there. Only its coming nearer does.
     */
    public Optional<Again> look(UUID foe, double distance, double x, double y, double z, boolean hurtByIt, boolean inReach, boolean acrossAnEdge, long tick) {
        Aside a = kept.get(foe);
        if (a == null || a.since() == a.until()) return Optional.empty();
        if (hurtByIt) {
            kept.remove(foe);
            return Optional.of(Again.HURT_BY_IT);
        }
        double dx = x - a.x(), dy = y - a.y(), dz = z - a.z();
        double moved = Math.sqrt(dx * dx + dy * dy + dz * dz);
        boolean nearer = moved >= NEARER && distance <= a.nearest() - (acrossAnEdge ? EDGE_NEARER : NEARER) || !acrossAnEdge && moved >= LOOSE * Math.pow(2, a.count() - 1);
        if (tick < a.until() && !nearer && !inReach) return Optional.empty();
        Again why = tick >= a.until() ? Again.TIME_UP : inReach ? Again.IN_REACH : Again.CAME_NEARER;
        // Its count is kept: the next fight to no effect leaves it alone for longer.
        long over = Math.min(tick, a.until());
        kept.put(foe, new Aside(over, over, a.count(), a.distance(), a.nearest(), a.x(), a.y(), a.z()));
        return Optional.of(why);
    }
}
