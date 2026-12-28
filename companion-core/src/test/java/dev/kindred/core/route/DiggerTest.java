package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The campaign's dig decisions and its giving up, ported into the core (F-35e), pinned on small hand-built scenes: the
 * steps the campaign's {@code climb}, {@code digDown}, {@code tunnel} and {@code descendOrTunnel} chose, and what its
 * {@code avoid} and {@code unreachable} skipped. The adapter's equivalence over the native fixtures' scenes is the
 * evidence that nothing changed; these keep the core's own reading of each rule.
 */
class DiggerTest {
    enum Block { AIR, STONE, WATER, LAVA, GRAVEL }

    /** A scene in memory: stone everywhere in its box but where a block is set, air outside it. */
    static final class Scene implements DigTerrain {
        private final Map<Cell, Block> blocks = new HashMap<>();

        Scene set(int x, int y, int z, Block block) {
            blocks.put(new Cell(x, y, z), block);
            return this;
        }

        Block at(int x, int y, int z) {
            if (Math.abs(x) > 10 || Math.abs(z) > 10 || y < -10 || y > 10) return Block.AIR;
            return blocks.getOrDefault(new Cell(x, y, z), Block.STONE);
        }

        @Override public boolean loaded(int x, int y, int z) { return Math.abs(x) <= 10 && Math.abs(z) <= 10 && y >= -10 && y <= 10; }
        @Override public Fluid fluid(int x, int y, int z) {
            return switch (at(x, y, z)) {
                case WATER -> Fluid.WATER;
                case LAVA -> Fluid.LAVA;
                default -> Fluid.NONE;
            };
        }
        @Override public boolean harms(int x, int y, int z) { return at(x, y, z) == Block.LAVA; }
        @Override public boolean passThrough(int x, int y, int z) { return empty(x, y, z); }
        @Override public boolean supports(int x, int y, int z) { return !empty(x, y, z); }
        @Override public boolean bears(int x, int y, int z) { return !empty(x, y, z); }
        @Override public boolean scorches(int x, int y, int z) { return false; }
        @Override public boolean bottomHalf(int x, int y, int z) { return false; }
        @Override public boolean portal(int x, int y, int z) { return false; }
        @Override public boolean replaceable(int x, int y, int z) { return empty(x, y, z); }
        @Override public float hardness(int x, int y, int z) { return empty(x, y, z) ? 0 : 1.5f; }
        @Override public boolean placeAgainst(int x, int y, int z) { return !empty(x, y, z); }
        @Override public boolean empty(int x, int y, int z) {
            Block b = at(x, y, z);
            return b == Block.AIR || b == Block.WATER || b == Block.LAVA;
        }
        @Override public boolean falls(int x, int y, int z) { return at(x, y, z) == Block.GRAVEL; }
        @Override public boolean fallsThrough(int x, int y, int z) { return empty(x, y, z); }
        @Override public boolean falling(int x0, int y0, int z0, int x1, int y1, int z1) { return false; }
    }

    /** A body at {@code feet} with a pickaxe that breaks any stone in reach (three blocks), and the steps as their labels. */
    static class Body implements Digger.Body<String> {
        final Scene world;
        final Cell feet;
        final Map<Long, Long> aside = new HashMap<>();
        boolean pickaxe = true;

        Body(Scene world, Cell feet) {
            this.world = world;
            this.feet = feet;
        }

        private boolean reach(Cell cell) { return Math.sqrt(cell.squaredDistance(feet.up())) <= 3; }

        @Override public DigTerrain world() { return world; }
        @Override public Cell feet() { return feet; }
        @Override public long now() { return 100; }
        @Override public boolean onGround() { return !world.empty(feet.x(), feet.y() - 1, feet.z()); }
        @Override public boolean swimming() { return false; }
        @Override public boolean groundBelow() { return true; }
        final java.util.Set<Cell> behind = new java.util.HashSet<>();
        @Override public boolean blocked(Cell cell) { return refused(cell) || behind.contains(cell); }
        @Override public boolean refused(Cell cell) { return aside.getOrDefault(cell.asLong(), 0L) > now(); }
        @Override public void setAside(Cell cell, long until) { aside.merge(cell.asLong(), until, Math::max); }
        @Override public boolean breakableNow(Cell cell) { return pickaxe && reach(cell) && !world.empty(cell.x(), cell.y(), cell.z()); }
        boolean hands;
        int handSlot = -1;
        @Override public boolean handClearable(Cell cell) { return hands && reach(cell) && !world.empty(cell.x(), cell.y(), cell.z()); }
        @Override public int handPillarSlot() { return handSlot; }
        @Override public boolean snareClearable(Cell cell) { return false; }
        @Override public boolean opensOverLava(Cell cell) { return breakableNow(cell); }
        @Override public boolean harvestable(Cell cell) { return pickaxe; }
        @Override public boolean islandEdge(Cell cell) { return false; }
        @Override public boolean dangerBelow(Cell cell) { return false; }
        @Override public int wayBlockSlot() { return 0; }
        @Override public String go(Cell to, double range, boolean partial, String label) { return "go " + Digger.at(to) + " " + label; }
        @Override public String clear(Cell cell, String label) { return "break " + label; }
        @Override public String openOverLava(Cell cell, String label) { return "open " + label; }
        @Override public String settle(String label) { return "wait " + label; }
        @Override public String pillar(Cell feet, int slot, String label) { return "pillar " + label; }
        @Override public String swap(int slot, String label) { return "swap " + label; }
        final java.util.Set<Cell> portal = new java.util.HashSet<>();
        @Override public boolean portal(Cell cell) { return portal.contains(cell); }
        @Override public Optional<String> outOfPortal(String label) { return Optional.of("out " + label); }
        @Override public Optional<String> fill(Cell cell, String label) { return Optional.of("place " + label); }
    }

    /** A pocket two high at the origin, in solid stone. */
    private static Scene pocket() {
        return new Scene().set(0, 0, 0, Block.AIR).set(0, 1, 0, Block.AIR);
    }

    @Test
    void aClimbClearsItsHeadRoomFirstThenTheStepsCellsThenStepsUp() {
        var scene = pocket();
        var digger = new Digger();
        var body = new Body(scene, new Cell(0, 0, 0));
        assertEquals(Optional.of("break Up: clear 0, 2, 0"), digger.climb(body, "Up"));
        scene.set(0, 2, 0, Block.AIR);
        assertEquals(Optional.of("break Up: clear 0, 1, -1"), digger.climb(body, "Up"), "the landing ahead, north");
        scene.set(0, 1, -1, Block.AIR).set(0, 2, -1, Block.AIR);
        assertEquals(Optional.of("go 0, 1, -1 Up: step up"), digger.climb(body, "Up"));
    }

