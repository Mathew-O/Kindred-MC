package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player deep in the ground whose pickaxes have worn out walks out by the way it came in, down
 * through its dips and up again, instead of punching a new way up through the rock.
 *
 * Technical, STAGED (F-25c6k16): solid stone with a player's own way through it, cell for cell from the run's goal lines
 * (loops cut, every one a step), its way in set through the campaign's fixture setter, and the portal goal wanting logs.
 * STAGED A is 303 Kindred's in e40c12r from where its last pickaxe wore out at Y=36, down to 19 and up again, its last climb
 * cut 13 blocks short; B the same with one cell of it filled in; C is 101 Kindred's in e40c12r from under its lake at Y=45,
 * down to 36 and 19, with 60 blocks of one straight corridor taken out and its last climb cut 9 short, the lake staged over
 * its start. D is A's from its bottom, 26 under daylight, shut in on every side by its own night's shelter. Passes once it
 * is under open sky. E is 101 Sol's in e40c13, which goes down 16 before it goes up, its four dirt cells filled in. F is
 * 20261030 Echo's there, whose way out goes down 27 to a rise of three it cannot walk: it must not go down it, {@value
 * #LOWER} blocks lower at most in {@value #WATCHED} ticks, and climb by hand as today (Amendment 3). ROOFED is a short
 * level way to where it last saw the sky, {@value #ROOF} of dirt over it since: it climbs out by hand and is not brought back there after each
 * step up (F-25c6k16d). GUARD 1, a new pickaxe and a spare: today's climb. GUARD 2, the way shut by
 * bedrock a few cells on: given up for the climb within {@value #GIVEN_UP} ticks, and not asked for again. A player out on top
 * before the case ends came into that same way again from its open end, and led back out of it, which the case took for the
 * shut way asked for again: so once it stands under open sky the way beyond the bedrock is filled in (F-25c4hg).
 */
public final class NativeWayBackGameTests implements FabricGameTest {
    /** From where it stands to daylight, from the lowest corner of its box. */
    static final String DEEP = ""
            + "3,17,32 4,16,32 4,15,31 5,14,31 5,13,30 5,12,29 5,11,28 6,10,28 6,9,27 6,8,26 5,7,26 5,7,25 4,6,25 3,5,25 3,4,24 2,3,24 1,2,24 0,1,24 0,0,25 0,0,26 "
            + "0,0,27 0,0,28 0,0,29 0,0,30 0,0,31 0,0,32 0,0,33 0,0,34 0,0,35 0,0,36 0,0,37 0,0,38 0,0,39 0,0,40 0,0,41 0,0,42 0,0,43 1,0,43 2,0,43 3,0,43 3,0,42 "
            + "3,0,41 3,0,40 3,0,39 3,0,38 3,0,37 3,0,36 3,0,35 3,0,34 3,0,33 3,0,32 3,0,31 3,0,30 3,0,29 3,0,28 3,0,27 3,0,26 3,0,25 3,0,24 3,0,23 4,0,23 5,0,23 "
            + "6,0,23 6,0,24 6,0,25 6,0,26 6,0,27 6,0,28 6,0,29 6,0,30 6,0,31 6,0,32 6,0,33 6,0,34 6,0,35 6,0,36 6,0,37 6,0,38 6,0,39 6,0,40 6,0,41 6,0,42 6,0,43 "
            + "7,0,43 8,0,43 9,0,43 9,0,42 9,0,41 9,0,40 9,0,39 9,0,38 9,0,37 9,0,36 9,0,35 9,0,34 9,0,33 9,0,32 9,0,31 9,0,30 9,0,29 9,0,28 9,0,27 9,0,26 10,0,26 "
            + "11,0,26 12,0,26 12,0,27 12,0,28 12,0,29 12,0,30 12,0,31 12,0,32 12,0,33 12,0,34 12,0,35 12,0,36 12,0,37 12,0,38 12,0,39 12,0,40 12,0,41 12,0,42 "
            + "12,0,43 12,0,44 12,0,45 12,0,46 13,0,46 14,0,46 15,0,46 15,0,45 15,0,44 15,0,43 15,0,42 15,0,41 15,0,40 15,0,39 15,0,38 15,0,37 15,0,36 15,0,35 "
            + "15,0,34 15,0,33 15,0,32 15,0,31 15,0,30 15,0,29 15,0,28 15,0,27 15,0,26 16,0,26 17,0,26 18,0,26 18,0,27 18,0,28 18,0,29 18,0,30 18,0,31 18,0,32 "
            + "18,0,33 18,0,34 18,0,35 18,0,36 18,0,37 18,0,38 18,0,39 18,0,40 18,0,41 18,0,42 18,0,43 18,0,44 18,0,45 18,0,46 19,0,46 20,0,46 21,0,46 21,0,45 "
            + "21,0,44 21,0,43 21,0,42 21,0,41 21,0,40 21,0,39 21,0,38 21,0,37 21,0,36 21,0,35 21,0,34 21,0,33 21,0,32 21,0,31 21,0,30 21,0,29 21,0,28 21,0,27 "
            + "21,0,26 21,1,25 21,2,24 21,3,23 21,4,22 21,5,21 21,6,20 21,7,19 21,8,18 21,9,17 21,10,16 21,11,15 21,12,14 21,13,13 21,14,12 21,15,11 21,16,10 "
            + "21,17,9 21,18,8 21,19,7 21,20,6 21,21,5 21,22,4 21,23,3 21,24,2 21,25,1 21,26,0";
    private static final String LAKESIDE = ""
            + "74,26,39 73,26,39 72,26,39 71,26,39 70,26,39 70,25,38 69,24,38 69,23,37 68,22,37 67,21,37 66,20,37 66,19,38 65,18,38 65,17,39 65,17,40 65,17,41 "
            + "65,17,42 65,17,43 65,17,44 65,17,45 65,17,46 65,17,47 65,17,48 65,17,49 65,17,50 65,17,51 65,17,52 65,17,53 65,17,54 65,17,55 65,17,56 65,17,57 "
            + "65,17,58 65,17,59 65,17,60 65,17,61 65,17,62 65,17,63 64,17,63 63,17,63 62,17,63 61,17,63 60,17,63 59,17,63 58,17,63 57,17,63 56,17,63 55,17,63 "
            + "54,17,63 53,17,63 52,17,63 51,17,63 50,17,63 49,17,63 48,17,63 47,17,63 46,17,63 45,17,63 44,17,63 43,17,63 42,17,63 41,17,63 40,17,63 39,17,63 "
            + "38,17,63 37,17,63 36,17,63 35,17,63 34,17,63 33,17,63 32,17,63 31,17,63 30,17,63 29,17,63 28,17,63 27,17,63 26,17,63 25,17,63 24,17,63 23,17,63 "
            + "22,17,63 21,17,63 20,17,63 19,17,63 18,17,63 17,17,63 16,17,63 15,17,63 14,17,63 13,17,63 12,17,63 11,17,63 10,17,63 9,17,63 8,17,63 7,17,63 6,17,63 "
            + "5,17,63 4,17,63 3,17,63 2,17,63 1,17,63 0,17,63 0,17,62 0,17,61 0,17,60 0,17,59 0,17,58 0,17,57 0,17,56 0,17,55 0,17,54 0,17,53 0,17,52 0,17,51 "
            + "1,17,51 2,17,51 3,17,51 4,17,51 5,17,51 6,17,51 7,17,51 8,17,51 9,17,51 10,17,51 11,17,51 12,17,51 13,17,51 14,17,51 15,17,51 16,17,51 17,17,51 "
            + "18,17,51 19,17,51 20,17,51 21,17,51 22,16,51 22,15,52 23,14,52 24,13,52 25,12,52 25,11,53 26,10,53 27,9,53 27,8,52 27,7,51 26,6,51 25,5,51 25,4,50 "
            + "24,3,50 24,2,49 23,1,49 22,0,49 22,0,50 22,0,51 23,0,51 24,0,51 25,0,51 25,0,50 25,0,49 25,0,48 25,0,47 25,0,46 25,0,45 25,0,44 25,0,43 25,0,42 "
            + "25,0,41 25,0,40 25,0,39 25,0,38 25,0,37 25,0,36 25,0,35 25,0,34 25,0,33 25,0,32 25,0,31 26,0,31 27,0,31 28,0,31 28,0,32 28,0,33 28,0,34 28,0,35 "
            + "28,0,36 28,0,37 28,0,38 28,0,39 28,0,40 28,0,41 28,0,42 28,0,43 28,0,44 28,0,45 28,0,46 28,0,47 28,0,48 28,0,49 28,0,50 28,0,51 29,0,51 30,0,51 "
            + "31,0,51 31,0,50 31,0,49 31,0,48 31,0,47 31,0,46 31,0,45 31,0,44 31,0,43 31,0,42 31,0,41 31,0,40 31,0,39 31,0,38 31,0,37 31,0,36 31,0,35 31,0,34 "
            + "31,0,33 32,0,33 33,0,33 34,0,33 34,0,34 34,0,35 34,0,36 34,0,37 34,0,38 34,0,39 34,0,40 34,0,41 34,0,42 34,0,43 34,0,44 34,0,45 34,0,46 34,0,47 "
            + "34,0,48 34,0,49 34,0,50 34,0,51 34,0,52 34,0,53 34,0,54 35,0,54 36,0,54 37,0,54 37,0,53 37,0,52 37,0,51 37,0,50 37,0,49 37,0,48 37,0,47 37,0,46 "
            + "37,0,45 37,0,44 37,0,43 37,0,42 37,0,41 37,0,40 37,0,39 37,0,38 37,0,37 37,0,36 37,0,35 37,0,34 37,1,33 37,2,32 37,3,31 37,4,30 37,5,29 37,6,28 "
            + "37,6,27 37,6,26 37,7,25 37,8,24 37,9,23 37,10,22 37,11,21 37,12,20 37,13,19 37,14,18 37,15,17 37,16,16 37,17,15 37,18,14 37,19,13 37,20,12 37,21,11 "
            + "37,22,10 37,23,9 37,24,8 37,25,7 37,26,6 37,27,5 37,28,4 37,29,3 37,30,2 37,31,1 37,32,0";
    /** 101 Sol's in e40c13, from where it began to climb by hand at Y 44: down to 28 and up to 60, each step from the kept world's blocks. */
    private static final String SOL = ""
            + "0,16,31 0,15,32 1,14,32 2,13,32 2,12,33 3,11,33 3,10,34 4,9,34 5,8,34 6,7,34 6,6,33 7,5,33 7,4,32 7,2,31 8,1,31 8,1,30 9,0,30 9,0,29 "
            + "9,1,28 9,2,27 9,3,26 9,4,25 9,5,24 9,6,23 9,7,22 9,8,21 9,9,20 9,10,19 9,11,18 9,12,17 9,13,16 9,14,15 9,15,14 9,16,13 9,17,12 9,18,11 "
            + "9,19,10 9,20,9 9,21,8 9,22,7 9,23,6 9,24,5 9,25,4 9,26,3 9,27,2 9,28,1 9,29,0 10,30,0 11,31,0 11,32,1";
    /** 20261030 Echo's in e40c13, from Y 48: down to 21, where it had dug the floor out from under the foot of its stair, and up to 62. */
    private static final String FOOT = ""
            + "0,27,16 1,26,16 2,25,16 2,24,15 3,23,15 3,22,14 4,21,14 4,20,13 4,19,12 4,18,11 3,17,11 3,16,10 2,15,10 2,14,9 3,13,9 3,12,8 4,11,8 "
            + "4,10,7 5,9,7 5,8,6 6,7,6 6,6,5 7,5,5 7,4,4 7,3,3 8,2,3 8,1,2 9,0,2 9,1,1 9,2,0 9,3,0 9,4,0 9,5,1 9,6,2 9,7,3 9,8,4 9,9,5 9,10,6 9,11,7 "
            + "9,12,8 9,13,9 9,14,10 9,15,11 9,16,12 9,17,13 9,18,14 9,19,15 9,20,16 9,21,17 9,22,18 9,23,19 9,24,20 9,25,21 9,26,22 9,27,23 9,28,24 "
            + "9,29,25 9,30,26 9,31,27 9,32,28 9,33,29 9,34,30 9,35,31 9,36,32 9,37,33 9,38,34 9,39,35 9,40,36 9,41,37";
    /** A plain stair, 24 up, for {@link Kind#HOME}. */
    private static final String STAIR = java.util.stream.IntStream.rangeClosed(0, 24).mapToObj(i -> "4," + i + "," + (28 - i)).collect(java.util.stream.Collectors.joining(" "));
    /** Three level cells, for {@link Kind#ROOFED}. */
    private static final String ROOFED = "6,0,4 5,0,4 4,0,4";
    static final int OUT = 2_400, OUT_LONG = 3_600, GIVEN_UP = 600, WATCHED = 1_200, LOWER = 3, HOME = 2_000, HELD_BELOW = 600;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "wayBackDip", tickLimit = OUT + 400)
    public void itsPickaxesGoneItWalksOutByItsOwnWayThroughADip(TestContext context) {
        run(context, "Homeward", DEEP, OUT, Kind.OPEN);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "wayBackBreak", tickLimit = OUT + 400)
    public void aCellOfItsWayFilledInIsOpenedAndItWalksOn(TestContext context) {
        run(context, "Digsback", DEEP, OUT, Kind.FILLED);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "wayBackLake", tickLimit = OUT_LONG + 400)
    public void underALakeItGoesBackDownAndOutTheWayItCame(TestContext context) {
        run(context, "Lakeside", LAKESIDE, OUT_LONG, Kind.LAKE);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "wayBackSealed", tickLimit = OUT + 400)
    public void sealedInByItsOwnNightShelterItOpensItAndWalksOn(TestContext context) {
        run(context, "Sealedin", DEEP, OUT, Kind.SEALED);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "wayBackPickaxes", tickLimit = 1_000)
    public void withGoodPickaxesItClimbsAsBefore(TestContext context) {
        run(context, "Wellkept", DEEP, 400, Kind.PICKAXES);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "wayBackShut", tickLimit = 2_400)
    public void itsWayShutForGoodItGivesItUpForTheClimb(TestContext context) {
        run(context, "Shutaway", DEEP, 1_800, Kind.SHUT);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "wayBackSol", tickLimit = OUT + 400)
    public void aWayThatGoesDownFirstAndCanBeWalkedIsTaken(TestContext context) {
        run(context, "Downfirst", SOL, OUT, Kind.SOL);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "wayBackFoot", tickLimit = WATCHED + 400)
    public void aWayDownToARiseItCannotWalkIsNotStarted(TestContext context) {
        run(context, "Stayshigh", FOOT, WATCHED, Kind.FOOT);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "wayBackHome", tickLimit = HOME + 400)
    public void walkedBackDownFromTheTopItIsNotBroughtStraightUpAgain(TestContext context) {
        run(context, "Walkshome", STAIR, HOME, Kind.HOME);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "wayBackRoofed", tickLimit = OUT + 400)
    public void itsDaylightRoofedOverItClimbsOutAndIsNotBroughtBack(TestContext context) {
        run(context, "Roofedover", ROOFED, OUT, Kind.ROOFED);
    }

    enum Kind { OPEN, FILLED, LAKE, SEALED, SOL, FOOT, PICKAXES, SHUT, HOME, ROOFED }

    static List<BlockPos> cells(String way, BlockPos low) {
        var cells = new ArrayList<BlockPos>();
        for (String cell : way.split(" ")) {
            String[] at = cell.split(",");
            cells.add(low.add(Integer.parseInt(at[0]), Integer.parseInt(at[1]), Integer.parseInt(at[2])));
        }
        return cells;
    }

    private static void run(TestContext context, String name, String route, int watched, Kind kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watched + 390);
        List<BlockPos> whole = cells(route, context.getAbsolutePos(new BlockPos(12, 4, 20)));
        // Sealed in at a corner on the bottom, where a player's night finds it.
        List<BlockPos> way = kind == Kind.SEALED ? whole.subList(SEALED, whole.size()) : whole;
        BlockPos start = way.getFirst(), daylight = way.getLast();
        long[] began = {-1};
        int[] ownWayLast = {-1}, ownWaySteps = {0}, handDug = {0}, lowest = {0};
        // HOME: the top reached, then the tick it was last at the top before being 8 or more below it again, and its legs since.
        int[] top = {-1}, down = {-1}, legsSince = {0};
        String[] last = {""}, first = {null}, verdict = {null};
        boolean[] filled = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    ground(context, whole, kind);
                    if (kind == Kind.SEALED) for (var side : net.minecraft.util.math.Direction.values()) for (int y = 0; y <= 1; y++) {
                        BlockPos seal = start.up(y).offset(side);
                        if (!seal.equals(start) && !seal.equals(start.up())) context.getWorld().setBlockState(seal, Blocks.COBBLESTONE.getDefaultState());
                    }
                    context.getWorld().setTimeOfDay(1_000);
                    began[0] = context.getTick();
                })
                // Whether a cell is under open sky is its sky light, which lags a block set on the same tick.
                .createAndAdd(() -> context.assertTrue(context.getTick() - began[0] >= 60, "The light settling"))
                // And a wide lake's on a busy runner by more than that: the start read as daylight then, and its way in began there (F-25c6k16d).
                .createAndAdd(() -> {
                    context.assertTrue(context.getWorld().isSkyVisible(daylight.up()) == (kind != Kind.ROOFED), "The light at its daylight");
                    FixtureGround.roofed(context, start.up(), began[0]);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    if (kind == Kind.PICKAXES) {
                        inventory.setStack(2, new ItemStack(Items.IRON_PICKAXE));
                        inventory.setStack(3, new ItemStack(Items.STONE_PICKAXE));
                    }
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    f.runtime.campaignForTest(f.id).wayInForTest(context.getWorld(), start, way.reversed());
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start), "At its start: "
                        + f.player().getBlockPos().subtract(start).toShortString()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    began[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    // Decided once: a runner asks again each tick, and a late or failed case must not pass on a later one.
                    if (verdict[0] != null) {
                        context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                        return;
                    }
                    context.getWorld().setTimeOfDay(1_000);
                    var bots = f.runtime.panelBots(Actor.console());
                    context.assertTrue(!bots.isEmpty() && f.player() != null && f.player().isAlive(), "Alive; last " + last[0]);
                    int on = (int) (context.getTick() - began[0]);
                    String progress = bots.getFirst().goalProgress();
                    if (first[0] == null && progress.contains("Climb toward the surface")) first[0] = progress;
                    if (!progress.equals(last[0])) {
                        if (progress.endsWith("its own way back")) {
                            ownWaySteps[0]++;
                            if (down[0] >= 0) legsSince[0]++;
                            ownWayLast[0] = on;
                        }
                        if (progress.contains("by hand")) handDug[0]++;
                    }
                    last[0] = progress;
                    BlockPos feet = f.player().getBlockPos();
                    if (feet.getY() >= daylight.getY() - 1) top[0] = on;
                    else if (down[0] < 0 && top[0] >= 0 && feet.getY() <= start.getY() + 4) {
                        down[0] = on;
                        KindredMod.LOGGER.info("Way back fixture HOME: at the top at {}, at the foot again at {}: {}", top[0], on, progress);
                    }
                    lowest[0] = Math.min(lowest[0], feet.getY() - start.getY());
                    boolean out = context.getWorld().isSkyVisible(feet.up()) && feet.getY() >= daylight.getY() - 1;
                    if (kind == Kind.SHUT && out && !filled[0]) filled[0] = fillBeyond(context, whole, feet, on);
                    String said = on + " ticks on at " + feet.subtract(start).toShortString() + " of " + daylight.subtract(start).toShortString() + ", "
                            + ownWaySteps[0] + " legs of its own way back, " + handDug[0] + " dug by hand, lowest " + lowest[0] + (kind == Kind.HOME ? ", at the foot again at " + down[0] + ", legs since " + legsSince[0] : "") + "; first " + first[0] + "; last " + progress;
                    boolean guard = kind == Kind.PICKAXES || kind == Kind.SHUT || kind == Kind.FOOT || kind == Kind.HOME;
                    context.assertTrue(on >= watched || !guard && out || kind == Kind.FOOT && lowest[0] < -LOWER
                            || kind == Kind.HOME && down[0] >= 0 && on >= down[0] + HELD_BELOW, "Still below: " + said);
                    boolean held = switch (kind) {
                        case PICKAXES -> first[0] != null && ownWaySteps[0] == 0;
                        case SHUT -> first[0] != null && ownWayLast[0] <= GIVEN_UP && handDug[0] > 0;
                        case FOOT -> first[0] != null && lowest[0] >= -LOWER && ownWaySteps[0] == 0 && handDug[0] > 0;
                        case HOME -> down[0] >= 0 && legsSince[0] == 0;
                        default -> out && on <= watched;
                    };
                    verdict[0] = held ? "" : kind + " failed: " + said + "; its own way back last asked for at " + ownWayLast[0];
                    KindredMod.LOGGER.info("Way back fixture {} {}: {}", kind, held ? "held" : "FAILED", said);
                    context.assertTrue(held, verdict[0]);
                })
                .createAndAdd(() -> {
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** SHUT, out on top: its old way from the bedrock's far side up to daylight filled with stone, once it stands {@value #CLEAR} or more from all of it. */
    private static boolean fillBeyond(TestContext context, List<BlockPos> way, BlockPos feet, int on) {
        var world = context.getWorld();
        int top = way.getLast().getY() - 1;
        var open = new java.util.LinkedHashSet<BlockPos>();
        for (int i = SHUT + 2; i < way.size(); i++) {
            BlockPos cell = way.get(i);
            // As ground() opened it: the cell, the room over it, and a drop onto it.
            for (int y = cell.getY(); y <= Math.min(top, Math.max(cell.getY() + 2, way.get(i - 1).getY() + 1)); y++)
                if (world.getBlockState(cell.withY(y)).isAir()) open.add(cell.withY(y));
        }
        for (BlockPos at : open) if (at.getSquaredDistance(feet) < CLEAR * CLEAR) return false;
        for (BlockPos at : open) world.setBlockState(at, Blocks.STONE.getDefaultState());
        KindredMod.LOGGER.info("Way back fixture SHUT: out at {} after {} ticks, its old way filled in, {} blocks", feet.subtract(way.getFirst()).toShortString(), on, open.size());
        return true;
    }

    static void ground(TestContext context, List<BlockPos> way, Kind kind) {
        var world = context.getWorld();
        BlockPos start = way.getFirst(), daylight = way.getLast();
        BlockPos low = start, high = start;
        for (BlockPos cell : way) {
            low = BlockPos.min(low, cell);
            high = BlockPos.max(high, cell);
        }
        int wide = kind == Kind.LAKE ? LAKE + 3 : 0;
        low = BlockPos.min(low, start.add(-wide, 0, -wide)).add(-3, -3, -3);
        high = BlockPos.max(high, start.add(wide, 0, wide)).add(3, 0, 3);
        int top = daylight.getY() - 1;
        for (BlockPos at : BlockPos.iterate(low, new BlockPos(high.getX(), top, high.getZ()))) world.setBlockState(at, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        for (int i = 0; i < way.size(); i++) {
            BlockPos cell = way.get(i);
            world.setBlockState(cell, Blocks.AIR.getDefaultState());
            world.setBlockState(cell.up(), Blocks.AIR.getDefaultState());
            // Room over its head for the step between this cell and one a block higher.
            boolean step = i > 0 && way.get(i - 1).getY() > cell.getY() || i + 1 < way.size() && way.get(i + 1).getY() > cell.getY();
            if (step) world.setBlockState(cell.up(2), Blocks.AIR.getDefaultState());
            // And for a drop of two onto it, as high as the cell it drops from.
            if (i > 0) for (int y = cell.getY() + 3; y <= way.get(i - 1).getY() + 1; y++) world.setBlockState(cell.withY(y), Blocks.AIR.getDefaultState());
        }
        if (kind == Kind.LAKE) for (int x = -LAKE; x <= LAKE; x++) for (int z = -LAKE; z <= LAKE; z++) for (int y = top - 2; y <= top; y++)
            world.setBlockState(new BlockPos(start.getX() + x, y, start.getZ() + z), Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
        if (kind == Kind.FILLED) for (int y = 0; y <= 1; y++) world.setBlockState(way.get(FILLED).up(y), Blocks.STONE.getDefaultState());
        // Dirt set down in its way since, as the kept world has it.
        if (kind == Kind.SOL) for (int[] at : new int[][]{{9, 1, 30}, {9, 1, 28}, {9, 2, 29}, {9, 4, 25}})
            world.setBlockState(start.add(-SOL_START[0] + at[0], -SOL_START[1] + at[1], -SOL_START[2] + at[2]), Blocks.DIRT.getDefaultState());
        // Its top a pocket open to the sky and to its own stair, bedrock round it three high: nothing to climb, and no walk on.
        if (kind == Kind.HOME) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = -1; y <= 3; y++) {
            boolean stair = x == 0 && z == 1;
            if (x == 0 && z == 0 && y >= 0 || stair) continue;
            world.setBlockState(daylight.add(x, y, z), Blocks.BEDROCK.getDefaultState());
        }
        // Dirt over all of it, as high as a roof of ROOF over where it last saw the sky, its way left open under it.
        if (kind == Kind.ROOFED) for (BlockPos at : BlockPos.iterate(low.withY(start.getY()), high.withY(start.getY() + 1 + ROOF)))
            if (way.stream().noneMatch(cell -> cell.equals(at) || cell.up().equals(at))) world.setBlockState(at, Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
        if (kind == Kind.SHUT) for (BlockPos at : BlockPos.iterate(way.get(SHUT).add(-1, -1, -1), way.get(SHUT).add(1, 2, 1)))
            if (!at.equals(start) && !at.equals(start.up())) world.setBlockState(at, Blocks.BEDROCK.getDefaultState());
    }

    /** How far each way the lake lies from over its start; the cell filled in, and the cell the bedrock is round; the roof's blocks. */
    private static final int LAKE = 22, FILLED = 80, SHUT = 6, SEALED = 150, ROOF = 6;
    /** How far from every block of it a player stands when its old way is filled in. */
    private static final int CLEAR = 4;
    /** Where {@link #SOL} starts, from the lowest corner of its box. */
    private static final int[] SOL_START = {0, 16, 31};
}
