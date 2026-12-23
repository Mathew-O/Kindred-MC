package dev.kindred.core.atlas;

import dev.kindred.core.atlas.HerdWalk.What;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c4ey: the walk back to where a player saw animals, broken off, carried away, refused. */
class HerdWalkTest {
    private static Atlas.Place at(int x) { return new Atlas.Place("overworld", x, 64, 0); }

    private static Herds herds(int... xs) {
        var herds = new Herds();
        for (int x : xs) herds.saw(at(x), "cow", 2, x);
        return herds;
    }

    private static HerdWalk.Step ask(HerdWalk walk, Herds herds, int x, long tick) { return walk.ask(herds, at(x), tick, herd -> true); }

    @Test
    void itGoesToTheNearestAndLeavesItWhenNoGroundIsGained() {
        var walk = new HerdWalk();
        var herds = herds(100, -150);
        var first = ask(walk, herds, 0, 10_000);
        assertEquals(What.GO, first.what());
        assertTrue(first.begun());
        assertEquals(at(100), first.herd().at());
        assertFalse(ask(walk, herds, 0, 10_020).begun());
        for (long t = 10_040; t <= 10_600; t += 20) assertEquals(What.GO, ask(walk, herds, 0, t).what(), "tick " + t);
        var left = ask(walk, herds, 0, 10_620);
        assertEquals(What.LEFT, left.what());
        assertEquals(at(-150), ask(walk, herds, 0, 10_640).herd().at(), "the next it knows");
    }

    @Test
    void brokenOffAndAskedAgainMuchLaterItGoesOn() {
        var walk = new HerdWalk();
        var herds = herds(100);
        ask(walk, herds, 0, 10_000);
        assertEquals(What.GO, ask(walk, herds, 50, 10_020).what());
        var again = ask(walk, herds, 50, 15_000);
        assertEquals(What.GO, again.what(), "a fight or a night between is not ground not gained");
        assertFalse(again.begun());
        for (long t = 15_020; t <= 15_600; t += 20) assertEquals(What.GO, ask(walk, herds, 50, t).what());
        assertEquals(What.LEFT, ask(walk, herds, 50, 15_620).what(), "its own clock from there");
    }

    @Test
    void carriedAwayItCountsFromWhereItThenStands() {
        var walk = new HerdWalk();
        var herds = herds(100);
        ask(walk, herds, 0, 10_000);
        ask(walk, herds, 90, 10_020);
        ask(walk, herds, 0, 11_000);
        ask(walk, herds, 10, 11_020);
        for (long t = 11_040; t <= 11_600; t += 20) assertEquals(What.GO, ask(walk, herds, 10, t).what());
        assertEquals(What.GO, ask(walk, herds, 10, 11_615).what(), "gained at 11,020, though never as near as before");
    }

    @Test
    void drawnBackEachTimeItEndsWithinSixBreaks() {
        var walk = new HerdWalk();
        var herds = herds(100);
        ask(walk, herds, 0, 10_000);
        assertEquals(What.GO, ask(walk, herds, 10, 10_020).what());
        long t = 10_020;
        for (int i = 1; i < HerdWalk.BREAKS; i++) {
            assertEquals(What.GO, ask(walk, herds, 0, t += 60).what(), "break " + i);
            assertEquals(What.GO, ask(walk, herds, 10, t += 20).what(), "the same ten blocks gained again");
        }
        var left = ask(walk, herds, 0, t + 60);
        assertEquals(What.LEFT, left.what());
        assertEquals("broken off 6 times, no nearer than 90 blocks", left.why());
    }

    @Test
    void brokenOffFiveTimesAndThenLetThroughItArrives() {
        var walk = new HerdWalk();
        var herds = herds(100);
        ask(walk, herds, 0, 10_000);
        long t = 10_000;
        for (int i = 1; i < HerdWalk.BREAKS; i++) assertEquals(What.GO, ask(walk, herds, 0, t += 60).what(), "break " + i);
        for (int x = 5; x <= 100; x += 5) assertEquals(What.GO, ask(walk, herds, x, t += 20).what(), "at " + x);
        for (int i = 1; i < HerdWalk.BREAKS; i++) assertEquals(What.GO, ask(walk, herds, 100, t += 60).what(), "its breaks counted from nothing again, " + i);
    }

