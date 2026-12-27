package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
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
 * blazes" or "Make a way onto the fortress" it asks is for a brick whose cells over it the player has seen open, and had not
 * since seen shut or with lava in them ({@link Seen}, on the pick {@code StrongholdLeg.brickPickForTest} records), wherever it
 * stands (a breach latched, not lost to the runner's retry). Until F-25c6n2a any such ask from inside the room was a breach; but its own cut through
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
        run(context, "Seeker", false);
    }

    /**
     * STAGED: the player dies {@value #DIES} ticks into the watch and is put back in the Overworld. The watch ends then and says so (F-22c238). Without that, its
     * sight lines were cast on from the Overworld's spawn to the room, a million blocks off, each block's chunk loaded on the way, until the server had no memory left:
     * a player burned in lava so cost a CI shard its hour.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeSeekSeenGone", tickLimit = 2400)
    public void aPlayerThatDiesThereEndsTheWatchAndIsNotLookedFromAfar(TestContext context) {
        run(context, "Goner", true);
    }

    /** Ticks into the watch at which the player dies, and by which the watch has said so. */
    static final int DIES = 40, SAID_BY = DIES + 20;

    /** Why the watch is over before its time, or null: the player dead or out of the Nether (F-22c238). Asked before anything is looked at from its eyes. */
    static String gone(net.minecraft.server.network.ServerPlayerEntity player, List<String> lines, String name) {
        if (player == null || player.isDead() || lines.stream().anyMatch(line -> line.startsWith(name + " died at "))) return "Dead";
        return player.getServerWorld().getRegistryKey() == World.NETHER ? null : "Out of the Nether";
    }

    private static void run(TestContext context, String name, boolean dies) {
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] middle = new BlockPos[1];
        long[] built = {-1};
        boolean[] rods = {false};
        StringBuilder steps = new StringBuilder();
        String[] last = {""};
        // A breach is latched: the timed runner tries a failed step again the next tick, and one that passes then is lost.
        String[] breach = {null}, over = {null};
        StrongholdLeg.BrickPick[] judged = {null};
        String[] wrong = {null};
        Seen seen = new Seen();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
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
                    seen.bricksAbout(nether, feet);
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
                    // Latched, as a breach is, and asked first: nothing is looked at from the eyes of a player that is not there.
                    if (over[0] == null && gone(player, lines, name) instanceof String why) over[0] = why + ", " + since + " ticks in: ";
                    if (dies && over[0] != null) { // What the case is there for.
                        KindredMod.LOGGER.info("Blaze-seek-seen fixture: {} its watch over: {}", name, over[0]);
                        context.assertTrue(since <= SAID_BY, "Its watch over by " + SAID_BY + " ticks, not at " + since);
                        f.runtime.stop();
                        return;
                    }
                    if (over[0] != null) FixtureGround.failNow(context, GameTestMessages.cap(over[0] + steps));
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        steps.append(since).append(": ").append(progress).append("; ");
                    }
                    if (!rods[0] && progress.contains("Blaze rods")) {
                        rods[0] = true;
                        KeptLimit.took("blaze seek seen, its plan at Blaze rods", since, WATCH);
                    }
                    BlockPos at = player.getBlockPos();
                    // F-22c190: what it sees now of the room over each brick, noted every tick, before the pick is judged by it.
                    seen.look(player.getServerWorld(), player.getEyePos());
                    var pick = f.runtime.campaignForTest(f.id).stronghold().brickPickForTest();
                    if (pick != null && pick != judged[0]) {
                        judged[0] = pick;
                        wrong[0] = seen.judge(player.getServerWorld(), pick);
                    }
                    // F-25c6n2a: the pick itself is judged by what is over its brick, wherever it stands; its own digging
                    // opens seen tops inside the room (a wall cut through), so standing inside is no stand-in for unseen.
                    if (breach[0] == null && (progress.contains("Walk along the fortress for blazes") || progress.contains("Make a way onto the fortress"))) {
                        String why = pick == null || !progress.contains(pick.label()) ? "no brick pick recorded for it"
                                : wrong[0];
                        if (why != null) breach[0] = "Asked for a brick's top it cannot see, " + since + " ticks in, at " + at.toShortString() + " (" + why + "): ";
                    }
                    context.assertTrue(breach[0] == null, GameTestMessages.cap(breach[0] + steps));
                    if (dies && since == DIES) player.kill(); // The rest of the watch as for any player: what it does next is the question.
                    if (since < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + progress);
                    context.assertTrue(rods[0], GameTestMessages.cap("Its plan reached Blaze rods: " + steps));
                    KindredMod.LOGGER.info("Blaze-seek-seen fixture: {} ticks watched, {} cells over bricks looked at, at {}; {}", since, seen.cells(), at.toShortString(),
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
     * What the player has seen of the room over the fortress's bricks (F-22c190): each tick, for each cell over a brick, whether its sight line to
     * the cell's middle comes to it, and what it finds there (blocks that collide stop the line, as in the rule before). The last sight of a cell stands until the next: what
     * changes out of its sight it does not know. Until F-22c190 a pick was judged by the world as it was at the pick, and a cell the player had cut open
     * and seen open was a breach once lava had run into it behind a wall.
     */
    static final class Seen {
        enum Sight { OPEN, SHUT, LAVA }

        /** How far round the room's middle bricks are looked for, once, as it is built: a fortress of the world's own near it too. */
        private static final int ABOUT = 32;
        private final java.util.Set<BlockPos> over = new java.util.LinkedHashSet<>();
        private final java.util.Map<BlockPos, Sight> last = new java.util.HashMap<>();
        /** The eyes of the picks judged so far. */
        private final java.util.Set<net.minecraft.util.math.Vec3d> looks = new java.util.HashSet<>();

        void bricksAbout(ServerWorld world, BlockPos middle) {
            for (BlockPos at : BlockPos.iterate(middle.add(-ABOUT, -ABOUT / 2, -ABOUT), middle.add(ABOUT, ABOUT / 2, ABOUT))) {
                if (world.isChunkLoaded(at) && world.getBlockState(at).isOf(Blocks.NETHER_BRICKS)) {
                    over.add(at.up().toImmutable());
                    over.add(at.up(2).toImmutable());
                }
            }
        }

        void look(ServerWorld world, net.minecraft.util.math.Vec3d eyes) {
            for (BlockPos cell : over) {
                // One shut and never seen otherwise has nothing to tell: never seen open, it is a breach as it is.
                if (last.containsKey(cell) || !world.getBlockState(cell).isOpaque()) lookAt(world, eyes, cell);
            }
        }

        private void lookAt(ServerWorld world, net.minecraft.util.math.Vec3d eyes, BlockPos cell) {
            var met = world.raycast(new net.minecraft.world.RaycastContext(eyes, net.minecraft.util.math.Vec3d.ofCenter(cell),
                    net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE,
                    net.minecraft.block.ShapeContext.absent()));
            boolean comes = met.getType() == net.minecraft.util.hit.HitResult.Type.MISS || met.getBlockPos().equals(cell);
            if (!comes) return;
            var state = world.getBlockState(cell);
            last.put(cell, state.isAir() ? Sight.OPEN : state.getFluidState().isIn(net.minecraft.registry.tag.FluidTags.LAVA) ? Sight.LAVA : Sight.SHUT);
        }

        /**
         * Why the pick is a breach, or null: a cell over its brick never seen open, or last seen shut or with lava in it. Asked once a pick, as it is
         * made. One made from a new look is looked at from that look's eyes first; one taken up again on an earlier pick's look (F-25c6n8) is not: that
         * look was then.
         */
        String judge(ServerWorld world, StrongholdLeg.BrickPick pick) {
            boolean again = looks.contains(pick.eyes());
            looks.add(pick.eyes());
            for (int up = 1; up <= pick.cells(); up++) {
                BlockPos cell = pick.brick().up(up).toImmutable();
                over.add(cell);
                if (!again) lookAt(world, pick.eyes(), cell);
                Sight sight = last.get(cell);
                if (sight != Sight.OPEN) {
                    return "brick " + pick.brick().toShortString() + ": " + cell.toShortString() + (sight == null ? " never seen open" : sight == Sight.LAVA ? " last seen with lava in it"
                            : " last seen shut") + ", its eyes at " + pick.eyes() + (again ? ", taken up again" : "");
                }
            }
            return null;
        }

        int cells() { return over.size(); }
    }

    /** As {@link Seen#judge}, by one look from the pick's own eyes: the rule before F-22c190, and still {@link NativeFortressLeashGameTests}'s. */
    static String judge(ServerWorld world, StrongholdLeg.BrickPick pick) {
        return new Seen().judge(world, pick);
    }

    /**
     * STAGED (F-25c6n2a): the judge holds a real unseen-top pick a breach and a seen one not, in one staged room. The room is
     * built as the blaze case builds it; then the player's cut is made through the north wall (the two cells over a wall
     * brick opened). A pick of a roof brick (its top in the sealed room), of an uncut wall brick (a brick over it) and of
     * the cut wall's brick with both cells opened are judged: the first two breach, the last does not.
     *
     * F-25c6n2b: each from the player's eyes standing in the room's middle, and three more. The same roof brick from its eyes
     * standing in the layer over the roof is no breach; a brick outside the layer with open cells over it in a pocket of
     * the seal, out of sight from the room, is one, which the judge before missed; and that roof brick from inside again.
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
        // Outside the layer: a brick in the ring round the room, the two cells over it an open pocket nothing in the room sees.
        BlockPos pocketBrick = middle.add(-(FLOOR + 2), 0, 2);
        world.setBlockState(pocketBrick, Blocks.NETHER_BRICKS.getDefaultState());
        world.setBlockState(pocketBrick.up(), Blocks.AIR.getDefaultState());
        world.setBlockState(pocketBrick.up(2), Blocks.AIR.getDefaultState());
        var inside = net.minecraft.util.math.Vec3d.ofBottomCenter(middle).add(0, 1.62, 0);
        BlockPos roofBrick = middle.up(ROOF);
        BlockPos wallBrick = middle.add(FLOOR + 1, 0, 0);
        context.assertTrue(world.getBlockState(roofBrick).isOf(Blocks.NETHER_BRICKS) && world.getBlockState(roofBrick.up()).isAir(),
                "The roof brick has air over it");
        for (String label : new String[] {"Walk along the fortress for blazes", "Make a way onto the fortress"}) {
            int cells = label.startsWith("Walk") ? 1 : 2;
            String roof = judge(world, new StrongholdLeg.BrickPick(roofBrick, label, cells, inside));
            String wall = judge(world, new StrongholdLeg.BrickPick(wallBrick, label, cells, inside));
            String cut = judge(world, new StrongholdLeg.BrickPick(cutBrick, label, cells, inside));
            String pocket = judge(world, new StrongholdLeg.BrickPick(pocketBrick, label, cells, inside));
            KindredMod.LOGGER.info("Brick judge fixture, {}: roof {}; uncut wall {}; cut wall {}; pocket outside the layer {}", label, roof, wall, cut, pocket);
            context.assertTrue(roof != null, "A roof brick's unseen top judged a breach: " + label);
            context.assertTrue(wall != null, "An uncut wall brick judged a breach: " + label);
            context.assertTrue(cut == null, "The cut wall's brick judged seen: " + label + ": " + cut);
            context.assertTrue(pocket != null, "A covered brick outside the layer judged a breach: " + label);
        }
        // Up through the roof: it stands in the layer on the roof's middle, the seal over it and over the next brick dug out.
        BlockPos onRoof = middle.up(ROOF + 1), nextBrick = middle.add(1, ROOF, 0);
        world.setBlockState(onRoof.up(), Blocks.AIR.getDefaultState());
        world.setBlockState(nextBrick.up(2), Blocks.AIR.getDefaultState());
        var inLayer = net.minecraft.util.math.Vec3d.ofBottomCenter(onRoof).add(0, 1.62, 0);
        for (String label : new String[] {"Walk along the fortress for blazes", "Make a way onto the fortress"}) {
            int cells = label.startsWith("Walk") ? 1 : 2;
            String fromInside = judge(world, new StrongholdLeg.BrickPick(nextBrick, label, cells, inside));
            String fromLayer = judge(world, new StrongholdLeg.BrickPick(nextBrick, label, cells, inLayer));
            KindredMod.LOGGER.info("Brick judge fixture, {}: a roof brick from inside {}; the same from in the layer {}", label, fromInside, fromLayer);
            context.assertTrue(fromInside != null, "A roof brick picked from inside judged a breach: " + label);
            context.assertTrue(fromLayer == null, "The same brick picked from in the layer judged seen: " + label + ": " + fromLayer);
        }
        // F-22c190: the cut wall's brick seen open and picked, then the cell over it changed, and the brick taken up again on that first look.
        var label = "Make a way onto the fortress";
        var first = new StrongholdLeg.BrickPick(cutBrick, "Walk along the fortress for blazes", 1, inside);
        var again = new StrongholdLeg.BrickPick(cutBrick, label, 1, first.eyes());
        var outOfSight = net.minecraft.util.math.Vec3d.ofBottomCenter(middle.add(FLOOR - 1, 0, -(FLOOR - 1) - 1)).add(0, 1.62, 0);
        for (var into : new net.minecraft.block.BlockState[] {Blocks.LAVA.getDefaultState(), Blocks.NETHERRACK.getDefaultState()}) {
            var seen = new Seen();
            seen.over.add(cutBrick.up());
            seen.look(world, inside);
            context.assertTrue(seen.judge(world, first) == null, "The cut wall's brick, seen open, is no breach");
            world.setBlockState(cutBrick.up(), into, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            seen.look(world, outOfSight);
            String unseen = seen.judge(world, again);
            seen.look(world, inside);
            String known = seen.judge(world, again);
            world.setBlockState(cutBrick.up(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            KindredMod.LOGGER.info("Brick judge fixture, {} into the cut: out of its sight {}; in its sight {}", into.getBlock(), unseen, known);
            context.assertTrue(unseen == null, "What shut the cell out of its sight is not held against it: " + unseen);
            context.assertTrue(known != null, "A cell seen shut or with lava in it is a breach");
        }
        context.complete();
    }
}
