package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The game's perception, ported into the core (F-35f), pinned on a small hand-built scene: what the sweep remembers by a
 * face open to the air, what it remembers only in a sight line, and which logs are a tree's to chop from the ground. The
 * adapter's equivalence over the native fixtures' scenes is the evidence that nothing changed; these keep the core's own
 * reading of each rule.
 */
class SightTest {
    enum Block { AIR, STONE, IRON, LOG, LEAVES, WATER, LAVA, PLANKS, PORTAL, GRAVEL, OBSIDIAN }

    /** Stone below Y 0 in a 64 square, air above it, but where a block is set; the square's chunks loaded. */
    static class Scene implements SightWorld {
        private final Map<Cell, Block> blocks = new HashMap<>();

        Scene set(int x, int y, int z, Block block) {
            blocks.put(new Cell(x, y, z), block);
            return this;
        }

        Block at(int x, int y, int z) {
            Block set = blocks.get(new Cell(x, y, z));
            if (set != null) return set;
            return y < 0 && y > -64 ? Block.STONE : Block.AIR;
        }

        private static boolean cube(Block b) { return b != Block.AIR && !fluid(b) && b != Block.PORTAL; }
        private static boolean fluid(Block b) { return b == Block.WATER || b == Block.LAVA; }

        @Override public boolean inLoadedChunk(int x, int y, int z) { return x >= -32 && x < 32 && z >= -32 && z < 32; }
        @Override public boolean columnLoaded(int cx, int cz) { return cx >= -2 && cx < 2 && cz >= -2 && cz < 2; }
        @Override public boolean sectionLoaded(int sx, int sy, int sz) { return columnLoaded(sx, sz) && sy >= -4 && sy < 8; }
        @Override public boolean sectionOfInterest(int sx, int sy, int sz) { return true; }
        @Override public Sight.Kind kind(int x, int y, int z) {
            return switch (at(x, y, z)) {
                case STONE -> Sight.Kind.STONE;
                case IRON -> Sight.Kind.IRON_ORE;
                case LOG -> Sight.Kind.LOG;
                case LEAVES -> Sight.Kind.LEAVES;
                case WATER -> Sight.Kind.WATER;
                case LAVA -> Sight.Kind.LAVA;
                case PORTAL -> Sight.Kind.PORTAL;
                case GRAVEL -> Sight.Kind.GRAVEL;
                case OBSIDIAN -> Sight.Kind.OBSIDIAN;
                default -> null;
            };
        }
        @Override public boolean air(int x, int y, int z) { return at(x, y, z) == Block.AIR; }
        @Override public boolean fluidEmpty(int x, int y, int z) { return !fluid(at(x, y, z)); }
        @Override public boolean water(int x, int y, int z) { return at(x, y, z) == Block.WATER; }
        @Override public boolean opaqueFullCube(int x, int y, int z) { Block b = at(x, y, z); return cube(b) && b != Block.LEAVES; }
        @Override public boolean log(int x, int y, int z) { return at(x, y, z) == Block.LOG; }
        @Override public boolean leaves(int x, int y, int z) { return at(x, y, z) == Block.LEAVES; }
        @Override public boolean collisionEmpty(int x, int y, int z) { return !cube(at(x, y, z)); }
        @Override public boolean built(int x, int y, int z) { return at(x, y, z) == Block.PLANKS; }
        @Override public int seaLevel() { return 63; }
        @Override public int skyLight(int x, int y, int z) { return y >= 0 ? 15 : 0; }
        @Override public int motionTop(int x, int z) {
            for (int y = 40; y > -64; y--) if (at(x, y, z) != Block.AIR) return y + 1;
            return -64;
        }
        @Override public float fluidHeight(int x, int y, int z) { return fluid(at(x, y, z)) ? 8 / 9f : 0; }
        /** Stepped finely along the line: the first cell with a full cube, or water with {@code fluids}. */
        @Override public Cell ray(double ax, double ay, double az, double bx, double by, double bz, boolean fluids) {
            for (int i = 0; i <= 2000; i++) {
                double t = i / 2000.0;
                int x = (int) Math.floor(ax + (bx - ax) * t), y = (int) Math.floor(ay + (by - ay) * t), z = (int) Math.floor(az + (bz - az) * t);
                Block b = at(x, y, z);
                if (cube(b) || fluids && fluid(b)) return new Cell(x, y, z);
            }
            return null;
        }
    }

