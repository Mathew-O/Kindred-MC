package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * In plain terms: shut in below the sea with nothing else left, how often a player may open a block without knowing what is behind it.
 *
 * Technical: F-25c4eo6. A stay begins where it is shut in and goes on while it keeps within {@value #ALONG} blocks of there. After
 * {@value #SEALED} ticks of it a try may be made; {@value #MOST} a stay at most, no cell twice, and none after the first with less
 * health than the first was made with. What a try finds is not known here, nor asked for.
 */
public final class SeaTry {
    /** Ticks shut in before the first try, and tries a stay. */
    public static final int SEALED = 600, MOST = 4;
    /** How far it may move, in blocks along any axis, and still be in the same stay. */
    static final int ALONG = 16;
    /** Ticks it stays up once it is up. */
    public static final int STAYS_UP = 1200;
    /** Breath a block swum back costs, in ticks, and what is kept over it to close the way behind it. */
    static final int BACK_A_BLOCK = 10, TO_CLOSE = 60;

    private Cell from;
    private long since;
    private int made;
    private float firstHealth;
    private final Set<Cell> tried = new HashSet<>();

    /** Where it is this tick, and whether it is out: under open sky, or on ground over the sea. */
    public void at(Cell feet, boolean out, long now) {
        Objects.requireNonNull(feet, "feet");
        if (out) {
            forget();
            return;
        }
        if (from != null && Math.abs(feet.x() - from.x()) <= ALONG && Math.abs(feet.y() - from.y()) <= ALONG && Math.abs(feet.z() - from.z()) <= ALONG) return;
        forget();
        from = feet;
        since = now;
    }

    /** Ticks of this stay; none before one began. */
    public long shutFor(long now) { return from == null ? 0 : now - since; }

    /** Whether its first look out is still to come for its time alone: from where it was shut in until {@value #SEALED} ticks have passed, and not from there on. */
    public boolean due(long now) { return from != null && shutFor(now) < SEALED; }

    /** Whether another try may be made at {@code health}. */
    public boolean may(float health) { return from != null && made < MOST && (made == 0 || health >= firstHealth); }

    public boolean tried(Cell cell) { return tried.contains(cell); }

    /** A try begun at {@code cell}: counted at once, whatever comes of it. */
    public void begin(Cell cell, float health) {
        Objects.requireNonNull(cell, "cell");
        if (made++ == 0) firstHealth = health;
        tried.add(cell);
    }

    public int made() { return made; }

    public void forget() {
        from = null;
        made = 0;
        tried.clear();
    }

    /** The day ends here for it, in ticks of the day; what is left of it, at least, to go up hurt: up there it needs an animal, and none is looked for by night. */
    static final int DUSK = 12_500, DAY_LEFT = 1_500;

    /** Whether at {@code timeOfDay} it is day, with enough of it left to go up hurt and hungry. */
    public static boolean dayEnough(long timeOfDay) { return Math.floorMod(timeOfDay, 24_000L) <= DUSK - DAY_LEFT; }

    /** Whether {@code air} ticks of breath are no more than it needs to swim {@code blocks} back and close the way. */
    public static boolean turnsBack(int air, int blocks) { return air <= blocks * BACK_A_BLOCK + TO_CLOSE; }
}
