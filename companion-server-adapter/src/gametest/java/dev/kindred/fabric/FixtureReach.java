package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.math.Box;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * How far each test keeps ground outside its own plot, west, east, north and south, as recorded in
 * {@value #TABLE} (F-22c151): the placement leaves that much room round the test's plot, so no other test's plot is put
 * where it keeps ground, whatever runs beside it; and ground kept beyond it fails the test at once.
 *
 * The test server places each batch's plots in rows along +x, 5 apart, and the next row 6 past the deepest plot of the
 * row before; a new batch goes on in the same rows, and an ended test's plot stays standing. Ground kept outside a plot
 * so lay on a neighbour's plot, live or ended, and which neighbour depended on what ran: Islander's island
 * ({@code NativeFutilePlanGameTests}) reached 41 back past its plot onto {@code NativeTripDownGameTests}' lake template
 * when #726 added a class, and failed. With the reach reserved, adding a class moves plots along but never onto another
 * test's ground.
 *
 * Only x and z count: plots share their heights. Ground a test keeps in another dimension is not here
 * ({@link FixtureBounds}' other-dimension boxes). A few tests keep ground at a fixed place far from any plot (the faction
 * world's spawn): those are listed as detached, and their far boxes are neither reserved nor refused. With no table on the
 * classpath (the failure corpus, which loads the gametest classes without their resources), nothing is reserved or
 * refused.
 */
public final class FixtureReach {
    /** The table, on the gametest classpath: {"reach": {test: [west, east, north, south]}, "detached": [test, ...]}. */
    static final String TABLE = "kindred_gametest/fixture-reach.json";
    /** A kept box this far or more from its plot, in x or z, is detached: at a fixed place, not ground round the plot. */
    static final int DETACHED = 10_000;
    /** The test placer's empty gap between one reserved box and the next in a row (x) and between rows (z), as it has them. */
    static final int PLACER_MARGIN_X = placerMargin("MARGIN_X"), PLACER_MARGIN_Z = placerMargin("MARGIN_Z");

    /**
     * How far past its recorded reach, each way, ground may be kept before it is refused: half the placer's narrower gap,
     * less one, so that ground this far past a reservation, even meeting a neighbour's as far past its own, lies in the gap
     * and on nothing of anyone's (with the placer's 5 and 6, 2). A chunk border that falls one block differently from run
     * to run (NativeMobGriefGameTests' floor, from 6 to 21 then less 7) moves a box by a block.
     */
    static final int MARGIN = (Math.min(PLACER_MARGIN_X, PLACER_MARGIN_Z) - 1) / 2;

    private static int placerMargin(String name) {
        try {
            var field = net.minecraft.test.TestStructurePlacer.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(null);
        } catch (ReflectiveOperationException | RuntimeException unreadable) {
            throw new IllegalStateException("The test placer's " + name + " cannot be read, so the reach's allowance cannot be: " + unreadable, unreadable);
        }
    }

    /** The Nether's scale: a block there is eight in the Overworld each way, x and z. */
    static final int NETHER_SCALE = 8;
    /** A Nether box this far or more from its plot's image there, in x or z, is detached: {@link #DETACHED} scaled. */
    static final int NETHER_DETACHED = DETACHED / NETHER_SCALE;
    /**
     * How far past its recorded span a Nether box may lie before it is refused (F-22c151a): none. The span is reserved
     * each way round the plot's image, so the box is inside it wherever its hall falls; an allowance past it would be
     * reserved as well (the reservation is the span and the allowance, scaled), and so buys nothing.
     */
    static final int NETHER_MARGIN = 0;

    private static final int[] NONE = {0, 0, 0, 0};
    private static volatile Table table;

    private record Table(boolean present, Map<String, int[]> reach, Map<String, int[]> nether, Set<String> detached,
                         Set<String> unanchored, boolean elsewhereEnforced) { }

    /** Each test's plot and its reserved box as placed, in order (for the placement's own overlap check and fixtures). */
    private static final List<Placed> PLACED = Collections.synchronizedList(new ArrayList<>());

    /** A test as placed: its plot and its plot with its reach round it. */
    public record Placed(String test, Box plot, Box reserved) { }

    private FixtureReach() { }

    private static Table table() {
        var t = table;
        if (t != null) return t;
        synchronized (FixtureReach.class) {
            if (table != null) return table;
            Map<String, int[]> reach = new HashMap<>(), nether = new HashMap<>();
            Set<String> detached = new HashSet<>(), unanchored = new HashSet<>();
            boolean present = false, enforced = false;
            try (InputStream in = FixtureReach.class.getClassLoader().getResourceAsStream(TABLE)) {
                if (in != null) {
                    present = true;
                    JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    for (var e : root.getAsJsonObject("reach").entrySet()) {
                        var a = e.getValue().getAsJsonArray();
                        reach.put(e.getKey(), new int[]{a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt()});
                    }
                    if (root.has("nether")) for (var e : root.getAsJsonObject("nether").entrySet()) {
                        var a = e.getValue().getAsJsonArray();
                        nether.put(e.getKey(), new int[]{a.get(0).getAsInt(), a.get(1).getAsInt()});
                    }
                    if (root.has("detached")) for (var d : root.getAsJsonArray("detached")) detached.add(d.getAsString());
                    if (root.has("unanchored")) for (var u : root.getAsJsonArray("unanchored")) unanchored.add(u.getAsString());
                    enforced = root.has("elsewhere_enforced") && root.get("elsewhere_enforced").getAsBoolean();
                }
            } catch (java.io.IOException | RuntimeException bad) {
                throw new IllegalStateException("The fixture reach table " + TABLE + " cannot be read: " + bad, bad);
            }
            table = new Table(present, Map.copyOf(reach), Map.copyOf(nether), Set.copyOf(detached), Set.copyOf(unanchored), enforced);
            return table;
        }
    }

    /** Whether a table was found: with none, nothing is reserved or refused. */
    public static boolean present() {
        return table().present();
    }

    /** The reach recorded for {@code test} (its template path), west, east, north and south; none recorded is 0 each way. */
    public static int[] of(String test) {
        return table().reach().getOrDefault(test, NONE).clone();
    }

    /**
     * The span recorded for {@code test}'s Nether ground, x and z, in Nether blocks: the most its box there was ever wide
     * outside its plot's image, west and east together and north and south together (F-22c151a); none recorded is 0.
     */
    public static int[] netherOf(String test) {
        var span = table().nether().get(test);
        return span == null ? new int[]{0, 0} : span.clone();
    }

    /** Whether {@code test} has a Nether span recorded, so reserved. */
    public static boolean hasNether(String test) {
        return table().nether().containsKey(test);
    }

    /**
     * Whether {@code test}'s Nether hall stands where its player or portal came out rather than round its plot's image
     * (F-22c151b): its span is only what runs have shown, so a box past it is noted, not refused; it is refused only where
     * it meets ground a test running beside it keeps there. Until its fixture anchors the hall on the image.
     */
    public static boolean unanchored(String test) {
        return table().unanchored().contains(test);
    }

    /** Whether ground refused in another dimension than the test's own fails it, or is only logged (F-22c151a). */
    public static boolean elsewhereEnforced() {
        return table().elsewhereEnforced();
    }

    /**
     * The room left free round {@code test}'s plot, west, east, north and south: its recorded reach, or, for a test with
     * Nether ground, its span and allowance and a Nether block more, scaled, where that is more (F-22c151a). Two plots so
     * spaced have Nether areas (their images with their spans round them) a whole Nether block apart at least, wherever
     * each falls in its eight ({@link #netherClearance}).
     */
    public static int[] reservation(String test) {
        int[] reach = of(test);
        var span = table().nether().get(test);
        if (span == null) return reach;
        int x = NETHER_SCALE * (span[0] + NETHER_MARGIN + 1), z = NETHER_SCALE * (span[1] + NETHER_MARGIN + 1);
        return new int[]{Math.max(reach[0], x), Math.max(reach[1], x), Math.max(reach[2], z), Math.max(reach[3], z)};
    }

    /** {@code plot}'s image in the Nether, in Nether blocks, floored (a negative eighth is the block below it). */
    public static Box netherImage(Box plot) {
        return new Box(Math.floorDiv((int) plot.minX, NETHER_SCALE), plot.minY, Math.floorDiv((int) plot.minZ, NETHER_SCALE),
                Math.floorDiv((int) plot.maxX - 1, NETHER_SCALE) + 1, plot.maxY, Math.floorDiv((int) plot.maxZ - 1, NETHER_SCALE) + 1);
    }

    /** The Nether ground {@code test} may keep with its plot at {@code plot}: its plot's image with its span round it. */
    public static Box netherArea(String test, Box plot) {
        int[] span = netherOf(test);
        int x = span[0] + NETHER_MARGIN, z = span[1] + NETHER_MARGIN;
        var image = netherImage(plot);
        return new Box(image.minX - x, image.minY, image.minZ - z, image.maxX + x, image.maxY, image.maxZ + z);
    }

    /**
     * The whole Nether blocks between the Nether areas of two neighbours each reserved as {@link #reservation} has it, the
     * first's plot ending (exclusive) at {@code end}, the second's reserved ground {@code gap} past the first's, with spans
     * {@code first} and {@code second}: the proof's arithmetic, for every residue of {@code end} in eight.
     */
    static int netherClearance(int end, int gap, int first, int second) {
        int firstReserve = NETHER_SCALE * (first + NETHER_MARGIN + 1), secondReserve = NETHER_SCALE * (second + NETHER_MARGIN + 1);
        int start = end + firstReserve + gap + secondReserve;
        int firstEast = Math.floorDiv(end - 1, NETHER_SCALE) + 1 + first + NETHER_MARGIN;
        int secondWest = Math.floorDiv(start, NETHER_SCALE) - second - NETHER_MARGIN;
        return secondWest - firstEast;
    }

    /**
     * Why {@code kept}, in another dimension than {@code test}'s own, is refused with its plot at {@code plot}, or null
     * (F-22c151a). In the End, and in the Nether {@value #NETHER_DETACHED} or more from its plot's image, it is at a fixed
     * place: refused unless the test is listed as detached (alone in its batch; whether it meets a running test's is the
     * caller's). Otherwise, in the Nether, refused past its plot's image with its recorded span round it, naming the side.
     */
    public static String beyondElsewhere(String test, boolean nether, Box plot, Box kept) {
        if (!present()) return null;
        var image = netherImage(plot);
        int[] out = outside(image, kept);
        boolean far = !nether;
        for (int side : out) if (side >= NETHER_DETACHED) far = true;
        if (far) {
            return detached(test) ? null : "Ground kept " + (nether ? "in the Nether far from its plot's image" : "in the End")
                    + ", at a fixed place, by a test not listed as detached (F-22c151a): list it in " + TABLE
                    + " (support.py reach) and run it alone in its batch";
        }
        if (unanchored(test)) return null;
        return pastSpan(test, plot, kept);
    }

    /**
     * Why {@code kept}, Nether ground near {@code test}'s plot, lies past its recorded span round the plot's image, naming
     * the sides, or null: the refusal of an anchored test, and only a note for an unanchored one (F-22c151b).
     */
    public static String pastSpan(String test, Box plot, Box kept) {
        int[] out = outside(netherImage(plot), kept);
        int[] span = netherOf(test);
        String[] names = {"west", "east", "north", "south"};
        StringBuilder over = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            int allowed = span[i / 2] + NETHER_MARGIN;
            if (out[i] > allowed) {
                if (!over.isEmpty()) over.append(", ");
                over.append(names[i]).append(' ').append(out[i]).append(" (span ").append(span[i / 2]).append(')');
            }
        }
        if (over.isEmpty()) return null;
        return "Nether ground kept beyond its recorded span round its plot's image (F-22c151a): " + over
                + " Nether blocks past the image; record it in " + TABLE + " (support.py reach) and say why in the change";
    }

    /** Whether {@code test}'s boxes kept far from its plot, at a fixed place, are allowed. */
    public static boolean detached(String test) {
        return table().detached().contains(test);
    }

    /** {@code plot} with {@code reach} round it: west and north lower the minimum, east and south raise the maximum. */
    public static Box reserved(Box plot, int[] reach) {
        return new Box(plot.minX - reach[0], plot.minY, plot.minZ - reach[2], plot.maxX + reach[1], plot.maxY, plot.maxZ + reach[3]);
    }

    /** How far {@code kept} reaches outside {@code plot}, west, east, north and south, 0 where it does not. */
    public static int[] outside(Box plot, Box kept) {
        return new int[]{
                (int) Math.max(0, plot.minX - kept.minX), (int) Math.max(0, kept.maxX - plot.maxX),
                (int) Math.max(0, plot.minZ - kept.minZ), (int) Math.max(0, kept.maxZ - plot.maxZ)};
    }

    /** Whether {@code kept} lies {@value #DETACHED} or more from {@code plot} in x or z. */
    public static boolean far(Box plot, Box kept) {
        var out = outside(plot, kept);
        for (int side : out) if (side >= DETACHED) return true;
        return false;
    }

    /**
     * Why {@code kept} is refused for {@code test} with its plot at {@code plot}, or null: the sides it reaches past its
     * recorded reach, by how many blocks. A detached test's far box is not refused.
     */
    public static String beyond(String test, Box plot, Box kept) {
        if (!present()) return null;
        if (far(plot, kept) && detached(test)) return null;
        int[] reach = of(test), out = outside(plot, kept);
        String[] names = {"west", "east", "north", "south"};
        StringBuilder over = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            if (out[i] > reach[i] + MARGIN) {
                if (!over.isEmpty()) over.append(", ");
                over.append(names[i]).append(' ').append(out[i]).append(" (recorded ").append(reach[i]).append(')');
            }
        }
        if (over.isEmpty()) return null;
        return "Ground kept beyond its recorded reach (F-22c151): " + over + ", " + MARGIN + " allowed past it; record it in " + TABLE
                + " (support.py reach) and say why in the change";
    }

    /** Whether two boxes share a block in x and z (heights apart: plots share their heights). */
    public static boolean overlapXZ(Box a, Box b) {
        return a.minX < b.maxX && b.minX < a.maxX && a.minZ < b.maxZ && b.minZ < a.maxZ;
    }

    /**
     * {@code test} placed with its plot at {@code plot}: noted, and the tests placed before it whose plot or reserved box
     * it shares, named (an empty list when none). The placement logs any it names.
     */
    public static List<String> placed(String test, Box plot) {
        var reserved = reserved(plot, reservation(test));
        List<String> clashes = new ArrayList<>();
        synchronized (PLACED) {
            for (var other : PLACED) {
                if (overlapXZ(reserved, other.plot()) || overlapXZ(plot, other.reserved())) clashes.add(other.test());
            }
            PLACED.add(new Placed(test, plot, reserved));
        }
        return clashes;
    }

    /** Every test placed so far, in order. */
    public static List<Placed> placedSoFar() {
        synchronized (PLACED) {
            return List.copyOf(PLACED);
        }
    }
}
