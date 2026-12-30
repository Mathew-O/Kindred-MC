package dev.kindred.core.route;

import dev.kindred.core.tactics.MobSenses;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * In plain terms: finds a walking route for an AI player through the world as it really is: walking, stepping
 * up, dropping a few blocks or swimming, but never into lava, fire or other harmful blocks. It only looks at
 * parts of the world that are loaded, and never changes anything.
 *
 * Technical: Bounded A* over standing positions for a player-sized body, over a {@link Terrain}'s per-cell facts. It
 * only asks about loaded cells the body could see by walking there; it never edits the world. Moves: walk (including
 * diagonals without corner cutting), step up one block with a jump, drop up to three blocks (further into water),
 * swim, and, when asked, jump a gap of one or two blocks. Lava, fire and other damaging blocks are never entered, and
 * positions beside lava cost extra. The server adapter's navigator wraps it over the live world.
 */
public final class Navigator {
    public static final int DEFAULT_MAX_NODES = 6_000;
    public static final int MAX_SAFE_DROP = 3;
    public static final int MAX_WATER_DROP = 12;
    /**
     * The deepest deliberate drop, taken only with a water bucket ready to break it (E-07d): forty blocks down a fall
     * is about two blocks a tick, inside the 2.8 blocks a tick at which the ground is surely in reach for a tick.
     */
    public static final int MAX_CLUTCH_DROP = 40;
    /** Extra cost per block, beside a mob, of a route that would rather not be noticed. */
    public static final double DANGER_WEIGHT = 10;
    /** What a step through a portal cell costs a route not going through it. */
    public static final double PORTAL_COST = 500;
    /** The cells it crosses a roof of slabs or stairs by, at most this many. */
    static final int LOW_STANDS = 16;

    /** A route: the cells walked in turn, whether it reaches the goal, and how many positions the search expanded. */
    public record Path(List<Cell> nodes, boolean complete, int expanded) {
        public Cell end() { return nodes.isEmpty() ? null : nodes.getLast(); }
    }

    /**
     * What a slantwise step past a floor that burns costs over its own length (F-25c6n27): dearer than any way round up to this many blocks
     * longer, and still open where there is none. A body going slantwise has its middle over the corner of the block it passes.
     */
    public static final double PAST_FIRE_COST = 8;

    /** One move from a stand: where it ends, and what it costs. */
    public record Move(Cell to, double cost) { }

    /** A mob to keep clear of: where it is, how it senses, and whether it can see the player now. */
    public record Danger(double x, double y, double z, MobSenses.Profile profile, boolean seen) { }

    private final Terrain terrain;
    /**
     * What one search has worked out, so each test is made once: a search asks the same few hundred cells about many
     * times over. A navigator lives for one search or one tick, so nothing here goes stale.
     */
    private int shores;
    private final CellMemo passables = new CellMemo(), standables = new CellMemo(), costs = new CellMemo(), leaves = new CellMemo(), drops = new CellMemo();
    private final int maxDrop;
    private List<Danger> dangers = List.of();
    /** An extra cost for each block of the route at a place, as its atlas weighs a night's danger there (F-30); none by default. */
    private ToDoubleFunction<Cell> shun;
    /** Where an unfinished route may end, when not just anywhere it can stand (E-49); null for anywhere. */
    private Predicate<Cell> endable;
    /** The deepest drop a route may take, below {@link #maxDrop}'s floor of {@link #MAX_SAFE_DROP}; none by default. */
    private int fallCap = Integer.MAX_VALUE;
    /** The widest gap a route may jump; 0 for none. */
    private int gapJump;
    /** Jumps over a gap not to be planned (F-25c6n9): from and to. */
    private java.util.function.BiPredicate<Cell, Cell> refusedJump = (from, to) -> false;

    /** A navigator over the terrain that drops the body no further than is safe. */
    public Navigator(Terrain terrain) {
        this(terrain, MAX_SAFE_DROP);
    }

    /**
     * With a larger {@code maxDrop}, routes may include one deliberate fall that costs some health, or, past twelve
     * blocks, one broken with water (callers allow that only with a water bucket ready).
     */
    public Navigator(Terrain terrain, int maxDrop) {
        this.terrain = terrain;
        this.maxDrop = Math.clamp(maxDrop, MAX_SAFE_DROP, MAX_CLUTCH_DROP);
    }

    /** The terrain it reads. */
    public Terrain terrain() { return terrain; }

    /**
     * The stands of a walk meant to go through a portal (F-25c6q1), empty for any other walk: free of {@link #PORTAL_COST}
     * there alone. Every stand of the one portal it means to enter (F-25c6j7), not the goal's own only.
     */
    private Set<Cell> entering = Set.of();
    /** How many stands of one portal are taken for its own: the widest a portal's inside may be. */
    static final int PORTAL_WIDTH = 21;

    /** Whether a floor that burns whoever stands on it upright (magma) may be crossed, for {@link #overHotFloor}. */
    private boolean overHotFloor;

    /**
     * A walk off hot ground (F-25c6n15): a floor of magma is one it may cross, crouched, on the way to one that does not burn. Never where it ends: {@link
     * #coolStand}. Fire is not crossed, nor lava.
     */
    public Navigator overHotFloor() {
        overHotFloor = true;
        standables.clear();
        costs.clear();
        return this;
    }

    /** A stand whose floor does not burn: where a walk off hot ground ends (F-25c6n15). */
    public boolean coolStand(Cell feet) {
        return standable(feet) && !terrain.scorches(feet.x(), feet.y() - 1, feet.z());
    }

