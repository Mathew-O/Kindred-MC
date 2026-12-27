package dev.kindred.core.team;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** In plain terms: what a player sets aside for a job is kept from its other crafts, and is let go at every end (F-22c169). */
class StockHoldTest {
    private static final String IRON = "minecraft:iron_ingot", STICK = "minecraft:stick";
    private static final Map<String, Integer> RAILS = Map.of(IRON, 17, STICK, 2), PICKAXE = Map.of(IRON, 3, STICK, 2);

    private final UUID hal = UUID.randomUUID();
    private final StockLedger ledger = new StockLedger();
    private final StockHold hold = new StockHold(ledger, hal, "bring");
    private final Map<String, Integer> bag = new HashMap<>(Map.of(IRON, 17, STICK, 2));

    private int bag(String item) { return bag.getOrDefault(item, 0); }

    private void held(long now) {
        hold.want(RAILS, now);
        hold.refresh(this::bag, now);
    }

    private int promised(String item) { return ledger.reservedCount(HandOvers.held(hal, item)); }

    private void nothingHeld() {
        assertEquals(0, promised(IRON));
        assertEquals(0, promised(STICK));
        assertEquals(Optional.empty(), StockHold.breaks(ledger, hal, PICKAXE, this::bag));
    }

    @Test
    void aPickaxeIsNotMadeOfWhatIsHeld() {
        held(0);
        assertEquals(Optional.of(IRON), StockHold.breaks(ledger, hal, PICKAXE, this::bag));
    }

    @Test
    void whatIsOverIsFree() {
        bag.put(IRON, 20);
        bag.put(STICK, 4);
        held(0);
        assertEquals(17, promised(IRON));
        assertEquals(Optional.empty(), StockHold.breaks(ledger, hal, PICKAXE, this::bag));
    }

    @Test
    void aStoneSwordOfASpareStickIsStillMade() {
        bag.put(STICK, 3);
        bag.put("minecraft:cobblestone", 2);
        held(0);
        var sword = Map.of("minecraft:cobblestone", 2, STICK, 1);
        assertEquals(Optional.empty(), StockHold.breaks(ledger, hal, sword, this::bag));
        bag.put(STICK, 2);
        assertEquals(Optional.of(STICK), StockHold.breaks(ledger, hal, sword, this::bag));
    }

    @Test
    void itIsHeldAsItIsGathered() {
        bag.put(IRON, 0);
        held(0);
        assertEquals(0, promised(IRON));
        bag.put(IRON, 5);
        hold.refresh(this::bag, 1);
        assertEquals(5, promised(IRON));
        bag.put(IRON, 30);
        hold.refresh(this::bag, 2);
        assertEquals(17, promised(IRON));
    }

    @Test
    void madeIntoRailsItHoldsWhatIsStillWanted() {
        held(0);
        bag.put(IRON, 5);
        bag.put(STICK, 0);
        hold.want(Map.of(IRON, 5), 10);
        hold.refresh(this::bag, 10);
        assertEquals(5, promised(IRON));
        assertEquals(0, promised(STICK));
    }

    @Test
    void givenUpItHoldsNothing() {
        held(0);
        hold.letGo();
        nothingHeld();
        hold.refresh(this::bag, 1);
        nothingHeld();
    }

    @Test
    void stoppedOrDeadItHoldsNothing() {
        held(0);
        ledger.releaseAllForPlayer(hal);
        nothingHeld();
    }

    @Test
    void deadAndItsThingsDroppedItHoldsNothingAgain() {
        held(0);
        ledger.releaseAllForPlayer(hal);
        bag.clear();
        hold.refresh(this::bag, 1);
        assertEquals(0, promised(IRON));
    }

    @Test
    void leftUnchangedItLapsesAndStaysLetGo() {
        held(0);
        hold.refresh(this::bag, StockHold.LAPSE);
        assertEquals(17, promised(IRON));
        hold.refresh(this::bag, StockHold.LAPSE + 1);
        nothingHeld();
        hold.want(RAILS, StockHold.LAPSE + 2); // Planned again, wanting the same: no new time for it.
        hold.refresh(this::bag, StockHold.LAPSE + 2);
        nothingHeld();
    }

    @Test
    void wantingSomethingElseHoldsAgainAfterALapse() {
        held(0);
        hold.refresh(this::bag, StockHold.LAPSE + 1);
        hold.want(Map.of(IRON, 11), StockHold.LAPSE + 2);
        hold.refresh(this::bag, StockHold.LAPSE + 2);
        assertEquals(11, promised(IRON));
    }

    @Test
    void whatIsPromisedToATeammateIsNotHeldTwice() {
        String key = HandOvers.held(hal, IRON);
        ledger.registerStock(key, 17);
        ledger.tryReserve(UUID.randomUUID(), TaskId.of(UUID.randomUUID()), new ProjectId("share:1"), hal, key, 3, "a teammate");
        held(0);
        assertEquals(17, promised(IRON));
        assertEquals(14, hold.reserved(IRON));
        hold.letGo();
        assertEquals(3, promised(IRON)); // The teammate's is not let go with it.
        assertEquals(Optional.of(IRON), StockHold.breaks(ledger, hal, Map.of(IRON, 15), this::bag));
    }
}
