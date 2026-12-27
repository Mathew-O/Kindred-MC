package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The fortress search's coverage (F-25c6v): which way it sets out and keeps on, by its own sight only, and when it turns
 * back. The turn back is logged "{@code <name> turns back toward its Nether entry at X, Y, Z: <why> (F-25c6v)}", its why
 * beginning "clock".
 *
 * FAR, STAGED: the arena is built to expose the real deficiency e40c10's 606 showed, that its headings flip and never
 * cover the fourth way; it is not typical terrain. Asked of both sides: the fortress seen within {@value #FAR_WATCH} ticks,
 * and no arm it has walked to its end entered again (more than {@value #REENTRY} in, from the middle) while an arm it has
 * not walked remains: the flip itself, whatever its pace. From the middle, four arms of open ground, {@value #ARM_WIDE}
 * wide and {@value #ARM_HIGH} high inside, {@value #ARM_LONG} long, netherrack under foot at y {@value #FEET_Y} (above the
 * lava sea's floor, 40, so no climb), bedrock walls and roof so no way is dug out sideways. Nether bricks,
 * {@value #BRICK} by {@value #BRICK} by {@value #BRICK}, stand at the end of one arm, {@value #FORTRESS_OUT} out: the arm
 * 90 degrees clockwise from the player's own tie side ({@code openest}'s side for a player, by its UUID), so its first
 * heading is never that arm and the stall turn (never the heading it had, nor its opposite) cannot reach it from another
 * arm's end. Nothing is written into its knowledge: the bricks must be seen.
 *
 * THICK, STAGED, a guard for the definition (the branch alone is asked): two arms, north and south of the middle (across
 * the line to its entry, which lies west, so the no-nearer bar treats both alike). The rock arm is narrow,
 * {@value #ARM_WIDE} wide, sealed in bedrock with unseen ground behind it; the open arm runs through a hall
 * {@value #HALL_WIDE} wide that it sees as it goes, so its side ground is seen. The fortress stands {@value #FORTRESS_OUT}
 * out down the open arm; the rock arm is its own tie side when that is north or south, else north. Asked as FAR. Counting
 * every unseen chunk keeps the rock arm's sector highest after it is walked out, and it is entered again; counting
 * frontier, a walked-out arm has none.
 *
 * LEAN, STAGED: open netherrack ground round the portal it comes out by ({@value #OPEN} each way, {@value #OPEN_HIGH}
 * high inside, bedrock shell); all its food one bread. Asked: {@value #LEAN_OUT} from its portal within {@value #LEAN_WATCH}
 * ticks, with no turn back.
 *
 * HOME, STAGED: the same ground, {@value #HOME_OPEN} each way, and a bedrock cell on it that it is shut in until its clock
 * turns it back, then opened. Asked: within {@value #HOME_WATCH} ticks of the turn it crosses home, no search walk run to
 * its end after the turn, and its hold ends, two of the watchdog's clocks from the turn; never back in before that.
 *
 * CLOCK, STAGED: the sealed room of F-25c6t1 ({@link NativeEndLegWatchdogGameTests#sealedRoom}), the watchdog's clock
 * {@value #CLOCK_TICKS} ticks ({@code stuckTicksForTest}). Asked: within {@value #CLOCK_WATCH} ticks, a turn back logged
 * for its clock, after the watchdog's own three moves and two quiet spells more (amended, ruling (e)).
 *
 * WOKE, STAGED: the same room and clock, its goal given there, so its way home is only a guess. Asked: no turn back in
 * {@value #WOKE_SPELLS} watchdog spells.
 *
 * WALLED and WINDOWED (F-22c214), STAGED: WOKE with a lit portal of the case's own outside the room, {@value #PORTAL_OFF} from its middle in a cell of air walled in bedrock. WALLED:
 * solid wall between; asked: it never knows of the portal, and no turn back, as WOKE. WINDOWED: that wall open one high at its eyes, too low to go through; asked: it knows of
 * the portal and turns back on its clock, for it has seen a way home. Fixed before any count: without the change WALLED fails at least 7 of 10 and WINDOWED passes; with it, both 40 of 40.
 *
 * Every case but WOKE: its End goal and kit, its crossing (a lit portal and ground to come out on), its place, and the mobs
 * (taken away each second).
 */
public final class NativeNetherCoverageGameTests implements FabricGameTest {
    static final int FAR_WATCH = 12000;
    static final int ARM_WIDE = 9, HALL_WIDE = 49, ARM_HIGH = 6, ARM_LONG = 230, FEET_Y = 45, FORTRESS_OUT = 200, BRICK = 5;
    /** An arm is walked to its end once it has stood this near its end wall. */
    static final int ARM_END = 12;
    /** Walking more than this far into an arm it has walked to the end, from the middle, is re-entering it. */
    static final int REENTRY = 16;
    static final int OPEN = 120, OPEN_HIGH = 6;
    /** LEAN: this far from its portal, within this watch. */
    static final int LEAN_OUT = 96, LEAN_WATCH = 2400;
    /** HOME: its open ground, its cell this far from its portal, and its watch from the turn. */
    static final int HOME_OPEN = 40, HOME_OFF = 24, HOME_WATCH = 2400;
    static final int CLOCK_TICKS = 300, CLOCK_WATCH = 4800;
    /** CLOCK's spells before its turn (amended, ruling (e)): the watchdog's own three moves, and two quiet spells after. */
    static final int CLOCK_SPELLS = 3 + 2;
    /** WOKE is watched for three spells past the one CLOCK turns back at. */
    static final int WOKE_SPELLS = CLOCK_SPELLS + 3;
    /** The turn back's line. */
    static final String TURNS_BACK = " turns back toward its Nether entry";

    // ---------------------------------------------------------------- FAR and THICK

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherCoverageFar", tickLimit = FAR_WATCH + 2400)
    public void aFortressDownTheArmItsTurnsNeverTakeIsSeenWithinTheWatch(TestContext context) {
        arms(context, "Faraway", false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherCoverageThick", tickLimit = FAR_WATCH + 2400)
    public void anArmWithRockBehindItIsNotTakenAgainOverTheOpenArmItHasNotWalked(TestContext context) {
        arms(context, "Thicket", true);
    }

    private static void arms(TestContext context, String name, boolean thick) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, FAR_WATCH + 2300);
        BlockPos[] middle = new BlockPos[1], bricks = new BlockPos[1];
        Direction[] arm = new Direction[1], own = new Direction[1];
        long[] set = {-1};
        boolean[] logged = {false};
        var decided = new Decided();
        double[] farthest = {0};
        // Its runs into the arms: arm, tick in (since set), farthest along, tick out (-1 while in it), a re-entry (1).
        List<long[]> runs = new ArrayList<>();
        java.util.Set<Direction> walkedOut = java.util.EnumSet.noneOf(Direction.class);
        int[] armCount = {4};
        String[] reentered = {null};
        Map<Direction, Integer> widths = new EnumMap<>(Direction.class);
        var sightings = Sightings.watch(context, name);
        String kase = thick ? "THICK" : "FAR";
        crossed(context, f, name, null, (stand) -> {
            var player = f.player();
            var nether = player.getServerWorld();
            own[0] = Direction.fromHorizontal(Math.floorMod((int) player.getUuid().getMostSignificantBits(), 4));
            if (thick) {
                Direction rock = own[0].getAxis() == Direction.Axis.Z ? own[0] : Direction.NORTH;
                arm[0] = rock.getOpposite();
                widths.put(rock, ARM_WIDE);
                widths.put(arm[0], HALL_WIDE);
                armCount[0] = 2;
            } else {
                arm[0] = own[0].rotateYClockwise();
                for (Direction d : Direction.Type.HORIZONTAL) widths.put(d, ARM_WIDE);
            }
            // The arena well east of the hall it came out in, clear of the crossing's portal: its entry lies west.
            middle[0] = new BlockPos(stand.getX() + ARM_LONG + 64, FEET_Y, stand.getZ());
            bricks[0] = arena(context, nether, middle[0], widths, arm[0]);
            placed(player, middle[0]);
            set[0] = context.getTick();
            int r = ARM_LONG + HALL_WIDE;
            Box scene = new Box(middle[0].getX() - r, FEET_Y - 4, middle[0].getZ() - r, middle[0].getX() + r, FEET_Y + ARM_HIGH + 4, middle[0].getZ() + r);
            context.runAtEveryTick(() -> {
                var pl = f.player();
                if (pl == null) return;
                int dx = pl.getBlockX() - middle[0].getX(), dz = pl.getBlockZ() - middle[0].getZ();
                long now = context.getTick() - set[0];
                Direction in = armOf(dx, dz, widths);
                if (in != null) {
                    int along = Math.abs(in.getAxis() == Direction.Axis.X ? dx : dz);
                    long[] run = runs.isEmpty() ? null : runs.getLast();
                    if (run == null || run[3] >= 0 || run[0] != in.getHorizontal()) {
                        // A new run from the middle into this arm: was the arm walked out, with an unwalked arm left?
                        run = new long[] {in.getHorizontal(), now, along, -1, walkedOut.contains(in) && walkedOut.size() < armCount[0] ? 1 : 0};
                        runs.add(run);
                    }
                    run[2] = Math.max(run[2], along);
                    if (run[4] == 1 && along > REENTRY && reentered[0] == null) {
                        reentered[0] = in + " re-entered " + along + " in at tick " + now + ", walked out " + walkedOut;
                    }
                    if (along >= ARM_LONG - ARM_END) walkedOut.add(in);
                } else if (!runs.isEmpty() && runs.getLast()[3] < 0) {
                    runs.getLast()[3] = now;
                }
                farthest[0] = Math.max(farthest[0], Math.hypot(dx, dz));
                if (context.getTick() % 20 == 0) discardMobs(nether, scene);
            });
        }, () -> {
            var player = f.player();
            // A decided case gives its outcome before anything else (amended after CI SPEED's mix x40: its fixture's deadline
            // stopped the runtime after a decided failure, and the check below read the player gone as "died").
            if (decided.again()) return;
            context.assertTrue(player != null && player.isAlive(), name + " died");
            long watched = context.getTick() - set[0];
            Integer seenAt = sightings.firstAt(bricks[0], BRICK + 2);
            if (seenAt == null && watched < FAR_WATCH) throw new GameTestException("Watching: " + progress(f));
            String path = runsText(runs);
            if (!logged[0]) {
                KindredMod.LOGGER.info("Nether coverage ({}): own side {}, fortress arm {}, seen {} ticks after it was set; runs {}; re-entry {}; farthest {} out; {} ticks watched; {}",
                        kase, own[0], arm[0], seenAt == null ? "never" : seenAt - set[0], path, reentered[0] == null ? "none" : reentered[0],
                        Math.round(farthest[0]), watched, progress(f));
                logged[0] = true;
            }
            decided.once(() -> {
                context.assertTrue(seenAt != null && seenAt - set[0] <= FAR_WATCH, GameTestMessages.cap(kase + ": the fortress down the " + arm[0] + " arm not seen in " + FAR_WATCH
                        + " ticks; own side " + own[0] + ", runs " + path + ", farthest " + Math.round(farthest[0]) + "; " + progress(f)));
                context.assertTrue(reentered[0] == null, GameTestMessages.cap(kase + ": an arm walked to its end entered again while an arm it had not walked remained: "
                        + reentered[0] + "; runs " + path));
            });
            f.runtime.stop();
        });
    }

    /**
     * The arm a player {@code dx, dz} from the middle stands in, or null in the middle: past the middle's half width along
     * an arm's axis, and within that arm's own half width across it.
     */
    private static Direction armOf(int dx, int dz, Map<Direction, Integer> widths) {
        int core = ARM_WIDE / 2 + 1;
        for (Direction d : widths.keySet()) {
            int along = dx * d.getOffsetX() + dz * d.getOffsetZ();
            Direction side = d.rotateYClockwise();
            int across = dx * side.getOffsetX() + dz * side.getOffsetZ();
            if (along > core && Math.abs(across) <= widths.get(d) / 2 + 1) return d;
        }
        return null;
    }

    /**
     * The arena round {@code middle} (its feet): an arm each way in {@code widths}, that wide inside; the bricks at the end
     * of {@code arm}, across its middle; returns the bricks' near corner. Kept ground, put back as the case ends.
     */
    private static BlockPos arena(TestContext context, ServerWorld nether, BlockPos middle, Map<Direction, Integer> widths, Direction arm) {
        int floor = FEET_Y - 1, roof = FEET_Y + ARM_HIGH, reach = ARM_LONG + 1;
        int core = ARM_WIDE / 2;
        for (Direction d : Direction.Type.HORIZONTAL) {
            int half = widths.containsKey(d) ? widths.get(d) / 2 : core;
            int length = widths.containsKey(d) ? reach : core + 1;
            Direction side = d.rotateYClockwise();
            // One block back behind its near end too: an arm wider than the middle has a face there that no other arm closes.
            BlockPos a = middle.offset(d, half > core ? -1 : 0).offset(side, -(half + 1)).withY(floor), b = middle.offset(d, length).offset(side, half + 1).withY(roof);
            BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), floor, Math.min(a.getZ(), b.getZ()));
            BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), roof, Math.max(a.getZ(), b.getZ()));
            forcedBox(context, nether, min, max);
            FixtureGround.keep(context, nether, min, max);
            for (BlockPos c : BlockPos.iterate(min, max)) {
                int along = (c.getX() - middle.getX()) * d.getOffsetX() + (c.getZ() - middle.getZ()) * d.getOffsetZ();
                int across = (c.getX() - middle.getX()) * side.getOffsetX() + (c.getZ() - middle.getZ()) * side.getOffsetZ();
                boolean floorCell = c.getY() == floor && Math.abs(across) <= half && along >= 0 && along < length;
                boolean inside = c.getY() > floor && c.getY() < roof && Math.abs(across) <= half && along >= 0 && along < length;
                // The arms meet in the middle: a cell inside any arm, or its floor, is never another arm's wall.
                if (!inside && !floorCell && inAnyArm(middle, c, widths, reach, core)) {
                    if (c.getY() > floor && c.getY() < roof) continue;
                    if (c.getY() == floor) continue;
                }
                BlockState state = inside ? Blocks.AIR.getDefaultState() : floorCell ? Blocks.NETHERRACK.getDefaultState() : Blocks.BEDROCK.getDefaultState();
                nether.setBlockState(c, state, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
        }
        Direction side = arm.rotateYClockwise();
        BlockPos corner = middle.offset(arm, FORTRESS_OUT).offset(side, -(BRICK / 2));
        for (int a = 0; a < BRICK; a++)
            for (int s = 0; s < BRICK; s++)
                for (int y = 0; y < BRICK && FEET_Y + y < roof; y++)
                    nether.setBlockState(corner.offset(arm, a).offset(side, s).withY(FEET_Y + y), Blocks.NETHER_BRICKS.getDefaultState(),
                            net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        return corner;
    }

    private static boolean inAnyArm(BlockPos middle, BlockPos c, Map<Direction, Integer> widths, int reach, int core) {
        for (Direction d : Direction.Type.HORIZONTAL) {
            int half = widths.containsKey(d) ? widths.get(d) / 2 : core;
            int length = widths.containsKey(d) ? reach : core + 1;
            Direction side = d.rotateYClockwise();
            int along = (c.getX() - middle.getX()) * d.getOffsetX() + (c.getZ() - middle.getZ()) * d.getOffsetZ();
            int across = (c.getX() - middle.getX()) * side.getOffsetX() + (c.getZ() - middle.getZ()) * side.getOffsetZ();
            // Behind its near end only as wide as the middle: a wide arm is not open there.
            if (along >= (Math.abs(across) <= core ? -core : 0) && along < length && Math.abs(across) <= half) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- LEAN

    /**
     * LEAN: little food in the bag is no reason to turn back (the food turn-back taken out, the lead's ruling: F-25c4eq's).
     * STAGED: open ground round its portal, and all its food one bread.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherCoverageLean", tickLimit = LEAN_WATCH + 2400)
    public void withLittleFoodInTheBagTheSearchGoesOn(TestContext context) {
        String name = "Leaner";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, LEAN_WATCH + 2300);
        BlockPos[] portal = new BlockPos[1];
        long[] set = {-1};
        double[] farthest = {0};
        int[] mostFood = {0};
        var decided = new Decided();
        var turns = Turns.watch(context, name, "");
        crossed(context, f, name, stand -> {
            portal[0] = stand;
            openGround(context, context.getWorld().getServer().getWorld(World.NETHER), stand, OPEN);
        }, stand -> {
            var player = f.player();
            var nether = player.getServerWorld();
            var inventory = player.getInventory();
            for (int slot = 0; slot < inventory.size(); slot++) {
                if (inventory.getStack(slot).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(slot, ItemStack.EMPTY);
            }
            inventory.insertStack(new ItemStack(Items.BREAD, 1));
            set[0] = context.getTick();
            Box scene = new Box(stand).expand(OPEN + 4, OPEN_HIGH + 4, OPEN + 4);
            context.runAtEveryTick(() -> {
                var pl = f.player();
                if (pl == null || pl.getServerWorld().getRegistryKey() != World.NETHER) return;
                farthest[0] = Math.max(farthest[0], Math.hypot(pl.getX() - (portal[0].getX() + 0.5), pl.getZ() - (portal[0].getZ() + 0.5)));
                mostFood[0] = Math.max(mostFood[0], carriedFood(pl));
                if (context.getTick() % 20 == 0) discardMobs(nether, scene);
            });
        }, () -> {
            if (decided.again()) return;
            var player = f.player();
            context.assertTrue(player != null && player.isAlive(), name + " died");
            long watched = context.getTick() - set[0];
            if (farthest[0] < LEAN_OUT && turns.first() == null && watched < LEAN_WATCH) throw new GameTestException("Watching: " + progress(f));
            KindredMod.LOGGER.info("Nether coverage (LEAN): {} out in {} ticks, at most {} food points in the bag, {} turn-back line(s); {}",
                    Math.round(farthest[0]), watched, mostFood[0], turns.count(), progress(f));
            decided.once(() -> {
                context.assertTrue(turns.first() == null, "LEAN: turned back with " + mostFood[0] + " food points in the bag, " + Math.round(farthest[0]) + " out");
                context.assertTrue(farthest[0] >= LEAN_OUT, GameTestMessages.cap("LEAN: " + Math.round(farthest[0]) + " out in " + LEAN_WATCH + " ticks, "
                        + LEAN_OUT + " wanted; " + progress(f)));
                context.assertTrue(mostFood[0] <= 6, "LEAN: not staged, " + mostFood[0] + " food points in the bag");
            });
            f.runtime.stop();
        });
    }

    // ---------------------------------------------------------------- HOME

    /**
     * HOME: turned back by its clock, it walks to its portal and crosses, and does not go back in until its hold has ended.
     * STAGED: open ground round its portal, a bedrock cell on it that it is shut in until the turn, then opened; its
     * watchdog's clock short.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherCoverageHome", tickLimit = CLOCK_WATCH + HOME_WATCH + 2400)
    public void turnedBackByItsClockItCrossesHomeAndIsHeldThereForAWhile(TestContext context) {
        String name = "Homer";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, CLOCK_WATCH + HOME_WATCH + 2300);
        BlockPos[] cell = new BlockPos[1];
        long[] set = {-1}, opened = {-1}, crossedOut = {-1}, backIn = {-1};
        boolean[] inNether = {true};
        var decided = new Decided();
        var turns = Turns.watch(context, name, "clock");
        var walks = SearchWalkEnds.watch(context, name);
        var mayGo = Said.watch(context, "mayGo-" + name, name + " may go back through");
        crossed(context, f, name, stand -> {
            var nether = context.getWorld().getServer().getWorld(World.NETHER);
            openGround(context, nether, stand, HOME_OPEN);
            cell[0] = stand.add(HOME_OFF, 0, 0);
            cell(nether, cell[0], true);
        }, stand -> {
            var player = f.player();
            var nether = player.getServerWorld();
            placed(player, cell[0]);
            f.runtime.campaignForTest(f.id).stuckTicksForTest(CLOCK_TICKS);
            set[0] = context.getTick();
            Box scene = new Box(stand).expand(HOME_OPEN + 4, OPEN_HIGH + 4, HOME_OPEN + 4);
            context.runAtEveryTick(() -> {
                var pl = f.player();
                if (pl == null) return;
                if (opened[0] < 0 && turns.first() != null) {
                    cell(nether, cell[0], false);
                    opened[0] = context.getTick();
                }
                boolean here = pl.getServerWorld().getRegistryKey() == World.NETHER;
                if (here != inNether[0]) {
                    inNether[0] = here;
                    if (!here && crossedOut[0] < 0) crossedOut[0] = context.getTick();
                    if (here && backIn[0] < 0) backIn[0] = context.getTick();
                }
                if (context.getTick() % 20 == 0) discardMobs(nether, scene);
            });
        }, () -> {
            if (decided.again()) return;
            var player = f.player();
            context.assertTrue(player != null && player.isAlive(), name + " died");
            Integer turned = turns.first(), free = mayGo.first();
            boolean over = turned == null ? context.getTick() - set[0] >= CLOCK_WATCH : context.getTick() - turned >= HOME_WATCH;
            if (free == null && backIn[0] < 0 && !over) throw new GameTestException("Watching: " + progress(f));
            int walksAfter = turned == null ? 0 : walks.since(turned);
            KindredMod.LOGGER.info("Nether coverage (HOME): turned back {}, crossed home {} after, let back {} after, back in {}, search walks ended after the turn {}; {}",
                    turned == null ? "never" : turned - set[0], turned == null || crossedOut[0] < 0 ? "never" : crossedOut[0] - turned,
                    turned == null || free == null ? "never" : free - turned, turned == null || backIn[0] < 0 ? "never" : backIn[0] - turned, walksAfter, progress(f));
            decided.once(() -> {
                context.assertTrue(turned != null, GameTestMessages.cap("HOME: no turn back for its clock in " + CLOCK_WATCH + " ticks; " + progress(f)));
                context.assertTrue(crossedOut[0] >= turned, GameTestMessages.cap("HOME: not across its portal in " + HOME_WATCH + " ticks of the turn; " + progress(f)));
                context.assertTrue(walksAfter == 0, "HOME: " + walksAfter + " search walk(s) ran to their end after the turn");
                context.assertTrue(free != null, GameTestMessages.cap("HOME: its hold not ended in " + HOME_WATCH + " ticks of the turn, back in "
                        + (backIn[0] < 0 ? "never" : backIn[0] - turned) + "; " + progress(f)));
                context.assertTrue(free - turned >= 2 * CLOCK_TICKS - 20, "HOME: let back " + (free - turned) + " ticks after the turn, " + 2 * CLOCK_TICKS + " wanted");
                context.assertTrue(backIn[0] < 0 || backIn[0] >= free, "HOME: back in before its hold ended");
            });
            f.runtime.stop();
        });
    }

    /** The cell round {@code feet}, five wide inside, its walls and floor bedrock; or opened, its walls air and its floor netherrack. */
    private static void cell(ServerWorld nether, BlockPos feet, boolean shut) {
        for (BlockPos c : BlockPos.iterate(feet.add(-3, -1, -3), feet.add(3, OPEN_HIGH - 1, 3))) {
            boolean floor = c.getY() < feet.getY();
            boolean wall = Math.abs(c.getX() - feet.getX()) == 3 || Math.abs(c.getZ() - feet.getZ()) == 3;
            BlockState state = shut && (wall || floor) ? Blocks.BEDROCK.getDefaultState()
                    : floor ? Blocks.NETHERRACK.getDefaultState() : Blocks.AIR.getDefaultState();
            nether.setBlockState(c, state, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    /** Open netherrack round {@code stand}, {@code out} out each way, {@value #OPEN_HIGH} high inside, in a bedrock shell. */
    private static void openGround(TestContext context, ServerWorld nether, BlockPos stand, int out) {
        int size = 2 * out + 1;
        BlockPos min = stand.add(-out, -2, -out), max = stand.add(out, OPEN_HIGH, out);
        forcedBox(context, nether, min, max);
        FixtureGround.keep(context, nether, min, max);
        for (BlockPos c : BlockPos.iterate(min, max)) {
            int x = c.getX() - min.getX(), y = c.getY() - min.getY(), z = c.getZ() - min.getZ();
            boolean shell = x == 0 || z == 0 || x == size - 1 || z == size - 1 || y == 0 || c.getY() == max.getY();
            BlockState state = shell ? Blocks.BEDROCK.getDefaultState() : y == 1 ? Blocks.NETHERRACK.getDefaultState() : Blocks.AIR.getDefaultState();
            nether.setBlockState(c, state, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    // ---------------------------------------------------------------- CLOCK

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherCoverageClock", tickLimit = CLOCK_WATCH + 2400)
    public void sealedInTwoSpellsWithNothingNewSeenItTurnsBack(TestContext context) {
        String name = "Clocker";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, CLOCK_WATCH + 2300);
        long[] set = {-1};
        int[] ticks = {-1};
        boolean[] logged = {false};
        var decided = new Decided();
        // The turn stamped with the spells' own clock (amended after smoke br7: one clock for both, the spells' count
        // ran a tick behind the test's in the same server tick).
        var turns = Turns.watch(context, name, "clock", () -> ticks[0]);
        var watchdog = WatchdogSpells.watch(context, name, () -> ticks[0], () -> f.player());
        crossed(context, f, name, null, (stand) -> {
            var player = f.player();
            var nether = player.getServerWorld();
            int ix = ((stand.getX() + 40) >> 3) << 3, iz = ((stand.getZ() - 16) >> 3) << 3;
            BlockPos feet = NativeEndLegWatchdogGameTests.sealedRoom(context, nether, ix, iz);
            placed(player, feet);
            f.runtime.campaignForTest(f.id).stuckTicksForTest(CLOCK_TICKS);
            set[0] = context.getTick();
            ticks[0] = 0;
            int y = NativeEndLegWatchdogGameTests.FEET_Y;
            Box scene = new Box(ix - 24, y - 24, iz - 24, ix + 29, y + 24, iz + 29);
            context.runAtEveryTick(() -> {
                if (ticks[0] >= 0) ticks[0]++;
                if (context.getTick() % 20 == 0) discardMobs(nether, scene);
            });
        }, () -> {
            var player = f.player();
            // A decided case gives its outcome before anything else (amended after CI SPEED's mix x40: its fixture's deadline
            // stopped the runtime after a decided failure, and the check below read the player gone as "died").
            if (decided.again()) return;
            context.assertTrue(player != null && player.isAlive(), name + " died");
            long watched = context.getTick() - set[0];
            Integer turned = turns.first();
            if (turned == null && watched < CLOCK_WATCH) throw new GameTestException("Watching: " + progress(f));
            var spells = watchdog.spells();
            long before = turned == null ? spells.size() : spells.stream().filter(s -> s.tick() <= turned).count();
            if (!logged[0]) {
                KindredMod.LOGGER.info("Nether coverage (CLOCK): turned back {}, {} watchdog spell(s) before it; spells {}; {}",
                        turned == null ? "never" : turned, before, WatchdogSpells.describe(spells), progress(f));
                logged[0] = true;
            }
            decided.once(() -> {
            context.assertTrue(turned != null, GameTestMessages.cap("CLOCK: no turn back for its clock in " + CLOCK_WATCH + " ticks; spells "
                    + WatchdogSpells.describe(spells) + "; " + progress(f)));
            // Amended (ruling (e): escalation after F-25c6t1's moves): two quiet spells counted after the watchdog's third.
            int wanted = CLOCK_SPELLS;
            context.assertTrue(before >= wanted, "CLOCK: turned back after " + before + " watchdog spell(s), " + wanted + " wanted");
            });
            f.runtime.stop();
        });
    }

    // ---------------------------------------------------------------- WOKE

    /**
     * WOKE: its way home only a guess (F-31k: its leg's first look is in the Nether with no portal about it and none
     * remembered, as after a restart), it does not turn back on its clock: there is no portal to go to, and turned back it
     * would never search again. STAGED: CLOCK's sealed room, put there before its goal is given; its watchdog's clock short.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherCoverageWoke", tickLimit = CLOCK_WATCH + 2400)
    public void withItsWayHomeOnlyGuessedItDoesNotTurnBack(TestContext context) { woke(context, "Woken"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherCoverageWalled", tickLimit = CLOCK_WATCH + 2400)
    public void aPortalBehindAWallIsNotKnownNorTurnedBackTo(TestContext context) { woke(context, "Walled"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherCoverageWindowed", tickLimit = CLOCK_WATCH + 2400)
    public void aPortalInItsSightIsKnownAndTurnedBackTo(TestContext context) { woke(context, "Windowed"); }

    /** How far from the room's middle WALLED's and WINDOWED's portal stands. */
    static final int PORTAL_OFF = 7;

    private static void woke(TestContext context, String name) {
        boolean portal = !name.equals("Woken"), seen = name.equals("Windowed");
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, CLOCK_WATCH + 2300);
        BlockPos[] feet = new BlockPos[1];
        long[] set = {-1};
        int[] ticks = {-1}, known = {-1};
        var decided = new Decided();
        var turns = Turns.watch(context, name, "clock", () -> ticks[0]);
        var watchdog = WatchdogSpells.watch(context, name, () -> ticks[0], () -> f.player());
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    BlockPos stand = NativeFortressWalkGameTests.standFor(context.getAbsolutePos(new BlockPos(3, 2, 3)));
                    int ix = ((stand.getX() + 40) >> 3) << 3, iz = ((stand.getZ() - 16) >> 3) << 3;
                    feet[0] = NativeEndLegWatchdogGameTests.sealedRoom(context, nether, ix, iz);
                    if (portal) portalOutside(context, nether, feet[0], seen);
                    var player = f.player();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.teleport(nether, feet[0].getX() + 0.5, feet[0].getY(), feet[0].getZ() + 0.5, java.util.Set.of(), 0, 0);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).stuckTicksForTest(CLOCK_TICKS);
                    set[0] = context.getTick();
                    ticks[0] = 0;
                    Box scene = new Box(feet[0]).expand(24);
                    context.runAtEveryTick(() -> {
                        ticks[0]++;
                        if (context.getTick() % 20 == 0) discardMobs(nether, scene);
                    });
                })
                .createAndAdd(() -> {
                    if (decided.again()) return;
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), name + " died");
                    if (known[0] < 0 && portal && f.runtime.campaignForTest(f.id).knowledge().knows(WorldKnowledge.Kind.PORTAL, feet[0].east(PORTAL_OFF))) known[0] = ticks[0];
                    int spells = watchdog.spells().size();
                    long watched = context.getTick() - set[0];
                    if (turns.first() == null && spells < WOKE_SPELLS && watched < CLOCK_WATCH) throw new GameTestException("Watching: " + progress(f));
                    KindredMod.LOGGER.info("Nether coverage ({}): {} watchdog spell(s) in {} ticks, turned back {}{}; {}", portal ? name : "WOKE", spells, watched,
                            turns.first() == null ? "never" : turns.first(), !portal ? "" : known[0] < 0 ? ", its portal never known" : ", its portal known from tick " + known[0], progress(f));
                    decided.once(() -> {
                        if (seen) {
                            context.assertTrue(known[0] >= 0, "WINDOWED: the portal in its sight never known");
                            context.assertTrue(turns.first() != null, "WINDOWED: no turn back in " + spells + " watchdog spell(s), a portal in its sight");
                            return;
                        }
                        context.assertTrue(known[0] < 0, "WALLED: a portal behind the wall known at tick " + known[0]);
                        context.assertTrue(turns.first() == null, "WOKE: turned back after " + spells + " watchdog spell(s) with no portal known");
                        context.assertTrue(spells >= WOKE_SPELLS, "WOKE: " + spells + " watchdog spell(s) in " + CLOCK_WATCH + " ticks, " + WOKE_SPELLS + " wanted");
                    });
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** A lit portal {@value #PORTAL_OFF} east of {@code feet}, in a cell of air of its own walled in bedrock; the room's wall between, open one high at the eyes with {@code window}. */
    private static void portalOutside(TestContext context, ServerWorld nether, BlockPos feet, boolean window) {
        BlockPos min = feet.add(3, -2, -4), max = feet.add(PORTAL_OFF + 3, 5, 5);
        FixtureGround.keep(context, nether, min, max);
        for (BlockPos c : BlockPos.iterate(min, max)) {
            boolean shell = c.getX() == min.getX() || c.getX() == max.getX() || c.getY() == min.getY() || c.getY() == max.getY() || c.getZ() == min.getZ() || c.getZ() == max.getZ();
            boolean open = window && c.getX() == min.getX() && c.getY() == feet.getY() + 1 && Math.abs(c.getZ() - feet.getZ()) <= 1;
            nether.setBlockState(c, (shell && !open ? Blocks.BEDROCK : Blocks.AIR).getDefaultState(), net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        NativeFortressWalkGameTests.portal(context, nether, feet.east(PORTAL_OFF));
    }

    // ---------------------------------------------------------------- shared

    /**
     * Its crossing: a lit portal, its goal and kit, and ground to come out on ({@code ground}, given the stand; a hall when
     * null); then {@code there} once it is through, and {@code check} each tick until it passes.
     */
    static void crossed(TestContext context, NativePaidSkillsGameTests.Fixture f, String name, Consumer<BlockPos> ground,
                                Consumer<BlockPos> there, Runnable check) {
        BlockPos[] stand = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var preNether = context.getWorld().getServer().getWorld(World.NETHER);
                    stand[0] = NativeFortressWalkGameTests.standFor(lit);
                    forced(context, preNether, stand[0], 8);
                    if (ground != null) ground.accept(stand[0]);
                    else NetherHall.build(context, preNether, stand[0], 4, 4, 1, Blocks.NETHERRACK.getDefaultState(), null, false);
                    NativeFortressWalkGameTests.portal(context, preNether, stand[0]);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + progress(f)))
                .createAndAdd(() -> there.accept(stand[0]))
                .createAndAdd(check)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    static void placed(net.minecraft.server.network.ServerPlayerEntity player, BlockPos feet) {
        player.extinguish();
        player.setVelocity(0, 0, 0);
        player.fallDistance = 0;
        player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYaw(), 0);
    }

    private static void discardMobs(ServerWorld nether, Box scene) {
        for (var mob : nether.getEntitiesByClass(MobEntity.class, scene, m -> true)) mob.discard();
    }

    /** Its runs as "ARM in-out (farthest)". */
    private static String runsText(List<long[]> runs) {
        var b = new StringBuilder("[");
        for (long[] r : runs) {
            if (b.length() > 1) b.append(", ");
            b.append(Direction.fromHorizontal((int) r[0])).append(' ').append(r[1]).append('-').append(r[3] < 0 ? "now" : String.valueOf(r[3]))
                    .append(" (").append(r[2]).append(r[4] == 1 ? ", re-entry" : "").append(')');
        }
        return b.append(']').toString();
    }

    static String progress(NativePaidSkillsGameTests.Fixture f) {
        return f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(f.id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
    }

    /** The chunks under {@code min} to {@code max}, held loaded until the case ends. */
    static void forcedBox(TestContext context, ServerWorld nether, BlockPos min, BlockPos max) {
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++)
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) nether.setChunkForced(cx, cz, true);
        FixtureGround.whenDone(context, () -> {
            for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++)
                for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) nether.setChunkForced(cx, cz, false);
        });
    }

    /** The chunks round {@code p}, {@code r} out, held loaded until the case ends. */
    private static void forced(TestContext context, ServerWorld nether, BlockPos p, int r) {
        forcedBox(context, nether, p.add(-r, 0, -r), p.add(r, 0, r));
    }

    /** A logged line, its case's tick when logged. */
    /**
     * A case scored once, at its own decision point (amended after the branch's first x20: FAR's run A4 failed at N and
     * passed on a later retry, its fortress seen after the watch). The first call runs the asserts and keeps the outcome;
     * every later call gives that outcome again, a failure as the same failure.
     */
    static final class Decided {
        private boolean done;
        private RuntimeException failure;

        /** A decided case's outcome again: true when it passed, its failure thrown when it failed; false while undecided. */
        boolean again() {
            if (!done) return false;
            if (failure != null) throw failure;
            return true;
        }

        void once(Runnable asserts) {
            if (!done) {
                done = true;
                try {
                    asserts.run();
                } catch (RuntimeException e) {
                    failure = e;
                }
            }
            if (failure != null) throw failure;
        }
    }

    private abstract static class Lines {
        final List<long[]> seen = new java.util.concurrent.CopyOnWriteArrayList<>();
        /** What each line is stamped with; the test's tick when null. */
        java.util.function.IntSupplier stamp;

        void listen(TestContext context, String id, java.util.function.Function<String, long[]> parse) {
            var appender = new org.apache.logging.log4j.core.appender.AbstractAppender(id, null, null, true,
                    org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
                @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                    long[] hit = parse.apply(event.getMessage().getFormattedMessage());
                    if (hit != null) { hit[0] = stamp != null ? stamp.getAsInt() : context.getTick(); seen.add(hit); }
                }
            };
            var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
            var root = logContext.getConfiguration().getRootLogger();
            appender.start();
            root.addAppender(appender, null, null);
            logContext.updateLoggers();
            FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        }
    }

    /** {@code name}'s "sees a fortress at X, Y, Z" lines. */
    static final class Sightings extends Lines {
        static Sightings watch(TestContext context, String name) {
            var watched = new Sightings();
            var pattern = java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(name) + " sees a fortress at (-?\\d+), (-?\\d+), (-?\\d+)");
            watched.listen(context, "fortressSightings-" + name, line -> {
                var m = pattern.matcher(line);
                return m.find() ? new long[] {0, Long.parseLong(m.group(1)), Long.parseLong(m.group(2)), Long.parseLong(m.group(3))} : null;
            });
            return watched;
        }

        /** The tick of the first sighting within {@code within} of {@code at}, or null. */
        Integer firstAt(BlockPos at, int within) {
            for (long[] s : seen) {
                if (Math.abs(s[1] - at.getX()) <= within && Math.abs(s[2] - at.getY()) <= within && Math.abs(s[3] - at.getZ()) <= within) return (int) s[0];
            }
            return null;
        }
    }

    /** {@code name}'s turn-back lines whose why begins {@code why}. */
    static final class Turns extends Lines {
        static Turns watch(TestContext context, String name, String why) {
            return watch(context, name, why, null);
        }

        /** As {@link #watch(TestContext, String, String)}, each line stamped with {@code tick} instead of the test's tick. */
        static Turns watch(TestContext context, String name, String why, java.util.function.IntSupplier tick) {
            var watched = new Turns();
            watched.stamp = tick;
            String head = name + TURNS_BACK;
            watched.listen(context, "turnsBack-" + name, line -> {
                if (!line.startsWith(head) || !line.contains(": " + why)) return null;
                return new long[] {0};
            });
            return watched;
        }

        /** The tick of the first, or null. */
        Integer first() {
            return seen.isEmpty() ? null : (int) seen.getFirst()[0];
        }

        int count() { return seen.size(); }
    }

    /** The lines that begin with a text, by tick. */
    static final class Said extends Lines {
        static Said watch(TestContext context, String id, String head) {
            var watched = new Said();
            watched.listen(context, id, line -> line.startsWith(head) ? new long[] {0} : null);
            return watched;
        }

        /** The tick of the first, or null. */
        Integer first() {
            return seen.isEmpty() ? null : (int) seen.getFirst()[0];
        }
    }

    /**
     * Whether a walk's label is the fortress search's own walk out: its explore, made way or cut through, "for a fortress",
     * or a step of one. The fixture's own reading, so it runs on main as well; the code's is pinned by its unit test.
     */
    static boolean searchWalk(String label) {
        return (label.startsWith("Explore ") || label.startsWith("Make a way ") || label.startsWith("Cut through "))
                && (label.endsWith(" for a fortress") || label.contains(" for a fortress: "));
    }

    /** The nourishment of the food {@code player} carries, in hunger points. */
    static int carriedFood(net.minecraft.server.network.ServerPlayerEntity player) {
        int carried = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            var stack = inventory.getStack(slot);
            var nourishing = stack.get(net.minecraft.component.DataComponentTypes.FOOD);
            if (nourishing != null) carried += nourishing.nutrition() * stack.getCount();
        }
        return carried;
    }

    /** {@code name}'s fortress search walks that ran to their end ({@link #searchWalk}), by tick. */
    static final class SearchWalkEnds extends Lines {
        static SearchWalkEnds watch(TestContext context, String name) {
            var watched = new SearchWalkEnds();
            String head = name + " native_goto COMPLETED [";
            watched.listen(context, "searchWalkEnds-" + name, line -> {
                if (!line.startsWith(head) || !line.endsWith("]")) return null;
                String label = line.substring(head.length(), line.length() - 1);
                return searchWalk(label) ? new long[] {0} : null;
            });
            return watched;
        }

        /** How many ended at or after {@code tick}. */
        int since(long tick) {
            int n = 0;
            for (long[] s : seen) if (s[0] >= tick) n++;
            return n;
        }
    }
}
