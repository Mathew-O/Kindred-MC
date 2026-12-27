package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: with a hoglin after it behind blaze cover, it seals itself in only when it has the blocks and they can
 * all be set with a quarter to spare before the hoglin is on it; otherwise it does what it does for a hoglin. When the
 * blaze sees in as it opens its seal, it opens the foot's block at once or puts the head's back; it opens another side
 * than the one it put back, else that one again.
 *
 * Technical: F-25c6p9 commit 1, the seal alone (the climb taken out after count 4).
 */
class HoglinUnderFireTest {
    @Test
    void sealsOnlyWithTheTimeAndTheBlocks() {
        // 16 off: on it in 70 ticks; 8 cells take 48, and 70 is more than a quarter over 48.
        assertEquals(HoglinUnderFire.Way.SEAL, HoglinUnderFire.choose(8, 64, 16).way());
        // 14 off: on it in 60 ticks, just a quarter over 48.
        assertEquals(HoglinUnderFire.Way.SEAL, HoglinUnderFire.choose(8, 64, 14).way());
        // 12 off: on it in 50 ticks: time for 48, but not a quarter to spare.
        var tight = HoglinUnderFire.choose(8, 64, 12);
        assertEquals(HoglinUnderFire.Way.DEFEND, tight.way());
        assertTrue(tight.why().contains("too little room"));
        // 7.2 off (HURT's): on it in 26 ticks; the seal's 48 do not fit.
        assertEquals(HoglinUnderFire.Way.DEFEND, HoglinUnderFire.choose(8, 64, 7.2).way());
    }

    @Test
    void withTooFewBlocksOrNothingOpenWhatItDoesForAHoglin() {
        assertEquals("5 blocks for 6 cells", HoglinUnderFire.choose(6, 5, 30).why());
        assertEquals(HoglinUnderFire.Way.DEFEND, HoglinUnderFire.choose(6, 0, 30).way());
        assertEquals("nothing open to seal", HoglinUnderFire.choose(0, 64, 30).why());
    }

    @Test
    void theBlazeSeenDuringTheLookOutOpensTheFootOrPutsTheHeadBack() {
        // Cobblestone with a stone pickaxe (hardness 2, speed 4): 15 ticks, opened at once.
        assertEquals(15, HoglinUnderFire.breakTicks(2, 4, true));
        assertEquals(HoglinUnderFire.Seen.OPEN_FOOT, HoglinUnderFire.onBlazeSeen(15, false));
        // Cobblestone by hand (speed 1, no harvest): 200 ticks, put back.
        assertEquals(200, HoglinUnderFire.breakTicks(2, 1, false));
        assertEquals(HoglinUnderFire.Seen.RECLOSE, HoglinUnderFire.onBlazeSeen(200, false));
        // Put back once already: out whatever it sees.
        assertEquals(HoglinUnderFire.Seen.OPEN_FOOT, HoglinUnderFire.onBlazeSeen(200, true));
        assertEquals(HoglinUnderFire.Seen.OPEN_FOOT, HoglinUnderFire.onBlazeSeen(40, false));
    }

    @Test
    void aSealOpensAnotherSideThanTheOnePutBackElseThatOneAgain() {
        assertEquals("west", HoglinUnderFire.sideToOpen(java.util.List.of("east", "west"), "east"));
        assertEquals("east", HoglinUnderFire.sideToOpen(java.util.List.of("east", "west"), null));
        // The side put back is its only one (the others natural wall): that one again, never none.
        assertEquals("east", HoglinUnderFire.sideToOpen(java.util.List.of("east"), "east"));
        assertEquals(null, HoglinUnderFire.sideToOpen(java.util.List.<String>of(), "east"));
    }

    @Test
    void theHoglinsArrivalIsItsDistanceLessItsStrikeAtItsPace() {
        assertEquals(20, HoglinUnderFire.arrives(6));
        assertEquals(0, HoglinUnderFire.arrives(1.5));
    }

    @Test
    void aSealBegunAgainWhereItWasTakesAlongItsLastSealsStandingCells() {
        var feet = new net.minecraft.util.math.BlockPos(0, 64, 0);
        var last = java.util.List.of(feet.east(), feet.east().up(), feet.west(), feet.west().up(), feet.north(), feet.north().up());
        java.util.Set<net.minecraft.util.math.BlockPos> broken = java.util.Set.of(feet.east().up(), feet.east());
        java.util.function.Predicate<net.minecraft.util.math.BlockPos> standing = cell -> !broken.contains(cell);
        // The same column: those still standing, not the side it opened.
        assertEquals(java.util.List.of(feet.west(), feet.west().up(), feet.north(), feet.north().up()), HoglinUnderFire.carried(last, feet, feet, standing));
        // A step up or down is the same column.
        assertEquals(4, HoglinUnderFire.carried(last, feet, feet.up(), standing).size());
        // Another column, two steps off, or no last seal: none.
        assertTrue(HoglinUnderFire.carried(last, feet, feet.east(), standing).isEmpty());
        assertTrue(HoglinUnderFire.carried(last, feet, feet.up(2), standing).isEmpty());
        assertTrue(HoglinUnderFire.carried(last, null, feet, standing).isEmpty());
        assertTrue(HoglinUnderFire.carried(java.util.List.of(), feet, feet, standing).isEmpty());
    }
}
