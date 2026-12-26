package dev.kindred.core.construction;

import dev.kindred.core.construction.BuildSite.Cell;
import dev.kindred.core.construction.BuildSite.Kind;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In plain terms (F-22c201): the CI cabin as it stood at 36 of 222, its two open floor planks A and B each placeable only
 * from the far end of the row the player walks. The nearer of the two to its feet changes at the row's middle: so a plan
 * asked for in mid-walk, past the middle, names the other block, to be placed from where it came from.
 *
 * Technical: the oak cabin's blueprint (all 222 blocks), the 36 floor blocks its log shows placed (columns x = 0, 1, 5,
 * 6; (2..4, 0..1); (4, 0, 5), (4, 0, 6)), stone ground at y = -1 to z = 7 and none beyond; (2, 0, 6) and (3, 0, 6) given
 * up ({@code setAside}); the spots (2, 0, 7) and (3, 0, 7) shunned. The spots on the floor beside A and B are ruled out
 * by the front wall still to be built on them. {@code ConstructionPlanner.next} from feet along z = 7.
 */
class ToAndFroLayoutTest {
    @Test
    void theCabinsTwoOpenPlanksAreEachPlacedFromTheFarEndAndTheNearerChangesAtTheMiddle() {
        var cells = new HashMap<Pos, Cell>();
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 12; z++) {
            for (int y = -5; y <= 4; y++) cells.put(new Pos(x, y, z), Cell.AIR);
            if (z <= 7) cells.put(new Pos(x, -1, z), BuildTestSites.STONE);
        }
        var laid = new HashSet<Pos>();
        for (int z = 0; z <= 6; z++) for (int x : new int[] {0, 1, 5, 6}) laid.add(new Pos(x, 0, z));
        for (int x = 2; x <= 4; x++) for (int z = 0; z <= 1; z++) laid.add(new Pos(x, 0, z));
        laid.add(new Pos(4, 0, 5));
        laid.add(new Pos(4, 0, 6));
        var cabin = Houses.of(Houses.Stage.CABIN, "oak", "cobblestone");
        var items = new HashSet<String>();
        var aside = Set.of(new Pos(2, 0, 6), new Pos(3, 0, 6));
        var blocks = new ArrayList<Blueprint.Block>();
        var setAside = new ArrayList<Blueprint.Block>();
        for (var block : cabin.blocks()) {
            items.add(block.spec().block());
            if (laid.contains(block.at())) cells.put(block.at(), new Cell(Kind.SOLID, block.spec(), true));
            else (aside.contains(block.at()) ? setAside : blocks).add(block);
        }
        assertEquals(222, cabin.blocks().size());
        assertEquals(184, blocks.size(), "222 less the 36 laid and the 2 given up");
        var shunned = Set.of(new Pos(2, 0, 7), new Pos(3, 0, 7));
        Pos a = new Pos(3, 0, 5), b = new Pos(2, 0, 5), fromWest = new Pos(1, 0, 7), fromEast = new Pos(4, 0, 7);
        for (int x = 0; x <= 5; x++) {
            var step = ConstructionPlanner.next(blocks, List.of(), new BuildSite(cells), new Pos(x, 0, 7), items, Set.of(), shunned, 0, setAside);
            assertEquals(ConstructionPlanner.Kind.PLACE, step.kind(), "feet x = " + x);
            assertEquals(x <= 2 ? b : a, step.target(), "the nearer of the two, from feet x = " + x);
            assertEquals(x <= 2 ? fromEast : fromWest, step.stance(), "placed from the far end, from feet x = " + x);
        }
    }
}
