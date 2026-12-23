package dev.kindred.core.route;

import java.util.ArrayDeque;

/**
 * In plain terms: a player that has just walked down into the ground of its own accord is not brought straight back up to
 * where it walked down from, only to walk down again.
 *
 * Technical: pure (F-25c6k16, Amendment 4). A walk that takes the player {@value #DOWN} blocks or more below where it set out
 * leaves that place noted, from the last tick it was seen that low on it. A way back that ends within {@value #NEAR} blocks of
 * such a place is held for {@value #HELD} ticks. In the count on {@code 438ed28e} a player up a pit for wood was walked back
 * down it by "Head back up toward home", brought up by its own way back in two seconds, and walked down again until its search
 * time was gone.
 */
public final class WalkedDown {
    public static final int DOWN = 8, NEAR = 6, HELD = 2_400;
    private static final int KEPT = 8;

    private record Place(Cell from, long until) { }

    private final ArrayDeque<Place> places = new ArrayDeque<>();
    private Cell setOut;

    /** A walk set out from {@code from}; null for a task that is no such walk. */
    public void setOut(Cell from) { setOut = from; }

    /** Where it stands now, each tick. */
    public void at(Cell feet, long tick) {
        if (setOut == null || setOut.y() - feet.y() < DOWN) return;
        places.removeIf(place -> place.from().equals(setOut) || place.until() <= tick);
        places.addLast(new Place(setOut, tick + HELD));
        while (places.size() > KEPT) places.removeFirst();
    }

    /** The place near {@code end} it was walked down from lately, or null. */
    public Cell near(Cell end, long tick) {
        for (var place : places) if (place.until() > tick && place.from().squaredDistance(end) <= NEAR * NEAR) return place.from();
        return null;
    }

    /** Another life or another world: nothing walked down from. */
    public void forget() {
        places.clear();
        setOut = null;
    }
}
