package dev.kindred.core.experience;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * In plain terms: checks what a recording may not hold: names, account numbers, chat, made-up certainty or a lost moment
 * that nobody owns to; and that a reader spots each of them.
 */
class ExperienceContractTest {
    @TempDir Path folder;
    private List<String> golden;
    private final Pseudonyms.Actor actor = new Pseudonyms().actor(UUID.randomUUID(), "Sol");

    @BeforeEach
    void read() throws IOException {
        try (var in = getClass().getResourceAsStream("/experience/golden-00000.jsonl")) {
            golden = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
    }

    /** No field of an event takes a name with capitals, a UUID in any dress, a shortened one, or a sentence. */
    @Test
    void nothingShapedLikeANameAnIdOrAChatLineCanBePutInAnEvent() {
        String id = UUID.randomUUID().toString();
        for (String bad : List.of("Steve", "Steve_99", id, id.toUpperCase(), id.replace("-", ""), id.replace("-", "_"), "player/" + id.replace("-", ""),
                "1a2b3c4d", "come over here", "lost sight of steve!", "", "a".repeat(65), "minecraft:", "caf\u00e9", "sol@example.com")) {
            var event = ExperienceEvent.builder(actor, ExperienceEvent.Kind.DECISION, 1);
            List<Consumer<String>> ways = List.of(event::dimension, event::intention, event::executed, event::failure, event::truncation,
                    text -> event.goal(text, ExperienceEvent.GoalOrigin.ASSIGNED), text -> event.skills(List.of(text)),
                    text -> new ExperienceEvent.Candidate(text, null, null), text -> new ExperienceEvent.Candidate("wait", text, null),
                    text -> Facts.builder().token("who", text), text -> Facts.builder().put(text, 1), text -> Facts.builder().tokens("who", List.of(text)));
            for (int i = 0; i < ways.size(); i++) {
                int way = i;
                var refused = assertThrows(IllegalArgumentException.class, () -> ways.get(way).accept(bad), "way " + way + " took " + bad);
                if (bad.length() > 1) assertFalse(refused.getMessage().contains(bad), "the refusal does not repeat it");
            }
        }
        for (String key : Facts.RESERVED) assertThrows(IllegalArgumentException.class, () -> Facts.builder().put(key, 1));
    }

    @Test
    void anEpisodeSaysWhatWasStagedAndNamesNobody() {
        assertThrows(IllegalArgumentException.class, () -> ExperienceRecorderTest.episode(UUID.randomUUID().toString()));
        assertThrows(IllegalArgumentException.class, () -> new ExperienceEpisode("e", null, null, null, null, "java_native", null, null,
                ExperienceEpisode.Provenance.FIXTURE, false, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ExperienceEpisode("e", null, null, null, null, "java_native", null, null,
                ExperienceEpisode.Provenance.NATIVE, true, List.of()));
        // Nobody having checked is not the same as nothing having been staged.
        var unknown = JsonReader.object(ExperienceLines.header(new ExperienceEpisode("e", null, null, null, null, "java_native", null, null,
                ExperienceEpisode.Provenance.NATIVE, null, List.of()), 0));
        assertTrue(unknown.get("staged") == null && ((List<?>) unknown.get("missing")).contains("staged"));
        assertDoesNotThrow(() -> new ExperienceEpisode("e", "1", "ab".repeat(32), "eb08e9dd6bcc4f3ba01d11ab0d5d8ba8f6b0a111", null, "java_native", null, null,
                ExperienceEpisode.Provenance.NATIVE, false, List.of()));
    }

    @Test
    void factsAreBoundedAndFixedOnceMade() {
        var many = Facts.builder();
        for (int i = 0; i < Facts.MAX_VALUES; i++) many.put("n" + i, i);
        assertThrows(IllegalArgumentException.class, () -> many.put("more", 1));
        Facts deep = Facts.builder().put("x", 1).build();
        for (int i = 1; i < Facts.MAX_DEPTH; i++) deep = Facts.builder().facts("in", deep).build();
        Facts deepest = deep;
        assertThrows(IllegalArgumentException.class, () -> Facts.builder().facts("in", deepest));
        assertThrows(IllegalArgumentException.class, () -> Facts.builder().put("x", 1).put("x", 2));
        var builder = Facts.builder().put("x", 1);
        Facts made = builder.build();
        builder.put("y", 2);
        assertEquals(1, made.values().size());
    }

    /** The largest event that can be built still fits a line. */
    @Test
    void theLargestEventFitsALine() {
        var facts = Facts.builder();
        for (int i = 0; i < Facts.MAX_VALUES; i++) facts.put("n".repeat(60) + i, -Double.MAX_VALUE);
        var open = new ArrayList<ExperienceEvent.Candidate>();
        for (int i = 0; i < ExperienceEvent.MAX_CANDIDATES; i++) open.add(new ExperienceEvent.Candidate("x".repeat(64), "y".repeat(64), -Double.MAX_VALUE));
        var event = ExperienceEvent.builder(actor, ExperienceEvent.Kind.DECISION, 1).observation(facts.build()).privileged(facts.build()).candidates(open).build();
        assertTrue(ExperienceLines.event("e".repeat(128), event, Long.MAX_VALUE, Long.MAX_VALUE).length() < ExperienceValidator.MAX_LINE);
    }

    private ExperienceValidator.Report check(List<String> lines) throws IOException {
        Path file = folder.resolve("shard.jsonl");
        Files.writeString(file, String.join("\n", lines) + "\n");
        return ExperienceValidator.shard(file);
    }

    /** A line changed, and the footer's hash made right again, so that only the change itself can be what is caught. */
    private void refused(String why, int line, String from, String to) throws IOException {
        var lines = new ArrayList<>(golden);
        assertTrue(lines.get(line).contains(from), why + ": nothing to change");
        lines.set(line, lines.get(line).replace(from, to));
        rehash(lines);
        var report = check(lines);
        assertFalse(report.valid(), why);
        assertFalse(report.problems().getFirst().contains("hashed"), why + ": " + report.problems());
    }

    private static void rehash(List<String> lines) {
        var digest = ExperienceValidator.sha256();
        for (String line : lines.subList(0, lines.size() - 1)) digest.update((line + "\n").getBytes(StandardCharsets.UTF_8));
        lines.set(lines.size() - 1, lines.getLast().replaceFirst("\"sha256\":\"[0-9a-f]{64}\"", "\"sha256\":\"" + java.util.HexFormat.of().formatHex(digest.digest()) + "\""));
    }

    @Test
    void theReaderRefusesWhatTheContractDoes() throws IOException {
        assertEquals(List.of(), check(golden).problems());
        refused("another schema", 0, "kindred.experience.v1", "kindred.experience.v2");
        refused("no provenance", 0, "\"provenance\":\"fixture\",", "");
        refused("a fixture passed off as earned", 0, "\"staged\":true", "\"staged\":false");
        refused("staged unknown and yet said how", 0, "\"staged\":true", "\"staged\":null");
        refused("a field nobody knows", 1, "\"tick\":100", "\"tick\":100,\"thought\":\"hungry\"");
        refused("a null not named missing", 1, "\"missing\":[\"executed\",", "\"missing\":[");
        refused("something known named missing", 1, "\"missing\":[", "\"missing\":[\"goal\",");
        refused("a name for an actor", 1, "\"actorId\":\"a1\"", "\"actorId\":\"Sol\"");
        refused("a gap not owned to", 3, "\"sequence\":2,", "\"sequence\":3,");
        refused("a number used twice", 3, "\"sequence\":2,", "\"sequence\":1,");
        refused("a gap owned to that the footer does not count", 1, "\"sequence\":1,\"droppedBefore\":0", "\"sequence\":2,\"droppedBefore\":1");
        refused("time running backwards", 3, "\"tick\":130", "\"tick\":99");
        refused("the outcome of something later", 3, "\"outcomeOf\":1", "\"outcomeOf\":2");
        refused("another event's observation", 3, "\"nextObservation\":2", "\"nextObservation\":3");
        refused("free text", 3, "lost_sight", "Lost sight of Steve");
        refused("the world's secrets in what it saw", 1, "\"armour\":null", "\"world_seed\":1");
        refused("an unknown kind", 2, "checkpoint", "thought");
        refused("a repeated key", 1, "\"tick\":100", "\"tick\":100,\"tick\":100");
        refused("a footer that counts wrongly", 5, "\"events\":4", "\"events\":5");
        refused("a loss unexplained", 5, "\"queueFull\":0", "\"queueFull\":-1");
    }

    @Test
    void aShardCutOrChangedAfterItWasClosedIsFoundOut() throws IOException {
        var changed = new ArrayList<>(golden);
        changed.set(1, changed.get(1).replace("\"health\":11.500", "\"health\":12.500"));
        assertTrue(check(changed).problems().getFirst().contains("hashed"));
        assertFalse(check(golden.subList(0, golden.size() - 1)).valid(), "no footer");
        var more = new ArrayList<>(golden);
        more.add(golden.get(1));
        assertFalse(check(more).valid(), "a line after the footer");
        Path file = folder.resolve("cut.jsonl");
        Files.writeString(file, String.join("\n", golden));
        assertFalse(ExperienceValidator.shard(file).valid(), "no last line end");
        assertFalse(check(List.of("{\"type\":\"header\",\"x\":\"" + "y".repeat(ExperienceValidator.MAX_LINE) + "\"}")).valid(), "a line too long");
    }
}
