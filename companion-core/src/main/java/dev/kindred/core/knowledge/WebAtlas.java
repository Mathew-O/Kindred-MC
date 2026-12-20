package dev.kindred.core.knowledge;

import dev.kindred.core.atlas.Atlas;
import dev.kindred.core.wire.HowKnown;
import dev.kindred.core.wire.Visibility;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * The atlas (F-30) kept in a player's web, one relation for each thing it holds (F-32b1): a chunk it stood in or saw into
 * ({@code explored}), a resource it saw there ({@code found}), a cell where it was hurt ({@code fears}), a place to
 * shelter ({@code shelters_at}); each the player's own, as the game recorded it, held for good until the atlas drops it.
 * {@link #write} brings the web to what the atlas holds now, each changed fact replaced in place and a repeat changing
 * nothing, so the web is bounded as the atlas is; {@link #read} gives back what was written, so an atlas restored from it
 * answers as the one it was written from.
 */
public final class WebAtlas {
    private WebAtlas() { }

    /** What a write changed: relations added, replaced in place, ended (and dropped). */
    public record Changes(int added, int replaced, int ended) {
        public boolean any() { return added + replaced + ended > 0; }
    }

    private static final String CHUNK = "chunk:", CELL = "cell:", SHELTER = "shelter:", RESOURCE = "resource:";

    /** The web brought to {@code snapshot}, the atlas of {@code owner}, at {@code tick}. */
    public static Changes write(KnowledgeWeb web, UUID owner, Atlas.Snapshot snapshot, long tick) {
        Objects.requireNonNull(web);
        String self = WebFeed.entityOf(owner, false);
        var want = new LinkedHashMap<Fact, String>();
        if (snapshot != null) {
            if (snapshot.chunks() != null) for (var c : snapshot.chunks()) {
                if (c == null || c.dimension() == null) continue;
                String chunk = CHUNK + c.dimension() + " " + c.x() + " " + c.z();
                want.put(new Fact(self, KnowledgeWeb.Verb.EXPLORED, chunk), Fields.join(c.last(), c.visited(), c.biome()));
                if (c.sightings() != null) for (var s : c.sightings()) {
                    if (s == null || s.resource() == null || s.at() == null) continue;
                    want.put(new Fact(RESOURCE + s.resource().name().toLowerCase(Locale.ROOT), KnowledgeWeb.Verb.FOUND, chunk),
                            Fields.join(s.at().dimension(), s.at().x(), s.at().y(), s.at().z(), s.count(), s.last(), s.by()));
                }
            }
            if (snapshot.danger() != null) for (var d : snapshot.danger()) {
                if (d == null || d.dimension() == null || d.harms() == null || d.harms().isEmpty()) continue;
                var harms = new ArrayList<Object>();
                for (var h : d.harms()) if (h != null) { harms.add(h.time()); harms.add(h.night()); harms.add(h.weight()); }
                want.put(new Fact(self, KnowledgeWeb.Verb.FEARS, CELL + d.dimension() + " " + d.x() + " " + d.y() + " " + d.z()), Fields.join(harms.toArray()));
            }
            if (snapshot.shelters() != null) {
                int i = 0;
                for (var s : snapshot.shelters()) {
                    if (s == null || s.at() == null) continue;
                    // Kept in order: the atlas drops its oldest shelter first.
                    want.put(new Fact(self, KnowledgeWeb.Verb.SHELTERS_AT, SHELTER + s.at().dimension() + " " + s.at().x() + " " + s.at().y() + " " + s.at().z()),
                            Fields.join(i++, s.at().dimension(), s.at().x(), s.at().y(), s.at().z(), s.kind()));
                }
            }
        }
        return reconcile(web, self, want, tick, WebAtlas::ours, f -> f.verb() == KnowledgeWeb.Verb.EXPLORED);
    }

    /** What was written into {@code web} for {@code owner}, as the atlas would keep it. */
    public static Atlas.Snapshot read(KnowledgeWeb web, UUID owner) {
        String self = WebFeed.entityOf(owner, false);
        var chunks = new LinkedHashMap<String, Row>();
        var found = new HashMap<String, Map<Atlas.Resource, Atlas.Sighting>>();
        var danger = new ArrayList<Atlas.CellRow>();
        var shelters = new ArrayList<Indexed>();
        for (var r : held(web, self)) {
            if (!ours(r, self)) continue;
            var f = Fields.split(r.value());
            switch (r.verb()) {
                case EXPLORED -> chunks.put(r.object(), new Row(r.object(), Fields.longOf(f.get(0)), Boolean.parseBoolean(f.get(1)), f.get(2)));
                case FOUND -> {
                    var resource = Atlas.Resource.valueOf(r.subject().substring(RESOURCE.length()).toUpperCase(Locale.ROOT));
                    var at = new Atlas.Place(f.get(0), Fields.intOf(f.get(1)), Fields.intOf(f.get(2)), Fields.intOf(f.get(3)));
                    found.computeIfAbsent(r.object(), k -> new EnumMap<>(Atlas.Resource.class))
                            .put(resource, new Atlas.Sighting(resource, at, Fields.intOf(f.get(4)), Fields.longOf(f.get(5)), f.get(6)));
                }
                case FEARS -> {
                    String[] c = r.object().substring(CELL.length()).split(" ");
                    var harms = new ArrayList<Atlas.Harm>();
                    for (int i = 0; i + 2 < f.size(); i += 3) harms.add(new Atlas.Harm(Fields.longOf(f.get(i)), Boolean.parseBoolean(f.get(i + 1)), Fields.intOf(f.get(i + 2))));
                    danger.add(new Atlas.CellRow(c[0], Integer.parseInt(c[1]), Integer.parseInt(c[2]), Integer.parseInt(c[3]), List.copyOf(harms)));
                }
                case SHELTERS_AT -> shelters.add(new Indexed(Fields.intOf(f.get(0)),
                        new Atlas.Shelter(new Atlas.Place(f.get(1), Fields.intOf(f.get(2)), Fields.intOf(f.get(3)), Fields.intOf(f.get(4))), f.get(5))));
                default -> { }
            }
        }
        var rows = new ArrayList<Atlas.ChunkRow>(chunks.size());
        for (var row : chunks.values()) {
            String[] c = row.chunk().substring(CHUNK.length()).split(" ");
            var sightings = found.getOrDefault(row.chunk(), Map.of());
            rows.add(new Atlas.ChunkRow(c[0], Integer.parseInt(c[1]), Integer.parseInt(c[2]), row.last(), row.visited(), row.biome(), List.copyOf(sightings.values())));
        }
        shelters.sort(java.util.Comparator.comparingInt(Indexed::index));
        return new Atlas.Snapshot(List.copyOf(rows), List.copyOf(danger), shelters.stream().map(Indexed::shelter).toList());
    }

    private record Row(String chunk, long last, boolean visited, String biome) { }

    private record Indexed(int index, Atlas.Shelter shelter) { }

    /** One record's key: what it is about, how and to what. */
    record Fact(String subject, KnowledgeWeb.Verb verb, String object) { }

    private static boolean ours(KnowledgeWeb.Relation r, String self) {
        return switch (r.verb()) {
            case EXPLORED -> r.subject().equals(self) && r.object().startsWith(CHUNK);
            case FOUND -> r.subject().startsWith(RESOURCE) && r.object().startsWith(CHUNK);
            case FEARS -> r.subject().equals(self) && r.object().startsWith(CELL);
            case SHELTERS_AT -> r.subject().equals(self) && r.object().startsWith(SHELTER);
            default -> false;
        };
    }

    /** The open relations held for good that the player kept as its own record, in the web's order. */
    static List<KnowledgeWeb.Relation> held(KnowledgeWeb web, String self) {
        var out = new ArrayList<KnowledgeWeb.Relation>();
        for (var r : web.all()) {
            if (r.closedBy() == null && r.until() == Long.MAX_VALUE && r.visibility() == Visibility.SELF && r.group().equals(self)
                    && r.provenance().how() == HowKnown.RECORDED) out.add(r);
        }
        return out;
    }

    /**
     * The web's records of one kind ({@code ours}) brought to {@code want}: each wanted fact replaced in place or added,
     * in {@code want}'s order for new ones; each held one no longer wanted ended and dropped. The {@code row} facts (a
     * chunk, a peer) keep {@code want}'s order, which the atlas and the ledger evict by on a tie: from the first one out of
     * order (one dropped and met again between two writes), those rows are ended and added again in order.
     */
    static Changes reconcile(KnowledgeWeb web, String self, Map<Fact, String> want, long tick,
                             java.util.function.BiPredicate<KnowledgeWeb.Relation, String> ours, java.util.function.Predicate<Fact> row) {
        int added = 0, replaced = 0, ended = 0;
        var have = new LinkedHashMap<Fact, Long>();
        for (var r : held(web, self)) if (ours.test(r, self)) have.put(new Fact(r.subject(), r.verb(), r.object()), r.id());
        for (var it = have.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (!want.containsKey(e.getKey())) {
                if (web.endNow(e.getValue(), tick)) ended++;
                it.remove();
            }
        }
        // The rows both hold, in the web's order and in the wanted order: from the first difference, rewritten.
        var held = have.keySet().stream().filter(row).toList();
        var wanted = want.keySet().stream().filter(f -> row.test(f) && have.containsKey(f)).toList();
        int first = 0;
        while (first < held.size() && held.get(first).equals(wanted.get(first))) first++;
        for (int i = first; i < wanted.size(); i++) {
            if (web.endNow(have.remove(wanted.get(i)), tick)) ended++;
        }
        for (var e : want.entrySet()) {
            var f = e.getKey();
            boolean had = have.containsKey(f);
            var changed = web.upsert(f.subject(), f.verb(), f.object(), e.getValue(), HowKnown.RECORDED, tick, Visibility.SELF, self);
            if (changed.isPresent()) { if (had) replaced++; else added++; }
        }
        if (ended > 0) web.prune(tick);
        return new Changes(added, replaced, ended);
    }
}
