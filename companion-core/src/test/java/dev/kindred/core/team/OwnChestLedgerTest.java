package dev.kindred.core.team;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** In plain terms: checks the count kept on a chest a player placed itself, of what it may take out again (F-25c6i10a). */
class OwnChestLedgerTest {
    private static final String DIRT = "minecraft:dirt", BREAD = "minecraft:bread";

    @Test
    void itFallsToWhatIsThereAndNeverRises() {
        var ledger = Map.of(DIRT, 16, BREAD, 3);
        assertEquals(Map.of(DIRT, 10), OwnChestLedger.fallen(ledger, Map.of(DIRT, 10)), "Taken by someone: only what is left, and none of what is gone");
        assertEquals(Map.of(DIRT, 16, BREAD, 3), OwnChestLedger.fallen(ledger, Map.of(DIRT, 40, BREAD, 9)), "More there is someone else's");
        assertEquals(Map.of(), OwnChestLedger.fallen(ledger, Map.of()));
    }

    @Test
    void whatItPutsInRaisesItAndWhatItTakesOutLowersIt() {
        var ledger = OwnChestLedger.moved(Map.of(), Map.of(DIRT, 16), false);
        assertEquals(Map.of(DIRT, 16), ledger);
        assertEquals(Map.of(DIRT, 4), OwnChestLedger.moved(ledger, Map.of(DIRT, 12), true));
        assertEquals(Map.of(), OwnChestLedger.moved(ledger, Map.of(DIRT, 20), true), "Never below none");
    }

    @Test
    void anUncertainTakeLowersItByWhatItPickedAndAnUncertainPutInAddsNothing() {
        var ledger = Map.of(DIRT, 16, BREAD, 5);
        assertEquals(Map.of(BREAD, 5), OwnChestLedger.uncertain(ledger, Map.of(DIRT, 16), true),
                "The dirt it picked may have moved: it can never later take 16 of someone else's dirt");
        assertEquals(ledger, OwnChestLedger.uncertain(ledger, Map.of(DIRT, 16), false), "A put-in that may not have happened adds nothing");
        // Later, a person leaves 16 dirt of their own: with the dirt off its count, it takes none of it.
        var later = OwnChestLedger.fallen(OwnChestLedger.uncertain(ledger, Map.of(DIRT, 16), true), Map.of(DIRT, 16, BREAD, 5));
        assertEquals(Map.of(BREAD, 5), later);
    }

    @Test
    void notItsOwnThisMomentItMayTakeNothingNeverEverything() {
        assertEquals(Map.of(), OwnChestLedger.allowance(false, false, () -> Map.of(DIRT, 16)), "Not its own: nothing");
        assertEquals(Map.of(), OwnChestLedger.allowance(false, true, () -> Map.of(DIRT, 16)), "Not its own, though it placed one there: nothing");
        assertEquals(null, OwnChestLedger.allowance(true, false, () -> Map.of(DIRT, 16)), "Its own by another rule: everything, as before");
        assertEquals(Map.of(DIRT, 16), OwnChestLedger.allowance(true, true, () -> Map.of(DIRT, 16)), "A chest it placed itself: its ledger");
        assertEquals(Map.of(), OwnChestLedger.allowance(true, true, () -> null), "Placed, but no ledger to read: nothing");
    }
}

