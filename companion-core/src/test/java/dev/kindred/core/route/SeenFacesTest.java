package dev.kindred.core.route;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeenFacesTest {
    private static final Cell AT = new Cell(1, 2, 3);

    private static SeenFaces.Choice<String> chosen(String inSight, String... faces) { return SeenFaces.choose(List.of(faces), inSight::contains).orElseThrow(); }

    @Test
    void theFirstFaceInSightIsTakenAndWithNoneTheFirstOfAll() {
        assertEquals(new SeenFaces.Choice<>("down", null), chosen("down up", "down", "up", "north"), "in sight, the first stays");
        assertEquals(new SeenFaces.Choice<>("north", "down"), chosen("north west", "down", "up", "north", "west"), "the first of those in sight");
        assertEquals(new SeenFaces.Choice<>("down", null), chosen("", "down", "up"), "none in sight: as before");
        assertEquals(Optional.empty(), SeenFaces.choose(List.of(), face -> true));
    }

    @Test
    void aFaceIsLookedAtOnlyUntilOneIsInSight() {
        int[] looks = {0};
        SeenFaces.choose(List.of("down", "up", "north"), face -> ++looks[0] > 0);
        assertEquals(1, looks[0]);
    }

    @Test
    void itsLineComesOnceAKindAndOnlyForAnotherFace() {
        var faces = new SeenFaces<String>();
        faces.offered(AT, new SeenFaces.Choice<>("up", null));
        assertEquals(Optional.empty(), faces.begun(AT, "up", "Seal"));
        faces.offered(AT, new SeenFaces.Choice<>("up", "down"));
        assertEquals(Optional.empty(), faces.begun(AT, "north", "Seal"), "another's own side");
        assertEquals(Optional.of(new SeenFaces.Choice<>("up", "down")), faces.begun(AT, "up", "Seal"));
        assertEquals(Optional.empty(), faces.begun(AT, "up", "Seal"));
        assertTrue(faces.begun(AT, "up", "Take cover").isPresent());
    }

    @Test
    void whatBecameOfThemIsSummed() {
        var faces = new SeenFaces<String>();
        for (int x = 0; x < 6; x++) {
            Cell cell = new Cell(x, 0, 0);
            faces.offered(cell, new SeenFaces.Choice<>("up", "down"));
            faces.begun(cell, "up", "Seal");
            if (x == 5) faces.brokenOff();
            faces.ended(cell, x != 0, x != 1, 10); // The first refused, the second set elsewhere, the last broken off.
        }
        faces.opened(new Cell(2, 0, 0));
        faces.look(109, cell -> Optional.of(false));
        faces.look(110, cell -> Optional.of(cell.x() != 3)); // The fourth gone; the third was opened by its own hand.
        assertEquals("5 blocks set against a face in sight in place of one it couldn't see: 1 refused, 1 set elsewhere than asked, 1 gone 100 ticks later", faces.sums("Iron").orElseThrow());
        assertEquals(Optional.empty(), faces.sums("Iron"));
        assertEquals(Optional.empty(), faces.sums("Wood"), "none since");
    }
}
