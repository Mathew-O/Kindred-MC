package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F-22c135j2: a remembered cell out of sight is taken from memory, never read from the world; in sight, as seen. */
class RememberedOrSeenTest {
    @Test
    void outOfSightTheMemoryStandsAndTheWorldIsNotRead() {
        int[] reads = {0};
        assertTrue(MemoryReads.rememberedOrSeen(false, () -> { reads[0]++; return false; }));
        assertTrue(reads[0] == 0, "the world was read for a cell out of sight");
    }

    @Test
    void inSightItIsWhatItSees() {
        assertTrue(MemoryReads.rememberedOrSeen(true, () -> true));
        assertFalse(MemoryReads.rememberedOrSeen(true, () -> false));
    }

    @Test
    void onTheWayOutOfSightNothingIsLetGoAndTheWorldIsNotRead() {
        int[] reads = {0};
        assertFalse(MemoryReads.seenGone(false, () -> { reads[0]++; return false; }));
        assertTrue(reads[0] == 0, "the world was read for a cell out of sight");
    }

    @Test
    void onTheWayInSightItIsLetGoOnlyIfGone() {
        assertTrue(MemoryReads.seenGone(true, () -> false));
        assertFalse(MemoryReads.seenGone(true, () -> true));
    }
}
