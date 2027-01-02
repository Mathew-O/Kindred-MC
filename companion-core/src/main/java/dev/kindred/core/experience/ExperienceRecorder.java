package dev.kindred.core.experience;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * In plain terms: writes down what the players go through, without ever making the game wait for it. Moments are handed
 * over and written by someone else; if they come faster than they can be written, some are left out and the recording
 * says how many.
 *
 * Technical: one episode's events, offered by the game's thread and written by one thread of its own as JSON lines under
 * {@code <run>/experience/}. {@link #offer} numbers the event and puts it in a bounded queue; it does no IO and waits for
 * none. An event that finds the queue full keeps its number, and the gap is owned to by the next one written and by the
 * footer. A shard is written beside its place, synced and then renamed, so a finished name is a finished file. After a
 * failure to write, nothing more is written, the loss is counted in {@link Summary}, and the unfinished shard is left
 * for the next start's recovery. The folder is one recorder's at a time.
 */
public final class ExperienceRecorder implements AutoCloseable {
    public static final String FOLDER = "experience";
    private static final String LOCK = "recorder.lock";

    /** How much is held and written: events waiting, a shard's bytes before the next begins, and an episode's in all. */
    public record Limits(int queue, long shardBytes, long episodeBytes) {
        public static final Limits DEFAULT = new Limits(4096, 16L * 1024 * 1024, 256L * 1024 * 1024);

        public Limits {
            if (queue < 1 || shardBytes < 1 || shardBytes > ExperienceValidator.MAX_SHARD / 2 || episodeBytes < 1) throw new IllegalArgumentException("Limits out of range");
        }
    }

    /** An event's number in its actor's order, for a later event to refer to, and whether it was taken to be written. */
    public record Offer(long sequence, boolean accepted) { }

    /**
     * How the recording stands. {@code finished}: the writer is done; {@code failure}: why it stopped early, or null;
     * {@code offered} and {@code written}: events in all; {@code recovered}: unfinished shards found at the start.
     */
    public record Summary(boolean finished, String failure, long offered, long written, Map<String, String> recovered) {
        public long lost() { return offered - written; }
    }

    private record Queued(ExperienceEvent event, long sequence) { }

    private final Path directory;
    private final ExperienceEpisode episode;
    private final Pseudonyms pseudonyms;
    private final Limits limits;
    private final Runnable beforeWrite;
    private final ArrayBlockingQueue<Queued> queue;
    private final Thread writer;

    // Under this object's monitor, which is never held over IO.
    private final Map<String, Long> assigned = new HashMap<>();
    private long offered, queueFull;
    private boolean closed;

    private volatile Throwable failure;
    private volatile long written;
    private volatile Map<String, String> recovered = Map.of();

    // The writer's alone.
    private final Map<String, Long> lastWritten = new HashMap<>();
    private Map<String, long[]> spans = new TreeMap<>();
    private long refused, overCap, episodeSize, shardSize, shardEvents;
    private int shard;
    private Path part;
    private FileChannel channel;
    private OutputStream out;
    private MessageDigest digest;

    private ExperienceRecorder(Path run, ExperienceEpisode episode, Pseudonyms pseudonyms, Limits limits, Runnable beforeWrite) {
        this.directory = Objects.requireNonNull(run).resolve(FOLDER);
        this.episode = Objects.requireNonNull(episode);
        this.pseudonyms = Objects.requireNonNull(pseudonyms);
        this.limits = Objects.requireNonNull(limits);
        this.beforeWrite = beforeWrite;
        queue = new ArrayBlockingQueue<>(limits.queue());
        writer = new Thread(this::write, "kindred-experience");
        writer.setDaemon(true);
    }

    /** Starts recording an episode under a run's folder. Even the folder is made by the writer, so this does not wait either. */
    public static ExperienceRecorder open(Path run, ExperienceEpisode episode, Pseudonyms pseudonyms, Limits limits) {
        return open(run, episode, pseudonyms, limits, () -> { });
    }

    /** With something to run on the writer's thread before each event is written, for tests that hold it up. */
    static ExperienceRecorder open(Path run, ExperienceEpisode episode, Pseudonyms pseudonyms, Limits limits, Runnable beforeWrite) {
        var recorder = new ExperienceRecorder(run, episode, pseudonyms, limits, beforeWrite);
        recorder.writer.start();
        return recorder;
    }

    /** Hands an event over to be written, or counts it as lost if there is no room; never waits for the disk, never throws for want of it. */
    public synchronized Offer offer(ExperienceEvent event) {
        Objects.requireNonNull(event, "event");
        if (closed) return new Offer(0, false);
        long sequence = assigned.merge(event.actor.id(), 1L, Long::sum);
        offered++;
        if (failure != null) return new Offer(sequence, false);
        boolean accepted = queue.offer(new Queued(event, sequence));
        if (!accepted) queueFull++;
        return new Offer(sequence, accepted);
    }

    public Summary summary() {
        boolean finished = !writer.isAlive();
        Throwable why = failure;
        synchronized (this) {
            return new Summary(finished, why == null ? null : why.toString(), offered, written, recovered);
        }
    }

    /** Takes no more events and waits, at most this long, for those taken to be written; for the server's stop, not its ticks. */
    public Summary close(Duration atMost) {
        synchronized (this) {
            closed = true;
        }
        try {
            writer.join(Math.max(1, atMost.toMillis()));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        return summary();
    }

    @Override public void close() { close(Duration.ofSeconds(10)); }

    private synchronized boolean closing() { return closed; }

    private void write() {
        try {
            Files.createDirectories(directory);
            try (var folder = FileChannel.open(directory.resolve(LOCK), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 var lock = folder.tryLock()) {
                if (lock == null) throw new IOException("Another recorder is writing in " + directory);
                var fates = new TreeMap<String, String>();
                ExperienceRecovery.recover(directory).forEach((file, fate) -> fates.put(file, Tokens.lower(fate)));
                recovered = Map.copyOf(fates);
                if (!ExperienceRecovery.shards(directory, episode.episodeId()).isEmpty()) throw new IOException("There is already an episode " + episode.episodeId());
                begin();
                drain();
                seal(overCap > 0 ? ExperienceLines.End.SIZE_CAP : ExperienceLines.End.CLOSED);
            } catch (OverlappingFileLockException held) {
                throw new IOException("Another recorder is writing in " + directory, held);
            }
        } catch (Throwable broken) {
            failure = broken;
            queue.clear();
            try {
                if (channel != null) channel.close();
            } catch (IOException alsoBroken) {
                broken.addSuppressed(alsoBroken);
            }
        }
    }

    private void drain() throws IOException, InterruptedException {
        boolean dirty = true;
        while (true) {
            // Read first: once it is closed nothing more is queued, so an empty queue then is the end.
            boolean last = closing();
            Queued next = queue.poll(last ? 0 : 50, TimeUnit.MILLISECONDS);
            if (next != null) {
                beforeWrite.run();
                write(next);
                dirty = true;
            } else {
                // Whatever is written so far outlives this process, if not the machine, whenever there is a moment to spare.
                if (dirty) out.flush();
                dirty = false;
                if (last) return;
            }
        }
    }

    private void write(Queued next) throws IOException {
        if (overCap > 0) {
            overCap++;
            return;
        }
        if (next.event().words().stream().anyMatch(pseudonyms::mentions)) {
            refused++;
            return;
        }
        String actor = next.event().actor.id();
        long before = next.sequence() - lastWritten.getOrDefault(actor, 0L) - 1;
        byte[] line = bytes(ExperienceLines.event(episode.episodeId(), next.event(), next.sequence(), before));
        if (episodeSize + line.length > limits.episodeBytes()) {
            overCap++;
            return;
        }
        if (shardEvents > 0 && shardSize + line.length > limits.shardBytes()) {
            seal(ExperienceLines.End.ROTATED);
            shard++;
            begin();
        }
        append(line);
        shardEvents++;
        lastWritten.put(actor, next.sequence());
        long[] span = spans.computeIfAbsent(actor, ignored -> new long[]{next.sequence(), 0, 0, 0});
        span[1] = next.sequence();
        span[2]++;
        span[3] += before;
        written++;
    }

    private static byte[] bytes(String line) { return (line + "\n").getBytes(StandardCharsets.UTF_8); }

    private void append(byte[] line) throws IOException {
        out.write(line);
        digest.update(line);
        shardSize += line.length;
        episodeSize += line.length;
    }

    private void begin() throws IOException {
        part = directory.resolve(ExperienceRecovery.fileName(episode.episodeId(), shard) + ".part");
        channel = FileChannel.open(part, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        out = new BufferedOutputStream(Channels.newOutputStream(channel), 64 * 1024);
        digest = ExperienceValidator.sha256();
        spans = new TreeMap<>();
        shardSize = shardEvents = 0;
        append(bytes(ExperienceLines.header(episode, shard)));
    }

    private void seal(ExperienceLines.End end) throws IOException {
        var counted = new TreeMap<String, ExperienceLines.Span>();
        spans.forEach((actor, span) -> counted.put(actor, new ExperienceLines.Span(span[0], span[1], span[2], span[3])));
        ExperienceLines.Losses losses = null;
        if (end != ExperienceLines.End.ROTATED) {
            // Those lost after an actor's last event have no later event to own to them: the last footer does.
            synchronized (this) {
                assigned.forEach((actor, last) -> {
                    long tail = last - lastWritten.getOrDefault(actor, 0L);
                    if (tail > 0) counted.merge(actor, new ExperienceLines.Span(null, null, 0, tail),
                            (span, more) -> new ExperienceLines.Span(span.first(), span.last(), span.events(), span.dropped() + tail));
                });
                losses = new ExperienceLines.Losses(queueFull, refused, overCap);
            }
        }
        out.write(bytes(ExperienceLines.footer(episode.episodeId(), shard, end, counted, losses, HexFormat.of().formatHex(digest.digest()))));
        out.flush();
        channel.force(true);
        channel.close();
        ExperienceRecovery.publish(part, ExperienceRecovery.finished(part));
    }
}
