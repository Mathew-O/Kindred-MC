package dev.kindred.fabric;

import com.google.gson.Gson;
import dev.kindred.core.atlas.Atlas;
import dev.kindred.core.atlas.Priors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c4ey: the atlas's file with the places a player saw animals at, and one written before it had them. */
class HerdSaveTest {
    @Test
    void thePlacesAreInTheFileAndAFileWithoutThemStillLoads() {
        var priors = Priors.standard();
        var gson = new Gson();
        var atlas = new Atlas(priors);
        var at = new Atlas.Place("overworld", 60, 64, -8);
        atlas.visit(at, "plains", 1);
        atlas.herds().saw(at, "cow", 2, 50);
        var back = Atlas.restore(gson.fromJson(gson.toJson(atlas.snapshot()), Atlas.Snapshot.class), priors);
        assertEquals(atlas.herds().all(), back.herds().all());
        assertEquals(1, back.explored());
        var older = gson.fromJson("{\"chunks\":[{\"dimension\":\"overworld\",\"x\":1,\"z\":2,\"last\":3,\"visited\":true}],\"danger\":[],\"shelters\":[]}", Atlas.Snapshot.class);
        assertEquals(1, Atlas.restore(older, priors).explored());
        assertTrue(Atlas.restore(older, priors).herds().all().isEmpty());
    }
}
