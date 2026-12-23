package dev.kindred.core.atlas;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * In plain terms: a hungry player's walk back to where it saw animals. Which place it is going to, whether it is getting
 * nearer, and when to leave a place it cannot get to and try another.
 *
 * Technical: F-25c4ey. Pure. A place refused {@link #REFUSALS} times, with no way to make to it, or no {@link #GAIN} blocks
 * gained in {@link #STALL} ticks of going, is left for {@link #ASIDE} ticks; and it is not the next one taken, until another
 * has been or the player stands {@link #ELSEWHERE} off where it gave it up. A walk broken off (not asked for in
 * {@link #BROKEN_OFF} ticks, its own steps aside) begins its count afresh from where the player then stands; but broken off
 * {@link #BREAKS} times with no {@link #GAIN} blocks gained on the nearest it ever was, it is left too, or a walk drawn back
 * each time would never end.
 */
public final class HerdWalk {
    /** How far off a place may be, across. */
    public static final int REACH = 256;
    public static final int ASIDE = 2400, STALL = 600, REFUSALS = 3, GAIN = 4, BROKEN_OFF = 40, ELSEWHERE = 32, BREAKS = 6;

    /** What to do now: nothing known; go to {@code herd}, {@code off} blocks away, by a made way or by a walk; or it was just left, and why. */
    public record Step(What what, Herds.Herd herd, double off, boolean begun, boolean makeWay, String why) { }

    public enum What { NONE, GO, LEFT }

    private static final Step NOTHING = new Step(What.NONE, null, 0, false, false, "");

    private final Map<Atlas.Place, Long> aside = new HashMap<>();
    private Atlas.Place to, givenUp, givenUpFrom;
    /** The nearest since it last began, and the nearest ever on the way to this place, across its breaks. */
    private double nearest, best;
    private long gainedAt, touchedAt;
    private int refusals, breaks;

    /** The next step from {@code here} at {@code tick}, among the places {@code allowed} takes. */
    public Step ask(Herds herds, Atlas.Place here, long tick, Predicate<Herds.Herd> allowed) {
        aside.values().removeIf(until -> until <= tick);
        boolean brokenOff = tick - touchedAt > BROKEN_OFF;
        touchedAt = tick;
        var going = to;
        var herd = going == null ? null : herds.nearest(here, REACH, known -> known.at().equals(going) && allowed.test(known)).orElse(null);
        boolean begun = herd == null;
        if (begun) {
            herd = herds.nearest(here, REACH, known -> allowed.test(known) && !aside.containsKey(known.at()) && !justGivenUp(known.at(), here)).orElse(null);
            to = herd == null ? null : herd.at();
            if (herd == null) return NOTHING;
            givenUp = null;
        } else if (brokenOff) breaks++;
        double off = herd.at().flatDistance(here);
        if (begun || off <= best - GAIN) {
            best = off;
            breaks = 0;
        }
        if (breaks >= BREAKS) return left(herd, here, tick, "broken off " + breaks + " times, no nearer than " + Math.round(best) + " blocks");
        if (begun || brokenOff || off <= nearest - GAIN) {
            nearest = off;
            gainedAt = tick;
            refusals = 0;
        }
        if (refusals >= REFUSALS || tick - gainedAt > STALL) return left(herd, here, tick, "no nearer than " + Math.round(nearest) + " blocks");
        return new Step(What.GO, herd, off, begun, refusals > 0, "");
    }

<<<<<<< HEAD
    /** Whether a walk to a place is under way at {@code tick}: begun, not left, and asked for lately (F-25c4ey3). */
    public boolean walking(long tick) { return to != null && tick - touchedAt <= STALL; }
=======
    /** Whether there is a place to go to from {@code here}, asked without setting out. */
    public boolean knows(Herds herds, Atlas.Place here, long tick, Predicate<Herds.Herd> allowed) {
        return herds.nearest(here, REACH, known -> allowed.test(known) && aside.getOrDefault(known.at(), tick) <= tick && !justGivenUp(known.at(), here)).isPresent();
    }
>>>>>>> a617bd5bb112db50eb609c9f1e84aaddd50f5fe2

    /** One of its own steps ended at {@code tick}, {@code refused} for want of a way or not: the time it took is no breaking off. */
    public void ended(long tick, boolean refused) {
        touchedAt = tick;
        if (refused && to != null) refusals++;
    }

    /** No way can be made to the place it is going to: left. */
    public Step noWay(Herds.Herd herd, Atlas.Place here, long tick) { return left(herd, here, tick, "no way there"); }

    private Step left(Herds.Herd herd, Atlas.Place here, long tick, String why) {
        aside.put(herd.at(), tick + ASIDE);
        givenUp = herd.at();
        givenUpFrom = here;
        to = null;
        return new Step(What.LEFT, herd, herd.at().flatDistance(here), false, false, why);
    }

    private boolean justGivenUp(Atlas.Place place, Atlas.Place here) {
        return place.equals(givenUp) && here.flatDistance(givenUpFrom) < ELSEWHERE;
    }
}
