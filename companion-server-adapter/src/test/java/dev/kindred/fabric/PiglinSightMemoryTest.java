package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * F-25c6p2 (ii): a piglin seen and lost sight of is remembered where it was last seen, until its spot's patch is seen
 * empty, it is seen dead, or {@link PiglinSightMemory#CAP} ticks pass unseen.
 */
final class PiglinSightMemoryTest {
    private static final UUID A = UUID.randomUUID();

    /**
     * A ledge's rim at x 0, the ground below it from x 1 on, out of sight under the rim for x 1, in sight from x 2 on.
     * Cells with a block (the ledge itself, x 0 and below) have no room. {@code piglinX}: a piglin seen in that column.
     */
    private static PiglinSightMemory.Patch underRim(int piglinX) {
        return new PiglinSightMemory.Patch() {
            @Override public PiglinSightMemory.Sight sight(int x, int y, int z) {
                if (x <= 0) return PiglinSightMemory.Sight.SOLID; // The ledge's own blocks, their faces in sight.
                return x >= 2 ? PiglinSightMemory.Sight.OPEN : PiglinSightMemory.Sight.UNSEEN;
            }
            @Override public boolean piglinAt(int x, int y, int z) { return x == piglinX; }
        };
    }

    @Test
    void aPiglinLostToSightIsRememberedWhereItWasLastSeen() {
        var memory = new PiglinSightMemory();
        memory.seen(A, 3.5, 64, 0.5, 16, 100);
        assertEquals(0, memory.rememberedUnseen(Set.of(A)).size(), "seen now: not counted as remembered");
        var remembered = memory.rememberedUnseen(Set.of());
        assertEquals(1, remembered.size());
        assertEquals(3.5, remembered.getFirst()[0]);
        assertEquals(16, remembered.getFirst()[3], "its follow range kept");
        assertTrue(memory.refresh(150, Set.of(), s -> false).isEmpty(), "its patch not seen empty: held");
        assertEquals(1, memory.rememberedUnseen(Set.of()).size());
    }

    @Test
    void itsSpotSeenEmptyItIsForgotten() {
        var memory = new PiglinSightMemory();
        memory.seen(A, 3.5, 64, 0.5, 16, 100);
        var gone = memory.refresh(120, Set.of(), s -> true);
        assertEquals(1, gone.size());
        assertEquals("its spot seen empty", gone.getFirst().why());
        assertTrue(memory.all().isEmpty());
    }

    @Test
    void thePatchIsHeldWhileACellOfItIsUnderTheRim() {
        // Last seen at x 2: its patch runs x 1 to 3, and x 1 is under the rim, out of sight.
        assertFalse(PiglinSightMemory.patchSeenEmpty(2, 0, 0, underRim(-9)), "x 1 out of sight: held");
        // Last seen at x 1, under the rim: held.
        assertFalse(PiglinSightMemory.patchSeenEmpty(1, 0, 0, underRim(-9)));
        // The piglin one cell further, under the rim, from a spot at x 3: x 2 to 4 all in sight and empty, so the spot is
        // seen empty; the piglin under the rim is the next sight's to find.
        assertTrue(PiglinSightMemory.patchSeenEmpty(3, 0, 0, underRim(1)));
        // A piglin seen in the patch: not empty.
        assertFalse(PiglinSightMemory.patchSeenEmpty(3, 0, 0, underRim(4)));
        assertTrue(PiglinSightMemory.patchSeenEmpty(3, 0, 0, underRim(-9)));
    }

    /** A solid cell out of sight is not seen: the piglin stays remembered (no block it never saw decides it). */
    @Test
    void aSolidCellOutOfSightKeepsThePiglinRemembered() {
        var patch = new PiglinSightMemory.Patch() {
            @Override public PiglinSightMemory.Sight sight(int x, int y, int z) {
                return x == 1 && z == 1 ? PiglinSightMemory.Sight.UNSEEN : PiglinSightMemory.Sight.OPEN; // A block round a corner.
            }
            @Override public boolean piglinAt(int x, int y, int z) { return false; }
        };
        assertFalse(PiglinSightMemory.patchSeenEmpty(0, 0, 0, patch));
    }

    /** A solid cell whose face is in sight counts as seen: no piglin stands in it. */
    @Test
    void aSolidCellWhoseFaceIsInSightCountsAsSeen() {
        var patch = new PiglinSightMemory.Patch() {
            @Override public PiglinSightMemory.Sight sight(int x, int y, int z) {
                return x == 1 && z == 1 ? PiglinSightMemory.Sight.SOLID : PiglinSightMemory.Sight.OPEN;
            }
            @Override public boolean piglinAt(int x, int y, int z) { return x == 1 && z == 1; } // Only a block: no piglin can be there.
        };
        assertTrue(PiglinSightMemory.patchSeenEmpty(0, 0, 0, patch));
    }

    @Test
    void seenDeadItIsForgotten() {
        var memory = new PiglinSightMemory();
        memory.seen(A, 3.5, 64, 0.5, 16, 100);
        assertNotNull(memory.seenDead(A));
        assertNull(memory.seenDead(A), "already forgotten");
        assertTrue(memory.all().isEmpty());
    }

    @Test
    void theBoundIsSixHundredTicksUnseen() {
        var memory = new PiglinSightMemory();
        memory.seen(A, 3.5, 64, 0.5, 16, 100);
        assertTrue(memory.refresh(100 + PiglinSightMemory.CAP - 1, Set.of(), s -> false).isEmpty(), "599 ticks: still held");
        var gone = memory.refresh(100 + PiglinSightMemory.CAP, Set.of(), s -> false);
        assertEquals(1, gone.size(), "600 ticks: forgotten");
        assertEquals("unseen 600 ticks", gone.getFirst().why());
    }

    @Test
    void seenAgainTheClockAndTheSpotStartOver() {
        var memory = new PiglinSightMemory();
        memory.seen(A, 3.5, 64, 0.5, 16, 100);
        memory.seen(A, 6.5, 64, 0.5, 16, 500);
        assertTrue(memory.refresh(1000, Set.of(), s -> false).isEmpty(), "500 ticks since it was last seen");
        assertEquals(6.5, memory.rememberedUnseen(Set.of()).getFirst()[0], "where it was last seen");
        assertTrue(memory.refresh(100_000, Set.of(A), s -> true).isEmpty(), "seen now: never forgotten");
    }
}
