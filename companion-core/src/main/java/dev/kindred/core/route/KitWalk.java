package dev.kindred.core.route;

import java.util.List;
import java.util.Optional;

/**
 * In plain terms: a player that died somewhere goes back there for its things the way it had gone in, and lets it be for good if it can't get there.
 *
 * Technical: pure (F-25c4iq). Of what the player remembered itself: the cells it stood in from the last open sky to where it died, the shortest way over them ({@link WayBack}), followed down a leg at a
 * time. To where that way begins, and with none to the place itself, it is the walk's own planner that finds the way, {@value #LEVEL_LEG} blocks at a time at most. A leg that brings it no nearer is a miss;
 * {@value #TRIES} running, or {@value #LASTS} ticks since the death, and the walk is over.
 */
public final class KitWalk {
    public static final int LEG = 14, LEVEL_LEG = 128, TRIES = 3;
    public static final long LASTS = 12_000;
    /** How near a cell of its way it counts as on it, and how much nearer a walk that fell short must have brought it to be no miss. */
    static final int ON = 2, NEARER = 6;
    /** A way in that ends further than this from where it died isn't the way there. */
    static final int ENDS = 4;
    /** How long a leg is held to, if nothing says that it ended. */
    static final long LEG_LASTS = 800;

    /** The next walk: where to, and whether by its own remembered steps. */
    public record Step(Cell to, boolean own) { }

    private final List<Cell> way;
    private final long diedAt;
    private int reached = -1, misses;
    private Step given;
    private double givenFrom;
    private long givenAt;
    private String why;

    public KitWalk(List<Cell> wayIn, Cell died, long diedAt) {
        this.diedAt = diedAt;
        var back = wayIn.size() > 1 && within(wayIn.getLast(), died, ENDS) ? WayBack.shortest(wayIn, List.of()) : List.<Cell>of();
        this.way = back.isEmpty() ? List.of(died) : back.reversed();
    }

    /** The next leg from {@code feet}; empty once it is at the end of its way, or the walk is over. */
    public Optional<Step> next(Cell feet, long now) {
        if (why != null) return Optional.empty();
        if (now - diedAt > LASTS) {
            over("its things are long gone, " + (now - diedAt) + " ticks since");
            return Optional.empty();
        }
        int nearest = way.size() - 1;
        for (int i = way.size() - 2; i >= 0; i--) if (way.get(i).squaredDistance(feet) < way.get(nearest).squaredDistance(feet)) nearest = i;
        boolean on = within(way.get(nearest), feet, ON);
        if (on) reached = nearest;
        if (arrived(feet)) return Optional.empty();
        // Asked again while it walks, the leg is the one it is on: taken for a new one each time, every walk ended as one that had brought it no nearer.
        if (given != null && now - givenAt <= LEG_LASTS && !within(given.to(), feet, ON)) return Optional.of(given);
        Cell to = on ? way.get(Math.min(reached + (misses == 0 ? LEG : ON), way.size() - 1)) : way.get(Math.max(reached, 0));
        double off = Math.sqrt(to.squaredDistance(feet));
        if (!on && off > LEVEL_LEG) {
            double part = LEVEL_LEG / off;
            to = new Cell((int) Math.round(feet.x() + (to.x() - feet.x()) * part), (int) Math.round(feet.y() + (to.y() - feet.y()) * part), (int) Math.round(feet.z() + (to.z() - feet.z()) * part));
            off = LEVEL_LEG;
        }
        given = new Step(to, on);
        givenFrom = off;
        givenAt = now;
        return Optional.of(given);
    }

    /** At the end of its way: what is done there is not the walk's. */
    public boolean arrived(Cell feet) { return within(way.getLast(), feet, ON); }

    /** A walk to {@code to} has ended with the player at {@code feet}. Counted only for the leg it was: near its end the next one is given out already, and isn't judged by it. */
    public void ended(Cell to, Cell feet) {
        if (given == null || why != null || !given.to().equals(to)) return;
        double off = Math.sqrt(given.to().squaredDistance(feet));
        if (off <= ON || givenFrom - off >= NEARER) misses = 0;
        else if (++misses >= TRIES) over("no way on toward " + given.to().x() + ", " + given.to().y() + ", " + given.to().z() + (given.own() ? " of its own way" : "") + ", tried " + TRIES + " times");
        given = null;
    }

    /** Whether its last leg brought it no nearer: from down a hole the next one won't either, till it is out of it. */
    public boolean missed() { return misses > 0; }

    public void over(String reason) { if (why == null) why = reason; }

    /** Why it is over, or null while it is not. */
    public String why() { return why; }

    /** The steps of its own way from daylight; 0 with none. */
    public int steps() { return way.size() - 1; }

    /** Where its way begins, or the place itself. */
    public Cell begins() { return way.getFirst(); }

    private static boolean within(Cell a, Cell b, int most) { return a.squaredDistance(b) <= (long) most * most; }
}
