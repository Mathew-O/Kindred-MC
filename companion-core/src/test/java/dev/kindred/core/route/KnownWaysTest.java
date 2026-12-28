package dev.kindred.core.route;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ways a player knows down to its portals (F-25c6k50): what is kept of what it walked, for how many portals, and when a walk down one is over. */
class KnownWaysTest {
    private static final Cell PORTAL = new Cell(0, 0, 0);

    /** A stair from its portal's foot up {@code levels}, the portal first. */
    private static List<Cell> stair(int levels) {
        var cells = new ArrayList<Cell>();
        for (int i = 0; i <= levels; i++) cells.add(new Cell(i, i, 0));
        return cells;
    }

    private static Map<Cell, WayBack.Footing> ground(List<Cell> cells) {
        var footing = new HashMap<Cell, WayBack.Footing>();
        for (Cell cell : cells) footing.put(cell, WayBack.Footing.GROUND);
        return footing;
    }

    @Test
    void theWayLeftByIsGoneDownFromItsFarEnd() {
        var up = stair(20);
        assertEquals(up.reversed(), KnownWays.down(up, ground(up)));
    }

    @Test
    void aFallTooDeepIsNoPartOfAWay() {
        var walked = new ArrayList<Cell>(List.of(new Cell(0, 0, 0), new Cell(1, 0, 0), new Cell(1, 5, 0), new Cell(2, 5, 0)));
        assertEquals(List.of(), KnownWays.down(walked, ground(walked)));
        walked.set(2, new Cell(1, 3, 0));
        walked.set(3, new Cell(2, 3, 0));
        // Three down is a step it takes; into water any depth is.
        assertEquals(4, KnownWays.down(walked, ground(walked)).size());
    }

    @Test
    void whatItWasSetAcrossIsNoStepAndNoWayBeginsInTheAir() {
        var walked = new ArrayList<Cell>(List.of(new Cell(0, 0, 0), new Cell(1, 0, 0), new Cell(0, 60, 4)));
        assertEquals(List.of(), KnownWays.down(walked, ground(walked)));
        var up = stair(5);
        var footing = ground(up);
        up.add(new Cell(6, 7, 0)); // Jumped, and in the air.
        assertEquals(new Cell(5, 5, 0), KnownWays.down(up, footing).getFirst());
    }

    @Test
    void roundAFallByTheWayItAlsoWalked() {
        // Down a hole of six once, and round it by steps another time.
        var walked = new ArrayList<Cell>();
        for (int i = 0; i <= 6; i++) walked.add(new Cell(i, i, 1));
        walked.add(new Cell(6, 6, 0));
        walked.add(new Cell(0, 0, 0)); // The fall.
        walked.add(new Cell(0, 0, 1));
        for (int i = 1; i <= 6; i++) walked.add(new Cell(i, i, 1));
        walked.add(new Cell(7, 6, 1));
        var down = KnownWays.down(walked, ground(walked));
        assertEquals(new Cell(7, 6, 1), down.getFirst());
        assertEquals(new Cell(0, 0, 1), down.getLast());
        assertFalse(down.contains(new Cell(0, 0, 0)));
    }

    @Test
    void aWayLongerThanIsKeptIsNone() {
        var up = stair(KnownWays.CELLS);
        assertEquals(List.of(), KnownWays.down(up, ground(up)));
        assertEquals(KnownWays.CELLS, KnownWays.down(stair(KnownWays.CELLS - 1), ground(up)).size());
    }

    @Test
    void fourPortalsTwoWaysEachAndTheOldestLetGo() {
        var ways = new KnownWays();
        for (int i = 0; i < 5; i++) {
            ways.keep(new Cell(i * 100, 0, 0), KnownWays.End.CAME, stair(3));
            ways.keep(new Cell(i * 100, 0, 0), KnownWays.End.LEFT, stair(4));
        }
        assertEquals(0, ways.to(PORTAL).size());
        assertEquals(2, ways.to(new Cell(401, 0, 0)).size()); // The portal's other column is the same portal.
    }

    @Test
    void theNearerIsOfferedAndACutOneNeverAgain() {
        var ways = new KnownWays();
        var came = ways.keep(PORTAL, KnownWays.End.CAME, stair(30).reversed());
        var far = stair(30).stream().map(cell -> cell.add(0, 0, 90)).toList();
        ways.keep(PORTAL, KnownWays.End.LEFT, far.reversed());
        Cell feet = new Cell(30, 30, -10);
        assertEquals(came, ways.nearest(PORTAL, feet, way -> true).orElseThrow());
        ways.drop(came);
        assertTrue(ways.nearest(PORTAL, feet, way -> true).isEmpty()); // The other is more than 64 off.
    }

