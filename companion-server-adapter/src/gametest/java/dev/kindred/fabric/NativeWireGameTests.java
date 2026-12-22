package dev.kindred.fabric;

import dev.kindred.core.match.GameModes;
import dev.kindred.core.wire.Delivery;
import dev.kindred.core.wire.Fact;
import dev.kindred.core.wire.HowKnown;
import dev.kindred.core.wire.Listener;
import dev.kindred.core.wire.Message;
import dev.kindred.core.wire.Scope;
import dev.kindred.core.wire.Visibility;
import dev.kindred.core.wire.Wording;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In plain terms: the Wire on a real server with logged-in players: a faction's announcement reaches a member and
 * never an outsider stood beside them; a manhunt hunter's side message never reaches a runner; a market shortage
 * said once to each person in earshot; and three AI players sending as fast as they can for five minutes stay within
 * the channel's and each person's lines a minute.
 *
 * Technical: F-34b's fixtures. People are logged-in survival mock players; AI players are logged-in mock players the
 * staged {@link KindredWire.Memberships} names as AI players, so the roster is built from the server's own player
 * list. Words are captured at the {@link KindredWire.Speaker}; AI receivers' knowledge at the {@link
 * KindredWire.Knowledge} sink and the inbox.
 */
public final class NativeWireGameTests implements FabricGameTest {
    /** A stand: who is an AI player, who belongs where, the mode, and what was said to whom. */
    private static final class Stand implements KindredWire.Memberships {
        final Map<UUID, UUID> ai = new HashMap<>();
        final Map<UUID, KindredWire.Belongs> belongs = new HashMap<>();
        final List<ServerPlayerEntity> logged = new ArrayList<>();
        final Map<UUID, List<String>> heard = new HashMap<>();
        final List<Delivery.Told> told = new ArrayList<>();
        final AtomicLong now = new AtomicLong();
        GameModes.WorldMode mode = GameModes.WorldMode.FACTIONS;
        final KindredWire wire;

        Stand(TestContext context, Set<String> announcements) {
            wire = new KindredWire(context.getWorld().getServer(), KindredWire.defaultWire(announcements), new Wording(), this, (t, r, p) -> told.add(t),
                    (person, words) -> heard.computeIfAbsent(person.getUuid(), k -> new ArrayList<>()).add(words), now::get);
        }

        @Override public UUID aiPlayerOf(ServerPlayerEntity body) { return ai.get(body.getUuid()); }
        @Override public KindredWire.Belongs of(UUID id, ServerPlayerEntity body) { return belongs.getOrDefault(id, KindredWire.Belongs.NONE); }
        @Override public GameModes.WorldMode mode() { return mode; }

        ServerPlayerEntity person(TestContext context, String name, BlockPos pos, KindredWire.Belongs b) {
            var p = MockPlayers.survival(context, name, pos);
            logged.add(p);
            belongs.put(p.getUuid(), b);
            return p;
        }

        /** A logged-in body named as an AI player; its wire id is its own AI id. */
        UUID aiPlayer(TestContext context, String name, BlockPos pos, KindredWire.Belongs b) {
            var p = MockPlayers.survival(context, name, pos);
            logged.add(p);
            UUID id = UUID.randomUUID();
            ai.put(p.getUuid(), id);
            belongs.put(id, b);
            return id;
        }

        List<String> heardBy(ServerPlayerEntity p) { return heard.getOrDefault(p.getUuid(), List.of()); }

        void cleanup(TestContext context) {
            var manager = context.getWorld().getServer().getPlayerManager();
            for (var p : logged) manager.remove(p);
        }
    }

    private static KindredWire.Belongs faction(String f) { return new KindredWire.Belongs(Set.of(), f, "", ""); }

    private static KindredWire.Belongs side(String s) { return new KindredWire.Belongs(Set.of(), "", "", s); }

    private static Map<String, Fact> facts(Object... kv) {
        var out = new LinkedHashMap<String, Fact>();
        for (int i = 0; i < kv.length; i += 2) out.put((String) kv[i], (Fact) kv[i + 1]);
        return out;
    }

