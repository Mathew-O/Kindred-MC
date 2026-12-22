package dev.kindred.fabric;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.SetAside;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * In plain terms: a player still under its own roof that cannot yet walk to a tree it knows does not give the tree up. It
 * holds the tree until it is up, and asks again then. A walk refused up on the surface gives the tree up for a while, as
 * before.
 *
 * Technical: F-25c4cr3. Pure: no Minecraft object; memory only, no saved key. Before this, every refused walk to a log
 * went through {@link SetAside#avoid}: the log for 2,400 ticks, and its column until the player had also moved eight off.
 * From under its own roof three below the top, in F-25c4cr2's fixture runs, its walks to all three known trees were
 * refused in one tick, and at the top all three were kept out and it explored away (11 of 20 runs).
 *
 * Under cover means below ground (the campaign's {@code underground}), or in a pit or shaft of its own (the campaign's
 * {@code inPit}: the ground two or more over its feet on at least three sides, as it sees them), and not within
 * {@value #BAND} blocks under where it last stood up (F-25c4ag's band, as for the hungry climb and F-25c4cr2's count).
 * The pit was added at the lead's word: in F-25c4cr2's narrow-ridge scene the sky opened over its own one-wide stair two
 * below the top, the hold let go there, and the walk asked again from the stair was refused and set aside. Once
 * F-25c6q2's {@code Rim.enclosedBelowRim} walk-fill lands, it may stand in for the pit here, for wider stairs.
 *
 * {@link #covered} judges a place, and keeps where it last stood up. {@link #refused} takes a refused walk to logs:
 * <ul>
 * <li>Under cover, the log's column is held, with no set-aside. While held, the gather passes it over, and the plan falls
 * through to its climb.</li>
 * <li>Up, the walk is set aside exactly as before: {@code avoid(log, column, not a pool)}, from where it stands.</li>
 * </ul>
 * {@link #pass} lets every held column go at the first pass not under cover. {@link #clear} empties it (a new spell, a
 * death). Its size is bounded to {@value #MAX} columns, the oldest dropped first.
 */
final class CoveredWalkHold {
    /** Columns held at most; the oldest is dropped first. */
    static final int MAX = 64;
    /** How far below where it last had open sky still counts as up, and within how far of it (F-25c4ag's band). */
    static final int BAND = 3, BAND_REACH = 32;

    /** What became of a refused walk to logs. */
    enum Outcome { HELD, HELD_AGAIN, SET_ASIDE }

    private final LinkedHashMap<Long, Cell> held = new LinkedHashMap<>();
    private boolean up;
    private int upX, upY, upZ;

    /**
     * Whether a player {@code below} ground or not, in a pit of its own or not, at ({@code x}, {@code y}, {@code z}) is
     * under cover. Neither below nor in a pit, it is up, and the place is kept for the band.
     */
    boolean covered(boolean below, boolean pit, int x, int y, int z) {
        if (!below && !pit) {
            up = true;
            upX = x;
            upY = y;
            upZ = z;
            return false;
        }
        boolean inBand = up && y >= upY - BAND
                && (long) (x - upX) * (x - upX) + (long) (y - upY) * (y - upY) + (long) (z - upZ) * (z - upZ) <= (long) BAND_REACH * BAND_REACH;
        return !inBand;
    }

    /** A planning pass, {@code covered} or not: a pass not under cover lets every held column go. Returns how many. */
    int pass(boolean covered) {
        if (covered || held.isEmpty()) return 0;
        int let = held.size();
        held.clear();
        return let;
    }

    /**
     * A walk to the log at {@code log} refused, the player at {@code feet}, {@code covered} there. Under cover, its column is
     * held and nothing is set aside. Otherwise it is set aside in {@code aside}, as the campaign's {@code avoid} for a walk
     * always did.
     */
    Outcome refused(Cell log, boolean covered, SetAside aside, long tick, Cell feet) {
        if (!covered) {
            aside.avoid(log, true, false, tick, feet);
            return Outcome.SET_ASIDE;
        }
        long key = column(log.x(), log.z());
        boolean fresh = !held.containsKey(key);
        held.put(key, feet);
        if (held.size() > MAX) {
            Iterator<Map.Entry<Long, Cell>> oldest = held.entrySet().iterator();
            oldest.next();
            oldest.remove();
        }
        return fresh ? Outcome.HELD : Outcome.HELD_AGAIN;
    }

    /** Whether the log at ({@code x}, {@code z}) is held: passed over by the gather while under cover. */
    boolean held(int x, int z) {
        return held.containsKey(column(x, z));
    }

    /** How many columns are held. */
    int size() {
        return held.size();
    }

    /** A new spell, or a death: nothing held. */
    void clear() {
        held.clear();
    }

    private static long column(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }
}
