package dev.kindred.core.survival;

import java.util.List;
import java.util.function.IntPredicate;

/**
 * The hotbar slot a thing made ready goes into (F-25c4fr): never one that holds what was itself made ready a moment ago,
 * while any other can be given up. In e40c14 a player digging gravel over for flint readied its table and its gravel by turns
 * in one slot, over a thousand times, and set neither down.
 */
public final class ReadySlot {
    private ReadySlot() { }

    /** How long a thing made ready counts as needed by what the player is doing: half a minute. */
    public static final long NEEDED_TICKS = 600;

    /** No such time: never made ready, never seen in use. */
    public static final long NEVER = Long.MIN_VALUE / 2;

    /**
     * What a hotbar slot holds. With no slot free, the later of these goes only when nothing earlier can: water where it does
     * not stay poured (the Nether); a tool or the like kept to hand; a block, a torch, or the only food on the hotbar; and last
     * of all the only water bucket on it, which breaks a fall only from there (E-07d).
     */
    public enum Held {
        EMPTY(0), LOOSE(0), USELESS_WATER(0), KEPT(1), BLOCK(2), TORCH(2), ONLY_FOOD(2), ONLY_WATER(3);

        private final int last;

        Held(int last) { this.last = last; }
    }

    /**
     * One hotbar slot.
     *
     * @param held what it holds
     * @param readied the tick its thing was last made ready, or {@link #NEVER}
     * @param used the tick its thing was last seen in the hand, or {@link #NEVER}
     * @param spared a sword, the only sword or axe, or the tool in the hand: not put away
     */
    public record Slot(Held held, long readied, long used, boolean spared) {
        /** Made ready a moment ago, for what the player is doing now. */
        public boolean needed(long now) { return held != Held.EMPTY && now - readied <= NEEDED_TICKS; }

        /** The same slot as if its thing had not been made ready. */
        public Slot notReadied() { return new Slot(held, NEVER, used, spared); }
    }

    /**
     * The slot that is free to take without putting anything needed away: an empty one, else one holding a loose thing, else the
     * last block while another block stays; -1 with none.
     */
    public static int free(List<Slot> hotbar, long now) {
        for (int s = 0; s < hotbar.size(); s++) if (hotbar.get(s).held() == Held.EMPTY) return s;
        for (int s = 0; s < hotbar.size(); s++) if (hotbar.get(s).held() == Held.LOOSE && !hotbar.get(s).needed(now)) return s;
        if (hotbar.stream().filter(slot -> slot.held() == Held.BLOCK).count() < 2) return -1;
        for (int s = hotbar.size() - 1; s >= 0; s--) if (hotbar.get(s).held() == Held.BLOCK && !hotbar.get(s).needed(now)) return s;
        return -1;
    }

    /**
     * The slot a thing made ready goes into: a {@link #free} one; else of those not needed the one used longest ago, in the
     * order {@link Held} gives; else, all needed, the one made ready longest ago. Of equals, the last.
     */
    public static int choose(List<Slot> hotbar, long now) {
        int free = free(hotbar, now);
        if (free >= 0) return free;
        int best = -1;
        for (int s = 0; s < hotbar.size(); s++) {
            Slot slot = hotbar.get(s);
            if (slot.spared() || slot.needed(now)) continue;
            if (best < 0 || before(slot, hotbar.get(best))) best = s;
        }
        if (best >= 0) return best;
        for (int s = 0; s < hotbar.size(); s++) {
            if (!hotbar.get(s).spared() && (best < 0 || hotbar.get(s).readied() <= hotbar.get(best).readied())) best = s;
        }
        return best >= 0 ? best : hotbar.size() - 1;
    }

    /**
     * The slot the only water bucket may take when it is brought from the bag (F-25c4fs): as {@link #choose}, but never one that is
     * needed, spared or the only food's; -1 with none, and the bucket stays in the bag.
     */
    public static int forWater(List<Slot> hotbar, long now) {
        int free = free(hotbar, now);
        if (free >= 0) return free;
        int best = -1;
        for (int s = 0; s < hotbar.size(); s++) {
            Slot slot = hotbar.get(s);
            if (slot.spared() || slot.needed(now) || slot.held() == Held.ONLY_FOOD || slot.held() == Held.ONLY_WATER) continue;
            if (best < 0 || before(slot, hotbar.get(best))) best = s;
        }
        return best;
    }

    /**
     * The hotbar slot a tool fetched from the bag takes with none empty (F-25c4fs): the last, as ever, unless the only water bucket
     * is in it. Then the next one down that holds neither a sword nor the only food; else one that holds no sword; else the last.
     */
    public static int forTool(int slots, IntPredicate onlyWater, IntPredicate sword, IntPredicate onlyFood) {
        int last = slots - 1;
        if (!onlyWater.test(last)) return last;
        for (int s = last - 1; s >= 0; s--) if (!sword.test(s) && !onlyFood.test(s)) return s;
        for (int s = last - 1; s >= 0; s--) if (!sword.test(s)) return s;
        return last;
    }

    private static boolean before(Slot a, Slot b) {
        return a.held().last != b.held().last ? a.held().last < b.held().last : a.used() <= b.used();
    }
}
