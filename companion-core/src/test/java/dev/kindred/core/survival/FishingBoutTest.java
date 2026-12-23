package dev.kindred.core.survival;

import dev.kindred.core.atlas.Atlas;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c4ey3: a hungry player's fishing at one water ends when it goes on bringing nothing. */
class FishingBoutTest {
    private static final Atlas.Place POND = new Atlas.Place("overworld", 1, 62, 3);

    @Test
    void fiveCastsRunningWithNothingToEatEndIt() {
        var bout = new FishingBout(POND, 100, 8, 0);
        for (int i = 1; i < FishingBout.MISSES; i++) {
            bout.castEnded();
            assertNull(bout.over(100 + i * 300), "cast " + i);
        }
        bout.castEnded();
        assertEquals("5 casts running with nothing to eat", bout.over(1600));
    }

    @Test
    void aCatchBeginsTheCountAfreshAndEatingItIsNoSecondGain() {
        var bout = new FishingBout(POND, 0, 8, 0);
        for (int i = 0; i < 4; i++) bout.castEnded();
        bout.has(8, 2, 1500);
        bout.castEnded();
        assertNull(bout.over(1600));
        bout.has(10, 0, 1620);
        for (int i = 0; i < 3; i++) bout.castEnded();
        assertNull(bout.over(2500), "four since the catch, not five");
        bout.castEnded();
        assertNotNull(bout.over(2600), "eating it began nothing afresh");
        assertTrue(bout.told(2600, 10).startsWith("2600 ticks, 9 casts, 1 that fed it, food 8 to 10"), bout.told(2600, 10));
    }

    @Test
    void aLongWhileThereNoBetterFedEndsItWithoutACast() {
        var bout = new FishingBout(POND, 0, 8, 0);
        assertNull(bout.over(2400));
        assertEquals("2400 ticks there no better fed", bout.over(2401));
        bout.has(8, 2, 2401);
        assertNull(bout.over(4800), "from the last gain");
    }
}
