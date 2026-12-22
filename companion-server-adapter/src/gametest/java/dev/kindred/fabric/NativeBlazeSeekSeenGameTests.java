package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player in the Nether looking for blazes about a fortress walks only to bricks it has seen room
 * above, not to a brick's top it cannot see from where it stands (F-25c6n2).
 *
 * Technical, STAGED: the End goal walks the player through a lit portal (as {@link NativeStrongholdGameTests}), stocked
 * for the Nether. There a closed room is built round where it came through, at the height it came out at (as
 * F-25c6m5 builds the blaze-reach hall), kept and put back as the case ends: a floor of netherrack,
 * walls and a roof of nether bricks ({@value #FLOOR} out each way, the roof {@value #ROOF} up), and over the roof a
 * layer of air sealed in netherrack, so the roof's bricks have room above them that no sight line from inside reaches.
 * The bricks it sees from inside are the walls (a brick above each) and the roof's underside (its tops out of sight).
 * Inside, the only nether brick with air over it is the roof, whose air it cannot see. {@code seekBlaze} asked for a
 * walk along the fortress, or a way made onto it, at a brick whose cell above read as air from the world
 * ({@code getBlockState(b.up()).isAir()}): on main it walks to the roof's unseen top. Asserted, over {@value #WATCH}
 * ticks once the room is built: its plan reaches "Blaze rods" (not vacuous), and each "Walk along the fortress for
 * blazes" or "Make a way onto the fortress" it asks is for a brick whose cells over it are open and out of the sealed
 * layer ({@link #judge}, on the pick {@code StrongholdLeg.brickPickForTest} records), wherever it stands (a breach latched,
 * not lost to the runner's retry). Until F-25c6n2a any such ask from inside the room was a breach; but its own cut through
 * a wall opens tops it has seen there (train 19's CI, job 156444595013), so the pick itself is judged instead. The judge
 * is held to a real unseen top by {@link #theBrickJudgeHoldsAnUnseenTopABreachAndACutWallsBrickNot}.
 */
public final class NativeBlazeSeekSeenGameTests implements FabricGameTest {
    /** The floor's reach round where it stands. */
    static final int FLOOR = 8;
    /** The roof, over its floor. */
    static final int ROOF = 5;
    /** Ticks watched once the room is built. */
    static final int WATCH = 800;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeSeekSeen", tickLimit = 2400)
    public void aFortressBricksUnseenTopIsNotWalkedToForBlazes(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] middle = new BlockPos[1];
        long[] built = {-1};
        boolean[] rods = {false};
        StringBuilder steps = new StringBuilder();
        String[] last = {""};
        // A breach is latched: the timed runner tries a failed step again the next tick, and one that passes then is lost.
        String[] breach = {null};
        StrongholdLeg.BrickPick[] judged = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Seeker"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    // At the height it came out at, and kept and put back as the case ends, passed or failed (F-25c6m5): a
                    // room at a fixed height sealed a player that came out lower under its floor, and one left standing
                    // was a fortress to the next test to come out in it.
                    BlockPos feet = player.getBlockPos();
                    int out = FLOOR + 2;
                    context.assertTrue(feet.getY() - 1 > nether.getBottomY() + 4 && feet.getY() + ROOF + 2 < nether.getLogicalHeight() - 5,
                            "The room fits between the bedrock floor and roof: its floor at " + (feet.getY() - 1) + ", its seal at " + (feet.getY() + ROOF + 2));
                    FixtureGround.keep(context, nether, feet.add(-out, -1, -out), feet.add(out, ROOF + 2, out));
                    build(nether, feet);
                    nether.getEntitiesByClass(BlazeEntity.class, new net.minecraft.util.math.Box(feet).expand(out + 8, ROOF + 8, out + 8), e -> true)
                            .forEach(BlazeEntity::discard);
                    player.extinguish();
                    player.setVelocity(0, 0, 0);
                    player.fallDistance = 0;
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYaw(), 0);
                    middle[0] = feet;
                    built[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long since = context.getTick() - built[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        steps.append(since).append(": ").append(progress).append("; ");
                    }
                    if (progress.contains("Blaze rods")) rods[0] = true;
                    BlockPos at = player.getBlockPos();
                    // F-25c6n2a: the pick itself is judged by what is over its brick, wherever it stands; its own digging
                    // opens seen tops inside the room (a wall cut through), so standing inside is no stand-in for unseen.
                    if (breach[0] == null && (progress.contains("Walk along the fortress for blazes") || progress.contains("Make a way onto the fortress"))) {
                        var pick = f.runtime.campaignForTest(f.id).stronghold().brickPickForTest();
                        String why = pick == null || !progress.contains(pick.label()) ? "no brick pick recorded for it"
                                : pick == judged[0] ? null : judge(player.getServerWorld(), middle[0], pick);
                        if (pick != null) judged[0] = pick;
                        if (why != null) breach[0] = "Asked for a brick's top it cannot see, " + since + " ticks in, at " + at.toShortString() + " (" + why + "): ";
                    }
                    context.assertTrue(breach[0] == null, GameTestMessages.cap(breach[0] + steps));
                    if (since < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + progress);
                    context.assertTrue(rods[0], GameTestMessages.cap("Its plan reached Blaze rods: " + steps));
                    KindredMod.LOGGER.info("Blaze-seek-seen fixture: {} ticks watched, at {}; {}", since, at.toShortString(),
                            GameTestMessages.cap(steps.toString()));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The staged room round {@code feet} (its middle): a floor of netherrack, walls and a roof of nether bricks, and over
     * the roof a layer of air sealed in netherrack; a portal's blocks are left as they are.
     */
    static void build(ServerWorld world, BlockPos feet) {
        int out = FLOOR + 2;
        for (int x = -out; x <= out; x++) for (int z = -out; z <= out; z++) for (int y = -1; y <= ROOF + 2; y++) {
            var at = feet.add(x, y, z);
            var state = world.getBlockState(at);
            if (state.isOf(Blocks.NETHER_PORTAL) || state.isOf(Blocks.OBSIDIAN)) continue;
            boolean ring = Math.abs(x) == out || Math.abs(z) == out;
            boolean wall = Math.abs(x) == FLOOR + 1 || Math.abs(z) == FLOOR + 1;
            net.minecraft.block.BlockState put;
            if (y == ROOF + 2 || ring) put = Blocks.NETHERRACK.getDefaultState();          // the seal over the roof
            else if (y == ROOF + 1) put = Blocks.AIR.getDefaultState();                    // the roof's unseen room
            else if (y == ROOF) put = Blocks.NETHER_BRICKS.getDefaultState();             // the roof
            else if (y == -1) put = Blocks.NETHERRACK.getDefaultState();                  // the floor, not brick
            else if (wall) put = Blocks.NETHER_BRICKS.getDefaultState();                  // the walls
            else put = Blocks.AIR.getDefaultState();
            world.setBlockState(at, put);
        }
    }

    /**
     * F-25c6n2a: whether a brick pick asked for a top it cannot have seen, and why; null if not. In the staged room the only
     * open cells over a brick a sight line cannot reach are the sealed layer over the roof; every other open cell over a
     * brick is one its own digging opened. So a pick breaches when any cell over its brick that it asked seen open lies in
     * the sealed layer, or is not open at all.
     */
    static String judge(ServerWorld world, BlockPos middle, StrongholdLeg.BrickPick pick) {
        for (int up = 1; up <= pick.cells(); up++) {
            BlockPos cell = pick.brick().up(up);
            boolean sealed = cell.getY() == middle.getY() + ROOF + 1
                    && Math.abs(cell.getX() - middle.getX()) <= FLOOR + 1 && Math.abs(cell.getZ() - middle.getZ()) <= FLOOR + 1;
            if (sealed) return "brick " + pick.brick().toShortString() + ": " + cell.toShortString() + " in the sealed room over the roof";
            if (!world.getBlockState(cell).isAir()) return "brick " + pick.brick().toShortString() + ": " + cell.toShortString() + " not open";
        }
        return null;
    }

    /**
     * STAGED (F-25c6n2a): the judge holds a real unseen-top pick a breach and a seen one not, in one staged room. The room is
     * built as the blaze case builds it; then the player's cut is made through the north wall (the two cells over a wall
     * brick opened). A pick of a roof brick (its top in the sealed room), of an uncut wall brick (a brick over it) and of
     * the cut wall's brick with both cells opened are judged: the first two breach, the last does not.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeSeekJudge")
    public void theBrickJudgeHoldsAnUnseenTopABreachAndACutWallsBrickNot(TestContext context) {
        var world = context.getWorld();
        BlockPos middle = context.getAbsolutePos(new BlockPos(1, 4, 1));
        int out = FLOOR + 2;
        FixtureGround.keep(context, world, middle.add(-out, -1, -out), middle.add(out, ROOF + 2, out));
        build(world, middle);
        BlockPos cutBrick = middle.add(0, 0, -(FLOOR + 1));
        world.setBlockState(cutBrick.up(), Blocks.AIR.getDefaultState());
        world.setBlockState(cutBrick.up(2), Blocks.AIR.getDefaultState());
        BlockPos roofBrick = middle.up(ROOF);
        BlockPos wallBrick = middle.add(FLOOR + 1, 0, 0);
        context.assertTrue(world.getBlockState(roofBrick).isOf(Blocks.NETHER_BRICKS) && world.getBlockState(roofBrick.up()).isAir(),
                "The roof brick has air over it");
        for (String label : new String[] {"Walk along the fortress for blazes", "Make a way onto the fortress"}) {
            int cells = label.startsWith("Walk") ? 1 : 2;
            String roof = judge(world, middle, new StrongholdLeg.BrickPick(roofBrick, label, cells));
            String wall = judge(world, middle, new StrongholdLeg.BrickPick(wallBrick, label, cells));
            String cut = judge(world, middle, new StrongholdLeg.BrickPick(cutBrick, label, cells));
            KindredMod.LOGGER.info("Brick judge fixture, {}: roof {}; uncut wall {}; cut wall {}", label, roof, wall, cut);
            context.assertTrue(roof != null, "A roof brick's unseen top judged a breach: " + label);
            context.assertTrue(wall != null, "An uncut wall brick judged a breach: " + label);
            context.assertTrue(cut == null, "The cut wall's brick judged seen: " + label + ": " + cut);
        }
        context.complete();
    }
}
