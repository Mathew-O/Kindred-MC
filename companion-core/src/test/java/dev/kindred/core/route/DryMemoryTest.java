package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The dry ground a player last stood on, as its swim back reads it (M-06m3). */
class DryMemoryTest {
    private static final String OVERWORLD = "minecraft:overworld";
    private static final String NETHER = "minecraft:the_nether";
    private static final Cell SHORE = new Cell(0, 64, 0);
    private static final Cell OUT = new Cell(34, 63, 0);

    @Test
    void farOutItSwimsBackToWhereItStoodDry() {
        var memory = new DryMemory();
        memory.stoodDry(OVERWORLD, SHORE);
        assertEquals(Optional.of(SHORE), memory.swimBack(OVERWORLD, OUT));
    }

    @Test
    void anotherDimensionsCellIsNoWayBack() {
        var memory = new DryMemory();
        memory.stoodDry(OVERWORLD, SHORE);
        assertTrue(memory.swimBack(NETHER, OUT).isEmpty(), "never toward an Overworld cell from the Nether");
        memory.in(NETHER);
        assertTrue(memory.cell().isEmpty(), "a dimension change forgets it");
        assertTrue(memory.swimBack(OVERWORLD, OUT).isEmpty(), "and back in the Overworld it is gone");
    }

    @Test
    void aDeathOrARespawnForgetsIt() {
        var memory = new DryMemory();
        memory.stoodDry(OVERWORLD, SHORE);
        memory.forget();
        assertTrue(memory.swimBack(OVERWORLD, OUT).isEmpty(), "never toward a pre-death cell");
    }

    @Test
    void beyondTheBoundOrThereAlreadyNoSwimBack() {
        var memory = new DryMemory();
        memory.stoodDry(OVERWORLD, SHORE);
        assertTrue(memory.swimBack(OVERWORLD, new Cell(DryMemory.BOUND + 1, 64, 0)).isEmpty(), "beyond the bound");
        assertTrue(memory.swimBack(OVERWORLD, new Cell(2, 64, 0)).isEmpty(), "there already");
    }

    @Test
    void aSwimBackThatFailedOrLeftItNoNearerGivesTheCellUpUntilItStandsDryAgain() {
        var memory = new DryMemory();
        memory.stoodDry(OVERWORLD, SHORE);
        assertTrue(memory.swimBack(OVERWORLD, OUT).isPresent());
        memory.setOut(OVERWORLD, OUT);
        assertTrue(memory.swimBack(OVERWORLD, new Cell(20, 63, 0)).isPresent(), "nearer: on");
        memory.setOut(OVERWORLD, new Cell(20, 63, 0));
        memory.swimOver();
        assertTrue(memory.swimBack(OVERWORLD, new Cell(20, 63, 0)).isEmpty(), "no nearer: given up");
        assertTrue(memory.swimBack(OVERWORLD, new Cell(10, 63, 0)).isEmpty(), "given up stays given up");
        memory.stoodDry(OVERWORLD, new Cell(1, 64, 0));
        assertTrue(memory.swimBack(OVERWORLD, OUT).isPresent(), "standing dry again: a new cell");
        memory.setOut(OVERWORLD, OUT);
        memory.swimFailed();
        assertTrue(memory.swimBack(OVERWORLD, new Cell(10, 63, 0)).isEmpty(), "a failed swim gives it up");
    }

    /**
     * M-06m3a: a plan asked again before its swim back is dispatched offers the cell again. In the shipped configuration's
     * runs the goal planned the swim back, then planned again within the second from the same cell, and the cell was given
     * up on an offer that never swam: five plans, no swim.
     */
    @Test
    void anOfferNotYetDispatchedIsOfferedAgainFromTheSameCell() {
        var memory = new DryMemory();
        memory.stoodDry(OVERWORLD, SHORE);
        for (int plan = 0; plan < 5; plan++) {
            assertEquals(Optional.of(SHORE), memory.swimBack(OVERWORLD, OUT), "plan " + plan + " before any swim: still offered");
        }
        memory.setOut(OVERWORLD, OUT);
        memory.swimOver();
        assertTrue(memory.swimBack(OVERWORLD, OUT).isEmpty(), "set out, and no nearer since: given up, as before");
    }

    /**
     * F-25c4if: asked again while its swim is under way, the player where it set out from or carried back a little, the cell stays the one to swim to. 31102026 Kindred of e40c21 had its shore given up so within the second it
     * set out, twice.
     */
    @Test
    void askedAgainOnItsSwimTheCellIsKeptAndSaidOnce() {
        var memory = new DryMemory();
        memory.stoodDry(OVERWORLD, SHORE);
        memory.setOut(OVERWORLD, OUT);
        assertFalse(memory.keptOn(), "nothing asked yet");
        for (int plan = 0; plan < 5; plan++) assertEquals(Optional.of(SHORE), memory.swimBack(OVERWORLD, new Cell(34 + plan, 63, 0)), "plan " + plan);
        assertTrue(memory.keptOn());
        assertTrue(memory.swimBack(OVERWORLD, OUT).isPresent());
        assertFalse(memory.keptOn(), "once a swim");
        memory.swimOver();
        assertTrue(memory.swimBack(OVERWORLD, OUT).isEmpty(), "over, and no nearer than it set out: given up, so that it cannot loop");
    }

    @Test
    void eachEndOfASwimTakesItBack() {
        for (int end = 0; end < 4; end++) {
            var memory = new DryMemory();
            memory.stoodDry(OVERWORLD, SHORE);
            memory.setOut(OVERWORLD, OUT);
            switch (end) {
                case 0 -> memory.swimOver(); // Done, cut for a mob, refused as it began, another task in its place.
                case 1 -> memory.swimFailed();
                case 2 -> { memory.forget(); memory.stoodDry(OVERWORLD, SHORE); } // Dead.
                default -> { memory.in(NETHER); memory.in(OVERWORLD); memory.stoodDry(OVERWORLD, SHORE); }
            }
            memory.swimBack(OVERWORLD, OUT);
            assertFalse(memory.keptOn(), "end " + end + ": no swim under way");
            assertEquals(end >= 2, memory.swimBack(OVERWORLD, OUT).isPresent(), "end " + end);
        }
    }

    @Test
    void theNextSwimFromNearerIsUnderWayAnew() {
        var memory = new DryMemory();
        memory.stoodDry(OVERWORLD, SHORE);
        memory.setOut(OVERWORLD, OUT);
        memory.swimOver();
        Cell nearer = new Cell(20, 63, 0);
        assertTrue(memory.swimBack(OVERWORLD, nearer).isPresent());
        memory.setOut(OVERWORLD, nearer);
        assertTrue(memory.swimBack(OVERWORLD, nearer).isPresent());
        assertTrue(memory.keptOn());
    }
}
