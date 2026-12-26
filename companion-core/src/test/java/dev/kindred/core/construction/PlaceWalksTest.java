package dev.kindred.core.construction;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** In plain terms (F-22c201): the record that catches a builder walking to and fro, told only as its walks end. */
class PlaceWalksTest {
    private static final Pos A = new Pos(3, 0, 5), B = new Pos(2, 0, 5), WEST = new Pos(1, 0, 7), EAST = new Pos(4, 0, 7);

    /**
     * The CI cabin's sequence (#1001, shard 4): it walks to the east end for B; past the middle it is asked again and the
     * plan names A, from the west end; it arrives at the east end, and is planned A from the west end. Only the walk's end
     * is recorded, so on arrival, planned A, the step to place is B, from where it stands.
     */
    @Test
    void anAskInMidWalkChangesNothingAndOnArrivalTheBlockWalkedForIsPlaced() {
        var walks = new PlaceWalks<String>();
        walks.walked(A, WEST, "A from the west");     // an earlier walk, to the west end for A
        walks.walked(B, EAST, "B from the east");     // the walk to the east end for B, ended
        // In mid-walk the plan named A from the west: not told; arrived at the east end, planned A again.
        assertEquals("B from the east", walks.between(A, EAST), "B, which it walked over for, placed from where it stands");
    }

    /** The same sequence with the record written at the ask past the middle, as on main: the check cannot fire. */
    @Test
    void writtenOnTheAskPastTheMiddleTheCheckCouldNotFire() {
        var walks = new PlaceWalks<String>();
        walks.walked(A, WEST, "A from the west");
        walks.walked(B, EAST, "B from the east");
        walks.walked(A, WEST, "A from the west");     // what main wrote at the ask past the middle
        assertNull(walks.between(A, EAST), "A is now the last, not the one before: no placement, and off it walks west");
    }

    @Test
    void notWhereThatWalkEndedOrNotTheBlockBeforeNothing() {
        var walks = new PlaceWalks<String>();
        walks.walked(A, WEST, "A");
        walks.walked(B, EAST, "B");
        assertNull(walks.between(A, WEST), "not standing where the walk for B ended");
        assertNull(walks.between(new Pos(9, 0, 9), EAST), "another block altogether");
        assertNull(new PlaceWalks<String>().between(A, EAST), "nothing walked yet");
    }

    /** Walked for the same block again from another spot: the spot renewed, the block before kept (CI, 08:01:09). */
    @Test
    void theSameBlockWalkedForFromAnotherSpotRenewsTheSpot() {
        var walks = new PlaceWalks<String>();
        walks.walked(A, WEST, "A");
        walks.walked(B, new Pos(2, 0, 7), "B from (2,0,7)");
        walks.walked(B, new Pos(3, 0, 7), "B from (3,0,7)");
        assertEquals("B from (3,0,7)", walks.between(A, new Pos(3, 0, 7)));
        assertNull(walks.between(A, new Pos(2, 0, 7)), "the spot it has left");
    }

    @Test
    void clearedItForgets() {
        var walks = new PlaceWalks<String>();
        walks.walked(A, WEST, "A");
        walks.walked(B, EAST, "B");
        walks.clear();
        assertNull(walks.between(A, EAST));
        assertEquals(false, walks.walkedBefore(A));
    }
}