    /**
     * F-25c6k22: in one cell of a portal two wide, in rock it cannot dig, it does not walk to the other for its wall but gets
     * out; and from the ground before it, a step lower, the portal's foot is no step up.
     */
    @Test
    void aClimbNeitherTakesAPortalsCellForItsWallNorStepsUpIntoIt() {
        var scene = pocket().set(1, 0, 0, Block.AIR).set(1, 1, 0, Block.AIR);
        var in = new Body(scene, new Cell(0, 0, 0));
        in.pickaxe = false;
        in.portal.add(new Cell(0, 0, 0));
        in.portal.add(new Cell(1, 0, 0));
        assertEquals(Optional.of("out Up"), new Digger().climb(in, "Up"));
        // Before it, facing it: a floor one lower to the south, open three high.
        scene.set(0, -1, 1, Block.AIR).set(0, 0, 1, Block.AIR).set(0, 1, 1, Block.AIR);
        var before = new Body(scene, new Cell(0, -1, 1));
        before.portal.addAll(in.portal);
        var step = new Digger().climb(before, "Up");
        assertTrue(step.isPresent() && !step.get().contains("0, 0, 0 "), "another way up than the portal's foot: " + step);
        before.portal.clear();
        assertEquals(Optional.of("go 0, 0, 0 Up: step up"), new Digger().climb(before, "Up"), "with no portal there, up onto it as before");
    }

    /**
     * F-25c6k23: in a passage in rock it cannot dig, the nearest wall's cell set aside as a refused walk's end is: it goes to the
     * next wall, and with that one set aside too to none.
     */
    @Test
    void aWallWhoseWalkWasRefusedIsPassedOverForTheNext() {
        var scene = pocket();
        for (int x = -3; x <= 1; x++) scene.set(x, 0, 0, Block.AIR).set(x, 1, 0, Block.AIR);
        var body = new Body(scene, new Cell(0, 0, 0));
        body.pickaxe = false;
        assertEquals(Optional.of("go 1, 0, 0 Up: to the wall"), new Digger().climb(body, "Up"), "the nearest");
        body.setAside(new Cell(1, 0, 0), 1_000);
        assertEquals(Optional.of("go -3, 0, 0 Up: to the wall"), new Digger().climb(body, "Up"), "the next");
        body.setAside(new Cell(-3, 0, 0), 1_000);
        assertEquals(Optional.empty(), new Digger().climb(body, "Up"), "and no other");
    }

    /**
     * F-25c6k23: 505 Echo's foot in e40c14, two steps up open and both climbed from before: it steps up again. One a walk was
     * refused to is passed over, and with both refused there is no step.
     */
    @Test
    void aStepUpItOnlyClimbedFromIsTakenAgainAndOneRefusedIsNot() {
        var scene = pocket().set(0, 2, 0, Block.AIR);
        Cell north = new Cell(0, 1, -1), west = new Cell(-1, 1, 0);
        for (Cell step : new Cell[] {north, west}) scene.set(step.x(), 1, step.z(), Block.AIR).set(step.x(), 2, step.z(), Block.AIR);
        var body = new Body(scene, new Cell(0, 0, 0));
        body.pickaxe = false;
        body.behind.add(north);
        body.behind.add(west);
        assertEquals(Optional.of("go 0, 1, -1 Up: step up"), new Digger().climb(body, "Up"));
        body.setAside(north, 1_000);
        assertEquals(Optional.of("go -1, 1, 0 Up: step up"), new Digger().climb(body, "Up"));
        body.setAside(west, 1_000);
        assertEquals(Optional.empty(), new Digger().climb(body, "Up"));
    }

