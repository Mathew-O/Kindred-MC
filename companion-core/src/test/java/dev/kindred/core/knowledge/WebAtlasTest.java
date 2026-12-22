package dev.kindred.core.knowledge;

import dev.kindred.core.atlas.Atlas;
import dev.kindred.core.atlas.Priors;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** F-32b1: the atlas written through into the player's web, and an atlas rebuilt from the web answering as the live one. */
class WebAtlasTest {
    private static final Priors PRIORS = Priors.standard();
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final String[] WORLDS = {"minecraft:overworld", "minecraft:the_nether"};

    private static Atlas.Place place(Random r) {
        return new Atlas.Place(WORLDS[r.nextInt(WORLDS.length)], r.nextInt(2000) - 1000, r.nextInt(120) - 60, r.nextInt(2000) - 1000);
    }

    /** A history of what the campaign feeds an atlas: stands, sightings, gone, hurts and deaths, shelters. */
    private static void play(Atlas atlas, Random r, int steps, long from) {
        for (int i = 0; i < steps; i++) {
            long t = from + i * 20L;
            switch (r.nextInt(10)) {
                case 0, 1, 2, 3 -> atlas.visit(place(r), r.nextBoolean() ? "minecraft:plains" : r.nextBoolean() ? null : "a|b%c", t);
                case 4, 5 -> atlas.sighted(Atlas.Resource.values()[r.nextInt(Atlas.Resource.values().length)], place(r), t, r.nextBoolean() ? null : "Sol");
                case 6 -> atlas.gone(Atlas.Resource.values()[r.nextInt(Atlas.Resource.values().length)], place(r));
                case 7, 8 -> atlas.harmed(place(r), r.nextBoolean(), t, r.nextInt(4) == 0 ? Atlas.DEATH : 1);
                default -> atlas.shelter(place(r), r.nextBoolean() ? "bed" : "sealed hole");
            }
        }
    }

    /** Every query the campaign asks of its atlas, the same of both, from many places and at many times. */
    private static void sameAnswers(Atlas live, Atlas rebuilt, Random r) {
        assertEquals(live.explored(), rebuilt.explored(), "explored");
        for (var resource : Atlas.Resource.values()) {
            assertEquals(live.lastSeen(resource), rebuilt.lastSeen(resource), "lastSeen " + resource);
        }
        for (int i = 0; i < 40; i++) {
            var from = place(r);
            var resource = Atlas.Resource.values()[r.nextInt(Atlas.Resource.values().length)];
            long now = 200_000 + r.nextInt(400_000);
            boolean night = r.nextBoolean();
            assertEquals(live.whereToLookFor(resource, from), rebuilt.whereToLookFor(resource, from), "whereToLookFor");
            assertEquals(live.nearestFrontier(from, resource), rebuilt.nearestFrontier(from, resource), "nearestFrontier");
            assertEquals(live.dangerAt(from, night, now), rebuilt.dangerAt(from, night, now), 1e-9, "dangerAt");
            assertEquals(live.dangerNear(from, 64, night, now, 0.0), rebuilt.dangerNear(from, 64, night, now, 0.0), "dangerNear");
            assertEquals(live.safeShelterNear(from, 2000), rebuilt.safeShelterNear(from, 2000), "safeShelterNear");
        }
    }

    private static void sameSnapshot(Atlas.Snapshot a, Atlas.Snapshot b) {
        assertEquals(a.chunks(), b.chunks(), "chunks, in order");
        assertEquals(a.shelters(), b.shelters(), "shelters, in order");
        assertEquals(new HashSet<>(a.danger()), new HashSet<>(b.danger()), "the danger map");
    }

