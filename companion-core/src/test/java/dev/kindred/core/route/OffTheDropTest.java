package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a player walks down the middle of a deck over a drop and not along its side, and still walks a deck one wide; of a deck's bricks it goes to one in the middle.
 *
 * Technical: F-25c6n45, {@link Navigator#pricingDrops}, {@link Navigator#dropBeside} and {@link InnerBrick}. A deck along x from 0 to 24 at y -1, its rows z 0 to 4, 12 over the ground.
 */
class OffTheDropTest {
    private static RoutePlannerTest.Box deck(int rows) {
        var box = new RoutePlannerTest.Box();
        for (int x = -6; x <= 30; x++) for (int z = -8; z <= 12; z++) {
            box.set(x, -13, z, RoutePlannerTest.Block.STONE);
            if (x >= 0 && x <= 24 && z >= 0 && z < rows) box.set(x, -1, z, RoutePlannerTest.Block.STONE);
        }
        return box;
    }

    private static Navigator.Path walk(Navigator navigator, int fromZ, int toZ) {
        Cell to = new Cell(24, 0, toZ);
        return navigator.find(new Cell(0, 0, fromZ), to, to::equals, 6000, 96);
    }

    @Test
    void theWayGoesDownTheMiddleOfTheDeck() {
        var plain = walk(new Navigator(deck(5)), 0, 0);
        var priced = walk(new Navigator(deck(5)).pricingDrops(), 0, 0);
        assertTrue(plain.complete() && priced.complete());
        var navigator = new Navigator(deck(5));
        long before = plain.nodes().stream().filter(at -> navigator.dropBeside(at) == 1).count(), with = priced.nodes().stream().filter(at -> navigator.dropBeside(at) == 1).count();
        assertEquals(25, before, "along the side");
        assertTrue(with <= 4, "off the side but for its ends: " + with);
        assertTrue(priced.nodes().size() <= plain.nodes().size() * 1.5);
    }

    @Test
    void aDeckOneWideIsWalkedAsBefore() {
        assertEquals(walk(new Navigator(deck(1)), 0, 0).nodes(), walk(new Navigator(deck(1)).pricingDrops(), 0, 0).nodes());
    }

    @Test
    void besideADropByRowsAndAWallBetweenIsNoHarm() {
        var navigator = new Navigator(deck(5));
        assertEquals(1, navigator.dropBeside(new Cell(12, 0, 0)));
        assertEquals(2, navigator.dropBeside(new Cell(12, 0, 1)));
        assertEquals(0, navigator.dropBeside(new Cell(12, 0, 2)));
        var walled = deck(5);
        for (int x = 0; x <= 24; x++) for (int y = 0; y <= 1; y++) walled.set(x, y, 0, RoutePlannerTest.Block.STONE);
        assertEquals(0, new Navigator(walled).dropBeside(new Cell(12, 0, 1)), "a wall two high along the side");
    }

    private static final Predicate<Cell> DECK = at -> at.y() == -1 && at.x() >= 0 && at.x() <= 24 && at.z() >= 0 && at.z() <= 4;

    @Test
    void theBrickInTheMiddleForOneAtTheSide() {
        assertEquals(new Cell(12, -1, 2), InnerBrick.inward(new Cell(12, -1, 0), DECK, DECK.negate()));
        assertEquals(new Cell(12, -1, 2), InnerBrick.inward(new Cell(12, -1, 2), DECK, DECK.negate()));
    }

    @Test
    void aSideNotSeenIsNotOpen() {
        assertEquals(new Cell(12, -1, 0), InnerBrick.inward(new Cell(12, -1, 0), DECK, at -> false));
    }

    @Test
    void aParapetsTopIsAnOuterRowAndTheDeckLiesUnderIt() {
        Predicate<Cell> bricks = at -> at.x() >= 0 && at.x() <= 24 && (at.y() == 0 ? at.z() == 0 || at.z() == 4 : at.y() == -1 && at.z() >= 0 && at.z() <= 4);
        Predicate<Cell> taken = at -> bricks.test(at) && !bricks.test(at.up());
        Predicate<Cell> open = at -> at.z() < 0 || at.z() > 4 || at.x() < 0 || at.x() > 24;
        assertEquals(new Cell(12, -1, 2), InnerBrick.inward(new Cell(12, 0, 0), taken, open));
    }

    @Test
    void onADeckOneWideTheBrickStays() {
        Predicate<Cell> one = at -> at.y() == -1 && at.z() == 0 && at.x() >= 0 && at.x() <= 24;
        assertEquals(new Cell(12, -1, 0), InnerBrick.inward(new Cell(12, -1, 0), one, one.negate()));
    }
}
