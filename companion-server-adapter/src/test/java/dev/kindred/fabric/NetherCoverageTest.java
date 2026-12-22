package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: the fortress search knows only what its sight lines showed it. A line that ends at a wall marks
 * nothing beyond the wall; a line that runs its full length through open air marks the ground just past its end as
 * still to see, but only where the open air carries on; once a line passes through that ground it is seen. Frontier is
 * counted by the quarter it lies in, within reach.
 *
 * Technical: F-25c6v. {@link NetherCoverage#line} and {@link NetherCoverage#toward}, chunk by chunk, with no world.
 */
class NetherCoverageTest {
    private static final double FAR = 128;

    @Test
    void aLineEndingAtAWallMarksNoFrontierBeyondIt() {
        var coverage = new NetherCoverage();
        // East from x 8, stopped by a wall at x 100: not its full length.
        coverage.line(8, 8, 100, 8, 1, 0, false, false);
        assertTrue(coverage.noFrontier(), "a line that met a block marks no frontier");
        assertTrue(coverage.isSeen(0, 0) && coverage.isSeen(6, 0), "the chunks it passed through are seen, the wall's among them");
        assertFalse(coverage.isSeen(7, 0), "nothing past the wall is seen");
    }

    @Test
    void aFullLineWhoseAirStopsShortOfThePastChunkMarksNoFrontier() {
        var coverage = new NetherCoverage();
        // Its full length, but a wall within the next 16 blocks: it saw open air, not past the wall.
        coverage.line(8, 8, 8 + FAR, 8, 1, 0, true, false);
        assertTrue(coverage.noFrontier());
    }

    @Test
    void aFullLineInOpenAirMarksTheChunkPastItsEnd() {
        var coverage = new NetherCoverage();
        coverage.line(8, 8, 8 + FAR, 8, 1, 0, true, true);
        assertEquals(1, coverage.frontier().size());
        assertTrue(coverage.isFrontier(NetherCoverage.chunk(8 + FAR + NetherCoverage.PAST), 0));
    }

    @Test
    void aChunkSeenIsFrontierNoLonger() {
        var coverage = new NetherCoverage();
        coverage.line(8, 8, 8 + FAR, 8, 1, 0, true, true);
        int past = NetherCoverage.chunk(8 + FAR + NetherCoverage.PAST);
        // Further on, a line through that chunk.
        coverage.line(8 + FAR, 8, 8 + FAR + 40, 8, 1, 0, false, false);
        assertFalse(coverage.isFrontier(past, 0));
        assertTrue(coverage.isSeen(past, 0));
    }

    @Test
    void aSeenChunkIsNeverMadeFrontier() {
        var coverage = new NetherCoverage();
        coverage.line(8, 8, 8 + FAR + 40, 8, 1, 0, false, false);
        coverage.line(8, 8, 8 + FAR, 8, 1, 0, true, true);
        assertTrue(coverage.noFrontier(), "the chunk past its end was already seen");
    }

    @Test
    void frontierIsCountedInItsQuarterWithinReach() {
        var coverage = new NetherCoverage();
        // Frontier east and north of the block at 8, 8.
        coverage.line(8, 8, 8 + FAR, 8, 1, 0, true, true);
        coverage.line(8, 8, 8, 8 - FAR, 0, -1, true, true);
        assertEquals(1, coverage.toward(8, 8, 1, 0, FAR + 24), "east");
        assertEquals(1, coverage.toward(8, 8, 0, -1, FAR + 24), "north");
        assertEquals(0, coverage.toward(8, 8, -1, 0, FAR + 24), "west");
        assertEquals(0, coverage.toward(8, 8, 0, 1, FAR + 24), "south");
        assertEquals(0, coverage.toward(8, 8, 1, 0, 64), "out of reach");
        int[] nearest = coverage.nearest(8, 8);
        assertEquals(2, nearest.length);
    }

    @Test
    void theNearestFrontierAheadIsAheadOnlyAlongTheWayToIt() {
        var coverage = new NetherCoverage();
        // Frontier down a passage west from a junction 48 north of the block 8, 8 (FAR's run A10).
        coverage.line(8, 8 - 48, 8 - FAR, 8 - 48, -1, 0, true, true);
        assertTrue(coverage.nearestAhead(8, 8, 0, -1), "north, toward the junction");
        assertFalse(coverage.nearestAhead(8, 8, 0, 1), "south, away from it");
        assertFalse(new NetherCoverage().nearestAhead(8, 8, 0, -1), "no frontier at all");
    }

    @Test
    void clearingForgetsAll() {
        var coverage = new NetherCoverage();
        coverage.line(8, 8, 8 + FAR, 8, 1, 0, true, true);
        coverage.clear();
        assertTrue(coverage.noFrontier());
        assertEquals(0, coverage.seenCount());
    }
}