    @Test
    void aWayIsLookedForFromItsFarEndTooWithin128() {
        var ways = new KnownWays();
        var way = ways.keep(PORTAL, KnownWays.End.LEFT, stair(60).reversed());
        assertEquals(List.of(way), ways.around(PORTAL, new Cell(150, 60, 0), w -> true)); // 90 from the far end, and from its nearest cell.
        assertEquals(List.of(), ways.around(PORTAL, new Cell(157, 60, 0), w -> true)); // 97 along one side: past where any walk is looked for.
        assertEquals(List.of(way), ways.around(PORTAL, new Cell(140, 60, 90), w -> true));
        assertEquals(List.of(), ways.around(PORTAL, new Cell(155, 60, 95), w -> true));
        assertEquals(List.of(), ways.around(PORTAL, new Cell(60, 60, 0), w -> false));
        assertTrue(ways.nearest(PORTAL, new Cell(150, 60, 0), w -> true).isEmpty());
    }

    @Test
    void refusedInAHoleItIsAskedAgainOutOfItAndNotAtOnce() {
        var rest = new WayRest();
        assertTrue(rest.mayAsk(PORTAL, 0));
        assertTrue(rest.refused(PORTAL, 400, true, 100));
        assertFalse(rest.mayAsk(new Cell(8, 0, 0), 1_299)); // Out of it, and too soon.
        assertFalse(rest.mayAsk(new Cell(7, 0, 0), 50_000)); // Still in it.
        assertTrue(rest.mayAsk(new Cell(8, 0, 0), 1_300));
        assertFalse(rest.refused(PORTAL, 401, true, 2_000));
        assertFalse(rest.mayAsk(new Cell(90, 0, 0), 7_999));
        assertTrue(rest.mayAsk(PORTAL, 8_000));
        assertFalse(rest.refused(PORTAL, 6_000, false, 8_000));
        assertTrue(rest.mayAsk(PORTAL, 9_200));
        rest.refused(PORTAL, 1, true, 9_000);
        rest.over();
        assertTrue(rest.mayAsk(PORTAL, 9_000));
    }

    /** The passes of a player climbing out, its stairs cut behind it: asked at each, a cell higher each time. How often its way out so far was found. */
    private static int found(WayOut out, long letGoTill, int passes) {
        var wayIn = new ArrayList<>(stair(20));
        int found = 0;
        for (int tick = 0; tick < passes; tick++) {
            Cell feet = wayIn.getLast().add(1, 1, 0);
            wayIn.add(feet);
            if (out.soFar(wayIn, feet, tick).isEmpty()) continue;
            found++;
            out.letGo(letGoTill);
        }
        return found;
    }

    @Test
    void aWayOutFoundCutIsNotFoundAnewACellLonger() {
        var out = new WayOut();
        out.begins(PORTAL);
        assertEquals(1, found(out, WayOut.FOR_GOOD, 500));
        assertFalse(out.on());
        out.begins(PORTAL); // By its portal again: a new way out.
        assertEquals(1, found(out, WayOut.FOR_GOOD, 500));
    }

    @Test
    void letGoForADangerItIsFoundAgainAfterIt() {
        var out = new WayOut();
        out.begins(PORTAL);
        assertEquals(1, found(out, 1_200, 1_200));
        assertTrue(out.on());
        assertFalse(out.soFar(stair(40), new Cell(-40, 40, 0), 1_200).isEmpty());
    }

    @Test
    void theWayOutIsLookedForOncePerEightBlocks() {
        var out = new WayOut();
        out.begins(PORTAL);
        assertEquals(stair(20), out.soFar(stair(20), new Cell(20, 20, 0), 1));
        assertEquals(List.of(), out.soFar(stair(24), new Cell(24, 24, 0), 2));
        assertEquals(stair(28), out.soFar(stair(28), new Cell(28, 28, 0), 3));
        out.ends();
        assertEquals(List.of(), out.walked(stair(28)));
    }

    @Test
    void theClockCountsCellsLeftAndOnlyWhileItIsAskedFor() {
        var walk = new KnownWayWalk();
        long tick = 0;
        assertTrue(walk.goesOn(100, tick));
        tick += 5_000; // A night: not asked for.
        assertTrue(walk.goesOn(100, tick));
        for (int t = 0; t < KnownWayWalk.STALL - 20; t += 20) assertTrue(walk.goesOn(100, tick += 20));
        assertFalse(walk.goesOn(100, tick += 20));
        assertTrue(walk.goesOn(99, tick += 20));
    }

    @Test
    void cutOnlyAfterALegAShortLegAndACellFurtherOn() {
        var walk = new KnownWayWalk();
        assertEquals(KnownWayWalk.LEG, walk.leg());
        assertFalse(walk.cut());
        assertEquals(KnownWayWalk.SHORT, walk.leg());
        assertFalse(walk.cut());
        assertEquals(KnownWayWalk.ROUND, walk.leg());
        assertTrue(walk.cut());
        walk.goesOn(9, 1);
        assertEquals(0, walk.tries());
    }
}
