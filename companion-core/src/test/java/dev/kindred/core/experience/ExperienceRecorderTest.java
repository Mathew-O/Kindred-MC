package dev.kindred.core.experience;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * In plain terms: checks that what players go through is written down whole and in order, that the game never waits for
 * it, that anything left out is counted, and that a crash costs no more than the last moments.
 */
@Timeout(value = 120, threadMode = Timeout.ThreadMode.SEPARATE_THREAD) // A writer that failed would be waited for for ever.
class ExperienceRecorderTest {
    private static final UUID SOL = UUID.fromString("0f14d0ab-9605-4a62-a9e4-5ed26688389b"), ECHO = UUID.fromString("7c9e6679-7425-40de-944b-e07fc1f90ae7");
    private static final Duration LONG = Duration.ofSeconds(30);

    @TempDir Path run;

    private final Pseudonyms pseudonyms = new Pseudonyms();

    static ExperienceEpisode episode(String id) {
        return new ExperienceEpisode(id, "-918273", null, "0.1.0+eb08e9dd", null, "java_native", null, "combat",
                ExperienceEpisode.Provenance.FIXTURE, true, List.of("staged_mob"));
    }

    private static ExperienceRecorder.Limits limits(int queue, long shard, long all) { return new ExperienceRecorder.Limits(queue, shard, all); }

    private static ExperienceEvent decision(Pseudonyms.Actor actor, long tick) {
        return ExperienceEvent.builder(actor, ExperienceEvent.Kind.DECISION, tick).dimension("minecraft:overworld")
                .observation(Facts.builder().put("health", 11.5).put("food", 17).build())
                .candidates(List.of(new ExperienceEvent.Candidate("native_fight", "urgent", 60.0), new ExperienceEvent.Candidate("native_retreat", null, null)))
                .intention("native_fight").build();
    }

    private Path directory() { return run.resolve(ExperienceRecorder.FOLDER); }

    private List<Path> shards(String id) throws IOException { return ExperienceRecovery.shards(directory(), id); }

    private static void valid(ExperienceValidator.Report report, long events, long dropped) {
        assertEquals(List.of(), report.problems());
        assertEquals(events, report.events());
        assertEquals(dropped, report.dropped());
    }

    /** The one shard both this and the Python reader are held to. */
    static List<ExperienceEvent> golden(Pseudonyms names) {
        var sol = names.actor(SOL, "Sol");
        var echo = names.actor(ECHO, "Echo");
        var zombie = Facts.builder().token("type", "minecraft:zombie").put("distance", 2.4).put("visible", true).put("believed_health", Double.NaN).build();
        return List.of(
                ExperienceEvent.builder(sol, ExperienceEvent.Kind.DECISION, 100).dimension("minecraft:overworld")
                        .observation(Facts.builder().put("health", 11.5).put("food", 17).put("on_ground", true).unknown("armour")
                                .token("held", "minecraft:stone_sword").tokens("effects", List.of()).list("seen", List.of(zombie)).build())
                        .goal("iron_tools", ExperienceEvent.GoalOrigin.ASSIGNED)
                        .candidates(List.of(new ExperienceEvent.Candidate("native_fight", "urgent", 60.25), new ExperienceEvent.Candidate("native_retreat", "urgent", null)))
                        .intention("native_fight").skills(List.of("combat")).build(),
                ExperienceEvent.builder(echo, ExperienceEvent.Kind.CHECKPOINT, 101).build(),
                ExperienceEvent.builder(sol, ExperienceEvent.Kind.ACTION_END, 130).dimension("minecraft:overworld")
                        .observation(Facts.builder().put("health", 6.0).build()).observesResult().executed("native_fight")
                        .result(ExperienceEvent.Result.BLOCKED).failure("lost_sight").durationTicks(30).outcomeOf(1).skills(List.of("combat"))
                        .privileged(Facts.builder().facts("foe", Facts.builder().put("health", 3.5).build()).build()).build(),
                ExperienceEvent.builder(sol, ExperienceEvent.Kind.DECISION, 131).intention("native_eat").candidates(List.of()).recoveryOf(2)
                        .skills(List.of("recovery")).truncation("server_stop").build());
    }

