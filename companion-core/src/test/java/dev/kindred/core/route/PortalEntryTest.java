package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F-25c6q1: a walk into a portal, one step up from open flat ground beside it. Every portal cell costs a route
 * {@link Navigator#PORTAL_COST}, the goal's own included, so the search spent all its positions on the open ground before
 * the goal a step away ("no walkable route", 19 to 26 times a run in F-25c6q's fixture). A walk that means to enter
 * ({@link Navigator#entering}) has that one stand free; every other walk still keeps out of portal cells.
 */
class PortalEntryTest {
    private static Cell at(int x, int y, int z) { return new Cell(x, y, z); }

    /** Open flat stone to the horizon at y -1, air above, and a portal's base at (2, 0, 0) with its cells above it. */
    private static final class Field implements Terrain {
        private static boolean base(int x, int y, int z) { return x == 2 && y == 0 && (z == 0 || z == 1); }
        @Override public boolean portal(int x, int y, int z) { return x == 2 && (z == 0 || z == 1) && y >= 1 && y <= 3; }
        private boolean solid(int x, int y, int z) { return y == -1 || base(x, y, z); }
        @Override public boolean loaded(int x, int y, int z) { return Math.abs(x) <= 300 && Math.abs(z) <= 300 && y >= -4 && y <= 12; }
        @Override public Fluid fluid(int x, int y, int z) { return Fluid.NONE; }
        @Override public boolean harms(int x, int y, int z) { return false; }
        @Override public boolean passThrough(int x, int y, int z) { return !solid(x, y, z); }
        @Override public boolean supports(int x, int y, int z) { return solid(x, y, z); }
        @Override public boolean bears(int x, int y, int z) { return solid(x, y, z); }
        @Override public boolean scorches(int x, int y, int z) { return false; }
        @Override public boolean bottomHalf(int x, int y, int z) { return false; }
        @Override public boolean replaceable(int x, int y, int z) { return !solid(x, y, z); }
        @Override public float hardness(int x, int y, int z) { return solid(x, y, z) ? 50f : 0f; }
        @Override public boolean placeAgainst(int x, int y, int z) { return solid(x, y, z); }
    }

    @Test
    void aWalkThatMeansToEnterReachesThePortalOneStepUpFromOpenGround() {
        Cell start = at(0, 0, 0), into = at(2, 1, 0);
        var plain = new Navigator(new Field()).find(start, into, into::equals, Navigator.DEFAULT_MAX_NODES, 96);
        assertFalse(plain.complete(), "priced as any portal cell, the goal a step away is not reached within the search: " + plain.expanded());
        var entering = new Navigator(new Field()).entering(into).find(start, into, into::equals, Navigator.DEFAULT_MAX_NODES, 96);
        assertTrue(entering.complete(), "expanded " + entering.expanded());
        assertEquals(into, entering.nodes().get(entering.nodes().size() - 1));
        assertTrue(entering.expanded() < 200, "found at once: " + entering.expanded());
    }

    @Test
    void aWalkToBesideAPortalWithoutTheOptionNeverEndsInOrCrossesAPortalCell() {
        var navigator = new Navigator(new Field());
        // Anywhere within two of the portal's cell is the goal, the portal's own cells among them.
        var near = navigator.find(at(-6, 0, 0), at(2, 1, 0), c -> Math.abs(c.x() - 2) <= 2 && Math.abs(c.y() - 1) <= 1 && Math.abs(c.z()) <= 2,
                Navigator.DEFAULT_MAX_NODES, 96);
        assertTrue(near.complete());
        for (Cell c : near.nodes()) assertFalse(navigator.portal(c), "a portal cell on a walk not meant to enter: " + c);
        // And past it, to the far side: round the portal, never through it, the option set for another portal's stand.
        var past = new Navigator(new Field()).entering(at(40, 1, 0)).find(at(-2, 0, 0), at(6, 0, 0), at(6, 0, 0)::equals, Navigator.DEFAULT_MAX_NODES, 96);
        assertTrue(past.complete());
        for (Cell c : past.nodes()) assertFalse(new Navigator(new Field()).portal(c), "through the portal on the way past: " + c);
    }

    /** F-25c6j7: the goal's stand walled off in front and behind, its one way through the portal's other stand. */
    private static final class Sealed implements Terrain {
        private final Field field = new Field();
        /** Walls either side of the goal's stand (2, 1, 0) and at its frame end, as a shelter sealed there; the stand at z 1 open. */
        private static boolean wall(int x, int y, int z) { return y >= 0 && y <= 3 && ((x == 1 || x == 3) && z == 0 || x == 2 && z == -1); }
        @Override public boolean portal(int x, int y, int z) { return field.portal(x, y, z); }
        @Override public boolean loaded(int x, int y, int z) { return field.loaded(x, y, z); }
        @Override public Fluid fluid(int x, int y, int z) { return Fluid.NONE; }
        @Override public boolean harms(int x, int y, int z) { return false; }
        @Override public boolean passThrough(int x, int y, int z) { return !wall(x, y, z) && field.passThrough(x, y, z); }
        @Override public boolean supports(int x, int y, int z) { return wall(x, y, z) || field.supports(x, y, z); }
        @Override public boolean bears(int x, int y, int z) { return wall(x, y, z) || field.bears(x, y, z); }
        @Override public boolean scorches(int x, int y, int z) { return false; }
        @Override public boolean bottomHalf(int x, int y, int z) { return false; }
        @Override public boolean replaceable(int x, int y, int z) { return !wall(x, y, z) && field.replaceable(x, y, z); }
        @Override public float hardness(int x, int y, int z) { return wall(x, y, z) || !field.passThrough(x, y, z) ? 50f : 0f; }
        @Override public boolean placeAgainst(int x, int y, int z) { return wall(x, y, z) || field.placeAgainst(x, y, z); }
    }

    @Test
    void aPortalsStandsAreItsOwnCellsAtThatLevelAndNoOthers() {
        assertEquals(java.util.Set.of(at(2, 1, 0), at(2, 1, 1)), new Navigator(new Field()).portalStands(at(2, 1, 0)));
        assertEquals(java.util.Set.of(at(5, 0, 0)), new Navigator(new Field()).portalStands(at(5, 0, 0)), "in no portal, itself alone");
    }

    @Test
    void aWalkInWhoseGoalsStandIsSealedOffGoesByThePortalsOtherStand() {
        Cell start = at(1, 0, 1), into = at(2, 1, 0);
        var navigator = new Navigator(new Sealed()).entering(into);
        var stands = navigator.portalStands(into);
        var found = navigator.find(start, into, stands::contains, Navigator.DEFAULT_MAX_NODES, 96);
        assertTrue(found.complete(), "expanded " + found.expanded());
        assertEquals(at(2, 1, 1), found.nodes().get(found.nodes().size() - 1));
        assertTrue(found.expanded() < 200, "found at once: " + found.expanded());
        // Not meant to enter: the same walk is refused, and one past the portal still goes round both its stands.
        assertFalse(new Navigator(new Sealed()).find(start, into, stands::contains, Navigator.DEFAULT_MAX_NODES, 96).complete());
        var past = new Navigator(new Sealed()).find(at(-2, 0, 1), at(6, 0, 1), at(6, 0, 1)::equals, Navigator.DEFAULT_MAX_NODES, 96);
        assertTrue(past.complete());
        for (Cell c : past.nodes()) assertFalse(navigator.portal(c), "through the portal on the way past: " + c);
    }
}
