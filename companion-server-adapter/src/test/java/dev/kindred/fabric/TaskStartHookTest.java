package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In plain terms: the test-only hook that tells a fixture when a goal task starts changes nothing when it is not set, as
 * in every real game.
 *
 * Technical: F-25c6i3f. {@link TaskStartHook#fire} with the hook unset does nothing and leaves the task as it was; set,
 * it only reports the player and the label.
 */
class TaskStartHookTest {
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final PortalRunCampaign.Task WITHDRAW = new PortalRunCampaign.Task("native_goto", Map.of("x", "1"), "Withdraw out of the blaze's sight");

    @Test
    void unsetItDoesNothingAndTheTaskIsAsItWas() {
        var before = new PortalRunCampaign.Task(WITHDRAW.skill(), Map.copyOf(WITHDRAW.args()), WITHDRAW.label());
        assertDoesNotThrow(() -> TaskStartHook.fire(null, ID, WITHDRAW));
        assertDoesNotThrow(() -> TaskStartHook.fire(null, ID, null));
        assertEquals(before, WITHDRAW);
    }

    @Test
    void setItIsToldThePlayerAndTheLabelOnly() {
        List<String> told = new ArrayList<>();
        TaskStartHook.fire((id, label) -> told.add(id + " " + label), ID, WITHDRAW);
        TaskStartHook.fire((id, label) -> told.add(id + " " + label), ID, null);
        assertEquals(List.of(ID + " Withdraw out of the blaze's sight"), told);
    }

    @Test
    void theSameStartsAreToldWhateverTheHook() {
        // The runtime's path past the call is the same with the hook set or unset: fire returns nothing it could act on.
        var tasks = List.of(WITHDRAW, new PortalRunCampaign.Task("native_wait", Map.of(), "Keep behind cover from blaze"));
        List<String> told = new ArrayList<>();
        for (var t : tasks) TaskStartHook.fire(null, ID, t);
        for (var t : tasks) TaskStartHook.fire((id, label) -> told.add(label), ID, t);
        assertEquals(List.of("Withdraw out of the blaze's sight", "Keep behind cover from blaze"), told);
    }
}
