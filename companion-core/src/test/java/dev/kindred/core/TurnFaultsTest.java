package dev.kindred.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TurnFaultsTest {
    @Test
    void eachKindIsToldWithItsStackOnceThenAtMostOnceAMinute() {
        var faults = new TurnFaults();
        var first = faults.note("a", 0);
        assertTrue(first.firstOfKind() && first.tell() && first.counted());
        assertEquals(1, first.ofKind());
        var again = faults.note("a", 40);
        assertFalse(again.firstOfKind());
        assertFalse(again.tell(), "told again only a minute after");
        assertEquals(2, again.ofKind());
        var minuteOn = faults.note("a", TurnFaults.WINDOW);
        assertTrue(minuteOn.tell() && !minuteOn.firstOfKind());
        assertEquals(3, minuteOn.ofKind());
        assertTrue(faults.note("b", TurnFaults.WINDOW + 40).firstOfKind());
        assertEquals(4, faults.total());
    }

    @Test
    void atMostOneIsCountedASecond() {
        var faults = new TurnFaults();
        assertTrue(faults.note("a", 0).counted());
        for (long t = 1; t < TurnFaults.SPACING; t++) assertFalse(faults.note("a", t).counted());
        var other = faults.note("b", 5);
        assertFalse(other.counted());
        assertTrue(other.firstOfKind() && other.tell(), "a new kind is told even uncounted");
        assertEquals(1, faults.total());
        var everyTick = new TurnFaults();
        for (long t = 0; t < 4 * TurnFaults.SPACING; t++) assertFalse(everyTick.note("a", t).block(), "four seconds of a fault every tick are four counts");
        assertTrue(everyTick.note("a", 4 * TurnFaults.SPACING).block(), "the fifth second's is the fifth");
    }

    @Test
    void fiveCountedWithinAMinuteBlockFourDoNot() {
        var faults = new TurnFaults();
        for (int i = 0; i < 4; i++) assertFalse(faults.note("k" + i, i * 100L).block());
        assertTrue(faults.note("k4", 400).block(), "the fifth within the minute, of any kind");
    }

    @Test
    void faultsOlderThanAMinuteNoLongerCount() {
        var faults = new TurnFaults();
        for (int i = 0; i < 4; i++) faults.note("x", i * TurnFaults.SPACING);
        var late = faults.note("x", 3 * TurnFaults.SPACING + TurnFaults.WINDOW);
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
