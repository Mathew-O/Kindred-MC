package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6n27: a slantwise step past a floor that burns is priced over any way round of some eight blocks, and stays open where there is none. */
class PastFireTest {
    private static Cell at(int x, int z) { return new Cell(x, 0, z); }

    /** A floor at y -1 as drawn, z down and x across: '#' good, 'M' magma, ' ' a hole with no floor. */
    private record Floor(String... rows) implements Terrain {
        private char at(int x, int z) { return z < 0 || z >= rows.length || x < 0 || x >= rows[z].length() ? ' ' : rows[z].charAt(x); }
        private boolean solid(int x, int y, int z) { return y == -1 && at(x, z) != ' '; }
        @Override public boolean portal(int x, int y, int z) { return false; }
        @Override public boolean loaded(int x, int y, int z) { return Math.abs(x) <= 60 && Math.abs(z) <= 60 && y >= -20 && y <= 12; }
        @Override public Fluid fluid(int x, int y, int z) { return Fluid.NONE; }
        @Override public boolean harms(int x, int y, int z) { return false; }
        @Override public boolean passThrough(int x, int y, int z) { return !solid(x, y, z); }
        @Override public boolean supports(int x, int y, int z) { return solid(x, y, z); }
        @Override public boolean bears(int x, int y, int z) { return solid(x, y, z); }
        @Override public boolean scorches(int x, int y, int z) { return y == -1 && at(x, z) == 'M'; }
        @Override public boolean bottomHalf(int x, int y, int z) { return false; }
        @Override public boolean replaceable(int x, int y, int z) { return !solid(x, y, z); }
        @Override public float hardness(int x, int y, int z) { return solid(x, y, z) ? 1f : 0f; }
        @Override public boolean placeAgainst(int x, int y, int z) { return solid(x, y, z); }
    }

    private static Navigator.Path walk(Floor floor, Cell from, Cell to) {
        return new Navigator(floor).find(from, to, to::equals, Navigator.DEFAULT_MAX_NODES, 48);
    }

    private static double slant(Navigator navigator) {
        return navigator.moves(at(0, 0)).stream().filter(m -> m.to().equals(at(1, 1))).findFirst().orElseThrow().cost();
    }

    @Test
    void theSlantIsPricedByAMagmaBlockOnEitherSideAndByNothingElse() {
        assertEquals(1.414, slant(new Navigator(new Floor("##", "##"))), 1e-9);
        assertEquals(1.414 + Navigator.PAST_FIRE_COST, slant(new Navigator(new Floor("#M", "##"))), 1e-9);
        assertEquals(1.414 + Navigator.PAST_FIRE_COST, slant(new Navigator(new Floor("##", "M#"))), 1e-9);
        assertEquals(1.414, slant(new Navigator(new Floor("# ", "##"))), 1e-9, "a hole is no fire");
    }

    @Test
    void aWalkOffAHotFloorIsPricedAsBefore() {
        assertEquals(1.414, slant(new Navigator(new Floor("#M", "##")).overHotFloor()), 1e-9);
    }

    @Test
    void itGoesRoundByTheGoodBlock() {
        var path = walk(new Floor("#M", "##"), at(0, 0), at(1, 1));
        assertTrue(path.complete());
        assertEquals(java.util.List.of(at(0, 0), at(0, 1), at(1, 1)), path.nodes());
    }

    @Test
    void aWayRoundOfEightBlocksIsTakenFirstAndAFarLongerOneIsNot() {
        // From (2,0) to (3,1): the slant past the magma at (3,0), or round by the west, seven blocks more than one straight step's worth.
        var near = walk(new Floor("###M", "#  #", "#  #", "####"), at(2, 0), at(3, 1));
        assertTrue(near.complete());
        assertTrue(near.nodes().size() > 2, "round: " + near.nodes());
        var far = walk(new Floor("#######M", "#      #", "#      #", "#      #", "########"), at(6, 0), at(7, 1));
        assertTrue(far.complete());
        assertEquals(2, far.nodes().size(), "over the corner: " + far.nodes());
    }

    @Test
    void theSidesAlreadyAskedGiveTheSamePriceAsAsking() {
        var random = new java.util.Random(27);
        for (int n = 0; n < 2000; n++) {
            char[][] drawn = new char[3][3];
            for (char[] row : drawn) for (int x = 0; x < 3; x++) row[x] = "##M ".charAt(random.nextInt(4));
            drawn[1][1] = '#';
            var floor = new Floor(new String(drawn[0]), new String(drawn[1]), new String(drawn[2]));
            for (var move : new Navigator(floor).moves(at(1, 1))) {
                int dx = move.to().x() - 1, dz = move.to().z() - 1;
                if (dx == 0 || dz == 0) continue;
                boolean fire = floor.at(1 + dx, 1) == 'M' || floor.at(1, 1 + dz) == 'M';
                assertEquals(1.414 + (fire ? Navigator.PAST_FIRE_COST : 0), move.cost(), 1e-9, floor + " to " + move.to());
            }
        }
    }

    @Test
    void whereTheSlantIsTheOnlyWayItIsStillOpen() {
        var path = walk(new Floor("##M ", "  ##"), at(0, 0), at(3, 1));
        assertTrue(path.complete());
        assertFalse(path.nodes().contains(at(2, 0)), "never on the magma");
    }
}
