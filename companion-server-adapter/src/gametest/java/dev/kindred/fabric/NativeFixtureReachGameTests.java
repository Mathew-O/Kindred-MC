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
    /** This class's Nether test, as the table records it: a span of 6 in x and 4 in z round its plot's image. */
    /** A hall the table lists as unanchored (F-22c151b): its stronghold walk's, where its player came out. */
    static final String UNANCHORED = "nativestrongholdgametests.withtherodsandnopearlcomingitcomeshomeandhuntsthemthere";
    static final String NETHERING = "nativefixturereachgametests.netherkeptwithinitsspanroundtheplotsimageisreserved";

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
                // Their Nether areas, where both keep Nether ground: apart, with the placer's rows (F-22c151a).
                if (FixtureReach.hasNether(a.test()) && FixtureReach.hasNether(b.test())
                        && FixtureReach.overlapXZ(FixtureReach.netherArea(a.test(), a.plot()).expand(1, 0, 1), FixtureReach.netherArea(b.test(), b.plot()))) {
                    found.add(a.test() + " and " + b.test() + " in the Nether");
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
     * The Nether arithmetic, with no world (F-22c151a): a plot's image there floored, a negative eighth the block below;
     * two neighbours reserved by their spans have Nether areas a whole block apart at least, wherever the first plot ends
     * in its eight, either sign, near the origin or the placer's farthest, in a row (x) or across rows (z); and Nether
     * ground within the span round the image kept, a block past it refused, naming the side; at a fixed place, refused
     * unless detached.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fixtureReachA")
    public void theNetherAreaIsTheSpanRoundThePlotsImageAndNeighboursStayApart(TestContext context) {
        context.assertTrue(FixtureReach.NETHER_SCALE == 8 && FixtureReach.NETHER_MARGIN == 0 && FixtureReach.NETHER_DETACHED == 1250,
                "Scale, allowance, detached: " + FixtureReach.NETHER_SCALE + ", " + FixtureReach.NETHER_MARGIN + ", " + FixtureReach.NETHER_DETACHED);
        var image = FixtureReach.netherImage(new Box(-9, 0, -16, 8, 32, 1));
        context.assertTrue(image.minX == -2 && image.maxX == 1 && image.minZ == -2 && image.maxZ == 1, "Image floored: " + image);
        int least = Integer.MAX_VALUE;
        String where = "";
        for (int base : new int[]{0, -14_999_992, 14_999_992, -64, 64}) {
            for (int end = base - 24; end <= base + 24; end++) {
                for (int gap : new int[]{FixtureReach.PLACER_MARGIN_X, FixtureReach.PLACER_MARGIN_Z}) {
                    for (int first : new int[]{0, 1, 6, 7, 82}) for (int second : new int[]{0, 1, 6, 7, 82}) {
                        int clear = FixtureReach.netherClearance(end, gap, first, second);
                        if (clear < least) {
                            least = clear;
                            where = "end " + end + ", gap " + gap + ", spans " + first + " and " + second;
                        }
                    }
                }
            }
        }
        context.assertTrue(least >= 1, "Neighbours' Nether areas at least a block apart: " + least + " at " + where);
        int[] reserve = FixtureReach.reservation(NETHERING);
        context.assertTrue(java.util.Arrays.equals(FixtureReach.netherOf(NETHERING), new int[]{6, 4})
                && java.util.Arrays.equals(reserve, new int[]{56, 56, 40, 40}), "Recorded span and reservation: "
                + java.util.Arrays.toString(FixtureReach.netherOf(NETHERING)) + ", " + java.util.Arrays.toString(reserve));
        var plot = new Box(-100, 0, 200, -60, 32, 240);
        // Its image: x -13 to -8 (exclusive), z 25 to 30.
        context.assertTrue(FixtureReach.beyondElsewhere(NETHERING, true, plot, new Box(-19, 100, 21, -2, 108, 34)) == null,
                "At its span each way: kept");
        String west = FixtureReach.beyondElsewhere(NETHERING, true, plot, new Box(-20, 100, 25, -13, 108, 30));
        context.assertTrue(west != null && west.contains("west 7 (span 6)"), "A block past its span west: " + west);
        String south = FixtureReach.beyondElsewhere(NETHERING, true, plot, new Box(-13, 100, 25, -8, 108, 35));
        context.assertTrue(south != null && south.contains("south 5 (span 4)"), "A block past its span south: " + south);
        String none = FixtureReach.beyondElsewhere("nativefixturereachgametests.nosuchtest", true, plot, new Box(-14, 100, 25, -8, 108, 30));
        context.assertTrue(none != null && none.contains("west 1 (span 0)"), "Past its image with no span recorded: " + none);
        String far = FixtureReach.beyondElsewhere(NETHERING, true, plot, new Box(5000, 100, 25, 5010, 108, 30));
        context.assertTrue(far != null && far.contains("not listed as detached"), "Far off, not detached: " + far);
        String end = FixtureReach.beyondElsewhere(NETHERING, false, plot, new Box(0, 60, 0, 5, 65, 5));
        context.assertTrue(end != null && end.contains("in the End"), "In the End, not detached: " + end);
        // An unanchored hall (F-22c151b) past its span: noted, not refused (the overlap with a running test is FixtureBounds').
        context.assertTrue(FixtureReach.unanchored(UNANCHORED) && !FixtureReach.unanchored(NETHERING), "Unanchored as the table has it");
        var pastIt = new Box(-13 - FixtureReach.netherOf(UNANCHORED)[0] - 5, 100, 25, -13, 108, 30);
        context.assertTrue(FixtureReach.beyondElsewhere(UNANCHORED, true, plot, pastIt) == null
                && FixtureReach.pastSpan(UNANCHORED, plot, pastIt) != null, "Unanchored, five past its span west: noted, not refused");
        context.complete();
    }

    /**
     * STAGED Nether ground: a box in the Nether at its recorded span west and north of its plot's image, and to its east
     * and south edges (F-22c151a): within its Nether area, kept; and its plot placed with the span reserved, scaled.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fixtureReachA")
    public void netherKeptWithinItsSpanRoundThePlotsImageIsReserved(TestContext context) {
        var nether = context.getWorld().getServer().getWorld(net.minecraft.world.World.NETHER);
        var image = FixtureReach.netherImage(context.getTestBox());
        BlockPos min = new BlockPos((int) image.minX - 6, 120, (int) image.minZ - 4);
        BlockPos max = new BlockPos((int) image.maxX - 1, 121, (int) image.maxZ - 1);
        FixtureGround.keep(context, nether, min, max);
        context.assertTrue(FixtureReach.beyondElsewhere(NETHERING, true, context.getTestBox(),
                new Box(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1)) == null, "Within its span: kept");
        context.assertTrue(clashes().isEmpty(), "No plot in another's reserved ground: " + clashes());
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
