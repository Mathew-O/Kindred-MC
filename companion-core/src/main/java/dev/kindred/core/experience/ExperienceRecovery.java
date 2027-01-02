package dev.kindred.core.experience;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * In plain terms: tidies up after a crash. A recording that was cut off is closed where its last whole line ends and
 * marked as cut short; one that makes no sense is set aside under another name, never mixed in with the good ones.
 *
 * Technical: run on the writer's thread, holding the folder's lock, before a new episode opens. An unfinished shard ends
 * in {@link #PART}, which the archive does not collect. Interrupted itself, it can be run again.
 */
final class ExperienceRecovery {
    static final String SHARD = ".jsonl", PART = ".jsonl.part", QUARANTINE = ".quarantine";

    private ExperienceRecovery() { }

    /** What became of each unfinished shard, by its file's name. */
    enum Fate { FINISHED, TRUNCATED, QUARANTINED }

    static Map<String, Fate> recover(Path directory) throws IOException {
        var parts = new ArrayList<Path>();
        try (var listing = Files.list(directory)) {
            listing.filter(path -> path.getFileName().toString().endsWith(PART)).sorted().forEach(parts::add);
        }
        var fates = new TreeMap<String, Fate>();
        for (Path part : parts) fates.put(part.getFileName().toString(), recoverOne(part));
        return fates;
    }

    private static Fate recoverOne(Path part) throws IOException {
        if (Files.size(part) > ExperienceValidator.MAX_SHARD) return quarantine(part);
        byte[] bytes = Files.readAllBytes(part);
        int end = bytes.length;
        while (end > 0 && bytes[end - 1] != '\n') end--;
        var scan = new ExperienceValidator.Scan();
        scan.lines(bytes, end);
        if (!scan.problems.isEmpty() || scan.header == null) return quarantine(part);
        String episodeId = (String) scan.header.get("episodeId");
        Path finished = finished(part);
        if (!finished.getFileName().toString().equals(fileName(episodeId, (int) scan.shard())) || Files.exists(finished)) return quarantine(part);
        if (scan.footer != null) {
            if (end != bytes.length) return quarantine(part);
            try (var channel = FileChannel.open(part, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            publish(part, finished);
            return Fate.FINISHED;
        }
        var spans = new TreeMap<String, ExperienceLines.Span>();
        scan.spans.forEach((actor, span) -> spans.put(actor, new ExperienceLines.Span(span.first, span.last, span.events, span.dropped)));
        // What was lost after the last whole line is not known, so no losses by cause are given.
        String footer = ExperienceLines.footer(episodeId, (int) scan.shard(), ExperienceLines.End.TRUNCATED, spans, null, scan.sha256Hex()) + "\n";
        try (var channel = FileChannel.open(part, StandardOpenOption.WRITE)) {
            channel.truncate(end);
            channel.position(end);
            var out = ByteBuffer.wrap(footer.getBytes(StandardCharsets.UTF_8));
            while (out.hasRemaining()) channel.write(out);
            channel.force(true);
        }
        publish(part, finished);
        return Fate.TRUNCATED;
    }

    private static Fate quarantine(Path part) throws IOException {
        String name = part.getFileName().toString();
        Path aside = part.resolveSibling(name + QUARANTINE);
        for (int i = 2; Files.exists(aside); i++) aside = part.resolveSibling(name + "." + i + QUARANTINE);
        Files.move(part, aside);
        return Fate.QUARANTINED;
    }

    static String fileName(String episodeId, int shard) { return String.format(java.util.Locale.ROOT, "%s-%05d%s", episodeId, shard, SHARD); }

    static Path finished(Path part) {
        String name = part.getFileName().toString();
        return part.resolveSibling(name.substring(0, name.length() - PART.length()) + SHARD);
    }

    /** Gives a closed and synced file its finished name, all at once, and never over another. */
    static void publish(Path part, Path finished) throws IOException {
        if (Files.exists(finished)) throw new IOException("There is already a shard " + finished.getFileName());
        try {
            Files.move(part, finished, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("This disk cannot finish a shard at once", unsupported);
        }
        // The new name is on the disk too; not every system lets a folder be synced, and there it is the system's to do.
        try (var folder = FileChannel.open(finished.getParent(), StandardOpenOption.READ)) {
            folder.force(true);
        } catch (IOException notForFolders) {
            // Windows refuses to open a folder so.
        }
    }

    /** The finished shards of an episode in a folder, in order. */
    static List<Path> shards(Path directory, String episodeId) throws IOException {
        try (var listing = Files.list(directory)) {
            return listing.filter(path -> {
                String name = path.getFileName().toString();
                return name.startsWith(episodeId + "-") && name.substring(episodeId.length()).matches("-[0-9]{5,}\\.jsonl");
            }).sorted().toList();
        }
    }
}
