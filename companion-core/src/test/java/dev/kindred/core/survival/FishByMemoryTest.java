package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kindred.core.route.Cell;
import org.junit.jupiter.api.Test;

/** F-25c4gn: two walks to remembered water that end with none in sight, and that pond is left alone for a while. */
class FishByMemoryTest {
    private static final Cell HERE = new Cell(0, 64, 0), NEAR = new Cell(9, 64, 9), FAR = new Cell(17, 64, 0);

    @Test
    void theSecondWalkToOnePondEndsThem() {
        var fish = new FishByMemory();
        assertFalse(fish.rests(HERE, 0));
        assertFalse(fish.ended(HERE, 10));
        assertFalse(fish.rests(HERE, 11));
        assertTrue(fish.ended(NEAR, 100), "another cell of the same pond");
        assertTrue(fish.rests(HERE, 101));
        assertTrue(fish.rests(NEAR, 99 + FishByMemory.RESTS));
        assertFalse(fish.rests(HERE, 100 + FishByMemory.RESTS));
        assertFalse(fish.rests(FAR, 101), "another pond it may go to");
    }

    @Test
    void eachPondHasItsOwnWalksAndRest() {
        var fish = new FishByMemory();
        assertFalse(fish.ended(HERE, 10));
        assertFalse(fish.ended(FAR, 20));
        assertTrue(fish.ended(FAR, 30));
        assertFalse(fish.rests(HERE, 31));
        assertTrue(fish.ended(HERE, 40));
        assertTrue(fish.rests(HERE, 41) && fish.rests(FAR, 41), "going to the one does not end the other's rest");
    }

    @Test
    void waterInSightEndsTheRowAndTheRest() {
        var fish = new FishByMemory();
        fish.ended(HERE, 10);
        fish.saw();
        assertFalse(fish.ended(HERE, 20));
        assertTrue(fish.ended(HERE, 30));
        fish.saw();
        assertFalse(fish.rests(HERE, 31));
    }

    @Test
    void anOldWalkIsNotOfTheRow() {
        var fish = new FishByMemory();
        fish.ended(HERE, 10);
        assertFalse(fish.ended(HERE, 11 + FishByMemory.RESTS));
    }
}
