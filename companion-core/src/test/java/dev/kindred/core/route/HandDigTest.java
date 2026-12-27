package dev.kindred.core.route;

import dev.kindred.core.route.HandDig.Answer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6n25: how far a dig by hand goes before it gives up, which way it goes then, and its rest. */
class HandDigTest {
    private static final double FAR = Double.POSITIVE_INFINITY;

    private static Cell at(int x, int z) { return new Cell(x, 70, z); }

    /** Digs north from z 0 till it is told otherwise; the z it was told at. */
    private static int north(HandDig dig, int x, int z, double portal) {
        while (dig.ask(Side.NORTH, at(x, z), portal, 0) == Answer.DIG) {
            dig.step(Side.NORTH, at(x, z), new Cell(x, 71, z - 1), portal);
            dig.step(Side.NORTH, at(x, z), new Cell(x, 70, z - 1), portal);
            z--;
            assertTrue(z > -200, "it never gave up");
        }
        return z;
    }

    @Test
    void aWayEndsTwentyFourBlocksAlong() {
        var dig = new HandDig();
        assertEquals(-24, north(dig, 0, 0, FAR));
        assertEquals(48, dig.dug());
        assertFalse(dig.resting(0));
    }

    @Test
    void theNextWayIsNeitherThatOneNorBackThroughItsOwnTunnel() {
        var dig = new HandDig();
        int z = north(dig, 0, 0, FAR);
        assertEquals(Answer.BARRED, dig.ask(Side.NORTH, at(0, z), FAR, 1));
        assertEquals(Answer.BARRED, dig.ask(Side.SOUTH, at(0, z), FAR, 1));
        assertEquals(Answer.DIG, dig.ask(Side.EAST, at(0, z), FAR, 1));
        dig.step(Side.EAST, at(0, z), new Cell(1, 71, z), FAR);
        assertEquals(Answer.BARRED, dig.ask(Side.WEST, at(1, z), FAR, 1), "back along the second");
    }

    @Test
    void onItsFirstWayTheWayBackIsBarredToo() {
        var dig = new HandDig();
        assertEquals(Answer.DIG, dig.ask(Side.SOUTH, at(0, 0), FAR, 0), "nothing dug yet");
        dig.step(Side.NORTH, at(0, 0), new Cell(0, 71, -1), FAR);
        assertEquals(Answer.BARRED, dig.ask(Side.SOUTH, at(0, -1), FAR, 0));
        assertEquals(Answer.DIG, dig.ask(Side.WEST, at(0, -1), FAR, 0));
    }

    @Test
    void afterTwoWaysItRestsAndThenBeginsAnew() {
        var dig = new HandDig();
        int z = north(dig, 0, 0, FAR), x = 0;
        Answer last;
        while ((last = dig.ask(Side.EAST, at(x, z), FAR, 10)) == Answer.DIG) dig.step(Side.EAST, at(x, z), new Cell(++x, 71, z), FAR);
        assertEquals(Answer.ENDS, last);
        assertTrue(dig.resting(10));
        assertEquals(Answer.RESTS, dig.ask(Side.NORTH, at(x, z), FAR, 10 + HandDig.RESTS - 1));
        assertEquals(Answer.DIG, dig.ask(Side.NORTH, at(x, z), FAR, 10 + HandDig.RESTS));
    }

    @Test
    void itsPortalTwelveNearerItGoesOn() {
        var dig = new HandDig();
        int z = 0;
        while (z > -60) {
            assertEquals(Answer.DIG, dig.ask(Side.NORTH, at(0, z), 100 + z, 0), "at " + z);
            dig.step(Side.NORTH, at(0, z), new Cell(0, 71, --z), 100 + z);
        }
    }

    @Test
    void openGroundWalkedBeginsItAnew() {
        var dig = new HandDig();
        int z = north(dig, 0, 0, FAR);
        assertEquals(Answer.BARRED, dig.ask(Side.NORTH, at(0, z), FAR, 1));
        assertEquals(Answer.DIG, dig.ask(Side.NORTH, at(9, z - 5), FAR, 2), "ten off, by no dig of its own");
        assertEquals(0, dig.dug());
    }

    @Test
    void withNoWayLeftOnAnySideItRestsOnlyIfItWasDigging() {
        var dig = new HandDig();
        assertFalse(dig.none(5));
        assertFalse(dig.resting(5));
        dig.step(Side.NORTH, at(0, 0), null, FAR);
        assertFalse(dig.none(5), "a step along an open way is no dig");
        dig.step(Side.NORTH, at(0, 0), new Cell(0, 71, -1), FAR);
        assertTrue(dig.none(5));
        assertTrue(dig.resting(5 + HandDig.SHORT - 1));
        assertFalse(dig.resting(5 + HandDig.SHORT), "a short rest");
    }

    @Test
    void shortRestsDoNotLetItDigForEver() {
        var dig = new HandDig();
        int x = 0, blocks = 0;
        for (long tick = 0; tick < 200_000 && blocks <= 1000; tick += HandDig.SHORT) {
            if (dig.ask(Side.NORTH, at(0, 0), FAR, tick) != Answer.DIG) continue;
            for (int k = 0; k < 6; k++) { dig.step(Side.NORTH, at(0, 0), new Cell(++x, 71, 0), FAR); blocks++; }
            dig.none(tick);
            if (dig.resting(tick + HandDig.SHORT)) break;
        }
        assertEquals(HandDig.WAYS * HandDig.BLOCKS, blocks, "then the long rest");
    }

    @Test
    void turningAtEveryBlockItStillComesToAnEnd() {
        var dig = new HandDig();
        Side[] round = {Side.NORTH, Side.EAST};
        int x = 0, z = 0, asked = 0;
        while (!dig.resting(0)) {
            Side side = round[asked % 2];
            assertTrue(asked++ < 1000, "it never rests");
            if (dig.ask(side, at(x, z), FAR, 0) != Answer.DIG) continue;
            if (side == Side.NORTH) z--; else x++;
            dig.step(side, at(x, z), new Cell(x, 71 + asked % 2, z), FAR);
        }
        assertTrue(asked <= 200, "asked " + asked);
    }
}
