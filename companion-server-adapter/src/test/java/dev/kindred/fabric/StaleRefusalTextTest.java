package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: the words a placement is refused with, when nothing was placed, are written in one place, so the rule
 * that tries it again cannot miss them after someone rewords one.
 *
 * Technical: F-25c4eg. The two texts {@link StaleRetry} matches appear as literals in {@code StaleRetry.java} only, and
 * both raising sites build their refusal from the constants.
 */
class StaleRefusalTextTest {
    private static final Path MAIN = Path.of("src/main/java/dev/kindred/fabric");

    @Test
    void theTextsAreWrittenOnceAndRaisedFromTheConstants() throws IOException {
        List<String> elsewhere = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                if (file.getFileName().toString().equals("StaleRetry.java")) continue;
                String text = Files.readString(file);
                if (text.contains("\"" + StaleRetry.PLACE) || text.contains("\"" + StaleRetry.BED)) elsewhere.add(file.getFileName().toString());
            }
        }
        assertEquals(List.of(), elsewhere);
        assertTrue(Files.readString(MAIN.resolve("NativePlaceAction.java")).contains("Step.blocked(StaleRetry.PLACE + \"; no block placed\", true)"));
        assertTrue(Files.readString(MAIN.resolve("NativeBedAction.java")).contains("Step.blocked(StaleRetry.BED + \"; nothing placed\", true)"));
    }
}
