package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.kindred.core.route.WalkOrClimb.End;
import dev.kindred.core.route.WalkOrClimb.Turn;
import org.junit.jupiter.api.Test;

/** F-25c4fm: the turn moves as a step ends, never for being asked. */
class WalkOrClimbTest {
    private static final Cell HERE = new Cell(0, 10, 0);

    private static Turn ask(WalkOrClimb w, Cell at, double off, boolean bare) { return w.ask(0, at, off, true, bare, true); }

    private static void end(WalkOrClimb w, Turn turn, End end, Cell at, double off, boolean dug, boolean moved) { w.ended(turn, end, at, off, true, false, dug, moved); }

    @Test
    void askingChangesNothing() {
        var w = new WalkOrClimb();
        for (int i = 0; i < 50; i++) assertEquals(Turn.WALK, ask(w, HERE, 60, false));
        end(w, Turn.WALK, End.REFUSED, HERE, 60, false, false);
        for (int i = 0; i < 50; i++) assertEquals(Turn.MADE, ask(w, HERE, 60, false));
    }

    @Test
    void aStepCutOffIsGivenAgain() {
        var w = new WalkOrClimb();
        ask(w, HERE, 60, false);
        end(w, Turn.WALK, End.CUT, HERE, 60, false, false);
        assertEquals(Turn.WALK, ask(w, HERE, 60, false));
    }

    @Test
    void aWalkThatGetsNearerWalksOn() {
        var w = new WalkOrClimb();
        ask(w, HERE, 60, false);
        end(w, Turn.WALK, End.DONE, HERE, 40, false, true);
        assertEquals(Turn.WALK, ask(w, HERE, 40, false));
        end(w, Turn.WALK, End.DONE, HERE, 39, false, true);
        assertEquals(Turn.MADE, ask(w, HERE, 39, false), "one nearer is no nearer");
    }

    @Test
    void walkingOutToTheSamePlaceAgainIsNoNearer() {
        var w = new WalkOrClimb();
        ask(w, HERE, 75, false);
        end(w, Turn.WALK, End.DONE, HERE, 58, false, true);
        assertEquals(Turn.WALK, ask(w, HERE, 75, false), "back at the shore for air, it walks out again");
        end(w, Turn.WALK, End.DONE, HERE, 58, false, true);
        assertEquals(Turn.MADE, ask(w, HERE, 75, false));
    }

    @Test
    void theMadeWaysCutsOpenTheWalkAgainAndItsRoundsAreKept() {
        var w = new WalkOrClimb();
        ask(w, HERE, 60, false);
        end(w, Turn.WALK, End.REFUSED, HERE, 60, false, false);
        ask(w, HERE, 60, false);
        end(w, Turn.MADE, End.DONE, HERE, 60, true, false);
        assertEquals(Turn.MADE, ask(w, HERE, 60, false), "a dig alone is no round");
        end(w, Turn.MADE, End.DONE, HERE, 59, false, true);
        assertEquals(Turn.WALK, ask(w, HERE, 59, false));
        for (int round = 1; round <= WalkOrClimb.ROUNDS; round++) {
            end(w, Turn.WALK, End.REFUSED, HERE, 59, false, false);
            assertEquals(Turn.MADE, ask(w, HERE, 59, false), "round " + round);
            end(w, Turn.MADE, End.DONE, HERE, 59, true, false);
            end(w, Turn.MADE, End.DONE, HERE, 59, false, true);
        }
        assertEquals(Turn.CLIMB, ask(w, HERE, 59, false), "its rounds are kept over the walks between");
    }

    @Test
    void aTunnelABlockAtATimeIsNearerEachTime() {
        var w = new WalkOrClimb();
        ask(w, HERE, 24, false);
        for (int off = 24; off > 4; off--) {
            end(w, Turn.WALK, End.REFUSED, HERE, off, false, false);
            assertEquals(Turn.MADE, ask(w, HERE, off, false));
            end(w, Turn.MADE, End.DONE, HERE, off, true, false);
            end(w, Turn.MADE, End.DONE, HERE, off - 1, false, true);
            assertEquals(Turn.WALK, ask(w, HERE, off - 1, false));
        }
    }