    /**
     * F-34: words through the voice. An AI player's line to a person goes through its voice: what the voice says is said,
     * its prefix kept; a voice that declines leaves the plain line; a person's own line never goes through it. The
     * voice is given the plain body alone, never the prefix, and is asked once for each person who hears it.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wireVoice")
    public void anAiPlayersLineToAPersonIsInItsOwnVoiceOrThePlainLine(TestContext context) {
        var s = new Stand(context, Set.of());
        UUID wren = s.aiPlayer(context, "Wren", new BlockPos(1, 2, 1), faction("oak"));
        var mat = s.person(context, "Mat", new BlockPos(1, 2, 2), faction("oak"));
        var kit = s.person(context, "Kit", new BlockPos(2, 2, 2), faction("oak"));
        var asked = new ArrayList<String>();
        boolean[] takes = {true};
        s.wire.voice((sender, person, message, plain, prefix, say) -> {
            asked.add(person.getName().getString() + "|" + sender + "|" + plain + "|" + prefix);
            if (!takes[0]) return false;
            say.accept(prefix + "Raid on birch's east wall at dusk, be there.");
            return true;
        });
        var raid = facts("target", Fact.of("birch's east wall", Visibility.FACTION), "when", Fact.of("dusk", Visibility.FACTION));
        context.assertTrue(s.wire.send(Message.of("faction.raid_planned", wren, Scope.faction("oak"), raid, List.of())).sent(), "Sent");
        context.assertTrue(s.heardBy(mat).equals(List.of("[faction] Wren: Raid on birch's east wall at dusk, be there.")), "Mat hears its own words: " + s.heardBy(mat));
        context.assertTrue(s.heardBy(kit).equals(List.of("[faction] Wren: Raid on birch's east wall at dusk, be there.")), "And Kit: " + s.heardBy(kit));
        context.assertTrue(asked.size() == 2 && asked.stream().allMatch(a -> a.endsWith("|" + wren + "|raid planned: target birch's east wall, when dusk.|[faction] Wren: ")),
                "Asked once a person, with the plain body and the prefix apart: " + asked);
        // Declined: the plain line.
        takes[0] = false;
        s.now.addAndGet(120_000);
        context.assertTrue(s.wire.send(Message.of("faction.raid_planned", wren, Scope.faction("oak"),
                facts("target", Fact.of("birch's gate", Visibility.FACTION), "when", Fact.of("dawn", Visibility.FACTION)), List.of())).sent(), "Sent again");
        context.assertTrue(s.heardBy(mat).getLast().equals("[faction] Wren: raid planned: target birch's gate, when dawn."), "The plain line: " + s.heardBy(mat));
        // A person's own words never go through the voice.
        int before = asked.size();
        s.now.addAndGet(120_000);
        var said = new Message("faction.chat", s.wire.idOf(mat), Scope.faction("oak"), facts("said", Fact.of("on my way", Visibility.FACTION)), List.of(),
                Message.Origin.PERSON_WORDS);
        context.assertTrue(s.wire.send(said).sent(), "Mat's words sent");
        context.assertTrue(asked.size() == before, "No voice for a person's words: " + asked);
        context.assertTrue(s.heardBy(kit).getLast().equals("[faction] Mat: chat: said on my way."), "Kit hears Mat's words plainly: " + s.heardBy(kit));
        s.cleanup(context);
        context.complete();
    }

    /** A faction's announcement: its member (a person) hears it, its AI member is told it, the outsider beside them neither. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wire")
    public void aFactionAnnouncementReachesAMemberAndNotAnOutsider(TestContext context) {
        var s = new Stand(context, Set.of());
        UUID wren = s.aiPlayer(context, "Wren", new BlockPos(1, 2, 1), faction("oak"));
        UUID ash = s.aiPlayer(context, "Ash", new BlockPos(2, 2, 1), faction("oak"));
        UUID rook = s.aiPlayer(context, "Rook", new BlockPos(3, 2, 1), faction("birch"));
        var member = s.person(context, "Mat", new BlockPos(1, 2, 2), faction("oak"));
        var outsider = s.person(context, "Guest", new BlockPos(2, 2, 2), KindredWire.Belongs.NONE);
        var d = s.wire.send(Message.of("faction.capture", wren, Scope.faction("oak"),
                facts("chunk", Fact.of("12, -4", Visibility.PUBLIC), "from", Fact.of("birch", Visibility.PUBLIC)), List.of(501L)));
        context.assertTrue(d.sent(), "Sent: " + d.refused());
        context.assertTrue(s.heardBy(member).size() == 1 && s.heardBy(member).getFirst().startsWith("[faction] Wren: capture"), "The member hears it: " + s.heardBy(member));
        context.assertTrue(s.heardBy(outsider).isEmpty(), "The outsider hears nothing: " + s.heardBy(outsider));
        context.assertTrue(s.wire.inbox(ash).size() == 1 && s.wire.inbox(ash).getFirst().howKnown() == HowKnown.TOLD, "Ash is told it");
        context.assertTrue(s.wire.inbox(rook).isEmpty() && s.wire.inbox(wren).isEmpty(), "Neither the other faction nor the sender");
        context.assertTrue(s.told.stream().noneMatch(t -> t.receiver().equals(rook)), "Rook's knowledge untouched");
        context.assertTrue(s.wire.inbox(ash).getFirst().message().eventIds().equals(List.of(501L)), "Its event ids carried");
        s.cleanup(context);
        context.complete();
    }

    /** A hunter's side message, a runner beside the hunters: no runner hears or is told it, its facts never public. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wire")
    public void aHuntersSideMessageNeverReachesARunner(TestContext context) {
        var s = new Stand(context, Set.of());
        s.mode = GameModes.WorldMode.MANHUNT;
        String hunters = Listener.side("m1", "hunters"), runners = Listener.side("m1", "runners");
        UUID hawk = s.aiPlayer(context, "Hawk", new BlockPos(1, 2, 1), side(hunters));
        var mat = s.person(context, "Mat", new BlockPos(2, 2, 1), side(hunters));
        UUID fox = s.aiPlayer(context, "Fox", new BlockPos(1, 2, 2), side(runners));
        var ren = s.person(context, "Ren", new BlockPos(2, 2, 2), side(runners));
        for (int i = 0; i < 20; i++) {
            s.now.addAndGet(31_000);
            var pos = facts("runner_at", Fact.of((100 + i) + ", 70, -40", Visibility.SIDE));
            var d = s.wire.send(Message.of("side.sighting", hawk, Scope.side("m1", "hunters"), pos, List.of()));
            context.assertTrue(d.sent(), "Sent " + i + ": " + d.refused());
            var pub = s.wire.send(Message.of("side.sighting", hawk, s.wire.wire().earshotOf(new Listener.Place(
                    context.getWorld().getRegistryKey().getValue().toString(), 0, 0, 0)), pos, List.of()));
            context.assertTrue(pub.refused().orElse(null) == Delivery.Refusal.NARROWER_FACT, "Never public: " + pub.refused());
            var priv = s.wire.send(Message.of("private.sighting", hawk, Scope.toPlayer(ren.getUuid()), pos, List.of()));
            context.assertTrue(priv.receivers().isEmpty(), "Never privately to a runner");
        }
        context.assertTrue(s.heardBy(ren).isEmpty(), "Ren hears nothing: " + s.heardBy(ren));
        context.assertTrue(s.wire.inbox(fox).isEmpty(), "Fox is told nothing");
        context.assertTrue(s.heardBy(mat).size() >= 4, "Mat, a hunter, hears it: " + s.heardBy(mat).size());
        var asRunner = s.wire.send(Message.of("side.need", fox, Scope.side("m1", "hunters"), Map.of(), List.of()));
        context.assertTrue(asRunner.refused().orElse(null) == Delivery.Refusal.NOT_MEMBER, "A runner cannot post on the hunters' side");
        s.cleanup(context);
        context.complete();
    }

    /**
     * F-34c: in a manhunt, a hunter's own update reaches the other AI hunter and never a runner, and a runner's the other
     * runner and never a hunter, every five seconds for a minute; no person on either side hears a word of it; and none
     * of it is in an inbox. Before, every AI player out of a match had every other's, and none in one.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wire")
    public void aManhuntSidesUpdatesStayOnItsSide(TestContext context) {
        var s = new Stand(context, Set.of());
        s.mode = GameModes.WorldMode.MANHUNT;
        String hunters = Listener.side("m1", "hunters"), runners = Listener.side("m1", "runners");
        UUID hawk = s.aiPlayer(context, "Hawk", new BlockPos(1, 2, 1), side(hunters));
        UUID kite = s.aiPlayer(context, "Kite", new BlockPos(2, 2, 1), side(hunters));
        var mat = s.person(context, "Mat", new BlockPos(3, 2, 1), side(hunters));
        UUID fox = s.aiPlayer(context, "Fox", new BlockPos(1, 2, 3), side(runners));
        UUID vix = s.aiPlayer(context, "Vix", new BlockPos(2, 2, 3), side(runners));
        var ren = s.person(context, "Ren", new BlockPos(3, 2, 3), side(runners));
        var got = new HashMap<UUID, List<UUID>>();
        s.wire.onState((to, u) -> got.computeIfAbsent(to, k -> new ArrayList<>()).add(u.from()));
        var place = new dev.kindred.core.social.PeerLedger.Place(context.getWorld().getRegistryKey().getValue().toString(), 100, 70, -40);
        for (int i = 0; i < 12; i++) {
            s.now.addAndGet(5_000);
            var h = s.wire.sendState(new dev.kindred.core.social.PeerUpdate(hawk, "Hawk", "hunting", List.of(), List.of(), place));
            var r = s.wire.sendState(new dev.kindred.core.social.PeerUpdate(fox, "Fox", "running to the portal", List.of("8 obsidian"), List.of(), place));
            context.assertTrue(h != null && h.sent() && r != null && r.sent(), "Both sent " + i + ": " + (h == null ? null : h.refused()) + " " + (r == null ? null : r.refused()));
        }
        context.assertTrue(got.getOrDefault(kite, List.of()).size() == 12 && got.get(kite).stream().allMatch(hawk::equals), "Kite has Hawk's twelve: " + got.get(kite));
        context.assertTrue(got.getOrDefault(vix, List.of()).size() == 12 && got.get(vix).stream().allMatch(fox::equals), "Vix has Fox's twelve: " + got.get(vix));
        context.assertTrue(!got.containsKey(fox) && !got.containsKey(hawk), "No runner has a hunter's, no hunter a runner's: " + got);
        context.assertTrue(s.heardBy(mat).isEmpty() && s.heardBy(ren).isEmpty(), "No word to a person: " + s.heardBy(mat) + " " + s.heardBy(ren));
        context.assertTrue(s.wire.inbox(kite).isEmpty() && s.wire.inbox(vix).isEmpty() && s.told.isEmpty(), "Never an inbox, never knowledge");
        context.assertTrue(s.wire.stateTold() == 24, "24 told: " + s.wire.stateTold());
        s.cleanup(context);
        context.complete();
    }

    /** A shortage announced near two people by two AI players: each person hears it once; one 40 blocks off not at all. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wire")
    public void aPublicShortageIsSaidOncePerPersonInEarshot(TestContext context) {
        var s = new Stand(context, Set.of());
        UUID wren = s.aiPlayer(context, "Wren", new BlockPos(1, 2, 1), faction("oak"));
        UUID rook = s.aiPlayer(context, "Rook", new BlockPos(3, 2, 1), faction("birch"));
        var a = s.person(context, "Mat", new BlockPos(1, 2, 3), KindredWire.Belongs.NONE);
        var b = s.person(context, "Ren", new BlockPos(4, 2, 3), faction("birch"));
        var far = s.person(context, "Far", new BlockPos(1, 2, 45), KindredWire.Belongs.NONE);
        var shortage = facts("item", Fact.of("iron ingot", Visibility.PUBLIC), "price", Fact.of("14", Visibility.PUBLIC));
        for (UUID from : List.of(wren, rook)) {
            var at = context.getAbsolutePos(new BlockPos(from == wren ? 1 : 3, 2, 1));
            var place = new Listener.Place(context.getWorld().getRegistryKey().getValue().toString(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            var d = s.wire.send(Message.of("market.shortage", from, s.wire.wire().earshotOf(place), shortage, List.of()));
            context.assertTrue(d.sent(), "Sent: " + d.refused());
            s.now.addAndGet(1_000);
        }
        context.assertTrue(s.heardBy(a).size() == 1 && s.heardBy(b).size() == 1, "Once each: " + s.heardBy(a) + " " + s.heardBy(b));
        context.assertTrue(s.heardBy(far).isEmpty(), "Not 40 blocks off: " + s.heardBy(far));
        s.cleanup(context);
        context.complete();
    }

    /** Three AI players sending on their faction a second each for five minutes: ten a minute go out, a person hears four. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wire")
    public void theBudgetHoldsUnderThreePlayersForFiveMinutes(TestContext context) {
        var s = new Stand(context, Set.of());
        var senders = List.of(s.aiPlayer(context, "A", new BlockPos(1, 2, 1), faction("oak")),
                s.aiPlayer(context, "B", new BlockPos(2, 2, 1), faction("oak")),
                s.aiPlayer(context, "C", new BlockPos(3, 2, 1), faction("oak")));
        var mat = s.person(context, "Mat", new BlockPos(2, 2, 3), faction("oak"));
        int[] sent = new int[5];
        int n = 0;
        while (s.now.get() < 300_000) {
            for (UUID from : senders) {
                var d = s.wire.send(Message.of("faction.need", from, Scope.faction("oak"), facts("n", Fact.of("" + (n++), Visibility.FACTION)), List.of()));
                if (d.sent()) sent[(int) (s.now.get() / 60_000)]++;
            }
            s.now.addAndGet(1_000);
        }
        for (int m = 0; m < 5; m++) context.assertTrue(sent[m] == 10, "Ten in minute " + m + ": " + sent[m]);
        context.assertTrue(s.heardBy(mat).size() == 20, "Four a minute to the person: " + s.heardBy(mat).size());
        KindredMod.LOGGER.info("Wire under three players for five minutes: {} sent, {} heard by the person", java.util.Arrays.stream(sent).sum(), s.heardBy(mat).size());
        s.cleanup(context);
        context.complete();
    }

    /** The runtime's memberships: AI players out of a match share the team; a manhunt splits by side; a speedrunner is a side of its own. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wire")
    public void theRuntimesMembershipsFollowTheMatch(TestContext context) {
        UUID hunter = UUID.randomUUID(), runner = UUID.randomUUID(), racer = UUID.randomUUID();
        var hunt = new dev.kindred.core.match.MatchRegistry.Match(UUID.randomUUID(), dev.kindred.core.match.MatchRegistry.Mode.MANHUNT,
                List.of(hunter, runner), Set.of(runner), Set.of(hunter, runner), Set.of(), dev.kindred.core.match.MatchRegistry.State.RUNNING,
                0, 0, null, Set.of(), "");
        var race = new dev.kindred.core.match.MatchRegistry.Match(UUID.randomUUID(), dev.kindred.core.match.MatchRegistry.Mode.SPEEDRUN,
                List.of(racer), Set.of(racer), Set.of(racer), Set.of(), dev.kindred.core.match.MatchRegistry.State.RUNNING, 0, 0, null, Set.of(), "");
        var free = KindredWire.belongs(true, java.util.Optional.empty(), UUID.randomUUID(), "oak");
        context.assertTrue(free.teams().equals(Set.of(KindredWire.TEAM + ":oak")) && free.faction().equals("oak") && free.side().isEmpty(), "Out of a match, its faction's team: " + free);
        var unaligned = KindredWire.belongs(true, java.util.Optional.empty(), UUID.randomUUID(), "");
        context.assertTrue(unaligned.teams().equals(Set.of(KindredWire.TEAM)), "Out of a match and of any faction: " + unaligned);
        context.assertTrue(KindredWire.belongs(false, java.util.Optional.empty(), UUID.randomUUID(), null).teams().isEmpty(), "A person is on no AI team");
        var h = KindredWire.belongs(true, java.util.Optional.of(hunt), hunter, "");
        var r = KindredWire.belongs(true, java.util.Optional.of(hunt), runner, "");
        context.assertTrue(h.side().equals(hunt.id() + ":hunters") && r.side().equals(hunt.id() + ":runners") && h.teams().isEmpty(), "Sides: " + h + " " + r);
        context.assertTrue(KindredWire.belongs(true, java.util.Optional.of(race), racer, "").side().equals(race.id() + ":" + racer), "A racer its own side");
        context.complete();
    }

    /**
     * F-32: a runner's position sent on every channel there is; each AI player's web filled from the server's Wire. The
     * hunter's query never returns it, from its own web or a runner's; the runner's teammate's does.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wire")
    public void aHuntersQueryNeverReturnsARunnersPositionWhileATeammatesDoes(TestContext context) {
        var s = new Stand(context, Set.of());
        s.mode = GameModes.WorldMode.MANHUNT;
        var webs = new KnowledgeWebs(() -> context.getWorld().getTime());
        var wire = new KindredWire(context.getWorld().getServer(), KindredWire.defaultWire(Set.of()), new Wording(), s, webs, (p, w) -> { }, s.now::get);
        String hunters = Listener.side("m1", "hunters"), runners = Listener.side("m1", "runners");
        UUID fox = s.aiPlayer(context, "Fox", new BlockPos(1, 2, 1), side(runners));
        UUID wolf = s.aiPlayer(context, "Wolf", new BlockPos(2, 2, 1), side(runners));
        UUID hawk = s.aiPlayer(context, "Hawk", new BlockPos(3, 2, 1), side(hunters));
        var mat = s.person(context, "Mat", new BlockPos(1, 2, 2), side(hunters));
        var at = context.getAbsolutePos(new BlockPos(1, 2, 1));
        var here = new Listener.Place(context.getWorld().getRegistryKey().getValue().toString(), at.getX(), at.getY(), at.getZ());
        UUID hawkBody = s.ai.entrySet().stream().filter(e -> e.getValue().equals(hawk)).findFirst().orElseThrow().getKey();
        var scopes = List.of(Scope.side("m1", "runners"), Scope.side("m1", "hunters"), Scope.match("m1"), Scope.toPlayer(hawk),
                Scope.toPlayer(hawkBody), Scope.toPlayer(mat.getUuid()), Scope.toPlayer(wolf), wire.wire().earshotOf(here), Scope.server(), Scope.operators());
        for (var scope : scopes) {
            s.now.addAndGet(31_000);
            wire.send(Message.of("side.where", fox, scope, facts("runner_at", Fact.of("120, 70, -40", Visibility.SIDE)), List.of(77L)));
        }
        var hawkListener = wire.roster().stream().filter(l -> l.id().equals(hawk)).findFirst().orElseThrow();
        var wolfListener = wire.roster().stream().filter(l -> l.id().equals(wolf)).findFirst().orElseThrow();
        var matListener = wire.roster().stream().filter(l -> l.id().equals(mat.getUuid())).findFirst().orElseThrow();
        String foxAt = dev.kindred.core.knowledge.WebFeed.entityOf(fox, false) + "/runner";
        long now = context.getWorld().getTime();
        for (UUID owner : List.of(fox, wolf, hawk)) {
            var web = webs.of(owner);
            for (var asker : List.of(hawkListener, matListener)) {
                context.assertTrue(web.about(dev.kindred.core.knowledge.KnowledgeWeb.Viewer.of(asker), foxAt,
                        dev.kindred.core.knowledge.KnowledgeWeb.Verb.SAW_AT, now).isEmpty(), "A hunter never gets it, from " + owner + "'s web");
            }
        }
        var known = webs.of(wolf).about(dev.kindred.core.knowledge.KnowledgeWeb.Viewer.of(wolfListener), foxAt,
                dev.kindred.core.knowledge.KnowledgeWeb.Verb.SAW_AT, now);
        context.assertTrue(known.size() == 1 && known.getFirst().provenance().events().equals(List.of(77L)), "The teammate has it: " + known);
        context.assertTrue(webs.existing(hawk).map(w -> w.size() == 0).orElse(true), "The hunter was told nothing");
        // F-32b1: the hunter's own ledger written through into its record, as PeerRadio feeds it: both runners seen close by
        // (no team update reaches a hunter from a runner: the Wire sends a side's updates to that side). No runner's place
        // reaches the record, nor anything any other may know, and the web the voice reads is still empty.
        var dim = context.getWorld().getRegistryKey().getValue().toString();
        var ledger = new dev.kindred.core.social.PeerLedger(hawk);
        ledger.sighting(List.of(
                new dev.kindred.core.social.PeerLedger.Sighting(fox, "Fox", dev.kindred.core.social.PeerLedger.Kind.AI_PLAYER,
                        new dev.kindred.core.social.PeerLedger.Place(dim, at.getX(), at.getY(), at.getZ())),
                new dev.kindred.core.social.PeerLedger.Sighting(wolf, "Wolf", dev.kindred.core.social.PeerLedger.Kind.AI_PLAYER,
                        new dev.kindred.core.social.PeerLedger.Place(dim, at.getX() + 1, at.getY(), at.getZ()))), now);
        webs.writeLedger(hawk, "Hawk", ledger.snapshot());
        var record = webs.existingRecord(hawk).orElseThrow();
        context.assertTrue(record.size() == 2, "Both runners known to the hunter, as met: " + record.all());
        for (var r : record.all()) {
            context.assertTrue(!r.value().contains("120|70|-40") && !r.value().contains("|" + at.getX() + "|" + at.getY() + "|" + at.getZ())
                    && !r.value().contains("|" + (at.getX() + 1) + "|" + at.getY() + "|" + at.getZ()), "No runner's place in the hunter's record: " + r);
        }
        context.assertTrue(dev.kindred.core.knowledge.WebLedger.read(record, hawk).peers().stream().allMatch(p -> p.teamPlace() == null), "No place read back");
        for (var asker : List.of(hawkListener, matListener, wolfListener)) {
            context.assertTrue(record.query(dev.kindred.core.knowledge.KnowledgeWeb.Viewer.of(asker), now, x -> true).isEmpty() || asker.id().equals(hawk),
                    "None of the hunter's record for " + asker.name());
        }
        context.assertTrue(webs.existing(hawk).map(w -> w.size() == 0).orElse(true), "The web the voice reads still empty");
        s.cleanup(context);
        context.complete();
    }

    /** The Factions mode's four announcements reach everyone on the server from the server alone; nothing else does. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wire")
    public void factionAnnouncementsReachTheWholeServerFromTheServerAlone(TestContext context) {
        var s = new Stand(context, KindredWire.FACTION_ANNOUNCEMENTS);
        UUID wren = s.aiPlayer(context, "Wren", new BlockPos(1, 2, 1), faction("oak"));
        var far = s.person(context, "Far", new BlockPos(1, 2, 60), KindredWire.Belongs.NONE);
        for (String kind : KindredWire.FACTION_ANNOUNCEMENTS) {
            s.now.addAndGet(1_000);
            var d = s.wire.send(Message.of(kind, null, Scope.server(), facts("faction", Fact.of("oak", Visibility.PUBLIC)), List.of(1L)));
            context.assertTrue(d.sent() && d.receivers().contains(far.getUuid()) && d.receivers().contains(wren), kind + " to everyone: " + d.refused());
        }
        var fromAPlayer = s.wire.send(Message.of("faction.capture", wren, Scope.server(), Map.of(), List.of()));
        context.assertTrue(fromAPlayer.refused().orElse(null) == Delivery.Refusal.NOT_ANNOUNCEMENT, "Only the server announces");
        var other = s.wire.send(Message.of("faction.gossip", null, Scope.server(), Map.of(), List.of()));
        context.assertTrue(other.refused().orElse(null) == Delivery.Refusal.NOT_ANNOUNCEMENT, "Only the four kinds");
        context.assertTrue(s.heardBy(far).size() == 4, "Said once each: " + s.heardBy(far));
        s.cleanup(context);
        context.complete();
    }
}
