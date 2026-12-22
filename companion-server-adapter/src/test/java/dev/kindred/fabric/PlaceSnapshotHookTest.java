package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In plain terms: the test-only hook that tells a fixture when a placement has noted what the player holds changes
 * nothing when it is not set, as in every real game.
 *
 * Technical: F-25c6i3g. {@link PlaceSnapshotHook#fire} with the hook unset does nothing; set, it is told the player only.
 */
class PlaceSnapshotHookTest {
    @Test
    void unsetItDoesNothing() {
        assertDoesNotThrow(() -> PlaceSnapshotHook.fire(null, "Blazestale"));
        assertDoesNotThrow(() -> PlaceSnapshotHook.fire(null, (String) null));
    }

    @Test
    void setItIsToldThePlayerOnly() {
        List<String> told = new ArrayList<>();
        PlaceSnapshotHook.fire(told::add, "Blazestale");
        PlaceSnapshotHook.fire(told::add, (String) null);
        assertEquals(List.of("Blazestale"), told);
    }

    @Test
    void theSameWhateverTheHook() {
        // The placement's path past the call is the same set or unset: fire returns nothing it could act on.
        List<String> told = new ArrayList<>();
        for (String p : List.of("a", "b")) PlaceSnapshotHook.fire(null, p);
        for (String p : List.of("a", "b")) PlaceSnapshotHook.fire(told::add, p);
        assertEquals(List.of("a", "b"), told);
    }
}