    @Test
    void theClimbHoldsTillItIsEightAwayOrOut() {
        var w = new WalkOrClimb();
        ask(w, HERE, 60, true);
        w.walkRefused(HERE, true, true);
        assertEquals(Turn.CLIMB, ask(w, HERE, 60, true), "no pickaxe: at once");
        assertEquals(Turn.CLIMB, ask(w, new Cell(4, 16, 0), 60, true));
        assertEquals(Turn.WALK, ask(w, new Cell(6, 16, 0), 60, true));
        w.walkRefused(HERE, true, true);
        ask(w, HERE, 60, true);
        assertEquals(Turn.WALK, w.ask(0, HERE, 60, false, true, true), "under the sky");
        w.walkRefused(HERE, true, true);
        ask(w, HERE, 60, true);
        assertEquals(Turn.WALK, ask(w, HERE, 60, false), "a pickaxe since");
    }

    @Test
    void withNoPickaxeInTheNetherItMakesItsWay() {
        var w = new WalkOrClimb();
        w.ask(0, HERE, 60, true, true, false);
        w.walkRefused(HERE, true, true);
        assertEquals(Turn.MADE, w.ask(0, HERE, 60, true, true, false));
    }

    @Test
    void withNothingToClimbAllIsAskedAfresh() {
        var w = new WalkOrClimb();
        ask(w, HERE, 60, false);
        w.walkRefused(HERE, true, false);
        w.nothingMade();
        assertEquals(Turn.CLIMB, ask(w, HERE, 60, false));
        w.nothingToClimb(100);
        w.nothingToClimb(110);
        assertEquals(Turn.CLIMB, ask(w, HERE, 60, false), "a moment is nothing");
        for (int t = 120; t <= 160; t += 10) w.nothingToClimb(t);
        assertEquals(Turn.WALK, ask(w, HERE, 60, false));
    }

    @Test
    void aMadeWayThatGainedNothingIsRememberedTillSomethingGains() {
        var w = new WalkOrClimb();
        ask(w, HERE, 60, false);
        w.walkRefused(HERE, true, false);
        w.nothingMade();
        assertEquals(Turn.WALK, ask(w, new Cell(8, 10, 0), 61, false), "eight away, the walk is asked again");
        assertEquals(true, w.madeWayFutile());
        end(w, Turn.WALK, End.DONE, HERE, 50, false, true);
        assertEquals(false, w.madeWayFutile());
    }

    @Test
    void aMadeWayWhoseStepsNeverEndHasItsTurnForAWhileOnly() {
        var w = new WalkOrClimb();
        ask(w, HERE, 60, false);
        w.walkRefused(HERE, true, false);
        assertEquals(Turn.MADE, w.ask(100, HERE, 60, true, false, true));
        assertEquals(Turn.MADE, w.ask(1_200, HERE, 57, true, false, true), "nearer: from here again");
        assertEquals(Turn.MADE, w.ask(2_400, HERE, 56.8, true, false, true));
        assertEquals(Turn.CLIMB, w.ask(2_401, HERE, 56.8, true, false, true));
    }

    @Test
    void askedAgainUnderCoverTheWalkIsForTheWholeWay() {
        var w = new WalkOrClimb();
        ask(w, HERE, 60, false);
        assertEquals(false, w.wholeWayOnly(true));
        w.walkRefused(HERE, true, false);
        w.nothingMade();
        ask(w, new Cell(6, 16, 0), 60, false);
        assertEquals(true, w.wholeWayOnly(true));
        assertEquals(false, w.wholeWayOnly(false), "out under the sky part of the way is progress");
        end(w, Turn.WALK, End.DONE, HERE, 40, false, true);
        assertEquals(false, w.wholeWayOnly(true));
    }
}
