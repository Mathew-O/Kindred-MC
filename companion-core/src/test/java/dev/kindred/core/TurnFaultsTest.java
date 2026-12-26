package dev.kindred.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TurnFaultsTest {
    @Test
    void eachKindIsToldOnceAndCounted() {
        var faults = new TurnFaults();
        var first = faults.note("a", 0);
        assertTrue(first.firstOfKind());
        assertEquals(1, first.ofKind());
        var again = faults.note("a", 10);
        assertFalse(again.firstOfKind());
        assertEquals(2, again.ofKind());
        assertTrue(faults.note("b", 20).firstOfKind());
        assertEquals(3, faults.total());
    }

    @Test
    void fiveWithinAMinuteBlocksFourDoNot() {
        var faults = new TurnFaults();
        for (int i = 0; i < 4; i++) assertFalse(faults.note("k" + i, i * 100L).block());
        assertTrue(faults.note("k4", 400).block(), "the fifth within the minute, of any kind");
    }

    @Test
    void faultsOlderThanAMinuteNoLongerCount() {
        var faults = new TurnFaults();
        for (int i = 0; i < 4; i++) faults.note("x", i);
        var late = faults.note("x", 3 + TurnFaults.WINDOW);
        assertFalse(late.block(), "the first four are a minute old");
        assertEquals(1, late.inWindow());
    }

    @Test
    void theKindIsTheClassAndTheFirstFrameInTheMod() {
        var fault = new IllegalStateException("x");
        fault.setStackTrace(new StackTraceElement[] {
                new StackTraceElement("net.minecraft.state.State", "get", "State.java", 10),
                new StackTraceElement("dev.kindred.fabric.PortalRunCampaign", "next", "PortalRunCampaign.java", 42),
                new StackTraceElement("dev.kindred.fabric.PlayerRuntime", "beforeNativeTick", "PlayerRuntime.java", 7)});
        assertEquals("java.lang.IllegalStateException at dev.kindred.fabric.PortalRunCampaign.next:42", TurnFaults.key(fault, "dev.kindred."));
        var bare = new RuntimeException("y");
        bare.setStackTrace(new StackTraceElement[] {new StackTraceElement("java.util.List", "get", "List.java", 3)});
        assertEquals("java.lang.RuntimeException at java.util.List.get:3", TurnFaults.key(bare, "dev.kindred."));
    }
}
