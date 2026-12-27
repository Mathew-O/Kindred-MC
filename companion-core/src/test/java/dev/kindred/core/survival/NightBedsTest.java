package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NightBedsTest {
    private static final String WORLD = "minecraft:overworld", WHITE = "minecraft:white_bed", RED = "minecraft:red_bed";
    private static final Cell AT = new Cell(124, 31, 2);

    private static NightBeds.Bed bed(int n) { return new NightBeds.Bed(WORLD, new Cell(n, 30, 0), WHITE); }

    @Test void untilItsNotesAreReadNoBedIsKnownNotEvenOneJustNoted() {
        var beds = new NightBeds();
        beds.noted(new NightBeds.Bed(WORLD, AT, WHITE));
        assertFalse(beds.knows(WORLD, AT, WHITE));
        beds.loaded(List.of());
        assertTrue(beds.knows(WORLD, AT, WHITE));
    }

    @Test void onlyTheBedItSetDownThereInItsColourAndWorld() {
        var beds = new NightBeds();
        beds.loaded(List.of(new NightBeds.Bed(WORLD, AT, WHITE)));
        assertTrue(beds.knows(WORLD, AT, WHITE));
        assertFalse(beds.knows(WORLD, AT, RED));
        assertFalse(beds.knows(WORLD, AT.up(), WHITE));
        assertFalse(beds.knows("minecraft:the_nether", AT, WHITE));
    }

    @Test void takenUpItIsStruckOff() {
        var beds = new NightBeds();
        beds.loaded(List.of(new NightBeds.Bed(WORLD, AT, WHITE)));
        int before = beds.revision();
        beds.struck(WORLD, AT);
        assertFalse(beds.knows(WORLD, AT, WHITE));
        assertTrue(beds.revision() > before);
    }

    @Test void theOldestGoFirstWhenThereAreTooMany() {
        var beds = new NightBeds();
        beds.loaded(List.of());
        for (int n = 0; n <= NightBeds.MOST; n++) beds.noted(bed(n));
        assertEquals(NightBeds.MOST, beds.kept().size());
        assertFalse(beds.knows(WORLD, bed(0).head(), WHITE));
        assertTrue(beds.knows(WORLD, bed(NightBeds.MOST).head(), WHITE));
    }

    @Test void whatWasNotedBeforeTheReadStandsAndIsSaved() {
        var beds = new NightBeds();
        beds.noted(new NightBeds.Bed(WORLD, AT, RED));
        int before = beds.revision();
        beds.loaded(java.util.Arrays.asList(new NightBeds.Bed(WORLD, AT, WHITE), null, new NightBeds.Bed(null, AT, WHITE), bed(3)));
        assertEquals(List.of(bed(3), new NightBeds.Bed(WORLD, AT, RED)), beds.kept());
        assertTrue(beds.revision() > before);
    }

    @Test void notedAgainEachTickNothingChanges() {
        var beds = new NightBeds();
        beds.noted(bed(1));
        int once = beds.revision();
        beds.noted(bed(1));
        assertEquals(once, beds.revision());
    }
}
