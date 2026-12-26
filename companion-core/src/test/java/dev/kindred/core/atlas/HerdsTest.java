package dev.kindred.core.atlas;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c4ey: where a player saw animals, kept by place, in the atlas's save. */
class HerdsTest {
    private static Atlas.Place at(int x, int z) { return new Atlas.Place("overworld", x, 64, z); }

    @Test
    void sightingsNearEachOtherAreOnePlaceAsLastSeen() {
        var herds = new Herds();
        herds.saw(at(0, 0), "cow", 3, 100);
        herds.saw(at(10, 10), "sheep", 2, 200);
        assertEquals(List.of(new Herds.Herd(at(10, 10), "sheep", 2, 200)), herds.all());
        herds.saw(at(40, 0), "pig", 1, 300);
        assertEquals(2, herds.all().size());
        herds.saw(at(40, 0), "pig", 0, 400);
        assertEquals(1, herds.nearest(at(40, 0), 1, h -> true).orElseThrow().grown(), "none seen is no sighting");
    }

    @Test
    void theNearestInItsDimensionWithinReachThatIsWanted() {
        var herds = new Herds();
        herds.saw(at(100, 0), "cow", 2, 1);
        herds.saw(at(-50, 0), "pig", 2, 2);
        herds.saw(new Atlas.Place("the_nether", 1, 64, 0), "chicken", 1, 3);
        assertEquals("pig", herds.nearest(at(0, 0), 256, h -> true).orElseThrow().kind());
        assertEquals("cow", herds.nearest(at(0, 0), 256, h -> !h.kind().equals("pig")).orElseThrow().kind());
        assertTrue(herds.nearest(at(0, 0), 49, h -> true).isEmpty());
    }

    @Test
    void aBarePlaceIsStruckOffAndTheLongestUnseenGoesFirst() {
        var herds = new Herds();
        herds.saw(at(0, 0), "cow", 2, 5);
        assertTrue(herds.bare(herds.all().getFirst()));
        assertTrue(herds.all().isEmpty());
        for (int i = 0; i <= Herds.MAX; i++) herds.saw(at(100 * i, 0), "cow", 2, i == 7 ? 0 : 10 + i);
        assertEquals(Herds.MAX, herds.all().size());
        assertTrue(herds.nearest(at(700, 0), 10, h -> true).isEmpty(), "the longest unseen dropped");
    }

    @Test
    void itIsSavedWithTheAtlasAndAnOlderSaveStillLoads() {
        var priors = Priors.standard();
        var atlas = new Atlas(priors);
        atlas.visit(at(0, 0), "plains", 1);
        atlas.herds().saw(at(60, 0), "cow", 2, 50);
        var back = Atlas.restore(atlas.snapshot(), priors);
        assertEquals(atlas.herds().all(), back.herds().all());
        assertEquals(1, back.explored());
        assertTrue(Atlas.restore(new Atlas.Snapshot(atlas.snapshot().chunks(), null, null), priors).herds().all().isEmpty());
        assertTrue(Atlas.restore(new Atlas.Snapshot(null, null, null, null), priors).herds().all().isEmpty(), "an older save's list is missing");
        var torn = java.util.Arrays.asList(null, new Herds.Herd(null, "cow", 2, 1));
        assertTrue(Atlas.restore(new Atlas.Snapshot(null, null, null, torn), priors).herds().all().isEmpty(), "a row with no place is left out");
    }
}
