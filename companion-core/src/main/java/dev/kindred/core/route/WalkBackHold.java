package dev.kindred.core.route;

import java.util.ArrayDeque;

/**
 * In plain terms: with no pickaxe a player that wants up first walks back the way it came. Where that gets it nowhere it climbs, and does
 * not walk back again after each step to the wall.
 *
 * Technical: F-25c6k33. The walk back was asked for before the stair at every step, and ended a cell or two off, no higher: "to the wall"
 * and "back the way it came" by turns, 76 to 81 times in CI's scene and for whole stays in full games. Here a walk is held once one has
 * ended no higher and no further back along the way in, or once it is asked for again from about where one was begun before. A level walk
 * that does get further back is none of that: a long level way ends its every leg level. It is held until the player stands {@link #UP}
 * over where that walk began, or {@link #TIME} ticks pass without its getting higher, or it is somewhere else.
 */
public final class WalkBackHold {
    /**
     * Blocks up at which the walk back is worth another look, and ticks without getting higher after which it is too: a step dug by hand in
     * deepslate is three blocks of some 300 each.
     */
    public static final int UP = KeptClimb.UP, TIME = 1_200;
    /** Across from where one began, still about there; and farther than this it is somewhere else. */
    public static final int SAME = 3, AWAY = 16;
    /** Ticks without being given again after which a walk under way was dropped. */
    static final int GAP = 200;
    /** Walks remembered, and for how long. */
    static final int KEPT = 8, REMEMBERED = 2 * TIME;

    /** Walks from about one place after which a way back followed to its end is held as it is asked for once more (F-25c6k48). */
    public static final int ASKED = 4;

    /** {@code vain}: it ended no higher and no further back. */
    private record Begun(Cell at, int along, long tick, boolean vain) { }

    /** Whether a walk asked for from about where one began is still none of that if it is further back along the way by then. */
    private final boolean nearerGoes;

    public WalkBackHold() { this(false); }

    /**
     * {@code nearerGoes}: for a way back that is followed to its end, down through its dips too, and comes by the same place twice (F-25c6k48): from
     * near where a leg began it is held only no further back along the way than that leg was, and only after {@value #ASKED} such legs, or as many that
     * ended no higher and no further back. Held at the second asking, two players in three were sent to climb by hand from where main was away within 300
     * ticks (thirty games' consoles, the lead's count).
     */
    public WalkBackHold(boolean nearerGoes) { this.nearerGoes = nearerGoes; }

    private final ArrayDeque<Begun> begun = new ArrayDeque<>();
    /** The walk under way: where it began, and how far along the way in that is. */
    private Cell from;
    private int fromAlong;
    private long givenAt;
    private boolean ended;
    private Cell held;
    private int highest;
    private long since;
    private boolean toTell;

    /** Asked at {@code feet}, {@code along} the way in, before a walk back is given: whether it is held. A walk under way goes on. */
    public boolean holds(Cell feet, int along, long now) { return holds(feet, along, now, true); }

    /** The same; {@code higher}: whether the way back ends higher than {@code feet}. One that does not is no better for having climbed {@link #UP}. */
    public boolean holds(Cell feet, int along, long now, boolean higher) {
        if (from != null && !ended) {
            if (now - givenAt <= GAP) return false;
            from = null; // Dropped for something else on its way.
        }
        if (from != null) {
            boolean vain = feet.y() <= from.y() && along >= fromAlong;
            begun.addLast(new Begun(from, fromAlong, now, vain));
            if (begun.size() > KEPT) begun.removeFirst();
            if (held == null && vain && !nearerGoes) hold(from, feet, now);
            from = null;
            ended = false;
        }
        if (held != null) {
            if (feet.y() > highest) {
                highest = feet.y();
                since = now;
            }
            if (higher && feet.y() >= held.y() + UP || now - since >= TIME || across(held, feet) > AWAY) {
                held = null;
                begun.clear();
            }
            return held != null;
        }
        begun.removeIf(walk -> now - walk.tick() > REMEMBERED);
        int here = 0, vain = 0;
        for (Begun walk : begun) {
            if (walk.vain()) vain++;
            if (feet.y() <= walk.at().y() && across(walk.at(), feet) <= SAME && !(nearerGoes && along < walk.along())) here++;
            if (nearerGoes ? Math.max(here, vain) >= ASKED : here > 0) {
                hold(walk.at(), feet, now);
                return true;
            }
        }
        return false;
    }

    /** A walk back was given at {@code feet}. Given again before it ends, it is the same walk. */
    public void given(Cell feet, int along, long now) {
        givenAt = now;
        if (from != null) return;
        from = feet;
        fromAlong = along;
        ended = false;
    }

    /** The walk back ended. One refused or cut short is no walk to judge by. */
    public void ended(boolean completed) {
        if (completed) ended = from != null;
        else from = null;
    }

    /** Where the walk is held from, once for each hold, for its line; else null. */
    public Cell tell() {
        if (!toTell || held == null) return null;
        toTell = false;
        return held;
    }

    public void reset() {
        begun.clear();
        from = held = null;
        ended = toTell = false;
    }

    private void hold(Cell at, Cell feet, long now) {
        held = at;
        highest = Math.max(at.y(), feet.y());
        since = now;
        toTell = true;
    }

    private static int across(Cell a, Cell b) { return Math.max(Math.abs(a.x() - b.x()), Math.abs(a.z() - b.z())); }
}