    private static void sweep(Sight sight, Scene scene, Cell feet) {
        double[] eye = {feet.x() + 0.5, feet.y() + 1.62, feet.z() + 0.5};
        for (int i = 0; i < 1000; i++) {
            sight.scan(scene, eye, feet);
            if (sight.swept()) break;
        }
    }

    /** A cave room two high under the ground, iron in its wall and iron behind the wall; a pond and a tree on the surface. */
    private static Scene scene() {
        var scene = new Scene();
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = -10; y <= -9; y++) scene.set(x, y, z, Block.AIR);
        scene.set(5, -10, 0, Block.IRON).set(6, -9, 0, Block.IRON);
        scene.set(10, -1, 10, Block.WATER);
        for (int y = 0; y <= 4; y++) scene.set(-10, y, -10, Block.LOG);
        scene.set(-10, 5, -10, Block.LEAVES);
        return scene;
    }

    @Test
    void oreAndLogsAreSeenInASightLineAndNotThroughRock() {
        var sight = new Sight();
        var scene = scene();
        sweep(sight, scene, new Cell(0, -10, 0));
        assertTrue(sight.all(Sight.Kind.IRON_ORE).contains(new Cell(5, -10, 0)), "the ore in the room's wall");
        assertFalse(sight.all(Sight.Kind.IRON_ORE).contains(new Cell(6, -9, 0)), "the ore behind the wall: no face to the air");
        assertEquals(0, sight.count(Sight.Kind.LOG), "the tree on the ground above, through the rock (F-22c215)");
        assertFalse(sight.all(Sight.Kind.WATER).contains(new Cell(10, -1, 10)), "the pond, through the rock: no sight line");
        assertFalse(sight.all(Sight.Kind.CAVE).isEmpty(), "the room's floor is a cave floor");
        sweep(sight, scene, new Cell(0, 0, 0));
        assertTrue(sight.all(Sight.Kind.LOG).contains(new Cell(-10, 2, -10)), "up there, the tree");
    }

    /** How many rows of a lake of {@code fluid} are seen from its shore, lines meeting each block of it up to {@code shape} high. */
    private static int rowsSeen(Block fluid, double shape) {
        var lake = new Scene() {
            @Override public Cell ray(double ax, double ay, double az, double bx, double by, double bz, boolean fluids) {
                int steps = 40_000;
                for (int i = 0; i <= steps; i++) {
                    double t = i / (double) steps, py = ay + (by - ay) * t;
                    int x = (int) Math.floor(ax + (bx - ax) * t), y = (int) Math.floor(py), z = (int) Math.floor(az + (bz - az) * t);
                    Block b = at(x, y, z);
                    if (b != Block.AIR && (b != fluid || fluids && py - y <= shape)) return new Cell(x, y, z);
                }
                return null;
            }
        };
        for (int z = 1; z < 32; z++) lake.set(0, -2, z, fluid).set(0, -1, z, Block.AIR);
        // Its eyes 2.73 over the surface, as from the wall of the native sea.
        double[] eye = {0.5, 1.62, 0.5};
        int rows = 0;
        for (int z = 1; z < 32; z++) if (Sight.visible(lake, eye, new Cell(0, -2, z))) rows++;
        return rows;
    }

    /**
     * F-22c226: why the mod asks the game for water's and lava's shapes at its start. Kept at their own height, a lake is seen far out from its shore; kept
     * as a full block, as a first look at deep water leaves them, only its nearest rows are.
     */
    @Test
    void aLakeIsSeenFarOutOnlyWhereTheGameKeepsItsWaterAtItsOwnHeight() {
        for (Block fluid : new Block[] {Block.WATER, Block.LAVA}) {
            int own = rowsSeen(fluid, 8 / 9f), full = rowsSeen(fluid, 1);
            assertTrue(own >= 20, fluid + " at its own height: " + own);
            assertTrue(full <= 9, fluid + " kept as a full block: " + full);
        }
    }

    /** F-22c214: a lit portal is known by a sight line, not through the rock by its face to the air of a cave of its own. */
    @Test
    void aPortalIsSeenInASightLineAndNotThroughRock() {
        var scene = scene();
        scene.set(4, -10, 2, Block.PORTAL);
        for (int x = 8; x <= 12; x++) for (int y = -10; y <= -9; y++) scene.set(x, y, 0, Block.AIR);
        scene.set(10, -10, 0, Block.PORTAL);
        var sight = new Sight();
        sweep(sight, scene, new Cell(0, -10, 0));
        assertEquals(java.util.Set.of(new Cell(4, -10, 2)), java.util.Set.copyOf(sight.all(Sight.Kind.PORTAL)));
    }

    /** Scans till the sweep under way has been read to its end. */
    private static int scans(Sight sight, Scene scene, Cell feet) {
        double[] eye = {feet.x() + 0.5, feet.y() + 1.62, feet.z() + 0.5};
        for (int i = 1; i < 5000; i++) {
            sight.scan(scene, eye, feet);
            if (sight.swept()) return i;
        }
        return 5000;
    }

    @Test
    void gravelIsKnownByAnOpenFaceInItsSightAndNotThroughRock() {
        var scene = scene(); // The room two high at -10, its own walls the rock.
        scene.set(20, -1, 0, Block.GRAVEL); // In the open ground, twenty off: a line to its middle meets the ground before it.
        scene.set(-20, 2, 0, Block.GRAVEL).set(-20, 1, 0, Block.STONE).set(-20, 0, 0, Block.STONE); // In a wall's face.
        scene.set(4, -11, 4, Block.GRAVEL).set(4, -11, -4, Block.OBSIDIAN); // In the room's floor, under the rock.
        var above = new Sight();
        sweep(above, scene, new Cell(0, 0, 0));
        assertFalse(Sight.visible(scene, new double[] {0.5, 1.62, 0.5}, new Cell(20, -1, 0)), "the other kinds' line, to its middle, misses it");
        assertEquals(java.util.Set.of(new Cell(20, -1, 0), new Cell(-20, 2, 0)), java.util.Set.copyOf(above.all(Sight.Kind.GRAVEL)), "in plain view, and none through the rock");
        assertEquals(0, above.count(Sight.Kind.OBSIDIAN));
        var below = new Sight();
        sweep(below, scene, new Cell(0, -10, 0));
        assertEquals(java.util.List.of(new Cell(4, -11, 4)), below.all(Sight.Kind.GRAVEL), "in the room, the room's own");
        assertEquals(java.util.List.of(new Cell(4, -11, -4)), below.all(Sight.Kind.OBSIDIAN));
        sweep(below, scene, new Cell(0, 0, 0));
        assertTrue(below.knows(Sight.Kind.GRAVEL, new Cell(4, -11, 4)), "seen once and left, still known");
    }

    @Test
    void whatItLaidBareOrPlacedItselfItHasSeen() {
        var scene = new Scene();
        scene.set(3, -5, 0, Block.AIR).set(4, -5, 0, Block.GRAVEL).set(3, -6, 0, Block.OBSIDIAN);
        var sight = new Sight();
        sight.edited(scene, new Cell(3, -5, 0));
        assertTrue(sight.knows(Sight.Kind.GRAVEL, new Cell(4, -5, 0)), "beside the cell it opened");
        assertTrue(sight.knows(Sight.Kind.OBSIDIAN, new Cell(3, -6, 0)));
    }

    @Test
    void aBlockSetBesideGravelTurnedAwayShowsItNothing() {
        var scene = new Scene();
        scene.set(4, -5, 0, Block.GRAVEL).set(5, -5, 0, Block.AIR).set(3, -5, 0, Block.PLANKS); // Its one open face is on the far side.
        var sight = new Sight();
        sight.edited(scene, new Cell(3, -5, 0));
        assertFalse(sight.knows(Sight.Kind.GRAVEL, new Cell(4, -5, 0)));
        scene.set(3, -5, 0, Block.GRAVEL).set(3, -4, 0, Block.AIR); // Gravel set down itself.
        sight.edited(scene, new Cell(3, -5, 0));
        assertTrue(sight.knows(Sight.Kind.GRAVEL, new Cell(3, -5, 0)));
        assertFalse(sight.knows(Sight.Kind.GRAVEL, new Cell(4, -5, 0)));
    }

    @Test
    void aBeachHoldsUpNoSweep() {
        var bare = new Scene();
        int without = scans(new Sight(), bare, new Cell(0, 0, 0));
        var beach = new Scene();
        for (int x = -32; x < 32; x++) for (int z = -32; z < 32; z++) beach.set(x, -1, z, Block.GRAVEL);
        var sight = new Sight();
        int with = scans(sight, beach, new Cell(0, 0, 0));
        assertTrue(with <= without, with + " scans to a sweep with a beach, " + without + " without");
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) assertTrue(sight.knows(Sight.Kind.GRAVEL, new Cell(x, -1, z)), "near by, in its first sweep: " + x + ", " + z);
    }

    /** The scene, and how many of the lines asked of it ended at a block. */
    private static final class Counted extends Scene {
        final Map<Cell, Integer> at = new HashMap<>();
        int rays;

        @Override
        public Cell ray(double x, double y, double z, double tx, double ty, double tz, boolean fluids) {
            rays++;
            at.merge(new Cell((int) Math.floor(tx), (int) Math.floor(ty), (int) Math.floor(tz)), 1, Integer::sum);
            return super.ray(x, y, z, tx, ty, tz, fluids);
        }
    }

    @Test
    void stoneIsKnownByAnOpenFaceInItsSightAndNotThroughRock() {
        var scene = scene(); // The room two high at -10, ten under the ground it stands on.
        var above = new Sight();
        sweep(above, scene, new Cell(0, 0, 0));
        assertTrue(above.knows(Sight.Kind.STONE, new Cell(3, -1, 3)), "the ground it stands on");
        assertTrue(above.all(Sight.Kind.STONE).stream().allMatch(c -> c.y() == -1), "nothing of the room under it");
        var below = new Sight();
        sweep(below, scene, new Cell(0, -10, 0));
        assertTrue(below.knows(Sight.Kind.STONE, new Cell(3, -11, 3)), "in the room, the room's own");
        assertTrue(below.all(Sight.Kind.STONE).stream().allMatch(c -> c.y() < -1), "and not the ground over it");
    }

    @Test
    void stoneNotSeenRestsTillTheEyesHaveMovedFour() {
        var scene = new Counted();
        for (int y = 0; y <= 2; y++) for (int z = -4; z <= 4; z++) scene.set(9, y, z, Block.PLANKS); // A screen of planks,
        Cell behind = new Cell(12, 0, 0); // and stone standing behind it.
        scene.set(12, 0, 0, Block.STONE);
        var sight = new Sight();
        scans(sight, scene, new Cell(0, 0, 0));
        for (int i = 0; i < 60; i++) sight.scan(scene, new double[] {0.5, 1.62, 0.5}, new Cell(0, 0, 0));
        int asked = scene.at.getOrDefault(behind, 0);
        assertTrue(asked > 0 && asked <= 15, "asked once: " + asked + " lines");
        for (int i = 0; i < 120; i++) sight.scan(scene, new double[] {3.5, 1.62, 0.5}, new Cell(3, 0, 0));
        assertEquals(asked, scene.at.get(behind), "three blocks on, not again");
        for (int i = 0; i < 120; i++) sight.scan(scene, new double[] {0.5, 1.62, 4.7}, new Cell(0, 0, 4));
        assertTrue(scene.at.get(behind) > asked, "past four, again");
        assertFalse(sight.knows(Sight.Kind.STONE, behind));
        for (int i = 0; i < 120; i++) sight.scan(scene, new double[] {0.5, 1.62, 20.5}, new Cell(0, 0, 20));
        assertTrue(sight.knows(Sight.Kind.STONE, behind), "round the screen, seen");
    }

    @Test
    void stoneNearItsEyesIsAskedAtEachPass() {
        var scene = new Scene();
        for (int y = 0; y <= 2; y++) for (int z = -4; z <= 4; z++) scene.set(2, y, z, Block.PLANKS);
        Cell behind = new Cell(4, 0, 0);
        scene.set(4, 0, 0, Block.STONE);
        var sight = new Sight();
        scans(sight, scene, new Cell(0, 0, 0));
        assertFalse(sight.knows(Sight.Kind.STONE, behind));
        for (int y = 0; y <= 2; y++) for (int z = -4; z <= 4; z++) scene.set(2, y, z, Block.AIR); // Another takes the screen away.
        for (int i = 0; i < 120; i++) sight.scan(scene, new double[] {0.5, 1.62, 0.5}, new Cell(0, 0, 0));
        assertTrue(sight.knows(Sight.Kind.STONE, behind), "seen without a step");
    }

    @Test
    void stoneItsDiggingLaidBareIsKnownAtOnceThoughItRested() {
        var scene = new Scene();
        var sight = new Sight();
        scene.set(9, -5, 0, Block.AIR); // A pocket in the rock it had asked of and not seen.
        scans(sight, scene, new Cell(0, 0, 0));
        assertFalse(sight.knows(Sight.Kind.STONE, new Cell(10, -5, 0)));
        scene.set(8, -5, 0, Block.AIR);
        sight.edited(scene, new Cell(9, -5, 0));
        assertTrue(sight.knows(Sight.Kind.STONE, new Cell(10, -5, 0)));
    }

    @Test
    void aLogIsKnownWhenAnyOfItsTreeIsSeen() {
        var scene = new Scene();
        for (int y = 0; y <= 4; y++) for (int z = -6; z <= 6; z++) scene.set(8, y, z, Block.PLANKS); // A wall five high.
        for (int y = 0; y <= 7; y++) scene.set(14, y, 0, Block.LOG); // A trunk behind it, its top over the wall,
        for (int y = 0; y <= 1; y++) scene.set(14, y, 5, Block.LOG); // and a stump that is not.
        var sight = new Sight();
        for (int i = 0; i < 3; i++) scans(sight, scene, new Cell(0, 0, 0));
        for (int y = 0; y <= 7; y++) assertTrue(sight.knows(Sight.Kind.LOG, new Cell(14, y, 0)), "of the tree, at " + y);
        assertFalse(sight.knows(Sight.Kind.LOG, new Cell(14, 0, 5)));
        assertFalse(sight.knows(Sight.Kind.LOG, new Cell(14, 1, 5)));
    }

    @Test
    void aTrunkUnderACrownInItsSightIsKnown() {
        var scene = new Scene();
        for (int y = 0; y <= 4; y++) for (int z = -6; z <= 6; z++) scene.set(8, y, z, Block.PLANKS);
        for (int y = 0; y <= 3; y++) scene.set(14, y, 0, Block.LOG); // All its logs behind the wall,
        for (int y = 4; y <= 8; y++) scene.set(14, y, 0, Block.LEAVES); // and its leaves over it.
        var sight = new Sight();
        for (int i = 0; i < 3; i++) scans(sight, scene, new Cell(0, 0, 0));
        for (int y = 0; y <= 3; y++) assertTrue(sight.knows(Sight.Kind.LOG, new Cell(14, y, 0)), "at " + y);
    }

    @Test
    void aCloseLookFindsNoStoneThroughRock() {
        var scene = new Scene();
        scene.set(3, -4, 0, Block.AIR); // A pocket under the ground it stands on.
        double[] eye = {0.5, 1.62, 0.5};
        for (Block block : new Block[] {Block.STONE, Block.LOG, Block.GRAVEL, Block.OBSIDIAN}) {
            scene.set(4, -4, 0, block).set(3, 0, 1, block); // One in the pocket's side, one in the open.
            var sight = new Sight();
            Sight.Kind kind = scene.kind(3, 0, 1);
            sight.look(scene, eye, new Cell(3, -2, 0), 3, 3, kind);
            assertFalse(sight.knows(kind, new Cell(4, -4, 0)), kind + " in the pocket");
            assertTrue(sight.knows(kind, new Cell(3, 0, 1)), kind + " in the open");
        }
    }

    @Test
    void stoneHoldsUpNoSweepAndNoOtherKind() {
        var scene = new Scene();
        scene.set(20, -1, 0, Block.GRAVEL);
        for (int x = -32; x < 32; x++) for (int z = -32; z < 32; z++) for (int y = -20; y < -2; y += 3) if ((x + z & 1) == 0) scene.set(x, y, z, Block.AIR); // Rock full of holes.
        var sight = new Sight();
        int with = scans(sight, scene, new Cell(0, 0, 0));
        assertTrue(with <= 40, with + " scans to a sweep");
        assertTrue(sight.knows(Sight.Kind.GRAVEL, new Cell(20, -1, 0)), "gravel has lines of its own");
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) assertTrue(sight.knows(Sight.Kind.STONE, new Cell(x, -1, z)), "near by, in its first sweep: " + x + ", " + z);
    }

    @Test
    void theSweepIsTheSectionsRoundThePlayersAndNoFurther() {
        var sight = new Sight();
        var scene = scene();
        // Forty-eight below the tree, two sections and more down: the sweep reaches a section up and down only.
        scene.set(0, -50, 0, Block.AIR).set(0, -49, 0, Block.AIR);
        sweep(sight, scene, new Cell(0, -50, 0));
        assertTrue(sight.all(Sight.Kind.LOG).isEmpty(), "no log seen from far below");
        assertEquals(Optional.empty(), sight.nearest(scene, Sight.Kind.LOG, new Cell(0, -50, 0), c -> true));
    }

    @Test
    void aLogIsATreesToChopFromTheGroundAtMostFiveBelowIt() {
        var scene = scene();
        assertEquals(Optional.of(new Cell(-10, 0, -10)), Sight.trunkFoot(scene, new Cell(-10, 4, -10)), "four over the ground");
        scene.set(-9, 2, -10, Block.PLANKS);
        assertEquals(Optional.empty(), Sight.trunkFoot(scene, new Cell(-10, 4, -10)), "a post built into planks is not a tree");
        var hanging = new Scene().set(3, 10, 3, Block.LOG).set(3, 9, 3, Block.LEAVES);
        assertEquals(Optional.empty(), Sight.trunkFoot(hanging, new Cell(3, 10, 3)), "held up by leaves");
        var high = new Scene().set(3, 8, 3, Block.LOG);
        assertEquals(Optional.empty(), Sight.trunkFoot(high, new Cell(3, 8, 3)), "eight over the ground: out of reach");
    }

    @Test
    void aShoreCellOfWaterItSawIsWaterThoughNotOpenWater() {
        var sight = new Sight();
        // A strip of water five wide, x 0..4, z 0..2, seen: land (not water to it) north of z 0.
        for (int x = 0; x <= 4; x++) for (int z = 0; z <= 2; z++) sight.remember(Sight.Kind.WATER, new Cell(x, 62, z));
        var from = new Cell(2, 63, 20);
        assertFalse(sight.seenOpenWaterToward(from, new Cell(2, 63, 0), 10), "land within two: not open water");
        assertTrue(sight.seenWaterColumn(2, 0), "yet the cell itself is water it saw");
        assertFalse(sight.seenWaterColumn(2, -1), "the column beyond: not seen as water");
    }

    /** A memory's changes, F-22c135j1: by its own act, a sight line to the cell, or arrival; never a read from afar. */
    private static java.util.List<String> listen(Sight sight) {
        var told = new java.util.ArrayList<String>();
        sight.onForgotten((kind, pos, why) -> told.add(kind + " " + pos.x() + "," + pos.y() + "," + pos.z() + " " + why));
        return told;
    }

    @Test
    void aLogFelledOutOfItsSightIsStillItsAnswerUntilItArrives() {
        var sight = new Sight();
        var scene = scene();
        var told = listen(sight);
        sweep(sight, scene, new Cell(-6, 0, -10));
        assertTrue(sight.all(Sight.Kind.LOG).contains(new Cell(-10, 0, -10)), "the trunk seen");
        // Felled while it is down in the cave room: no sight line reaches the trunk through the rock.
        for (int y = 0; y <= 4; y++) scene.set(-10, y, -10, Block.AIR);
        var room = new Cell(0, -10, 0);
        var kept = new java.util.ArrayList<String>();
        sight.onKeptUnseen((kind, pos, why) -> kept.add(kind + " " + pos.x() + "," + pos.y() + "," + pos.z()));
        sight.scan(scene, new double[] {0.5, -8.38, 0.5}, room);
        assertEquals(Optional.of(new Cell(-10, 0, -10)), sight.nearest(scene, Sight.Kind.LOG, room, c -> true),
                "out of its sight and reach the log is answered from memory");
        assertTrue(told.isEmpty(), "nothing forgotten from afar: " + told);
        assertTrue(kept.contains("LOG -10,0,-10"), "the ghost answered is told as kept unseen: " + kept);
        // It walks there: arriving, it finds the trunk gone, forgets it and says so.
        sight.scan(scene, new double[] {-8.5, 1.62, -9.5}, new Cell(-9, 0, -10));
        assertFalse(sight.all(Sight.Kind.LOG).contains(new Cell(-10, 0, -10)), "forgotten on arrival");
        assertTrue(told.contains("LOG -10,0,-10 REACHED"), "said as reached: " + told);
        assertEquals(Optional.empty(), sight.nearest(scene, Sight.Kind.LOG, new Cell(-9, 0, -10), c -> true), "no ghost left to walk back to");
    }

    @Test
    void aLogFelledInItsSightIsForgottenAtOnce() {
        var sight = new Sight();
        var scene = scene();
        var told = listen(sight);
        var feet = new Cell(0, 0, 0);
        sweep(sight, scene, feet);
        assertTrue(sight.all(Sight.Kind.LOG).contains(new Cell(-10, 0, -10)), "the trunk seen");
        scene.set(-10, 0, -10, Block.AIR);
        // Ten off, in the open: the answer it would choose is checked by a sight line and found gone; the next log answers.
        assertEquals(Optional.of(new Cell(-10, 1, -10)), sight.nearest(scene, Sight.Kind.LOG, feet, c -> c.y() <= 1));
        assertTrue(told.contains("LOG -10,0,-10 SEEN"), "said as seen: " + told);
        assertFalse(sight.all(Sight.Kind.LOG).contains(new Cell(-10, 0, -10)), "forgotten at once");
    }

    @Test
    void twoGhostsInARowAreEachForgottenOnArrivalAndNeitherReturnedTo() {
        var sight = new Sight();
        var scene = new Scene().set(10, 0, 0, Block.LOG).set(20, 0, 0, Block.LOG).set(-12, 0, 0, Block.LOG);
        var told = listen(sight);
        sweep(sight, scene, new Cell(0, 0, 0));
        assertEquals(3, sight.all(Sight.Kind.LOG).size(), "three logs seen");
        // Felled out of its sight: walls of stone between it and the first, and between the first and the second.
        for (int y = 0; y <= 3; y++) for (int z = -3; z <= 3; z++) scene.set(3, y, z, Block.STONE).set(15, y, z, Block.STONE);
        scene.set(10, 0, 0, Block.AIR).set(20, 0, 0, Block.AIR);
        var feet = new Cell(0, 0, 0);
        double[] eye = {0.5, 1.62, 0.5};
        sight.scan(scene, eye, feet);
        assertEquals(Optional.of(new Cell(10, 0, 0)), sight.nearest(scene, Sight.Kind.LOG, new Cell(9, 0, 0), c -> true), "the first ghost");
        sight.scan(scene, new double[] {9.5, 1.62, 0.5}, new Cell(9, 0, 0));
        var next = sight.nearest(scene, Sight.Kind.LOG, new Cell(19, 0, 0), c -> true);
        assertEquals(Optional.of(new Cell(20, 0, 0)), next, "the second, from where the first was");
        sight.scan(scene, new double[] {19.5, 1.62, 0.5}, new Cell(19, 0, 0));
        assertEquals(Optional.of(new Cell(-12, 0, 0)), sight.nearest(scene, Sight.Kind.LOG, new Cell(19, 0, 0), c -> true),
                "neither ghost returned to: the log still standing");
        assertTrue(told.contains("LOG 10,0,0 REACHED") && told.contains("LOG 20,0,0 REACHED"), "both said: " + told);
    }

    @Test
    void itsOwnBreakIsForgottenWhereverItIsAfter() {
        var sight = new Sight();
        var scene = scene();
        var told = listen(sight);
        sweep(sight, scene, new Cell(0, -10, 0));
        assertTrue(sight.all(Sight.Kind.IRON_ORE).contains(new Cell(5, -10, 0)), "the ore seen");
        scene.set(5, -10, 0, Block.AIR);
        sight.edited(scene, new Cell(5, -10, 0));
        assertFalse(sight.all(Sight.Kind.IRON_ORE).contains(new Cell(5, -10, 0)), "its own break forgotten");
        assertTrue(told.contains("IRON_ORE 5,-10,0 OWN_EDIT"), "said as its own: " + told);
        sight.edited(scene, new Cell(6, -9, 0));
        assertEquals(1, told.size(), "a cell it never remembered tells nothing: " + told);
    }

    @Test
    void anAnswerPastItsChecksIsSaidAsAGhostWhenItHasChanged() {
        var sight = new Sight();
        var scene = new Scene();
        var told = listen(sight);
        var kept = new java.util.ArrayList<String>();
        sight.onKeptUnseen((kind, pos, why) -> kept.add(kind + " " + pos.x() + "," + pos.y() + "," + pos.z()));
        for (int x = 3; x <= 11; x++) scene.set(x, 0, 0, Block.LOG);
        var feet = new Cell(0, 0, 0);
        sweep(sight, scene, feet);
        assertEquals(9, sight.all(Sight.Kind.LOG).size(), "nine logs seen in a row");
        for (int x = 3; x <= 11; x++) scene.set(x, 0, 0, Block.AIR);
        // All nine felled in its sight: eight checks let eight go, and the ninth is answered unchecked, said as a ghost.
        assertEquals(Optional.of(new Cell(11, 0, 0)), sight.nearest(scene, Sight.Kind.LOG, feet, c -> true));
        assertEquals(8, told.size(), "eight let go as seen: " + told);
        assertEquals(java.util.List.of("LOG 11,0,0"), kept, "the ninth said as kept unseen");
    }

    @Test
    void arrivalForgetsExactlyTheChangedMemoriesInItsBoxAndNothingElse() {
        // Every remembered cell round the feet, some changed and some not, some just outside the box: the scan lets go
        // exactly those in the box (two each way, three up) whose block has changed, and reads nothing to let go any other.
        var rng = new java.util.Random(1221);
        for (int trial = 0; trial < 50; trial++) {
            var sight = new Sight();
            var scene = new Scene();
            var told = listen(sight);
            var feet = new Cell(0, 5, 0);
            var expected = new java.util.TreeSet<String>();
            for (int x = -4; x <= 4; x++) for (int y = 2; y <= 10; y++) for (int z = -4; z <= 4; z++) {
                if (rng.nextInt(4) != 0) continue;
                var cell = new Cell(x, y, z);
                Block was = rng.nextBoolean() ? Block.LOG : Block.IRON;
                sight.remember(was == Block.LOG ? Sight.Kind.LOG : Sight.Kind.IRON_ORE, cell);
                boolean changed = rng.nextBoolean();
                scene.set(x, y, z, changed ? Block.AIR : was);
                boolean inBox = Math.abs(x) <= Sight.REACH && Math.abs(z) <= Sight.REACH && y >= feet.y() - Sight.REACH && y <= feet.y() + Sight.REACH + 1;
                if (changed && inBox) expected.add((was == Block.LOG ? "LOG " : "IRON_ORE ") + x + "," + y + "," + z + " REACHED");
            }
            sight.scan(scene, new double[] {0.5, 6.62, 0.5}, feet);
            assertEquals(expected, new java.util.TreeSet<>(told), "trial " + trial);
        }
    }
}
