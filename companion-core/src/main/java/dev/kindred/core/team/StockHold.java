package dev.kindred.core.team;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.ToIntFunction;

/**
 * In plain terms: what a player has gathered for a job of its own, set aside so that it does not make something else of
 * it meanwhile. It lets go when the job is done or dropped, and by itself when nothing about it has changed for a long while.
 *
 * Technical: F-22c169. One purpose's reservations in the team's {@link StockLedger}, under {@link HandOvers#held}, the key a
 * share-out reserves what a player holds by. The ledger is the only record of what is held: a release there (a death, a
 * stop) is seen here, and what is still held is reserved again only while the job still wants it.
 */
public final class StockHold {
    /** How long a hold may stand with nothing about it changed before it lets go, in ticks. */
    public static final long LAPSE = 24_000;

    private final StockLedger ledger;
    private final UUID player;
    private final String purpose;
    private Map<String, Integer> wanted = Map.of();
    private long since;

    /** A hold for one of a player's own jobs; {@code purpose} names the job. */
    public StockHold(StockLedger ledger, UUID player, String purpose) {
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.player = Objects.requireNonNull(player, "player");
        this.purpose = Objects.requireNonNull(purpose, "purpose");
    }

    /** What the job wants kept, item by item; nothing lets go of all of it. The same again does not start its time anew. */
    public void want(Map<String, Integer> items, long now) {
        var next = new TreeMap<String, Integer>();
        items.forEach((item, count) -> { if (count > 0) next.put(item, count); });
        if (next.equals(wanted)) return;
        for (String item : wanted.keySet()) if (!next.containsKey(item)) ledger.release(id(item));
        wanted = Map.copyOf(next);
        since = now;
    }

    /** Lets go of all of it: the job is done, given up or stopped. */
    public void letGo() {
        want(Map.of(), since);
    }

    /** Sets aside what it holds now of what is wanted, less what is promised to others; past its time it lets go. */
    public void refresh(ToIntFunction<String> held, long now) {
        if (wanted.isEmpty()) return;
        if (now - since > LAPSE) {
            wanted.keySet().forEach(item -> ledger.release(id(item)));
            return;
        }
        boolean changed = false;
        for (var want : wanted.entrySet()) {
            String item = want.getKey(), key = HandOvers.held(player, item);
            int has = held.applyAsInt(item), mine = reserved(item);
            int keep = Math.max(0, Math.min(want.getValue(), has - (ledger.reservedCount(key) - mine)));
            if (keep == mine) continue;
            changed = true;
            if (mine > 0) ledger.release(id(item));
            if (keep == 0) continue;
            ledger.registerStock(key, has);
            ledger.tryReserve(id(item), TaskId.of(id(item)), new ProjectId("own:" + purpose), player, key, keep, purpose);
        }
        if (changed) since = now;
    }

    /** How many of an item are set aside for this job. */
    public int reserved(String item) {
        return active(item).map(StockReservation::quantity).orElse(0);
    }

    private Optional<StockReservation> active(String item) {
        return ledger.getReservation(id(item)).filter(r -> r.status() == StockReservation.ReservationStatus.ACTIVE);
    }

    private UUID id(String item) {
        return UUID.nameUUIDFromBytes(("hold:" + purpose + ":" + player + ":" + item).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * The first item a craft would take below what is promised of it, to anyone and for anything; empty when none.
     *
     * @param used how many of each item the craft takes
     * @param held how many of an item the player holds
     */
    public static Optional<String> breaks(StockLedger ledger, UUID player, Map<String, Integer> used, ToIntFunction<String> held) {
        for (var item : new TreeMap<>(used).entrySet()) {
            int promised = ledger.reservedCount(HandOvers.held(player, item.getKey()));
            if (promised > 0 && held.applyAsInt(item.getKey()) - item.getValue() < promised) return Optional.of(item.getKey());
        }
        return Optional.empty();
    }
}