    /**
     * F-25c6k23: walls are on a level, so nothing gained tells one walk from the next. In an open room it cannot dig, brought back to
     * its middle whenever the climb has nothing left, it walks to each of the four walls at most once.
     */
    @Test
    void theWallsOfARoomItCannotDigAreEachWalkedToOnce() {
        var scene = new Scene();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 0; y <= 2; y++) scene.set(x, y, z, Block.AIR);
        var digger = new Digger();
        Cell at = new Cell(0, 0, 0);
        var walked = new java.util.ArrayList<String>();
        for (int i = 0; i < 100; i++) {
            var body = new Body(scene, at);
            body.pickaxe = false;
            var step = digger.climb(body, "Up");
            if (step.isEmpty()) { at = new Cell(i % 2, 0, i / 2 % 2); continue; }
            assertTrue(step.get().endsWith("to the wall"), step.get());
            walked.add(step.get());
            String[] to = step.get().split(" Up")[0].substring(3).split(", ");
            at = new Cell(Integer.parseInt(to[0]), Integer.parseInt(to[1]), Integer.parseInt(to[2]));
        }
        assertEquals(new java.util.HashSet<>(walked).size(), walked.size(), "none twice: " + walked);
        assertFalse(walked.isEmpty());
    }

    /**
     * F-25c6k22: walked to its one wall and finding no step up there, with no other wall within four, it does not walk to it again
     * from two cells off.
     */
    @Test
    void theOneWallItFoundNoStepUpAtIsNotWalkedToAgain() {
        var scene = pocket();
        for (int x = -8; x <= 1; x++) scene.set(x, 0, 0, Block.AIR).set(x, 1, 0, Block.AIR);
        var digger = new Digger();
        var from = new Body(scene, new Cell(0, 0, 0));
        from.pickaxe = false;
        assertEquals(Optional.of("go 1, 0, 0 Up: to the wall"), digger.climb(from, "Up"));
        var at = new Body(scene, new Cell(1, 0, 0));
        at.pickaxe = false;
        assertEquals(Optional.empty(), digger.climb(at, "Up"), "nothing at the wall, and no other");
        var off = new Body(scene, new Cell(-1, 0, 0));
        off.pickaxe = false;
        assertEquals(Optional.empty(), digger.climb(off, "Up"), "not to it again");
    }

    /**
     * F-25c6j2: two cells open in rock it cannot dig, side by side. From the one it walks "to the wall", to the other; from
     * there, back to the first is refused, and from the first again, back to the second, where it found no step up. On main
     * it went between them for good (NativeClimbLoopGameTests: 233 to 264 walks a watch, never a block higher).
     */
    @Test
    void aClimbDoesNotGoToTheWallAndBackBetweenTwoCellsItCannotClimbFrom() {
        var scene = pocket().set(1, 0, 0, Block.AIR).set(1, 1, 0, Block.AIR);
        var digger = new Digger();
        var a = new Body(scene, new Cell(0, 0, 0));
        var b = new Body(scene, new Cell(1, 0, 0));
        a.pickaxe = false;
        b.pickaxe = false;
        Optional<String> first = digger.climb(a, "Up");
        assertEquals(Optional.of("go 1, 0, 0 Up: to the wall"), first, "over to the far wall: " + first);
        Optional<String> back = digger.climb(b, "Up");
        assertFalse(back.isPresent() && back.get().endsWith("to the wall"), "not back to the wall it came from: " + back);
        Optional<String> again = digger.climb(a, "Up");
        assertFalse(again.isPresent() && again.get().endsWith("to the wall"), "not over again to the wall it found no step up at: " + again);
    }

    @Test
    void aClimbTurnsFromWaterOverTheStepAndDigsAnotherWay() {
        var scene = pocket().set(0, 2, -1, Block.WATER).set(0, 2, 0, Block.AIR);
        var digger = new Digger();
        var body = new Body(scene, new Cell(0, 0, 0));
        // North's landing has water over it: refused, and east is dug instead.
        assertEquals(Optional.of("break Up: clear 1, 1, 0"), digger.climb(body, "Up"));
        assertEquals(Side.EAST, digger.heading());
    }

    @Test
    void aClimbNeverDigsTheBlockGravelRestsOnOverItsHead() {
        var scene = pocket().set(0, 3, 0, Block.GRAVEL);
        var digger = new Digger();
        var body = new Body(scene, new Cell(0, 0, 0));
        Optional<String> step = digger.climb(body, "Up");
        assertFalse(step.equals(Optional.of("break Up: clear 0, 2, 0")), "not the block under the gravel: " + step);
        assertTrue(step.isPresent() && step.get().contains("beside it"), "out from beside it: " + step);
    }

    @Test
    void aStaircaseDownTurnsFromWaterUnderItsStep() {
        var scene = pocket().set(0, -2, -1, Block.WATER);
        var digger = new Digger();
        var body = new Body(scene, new Cell(0, 0, 0));
        assertEquals(Optional.of("break Down: clear 1, 1, 0"), digger.digDown(body, -5, "Down"));
        assertEquals(Side.EAST, digger.heading());
    }

    /** F-25c6n43, a log line only: an open cell of the step with lava beside it is said, once, and the step taken as before. */
    @Test
    void aStaircaseDownSaysAnOpenCellByLavaAndStepsAsBefore() {
        var scene = pocket().set(0, 1, -1, Block.AIR).set(0, 0, -1, Block.AIR).set(0, -1, -1, Block.AIR).set(0, 2, -1, Block.LAVA);
        var said = new java.util.ArrayList<String>();
        var body = new Body(scene, new Cell(0, 0, 0)) { @Override public void diagnostic(String line) { said.add(line); } };
        var digger = new Digger();
        for (int i = 0; i < 2; i++) assertEquals(Optional.of("go 0, -1, -1 Down: step down"), digger.digDown(body, -5, "Down"));
        assertEquals(java.util.List.of("F-25c6n43 stair down past an open cell with lava beside it at 0, 1, -1 heading NORTH"), said);
    }

    @Test
    void aStaircaseDownStepsOnceItsCellsAreOpen() {
        var scene = pocket().set(0, 1, -1, Block.AIR).set(0, 0, -1, Block.AIR).set(0, -1, -1, Block.AIR);
        var digger = new Digger();
        assertEquals(Optional.of("go 0, -1, -1 Down: step down"), digger.digDown(new Body(scene, new Cell(0, 0, 0)), -5, "Down"));
    }

    @Test
    void aBranchMineAtItsDepthTunnelsTwoHighAndTurnsAtTheLegsEnd() {
        var scene = pocket();
        var digger = new Digger();
        var body = new Body(scene, new Cell(0, 0, 0));
        assertEquals(Optional.of("break Branch mine for iron: clear 0, 1, -1"), digger.descendOrTunnel(body, 2, 1, "iron"));
        assertEquals(Optional.of("break Dig down toward iron: clear 0, 1, -1"), digger.descendOrTunnel(body, 56, -10, "iron"),
                "above its depth, a staircase down");
        for (int i = 0; i < Digger.BRANCH_LEG - 1; i++) digger.branchAdvanced(false);
        assertEquals(Side.NORTH, digger.heading());
        digger.branchAdvanced(false);
        assertEquals(Side.EAST, digger.heading(), "a quarter turn at the leg's end");
    }

    @Test
    void lavaUnderTheCellAheadIsOpenedFromWhereItStands() {
        var scene = pocket().set(0, 1, -1, Block.AIR).set(0, -1, -1, Block.LAVA);
        var digger = new Digger();
        assertEquals(Optional.of("open Lava: open 0, 0, -1 over lava"), digger.tunnel(new Body(scene, new Cell(0, 0, 0)), "Lava", true));
    }

    @Test
    void theCastDigsTowardItsLavaDownThenAlongItsLevelThenOpensTheCellOverIt() {
        var digger = new Digger();
        // Lava three down and four east: a staircase down along the way that closes most on it, east.
        var scene = pocket();
        Cell lava = new Cell(4, -3, 0);
        assertEquals(Optional.of("break Cast: clear 1, 1, 0"), digger.toward(new Body(scene, new Cell(0, 0, 0)), lava, "Cast"));
        assertEquals(Side.EAST, digger.heading());
        // At a block above its top, on its level: a tunnel east, never below that level, opening the cell over it once there.
        var level = new Scene().set(0, -2, 0, Block.AIR).set(0, -1, 0, Block.AIR).set(1, -1, 0, Block.AIR).set(1, -2, 0, Block.AIR)
                .set(2, -1, 0, Block.AIR).set(2, -3, 0, Block.LAVA);
        assertEquals(Optional.of("open Cast: open 2, -2, 0 over lava"), digger.toward(new Body(level, new Cell(1, -2, 0)), new Cell(2, -3, 0), "Cast"));
        // Straight over it: a staircase down to a block above it; level with that, nothing to dig.
        assertEquals(Optional.empty(), digger.toward(new Body(pocket(), new Cell(0, 0, 0)), new Cell(0, -1, 0), "Cast"));
        assertEquals(Side.EAST, digger.heading(), "its heading kept");
    }

    /**
     * On a shelf over a drop, the cast's staircase refused every way, so it tunnels along its own level; water stands in the
     * way it set out, so it turns, and keeps the way it turned to on the next call, wherever the lava's major way now lies,
     * until a new dig forgets it. Re-set from the lava's major way on every call, past the lava's line the way flipped back
     * along the tunnel just dug and the tunnel went to and fro for good: #394's CI, run 43842018263 (F-25c4dj1).
     */
    @Test
    void alongItsLevelTheCastKeepsTheWayItTurnedToUntilANewDig() {
        var digger = new Digger();
        // Its pocket on a shelf one block thick, a drop of seven under the shelf all round; water east of it, feet and head.
        var scene = pocket().set(1, 0, 0, Block.WATER).set(1, 1, 0, Block.WATER);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = -8; y <= -2; y++) scene.set(x, y, z, Block.AIR);
        Cell lava = new Cell(6, -9, 1);
        // East is the lava's major way; the water there turns the tunnel south (clockwise), and south is cleared.
        assertEquals(Optional.of("break Cast: clear 0, 1, 1"), digger.toward(new Body(scene, new Cell(0, 0, 0)), lava, "Cast"));
        assertEquals(Side.SOUTH, digger.heading());
        // A block on, south of the lava's line, east of it: the lava's major way is now west, back along its own tunnel, and
        // the way kept is south.
        // Still on the shelf, the drop under it on every side.
        var on = new Scene();
        on.set(7, 0, 2, Block.AIR).set(7, 1, 2, Block.AIR);
        for (int x = 4; x <= 10; x++) for (int z = -1; z <= 6; z++) for (int y = -8; y <= -2; y++) on.set(x, y, z, Block.AIR);
        assertEquals(Optional.of("break Cast: clear 7, 1, 3"), digger.toward(new Body(on, new Cell(7, 0, 2)), lava, "Cast"), "the way it turned to, kept");
        assertEquals(Side.SOUTH, digger.heading());
        // A new dig: the way forgotten, and set again from the lava's major way, west.
        digger.forgetTunnelled();
        assertEquals(Optional.of("break Cast: clear 6, 1, 2"), digger.toward(new Body(on, new Cell(7, 0, 2)), lava, "Cast"), "set again from the lava, west");
    }

    @Test
    void aTargetNoWalkReachedIsSkippedWithItsColumnUntilItsBackOffEndsAndThePlayerHasMovedOff() {
        var ledger = new SetAside();
        Cell ore = new Cell(5, 10, 5), feet = new Cell(0, 10, 0);
        ledger.avoid(ore, true, false, 1000, feet);
        assertTrue(ledger.blocked(ore.asLong(), 1000));
        assertTrue(ledger.unreachable(new Cell(6, 16, 4), 1000, feet), "the column round it, six up");
        assertFalse(ledger.unreachable(new Cell(5, 17, 5), 1000, feet), "seven up is not in it");
        assertTrue(ledger.unreachable(ore, 3399, new Cell(40, 10, 40)), "until its back-off ends, from anywhere");
        assertTrue(ledger.unreachable(ore, 3400, new Cell(7, 10, 0)), "then while it is still within eight of where it failed");
        assertFalse(ledger.unreachable(ore, 3400, new Cell(8, 10, 0)));
        assertFalse(ledger.blocked(ore.asLong(), 3400));
        // A second failure there backs off twice as long.
        ledger.avoid(ore, false, false, 4000, feet);
        assertTrue(ledger.blocked(ore.asLong(), 8799));
        assertFalse(ledger.blocked(ore.asLong(), 8800));
        ledger.clear();
        assertFalse(ledger.unreachable(ore, 0, feet));
    }

    /**
     * Under water too wide to get out from under (F-35g): a climb in a corridor whose ceiling has water over it every way
     * up goes along under it, and once twenty blocks along from where that began with still no dry ground over its head,
     * hands the climb back, said once; and not again nearby a while after.
     */
    @Test
    void aClimbUnderWaterTooWideHandsBackOnceItIsALegAlongUnderIt() {
        var scene = new Scene();
        for (int x = -10; x <= 10; x++) for (int z = -2; z <= 2; z++) scene.set(x, 3, z, Block.WATER);
        for (int x = -10; x <= 10; x++) scene.set(x, 0, 0, Block.AIR).set(x, 1, 0, Block.AIR);
        var digger = new Digger();
        var events = new java.util.ArrayList<String>();
        class Told extends Body {
            Told(Cell feet) { super(scene, feet); }
            @Override public void event(String line) { events.add(line); }
        }
        var first = digger.climb(new Told(new Cell(-10, 0, 0)), "Up");
        assertTrue(first.isPresent() && first.get().contains("out from under the water"), "along under it at first: " + first);
        assertTrue(events.isEmpty());
        assertEquals(Optional.empty(), digger.climb(new Told(new Cell(10, 0, 0)), "Up"), "twenty along: handed back");
        assertEquals(1, events.size(), "said once: " + events);
        assertTrue(events.getFirst().contains("too wide to get out from under: 20 blocks along"), events.getFirst());
        assertEquals(Optional.empty(), digger.climb(new Told(new Cell(9, 0, 0)), "Up"), "nearby, not again");
        assertEquals(1, events.size());
    }

    /** A pocket under stone with two of gravel on it, air on top of that, and {@code beside} next to the upper gravel; the same over every cell round it. */
    private static Scene underALakesEdge(Block beside) {
        var scene = pocket();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            for (int y = 3; y <= 4; y++) scene.set(x, y, z, Block.GRAVEL);
            for (int y = 5; y <= 10; y++) scene.set(x, y, z, Block.AIR);
        }
        for (int k = -2; k <= 2; k++) for (int side : new int[] {-2, 2}) scene.set(k, 4, side, beside).set(side, 4, k, beside);
        // The middle column touches none of those round the outside: one next to it, a gravel lower, has it on top.
        scene.set(1, 4, 0, beside);
        return scene;
    }

    /** F-25c4gp: with water beside the gravel over it, its own column dry on top, it goes on along as under the water, said once a spell. */
    @Test
    void underALakesEdgeTheClimbGoesOnAlongAsUnderTheWater() {
        var said = new java.util.ArrayList<String>();
        class Told extends Body {
            Told(Scene world) { super(world, new Cell(0, 0, 0)); }
            @Override public void diagnostic(String line) { said.add(line); }
        }
        var digger = new Digger();
        for (int i = 0; i < 2; i++) {
            var step = digger.climb(new Told(underALakesEdge(Block.WATER)), "Up");
            assertTrue(step.isPresent() && step.get().contains("out from under the water"), "along under it: " + step);
        }
        assertEquals(1, said.stream().filter(line -> line.contains("F-25c4gp")).count(), "said once: " + said);
        // Water on top of the column as well: as before, and not this rule's.
        said.clear();
        var over = underALakesEdge(Block.WATER);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) over.set(x, 5, z, Block.WATER);
        var step = new Digger().climb(new Told(over), "Up");
        assertTrue(step.isPresent() && step.get().contains("out from under the water"), "under it: " + step);
        assertEquals(java.util.List.of(), said);
    }

    /** F-25c4gp: lava beside the gravel is no lake; nor is water with lava. */
    @Test
    void lavaBesideTheGravelIsNeverTakenForWater() {
        var lava = new Digger().climb(new Body(underALakesEdge(Block.LAVA), new Cell(0, 0, 0)), "Up");
        assertFalse(lava.isPresent() && lava.get().contains("out from under the water"), "beside lava: " + lava);
        var both = underALakesEdge(Block.WATER);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (both.at(x, 4, z) == Block.WATER && (x + z) % 2 == 0) both.set(x, 4, z, Block.LAVA);
        both.set(0, 4, 1, Block.LAVA);
        var step = new Digger().climb(new Body(both, new Cell(0, 0, 0)), "Up");
        assertFalse(step.isPresent() && step.get().contains("out from under the water"), "beside both: " + step);
    }

    /** F-25c4gp: a pocket beside it with a dry ceiling comes first, as before (F-25c4bd). */
    @Test
    void underALakesEdgeADryPocketBesideItComesFirst() {
        var scene = pocket().set(0, 3, 0, Block.GRAVEL).set(0, 4, 0, Block.AIR).set(1, 3, 0, Block.WATER);
        var step = new Digger().climb(new Body(scene, new Cell(0, 0, 0)), "Up");
        assertTrue(step.isPresent() && step.get().contains("dig a pocket beside it"), "aside: " + step);
    }

    /** F-25c4gp: a hole up through the ceiling comes first, as before (F-25c4be). */
    @Test
    void underALakesEdgeTheHoleOverheadComesFirst() {
        var scene = pocket();
        for (int y = 2; y <= 10; y++) scene.set(0, y, 0, Block.AIR);
        for (Side side : Side.HORIZONTAL) scene.set(side.dx, 2, side.dz, Block.GRAVEL).set(2 * side.dx, 2, 2 * side.dz, Block.WATER);
        assertEquals(Optional.of("pillar Up: pillar up into the hole over it"), new Digger().climb(new Body(scene, new Cell(0, 0, 0)), "Up"));
    }

    /** F-25c4gp: up on blocks of its own beside the water comes first, as before (F-25c4bf). */
    @Test
    void underALakesEdgeThePillarBesideTheWaterComesFirst() {
        var scene = pocket();
        for (int x = -1; x <= 1; x++) for (int z = 0; z <= 1; z++) for (int y = 0; y <= 10; y++) scene.set(x, y, z, Block.AIR);
        scene.set(0, 2, -1, Block.GRAVEL).set(0, 2, -2, Block.WATER);
        for (int y = 3; y <= 10; y++) scene.set(0, y, -1, Block.AIR);
        assertEquals(Optional.of("pillar Up: pillar up beside the water"), new Digger().climb(new Body(scene, new Cell(0, 0, 0)), "Up"));
    }

    /** A body with no pickaxe that punches any stone in reach and has blocks of its own to stand on (F-25c4hg). */
    private static final class BareHanded extends Body {
        Cell held;
        BareHanded(Scene world) {
            super(world, new Cell(0, 0, 0));
            pickaxe = false;
        }
        @Override public boolean handClearable(Cell cell) { return Math.sqrt(cell.squaredDistance(feet.up())) <= 3 && !world.empty(cell.x(), cell.y(), cell.z()); }
        @Override public int handPillarSlot() { return 0; }
        @Override public void handPillarHeld(Cell feet, Cell over, String label) { held = over; }
    }

    /** F-25c4hg: with no pickaxe, the block over its head dug, one of its own goes under it. */
    @Test
    void inAClimbByHandItGoesUpOnItsOwnBlocks() {
        var body = new BareHanded(pocket().set(0, 2, 0, Block.AIR));
        assertEquals(Optional.of("pillar Up: pillar up by hand"), new Digger().climb(body, "Up"));
        assertNull(body.held);
    }

    /** F-25c4hg: not where it could not dig the block over its head once up there: water by it, or gravel on it. Its stair instead, as 8675309 Kindred's west. */
    @Test
    void itPutsNoBlockUnderItselfBelowOneItCouldNotDigFromThere() {
        for (var scene : java.util.List.of(pocket().set(0, 2, 0, Block.AIR).set(0, 3, -1, Block.WATER), pocket().set(0, 2, 0, Block.AIR).set(0, 4, 0, Block.GRAVEL))) {
            var body = new BareHanded(scene);
            var step = new Digger().climb(body, "Up");
            assertTrue(step.isPresent() && step.get().startsWith("break Up: clear") && step.get().endsWith(" by hand"), "its stair: " + step);
            assertEquals(new Cell(0, 3, 0), body.held);
        }
        var aside = new BareHanded(pocket().set(0, 2, 0, Block.AIR));
        aside.setAside(new Cell(0, 3, 0), 1000);
        assertTrue(new Digger().climb(aside, "Up").orElse("").startsWith("break Up: clear"), "set aside");
    }

    /** F-25c4hg: open over that, water by it or not, there is nothing to dig, and it goes up. */
    @Test
    void withTheNextCellOpenItGoesUp() {
        var body = new BareHanded(pocket().set(0, 2, 0, Block.AIR).set(0, 3, 0, Block.AIR));
        assertEquals(Optional.of("pillar Up: pillar up by hand"), new Digger().climb(body, "Up"));
    }

    /**
     * 606 Kindred's place in e40c15, under a lake: every way along its level refused for the water by it, but one it dug before; on that one a
     * floor of its own fill over two open cells of its own stair, a safe step down once the floor is out (F-25c4gv).
     */
    private static Scene overItsOwnStair() {
        var scene = pocket();
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) for (int y = 2; y <= 10; y++) scene.set(x, y, z, Block.WATER);
        for (Side side : new Side[] {Side.NORTH, Side.SOUTH, Side.WEST}) scene.set(2 * side.dx, 0, 2 * side.dz, Block.WATER).set(2 * side.dx, 1, 2 * side.dz, Block.WATER);
        scene.set(1, 0, 0, Block.AIR).set(1, 1, 0, Block.AIR);
        for (int y = -3; y <= -2; y++) scene.set(1, y, 0, Block.AIR);
        return scene;
    }

    /** Its steps given and done one after another in {@code scene}, blocks and walks alike, {@code most} at most; where it stands at the end first. */
    private static java.util.List<String> played(Digger digger, Scene scene, int most) {
        var steps = new java.util.ArrayList<String>();
        Cell at = new Cell(0, 0, 0);
        var aside = new HashMap<Long, Long>();
        for (int i = 0; i < most; i++) {
            var body = new Body(scene, at) {
                @Override public String clear(Cell cell, String label) {
                    scene.set(cell.x(), cell.y(), cell.z(), Block.AIR);
                    digger.dug(cell);
                    return super.clear(cell, label);
                }
                @Override public Optional<String> fill(Cell cell, String label) {
                    scene.set(cell.x(), cell.y(), cell.z(), Block.STONE);
                    return super.fill(cell, label);
                }
            };
            body.aside.putAll(aside);
            var step = digger.climb(body, "Up");
            if (step.isEmpty()) break;
            aside.putAll(body.aside);
            steps.add(step.get());
            if (step.get().startsWith("go ")) {
                String[] to = step.get().substring(3, step.get().indexOf(" Up")).split(", ");
                at = new Cell(Integer.parseInt(to[0]), Integer.parseInt(to[1]), Integer.parseInt(to[2]));
                if (step.get().contains("advance")) digger.tunnelled(at);
                if (at.y() < 0) break;
            }
        }
        return steps;
    }

    /** F-25c4gv: the step a level lower, dug by the climb on purpose, is taken and not filled by the same climb's tunnel as a pit of its own. */
    @Test
    void theStepALevelLowerIsTakenAndNotFilledAgain() {
        var digger = new Digger();
        digger.heading(Side.EAST);
        for (int y = -3; y <= 1; y++) digger.dug(new Cell(1, y, 0));
        digger.tunnelled(new Cell(1, 0, 0));
        var steps = played(digger, overItsOwnStair(), 40);
        assertTrue(steps.stream().filter(s -> s.contains(": fill 1, -1, 0")).count() == 0, "never filled: " + steps);
        assertTrue(steps.getLast().contains("a level lower: step down"), "and taken: " + steps);
        // Asked again before it has set off down it: still the step, no fill.
        var scene = overItsOwnStair();
        var asked = new Digger();
        asked.heading(Side.EAST);
        for (int y = -3; y <= 1; y++) asked.dug(new Cell(1, y, 0));
        asked.tunnelled(new Cell(1, 0, 0));
        assertTrue(asked.climb(new Body(scene, new Cell(0, 0, 0)), "Up").orElse("").contains("a level lower: clear 1, -1, 0"));
        scene.set(1, -1, 0, Block.AIR);
        for (int i = 0; i < 3; i++) assertTrue(asked.climb(new Body(scene, new Cell(0, 0, 0)), "Up").orElse("").contains("a level lower: step down"), "asked " + i);
    }

    /** F-25c4gv's guards: a pit it dug itself over a drop is filled as before, under the water where it is no step a level lower, and in any other tunnel. */
    @Test
    void aPitOfItsOwnIsFilledAsBefore() {
        var under = new Digger();
        under.heading(Side.EAST);
        for (int y = -3; y <= 1; y++) under.dug(new Cell(1, y, 0));
        var open = overItsOwnStair().set(1, -1, 0, Block.AIR);
        assertEquals(Optional.of("place Up: out from under the water: fill 1, -1, 0"), under.climb(new Body(open, new Cell(0, 0, 0)), "Up"));
        // A cave under its tunnel, broken into by its own step.
        var roof = pocket().set(1, 0, 0, Block.AIR).set(1, 1, 0, Block.AIR);
        for (int y = -8; y <= -1; y++) roof.set(1, y, 0, Block.AIR);
        roof.set(1, -9, 0, Block.STONE);
        var along = new Digger();
        along.heading(Side.EAST);
        along.dug(new Cell(1, -1, 0));
        assertEquals(Optional.of("place Along: fill 1, -1, 0"), along.tunnel(new Body(roof, new Cell(0, 0, 0)), "Along"));
    }

    /** F-25c4gv: a step a level lower that can't be taken once it is open is let be, not filled and dug again. */
    @Test
    void aStepALevelLowerItCannotTakeIsLetBe() {
        var digger = new Digger();
        digger.heading(Side.EAST);
        for (int y = -3; y <= 1; y++) digger.dug(new Cell(1, y, 0));
        digger.tunnelled(new Cell(1, 0, 0));
        var scene = overItsOwnStair();
        assertEquals(Optional.of("break Up: out from under the water, a level lower: clear 1, -1, 0"), digger.climb(new Body(scene, new Cell(0, 0, 0)), "Up"));
        scene.set(1, -1, 0, Block.AIR);
        digger.dug(new Cell(1, -1, 0));
        for (int i = 0; i < 5; i++) {
            var body = new Body(scene, new Cell(0, 0, 0));
            body.setAside(new Cell(1, -3, 0), 1_000);
            var step = digger.climb(body, "Up");
            assertFalse(step.isPresent() && step.get().contains("1, -1, 0"), "neither filled nor dug: " + step);
        }
    }

    /** A pocket under one block of stone, water over it everywhere in the scene (F-25c4dz). */
    private static Scene underAPool() {
        var scene = pocket();
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) for (int y = 3; y <= 6; y++) scene.set(x, y, z, Block.WATER);
        return scene;
    }

    /**
     * F-25c4dz: the climb for water, its flag set, digs its step's own cell with water over it, the same cell the climb
     * digs first (its head room), marked as into the water; it does not turn away and it does not seek.
     */
    @Test
    void theClimbForWaterDigsItsOwnStepsCellIntoTheWaterOverIt() {
        var scene = underAPool();
        var digger = new Digger();
        digger.wantsWaterOver(true);
        assertEquals(Optional.of("break Up: clear 0, 2, 0" + Digger.INTO_THE_WATER), digger.climb(new Body(scene, new Cell(0, 0, 0)), "Up"),
                "the head room, as the dry climb digs it first");
    }

    /** F-25c4dz: without the flag (every other climb, or a guard not met), the under-water branch as before. */
    @Test
    void withoutTheFlagTheClimbGoesOutFromUnderTheWaterAsBefore() {
        var scene = underAPool().set(0, 0, -1, Block.AIR).set(0, 1, -1, Block.AIR);
        var digger = new Digger();
        Optional<String> step = digger.climb(new Body(scene, new Cell(0, 0, 0)), "Up");
        assertTrue(step.isPresent() && step.get().contains("out from under the water"), "out from under it: " + step);
        assertFalse(step.get().contains(Digger.INTO_THE_WATER));
        // Set and then cleared, as the caller does after its one climb: as before.
        digger.wantsWaterOver(true);
        digger.wantsWaterOver(false);
        Optional<String> again = new Digger().climb(new Body(scene, new Cell(0, 0, 0)), "Up");
        assertEquals(step, again);
    }

    /** F-25c4dz: lava beside the cell, or sand or gravel holding the water up over it: refused, the flag or not. */
    @Test
    void lavaBesideOrGravelUnderTheWaterIsRefusedEitherWay() {
        var lava = underAPool().set(1, 2, 0, Block.LAVA);
        var digger = new Digger();
        digger.wantsWaterOver(true);
        Optional<String> step = digger.climb(new Body(lava, new Cell(0, 0, 0)), "Up");
        assertFalse(step.isPresent() && step.get().equals("break Up: clear 0, 2, 0" + Digger.INTO_THE_WATER), "not into it beside lava: " + step);
        var gravel = underAPool().set(0, 3, 0, Block.GRAVEL);
        var other = new Digger();
        other.wantsWaterOver(true);
        Optional<String> under = other.climb(new Body(gravel, new Cell(0, 0, 0)), "Up");
        assertFalse(under.isPresent() && under.get().startsWith("break Up: clear 0, 2, 0"), "not under gravel holding the water: " + under);
    }

    /** A body whose clock can be set, as the game's runs on. */
    static class Timed extends Body {
        final java.util.List<String> events;
        final long tick;
        Timed(Scene world, Cell feet, long tick, java.util.List<String> events) {
            super(world, feet);
            this.tick = tick;
            this.events = events;
        }
        @Override public long now() { return tick; }
        @Override public void event(String line) { events.add(line); }
    }

    /**
     * Its own tunnel three long under a layer of water, water past every wall and under its floor: no way up, along or
     * down gets it out from under (the tunnel one wide, as its own are, so that every side is a wall it could climb).
     */
    private static Scene box() {
        var scene = new Scene();
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            scene.set(x, 3, z, Block.WATER).set(x, -2, z, Block.WATER);
            if (Math.max(Math.abs(x), Math.abs(z)) == 3) scene.set(x, 0, z, Block.WATER).set(x, 1, z, Block.WATER);
        }
        for (int x = -1; x <= 1; x++) scene.set(x, 0, 0, Block.AIR).set(x, 1, 0, Block.AIR);
        return scene;
    }

    /**
     * Boxed in under water (F-35n): no way up, along or down gets it out from under, and it gets no farther from where it
     * began. Before, the climb went round in the room for good, the reach never met; now it hands back once
     * {@value Digger#UNDER_WATER_STALLS} steps have got it no farther, said once.
     */
    @Test
    void aClimbBoxedInUnderWaterHandsBackOnceItGetsNoFarther() {
        var scene = box();
        var digger = new Digger();
        var events = new java.util.ArrayList<String>();
        int handedBack = -1;
        for (int step = 1; step <= 100 && handedBack < 0; step++) {
            // To and fro in its tunnel, a cell each step, never farther than one from where it began.
            var next = digger.climb(new Timed(scene, new Cell(step % 2, 0, 0), 100 + step, events), "Up");
            if (next.isEmpty()) handedBack = step;
            else assertTrue(events.isEmpty(), "not handed back yet at step " + step + ": " + next.get());
        }
        // Its first step sets where it began, its second is its farthest (one along); then its steps to and fro get no farther.
        assertEquals(Digger.UNDER_WATER_STALLS + 2, handedBack, "handed back once it had got no farther for its steps");
        assertEquals(1, events.size(), "said once: " + events);
        assertTrue(events.getFirst().contains("1 blocks along under it, no farther in " + Digger.UNDER_WATER_STALLS + " steps"), events.getFirst());
    }

    /**
     * Blocks dug where it stands under the water are not steps that got it no farther (F-35n): by hand a block takes many
     * goes, and a climb out by hand from under a lake was handed back before it had moved at all (CI on #269,
     * NativeUnderLakeKeptGameTests). Standing in one cell, it never hands back for want of getting farther.
     */
    @Test
    void diggingWhereItStandsUnderWaterIsNotCountedAsGettingNoFarther() {
        var scene = box();
        var digger = new Digger();
        var events = new java.util.ArrayList<String>();
        for (int step = 1; step <= 4 * Digger.UNDER_WATER_STALLS; step++) {
            digger.climb(new Timed(scene, new Cell(0, 0, 0), 100 + step, events), "Up");
        }
        assertTrue(events.stream().noneMatch(e -> e.contains("no farther in")), "not handed back for standing still: " + events);
    }

    /**
     * A way under the water that goes to and fro but keeps getting farther from where it began is not given up short of
     * the reach (F-35n): back and forth in its tunnel, a block farther along every eight steps, it goes on to twenty along,
     * where it hands back as before.
     */
    @Test
    void aWayUnderWaterToAndFroThatKeepsGettingFartherIsNotGivenUpShortOfTheReach() {
        var scene = new Scene();
        for (int x = -10; x <= 10; x++) {
            for (int z = -2; z <= 2; z++) scene.set(x, 3, z, Block.WATER);
            scene.set(x, 0, 0, Block.AIR).set(x, 1, 0, Block.AIR);
        }
        var digger = new Digger();
        var events = new java.util.ArrayList<String>();
        for (int step = 0; ; step++) {
            int x = -10 + step / 8 + step % 2, z = 0;
            var next = digger.climb(new Timed(scene, new Cell(x, 0, z), 100 + step, events), "Up");
            if (Math.abs(x + 10) < Digger.UNDER_WATER_REACH) {
                assertTrue(next.isPresent() && events.isEmpty(), "still along under it at step " + step + ", " + (x + 10) + " along: " + next + " " + events);
            } else {
                assertEquals(Optional.empty(), next, "twenty along: handed back");
                assertTrue(events.getFirst().contains("20 blocks along under it with no dry ground"), events.getFirst());
                break;
            }
        }
    }

    /**
     * Where it gave up under the water it does not come back into the same box at once (F-35n): not while the wait is
     * on, nor after it while it has not moved off; moved off and come back after the wait, it tries again.
     */
    @Test
    void aBoxItGaveUpUnderWaterIsNotEnteredAgainTillItHasMovedOff() {
        var scene = box();
        var digger = new Digger();
        var events = new java.util.ArrayList<String>();
        long tick = 100;
        for (int step = 1; step <= Digger.UNDER_WATER_STALLS + 2; step++) digger.climb(new Timed(scene, new Cell(step % 2, 0, 0), ++tick, events), "Up");
        assertEquals(1, events.size(), "it gave up: " + events);
        assertEquals(Optional.empty(), digger.climb(new Timed(scene, new Cell(0, 0, 0), tick + 10, events), "Up"), "at once: not again");
        assertEquals(Optional.empty(), digger.climb(new Timed(scene, new Cell(0, 0, 0), tick + 3000, events), "Up"), "the wait out, but not moved off");
        assertEquals(1, events.size(), "said once");
        // Moved off: ten along from where it gave up, out of the box, under the same water, the wait out.
        for (int x = -10; x <= 10; x++) scene.set(x, 0, 9, Block.AIR).set(x, 1, 9, Block.AIR);
        assertTrue(digger.climb(new Timed(scene, new Cell(0, 0, 9), tick + 3000, events), "Up").isPresent(), "moved off: under the water again it tries");
    }
    /**
     * F-22c130: a 2 by 2 pocket on a floor one block thick, every wall round it standing over a drop three deep (Echo on
     * e40a31r's 8675309, Echo-12380: x 16..17, z 69..70, its floor at Y=41 over a cave). The tunnel refuses each wall for its
     * drop ("a drop ahead"), and its advance walked the pocket's own dug cells again for a face beyond that it would not
     * dig: round the four cells, about ten advances a second for 38 seconds, nothing broken. Driven as the campaign drives
     * it: each advance walked and marked tunnelled, as {@code PortalRunCampaign} marks a completed ": advance".
     */
    @Test
    void inAPocketWhoseWallsAllStandOverADropItDoesNotWalkItsOwnCellsRoundForEver() {
        var scene = new Scene();
        for (int x = 0; x <= 1; x++) for (int z = 0; z <= 1; z++) scene.set(x, 0, z, Block.AIR).set(x, 1, z, Block.AIR);
        for (int x = -1; x <= 2; x++) for (int z = -1; z <= 2; z++) {
            if (x >= 0 && x <= 1 && z >= 0 && z <= 1) continue;
            for (int y = -3; y <= -1; y++) scene.set(x, y, z, Block.AIR);
        }
        var digger = new Digger();
        Cell feet = new Cell(1, 0, 1);
        digger.tunnelled(feet);
        int run = 0, most = 0;
        StringBuilder steps = new StringBuilder();
        for (int i = 0; i < 40; i++) {
            Optional<String> step = digger.tunnel(new Body(scene, feet), "Tunnel past liquid toward iron", false);
            if (i < 12) steps.append(step.orElse("empty")).append("; ");
            if (step.isEmpty() || !step.get().endsWith(": advance")) break;
            String[] at = step.get().substring(3, step.get().indexOf(" Tunnel")).split(", ");
            feet = new Cell(Integer.parseInt(at[0]), Integer.parseInt(at[1]), Integer.parseInt(at[2]));
            digger.tunnelled(feet);
            most = Math.max(most, ++run);
        }
        assertTrue(most <= 4, "advances in a row with nothing dug, its walls all over a drop: " + most + " (" + steps + ")");
    }

    /** F-25c4ib: a body that is told why a climb gives no step, at a tick of its own. */
    private static final class Asks extends Body {
        final java.util.List<String> said = new java.util.ArrayList<>();
        long tick = 100;

        Asks(Scene world, Cell feet) { super(world, feet); }

        @Override public long now() { return tick; }
        @Override public boolean saysWhyNoClimb() { return true; }
        @Override public String climbsWith() { return pickaxe ? "1 pickaxe(s)" : "no pickaxe"; }
        @Override public void diagnostic(String line) { if (line.endsWith("(F-25c4ib)")) said.add(line); }
    }

    @Test
    void aClimbShutOnEverySideSaysWhyOnceAPlaceAndAgainAfterAWhile() {
        var body = new Asks(pocket(), new Cell(0, 0, 0));
        body.pickaxe = false; // Rock it can't break, nothing by hand.
        var digger = new Digger();
        assertEquals(Optional.empty(), digger.climb(body, "Up"));
        assertEquals(1, body.said.size());
        String line = body.said.getFirst();
        assertTrue(line.startsWith("climb: no step from 0, 0, 0 [Up], no pickaxe: "), line);
        for (String side : java.util.List.of("NORTH ", "EAST ", "SOUTH ", "WEST ")) assertTrue(line.contains(side + "can't be broken from here, by tool or hand, 0, 2, 0; "), line);
        assertTrue(line.contains("no wall within four to go to"), line);
        for (int i = 0; i < 50; i++, body.tick += 20) assertEquals(Optional.empty(), digger.climb(body, "Up"));
        assertEquals(1, body.said.size(), "Once a place");
        body.tick = 100 + Digger.NO_CLIMB_AGAIN;
        digger.climb(body, "Up");
        assertEquals(2, body.said.size());
    }

    @Test
    void whatIsSaidIsTheRuleThatRefused() {
        var water = new Asks(pocket().set(0, 3, 0, Block.WATER), new Cell(0, 0, 0));
        water.pickaxe = false;
        assertEquals(Optional.empty(), new Digger().climb(water, "Up"));
        assertTrue(water.said.getFirst().contains("NORTH water by 0, 2, 0; "), water.said.getFirst());
        var aside = new Asks(pocket(), new Cell(0, 0, 0));
        aside.setAside(new Cell(0, 2, 0), 5000);
        assertEquals(Optional.empty(), new Digger().climb(aside, "Up"));
        assertTrue(aside.said.getFirst().contains("NORTH set aside 0, 2, 0; "), aside.said.getFirst());
        var landing = new Asks(pocket(), new Cell(0, 0, 0));
        for (var side : java.util.List.of(new Cell(0, 1, -1), new Cell(1, 1, 0), new Cell(0, 1, 1), new Cell(-1, 1, 0))) landing.setAside(side, 5000);
        assertEquals(Optional.empty(), new Digger().climb(landing, "Up"));
        assertTrue(landing.said.getFirst().contains("NORTH its landing refused before, 0, 1, -1; "), landing.said.getFirst());
        assertTrue(landing.said.getFirst().contains("1 pickaxe(s)"), landing.said.getFirst());
        // An open side is named by the cell that is empty, not by the one over it.
        var open = new Asks(pocket().set(0, 0, -1, Block.AIR), new Cell(0, 0, 0));
        open.pickaxe = false;
        new Digger().climb(open, "Up");
        assertTrue(open.said.getFirst().contains("NORTH nothing to climb onto at 0, 0, -1; "), open.said.getFirst());
        // The pillar by hand with a block to spare, the block over its head still there.
        var hand = new Asks(pocket(), new Cell(0, 0, 0));
        hand.pickaxe = false;
        hand.handSlot = 0;
        new Digger().climb(hand, "Up");
        assertTrue(hand.said.getFirst().contains("no pillar by hand, its head room shut; "), hand.said.getFirst());
    }

    @Test
    void aClimbWithAStepSaysNothingAndIsTheSameToldOrNot() {
        for (Block over : new Block[]{Block.STONE, Block.AIR, Block.WATER, Block.GRAVEL}) for (int x = -1; x <= 1; x++) {
            var scene = pocket().set(x, 2, 0, over).set(0, 1, 1, over);
            var told = new Asks(scene, new Cell(0, 0, 0));
            assertEquals(new Digger().climb(new Body(scene, new Cell(0, 0, 0)), "Up"), new Digger().climb(told, "Up"));
            assertEquals(new Digger().climb(told, "Up").isPresent() ? 0 : 2, told.said.size());
        }
    }

    /** Every question put to {@code target}, in order and with its answer, but the few the line itself needs (F-25c4ib). */
    @SuppressWarnings("unchecked")
    private static <T> T noted(Class<T> type, Object target, java.util.List<String> asked) {
        var own = java.util.Set.of("saysWhyNoClimb", "climbsWith", "diagnostic", "now", "feet", "world");
        return (T) java.lang.reflect.Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, args) -> {
            var real = (target instanceof DigTerrain ? DigTerrain.class : Digger.Body.class).getMethod(method.getName(), method.getParameterTypes());
            real.setAccessible(true);
            Object answer = real.invoke(target, args);
            if (!own.contains(method.getName())) asked.add(method.getName() + java.util.Arrays.toString(args) + " " + answer);
            return method.getName().equals("world") ? noted(DigTerrain.class, answer, asked) : answer;
        });
    }

    @Test
    void toldWhyAClimbAsksTheSameQuestionsInTheSameOrderAndNoMore() {
        var random = new java.util.Random(25);
        var kinds = new Block[]{Block.STONE, Block.STONE, Block.STONE, Block.AIR, Block.WATER, Block.LAVA, Block.GRAVEL};
        int none = 0;
        var words = new java.util.TreeSet<String>();
        for (int i = 0; i < 4000; i++) {
            var scene = pocket();
            for (int n = random.nextInt(40); n > 0; n--) scene.set(random.nextInt(7) - 3, random.nextInt(6) - 1, random.nextInt(7) - 3, kinds[random.nextInt(kinds.length)]);
            scene.set(0, 0, 0, random.nextInt(10) == 0 ? Block.WATER : Block.AIR).set(0, 1, 0, Block.AIR);
            if (random.nextBoolean()) scene.set(0, 2, 0, Block.AIR); // The block over its head dug already.
            var told = new Asks(scene, new Cell(0, 0, 0));
            var untold = new Body(scene, new Cell(0, 0, 0));
            told.pickaxe = untold.pickaxe = random.nextInt(4) == 0;
            // By hand, with a block to spare or none: the pillar's own questions (F-25c4hg).
            told.hands = untold.hands = random.nextInt(3) == 0;
            told.handSlot = untold.handSlot = random.nextInt(4) - 1;
            for (int n = random.nextInt(4); n > 0; n--) {
                var cell = new Cell(random.nextInt(3) - 1, 1 + random.nextInt(2), random.nextInt(3) - 1);
                told.setAside(cell, 5000);
                untold.setAside(cell, 5000);
            }
            var askedTold = new java.util.ArrayList<String>();
            var askedUntold = new java.util.ArrayList<String>();
            Digger.Body<String> a = noted(Digger.Body.class, told, askedTold);
            Digger.Body<String> b = noted(Digger.Body.class, untold, askedUntold);
            var one = new Digger();
            var other = new Digger();
            if (random.nextInt(8) == 0) for (int miss = 0; miss < 2; miss++) {
                one.pillarMissed(new Cell(0, 0, 0), 100);
                other.pillarMissed(new Cell(0, 0, 0), 100);
            }
            for (int again = 0; again < 3; again++) {
                var step = one.climb(a, "Up");
                assertEquals(other.climb(b, "Up"), step);
                if (step.isEmpty()) none++;
            }
            for (String line : told.said) for (String why : line.split("; ")) if (why.contains("no pillar by hand, ")) words.add(why.substring(why.indexOf("no pillar by hand, ") + 19));
            assertEquals(askedUntold, askedTold);
        }
        assertTrue(none > 1000, "climbs with no step among them: " + none);
        assertEquals(java.util.Set.of("a pickaxe held or no block to spare", "off the ground", "its head room shut", "liquid by its head room",
                "its head room open to a side", "in a liquid", "refused twice here", "no side to dig by hand"), words, "The words met");
    }
}
