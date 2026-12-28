package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * A night shelter is closed before it is waited in (F-25c6k13). In e40c12r 20261030 Echo, just respawned with nothing at
 * 6, 95, 3, took one step down onto a ledge under an overhang 27 up, the cliff open to its west and north, and gave out
 * "Wait for daylight" there for 143 game seconds while a skeleton below, out of its sight, shot it from 20 health to none.
 *
 * <p>Criteria, set before any run. Each case STAGED on ground built after that ledge (its replay Echo-110682): the cell it
 * settles in with a drop to its west and north, the ground a block higher to its south and two higher to its east, a roof 18
 * over it; a skeleton with a bow penned on the ground below, 9 west and 9 down. Its hunger and health full, midnight, the
 * portal goal, its step down taken by itself. Passes if, within {@value #CLOSED} ticks of the staging (Stone {@value #CLOSED_STONE}, Blocks {@value #CLOSED_BLOCKS}) and from then to dawn,
 * it stands closed in, no farther than {@value #NEAR} from where it woke, and it is alive at dawn.
 * <ul>
 *   <li>Dirt: nothing held, the ground dirt. Closed: no way in at its feet, its head or over its head.</li>
 *   <li>Stone (Echo's own ground): nothing held, the ground stone, which a bare hand gets no block from. Closed: ways in on
 *   one side at most, none over its head.</li>
 *   <li>Blocks: 16 dirt held and no pickaxe (with one it mines on through the night, by design), the ground stone. Closed as
 *   Dirt is. (The seal leaves a spot with more than four ways in as it is; this one has five.)</li>
 *   <li>Refused: as Blocks, and the two cells of the ledge it stands in set aside from the start for the length of the night, as
 *   a cover block refused there for its own body in the way sets them aside. Closed as Blocks is. Added after the first count
 *   of the change, from a local run that stood with one side open for some 2,000 ticks; its bar is the branch's, and that the
 *   change without its answer to this fails it.</li>
 *   <li>Cave and Hole: what it can't see it doesn't know. No skeleton. The ground stone, nothing held; its cell walled to the
 *   north, east and south, open to a passage one wide to the west and over its head, so north and south are alike and north is asked first. Cave:
 *   behind the north wall, past the one cell it would dig into, a passage it has not seen. Hole: under that cell, a shaft it has
 *   not seen. Passes if it is closed in as Stone is, never stood below the height it woke at, and the wall to the north was
 *   opened: turned away from it without having seen what is behind, it knew. Added after the second count, at the lead's
 *   review; the step as counted then fails both.</li>
 * </ul>
 * A closed shelter is allowed to open for as long as it digs or steps on: up to {@value #MOVING} ticks at a time. Main has to
 * fail a case at least 7 of 10 for it to count for the change.
 *
 * <p>Amended before any count of the change: Stone's limit was 600. A block of stone takes a bare hand 150 ticks and this
 * ledge has four to dig before one side is left, so 600 could not be met by anybody. Blocks' limit was 600 too: its two
 * blocks of the same stone take 300, and a hit that interrupts one costs up to 150 more; set to 900 after local runs of the
 * change closed at 350 to 603. Main is counted again on the limits as amended.
 */
public final class NativeClosedShelterGameTests implements FabricGameTest {
    static final int CLOSED = 600, CLOSED_STONE = 1_200, CLOSED_BLOCKS = 900, MOVING = 400;
    private static final double NEAR = 8;
    private static final long FROM = 18_000, DAWN = 23_460;

    private enum Ground { DIRT, STONE, BLOCKS, REFUSED, CAVE, HOLE, AIMED, FEW;
        boolean unseen() { return this == CAVE || this == HOLE; }
        /** The dirt it holds. */
        int blocks() { return this == BLOCKS || this == REFUSED || this == AIMED ? 16 : this == FEW ? 5 : 0; }
    }

    private static boolean open(TestContext context, BlockPos cell) {
        return context.getWorld().getBlockState(cell).getCollisionShape(context.getWorld(), cell).isEmpty();
    }

    /** The ways in round the cell it stands in: sides open at feet or head, and over its head counted as a side of its own. */
    private static int sidesOpen(TestContext context, BlockPos feet) {
        int sides = 0;
        for (Direction side : Direction.Type.HORIZONTAL) if (open(context, feet.offset(side)) || open(context, feet.up().offset(side))) sides++;
        return sides;
    }

    private static boolean closed(TestContext context, BlockPos feet, Ground ground) {
        if (open(context, feet.up(2))) return false;
        return sidesOpen(context, feet) <= (ground == Ground.STONE || ground.unseen() ? 1 : 0);
    }

    /** The ledge, {@code o} the cell it settles in, of {@code ground}. */
    private static void lay(TestContext context, BlockPos o, Ground ground) {
        BlockPos low = o.add(-14, -12, -10), high = o.add(12, 19, 10);
        var world = context.getWorld();
        FixtureGround.keep(context, low, high);
        Block rock = ground == Ground.DIRT ? Blocks.DIRT : Blocks.STONE;
        for (BlockPos cell : BlockPos.iterate(low, high)) {
            int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
            // The ground below runs down through the air layer the test server leaves under a plot.
            boolean solid = y <= -10 || y == 19
                    || x >= 1 && y <= Math.min(x, 3)
                    || x >= 0 && z >= 1 && y <= Math.min(z - 1, 3)
                    || x == 0 && z == 0 && y <= -1;
            if (ground.unseen()) {
                solid = y <= -10 || y == 19 || !(z == 0 && y >= 0 && (x == 0 || x < 0 && y <= 2));
                if (ground == Ground.CAVE && z <= -2 && z >= -5 && x == 0 && y >= 0 && y <= 1) solid = false;
                if (ground == Ground.HOLE && x == 0 && z == -1 && y <= -1 && y >= -6) solid = false;
            }
            world.setBlockState(cell, (solid ? y == 19 ? Blocks.STONE : rock : Blocks.AIR).getDefaultState());
        }
    }

    /** The player on the ledge as it woke: nothing but what {@code ground} gives it, well and fed, at midnight, its play going. */
    private static void wake(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos o, Ground ground) {
        var world = context.getWorld();
        var player = f.player();
        player.getInventory().clear();
        for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
        if (ground.blocks() > 0) player.getInventory().setStack(0, new ItemStack(Items.DIRT, ground.blocks()));
        player.setHealth(ground == Ground.AIMED ? 14 : 20); // Aimed: two arrows short of well, STAGED.
        player.getHungerManager().setFoodLevel(20);
        world.setWeather(12_000, 0, false, false);
        world.setTimeOfDay(FROM);
        player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
        player.setVelocity(Vec3d.ZERO);
        context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
        context.assertTrue(f.runtime.nativeLifecycle(f.source, "resume", f.id) == 1, "Its own play resumed");
        context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
    }

    /** STAGED: each arrow the skeleton has just loosed flies straight and level at the player's eyes: with a clear line, it hits. */
    private static void aim(TestContext context, SkeletonEntity skeleton, net.minecraft.server.network.ServerPlayerEntity player) {
        for (var arrow : context.getWorld().getEntitiesByClass(net.minecraft.entity.projectile.PersistentProjectileEntity.class, skeleton.getBoundingBox().expand(4),
                arrow -> arrow.getOwner() == skeleton && arrow.age <= 1)) {
            arrow.setNoGravity(true);
            arrow.setVelocity(player.getEyePos().subtract(0, 0.1, 0).subtract(arrow.getPos()).normalize().multiply(1.6));
            arrow.velocityModified = true;
        }
    }

    private static void night(TestContext context, String name, Ground ground) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, (int) (DAWN - FROM) + 800);
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 12, 40));
        int limit = ground == Ground.STONE || ground.unseen() ? CLOSED_STONE : ground.blocks() > 0 ? CLOSED_BLOCKS : CLOSED;
        int[] ticks = new int[3];
        String[] failed = new String[1];
        SkeletonEntity[] skeleton = new SkeletonEntity[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    lay(context, o, ground);
                })
                .createAndAdd(() -> FixtureGround.lightSettled(context, o))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // The skeleton's pen: fences it can't cross, open over it.
                    BlockPos pen = o.add(-9, -9, 0);
                    for (Direction side : Direction.Type.HORIZONTAL) world.setBlockState(pen.offset(side), Blocks.COBBLESTONE_WALL.getDefaultState());
                    skeleton[0] = FixtureGround.hostile(context, EntityType.SKELETON, context.getRelative(Vec3d.ofBottomCenter(pen)));
                    if (ground.unseen()) skeleton[0].discard();
                    skeleton[0].equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                    wake(context, f, o, ground);
                    if (ground == Ground.REFUSED) for (BlockPos cell : new BlockPos[] {o, o.up()}) f.runtime.setAsideForTest(f.id, cell, DAWN - FROM);
                })
                .createAndAdd(() -> {
                    int t = ticks[0]++;
                    context.getWorld().setTimeOfDay(FROM + t);
                    var player = f.player();
                    if (ground == Ground.AIMED && player != null) aim(context, skeleton[0], player);
                    if (ground == Ground.FEW && player != null && player.isAlive()) player.setHealth(20);
                    if (failed[0] == null) {
                        BlockPos feet = player == null ? o : player.getBlockPos();
                        String at = " (tick " + t + ", at " + feet.subtract(o).toShortString() + ", health " + (player == null ? "?" : Math.round(player.getHealth()))
                                + ", sides open " + sidesOpen(context, feet) + (open(context, feet.up(2)) ? " and over it" : "") + ")";
                        boolean shut = closed(context, feet, ground);
                        ticks[1] = shut ? 0 : ticks[1] + 1;
                        if (shut && ticks[2] == 0) {
                            ticks[2] = t + 1;
                            KindredMod.LOGGER.info("Closed shelter ({}): closed in{}", name, at);
                        }
                        if (player == null || !player.isAlive()) failed[0] = "Dead before dawn" + at;
                        else if (t > limit && ticks[2] == 0) failed[0] = "Not closed in within " + limit + " ticks" + at;
                        else if (ticks[2] > 0 && ticks[1] > MOVING) failed[0] = "Open again for more than " + MOVING + " ticks" + at;
                        else if (ground.unseen() && feet.getY() < o.getY()) failed[0] = "Below where it woke" + at;
                        else if (ground.unseen() && shut && !open(context, o.north())) failed[0] = "Turned from the north wall without having seen behind it" + at;
                        else if (Math.sqrt(feet.getSquaredDistance(o)) > NEAR) failed[0] = "Farther than 8 from where it woke" + at;
                        if (failed[0] != null) KindredMod.LOGGER.info("Closed shelter ({}): failed: {}", name, failed[0]);
                    }
                    context.assertTrue(failed[0] == null, failed[0]);
                    context.assertTrue(FROM + t >= DAWN, "Waiting for dawn");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Closed shelter ({}): passed, closed in at tick {}, health {}", name, ticks[2] - 1, Math.round(f.player().getHealth()));
                    skeleton[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: an AI player with nothing, caught by night on an open ledge of dirt, digs itself in and shuts the hole.
     *
     * Technical: F-25c6k13, Dirt above.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "closedShelterDirt", tickLimit = 6_600)
    public void withNothingOnADirtLedgeItClosesItselfInForTheNight(TestContext context) {
        night(context, "Dirtledge", Ground.DIRT);
    }

    /**
     * In plain terms: the same on bare stone, which gives no blocks to a bare hand: it digs in until only one side is open.
     *
     * Technical: F-25c6k13, Stone above; e40c12r 20261030 Echo's second death.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "closedShelterStone", tickLimit = 6_600)
    public void withNothingOnAStoneLedgeItDigsInUntilOneSideIsOpen(TestContext context) {
        night(context, "Stoneledge", Ground.STONE);
    }

    /**
     * In plain terms: the same with blocks to hand: it shuts itself in, however many sides the ledge has open.
     *
     * Technical: F-25c6k13, Blocks above.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "closedShelterBlocks", tickLimit = 6_600)
    public void withBlocksOnAnOpenLedgeItShutsItselfIn(TestContext context) {
        night(context, "Blockledge", Ground.BLOCKS);
    }

    /**
     * In plain terms: the same with blocks to hand, after a block was refused where it had been standing: it still shuts that side.
     *
     * Technical: F-25c6k13, Refused above.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "closedShelterRefused", tickLimit = 6_600)
    public void withItsOldCellSetAsideItStillShutsThatSide(TestContext context) {
        night(context, "Refusedledge", Ground.REFUSED);
    }

    /**
     * In plain terms: a cave it can't see, behind the wall it digs into: it doesn't know of it until it is there, and still
     * closes itself in.
     *
     * Technical: F-25c6k13, Cave above.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "closedShelterCave", tickLimit = 6_600)
    public void aCaveItHasNotSeenBehindTheWallDoesNotTurnItAway(TestContext context) {
        night(context, "Cavewall", Ground.CAVE);
    }

    /**
     * In plain terms: a hole it can't see under where it digs: it finds it once it has dug there, doesn't step in, and digs elsewhere.
     *
     * Technical: F-25c6k13, Hole above.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "closedShelterHole", tickLimit = 6_600)
    public void aHoleItHasNotSeenIsFoundOnceDugAndNotSteppedInto(TestContext context) {
        night(context, "Holefloor", Ground.HOLE);
    }

    /** How long Cornered stands in the corner of its cell once it is there: longer than its next look takes to come. */
    private static final int HELD = 40;

    /**
     * In plain terms: a step into the rock, it digs on into the rock, not along the edge to a cell it saw stand open a moment
     * ago, wherever in its cell it stands.
     *
     * Technical: F-22c186, Corner. Stone's ledge with no skeleton. STAGED: its first cell dug, it is put in that
     * cell's north-east corner, where arrows from the west push it, and kept there {@value #HELD} ticks: from there no sight
     * line reaches the open cells west of the one to the north ({@code seenOpenFrom}), which it stood beside on the ledge.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "closedShelterCorner", tickLimit = 2_000)
    public void inTheCornerOfItsCellItStillKnowsWhichSideStoodOpen(TestContext context) {
        String name = "Cornered";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2_000);
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 12, 40)), first = o.east();
        int[] ticks = new int[2];
        String[] failed = new String[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    lay(context, o, Ground.STONE);
                    wake(context, f, o, Ground.STONE);
                })
                .createAndAdd(() -> {
                    int t = ticks[0]++;
                    context.getWorld().setTimeOfDay(FROM + t);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), "Alive");
                    BlockPos feet = player.getBlockPos();
                    // From the ledge, its first cell just dug: it chose its way in the tick it came in, before it could be moved (1 play in 3).
                    if ((feet.equals(o) || feet.equals(first)) && ticks[1] < HELD && open(context, first) && open(context, first.up())) {
                        ticks[1]++;
                        player.refreshPositionAndAngles(first.getX() + 0.69, first.getY(), first.getZ() + 0.31, player.getYaw(), player.getPitch());
                        player.setVelocity(Vec3d.ZERO);
                    }
                    String at = " (tick " + t + ", at " + feet.subtract(o).toShortString() + ", in the corner " + ticks[1] + " ticks)";
                    boolean along = open(context, first.north()) || open(context, first.north().up()) || open(context, first.south()) || open(context, first.south().up());
                    boolean told = failed[0] != null;
                    if (failed[0] == null && along) failed[0] = "Dug along the edge, toward the side that stood open" + at;
                    if (failed[0] == null && t > CLOSED_STONE) failed[0] = (ticks[1] < HELD ? "NOT TESTED, never in the corner: n" : "N") + "ot closed in within " + CLOSED_STONE + " ticks" + at;
                    if (failed[0] != null && !told) KindredMod.LOGGER.info("Closed shelter ({}): failed: {}", name, failed[0]);
                    context.assertTrue(failed[0] == null, failed[0]);
                    context.assertTrue(ticks[1] >= HELD && feet.equals(first.east()) && closed(context, feet, Ground.STONE), "Watching: " + t);
                    KindredMod.LOGGER.info("Closed shelter ({}): passed, closed in{}", name, at);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: with blocks to hand and every arrow on the mark, it puts blocks in the arrows' way and lives.
     *
     * Technical: F-22c197, Aimed. As Blocks, the arrows STAGED ({@link #aim}), and its health 14 to begin with.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "closedShelterAimed", tickLimit = 6_600)
    public void withEveryArrowOnTheMarkItWallsTheLineFirst(TestContext context) {
        night(context, "Aimedledge", Ground.AIMED);
    }

    /**
     * In plain terms: with only enough blocks to shut itself in, it keeps them for that.
     *
     * Technical: F-22c197, Few. As Blocks with 5 dirt, its health STAGED: put back to full each tick, so only the blocks decide.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "closedShelterFew", tickLimit = 6_600)
    public void withFewBlocksItKeepsThemToShutItselfIn(TestContext context) {
        night(context, "Fewledge", Ground.FEW);
    }
}