    @Test
    void anAtlasRebuiltFromTheWebAnswersEveryCampaignQueryAsTheLiveOne() {
        for (long seed = 1; seed <= 6; seed++) {
            var r = new Random(seed);
            var atlas = new Atlas(PRIORS);
            var web = new KnowledgeWeb(OWNER);
            long t = 0;
            for (int round = 0; round < 5; round++) {
                play(atlas, r, 400, t);
                t += 400 * 20L;
                WebAtlas.write(web, OWNER, atlas.snapshot(), t);
                var read = WebAtlas.read(web, OWNER);
                sameSnapshot(atlas.snapshot(), read);
                sameAnswers(atlas, Atlas.restore(read, PRIORS), new Random(seed * 31 + round));
            }
        }
    }

    @Test
    void aRepeatChangesNothingAndTheWebIsSizedAsTheAtlas() {
        var r = new Random(7);
        var atlas = new Atlas(PRIORS);
        var web = new KnowledgeWeb(OWNER);
        play(atlas, r, 600, 0);
        var first = WebAtlas.write(web, OWNER, atlas.snapshot(), 20_000);
        assertTrue(first.added() > 0);
        int size = web.size();
        var again = WebAtlas.write(web, OWNER, atlas.snapshot(), 20_100);
        assertFalse(again.any(), "the same atlas written again changes nothing: " + again);
        assertEquals(size, web.size());
        assertEquals(facts(atlas.snapshot()), web.size(), "one relation for each thing the atlas holds");
        // It goes on, things drop out of it: what it dropped is ended and gone from the web, which stays its size.
        for (int round = 0; round < 10; round++) {
            play(atlas, r, 300, 30_000 + round * 6_000L);
            var c = WebAtlas.write(web, OWNER, atlas.snapshot(), 40_000 + round * 6_000L);
            assertEquals(facts(atlas.snapshot()), web.size(), "round " + round + ": " + c);
        }
    }

    @Test
    void pastItsBoundTheAtlasDropsChunksAndTheWebDropsThemToo() {
        var atlas = new Atlas(PRIORS);
        var web = new KnowledgeWeb(OWNER);
        for (int i = 0; i < Atlas.MAX_CHUNKS + 300; i++) atlas.visit(new Atlas.Place("minecraft:overworld", i * 16, 64, 0), "minecraft:plains", i);
        WebAtlas.write(web, OWNER, atlas.snapshot(), Atlas.MAX_CHUNKS + 300);
        assertEquals(Atlas.MAX_CHUNKS, web.size());
        for (int i = 0; i < 500; i++) atlas.visit(new Atlas.Place("minecraft:overworld", i * 16, 64, 4096), "minecraft:desert", 10_000 + i);
        var c = WebAtlas.write(web, OWNER, atlas.snapshot(), 20_000);
        assertEquals(500, c.added());
        assertEquals(500, c.ended());
        assertEquals(Atlas.MAX_CHUNKS, web.size(), "ended facts dropped, not kept as history");
        sameSnapshot(atlas.snapshot(), WebAtlas.read(web, OWNER));
    }

    @Test
    void writtenThroughFactsAreTheOwnersAloneAndNoOneElseMayKnowThem() {
        var atlas = new Atlas(PRIORS);
        atlas.sighted(Atlas.Resource.DIAMOND, new Atlas.Place("minecraft:overworld", 10, -50, 10), 100, null);
        atlas.shelter(new Atlas.Place("minecraft:overworld", 0, 64, 0), "bed");
        var web = new KnowledgeWeb(OWNER);
        WebAtlas.write(web, OWNER, atlas.snapshot(), 200);
        var other = new dev.kindred.core.wire.Listener(UUID.randomUUID(), "Sol", false, java.util.Set.of(), "", "", "", true, null, null);
        assertTrue(web.query(KnowledgeWeb.Viewer.of(other), 300, x -> true).isEmpty(), "another player is told none of it");
    }

    private static int facts(Atlas.Snapshot s) {
        int n = 0;
        for (var c : s.chunks()) n += 1 + c.sightings().size();
        for (var d : s.danger()) if (!d.harms().isEmpty()) n++;
        return n + s.shelters().size();
    }
}