    /**
     * A walk that means to enter a portal, standing at {@code feet} in it (F-25c6q1): that stand and those beside it in the
     * same portal ({@link #portalStands}) are free of {@link #PORTAL_COST}; every other portal's cells still cost it, so the walk does not end in another portal or cross
     * one on the way. Priced at the goal too, the search spent all its positions on the open ground round the portal before
     * the goal a step away, and the walk in was "no walkable route". And priced at the portal's own other stand (F-25c6j7),
     * a player whose one way to its goal's stand was past that one was refused beside its open portal for 158 minutes.
     */
    public Navigator entering(Cell feet) {
        this.entering = portalStands(feet);
        costs.clear();
        return this;
    }

    /**
     * The stands of the portal that {@code feet} stands in: it, and the portal's own cells beside it at its level, one after
     * another (F-25c6j7). Just {@code feet} where it stands in none.
     */
    public Set<Cell> portalStands(Cell feet) {
        var stands = new LinkedHashSet<Cell>();
        stands.add(feet);
        var next = new ArrayDeque<Cell>(stands);
        while (!next.isEmpty() && stands.size() < PORTAL_WIDTH) {
            Cell at = next.poll();
            for (Cell beside : List.of(new Cell(at.x() + 1, at.y(), at.z()), new Cell(at.x() - 1, at.y(), at.z()),
                    new Cell(at.x(), at.y(), at.z() + 1), new Cell(at.x(), at.y(), at.z() - 1))) {
                if (loaded(beside) && terrain.portal(beside.x(), beside.y(), beside.z()) && stands.add(beside)) next.add(beside);
            }
        }
        return stands;
    }

    /** Routes priced dearer through places it has been hurt or killed (F-30): {@code cost} is the extra for each block there. */
    public Navigator shunning(ToDoubleFunction<Cell> cost) {
        this.shun = cost;
        costs.clear();
        return this;
    }

    /** Routes priced to keep out of these mobs' notice: dearer the nearer they pass (F-10g). */
    public Navigator avoiding(List<Danger> dangers) {
        this.dangers = List.copyOf(dangers);
        costs.clear();
        return this;
    }

    /** What a step within one block of an open drop costs over its own length in the Nether, and one within two (F-25c6n45): no way gets longer than one and a half times by it. */
    public static final double BY_DROP = 0.5, NEAR_DROP = 0.25;
    private boolean dropsPriced;
    /** What each block of the last {@link #moves} costs more for a drop beside where they begin; the search adds it. */
    private double dropPrice;

    /**
     * Routes that keep two blocks off an open drop where that is little longer (F-25c6n45). On a fortress's deck, five wide over the lava sea, the way went along the
     * outermost row, and a blow there was the player's death.
     */
    public Navigator pricingDrops() {
        dropsPriced = true;
        return this;
    }

