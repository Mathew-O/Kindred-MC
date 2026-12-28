package dev.kindred.core.survival;

import java.util.Optional;

/**
 * In plain terms: a player whose plan has nothing for it to do does not stand about: after ten seconds, unless it is waiting for
 * something on purpose, it goes on somewhere else.
 *
 * Technical: F-25c4fp. Decides when a move elsewhere is begun ahead of the stuck watchdog's own; the move itself, and the
 * watchdog's clock, are the campaign's. Asked once a pass of the plan. The purposes a player may stand for are here and nowhere
 * else. No model call, no clock of the watchdog's touched. Not safe for more than one thread.
 */
public final class NoStep {
    /** How long on end with no step before it moves on, in ticks. */
    public static final int STAND = 200;
    /** How many early moves on end without progress; after them only the watchdog's own. */
    public static final int MOVES = 3;

    /** What a player with no step may be standing for, the first that holds being the answer. */
    public enum Purpose {
        NOT_LISTED("a wait not on the list"),
        FORTRESS("at the fortress, left out for now"),
        SHELTER("dug in for the night"),
        NIGHT("night, under the sky"),
        MOB("a hostile near"),
        SEA("shut in below the sea, its look out is due"),
        HEALING("healing, and it can"),
        FURNACE("its furnace burning in reach"),
        PORTAL("its portal's cooldown"),
        HAND_OVER("a hand-over under way"),
        OWN_WATER("its own poured water beside it, its obsidian's step set aside for a while"),
        EDGE("lava or a drop beside it");

        private final String said;

        Purpose(String said) { this.said = said; }

        public String said() { return said; }
    }

    /**
     * What the player is in, as facts of its own. {@code listed} is false when the plan is empty in words other than "no
     * feasible step"; {@code ownWater} when the water it poured for obsidian still stands in reach, it carries none, and a step at that obsidian is
     * set aside: that ends by itself; {@code hurt} with {@code foodLevel} and {@code foodHeld} tell whether standing would heal it;
     * {@code seaDue} when shut in below the sea it will open a block to look once it has been there long enough ({@link SeaTry#due}): that ends by itself.
     */
    public record Seen(boolean listed, boolean fortress, boolean dugIn, boolean nightUnderSky, boolean hostileNear, boolean hurt,
                       int foodLevel, boolean foodHeld, boolean furnaceBurning, boolean portalCooldown, boolean handingOver, boolean edge, boolean ownWater, boolean seaDue) { }

    /** What to do now: nothing; {@code hold} for a purpose, said the first time; or move, the {@code n}th on end. */
    public record Answer(boolean move, int n, Purpose hold, boolean say, long stood) { }

    private static final Answer NOTHING = new Answer(false, 0, null, false, 0);

    private long since = Long.MIN_VALUE, last = Long.MIN_VALUE;
    private int moves;
    private Purpose said;

    /** The purpose it stands for, if any. */
    public static Optional<Purpose> purpose(Seen s) {
        if (!s.listed()) return Optional.of(Purpose.NOT_LISTED);
        if (s.fortress()) return Optional.of(Purpose.FORTRESS);
        if (s.dugIn()) return Optional.of(Purpose.SHELTER);
        if (s.nightUnderSky()) return Optional.of(Purpose.NIGHT);
        if (s.hostileNear()) return Optional.of(Purpose.MOB);
        // Its look out waits longer than this does: moved on along the bottom first, it never came to it (F-25c4eo6).
        if (s.seaDue()) return Optional.of(Purpose.SEA);
        // Health comes back by itself only from eighteen food up: under it, with nothing to eat, it would wait for ever.
        if (s.hurt() && (s.foodLevel() >= 18 || s.foodHeld())) return Optional.of(Purpose.HEALING);
        if (s.furnaceBurning()) return Optional.of(Purpose.FURNACE);
        if (s.portalCooldown()) return Optional.of(Purpose.PORTAL);
        if (s.handingOver()) return Optional.of(Purpose.HAND_OVER);
        if (s.ownWater()) return Optional.of(Purpose.OWN_WATER);
        if (s.edge()) return Optional.of(Purpose.EDGE);
        return Optional.empty();
    }

    /** A pass of the plan with a step in it, or a move elsewhere under way: its standing is over. */
    public void step() {
        since = Long.MIN_VALUE;
        said = null;
    }

    /** Progress, as the watchdog counts it: its early moves may begin again. */
    public void progress() { moves = 0; }

    public int moves() { return moves; }

    /** What it stands for now, as last told; null when it stands for nothing. */
    public Purpose held() { return said; }

    /** A pass of the plan with no step, at {@code tick}. {@code seen} is asked for only once it has stood its time. */
    public Answer none(long tick, java.util.function.Supplier<Seen> seen) {
        if (since == Long.MIN_VALUE || tick < last) since = tick;
        last = tick;
        long stood = tick - since;
        if (stood < STAND || moves >= MOVES) return NOTHING;
        Optional<Purpose> held = purpose(seen.get());
        if (held.isPresent()) {
            boolean say = held.get() != said;
            said = held.get();
            return new Answer(false, moves, held.get(), say, stood);
        }
        // Its water waited for till its step's time aside was up: the ten seconds begin again then, as its plan has that step once more.
        if (said == Purpose.OWN_WATER) {
            since = tick;
            said = null;
            return NOTHING;
        }
        moves++;
        step();
        return new Answer(true, moves, null, true, stood);
    }
}
