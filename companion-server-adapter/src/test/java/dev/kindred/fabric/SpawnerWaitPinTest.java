package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F-25c6k3k: the blaze-spawner fixture counts its rescue within {@code SPAWNER_WAIT} of the spawner, the radius
 * {@code StrongholdLeg.seekBlaze} waits within ({@code spawner.get().getSquaredDistance(feet) > N * N} walks to it). A
 * literal in the code, a constant in the fixture: read from both sources here, so one cannot change without the other.
 */
class SpawnerWaitPinTest {
    @Test
    void theFixturesSpawnerWaitIsSeekBlazesBound() throws Exception {
        String leg = Files.readString(Path.of("src/main/java/dev/kindred/fabric/StrongholdLeg.java"));
        int at = leg.indexOf("private Optional<PortalRunCampaign.Task> seekBlaze(");
        assertTrue(at >= 0, "seekBlaze found");
        var bound = Pattern.compile("spawner\\.get\\(\\)\\.getSquaredDistance\\(feet\\) > (\\d+) \\* (\\d+)\\)").matcher(leg);
        assertTrue(bound.find(at), "seekBlaze's walk-or-wait bound found");
        assertEquals(bound.group(1), bound.group(2), "a square");
        String fixture = Files.readString(Path.of("src/gametest/java/dev/kindred/fabric/NativeFightForDropGameTests.java"));
        var wait = Pattern.compile("static final int SPAWNER_WAIT = (\\d+);").matcher(fixture);
        assertTrue(wait.find(), "the fixture's SPAWNER_WAIT found");
        assertEquals(Integer.parseInt(bound.group(1)), Integer.parseInt(wait.group(1)),
                "the fixture's SPAWNER_WAIT is seekBlaze's bound");
    }
}