    @Test
    void theGoldenShardIsWrittenToTheByteAndIsValid() throws IOException {
        var recorder = ExperienceRecorder.open(run, episode("golden"), pseudonyms, ExperienceRecorder.Limits.DEFAULT);
        golden(pseudonyms).forEach(recorder::offer);
        var summary = recorder.close(LONG);
        assertTrue(summary.finished() && summary.failure() == null && summary.lost() == 0, summary.toString());
        assertEquals(1, shards("golden").size());
        try (var wanted = getClass().getResourceAsStream("/experience/golden-00000.jsonl")) {
            assertEquals(new String(wanted.readAllBytes(), StandardCharsets.UTF_8).replace("\r", ""), Files.readString(shards("golden").getFirst()));
        }
        valid(ExperienceValidator.episode(shards("golden")), 4, 0);
    }

    @Test
    void whatIsUnknownIsNullAndNamedMissing() {
        var bare = JsonReader.object(ExperienceLines.event("e", ExperienceEvent.builder(pseudonyms.actor(SOL, "Sol"), ExperienceEvent.Kind.DECISION, 5).build(), 1, 0));
        assertNull(bare.get("observation"));
        assertEquals("unknown", bare.get("goalOrigin"));
        assertEquals(List.of("dimension", "observation", "goal", "candidates", "intention", "executed", "result", "nextObservation", "durationTicks",
                "skills", "failure", "recoveryOf", "outcomeOf", "truncation"), bare.get("missing"));
    }

    @Test
    void eachPlayersEventsAreNumberedFromOneInTheOrderTheyWereOffered() throws IOException {
        var sol = pseudonyms.actor(SOL, "Sol");
        var echo = pseudonyms.actor(ECHO, "Echo");
        var recorder = ExperienceRecorder.open(run, episode("order"), pseudonyms, ExperienceRecorder.Limits.DEFAULT);
        for (int i = 1; i <= 300; i++) {
            assertEquals(new ExperienceRecorder.Offer(i, true), recorder.offer(decision(sol, i)));
            if (i % 3 == 0) assertEquals(i / 3, recorder.offer(decision(echo, i)).sequence());
        }
        recorder.close(LONG);
        valid(ExperienceValidator.episode(shards("order")), 400, 0);
    }

