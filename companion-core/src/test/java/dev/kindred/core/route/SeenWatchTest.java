package dev.kindred.core.route;

import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeenWatchTest {
    private static final double[] HERE = {0, 0, 0}, THERE = {20, 0, 0};
    private static final SeenWatch.Look NOWHERE = (eye, kind, at) -> false, ANYWHERE = (eye, kind, at) -> true, FROM_THERE = (eye, kind, at) -> eye[0] == 20;

    @Test
    void aPlaceInSightNowOrAsItBecameKnownIsNoBreach() {
        var watch = new SeenWatch();
        assertEquals(Optional.of(SeenWatch.Verdict.SEEN), watch.begun(Sight.Kind.STONE, new Cell(1, 0, 0), HERE, ANYWHERE));
        watch.noted(Sight.Kind.GRAVEL, new Cell(2, 0, 0), THERE, false);
        assertEquals(Optional.of(SeenWatch.Verdict.SEEN), watch.begun(Sight.Kind.GRAVEL, new Cell(2, 0, 0), HERE, FROM_THERE));
        assertEquals("2 begun to gravel, obsidian, stone or logs, 0 of them to a place never in its sight; 0 by its own hand, 0 told or kept from before, 0 not judged", watch.sums("Iron").orElseThrow());
    }

    @Test
    void aPlaceNeverInSightIsOneAndNamedThreeTimesAtMost() {
        var watch = new SeenWatch();
        for (int x = 1; x <= 5; x++) {
            watch.noted(Sight.Kind.STONE, new Cell(x, 0, 0), THERE, false);
            assertEquals(Optional.of(SeenWatch.Verdict.NEVER), watch.begun(Sight.Kind.STONE, new Cell(x, 0, 0), HERE, NOWHERE));
            assertEquals(Optional.empty(), watch.begun(Sight.Kind.STONE, new Cell(x, 0, 0), HERE, NOWHERE), "its next step the same one");
        }
        String sums = watch.sums("Iron").orElseThrow();
        assertTrue(sums.startsWith("5 begun") && sums.contains("5 of them to a place never in its sight: stone 1, 0, 0 (known from 20, 0, 0); stone 2, 0, 0") && !sums.contains("stone 4"), sums);
    }

    @Test
    void itsOwnHandAndATeammatesWordCountApart() {
        var watch = new SeenWatch();
        watch.noted(Sight.Kind.STONE, new Cell(1, 0, 0), HERE, true);
        assertEquals(Optional.of(SeenWatch.Verdict.OWN), watch.begun(Sight.Kind.STONE, new Cell(1, 0, 0), HERE, NOWHERE));
        watch.noted(Sight.Kind.LOG, new Cell(2, 0, 0), null, false);
        assertEquals(Optional.of(SeenWatch.Verdict.TOLD), watch.begun(Sight.Kind.LOG, new Cell(2, 0, 0), HERE, NOWHERE));
        watch.told(new Cell(9, 0, 0));
        assertTrue(watch.sums("Wood").orElseThrow().endsWith("0 of them to a place never in its sight; 1 by its own hand, 2 told or kept from before, 0 not judged"));
    }

    @Test
    void stonesPushNoTreeOutAndWhatIsNoLongerNotedIsNotJudged() {
        var watch = new SeenWatch();
        watch.noted(Sight.Kind.LOG, new Cell(1, 0, 0), THERE, false);
        for (int i = 0; i <= SeenWatch.KEPT; i++) watch.noted(Sight.Kind.STONE, new Cell(i, 5, 0), THERE, false);
        assertEquals(Optional.of(SeenWatch.Verdict.SEEN), watch.begun(Sight.Kind.LOG, new Cell(1, 0, 0), HERE, FROM_THERE));
        assertEquals(Optional.of(SeenWatch.Verdict.UNJUDGED), watch.begun(Sight.Kind.STONE, new Cell(0, 5, 0), HERE, NOWHERE), "the oldest stone, out");
        assertEquals(Optional.of(SeenWatch.Verdict.NEVER), watch.begun(Sight.Kind.STONE, new Cell(1, 5, 0), HERE, NOWHERE));
    }

    @Test
    void itsSumsAreSaidOnceAGoalAndOnlyWhenTheyGrew() {
        var watch = new SeenWatch();
        assertEquals(Optional.empty(), watch.sums("Wood"), "nothing begun");
        watch.begun(Sight.Kind.LOG, new Cell(1, 0, 0), HERE, ANYWHERE);
        assertEquals(Optional.empty(), watch.sums("Wood"), "the same goal");
        assertTrue(watch.sums("Iron").isPresent());
        assertEquals(Optional.empty(), watch.sums("Wood"), "none since");
        assertEquals(Optional.empty(), watch.begun(Sight.Kind.IRON_ORE, new Cell(2, 0, 0), HERE, NOWHERE), "not watched");
    }
}
