package dev.kindred.core.team;

import java.util.Map;
import java.util.TreeMap;

/**
 * In plain terms (F-25c6i10a): the count a player keeps, on a chest it placed itself, of what it put in there and may
 * take out again. It never takes more of a thing than this says. The count only ever falls to what the chest holds;
 * what it puts in raises it; a take whose outcome is uncertain lowers it by what it picked, in case those things did move.
 *
 * Technical: pure, by item id. The adapter keeps the ledger in the chest's mark ({@code kindred:placed_by}) and applies
 * these as the chest opens, as items move, and at an uncertain end. Counts are never negative; an item at 0 is left out.
 */
public final class OwnChestLedger {
    private OwnChestLedger() { }

    /** As the chest opens: each item's count falls to what is there now, and never rises. */
    public static Map<String, Integer> fallen(Map<String, Integer> ledger, Map<String, Integer> there) {
        var out = new TreeMap<String, Integer>();
        ledger.forEach((item, count) -> keep(out, item, Math.min(count, there.getOrDefault(item, 0))));
        return Map.copyOf(out);
    }

    /** After a store whose outcome is verified: what it put in added, or what it took out taken off. */
    public static Map<String, Integer> moved(Map<String, Integer> ledger, Map<String, Integer> byItem, boolean takenOut) {
        var out = new TreeMap<>(ledger);
        byItem.forEach((item, count) -> keep(out, item, out.getOrDefault(item, 0) + (takenOut ? -count : count)));
        return Map.copyOf(out);
    }

    /**
     * After a store whose outcome is uncertain: on a take, what it picked comes off, as though it had moved, so that it
     * can never later take the same number of someone else's; on a put-in, nothing is added. It only ever falls.
     */
    public static Map<String, Integer> uncertain(Map<String, Integer> ledger, Map<String, Integer> picked, boolean takenOut) {
        return takenOut ? moved(ledger, picked, true) : Map.copyOf(new TreeMap<>(ledger));
    }

    /**
     * What a store at a chest may take out, as it opens: not a store of its own this moment (or no body), nothing at all,
     * never "everything"; a store of its own by another rule (assigned, a base's), null, meaning everything, as before; a
     * chest it placed itself, its ledger, or nothing if it has none. The owner's rule is about other people's chests, so
     * an unlimited take is never what a doubt falls back on.
     */
    public static Map<String, Integer> allowance(boolean own, boolean placed, java.util.function.Supplier<Map<String, Integer>> ledger) {
        if (!own) return Map.of();
        if (!placed) return null;
        var found = ledger.get();
        return found == null ? Map.of() : found;
    }

    private static void keep(Map<String, Integer> out, String item, int count) {
        if (count > 0) out.put(item, count);
        else out.remove(item);
    }
}
