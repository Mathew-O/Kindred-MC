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
 * beginning "food" or "clock".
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
 * FOOD, STAGED: open netherrack ground round the portal it comes out by ({@value #OPEN} each way, {@value #OPEN_HIGH}
 * high inside, bedrock shell); its food two bread; at {@value #FOOD_OUT} out one bread taken away (as one eaten would be).
 * Asked: within {@value #FOOD_WATCH} ticks of that, a turn back logged for food, after which its distance across to the
 * portal, taken in the Nether only, is never more than it was at the turn and its coast's bound ({@link #turnAllowance}) and
 * comes to within {@value #HOME_NEAR}; no search walk runs to its end after the turn; it crosses its portal out; and for
 * {@value #REENTRY_WATCH} ticks after, never back in with no more food than the turn's threshold (amended after smoke br5
 * and ruling b).
 *
 * CLOCK, STAGED: the sealed room of F-25c6t1 ({@link NativeEndLegWatchdogGameTests#sealedRoom}), the watchdog's clock
 * {@value #CLOCK_TICKS} ticks ({@code stuckTicksForTest}). Asked: within {@value #CLOCK_WATCH} ticks, a turn back logged
 * for its clock, after the watchdog's own three moves and two quiet spells more (amended, ruling (e)).
 *
 * Every case: its End goal and kit, its crossing (a lit portal and ground to come out on), its place, and the mobs
 * (taken away each second).
 */
public final class NativeNetherCoverageGameTests implements FabricGameTest {
    static final int FAR_WATCH = 12000;
    static final int ARM_WIDE = 9, HALL_WIDE = 49, ARM_HIGH = 6, ARM_LONG = 230, FEET_Y = 45, FORTRESS_OUT = 200, BRICK = 5;
    /** An arm is walked to its end once it has stood this near its end wall. */
    static final int ARM_END = 12;
    /** Walking more than this far into an arm it has walked to the end, from the middle, is re-entering it. */
    static final int REENTRY = 16;
    static final int OPEN = 120, OPEN_HIGH = 6, FOOD_OUT = 48, FOOD_WATCH = 6000, HOME_NEAR = 16;
    /** FOOD's watch on after it crosses out, for a crossing back in (amendment, ruling b): two minutes of game time. */
    static final int REENTRY_WATCH = 2400;
    /**
     * FOOD's allowance past where it turned, per run from the body's own state (amended after smoke br5: momentum; after
     * br8's cancel mid-jump: the body's own speed): its horizontal speed v, read at the tick its walk is cancelled (else at
     * the turn line), carries it on for {@value #DECISION_TICKS} ticks, the turn's structural latency (taken in the
     * ROUTINE_GOALS slice, {@code executeOptionalSlice} then {@code evaluateScheduledRoutineCandidates}, and the walk ended
     * at the next tick's interrupt check; br6 measured 0.91), then coasts v f/(1-f) with vanilla's friction f,
     * {@value #GROUND_KEEP} a tick on the ground and {@value #AIR_KEEP} in the air. The air series is an upper bound:
     * landing switches it to the ground's.
     */
    static final int DECISION_TICKS = 2;
    static final double GROUND_KEEP = 0.546, AIR_KEEP = 0.91;

    static double turnAllowance(double speed, boolean onGround) {
        double keep = onGround ? GROUND_KEEP : AIR_KEEP;
        return speed * DECISION_TICKS + speed * keep / (1 - keep);
    }
    static final int CLOCK_TICKS = 300, CLOCK_WATCH = 4800;
    /** CLOCK's spells before its turn (amended, ruling (e)): the watchdog's own three moves, and two quiet spells after. */
    static final int CLOCK_SPELLS = 3 + 2;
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
            BlockPos a = middle.offset(side, -(half + 1)).withY(floor), b = middle.offset(d, length).offset(side, half + 1).withY(roof);
            BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), floor, Math.min(a.getZ(), b.getZ()));
            BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), roof, Math.max(a.getZ(), b.getZ()));
            forcedBox(context, nether, min, max);
            FixtureGround.keep(context, nether, min, max);
            for (BlockPos c : BlockPos.iterate(min, max)) {
                int along = (c.getX() - middle.getX()) * d.getOffsetX() + (c.getZ() - middle.getZ()) * d.getOffsetZ();
                int across = (c.getX() - middle.getX()) * side.getOffsetX() + (c.getZ() - middle.getZ()) * side.getOffsetZ();
                boolean floorCell = c.getY() == floor && Math.abs(across) <= half && along < length;
                boolean inside = c.getY() > floor && c.getY() < roof && Math.abs(across) <= half && along < length;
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
            if (along >= -core && along < length && Math.abs(across) <= half) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- FOOD

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherCoverageFood", tickLimit = FOOD_WATCH + REENTRY_WATCH + 4800)
    public void withTooLittleFoodForTheWayHomeAndAMealItTurnsBackToItsPortal(TestContext context) {
        String name = "Hungerer";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, FOOD_WATCH + REENTRY_WATCH + 4700);
        BlockPos[] portal = new BlockPos[1];
        long[] staged = {-1}, crossedOut = {-1};
        double[] atTurn = {-1}, worst = {0}, nearest = {Double.MAX_VALUE};
        Integer[] turnedAt = {null};
        boolean[] logged = {false}, inNether = {true};
        var decided = new Decided();
        // Its crossings after the turn: out of the Nether, back in, and back in with no more food than turned it.
        int[] outs = {0}, ins = {0}, loopIns = {0};
        var turns = Turns.watch(context, name, "food");
        var walks = SearchWalkEnds.watch(context, name);
        // The body's state where its coast starts: at its walk's cancel for the turn, else at the turn line.
        var coast = BodyAt.watch(context, "coast-" + name, f::player, line -> line.startsWith(name + " native_goto CANCELLED: Turned back toward its portal"));
        var atTurnLine = BodyAt.watch(context, "turnBody-" + name, f::player, line -> line.startsWith(name + TURNS_BACK) && line.contains(": food"));
        crossed(context, f, name, (stand) -> {
            // Its ground: open netherrack round the portal it comes out by.
            portal[0] = stand;
            openGround(context, context.getWorld().getServer().getWorld(World.NETHER), stand);
        }, (stand) -> {
            var player = f.player();
            var nether = player.getServerWorld();
            // STAGED: its food two bread.
            var inventory = player.getInventory();
            for (int slot = 0; slot < inventory.size(); slot++) {
                if (inventory.getStack(slot).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(slot, ItemStack.EMPTY);
            }
            inventory.insertStack(new ItemStack(Items.BREAD, 2));
            Box scene = new Box(stand.getX() - OPEN - 4, stand.getY() - 4, stand.getZ() - OPEN - 4, stand.getX() + OPEN + 4, stand.getY() + OPEN_HIGH + 4, stand.getZ() + OPEN + 4);
            context.runAtEveryTick(() -> {
                var pl = f.player();
                if (pl == null) return;
                boolean here = pl.getServerWorld().getRegistryKey() == World.NETHER;
                if (here != inNether[0]) {
                    inNether[0] = here;
                    if (turnedAt[0] != null && !here) {
                        outs[0]++;
                        if (crossedOut[0] < 0) crossedOut[0] = context.getTick();
                    }
                    if (turnedAt[0] != null && here) {
                        ins[0]++;
                        // Back in with no more food than the turn's threshold: a crossing loop (amendment, ruling b).
                        if (carriedFood(pl) <= turns.threshold()) loopIns[0]++;
                    }
                }
                // Samples in the Nether only (amended after smoke br5: dimension): the overworld's coordinates are not its distance.
                if (!here) return;
                double off = Math.hypot(pl.getX() - (portal[0].getX() + 0.5), pl.getZ() - (portal[0].getZ() + 0.5));
                // STAGED: at its distance out, one bread taken away, as one eaten would be.
                if (staged[0] < 0 && off >= FOOD_OUT) {
                    var inv = pl.getInventory();
                    for (int slot = 0; slot < inv.size(); slot++) {
                        if (inv.getStack(slot).isOf(Items.BREAD)) { inv.getStack(slot).decrement(1); break; }
                    }
                    staged[0] = context.getTick();
                }
                if (turnedAt[0] == null && turns.first() != null) {
                    turnedAt[0] = turns.first();
                    atTurn[0] = off;
                }
                if (turnedAt[0] != null && crossedOut[0] < 0) {
                    worst[0] = Math.max(worst[0], off);
                    nearest[0] = Math.min(nearest[0], off);
                }
                if (context.getTick() % 20 == 0) discardMobs(nether, scene);
            });
        }, () -> {
            var player = f.player();
            // A decided case gives its outcome before anything else (amended after CI SPEED's mix x40: its fixture's deadline
            // stopped the runtime after a decided failure, and the check below read the player gone as "died").
            if (decided.again()) return;
            context.assertTrue(player != null && player.isAlive(), name + " died");
            long since = staged[0] < 0 ? -1 : context.getTick() - staged[0];
            boolean out = crossedOut[0] >= 0;
            // Watched on for its crossings once out: a run that never gets out is watched to its end.
            if (out ? context.getTick() - crossedOut[0] < REENTRY_WATCH : (staged[0] < 0 || since < FOOD_WATCH)) {
                throw new GameTestException("Watching: " + progress(f));
            }
            int walksAfter = turnedAt[0] == null ? 0 : walks.since(turnedAt[0]);
            long[] body = coast.first() != null ? coast.first() : atTurnLine.first();
            double speed = body == null ? 0 : body[1] / 1e6;
            boolean ground = body != null && body[2] == 1;
            double allowance = turnAllowance(speed, ground);
            if (!logged[0]) {
                KindredMod.LOGGER.info("Nether coverage (FOOD): staged at {}, turned back {}, {} off at the turn, farthest after {} (+{}), nearest after {}, "
                        + "search walks ended after the turn {}, threshold {}, crossings after the turn {} out {} in ({} with no more food), turn lines {}; "
                        + "coast from {} at tick {} (turn {}): speed {}, {}, bound {}; {}",
                        staged[0], turnedAt[0] == null ? "never" : turnedAt[0] - staged[0], String.format(java.util.Locale.ROOT, "%.2f", atTurn[0]),
                        String.format(java.util.Locale.ROOT, "%.2f", worst[0]), String.format(java.util.Locale.ROOT, "%.2f", worst[0] - atTurn[0]),
                        nearest[0] == Double.MAX_VALUE ? "-" : Math.round(nearest[0]), walksAfter, turns.threshold(), outs[0], ins[0], loopIns[0],
                        turns.count(), coast.first() != null ? "the cancel" : atTurnLine.first() != null ? "the turn line" : "-",
                        body == null ? "-" : body[0], turnedAt[0], String.format(java.util.Locale.ROOT, "%.3f", speed), ground ? "on the ground" : "in the air",
                        String.format(java.util.Locale.ROOT, "%.2f", allowance), progress(f));
                logged[0] = true;
            }
            decided.once(() -> {
            context.assertTrue(turnedAt[0] != null, GameTestMessages.cap("FOOD: no turn back for food in " + FOOD_WATCH + " ticks of its bread taken; " + progress(f)));
            context.assertTrue(worst[0] <= atTurn[0] + allowance, "FOOD: farther from its portal after the turn (" + String.format(java.util.Locale.ROOT, "%.2f", worst[0])
                    + ") than at it (" + String.format(java.util.Locale.ROOT, "%.2f", atTurn[0]) + ") and its coast's bound " + String.format(java.util.Locale.ROOT, "%.2f", allowance));
            context.assertTrue(walksAfter == 0, "FOOD: " + walksAfter + " search walk(s) ran to their end after the turn");
            context.assertTrue(nearest[0] <= HOME_NEAR, "FOOD: not back within " + HOME_NEAR + " of its portal: nearest " + Math.round(nearest[0]));
            context.assertTrue(out, "FOOD: never crossed its portal out of the Nether after the turn");
            context.assertTrue(loopIns[0] == 0, "FOOD: back into the Nether " + loopIns[0] + " time(s) with no more food than turned it back");
            });
            f.runtime.stop();
        });
    }

    /** Open netherrack round {@code stand}, {@value #OPEN} out each way, {@value #OPEN_HIGH} high inside, in a bedrock shell. */
    private static void openGround(TestContext context, ServerWorld nether, BlockPos stand) {
        int size = 2 * OPEN + 1;
        BlockPos min = stand.add(-OPEN, -2, -OPEN), max = stand.add(OPEN, OPEN_HIGH, OPEN);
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

    // ---------------------------------------------------------------- shared

    /**
     * Its crossing: a lit portal, its goal and kit, and ground to come out on ({@code ground}, given the stand; a hall when
     * null); then {@code there} once it is through, and {@code check} each tick until it passes.
     */
    private static void crossed(TestContext context, NativePaidSkillsGameTests.Fixture f, String name, Consumer<BlockPos> ground,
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

    private static void placed(net.minecraft.server.network.ServerPlayerEntity player, BlockPos feet) {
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

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        return f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(f.id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
    }

    /** The chunks under {@code min} to {@code max}, held loaded until the case ends. */
    private static void forcedBox(TestContext context, ServerWorld nether, BlockPos min, BlockPos max) {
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
        private static final java.util.regex.Pattern FOOD_NEED = java.util.regex.Pattern.compile(" is (\\d+\\.\\d), and a meal (\\d+)");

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
                // A food turn's threshold, in tenths: the walk back's cost and the meal it keeps.
                var m = FOOD_NEED.matcher(line);
                long tenths = m.find() ? Math.round((Double.parseDouble(m.group(1)) + Integer.parseInt(m.group(2))) * 10) : -1;
                return new long[] {0, tenths};
            });
            return watched;
        }

        /** The tick of the first, or null. */
        Integer first() {
            return seen.isEmpty() ? null : (int) seen.getFirst()[0];
        }

        /** The first food turn's threshold in hunger points, or -1. */
        double threshold() {
            return seen.isEmpty() || seen.getFirst()[1] < 0 ? -1 : seen.getFirst()[1] / 10.0;
        }

        int count() { return seen.size(); }
    }

    /** The body's horizontal speed (millionths) and on-ground flag (1 or 0) at each matching line, by tick. */
    static final class BodyAt extends Lines {
        static BodyAt watch(TestContext context, String id, java.util.function.Supplier<net.minecraft.server.network.ServerPlayerEntity> body,
                            java.util.function.Predicate<String> match) {
            var watched = new BodyAt();
            watched.listen(context, id, line -> {
                if (!match.test(line)) return null;
                var pl = body.get();
                if (pl == null) return null;
                var v = pl.getVelocity();
                return new long[] {0, Math.round(Math.hypot(v.x, v.z) * 1e6), pl.isOnGround() ? 1 : 0};
            });
            return watched;
        }

        long[] first() {
            return seen.isEmpty() ? null : seen.getFirst();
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