    @Test
    void anotherPlaceBeginsWithNoBreaks() {
        var walk = new HerdWalk();
        var herds = herds(100, -150);
        ask(walk, herds, 0, 10_000);
        long t = 10_000;
        for (int i = 1; i < HerdWalk.BREAKS; i++) ask(walk, herds, 0, t += 60);
        assertEquals(What.LEFT, ask(walk, herds, 0, t += 60).what());
        var next = ask(walk, herds, 0, t += 20);
        assertEquals(at(-150), next.herd().at());
        assertEquals(What.GO, ask(walk, herds, 0, t + 60).what());
    }

    @Test
    void aLongWalkOfItsOwnIsNoBreakingOff() {
        var walk = new HerdWalk();
        var herds = herds(100);
        ask(walk, herds, 0, 10_000);
        for (int i = 1; i <= 3; i++) {
            walk.ended(10_000 + 200 * i, false);
            assertEquals(What.GO, ask(walk, herds, 0, 10_001 + 200 * i - 1).what(), "leg " + i);
        }
        walk.ended(10_800, false);
        assertEquals(What.LEFT, ask(walk, herds, 0, 10_801).what(), "four legs of its own and no ground gained");
    }

    @Test
    void refusedItMakesAWayThenLeavesThePlace() {
        var walk = new HerdWalk();
        var herds = herds(100);
        assertFalse(ask(walk, herds, 0, 10_000).makeWay());
        walk.ended(10_005, true);
        assertTrue(ask(walk, herds, 0, 10_006).makeWay());
        assertFalse(ask(walk, herds, 10, 10_020).makeWay(), "ground gained: a walk again");
        for (int i = 0; i < 3; i++) walk.ended(10_030 + i, true);
        assertEquals(What.LEFT, ask(walk, herds, 10, 10_040).what());
    }

    @Test
    void theOnlyPlaceGivenUpIsTakenAgainOnceItsTimeIsUpAndThePlayerIsElsewhere() {
        var walk = new HerdWalk();
        var herds = herds(100);
        var step = ask(walk, herds, 60, 10_000);
        assertEquals(What.LEFT, walk.noWay(step.herd(), at(60), 10_010).what());
        assertEquals(What.NONE, ask(walk, herds, 0, 10_020).what(), "its time not up, wherever it stands");
        assertEquals(What.NONE, ask(walk, herds, 60, 12_500).what(), "its time up, at the same wall");
        assertEquals(What.NONE, ask(walk, herds, 40, 12_520).what());
        assertEquals(What.GO, ask(walk, herds, 28, 12_540).what(), "32 off where it gave it up");
    }

    @Test
    void ofTwoPlacesTheOneGivenUpIsNotNextButMayBeAfterTheOther() {
        var walk = new HerdWalk();
        var herds = herds(100, 300);
        var step = ask(walk, herds, 90, 10_000);
        assertEquals(at(100), step.herd().at());
        walk.noWay(step.herd(), at(90), 10_010);
        var other = ask(walk, herds, 90, 10_020);
        assertEquals(at(300), other.herd().at());
        walk.noWay(other.herd(), at(90), 10_030);
        assertEquals(What.NONE, ask(walk, herds, 90, 10_040).what());
        assertEquals(at(100), ask(walk, herds, 90, 12_440).herd().at(), "its time up, and another taken since");
    }

    @Test
    void whetherThereIsAPlaceIsAskedWithoutSettingOut() {
        var walk = new HerdWalk();
        var herds = herds(100);
        assertTrue(walk.knows(herds, at(60), 10_000, herd -> true));
        assertFalse(walk.knows(herds, at(60), 10_000, herd -> false));
        assertFalse(walk.knows(herds(400), at(60), 10_000, herd -> true), "past its reach");
        var step = ask(walk, herds, 60, 10_010);
        assertTrue(step.begun(), "asking had begun nothing");
        walk.noWay(step.herd(), at(60), 10_020);
        assertFalse(walk.knows(herds, at(0), 10_030, herd -> true), "left, its time not up");
        assertTrue(walk.knows(herds, at(0), 12_500, herd -> true));
    }

    @Test
    void placesNotAllowedAreLeftOut() {
        assertEquals(What.NONE, new HerdWalk().ask(herds(100), at(0), 1, herd -> false).what());
        assertEquals(What.NONE, ask(new HerdWalk(), herds(300), 0, 1).what(), "past its reach");
    }
}