    @Test
    void aStalledWriterNeverHoldsUpAnOfferAndEveryLossIsOwnedTo() throws Exception {
        var stalled = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var recorder = ExperienceRecorder.open(run, episode("full"), pseudonyms, limits(8, 1 << 20, 1 << 24), () -> {
            stalled.countDown();
            try {
                release.await();
            } catch (InterruptedException interrupted) {
                throw new IllegalStateException(interrupted);
            }
        });
        var sol = pseudonyms.actor(SOL, "Sol");
        recorder.offer(decision(sol, 0));
        assertTrue(stalled.await(20, TimeUnit.SECONDS));
        // One is in the writer's hands, eight wait, and the other 991 find no room; the offers return all the same.
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            for (int i = 1; i < 1000; i++) assertEquals(i <= 8, recorder.offer(decision(sol, i)).accepted());
        });
        assertFalse(recorder.close(Duration.ofMillis(20)).finished(), "closing waits no longer than it is told to");
        release.countDown();
        var summary = recorder.close(LONG);
        assertEquals(new ExperienceRecorder.Summary(true, null, 1000, 9, Map.of()), summary);
        assertEquals(991, summary.lost());
        valid(ExperienceValidator.episode(shards("full")), 9, 991);
        assertTrue(Files.readString(shards("full").getFirst()).contains("\"losses\":{\"queueFull\":991,\"refused\":0,\"sizeCap\":0}"));
        assertEquals(new ExperienceRecorder.Offer(0, false), recorder.offer(decision(sol, 1001)), "closed, it takes no more");
    }

    @Test
    void aGapIsOwnedToByTheNextEventWritten() throws Exception {
        var go = new java.util.concurrent.Semaphore(0);
        var recorder = ExperienceRecorder.open(run, episode("gap"), pseudonyms, limits(1, 1 << 20, 1 << 24), go::acquireUninterruptibly);
        var sol = pseudonyms.actor(SOL, "Sol");
        int lost = 0;
        recorder.offer(decision(sol, 0));
        // The first is taken up by the writer at some moment, and the second then has the one place.
        long seen = 1;
        while (!recorder.offer(decision(sol, 1)).accepted()) {
            lost++;
            seen++;
            Thread.sleep(1);
        }
        assertFalse(recorder.offer(decision(sol, 2)).accepted());
        go.release(2);
        while (recorder.summary().written() < 2) Thread.sleep(1);
        assertTrue(recorder.offer(decision(sol, 3)).accepted());
        go.release();
        recorder.close(LONG);
        var lines = Files.readAllLines(shards("gap").getFirst());
        var third = JsonReader.object(lines.get(3));
        assertEquals(seen + 3, third.get("sequence"));
        assertEquals(1L, third.get("droppedBefore"));
        valid(ExperienceValidator.episode(shards("gap")), 3, lost + 1);
    }

    @Test
    void aFullShardGivesWayToTheNextAndTheEventsRunOn() throws IOException {
        var recorder = ExperienceRecorder.open(run, episode("turn"), pseudonyms, limits(1000, 4096, 1 << 24));
        for (int i = 0; i < 100; i++) recorder.offer(decision(pseudonyms.actor(i % 2 == 0 ? SOL : ECHO, null), i));
        recorder.close(LONG);
        var shards = shards("turn");
        assertTrue(shards.size() > 5, shards.toString());
        for (Path shard : shards) assertTrue(ExperienceValidator.shard(shard).valid(), shard.toString());
        valid(ExperienceValidator.episode(shards), 100, 0);

        var gone = new ArrayList<>(shards);
        gone.remove(2);
        assertFalse(ExperienceValidator.episode(gone).valid(), "a shard gone from the middle is missed");
        assertFalse(ExperienceValidator.episode(shards.subList(0, 3)).valid(), "and one gone from the end");
        gone = new ArrayList<>(shards);
        gone.add(shards.get(1));
        assertFalse(ExperienceValidator.episode(gone).valid(), "and one counted twice");
    }

    @Test
    void anEpisodeStopsAtItsSizeAndCountsTheRest() throws IOException {
        var recorder = ExperienceRecorder.open(run, episode("cap"), pseudonyms, limits(1000, 4096, 10_000));
        for (int i = 0; i < 100; i++) recorder.offer(decision(pseudonyms.actor(SOL, "Sol"), i));
        var summary = recorder.close(LONG);
        assertTrue(summary.written() > 0 && summary.lost() > 0, summary.toString());
        valid(ExperienceValidator.episode(shards("cap")), summary.written(), summary.lost());
        assertTrue(Files.readString(shards("cap").getLast()).contains("\"end\":\"size_cap\""));
    }

    @Test
    void aFinishedNameIsOnlyEverAFinishedFile() throws Exception {
        var recorder = ExperienceRecorder.open(run, episode("atomic"), pseudonyms, ExperienceRecorder.Limits.DEFAULT);
        recorder.offer(decision(pseudonyms.actor(SOL, "Sol"), 1));
        while (recorder.summary().written() < 1) Thread.sleep(1);
        assertEquals(List.of(), shards("atomic"));
        assertTrue(Files.exists(directory().resolve("atomic-00000.jsonl.part")));
        recorder.close(LONG);
        assertFalse(Files.exists(directory().resolve("atomic-00000.jsonl.part")));
        valid(ExperienceValidator.episode(shards("atomic")), 1, 0);
    }

    @Test
    void oneFolderHasOneRecorderAndAnEpisodeIsNeverWrittenOver() throws Exception {
        var first = ExperienceRecorder.open(run, episode("one"), pseudonyms, ExperienceRecorder.Limits.DEFAULT);
        while (!Files.exists(directory().resolve("one-00000.jsonl.part"))) Thread.sleep(1);
        assertNotNull(ExperienceRecorder.open(run, episode("two"), pseudonyms, ExperienceRecorder.Limits.DEFAULT).close(LONG).failure());
        assertNull(first.close(LONG).failure());
        byte[] before = Files.readAllBytes(shards("one").getFirst());
        var again = ExperienceRecorder.open(run, episode("one"), pseudonyms, ExperienceRecorder.Limits.DEFAULT);
        again.offer(decision(pseudonyms.actor(SOL, "Sol"), 1));
        var summary = again.close(LONG);
        assertNotNull(summary.failure());
        assertEquals(1, summary.lost(), "what could not be written is counted");
        assertArrayEquals(before, Files.readAllBytes(shards("one").getFirst()));
    }

    /** A server killed outright: run by {@link #aKilledServerCostsOnlyItsLastMoments} in a process of its own. */
    public static final class Killed {
        public static void main(String[] args) throws Exception {
            var names = new Pseudonyms();
            var recorder = ExperienceRecorder.open(Path.of(args[0]), episode("killed"), names, limits(100_000, 1 << 24, 1 << 26));
            var sol = names.actor(SOL, "Sol");
            for (int i = 0; i < 20_000; i++) recorder.offer(decision(sol, i));
            while (recorder.summary().written() < 2_000) Thread.onSpinWait();
            Runtime.getRuntime().halt(9);
        }
    }

    @Test
    void aKilledServerCostsOnlyItsLastMoments() throws Exception {
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp", System.getProperty("java.class.path"),
                Killed.class.getName(), run.toString()).redirectErrorStream(true).redirectOutput(run.resolve("killed.txt").toFile()).start();
        assertTrue(process.waitFor(60, TimeUnit.SECONDS));
        assertEquals(9, process.exitValue(), Files.readString(run.resolve("killed.txt")));
        assertEquals(List.of(), shards("killed"));
        var summary = ExperienceRecorder.open(run, episode("after"), pseudonyms, ExperienceRecorder.Limits.DEFAULT).close(LONG);
        assertNull(summary.failure());
        assertEquals(Map.of("killed-00000.jsonl.part", "truncated"), summary.recovered());
        var report = ExperienceValidator.episode(shards("killed"));
        assertEquals(List.of(), report.problems());
        assertTrue(report.events() > 1_000, report.toString());
        assertTrue(Files.readString(shards("killed").getFirst()).contains("\"end\":\"truncated\""));
        valid(ExperienceValidator.episode(shards("after")), 0, 0);
    }

    /** Cut anywhere at all, a shard is closed at its last whole line, finished as it was, or set aside; never lost and never passed off as whole. */
    @Test
    void aShardCutAnywhereIsRecovered() throws IOException {
        var recorder = ExperienceRecorder.open(run, episode("golden"), pseudonyms, ExperienceRecorder.Limits.DEFAULT);
        golden(pseudonyms).forEach(recorder::offer);
        recorder.close(LONG);
        byte[] whole = Files.readAllBytes(shards("golden").getFirst());
        int header = new String(whole, StandardCharsets.UTF_8).indexOf('\n') + 1;
        for (int cut = 0; cut <= whole.length; cut += cut > whole.length - 3 ? 1 : 7) {
            Path folder = Files.createDirectory(run.resolve("cut-" + cut)), part = folder.resolve("golden-00000.jsonl.part");
            Files.write(part, java.util.Arrays.copyOf(whole, cut));
            var fate = ExperienceRecovery.recover(folder).get(part.getFileName().toString());
            assertEquals(cut < header ? ExperienceRecovery.Fate.QUARANTINED : cut == whole.length ? ExperienceRecovery.Fate.FINISHED : ExperienceRecovery.Fate.TRUNCATED, fate, "cut at " + cut);
            assertFalse(Files.exists(part));
            Path finished = folder.resolve("golden-00000.jsonl");
            assertEquals(cut >= header, Files.exists(finished));
            if (cut >= header) assertEquals(List.of(), ExperienceValidator.episode(List.of(finished)).problems(), "cut at " + cut);
            assertEquals(Map.of(), ExperienceRecovery.recover(folder), "and there is nothing more to do");
        }
        assertEquals(ExperienceRecovery.Fate.FINISHED, recoverCopy(whole, "whole"));
    }

    private ExperienceRecovery.Fate recoverCopy(byte[] bytes, String name) throws IOException {
        Path folder = Files.createDirectory(run.resolve(name));
        Files.write(folder.resolve("golden-00000.jsonl.part"), bytes);
        return ExperienceRecovery.recover(folder).values().iterator().next();
    }

    @Test
    void aDamagedOrMisplacedPartIsSetAsideWhole() throws IOException {
        var recorder = ExperienceRecorder.open(run, episode("golden"), pseudonyms, ExperienceRecorder.Limits.DEFAULT);
        golden(pseudonyms).forEach(recorder::offer);
        recorder.close(LONG);
        byte[] whole = Files.readAllBytes(shards("golden").getFirst());
        byte[] damaged = whole.clone();
        damaged[whole.length / 2] = 0;
        assertEquals(ExperienceRecovery.Fate.QUARANTINED, recoverCopy(damaged, "damaged"));
        assertArrayEquals(damaged, Files.readAllBytes(run.resolve("damaged/golden-00000.jsonl.part.quarantine")));
        // One whose finished shard is there already is not put over it.
        Files.write(directory().resolve("golden-00000.jsonl.part"), whole);
        assertEquals(Map.of("golden-00000.jsonl.part", ExperienceRecovery.Fate.QUARANTINED), ExperienceRecovery.recover(directory()));
        assertArrayEquals(whole, Files.readAllBytes(shards("golden").getFirst()));
    }

    @Test
    void aFailureToWriteIsSaidAndDoesNotReachTheGame() throws IOException {
        Files.writeString(directory(), "a file where the folder should be", StandardOpenOption.CREATE_NEW);
        var recorder = ExperienceRecorder.open(run, episode("nowhere"), pseudonyms, limits(2, 4096, 4096));
        for (int i = 0; i < 10; i++) recorder.offer(decision(pseudonyms.actor(SOL, "Sol"), i));
        var summary = recorder.close(LONG);
        assertTrue(summary.finished());
        assertNotNull(summary.failure());
        assertEquals(10, summary.lost());
    }

    @Test
    void aNameKnownToBeSomeonesIsNeverWrittenEvenAsACodeWord() throws IOException {
        var sol = pseudonyms.actor(SOL, "sol_the_2nd");
        pseudonyms.protect("Steve");
        var recorder = ExperienceRecorder.open(run, episode("names"), pseudonyms, ExperienceRecorder.Limits.DEFAULT);
        recorder.offer(decision(sol, 1));
        recorder.offer(ExperienceEvent.builder(sol, ExperienceEvent.Kind.DECISION, 2).intention("follow_steve").build());
        recorder.offer(ExperienceEvent.builder(sol, ExperienceEvent.Kind.DECISION, 3)
                .observation(Facts.builder().list("seen", List.of(Facts.builder().token("who", "sol_the_2nd").build())).build()).build());
        recorder.offer(decision(sol, 4));
        recorder.close(LONG);
        String text = Files.readString(shards("names").getFirst());
        assertFalse(text.contains("steve") || text.contains("sol") || text.contains(SOL.toString()), text);
        valid(ExperienceValidator.episode(shards("names")), 2, 2);
        assertTrue(text.contains("\"refused\":2"));
        pseudonyms.protect("stone");
        assertFalse(pseudonyms.mentions("minecraft:stone"), "the game's own names are not people");
        assertFalse(pseudonyms.mentions("stonecutting"));
        assertTrue(pseudonyms.mentions("near_stone"));
    }
}
