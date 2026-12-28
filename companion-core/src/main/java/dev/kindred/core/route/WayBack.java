package dev.kindred.core.route;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * In plain terms: a player that walked down into the ground can walk out again the way it came, without going round
 * every loop it made on the way: this finds that shortest way out, using only places the player has stood in.
 *
 * Technical: pure (F-25c6k16). The way in is the cells stood in, oldest first. Two of them are joined where the player
 * went from one straight to the other, or where they are one step apart (one across, at most one up or down). The way
 * back is the cheapest path over those joins from the last cell to the first. A join whose climb is steeper than a step
 * for each block across (a drop on the way in) can seldom be walked up: it costs {@value #DROP} more, so any other way
 * is taken first. Joins named as closed are not used.
 */
public final class WayBack {
    /** What a drop on the way in, taken back up, costs more than its length. */
    static final int DROP = 64;

    /** A join between two cells of the way in, either way along. */
    public record Join(Cell from, Cell to) { }

    /** What bore a player in a cell of its way in: ground under its feet, or water or a ladder, where it can rise straight up. */
    public enum Footing { GROUND, HELD }

    /** A rise along a way too steep to walk: from the cell stood in at {@code at} along it, {@code up} blocks to the next. */
    public record Rise(int at, int up) { }

    private record Seen(Cell cell, int cost) { }

    private WayBack() { }

    /** The way from the last cell of {@code wayIn} back to its first, both in it; empty when the closed joins cut it off. */
    public static List<Cell> shortest(List<Cell> wayIn, Collection<Join> closed) {
        if (wayIn.isEmpty()) return List.of();
        Cell start = wayIn.getLast(), goal = wayIn.getFirst();
        var shut = new HashSet<>(closed);
        Map<Cell, Set<Cell>> went = new HashMap<>();
        for (int i = 0; i < wayIn.size(); i++) {
            var from = went.computeIfAbsent(wayIn.get(i), c -> new HashSet<>());
            if (i > 0) from.add(wayIn.get(i - 1));
            if (i + 1 < wayIn.size()) from.add(wayIn.get(i + 1));
        }
        Map<Cell, Integer> cost = new HashMap<>();
        Map<Cell, Cell> before = new HashMap<>();
        var next = new PriorityQueue<Seen>((a, b) -> Integer.compare(a.cost(), b.cost()));
        cost.put(start, 0);
        next.add(new Seen(start, 0));
        while (!next.isEmpty()) {
            Seen at = next.poll();
            if (at.cost() > cost.get(at.cell())) continue;
            if (at.cell().equals(goal)) break;
            for (Cell to : went.get(at.cell())) relax(at, to, shut, cost, before, next);
            for (Side side : Side.values()) {
                if (side == Side.UP || side == Side.DOWN) continue;
                for (int dy = -1; dy <= 1; dy++) {
                    Cell to = at.cell().offset(side).add(0, dy, 0);
                    if (went.containsKey(to)) relax(at, to, shut, cost, before, next);
                }
            }
        }
        if (!cost.containsKey(goal)) return List.of();
        var way = new ArrayList<Cell>();
        for (Cell cell = goal; cell != null; cell = before.get(cell)) way.add(cell);
        return List.copyOf(way.reversed());
    }

    /**
     * The first rise along {@code way} that cannot be walked: from one cell it stood on ground in to the next such cell, more
     * blocks up than across, as where it dropped off a ledge or dug the floor out from under itself. Cells it only fell
     * through ({@code footing} has none for them) are passed over; a rise from or to one that held it is none. Null: none.
     */
    public static Rise tooSteep(List<Cell> way, Map<Cell, Footing> footing) {
        int last = -1;
        for (int i = 0; i < way.size(); i++) {
            Footing here = footing.get(way.get(i));
            if (here == null) continue;
            if (last >= 0 && here == Footing.GROUND && footing.get(way.get(last)) == Footing.GROUND) {
                Cell from = way.get(last), to = way.get(i);
                int up = to.y() - from.y();
                if (up > Math.abs(to.x() - from.x()) + Math.abs(to.z() - from.z())) return new Rise(last, up);
            }
            last = i;
        }
        return null;
    }

    /** The deepest a step down of a way may be for a walk down it (F-25c6k50). */
    public static final int STEP_DOWN = 3;

    /**
     * The first fall along {@code way} too deep to walk down: where the cell it fell from is, with the next it stood on ground in more than {@link #STEP_DOWN} lower, and more than a step for each
     * block across; -1 with none. Into water, or down a ladder, is none.
     */
    public static int tooDeep(List<Cell> way, Map<Cell, Footing> footing) {
        int last = -1;
        for (int i = 0; i < way.size(); i++) {
            Footing here = footing.get(way.get(i));
            if (here == null) continue;
            if (last >= 0 && here == Footing.GROUND) {
                Cell from = way.get(last), to = way.get(i);
                int down = from.y() - to.y();
                if (down > STEP_DOWN && down > Math.abs(to.x() - from.x()) + Math.abs(to.z() - from.z())) return last;
            }
            last = i;
        }
        return -1;
    }

    private static void relax(Seen at, Cell to, Set<Join> shut, Map<Cell, Integer> cost, Map<Cell, Cell> before, PriorityQueue<Seen> next) {
        if (shut.contains(new Join(at.cell(), to)) || shut.contains(new Join(to, at.cell()))) return;
        int along = at.cost() + length(at.cell(), to);
        if (along >= cost.getOrDefault(to, Integer.MAX_VALUE)) return;
        cost.put(to, along);
        before.put(to, at.cell());
        next.add(new Seen(to, along));
    }

    private static int length(Cell from, Cell to) {
        int across = Math.abs(to.x() - from.x()) + Math.abs(to.z() - from.z()), up = to.y() - from.y();
        return Math.max(1, Math.max(across, Math.abs(up))) + (up > across ? DROP : 0);
    }

    /**
     * A few throwaway routes over a small made-up way in, asked for once off the server's thread as it starts: Java compiles
     * the search then, not in the tick a player first needs it (the longest real way in took some 60 ms on a first call, 6 to
     * 10 ms after this, 1.5 ms once in use).
     */
    public static void warm() {
        var wayIn = new ArrayList<Cell>();
        for (int i = 0; i < 64; i++) wayIn.add(new Cell(i, i % 3 == 0 ? 1 : 0, 0));
        for (int i = 0; i < 20; i++) shortest(wayIn, List.of());
    }

    /**
     * Where along {@code way} the player at {@code feet} is: the cell furthest along within {@code reach} of it, or -1 when
     * it stands by none.
     */
    public static int along(List<Cell> way, Cell feet, double reach) {
        for (int i = way.size() - 1; i >= 0; i--) if (way.get(i).squaredDistance(feet) <= reach * reach) return i;
        return -1;
    }
}
