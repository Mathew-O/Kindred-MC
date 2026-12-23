package dev.kindred.core.survival;

import java.util.List;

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

    /** What a hotbar slot holds: nothing; something no step keeps to hand; a block; a torch; a tool, food or the like, kept to hand. */
    public enum Held { EMPTY, LOOSE, BLOCK, TORCH, KEPT }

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
     * The slot a thing made ready goes into: a {@link #free} one; else of those not needed the one used longest ago, a torch or a
     * block only when nothing else is left; else, all needed, the one made ready longest ago. Of equals, the last.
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

    private static boolean before(Slot a, Slot b) {
        boolean aPlaced = placed(a), bPlaced = placed(b);
        return aPlaced != bPlaced ? bPlaced : a.used() <= b.used();
    }

    private static boolean placed(Slot slot) { return slot.held() == Held.BLOCK || slot.held() == Held.TORCH; }
}
