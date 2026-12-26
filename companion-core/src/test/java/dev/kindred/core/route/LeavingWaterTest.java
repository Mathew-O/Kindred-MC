package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4ep: the way out of the water is kept to between bobs, and ends. */
class LeavingWaterTest {
    private static final Cell SHORE = new Cell(0, 62, 0);

    private static Cell at(int x) { return new Cell(x, 62, 0); }

    @Test
    void keptWhileItGetsNearerAndDoneOnceItStands() {
        var leaving = new LeavingWater();
        assertFalse(leaving.kept(0));
        for (int x = 20, now = 0; x > 0; x--, now += 200) {
            leaving.given(at(x), SHORE, now);
            assertTrue(leaving.kept(now + 199), "a block nearer each time");
        }
        leaving.done();
        assertFalse(leaving.kept(4000));
    }

    @Test
    void letGoWhenItGetsNoNearerWhateverCellItIsToldToGoTo() {
        var leaving = new LeavingWater();
        leaving.given(at(10), SHORE, 0);
        for (int now = 20; now < LeavingWater.NO_NEARER; now += 20) leaving.given(at(10), new Cell(-now, 62, 0), now);
        assertTrue(leaving.kept(LeavingWater.NO_NEARER - 1));
        assertFalse(leaving.kept(LeavingWater.NO_NEARER));
        leaving.given(at(5), SHORE, LeavingWater.NO_NEARER + 10);
        assertFalse(leaving.kept(LeavingWater.NO_NEARER + 11), "let go for a while");
        int again = LeavingWater.NO_NEARER + LeavingWater.LET_GO;
        leaving.given(at(5), SHORE, again);
        assertTrue(leaving.kept(again + 1));
    }
}
