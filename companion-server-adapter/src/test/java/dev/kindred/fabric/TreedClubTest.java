package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TreedClubTest {
    @Test
    void oneOfThreePickaxesIsStruckWith() {
        // e40c16 B's 505 Sol: three stone pickaxes (3.0 each, the hand 1.0).
        assertEquals(0, TreedClub.choose(List.of(new TreedClub.Tool(0, 3.0, 10, true), new TreedClub.Tool(2, 3.0, 131, true), new TreedClub.Tool(8, 3.0, 131, true))));
    }

    @Test
    void itsLastPickaxeWornLowIsNotAClub() {
        assertEquals(-1, TreedClub.choose(List.of(new TreedClub.Tool(0, 3.0, 59, false))));
    }

    @Test
    void itsLastPickaxeWithSixtyUsesLeftIs() {
        assertEquals(0, TreedClub.choose(List.of(new TreedClub.Tool(0, 3.0, 60, false))));
    }

    @Test
    void theNextToolWhenTheHardestIsItsLastWornLow() {
        // An iron pickaxe, the last, worn to 20; a stone shovel with another held.
        assertEquals(4, TreedClub.choose(List.of(new TreedClub.Tool(1, 4.0, 20, false), new TreedClub.Tool(4, 2.5, 50, true))));
    }

    @Test
    void nothingBetterThanTheHandIsTheHand() {
        assertEquals(-1, TreedClub.choose(List.of(new TreedClub.Tool(3, 1.0, 59, true))));
        assertEquals(-1, TreedClub.choose(List.of()));
    }
}
