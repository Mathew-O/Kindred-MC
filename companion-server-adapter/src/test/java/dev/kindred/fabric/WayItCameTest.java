package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/** F-25c6p6: a spell of backing off the way it came keeps its trail as it began, until a gap, a death or another world. */
final class WayItCameTest {
    private static final String OVERWORLD = "minecraft:overworld";

    private static List<BlockPos> line(int from, int to) {
        var out = new ArrayList<BlockPos>();
        for (int x = from; x <= to; x++) out.add(new BlockPos(x, 64, 0));
        return out;
    }

    @Test
    void aSpellKeepsItsTrailAsItBeganWhileTheLiveOneTakesOnItsWalkBack() {
        var way = new WayItCame();
        var live = new ArrayList<>(line(0, 40));
        var first = way.cells(0, OVERWORLD, 0, () -> List.copyOf(live));
        assertEquals(41, first.size());
        assertFalse(way.running());
        way.stepped(0, first, OVERWORLD, 0);
        // The walk back adds its own cells to the live trail.
        for (int x = 39; x >= 30; x--) live.add(new BlockPos(x, 64, 0));
        var then = way.cells(40, OVERWORLD, 0, () -> List.copyOf(live));
        assertTrue(way.running());
        assertEquals(first, then, "the spell's copy, not the live trail");
        assertTrue(way.firstSave());
        assertFalse(way.firstSave(), "said once a spell");
    }

    @Test
    void aSpellEndsAfterItsGapAtADeathOrInAnotherWorld() {
        var way = new WayItCame();
        List<BlockPos> start = line(0, 20), later = line(0, 30);
        way.stepped(0, start, OVERWORLD, 0);
        assertEquals(later, way.cells(WayItCame.GAP + 1, OVERWORLD, 0, () -> later), "ended by its gap");
        way.stepped(200, start, OVERWORLD, 0);
        assertEquals(later, way.cells(210, OVERWORLD, 1, () -> later), "ended by a death");
        way.stepped(300, start, OVERWORLD, 1);
        assertEquals(later, way.cells(310, "minecraft:the_nether", 1, () -> later), "ended in another world");
        way.stepped(400, start, OVERWORLD, 1);
        assertEquals(start, way.cells(400 + WayItCame.GAP, OVERWORLD, 1, () -> later), "still running at its gap");
        assertTrue(way.firstSave(), "a new spell is told again");
    }
}
