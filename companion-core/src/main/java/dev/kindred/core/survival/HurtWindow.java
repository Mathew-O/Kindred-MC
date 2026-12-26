package dev.kindred.core.survival;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * In plain terms (E-40t, for a log line only): adds up what a player loses to hits close together, and says so when it comes to
 * {@link #MUCH} health within {@link #SPAN} ticks, with what did it. No rule reads it.
 *
 * <p>Technical: once said, those hits are let go, so a player still being hurt is said again at the next {@link #MUCH}, never at
 * each hit. What it healed between is not taken off: this is what was taken from it, not the change in its health.
 */
public final class HurtWindow {
    /** Hits this many ticks apart or less are one burst: five seconds. */
    public static final int SPAN = 100;
    /** Three hearts. */
    public static final float MUCH = 6;

    private record Hit(long tick, float taken, String by) { }

    /** A burst: the health taken, over how many ticks from its first hit to its last, how many hits, and by what ("blaze 9.0, fire 1.0"). */
    public record Burst(float taken, long ticks, int hits, String by) { }

    private final Deque<Hit> hits = new ArrayDeque<>();

    /** A hit that took {@code taken} health at {@code tick}; the burst it completes, if it does. */
    public Optional<Burst> hit(long tick, float taken, String by) {
        if (!(taken > 0)) return Optional.empty();
        // A clock gone back (another server's tick count) is another life: nothing before it counts.
        if (!hits.isEmpty() && hits.peekLast().tick() > tick) hits.clear();
        while (!hits.isEmpty() && tick - hits.peekFirst().tick() > SPAN) hits.removeFirst();
        hits.addLast(new Hit(tick, taken, by));
        float sum = 0;
        for (Hit hit : hits) sum += hit.taken();
        if (sum < MUCH) return Optional.empty();
        Map<String, Float> each = new LinkedHashMap<>();
        for (Hit hit : hits) each.merge(hit.by(), hit.taken(), Float::sum);
        var said = new StringBuilder();
        each.forEach((what, much) -> said.append(said.isEmpty() ? "" : ", ").append(what).append(' ').append(String.format(Locale.ROOT, "%.1f", much)));
        var burst = new Burst(sum, tick - hits.peekFirst().tick(), hits.size(), said.toString());
        hits.clear();
        return Optional.of(burst);
    }
}
