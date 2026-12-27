package dev.kindred.fabric;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * In plain terms: already hidden from a blaze, where to go on to, still hidden, so that the blaze has a long way round.
 *
 * Technical: F-25c6i3f2. {@link #flown} is the blaze's own way in blocks from where it was last seen, up, down and across alike,
 * to every cell within {@value #FLOWN}; {@link #round} is the least of it among the places within {@value #NEAR} of a cell from
 * which the cell is seen; {@link #further} walks outward over hidden cells to the first with {@value #ROUND} or more, else to the
 * one with the most, if that is more than where it stands. Pure: the caller says what is open, hidden and seen, by what the
 * player knows.
 */
final class BlazeShadow {
    /** The way round wanted: about 73 ticks at the pace a blaze was seen to walk; it keeps an unseen target for 60. */
    static final int ROUND = 8;
    /** How far the blaze's way is followed: a cell farther is this far or more. */
    static final int FLOWN = 12;
    /** Within this of the player, across, a blaze is about to strike. */
    static final double NEAR = 2.5;
    /** The most cells walked over in one search, and the most steps of the way walked. */
    static final int CELLS = 150, STEPS = 24;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private BlazeShadow() {
    }

    /** Where to go on to, the cells of the way there in order, and the blaze's way round to it and to where it stood. */
    record Further(BlockPos cell, List<BlockPos> way, int round, int here) { }

    /** How many cells of the blaze's way one tick follows: all of it, 2,625 cells in the open, in five, and the walk over it in a sixth. */
    static final int SLICE = 525;

    /**
     * One search over several ticks: the blaze's way, {@value #SLICE} cells of it a tick, then the player's walk over it. Run for nearly the
     * first time, as it mostly is, the blaze's way alone took up to 73 ms of a tick's 50. By cells and not by the clock, so that a slow
     * server finds the cell a fast one does. Dropped when the blaze sees the player in between.
     */
    static final class Search {
        private final Map<BlockPos, Integer> flown = new HashMap<>();
        private final ArrayDeque<BlockPos> next = new ArrayDeque<>();
        private final Predicate<BlockPos> open;

        /** The blaze's way from {@code from}, where it was last seen; none of it followed yet. */
        Search(BlockPos from, Predicate<BlockPos> open) {
            this.open = open;
            flown.put(from.toImmutable(), 0);
            next.add(from.toImmutable());
        }

        /** Follows the blaze's way over at most {@code cells} more; whether all of it is followed. */
        boolean follow(int cells) {
            for (int i = 0; i < cells && !next.isEmpty(); i++) {
                BlockPos at = next.poll();
                int d = flown.get(at);
                if (d >= FLOWN) continue;
                for (var way : net.minecraft.util.math.Direction.values()) {
                    BlockPos cell = at.offset(way);
                    if (flown.containsKey(cell) || !open.test(cell)) continue;
                    flown.put(cell, d + 1);
                    next.add(cell);
                }
            }
            return next.isEmpty();
        }

        /** Then the player's walk: as {@link BlazeShadow#further}. */
        Further further(BlockPos feet, Predicate<BlockPos> shadow, BiPredicate<BlockPos, BlockPos> sees) { return BlazeShadow.further(feet, flown, shadow, sees); }

        int round(BlockPos cell, BiPredicate<BlockPos, BlockPos> sees) { return BlazeShadow.round(flown, cell, sees); }

        int cells() { return flown.size(); }
    }

    static Map<BlockPos, Integer> flown(BlockPos from, Predicate<BlockPos> open) {
        var search = new Search(from, open);
        search.follow(Integer.MAX_VALUE);
        return search.flown;
    }

    /** The blaze's way to the nearest place within {@value #NEAR} of {@code cell} that sees it, by {@code sees(place, cell)}; {@value #FLOWN} for that or more. */
    static int round(Map<BlockPos, Integer> flown, BlockPos cell, BiPredicate<BlockPos, BlockPos> sees) {
        var near = new ArrayList<Map.Entry<BlockPos, Integer>>();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = -1; y <= 2; y++) {
            if (Math.hypot(x, z) > NEAR) continue;
            BlockPos place = cell.add(x, y, z);
            Integer d = flown.get(place);
            if (d != null && d < FLOWN) near.add(Map.entry(place, d));
        }
        near.sort(Map.Entry.comparingByValue());
        for (var place : near) if (sees.test(place.getKey(), cell)) return place.getValue();
        return FLOWN;
    }

    /** Null with nowhere better than {@code feet}. {@code shadow}: a cell to walk that is hidden from where the blaze was last seen. */
    static Further further(BlockPos feet, Map<BlockPos, Integer> flown, Predicate<BlockPos> shadow, BiPredicate<BlockPos, BlockPos> sees) {
        int here = round(flown, feet, sees), most = here;
        if (here >= ROUND) return null;
        var from = new HashMap<BlockPos, BlockPos>();
        var steps = new HashMap<BlockPos, Integer>();
        var next = new ArrayDeque<BlockPos>();
        from.put(feet, feet);
        steps.put(feet, 0);
        next.add(feet);
        BlockPos best = null;
        while (!next.isEmpty() && from.size() < CELLS) {
            BlockPos at = next.poll();
            if (steps.get(at) >= STEPS) continue;
            for (int[] side : SIDES) for (int dy : new int[] {0, 1, -1}) {
                BlockPos cell = at.add(side[0], dy, side[1]);
                if (from.containsKey(cell) || !shadow.test(cell)) continue;
                from.put(cell, at);
                steps.put(cell, steps.get(at) + 1);
                int round = round(flown, cell, sees);
                if (round >= ROUND) return new Further(cell, way(from, feet, cell), round, here);
                if (round > most) {
                    most = round;
                    best = cell;
                }
                next.add(cell);
                break;
            }
        }
        return best == null ? null : new Further(best, way(from, feet, best), most, here);
    }

    /** Whether {@code feet} are in {@code cell} or jumping over it. */
    static boolean over(BlockPos cell, BlockPos feet) {
        return cell.getX() == feet.getX() && cell.getZ() == feet.getZ() && Math.abs(cell.getY() - feet.getY()) <= 2;
    }

    private static List<BlockPos> way(Map<BlockPos, BlockPos> from, BlockPos feet, BlockPos cell) {
        var way = new ArrayList<BlockPos>();
        for (BlockPos at = cell; !at.equals(feet); at = from.get(at)) way.add(0, at);
        return List.copyOf(way);
    }

    /**
     * The next cell to walk to along {@code way} from {@code feet}: the end of the straight run it is on. The walk plans its own
     * route, and given the last cell at once it could cut a corner into the blaze's sight. Null once at the end, or off the way.
     * A foot's height is not asked: at a sprint it jumps, a block over the cell it is passing.
     */
    static BlockPos next(List<BlockPos> way, BlockPos start, BlockPos feet) {
        int i = over(start, feet) ? 0 : -1;
        for (int k = 0; k < way.size(); k++) if (over(way.get(k), feet)) i = k + 1;
        if (i < 0 || i >= way.size()) return null;
        BlockPos at = way.get(i);
        int dx = at.getX() - feet.getX(), dz = at.getZ() - feet.getZ();
        while (i + 1 < way.size() && way.get(i + 1).getX() - at.getX() == dx && way.get(i + 1).getZ() - at.getZ() == dz) at = way.get(++i);
        return at;
    }
}
