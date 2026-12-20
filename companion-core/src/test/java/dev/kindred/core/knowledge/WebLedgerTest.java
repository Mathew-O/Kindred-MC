package dev.kindred.core.knowledge;

import dev.kindred.core.social.PeerLedger;
import dev.kindred.core.social.PeerUpdate;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** F-32b1: the peer ledger written through into the player's web, and a ledger rebuilt from the web as the one kept. */
class WebLedgerTest {
    private static final UUID SELF = UUID.fromString("00000000-0000-0000-0000-0000000000b1");

    private static List<UUID> ids(int n) {
        var out = new ArrayList<UUID>();
        for (int i = 0; i < n; i++) out.add(UUID.fromString(String.format("00000000-0000-0000-0000-%012d", 100 + i)));
        return out;
    }

    /** What the runtime feeds a ledger: sightings, teammates' updates, episodes, gifts, people's claims and corrections. */
    private static void play(PeerLedger ledger, Random r, List<UUID> peers, int steps, long from) {
        for (int i = 0; i < steps; i++) {
            long now = from + i * 20L;
            UUID id = peers.get(r.nextInt(peers.size()));
            boolean person = id.getLeastSignificantBits() % 3 == 0;
            var kind = person ? PeerLedger.Kind.PERSON : PeerLedger.Kind.AI_PLAYER;
            String name = (person ? "Mat" : "Sol") + id.getLeastSignificantBits();
            var where = new PeerLedger.Place(r.nextBoolean() ? "minecraft:overworld" : "minecraft:the_nether", r.nextInt(500), 64, r.nextInt(500));
            switch (r.nextInt(8)) {
                case 0, 1 -> ledger.sighting(List.of(new PeerLedger.Sighting(id, name, kind, where)), now);
                case 2 -> { if (!person) ledger.update(new PeerUpdate(id, name, "mining | iron %", List.of("bread"), List.of("cobblestone"), r.nextBoolean() ? where : null), now); }
                case 3 -> ledger.episode(id, name, kind, "fought a zombie beside it " + i, now);
                case 4 -> ledger.gave(id, name, kind, "bread", 1 + r.nextInt(3), now);
                case 5 -> ledger.received(id, name, kind, "torch", 1 + r.nextInt(3), now);
                case 6 -> { if (person) ledger.claim(id, name, PeerLedger.Topic.DOING, "going to the nether", "minecraft:the_nether", now); }
                default -> { if (person) ledger.correct(id, "doing", PeerLedger.Correction.WRONG, now); }
            }
        }
    }

    /** What every reader of a ledger asks, the same of both. */
    private static void sameAnswers(PeerLedger live, PeerLedger rebuilt, List<UUID> peers, long now) {
        assertEquals(live.size(), rebuilt.size());
        for (UUID id : peers) {
            assertEquals(live.knows(id), rebuilt.knows(id));
            assertEquals(live.name(id), rebuilt.name(id));
            assertEquals(live.kind(id), rebuilt.kind(id));
            assertEquals(live.seen(id), rebuilt.seen(id));
            assertEquals(live.place(id), rebuilt.place(id), "place");
            assertEquals(live.episodes(id), rebuilt.episodes(id));
            assertEquals(live.given(id), rebuilt.given(id));
            assertEquals(live.received(id), rebuilt.received(id));
            for (var topic : PeerLedger.Topic.values()) assertEquals(live.best(id, topic, now), rebuilt.best(id, topic, now), "best " + topic);
        }
        assertEquals(live.told(now, 50), rebuilt.told(now, 50), "what it would tell");
    }

    @Test
    void aLedgerRebuiltFromTheWebIsTheOneItKept() {
        var peers = ids(12);
        for (long seed = 1; seed <= 6; seed++) {
            var r = new Random(seed);
            var live = new PeerLedger(SELF);
            var web = new KnowledgeWeb(SELF);
            long t = 0;
            for (int round = 0; round < 5; round++) {
                play(live, r, peers, 200, t);
                t += 200 * 20L;
                WebLedger.write(web, live.snapshot(), t);
                var read = WebLedger.read(web, SELF);
                // The ledger as it is kept across a restart (claims and a person's place never are), from either.
                var kept = PeerLedger.restore(SELF, live.snapshot());
                var rebuilt = PeerLedger.restore(SELF, read);
                assertEquals(kept.snapshot(), rebuilt.snapshot(), "seed " + seed + " round " + round);
                sameAnswers(kept, rebuilt, peers, t);
            }
        }
    }

    @Test
    void aRepeatChangesNothingAndPastItsBoundTheWebFollows() {
        var r = new Random(3);
        var live = new PeerLedger(SELF);
        var web = new KnowledgeWeb(SELF);
        var many = ids(PeerLedger.MAX_PEERS + 20);
        play(live, r, many, 2_000, 0);
        WebLedger.write(web, live.snapshot(), 50_000);
        int size = web.size();
        assertFalse(WebLedger.write(web, live.snapshot(), 50_100).any(), "the same ledger again changes nothing");
        assertEquals(size, web.size());
        play(live, r, many, 2_000, 60_000);
        WebLedger.write(web, live.snapshot(), 110_000);
        assertEquals(PeerLedger.restore(SELF, live.snapshot()).snapshot(), PeerLedger.restore(SELF, WebLedger.read(web, SELF)).snapshot());
        assertTrue(WebLedger.read(web, SELF).peers().size() <= PeerLedger.MAX_PEERS, "the ledger's own bound holds in the web");
    }

    @Test
    void nothingSaidAndNoPersonsPlaceReachesTheWebAndNoOneElseMayKnowIt() {
        var mat = UUID.fromString("00000000-0000-0000-0000-000000000300");
        var runner = UUID.fromString("00000000-0000-0000-0000-000000000301");
        var live = new PeerLedger(SELF);
        live.sighting(List.of(new PeerLedger.Sighting(mat, "Mat", PeerLedger.Kind.PERSON, new PeerLedger.Place("minecraft:overworld", 5, 64, 5))), 100);
        live.claim(mat, "Mat", PeerLedger.Topic.DOING, "my base is at 100 64 100", null, 120);
        // An AI player it only saw, never told of by its team: no place kept for it.
        live.sighting(List.of(new PeerLedger.Sighting(runner, "Echo", PeerLedger.Kind.AI_PLAYER, new PeerLedger.Place("minecraft:overworld", 40, 64, 40))), 130);
        var web = new KnowledgeWeb(SELF);
        WebLedger.write(web, live.snapshot(), 200);
        for (var rel : web.all()) {
            assertFalse(rel.value().contains("my base"), "nothing said: " + rel);
            assertFalse(rel.value().contains("|5|64|5") || rel.value().contains("|40|64|40"), "no place from a sighting: " + rel);
        }
        assertTrue(WebLedger.read(web, SELF).peers().stream().allMatch(p -> p.teamPlace() == null));
        var other = new dev.kindred.core.wire.Listener(UUID.randomUUID(), "Sol", false, java.util.Set.of(), "", "", "", true, null, null);
        assertTrue(web.query(KnowledgeWeb.Viewer.of(other), 300, x -> true).isEmpty(), "another player is told none of it");
    }
}
