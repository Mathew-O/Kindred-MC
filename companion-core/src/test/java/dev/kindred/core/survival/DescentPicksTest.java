package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DescentPicksTest {
    @Test
    void theSealedScenesFortySevenDownWearsOutOneOfTwoStonePicks() {
        assertEquals(144, DescentPicks.breaks(47));
        assertEquals(1, DescentPicks.wornOut(List.of(131, 131), 144));
        // So the trip counts one pick, short of the crossing's two, until it makes a spare.
        assertEquals(1, DescentPicks.counted(2, List.of(131, 131), 47));
        assertEquals(2, DescentPicks.counted(3, List.of(131, 131, 131), 47));
    }

    @Test
    void ironPicksOrAShallowDescentWearNothingOut() {
        assertEquals(0, DescentPicks.wornOut(List.of(250, 250), DescentPicks.breaks(47)));
        assertEquals(0, DescentPicks.wornOut(List.of(131, 131), DescentPicks.breaks(8)));
        assertEquals(0, DescentPicks.breaks(0));
        assertEquals(2, DescentPicks.counted(2, List.of(131, 131), 0));
    }

    @Test
    void aWornPickIsUsedUpFirstSoAsManyAsCouldWearOutAreCounted() {
        // 20 uses left on one: it and the next 131 both go in 151, not in 144.
        assertEquals(2, DescentPicks.wornOut(List.of(131, 20, 131), 151));
        assertEquals(1, DescentPicks.wornOut(List.of(131, 20, 131), 144));
        assertEquals(1, DescentPicks.wornOut(List.of(144), 144));
        assertEquals(0, DescentPicks.wornOut(List.of(145), 144));
    }
}