    /** How near a body standing at {@code feet} is to an open drop deeper than a safe one, or to lava as far down: 1 within one block, 2 within two, 0 not within two. A wall between is no harm. */
    public int dropBeside(Cell feet) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if ((dx != 0 || dz != 0) && harmUnder(feet.add(dx, 0, dz))) return 1;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) == 2 && clear(feet.add(dx / 2, 0, dz / 2)) && harmUnder(feet.add(dx, 0, dz))) return 2;
        }
        return 0;
    }

    /** Whether {@code cell}, at a stander's feet, is open over a drop deeper than a safe one, or over lava as far down (F-25c6n45). */
    public boolean openDrop(Cell cell) { return harmUnder(cell); }

    /** The same navigator, ending an unfinished route only where {@code where} allows. */
    public Navigator endingOnly(Predicate<Cell> where) {
        endable = where;
        return this;
    }

    /**
     * The same navigator, its routes taking no drop deeper than {@code blocks}, nor into water deeper: one it can step
     * back up from, when that is wanted (M-01a: leading an animal, which must follow it back up).
     */
    public Navigator fallingAtMost(int blocks) {
        if (blocks < 0) throw new IllegalArgumentException("A fall is 0 blocks or more");
        fallCap = blocks;
        return this;
    }

    /**
     * The same navigator, now jumping gaps up to {@code blocks} wide (1 or 2) as a player does (MOVEMENT): straight across
     * to ground at the same level, with head room for the jump and nothing harmful below the gap. Only a walk that can
     * make the jump asks for it (a two-block gap needs a sprint); other plans keep to the ground.
     */
    public Navigator jumpingGaps(int blocks) {
        if (blocks < 0 || blocks > 2) throw new IllegalArgumentException("A gap jump is 0 to 2 blocks");
        gapJump = blocks;
        return this;
    }

    /** The same navigator, now not jumping a gap from one stand to another that {@code refused} says so of (F-25c6n9). */
    public Navigator refusingJumps(java.util.function.BiPredicate<Cell, Cell> refused) {
        refusedJump = refused;
        return this;
    }

    /**
     * Forgets which cells it has found a body passes through or stands in, for a terrain whose answer to
     * {@link Terrain#passThrough} has just changed (the adapter's, when closed doors start to count as a way through).
     */
    public void forgetPassage() {
        passables.clear();
        standables.clear();
        leaves.clear();
        drops.clear();
    }

    /**
     * Searches from {@code start} (feet position) toward {@code target}. A node satisfying {@code goal} ends the
     * search; otherwise the path to the explored node closest to the target is returned as incomplete.
     */
    public Path find(Cell start, Cell target, Predicate<Cell> goal, int maxNodes, int maxHorizontalRadius) {
        Cell origin = start;
        if (!standable(origin) && !swimmable(origin)) {
            // A body mid-jump or on a slab edge: search from the block below if that is where it really stands.
            if (standable(origin.down())) {
                origin = origin.down();
            } else {
                // On something lower than a full block that no route starts from (its bed, woken on it): from the
                // cell beside it it would step off into. Woken on its bed in its cabin, every walk out of it was "no
                // walkable route", and its scaffold outside was never taken down (suite run 33).
                for (Side side : Side.HORIZONTAL) {
                    Cell off = origin.offset(side);
                    Cell stand = standable(off) ? off : standable(off.down()) ? off.down() : null;
                    if (stand != null) {
                        origin = stand;
                        break;
                    }
                }
            }
        }
        // A goal no move ends in (F-22c74): a drop under a pocket one high, in a cell two high with stone over the pocket,
        // that no step, drop or jump gets into. Searched in full, the 6,000 positions over the open ground above went
        // before it said so, for 18 of 26 refused pickups. Asked by the same moves the search makes; when no cell near it
        // has one that ends in it, only a short search is made, for the nearest it can come.
        if (!origin.equals(target) && !goal.test(origin) && !enterable(target, goal)) maxNodes = Math.min(maxNodes, UNENTERABLE_NODES);
        record Node(Cell pos, double g, double f) { }
        var open = new PriorityQueue<Node>((a, b) -> Double.compare(a.f(), b.f()));
        Map<Cell, Double> best = new HashMap<>();
        Map<Cell, Cell> parent = new HashMap<>();
        if (!standable(origin) && !swimmable(origin) && lowStand(origin)) {
            // On a roof of slabs or stairs, every cell beside it another: across them to the nearest stand, those cells
            // kept at the head of the route, walked in turn. From the slab's cell, which is no stand, the search went no
            // further, and a cabin's builder on its roof found "no walkable route" eight times in a row, and the cabin
            // stopped eight blocks short (#78's CI, run 42556777789) (F-22c35).
            Cell stand = acrossLowStands(origin, parent);
            if (stand != null) origin = stand;
        }
        open.add(new Node(origin, 0, heuristic(origin, target)));
        best.put(origin, 0.0);
        Cell closest = origin;
        double closestH = heuristic(origin, target);
        int expanded = 0;
        while (!open.isEmpty() && expanded < maxNodes) {
            Node current = open.poll();
            if (current.g() > best.getOrDefault(current.pos(), Double.MAX_VALUE)) continue;
            expanded++;
            if (goal.test(current.pos())) return new Path(trace(parent, current.pos()), true, expanded);
            double h = heuristic(current.pos(), target);
            if (h < closestH && (endable == null || endable.test(current.pos()))) {
                closestH = h;
                closest = current.pos();
            }
            for (Move move : moves(current.pos())) {
                if (Math.abs(move.to().x() - start.x()) > maxHorizontalRadius
                        || Math.abs(move.to().z() - start.z()) > maxHorizontalRadius) continue;
                double g = current.g() + move.cost();
                if (dropPrice > 0) g += dropPrice * Math.max(Math.abs(move.to().x() - current.pos().x()), Math.abs(move.to().z() - current.pos().z()));
                if (g < best.getOrDefault(move.to(), Double.MAX_VALUE)) {
                    best.put(move.to(), g);
                    parent.put(move.to(), current.pos());
                    open.add(new Node(move.to(), g, g + heuristic(move.to(), target)));
                }
            }
        }
        return new Path(trace(parent, closest), false, expanded);
    }

    /** The search's positions for a goal no move ends in: enough for the nearest it can come, no more (F-22c74). */
    static final int UNENTERABLE_NODES = 512;
    /** How far round its target a goal must lie, all of it, for {@link #enterable} to judge it. */
    private static final int GOAL_BOX = 3;

    /**
     * Whether some move the search makes ends in the goal round {@code target}: a stand or water within a step, a jump or
     * a drop of it whose own moves reach a cell the goal takes. Only a goal that lies wholly within {@value #GOAL_BOX}
     * of its target, no cell of the box's edge in it, is judged; any wider goal is enterable to it. A necessary condition
     * only: a goal it says is enterable may still be out of the search's reach.
     */
    public boolean enterable(Cell target, Predicate<Cell> goal) {
        var cells = new java.util.HashSet<Cell>();
        for (int dx = -GOAL_BOX; dx <= GOAL_BOX; dx++) for (int dy = -GOAL_BOX; dy <= GOAL_BOX; dy++) for (int dz = -GOAL_BOX; dz <= GOAL_BOX; dz++) {
            Cell c = target.add(dx, dy, dz);
            if (!goal.test(c)) continue;
            if (Math.abs(dx) == GOAL_BOX || Math.abs(dy) == GOAL_BOX || Math.abs(dz) == GOAL_BOX || !loaded(c)) return true;
            if (standable(c) || swimmable(c)) cells.add(c);
        }
        if (cells.isEmpty()) return true;
        int reach = Math.max(1, gapJump + 1);
        int drop = Math.min(fallCap, Math.max(MAX_WATER_DROP, maxDrop));
        for (int dx = -GOAL_BOX - reach; dx <= GOAL_BOX + reach; dx++) for (int dz = -GOAL_BOX - reach; dz <= GOAL_BOX + reach; dz++) {
            for (int dy = -GOAL_BOX - 1; dy <= GOAL_BOX + drop; dy++) {
                Cell from = target.add(dx, dy, dz);
                if (cells.contains(from) || !loaded(from) || !standable(from) && !swimmable(from)) continue;
                for (Move move : moves(from)) if (cells.contains(move.to())) return true;
            }
        }
        return false;
    }

    /**
     * A cell a body stands in on the lower half of a block, as on a bottom slab or a bottom stair, with room above it: no
     * stand to the search, which wants a full block's top under an empty cell.
     */
    public boolean lowStand(Cell cell) {
        if (!loaded(cell) || !passable(cell.up()) || !passable(cell.up(2))) return false;
        if (terrain.harms(cell.x(), cell.y(), cell.z())) return false;
        return terrain.bottomHalf(cell.x(), cell.y(), cell.z());
    }

    /**
     * The nearest stand beside a run of low stands from {@code from}, a step up or down or level, found across at most
     * {@link #LOW_STANDS} of them; the cells crossed go into {@code parent}, so the route traced back from it begins at
     * {@code from}. Null when there is none.
     */
    private Cell acrossLowStands(Cell from, Map<Cell, Cell> parent) {
        var queue = new java.util.ArrayDeque<Cell>();
        var seen = new HashMap<Cell, Cell>();
        queue.add(from);
        seen.put(from, null);
        while (!queue.isEmpty() && seen.size() <= LOW_STANDS) {
            Cell at = queue.poll();
            for (Side side : Side.HORIZONTAL) {
                Cell off = at.offset(side);
                if (seen.containsKey(off) || !loaded(off)) continue;
                Cell stand = standable(off) ? off : standable(off.up()) ? off.up() : standable(off.down()) ? off.down() : null;
                if (stand != null) {
                    parent.put(stand, at);
                    for (Cell cell = at; seen.get(cell) != null; cell = seen.get(cell)) parent.put(cell, seen.get(cell));
                    return stand;
                }
                if (lowStand(off)) {
                    seen.put(off, at);
                    queue.add(off);
                }
            }
        }
        return null;
    }

    private static double heuristic(Cell a, Cell b) {
        double dx = a.x() - b.x(), dy = a.y() - b.y(), dz = a.z() - b.z();
        return Math.sqrt(dx * dx + dz * dz) + Math.abs(dy) * 0.8;
    }

    private static List<Cell> trace(Map<Cell, Cell> parent, Cell end) {
        var path = new ArrayList<Cell>();
        for (Cell at = end; at != null; at = parent.get(at)) path.add(at);
        Collections.reverse(path);
        return path;
    }

    private static final Side[] SIDES = Side.values();

    private static final int[][] HORIZONTAL = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    /** Every move a body standing at the given spot can make next, with what each costs. */
    public List<Move> moves(Cell from) {
        var moves = new ArrayList<Move>(12);
        boolean inWater = swimmable(from);
        double price = 0; // For the steps off this cell, by what is beside it (F-25c6n45): what the look for steps finds anyway, and one look more on each open side.
        int stands = 0; // Which of its four sides are stands, by x + 1 or z + 4 (F-25c6n27): the straight steps come first and have asked.
        for (int[] d : HORIZONTAL) {
            boolean diagonal = d[0] != 0 && d[1] != 0;
            Cell flat = from.add(d[0], 0, d[1]);
            if (!loaded(flat)) continue;
            if (diagonal && (!clear(from.add(d[0], 0, 0)) || !clear(from.add(0, 0, d[1])))) continue;
            // An open door's leaf along a side is not crossed (E-71b1a): round a corner, both ways past it, as with the
            // corner cutting above; straight, at feet and head, and a step up's jump at the height above as well.
            if (diagonal ? !crosses(from, d[0], 0, 0, 1) || !crosses(from.add(d[0], 0, 0), 0, d[1], 0, 1)
                    || !crosses(from, 0, d[1], 0, 1) || !crosses(from.add(0, 0, d[1]), d[0], 0, 0, 1)
                    : !crosses(from, d[0], d[1], 0, 1)) continue;
            double base = diagonal ? 1.414 : 1.0;
            boolean clear = clear(flat), stand = clear && standable(flat);
            if (stand && !diagonal) stands |= 1 << (d[0] != 0 ? d[0] + 1 : d[1] + 4);
            if (dropsPriced && price < BY_DROP && clear) {
                if (!stand && droppedOff(flat)) price = BY_DROP;
                else if (stand && !diagonal && price == 0 && open(flat.x() + d[0], flat.y() - 1, flat.z() + d[1]) && droppedOff(flat.add(d[0], 0, d[1]))) price = NEAR_DROP;
            }
            if (stand || clear && swimmable(flat)) {
                // A side that is a stand has no floor that burns, and needs no second look: every search asks this of every slant.
                boolean pastFire = diagonal && !overHotFloor && ((stands & 1 << d[0] + 1) == 0 && burningFloor(from.add(d[0], 0, 0))
                        || (stands & 1 << d[1] + 4) == 0 && burningFloor(from.add(0, 0, d[1])));
                moves.add(new Move(flat, base * terrainCost(flat) + (pastFire ? PAST_FIRE_COST : 0)));
                continue;
            }
            if (diagonal) continue;
            // Step up: the next block is an obstacle we can jump onto, with headroom above both positions.
            Cell up = flat.up();
            if (clear(up) && (standable(up) || swimmable(up)) && passable(from.up(2)) && !hazard(flat) && crosses(from, d[0], d[1], 2, 2)) {
                moves.add(new Move(up, 2.0 * terrainCost(up)));
                continue;
            }
            // Drop: walk off an edge onto ground (or water) a few blocks below.
            if (clear(flat)) {
                int limit = Math.min(fallCap, inWater ? 1 : Math.max(MAX_WATER_DROP, maxDrop));
                for (int k = 1; k <= limit; k++) {
                    Cell landing = flat.down(k);
                    if (!loaded(landing)) break;
                    if (swimmable(landing) && clear(landing)) {
                        moves.add(new Move(landing, base + k * 0.3 + 2.0));
                        break;
                    }
                    if (!passable(landing)) break;
                    if (standable(landing) && passable(landing.up())) {
                        if (k <= maxDrop) moves.add(new Move(landing, base + k * 0.5 + (k > MAX_SAFE_DROP ? 20 : 0)));
                        break;
                    }
                }
            }
            // A gap jumped (MOVEMENT): no floor under the next block, ground at the same level one or two blocks past it,
            // head room all the way for the jump's arc, and nothing harmful below to fall into on a missed landing.
            if (gapJump > 0 && clear(flat) && !standable(flat) && !swimmable(flat) && !inWater && passable(from.up(2))) {
                for (int span = 2; span <= gapJump + 1; span++) {
                    Cell over = from.add(d[0] * (span - 1), 0, d[1] * (span - 1));
                    if (!loaded(over) || !clear(over) || standable(over) || swimmable(over) || !passable(over.up(2)) || hazard(over.down())) break;
                    Cell land = from.add(d[0] * span, 0, d[1] * span);
                    if (!loaded(land)) break;
                    if (clear(land) && standable(land) && !hazard(land) && passable(land.up(2))) {
                        if (refusedJump.test(from, land)) break;
                        moves.add(new Move(land, (span == 2 ? 3.0 : 5.0) * terrainCost(land)));
                        break;
                    }
                }
            }
        }
        if (inWater) {
            Cell up = from.up();
            if (clear(up) && (swimmable(up) || standable(up))) moves.add(new Move(up, 2.0));
            Cell down = from.down();
            if (loaded(down) && swimmable(down) && clear(down)) moves.add(new Move(down, 6.0));
        }
        dropPrice = price;
        return moves;
    }

    /**
     * Nearest dry place to stand around {@code from}, searched in growing square rings so the first ring with a
     * match gives the closest shore. Used to leave deep water before breath runs out.
     */
    public Optional<Cell> nearestDryStand(Cell from, int radius, int vertical) { return nearestDryStand(from, radius, vertical, vertical); }

    /** The same, at most {@code up} over {@code from} and {@code down} under it (F-25c4eo5). */
    public Optional<Cell> nearestDryStand(Cell from, int radius, int up, int down) {
        for (int ring = 1; ring <= radius; ring++) {
            Cell best = null;
            double bestDistance = Double.MAX_VALUE;
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.abs(dx) != ring && Math.abs(dz) != ring) continue;
                    for (int dy = -down; dy <= up; dy++) {
                        Cell feet = from.add(dx, dy, dz);
                        if (!standable(feet) || !dry(feet) || !dry(feet.down())) continue;
                        double distance = feet.squaredDistance(from);
                        if (distance < bestDistance) {
                            bestDistance = distance;
                            best = feet;
                        }
                    }
                }
            }
            if (best != null) return Optional.of(best);
        }
        return Optional.empty();
    }

    /**
     * The nearest dry ground the body can actually get to from {@code from}, swimming if it must, passing over dry
     * ground {@code allowed} refuses: the search follows routes, so dry ground behind a ceiling or across a wall, however
     * close, is passed over.
     */
    /** The positions the last {@link #nearestReachableDryStand} search expanded, for the cost line's count (M-06k9). */
    private int lastDryStandExpanded;

    /** The positions the last {@link #nearestReachableDryStand} search expanded; 0 before any. */
    public int lastDryStandExpanded() { return lastDryStandExpanded; }

    /** The way the last {@link #nearestReachableDryStand} search went, to the stand it found or the nearest it came; empty before any (F-25c4eo5). */
    private List<Cell> lastDryStandWay = List.of();
    public List<Cell> lastDryStandWay() { return lastDryStandWay; }

    public Optional<Cell> nearestReachableDryStand(Cell from, int maxNodes, int maxHorizontalRadius, Predicate<Cell> allowed) {
        Path path = find(from, from, feet -> standable(feet) && dry(feet) && dry(feet.down()) && allowed.test(feet),
                maxNodes, maxHorizontalRadius);
        lastDryStandExpanded = path.expanded();
        lastDryStandWay = path.nodes();
        return path.complete() && !path.nodes().isEmpty() ? Optional.of(path.nodes().getLast()) : Optional.empty();
    }

    private boolean dry(Cell cell) {
        return terrain.fluid(cell.x(), cell.y(), cell.z()) == Terrain.Fluid.NONE;
    }

    /**
     * Whether a body may walk into the cell ahead: standable or swimmable, a wall or one-block step up, or a drop no
     * deeper than {@link #MAX_SAFE_DROP}, and never lava or fire, there or under it. Direct steering (a fight chase, a
     * knockback taken) checks this where it does not follow a planned route.
     */
    /**
     * Whether a push along {@code yawDegrees} (Minecraft's: 0 toward +z, 90 toward -x) for up to {@code reach} blocks, a
     * hit's knockback, would leave a body standing at x, y, z on safe ground: no hazard, lava or drop beyond what is safe on
     * the way, or a wall that stops it first. Sampled every half block from 0.6 out, its own cell passed over.
     */
    public boolean safeKnockback(double x, double y, double z, double yawDegrees, double reach) {
        double radians = Math.toRadians(yawDegrees);
        double sx = -Math.sin(radians), sz = Math.cos(radians);
        int fx = (int) Math.floor(x), fy = (int) Math.floor(y + 0.2), fz = (int) Math.floor(z);
        for (double r = 0.6; r <= reach + 0.01; r += 0.5) {
            int ax = (int) Math.floor(x + sx * r), az = (int) Math.floor(z + sz * r);
            if (ax == fx && az == fz) continue;
            Cell cell = new Cell(ax, fy, az);
            if (!clear(cell)) return !hazard(cell.up()); // A wall stops the push.
            if (!safeToEnter(cell)) return false;
        }
        return true;
    }

    /**
     * How far along {@code yawDegrees} the first lava is that a push that way would carry a body at x, y, z into, up to
     * {@code reach}, or infinite: in the cells it goes through, under them, or under an open drop no deeper than a safe one. A wall
     * ends the push (E-07e4). Sampled as {@link #safeKnockback} is.
     */
    public double lavaAlong(double x, double y, double z, double yawDegrees, double reach) {
        return lavaAlong(x, y, z, yawDegrees, reach, false);
    }

    /**
     * As {@link #lavaAlong(double, double, double, double, double)}; with {@code drops}, an open drop deeper than a safe one counts as lava too (F-25c6n32). In
     * the Nether that is what mostly lies under one, and what is down there can't be seen from beside its edge.
     */
    public double lavaAlong(double x, double y, double z, double yawDegrees, double reach, boolean drops) {
        double radians = Math.toRadians(yawDegrees);
        double sx = -Math.sin(radians), sz = Math.cos(radians);
        int fy = (int) Math.floor(y + 0.2);
        for (double r = 0.6; r <= reach + 0.01; r += 0.5) {
            Cell cell = new Cell((int) Math.floor(x + sx * r), fy, (int) Math.floor(z + sz * r));
            if (lava(cell)) return r;
            if (!clear(cell)) return Double.POSITIVE_INFINITY;
            boolean open = true;
            for (int k = 1; open && k <= MAX_SAFE_DROP + 1; k++) {
                if (lava(cell.down(k))) return r;
                open = passable(cell.down(k));
            }
            if (drops && open && loaded(cell.down(MAX_SAFE_DROP + 1))) return r;
        }
        return Double.POSITIVE_INFINITY;
    }

    /**
     * As {@link #lavaAlong(double, double, double, double, double, boolean)}, for a body thrown that way (F-25c6n32): a wall it comes against stops it across the
     * wall and not along it. On a ledge with walls at its sides a blow at a slant took the player along one and off the open end. After its half blocks it looks once more at
     * {@code reach} itself (F-25c6n42): a jump's blow carries 3.3, the last half block is at 3.1, and between the two a player jumped and was thrown off.
     */
    public double lavaThrown(double x, double y, double z, double yawDegrees, double reach, boolean drops) {
        double radians = Math.toRadians(yawDegrees), sx = -Math.sin(radians), sz = Math.cos(radians);
        int fy = (int) Math.floor(y + 0.2);
        for (double r = 0, step = 0.6; r + 0.01 < reach; step = 0.5) {
            step = Math.min(step, reach - r);
            r += step;
            double nx = x + sx * step, nz = z + sz * step;
            if (!thrownInto(nx, fy, nz)) {
                boolean alongX = thrownInto(nx, fy, z), alongZ = thrownInto(x, fy, nz);
                if (!alongX && !alongZ) return Double.POSITIVE_INFINITY;
                if (alongX) nz = z;
                else nx = x;
            }
            x = nx;
            z = nz;
            Cell cell = new Cell((int) Math.floor(x), fy, (int) Math.floor(z));
            if (lava(cell)) return r;
            boolean open = true;
            for (int k = 1; open && k <= MAX_SAFE_DROP + 1; k++) {
                if (lava(cell.down(k))) return r;
                open = passable(cell.down(k));
            }
            if (drops && open && loaded(cell.down(MAX_SAFE_DROP + 1))) return r;
        }
        return Double.POSITIVE_INFINITY;
    }

    /**
     * Whether a hop along {@code yawDegrees} from x, y, z, carrying a body {@code width} wide up to {@code reach}, comes down with no lava and no drop deeper than a
     * safe one under any side of it (F-25c6n40): looked along as {@link #lavaThrown} is, a wall stopping it across and not along, on its own level and on the one a hop gets it up to; from there a drop of three
     * is one of four, and taken as deep.
     */
    public boolean hopLandsSafe(double x, double y, double z, double yawDegrees, double width, double reach) {
        double half = width / 2 - 0.02, near = width / 2 + HOP_DRIFT; // Pressed to a wall, its side is on the wall's face and not in it.
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            if (harmUnder(new Cell((int) Math.floor(x + a * near), (int) Math.floor(y + 0.2), (int) Math.floor(z + b * near)))) return false;
            for (int up = 0; up <= 1; up++) {
                if (lavaThrown(x + a * half, y + up, z + b * half, yawDegrees, reach, true) < Double.POSITIVE_INFINITY) return false;
            }
        }
        return true;
    }

    /** How far to its side a body drifts in a hop straight at a wall: 0.1 to 0.3 in the recorded fights (F-25c6n40). */
    private static final double HOP_DRIFT = 0.3;

    /** {@link #harmUnder}, kept for the search: the stands round a drop each ask it of the same cells (F-25c6n45). */
    private boolean droppedOff(Cell cell) {
        long key = cell.asLong();
        double known = drops.get(key, 0);
        if (known == 0) drops.put(key, known = harmUnder(cell) ? 1 : 2);
        return known == 1;
    }

    /** Lava in {@code cell} or under it no deeper than a safe drop, or an open drop deeper than that; a wall is no harm. */
    private boolean harmUnder(Cell cell) {
        if (lava(cell)) return true;
        if (!clear(cell)) return false;
        for (int k = 1; k <= MAX_SAFE_DROP + 1; k++) {
            if (lava(cell.down(k))) return true;
            if (!passable(cell.down(k))) return false;
        }
        return loaded(cell.down(MAX_SAFE_DROP + 1));
    }

    private boolean thrownInto(double x, int y, double z) {
        Cell cell = new Cell((int) Math.floor(x), y, (int) Math.floor(z));
        return lava(cell) || clear(cell);
    }

    /**
     * Whether a body {@code width} wide at x, y, z, moved by {@code step} along {@code yawDegrees}, would touch lava at its feet or its head that it does not
     * touch now (F-25c6n32): along each axis by itself too, as a body pressed to a wall slides along it. {@link #safeToEnter} asks for its middle's cell only.
     */
    public boolean wades(double x, double y, double z, double yawDegrees, double width, double step) {
        double radians = Math.toRadians(yawDegrees), sx = -Math.sin(radians) * step, sz = Math.cos(radians) * step;
        return touches(x + sx, y, z + sz, width, x, z) || touches(x + sx, y, z, width, x, z) || touches(x, y, z + sz, width, x, z);
    }

    private boolean touches(double x, double y, double z, double width, double nowX, double nowZ) {
        double half = width / 2;
        int fy = (int) Math.floor(y + 0.01);
        for (int cx = (int) Math.floor(x - half); cx <= (int) Math.floor(x + half); cx++) for (int cz = (int) Math.floor(z - half); cz <= (int) Math.floor(z + half); cz++) {
            boolean now = cx + 1 > nowX - half && cx < nowX + half && cz + 1 > nowZ - half && cz < nowZ + half;
            if (!now && (lava(new Cell(cx, fy, cz)) || lava(new Cell(cx, fy + 1, cz)))) return true;
        }
        return false;
    }

    private boolean lava(Cell cell) {
        return loaded(cell) && terrain.fluid(cell.x(), cell.y(), cell.z()) == Terrain.Fluid.LAVA;
    }

    /**
     * Whether a body on the ground at x, y, z stands by its toes only (F-25c6n46): the cell its middle is in has no floor, but lava or a drop deeper than a safe one. A body is wider than
     * a point and stands so up to 0.3 past a block's edge. Water to fall in, a floor within a safe drop and a floor that burns are none of it. Nor is
     * lava it is in already: on the floor of a shallow pool it is to walk out by whatever way it finds.
     */
    public boolean byItsToes(double x, double y, double z) {
        Cell feet = new Cell((int) Math.floor(x), (int) Math.floor(y + 0.2), (int) Math.floor(z));
        return !lava(feet) && harmUnder(feet) && !standable(feet) && !safeToEnter(feet);
    }

    /** Whether {@code ahead} is where a body that stands {@link #byItsToes by its toes} at x, z may step: another cell than the one its middle is in, with a floor to stand on (F-25c6n46). */
    public boolean offItsToes(double x, double z, Cell ahead) {
        return (ahead.x() != (int) Math.floor(x) || ahead.z() != (int) Math.floor(z)) && standable(ahead);
    }

    public boolean safeToEnter(Cell ahead) {
        if (hazard(ahead) || hazard(ahead.down())) return false;
        if (standable(ahead) || swimmable(ahead)) return true;
        if (!clear(ahead)) return !hazard(ahead.up()); // A wall or a step up: collision, not a fall.
        for (int k = 1; k <= MAX_SAFE_DROP; k++) {
            Cell landing = ahead.down(k);
            if (swimmable(landing)) return true;
            if (!passable(landing)) return false; // Lava below is not passable either.
            if (standable(landing)) return true;
        }
        return false;
    }

    /**
     * Whether a body crosses from a cell to the one beside it (a block along x or along z), at each height from
     * {@code lo} to {@code hi} above it: no leaf along the side between them, in the one it leaves or the one it enters.
     * A cell's leaf is {@link Terrain#leaf}: an open door's, whose cell a body passes through but not across its leaf.
     */
    private boolean crosses(Cell from, int dx, int dz, int lo, int hi) {
        Side out = dx > 0 ? Side.EAST : dx < 0 ? Side.WEST : dz > 0 ? Side.SOUTH : Side.NORTH;
        Side in = out.clockwise().clockwise();
        Cell to = from.add(dx, 0, dz);
        for (int k = lo; k <= hi; k++) {
            if (leaf(from.up(k)) == out || leaf(to.up(k)) == in) return false;
        }
        return true;
    }

    /** The side a leaf lies along in a cell, remembered as the passable cells are; none for a cell not loaded. */
    private Side leaf(Cell pos) {
        long key = pos.asLong();
        double known = leaves.get(key, 0);
        if (known == 0) {
            Side side = loaded(pos) ? terrain.leaf(pos.x(), pos.y(), pos.z()) : null;
            leaves.put(key, known = side == null ? 1 : side.ordinal() + 2);
        }
        return known == 1 ? null : SIDES[(int) known - 2];
    }

    /** Feet and head positions are both free of collision and hazards. */
    public boolean clear(Cell feet) {
        return passable(feet) && passable(feet.up());
    }

    /** {@link #passable} of a cell most likely asked before, without a cell made for it: every step of a search asks. */
    private boolean open(int x, int y, int z) {
        double known = passables.get(Cell.asLong(x, y, z), 0);
        return known == 0 ? passable(new Cell(x, y, z)) : known == 1;
    }

    /** No collision box (or only a thin one like a carpet) and nothing that hurts or traps. */
    public boolean passable(Cell pos) {
        long key = pos.asLong();
        double known = passables.get(key, 0);
        if (known == 0) passables.put(key, known = computePassable(pos) ? 1 : 2);
        return known == 1;
    }

    private boolean computePassable(Cell pos) {
        if (!loaded(pos)) return false;
        int x = pos.x(), y = pos.y(), z = pos.z();
        if (terrain.harms(x, y, z)) return false;
        if (terrain.fluid(x, y, z) == Terrain.Fluid.LAVA) return false;
        return terrain.passThrough(x, y, z);
    }

    /**
     * A body can stand at {@code feet}: solid support below and room for the body, and no lava beside the body or
     * just above it, which would flow in. A hole left by a bucket filled at the edge of a lava pool fills again
     * from the sources around it within a couple of seconds. On soul sand the body stands lower than lava's surface, so
     * lava beside the floor counts as well: e40c12r's 20261030 Kindred walked its side into it along such a shore (F-25c6n11).
     */
    public boolean standable(Cell feet) {
        long key = feet.asLong();
        double known = standables.get(key, 0);
        if (known == 0) standables.put(key, known = computeStandable(feet) ? 1 : 2);
        return known == 1;
    }

    /** Whether what a body at {@code feet} would stand on burns it: a magma block, not a fire a level down with nothing to stand on. */
    private boolean burningFloor(Cell feet) {
        int x = feet.x(), y = feet.y() - 1, z = feet.z();
        return terrain.scorches(x, y, z) && terrain.supports(x, y, z);
    }

    private boolean computeStandable(Cell feet) {
        if (!clear(feet) || lavaAt(feet.up(2))) return false;
        for (Side side : Side.HORIZONTAL) {
            if (lavaAt(feet.offset(side)) || lavaAt(feet.up().offset(side))) return false;
        }
        Cell below = feet.down();
        if (!loaded(below)) return false;
        int x = below.x(), y = below.y(), z = below.z();
        if (terrain.harms(x, y, z) || terrain.scorches(x, y, z)) return overHotFloor && terrain.scorches(x, y, z) && terrain.supports(x, y, z);
        if (terrain.fluid(x, y, z) == Terrain.Fluid.LAVA) return false;
        if (!terrain.supports(x, y, z)) return false;
        if (terrain.belowLava(x, y, z)) {
            for (Side side : Side.HORIZONTAL) if (lavaAt(below.offset(side))) { shores++; return false; }
        }
        return true;
    }

    /** How many cells it has refused as a stand for lava level with a low floor (F-25c6n11), for the walk's line. */
    public int shoresRefused() { return shores; }

    /**
     * A stand to end a walk on that someone else asked for (E-49): one it can stand on with nothing that harms beside it,
     * where a push or a misstep would hurt. No lava or fire at the feet or the head or just below them on any side, and
     * no open side with a drop deeper than {@link #MAX_SAFE_DROP} onto anything but water. The route's own way there is
     * as any route's: only where it ends is held to this.
     */
    public boolean safeStand(Cell feet) {
        if (!standable(feet)) return false;
        for (Side side : Side.HORIZONTAL) {
            Cell beside = feet.offset(side);
            if (hazard(beside) || hazard(beside.up()) || hazard(beside.down()) || lavaAt(beside.down())) return false;
            if (!clear(beside) || standable(beside) || swimmable(beside)) continue;
            // An open side with nothing to stand on: how far down the ground is.
            int depth = 1;
            while (depth <= MAX_SAFE_DROP + 1 && passable(beside.down(depth)) && !swimmable(beside.down(depth))) depth++;
            if (depth > MAX_SAFE_DROP + 1 || lavaAt(beside.down(depth))) return false;
        }
        return true;
    }

    /** Feet in water deep enough to swim, never in lava. */
    public boolean swimmable(Cell feet) {
        return loaded(feet) && terrain.fluid(feet.x(), feet.y(), feet.z()) == Terrain.Fluid.WATER
                && !terrain.harms(feet.x(), feet.y(), feet.z());
    }

    private boolean lavaAt(Cell pos) {
        return loaded(pos) && terrain.fluid(pos.x(), pos.y(), pos.z()) == Terrain.Fluid.LAVA;
    }

    /** Whether the block there would hurt or trap the body. */
    public boolean hazard(Cell pos) {
        return loaded(pos) && terrain.harms(pos.x(), pos.y(), pos.z());
    }

    /** Extra cost near lava and for wading, so routes keep a margin from danger. */
    private double terrainCost(Cell feet) {
        long key = feet.asLong();
        if (costs.contains(key)) return costs.get(key, 0);
        double cost = computeTerrainCost(feet);
        costs.put(key, cost);
        return cost;
    }

    private double computeTerrainCost(Cell feet) {
        double unease = 0;
        for (Danger danger : dangers) {
            double dx = feet.x() + 0.5 - danger.x(), dy = feet.y() + 0.5 - danger.y(), dz = feet.z() + 0.5 - danger.z();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            unease += MobSenses.unease(danger.profile(), distance, danger.seen());
        }
        return DANGER_WEIGHT * unease + groundCost(feet) + (shun == null ? 0 : shun.applyAsDouble(feet));
    }

    private double groundCost(Cell feet) {
        // Swimming costs more than walking, and swimming with the head under far more: a route across water keeps to
        // the surface, where there is air, rather than the bottom (the staged End run drowned crossing an ocean bed).
        double cost = !swimmable(feet) ? 1.0 : terrain.fluid(feet.x(), feet.y() + 1, feet.z()) == Terrain.Fluid.WATER ? 9.0 : 3.0;
        for (Side direction : Side.ARRAY) {
            if (lavaAt(feet.offset(direction))) cost += 20;
            int hx = feet.x() + direction.dx, hy = feet.y() + 1, hz = feet.z() + direction.dz;
            if (direction.horizontal() && terrain.loaded(hx, hy, hz) && terrain.fluid(hx, hy, hz) == Terrain.Fluid.LAVA) cost += 20;
        }
        int bx = feet.x(), by = feet.y() - 2, bz = feet.z();
        if (terrain.loaded(bx, by, bz) && terrain.fluid(bx, by, bz) == Terrain.Fluid.LAVA) cost += 10;
        // Through a portal only to go through it: a walk to it still ends there, and every other walk goes round (a
        // fixture's player, digging stone beside its lit portal, walked over the frame and on into the Nether).
        if (portal(feet) && !entering.contains(feet)) cost += PORTAL_COST;
        return cost;
    }

    /** A portal's own block at the feet or the head: a step there takes the player to another dimension. */
    public boolean portal(Cell feet) {
        return loaded(feet) && (terrain.portal(feet.x(), feet.y(), feet.z())
                || loaded(feet.up()) && terrain.portal(feet.x(), feet.y() + 1, feet.z()));
    }

    /** Whether the spot is in a loaded part of the world, inside its border. */
    public boolean loaded(Cell pos) {
        return terrain.loaded(pos.x(), pos.y(), pos.z());
    }
}
