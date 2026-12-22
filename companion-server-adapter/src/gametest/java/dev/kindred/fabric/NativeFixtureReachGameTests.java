package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.List;

/**
 * The fixture reach (F-22c151): each test placed with its recorded reach round its plot left free, so that no plot is put
 * where another test keeps ground, in its own batch or across batches, the ended tests' plots included; and ground kept
 * past its recorded reach refused. The cases run in two batches: the placer goes on in the same rows from batch to batch,
 * and an ended test's plot stays standing where it was.
 */
public final class NativeFixtureReachGameTests implements FabricGameTest {
    /** This class's reaching test, as the table records it: 24 west and 12 north of its plot. */
    static final String REACHING = "nativefixturereachgametests.groundkeptwestandnorthofitsplotisreservedfromitsneighbours";

    /** The pairs among the tests placed so far where one's plot lies in the other's plot or reserved ground. */
    private static List<String> clashes() {
        var placed = FixtureReach.placedSoFar();
        List<String> found = new ArrayList<>();
        for (int i = 0; i < placed.size(); i++) {
            for (int j = i + 1; j < placed.size(); j++) {
                var a = placed.get(i);
                var b = placed.get(j);
                if (FixtureReach.overlapXZ(a.reserved(), b.plot()) || FixtureReach.overlapXZ(a.plot(), b.reserved())) {
                    found.add(a.test() + " and " + b.test());
                }
            }
        }
        return found;
    }

    /**
     * The arithmetic, with no world: a plot's reserved box with its reach round it; how far a kept box reaches outside a
     * plot; that ground within the recorded reach, or 2 past it (the placer's gap), is kept and 3 past it refused, naming
     * the side; and that boxes
     * touching at an edge do not overlap.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fixtureReachA")
    public void theReservedBoxAndTheRefusalAreTheRecordedReach(TestContext context) {
        var plot = new Box(100, 0, 200, 180, 32, 280);
        var reserved = FixtureReach.reserved(plot, new int[]{24, 3, 12, 5});
        context.assertTrue(reserved.minX == 76 && reserved.maxX == 183 && reserved.minZ == 188 && reserved.maxZ == 285
                && reserved.minY == 0 && reserved.maxY == 32, "Reserved: " + reserved);
        int[] out = FixtureReach.outside(plot, new Box(76, 0, 190, 150, 8, 290));
        context.assertTrue(out[0] == 24 && out[1] == 0 && out[2] == 10 && out[3] == 10, "Outside: " + java.util.Arrays.toString(out));
        context.assertTrue(FixtureReach.present(), "The table is on the gametest classpath");
        // The allowance is safe only while two neighbours each that far past their reservations cannot meet in the placer's
        // gap: with its 5 and 6, 2. A change to the placer's margins fails here before it can make the allowance unsafe.
        context.assertTrue(FixtureReach.PLACER_MARGIN_X == 5 && FixtureReach.PLACER_MARGIN_Z == 6 && FixtureReach.MARGIN == 2
                && 2 * FixtureReach.MARGIN < Math.min(FixtureReach.PLACER_MARGIN_X, FixtureReach.PLACER_MARGIN_Z),
                "The placer's margins " + FixtureReach.PLACER_MARGIN_X + " and " + FixtureReach.PLACER_MARGIN_Z + ", the allowance " + FixtureReach.MARGIN);
        context.assertTrue(java.util.Arrays.equals(FixtureReach.of(REACHING), new int[]{24, 0, 12, 0}), "Recorded: "
                + java.util.Arrays.toString(FixtureReach.of(REACHING)));
        context.assertTrue(FixtureReach.beyond(REACHING, plot, new Box(76, 0, 188, 120, 4, 220)) == null, "At its reach: kept");
        context.assertTrue(FixtureReach.beyond(REACHING, plot, new Box(74, 0, 186, 182, 4, 220)) == null,
                "Two past it each way, in the placer's empty gap: kept");
        String west = FixtureReach.beyond(REACHING, plot, new Box(73, 0, 200, 120, 4, 220));
        context.assertTrue(west != null && west.contains("west 27 (recorded 24)"), "Three past it west: " + west);
        String east = FixtureReach.beyond(REACHING, plot, new Box(150, 0, 200, 183, 4, 220));
        context.assertTrue(east != null && east.contains("east 3 (recorded 0)"), "Three east, none recorded: " + east);
        context.assertTrue(FixtureReach.beyond("nativefixturereachgametests.nosuchtest", plot, new Box(100, 0, 200, 180, 4, 280)) == null,
                "Inside its plot: kept, with or without an entry");
        context.assertTrue(!FixtureReach.overlapXZ(new Box(0, 0, 0, 10, 1, 10), new Box(10, 0, 0, 20, 1, 10)), "Touching at an edge: apart");
        context.assertTrue(FixtureReach.overlapXZ(new Box(0, 0, 0, 10, 1, 10), new Box(9, 5, 9, 20, 6, 20)), "One block shared: overlapping");
        context.complete();
    }

    /**
     * STAGED reach: ground kept 24 west and 12 north of its plot, as recorded, past where the placer's 5 between plots
     * would reach: placed with that much left free, no test placed before it lies there and none placed after will.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fixtureReachA")
    public void groundKeptWestAndNorthOfItsPlotIsReservedFromItsNeighbours(TestContext context) {
        BlockPos corner = context.getAbsolutePos(BlockPos.ORIGIN);
        FixtureGround.keep(context, corner.add(-24, 0, -12), corner.add(-1, 2, -1));
        context.assertTrue(clashes().isEmpty(), "No plot in another's reserved ground: " + clashes());
        context.complete();
    }

    /**
     * In a batch of its own: every test placed so far, in this batch and the batches before it (ended, their plots still
     * standing), here and in the rest of the suite, has no plot in another's reserved ground. When this class's reaching
     * test's batch ran before this one, its reserved ground is among those checked.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fixtureReachB")
    public void acrossBatchesNoPlotIsPlacedOnAnEndedTestsReservedGround(TestContext context) {
        var placed = FixtureReach.placedSoFar();
        context.assertTrue(placed.stream().anyMatch(p -> p.test().equals("nativefixturereachgametests.acrossbatchesnoplotisplacedonanendedtestsreservedground")),
                "This test was placed through the reach: " + placed.size() + " placed");
        context.assertTrue(clashes().isEmpty(), "No plot in another's reserved ground: " + clashes());
        context.complete();
    }
}
