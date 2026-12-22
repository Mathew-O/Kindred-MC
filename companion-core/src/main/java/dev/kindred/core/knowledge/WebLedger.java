package dev.kindred.core.knowledge;

import dev.kindred.core.social.PeerLedger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;

/**
 * The peer ledger (E-50) kept in a player's web, one relation for each thing it holds (F-32b1), as {@link WebAtlas} keeps
 * the atlas: each peer ({@code knows}: its name, kind, when met, seen and last touched, the world it was last in, and a
 * teammate's place only as its team's updates carried it), each note the ledger keeps (what the game or the team told it;
 * never what was said, as the ledger keeps none of that across a restart), each episode, and what it gave each peer and
 * received. The player's own record: {@code SELF}, never told on. {@link #read} gives back what {@link #write} wrote, so a
 * ledger restored from it is the one it was written from.
 */
public final class WebLedger {
    private WebLedger() { }

    private static final String PEER = "peer:", NOTE = "note:", EPISODE = "episode:", GIVEN = "given:", RECEIVED = "received:";

    /** The web brought to {@code snapshot}, the ledger of its own player, at {@code tick}. */
    public static WebAtlas.Changes write(KnowledgeWeb web, PeerLedger.Snapshot snapshot, long tick) {
        Objects.requireNonNull(web);
        Objects.requireNonNull(snapshot);
        String self = WebFeed.entityOf(snapshot.self(), false);
        var want = new LinkedHashMap<WebAtlas.Fact, String>();
        if (snapshot.peers() != null) for (var p : snapshot.peers()) {
            if (p == null || p.id() == null || p.kind() == null || p.id().equals(snapshot.self())) continue;
            String peer = PEER + p.id();
            var place = p.kind() == PeerLedger.Kind.AI_PLAYER ? p.teamPlace() : null; // A person's place is never kept.
            want.put(new WebAtlas.Fact(self, KnowledgeWeb.Verb.KNOWS, peer), Fields.join(p.name(), p.kind(), p.firstMet(), p.lastSeen(), p.touched(), p.lastWorld(),
                    place == null ? null : place.dimension(), place == null ? null : place.x(), place == null ? null : place.y(), place == null ? null : place.z()));
            if (p.notes() != null) for (var n : p.notes()) {
                if (n == null || n.topic() == null || n.source() == null || n.text() == null || n.source() == PeerLedger.Source.SAID) continue;
                want.put(new WebAtlas.Fact(peer, KnowledgeWeb.Verb.KNOWS, NOTE + n.topic() + " " + n.source()), Fields.join(n.text(), n.by(), n.at(), n.until(),
                        n.dimension(), n.correction(), n.correctedBy(), n.correctedAt(), n.confirmedAt()));
            }
            if (p.episodes() != null) {
                int i = 0;
                for (var e : p.episodes()) if (e != null && e.text() != null) want.put(new WebAtlas.Fact(peer, KnowledgeWeb.Verb.KNOWS, EPISODE + i++), Fields.join(e.text(), e.at()));
            }
            if (p.given() != null) for (var g : new TreeMap<>(p.given()).entrySet()) {
                if (g.getKey() != null && g.getValue() != null) want.put(new WebAtlas.Fact(peer, KnowledgeWeb.Verb.KNOWS, GIVEN + g.getKey()), String.valueOf(g.getValue()));
            }
            if (p.received() != null) for (var r : new TreeMap<>(p.received()).entrySet()) {
                if (r.getKey() != null && r.getValue() != null) want.put(new WebAtlas.Fact(peer, KnowledgeWeb.Verb.KNOWS, RECEIVED + r.getKey()), String.valueOf(r.getValue()));
            }
        }
        return WebAtlas.reconcile(web, self, want, tick, WebLedger::ours, f -> f.subject().equals(self));
    }

    /** What was written into {@code web} for the player {@code self}, as the ledger would keep it. */
    public static PeerLedger.Snapshot read(KnowledgeWeb web, UUID self) {
        String me = WebFeed.entityOf(self, false);
        var rows = new LinkedHashMap<String, List<String>>();
        var notes = new HashMap<String, List<PeerLedger.Note>>();
        var episodes = new HashMap<String, TreeMap<Integer, PeerLedger.Episode>>();
        var given = new HashMap<String, Map<String, Integer>>();
        var received = new HashMap<String, Map<String, Integer>>();
        for (var r : WebAtlas.held(web, me)) {
            if (!ours(r, me)) continue;
            String o = r.object();
            if (r.subject().equals(me)) { rows.put(o, Fields.split(r.value())); continue; }
            String peer = r.subject();
            if (o.startsWith(NOTE)) {
                String[] ts = o.substring(NOTE.length()).split(" ");
                var f = Fields.split(r.value());
                notes.computeIfAbsent(peer, k -> new ArrayList<>()).add(new PeerLedger.Note(PeerLedger.Topic.valueOf(ts[0]), PeerLedger.Source.valueOf(ts[1]),
                        f.get(0), uuid(f.get(1)), Fields.longOf(f.get(2)), Fields.longOf(f.get(3)), f.get(4),
                        f.get(5) == null ? null : PeerLedger.Correction.valueOf(f.get(5)), uuid(f.get(6)), Fields.longOf(f.get(7)), Fields.longOf(f.get(8))));
            } else if (o.startsWith(EPISODE)) {
                var f = Fields.split(r.value());
                episodes.computeIfAbsent(peer, k -> new TreeMap<>()).put(Integer.parseInt(o.substring(EPISODE.length())), new PeerLedger.Episode(f.get(0), Fields.longOf(f.get(1))));
            } else if (o.startsWith(GIVEN)) {
                given.computeIfAbsent(peer, k -> new TreeMap<>()).put(o.substring(GIVEN.length()), Integer.parseInt(r.value()));
            } else if (o.startsWith(RECEIVED)) {
                received.computeIfAbsent(peer, k -> new TreeMap<>()).put(o.substring(RECEIVED.length()), Integer.parseInt(r.value()));
            }
        }
        var peers = new ArrayList<PeerLedger.PeerRow>();
        for (var e : rows.entrySet()) {
            String peer = e.getKey();
            var f = e.getValue();
            var place = f.get(6) == null ? null : new PeerLedger.Place(f.get(6), Fields.intOf(f.get(7)), Fields.intOf(f.get(8)), Fields.intOf(f.get(9)));
            peers.add(new PeerLedger.PeerRow(UUID.fromString(peer.substring(PEER.length())), f.get(0), PeerLedger.Kind.valueOf(f.get(1)),
                    Fields.longOf(f.get(2)), Fields.longOf(f.get(3)), Fields.longOf(f.get(4)), f.get(5), place,
                    List.copyOf(notes.getOrDefault(peer, List.of())), List.copyOf(episodes.getOrDefault(peer, new TreeMap<>()).values()),
                    Map.copyOf(given.getOrDefault(peer, Map.of())), Map.copyOf(received.getOrDefault(peer, Map.of()))));
        }
        return new PeerLedger.Snapshot(self, List.copyOf(peers));
    }

    private static UUID uuid(String s) { return s == null ? null : UUID.fromString(s); }

    private static boolean ours(KnowledgeWeb.Relation r, String self) {
        if (r.verb() != KnowledgeWeb.Verb.KNOWS) return false;
        if (r.subject().equals(self)) return r.object().startsWith(PEER);
        return r.subject().startsWith(PEER) && (r.object().startsWith(NOTE) || r.object().startsWith(EPISODE)
                || r.object().startsWith(GIVEN) || r.object().startsWith(RECEIVED));
    }
}
