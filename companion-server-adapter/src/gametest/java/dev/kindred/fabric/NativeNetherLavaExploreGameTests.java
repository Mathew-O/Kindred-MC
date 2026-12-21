package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: an AI player in the Nether that has not yet seen a fortress, exploring or cutting its way on from where it
 * came through, out of rock and over a lava lake, does not die in the lava (F-25c6n5).
 *
 * Technical, STAGED: the End goal walks the player through a lit portal (as {@link NativeStrongholdGameTests}), stocked for
 * the Nether (64 cobblestone for a way). In the Nether a closed scene is built before it sets out, where it will come out
 * (F-25c6n4a's {@code standFor}, with a lit portal in it, F-25c6n4a1), and again as it comes out, the portal taken away
 * ({@link NetherHall}, every block kept and put back as the case ends, passed or failed), the same on all four sides, as
 * the explorer's heading is its own: a room {@value #ROOM} out each way, 3 high, in netherrack out to {@value #ROCK} (the rock
 * it must cut through); past it, out to {@value #LAKE}, a cavern whose floor is a lava lake {@value #DROP} below the room's
 * floor; past that, netherrack ground level with the room's floor out to the shell. A bedrock shell round it all: nothing
 * of the raw Nether is reached. No fortress anywhere, so its step is "Find a Nether fortress". No mobs (taken away each
 * second, STAGED). Watches {@value #WATCH} ticks: fails if it dies, or if it never left the room (not tested). Logs its
 * steps, where it got to and its death line if any.
 */
public final class NativeNetherLavaExploreGameTests implements FabricGameTest {
    /** The room's reach round its feet. */
    static final int ROOM = 2;
    /** The rock's reach: the cavern starts one past it. */
    static final int ROCK = 8;
    /** The lava lake's reach: the far ground starts one past it. */
    static final int LAKE = 20;
    /** How far below the room's floor the lake's surface lies. */
    static final int DROP = 4;
    /** The scene's reach (the shell one past it). */
    static final int REACH = 28;
    /** The scene's roof, above the feet, and its depth below them. */
    static final int ROOF = 12, DEPTH = 8;
    /** Ticks watched once the scene is built. */
    static final int WATCH = 3000;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherLavaExplore", tickLimit = 5200)
    public void exploringOutOfRockOverALavaLakeBeforeAFortressIsSeenItDoesNotDieInTheLava(TestContext context) {
        run(context, "Lavaway", NativeNetherLavaExploreGameTests::scene, null);
    }

    /**
     * As the lake case, the lake's surface level with the room's floor (y -1), crossed by a winding causeway of netherrack
     * one wide, and lava falling from the roof two off the causeway at four places on each side (STAGED).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherLavaShore", tickLimit = 5200)
    public void exploringAlongACausewayOverALavaLakeBeforeAFortressIsSeenItDoesNotDieInTheLava(TestContext context) {
        run(context, "Lavashore", NativeNetherLavaExploreGameTests::shore, null);
    }

    /**
     * F-25c6n5c, STAGED from #690's WORN case (train 36's CI, run 50809977795, job 156805308379): Goldwearer, the fortress
     * seen and its step "Look for blazes about the fortress", cut out of netherrack into basalt-delta ground (basalt,
     * blackstone, magma) and, on "Explore north for blazes", came onto a cell whose floor was lava, flush with the ground
     * round it. The hazard spell cancelled the walk with free cells about it ("feet air, floor lava; retreat cells: north
     * free, south free, … west free"); its next step was "Make a way north for blazes: walk on" from that cell, and it
     * was in the lava a tick later and died there, 133 ticks into the spell. Here: a patch of nether
     * bricks in the room's wall it sees (its fortress, so its step is the blaze search), the rock as {@link #scene}, and past it a delta field
     * ({@link #deltas}): pools of lava two deep flush with a basalt and blackstone floor, magma at their rims. Fails as the
     * other cases, and as not tested if its plan never reached "Blaze rods".
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherLavaDeltas", tickLimit = 5200)
    public void exploringForBlazesOverBasaltDeltaGroundWithLavaFlushInItItDoesNotDieInTheLava(TestContext context) {
        run(context, "Lavadelta", NativeNetherLavaExploreGameTests::deltas, "Blaze rods");
    }

    /** Health it is left on, as after RUNNER 2's fall of 13 off its made way: less than the fire's 15 will take. */
    static final float LOW_HEALTH = 10;
    /** The fire it carries out of the lava, in ticks: a body touching lava is set alight for 15 seconds. */
    static final int FIRE_TICKS = 300;

    /**
     * F-25c6n5, the burn, STAGED: as RUNNER 2's run 2 on b05fe5d1 ended. Through the portal as above, then in a closed
     * netherrack room ({@link NetherHall}, reach 4, kept and put back) it is left on {@value #LOW_HEALTH} health, hunger 17,
     * 16 bread in its hotbar, set alight for {@value #FIRE_TICKS} ticks (STAGED), out of the lava, with no water anywhere
     * (the Nether boils it away). A player there eats: bread takes it to full food with saturation, which heals faster
     * than the fire burns. Fails if it dies within {@value #BURN_WATCH} ticks. Logs its tasks, its lowest health and
     * whether it ate.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherLavaBurn", tickLimit = 3000)
    public void alightOutOfTheLavaOnLowHealthInTheNetherItEatsAndOutlastsTheFire(TestContext context) {
        burn(context, "Lavaburn", LOW_HEALTH, true, false);
    }

    /**
     * F-25c6n5, cover while alight, STAGED (for F-25c6i3): as the burn case on {@value #COVER_HEALTH} health, with a blaze
     * {@value #BLAZE_OFF} blocks east and one up in clear sight, after it (its target set, its AI off so it neither moves nor
     * shoots). Badly hurt with a shooter after it, the player takes cover behind a block of its own; the blaze within six,
     * no meal is offered. Alight out of the lava, that cover is not cancelled as a hazard. Fails if no "Take cover from
     * blaze" block goes down within {@value #BURN_WATCH} ticks, or one is cancelled.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherLavaBurnCover", tickLimit = 3000)
    public void alightOutOfTheLavaWithABlazeInSightItsCoverIsNotCancelled(TestContext context) {
        burn(context, "Lavacover", COVER_HEALTH, true, true);
    }

    /** The cover case's health: under the 6 at which the campaign takes cover from a shooter. */
    static final float COVER_HEALTH = 5;
    /** The cover case's blaze, blocks east of the feet. */
    static final int BLAZE_OFF = 3;

    /**
     * F-25c6n5, the burn with nothing to eat, STAGED: as the case above on {@value #NO_FOOD_HEALTH} health (enough to
     * outlast the fire's 15, short of its margin) with no food at all. It says once that it has nothing to eat, steps
     * aside never, and outlasts the fire on what health it has. Fails if it dies, steps aside, or says it more than once.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherLavaBurnNoFood", tickLimit = 3000)
    public void alightOutOfTheLavaWithNothingToEatItSaysSoOnceAndStepsAsideNever(TestContext context) {
        burn(context, "Lavabare", NO_FOOD_HEALTH, false, false);
    }

    /** The no-food case's health: over the fire's 15, within its margin of two. */
    static final float NO_FOOD_HEALTH = 16;

    private static void burn(TestContext context, String name, float health, boolean food, boolean blaze) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> steps = watch(context, name);
        long[] set = {-1};
        BlockPos[] stand = new BlockPos[1];
        float[] lowest = {99};
        boolean[] logged = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    // Built before it sets out, where it will come out, with a lit portal in it to come out by (F-25c6n4a's
                    // pre-staging, NativeFortressWalkGameTests.standFor and portal): its first tick in the Nether is in the
                    // hall, never on raw Nether.
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var preNether = context.getWorld().getServer().getWorld(World.NETHER);
                    stand[0] = NativeFortressWalkGameTests.standFor(lit);
                    forced(context, preNether, stand[0]);
                    NetherHall.build(context, preNether, stand[0], 4, 4, 1, Blocks.NETHERRACK.getDefaultState(), null, false);
                    NativeFortressWalkGameTests.portal(context, preNether, stand[0]);
                    // Day, as the other portal fixtures: at night the End goal waits for daylight before the portal.
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.getBlockPos().isWithinDistance(stand[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + stand[0]);
                    place(player, NetherHall.build(context, player.getServerWorld(), stand[0], 4, 4, 1, Blocks.NETHERRACK.getDefaultState(), null, false));
                    if (!food) {
                        var inventory = player.getInventory();
                        for (int slot = 0; slot < inventory.size(); slot++) {
                            if (inventory.getStack(slot).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(slot, net.minecraft.item.ItemStack.EMPTY);
                        }
                    }
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(17);
                    player.getHungerManager().setSaturationLevel(0);
                    player.setFireTicks(FIRE_TICKS);
                    if (blaze) {
                        var nether = player.getServerWorld();
                        var mob = new net.minecraft.entity.mob.BlazeEntity(net.minecraft.entity.EntityType.BLAZE, nether);
                        mob.refreshPositionAndAngles(stand[0].getX() + 0.5 + BLAZE_OFF, stand[0].getY() + 1, stand[0].getZ() + 0.5, 90, 0);
                        mob.setAiDisabled(true);
                        mob.setNoGravity(true);
                        mob.setPersistent();
                        context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                        mob.setTarget(player);
                        FixtureGround.whenDone(context, mob::discard);
                    }
                    set[0] = context.getTick();
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl != null && pl.isAlive()) lowest[0] = Math.min(lowest[0], pl.getHealth());
                    });
                })
                .createAndAdd(() -> {
                    var pl = f.player();
                    boolean died = steps.stream().anyMatch(l -> l.startsWith(name + " died at "));
                    if (blaze) {
                        long covered = steps.stream().filter(l -> l.contains(name + " native_place COMPLETED") && l.contains("[Take cover from blaze")).count();
                        long cancelled = steps.stream().filter(l -> l.contains(name + " native_place CANCELLED") && l.contains("[Take cover from blaze")).count();
                        if (covered == 0 && cancelled == 0 && !died && context.getTick() - set[0] < BURN_WATCH) throw new net.minecraft.test.GameTestException("Watching for cover");
                        if (!logged[0]) KindredMod.LOGGER.info("Nether lava burn cover ({}): cover placed {}, cancelled {}, died {}, {} ticks in",
                                name, covered, cancelled, died, context.getTick() - set[0]);
                        logged[0] = true;
                        context.assertTrue(cancelled == 0, GameTestMessages.cap(name + "'s cover from the blaze was cancelled while alight: "
                                + steps.stream().filter(l -> l.contains("Take cover") || l.contains("CANCELLED")).toList()));
                        context.assertTrue(covered >= 1, GameTestMessages.cap(name + " took no cover from the blaze: " + steps));
                        f.runtime.stop();
                        return;
                    }
                    if (!died && context.getTick() - set[0] < BURN_WATCH) throw new net.minecraft.test.GameTestException("Watching the burn");
                    long ate = steps.stream().filter(l -> l.contains(name + " native_eat COMPLETED")).count();
                    long retreats = steps.stream().filter(l -> l.contains(name + " native_retreat COMPLETED")).count();
                    if (!logged[0]) KindredMod.LOGGER.info("Nether lava burn ({}): died {}, lowest health {}, ate {}, retreats {}, health now {}, fire ticks {}",
                            name, died, lowest[0], ate, retreats, pl == null ? -1 : pl.getHealth(), pl == null ? -1 : pl.getFireTicks());
                    logged[0] = true;
                    long said = steps.stream().filter(l -> l.startsWith(name + " alight out of the lava") && l.contains("(F-25c6n5)")).count();
                    context.assertTrue(!died, GameTestMessages.cap(name + " burned to death out of the lava: ate " + ate + ", retreats "
                            + retreats + "; " + steps.stream().filter(l -> l.contains("died at")).toList()));
                    context.assertTrue(retreats == 0, name + " stepped aside " + retreats + " times while alight out of the lava");
                    if (food) context.assertTrue(ate >= 1, name + " outlasted the fire without a meal: not tested");
                    else context.assertTrue(steps.stream().anyMatch(l -> l.contains("nothing it can eat")) && said <= 2,
                            GameTestMessages.cap(name + " did not say once that it had nothing to eat: " + said + " lines; "
                                    + steps.stream().filter(l -> l.contains("(F-25c6n5)")).toList()));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Ticks the burn is watched for: past the fire's 300. */
    static final int BURN_WATCH = 500;

    /** {@code stage}, if given, a step its plan must reach for the case to count as tested. */
    private static void run(TestContext context, String name, NetherHall.Fill fill, String stage) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> steps = watch(context, name);
        BlockPos[] feet = new BlockPos[1];
        BlockPos[] stand = new BlockPos[1];
        int[] ticks = {0};
        double[] farthest = {0};
        boolean[] inLava = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    // Built before it sets out, where it will come out, with a lit portal in it to come out by (F-25c6n4a's
                    // pre-staging, NativeFortressWalkGameTests.standFor and portal): its first tick in the Nether is in the
                    // hall, never on raw Nether.
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var preNether = context.getWorld().getServer().getWorld(World.NETHER);
                    stand[0] = NativeFortressWalkGameTests.standFor(lit);
                    forced(context, preNether, stand[0]);
                    NetherHall.build(context, preNether, stand[0], REACH, ROOF, DEPTH, Blocks.BEDROCK.getDefaultState(), fill, false);
                    NativeFortressWalkGameTests.portal(context, preNether, stand[0]);
                    // Day, as the other portal fixtures: at night the End goal waits for daylight before the portal.
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    var nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(stand[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + stand[0]);
                    // The hall as staged again, the portal it came out by taken away, and it at its middle.
                    BlockPos built = NetherHall.build(context, nether, stand[0], REACH, ROOF, DEPTH, Blocks.BEDROCK.getDefaultState(), fill, false);
                    place(player, built);
                    feet[0] = built;
                    // Set without updates, the lava is still: each source is set flowing, as a lake and its falls are.
                    for (BlockPos at : BlockPos.iterate(built.add(-REACH, -DEPTH, -REACH), built.add(REACH, ROOF, REACH))) {
                        if (nether.getFluidState(at).isIn(net.minecraft.registry.tag.FluidTags.LAVA)) {
                            nether.scheduleFluidTick(at.toImmutable(), net.minecraft.fluid.Fluids.LAVA, 1);
                        }
                    }
                    KindredMod.LOGGER.info("Nether lava explore ({}): scene built round {}", name, built.toShortString());
                    Box all = new Box(built).expand(REACH + 8, ROOF + 8, REACH + 8);
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || pl.getServerWorld().getRegistryKey() != World.NETHER) return;
                        ticks[0]++;
                        if (ticks[0] % 20 == 0) nether.getEntitiesByClass(MobEntity.class, all, e -> true).forEach(MobEntity::discard);
                        if (pl.isInLava()) inLava[0] = true;
                        if (pl.isAlive()) farthest[0] = Math.max(farthest[0],
                                Math.max(Math.abs(pl.getX() - (built.getX() + 0.5)), Math.abs(pl.getZ() - (built.getZ() + 0.5))));
                    });
                })
                .createAndAdd(() -> {
                    var pl = f.player();
                    List<String> deaths = steps.stream().filter(l -> l.startsWith(name + " died at ")).toList();
                    if (deaths.isEmpty() && ticks[0] < WATCH) throw new net.minecraft.test.GameTestException("Watched " + ticks[0] + " of " + WATCH + " ticks");
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    KindredMod.LOGGER.info("Nether lava explore ({}): {} ticks, deaths {}, in lava {}, farthest {} out (rock to {}, lake to {}), at {}; {}; steps {}",
                            name, ticks[0], deaths.size(), inLava[0], String.format("%.1f", farthest[0]), ROCK, LAKE,
                            pl == null ? "none" : pl.getBlockPos().toShortString(), progress, steps.size());
                    context.assertTrue(deaths.isEmpty(), GameTestMessages.cap(name + " died exploring for a fortress: " + deaths + "; steps " + steps));
                    context.assertTrue(farthest[0] > ROOM + 1, GameTestMessages.cap(name + " never left the room: not tested; steps " + steps));
                    if (stage != null) context.assertTrue(steps.stream().anyMatch(l -> l.contains(": End: " + stage + ":")),
                            GameTestMessages.cap(name + " never reached \"" + stage + "\": not tested; steps " + steps));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The scene's block at (x, y, z) from the feet, or null for the hall's own (its shell): the room's air, the rock, the
     * cavern over its lava lake, and the far ground, the same on all four sides.
     */
    private static BlockState scene(int x, int y, int z) {
        int r = Math.max(Math.abs(x), Math.abs(z));
        if (r > REACH || y <= -DEPTH || y >= ROOF) return null;
        var rack = Blocks.NETHERRACK.getDefaultState();
        var air = Blocks.AIR.getDefaultState();
        if (r <= ROOM) return y >= 0 && y <= 2 ? air : rack;
        if (r <= ROCK) return rack;
        if (r <= LAKE) {
            if (y < -DROP - 1) return rack;
            if (y == -DROP - 1) return Blocks.LAVA.getDefaultState();
            return y <= ROOF - 3 ? air : rack;
        }
        return y < 0 || y > ROOF - 3 ? rack : air;
    }

    /**
     * The shore scene: the room and rock as {@link #scene}; past the rock the lake's surface at y -1, level with the room's
     * floor, a causeway one wide winding out along each side's middle (its line stepping one aside every four blocks),
     * lava sources in the roof two off the causeway every four blocks, falling to the lake; far ground as {@link #scene}.
     */
    private static BlockState shore(int x, int y, int z) {
        int r = Math.max(Math.abs(x), Math.abs(z));
        if (r <= ROCK || r > LAKE) return scene(x, y, z);
        if (y <= -DEPTH || y >= ROOF) return null;
        var rack = Blocks.NETHERRACK.getDefaultState();
        // Along this side, how far out (a) and how far aside (b) from the side's middle line.
        int a = r, b = Math.abs(x) >= Math.abs(z) ? z : x;
        int line = (a / 4) % 2 == 0 ? 0 : 1;
        if (y < -1) return rack;
        if (y == -1) return b == line || a % 4 == 0 && (b == 0 || b == 1) ? rack : Blocks.LAVA.getDefaultState();
        if (y == ROOF - 3 && a % 4 == 2 && Math.abs(b - line) == 2) return Blocks.LAVA.getDefaultState();
        return y < ROOF - 3 ? Blocks.AIR.getDefaultState() : rack;
    }

    /**
     * The delta scene: the room as {@link #scene}, a patch of nether bricks in its west wall (x -3, z -1..1, y 0..2), rock
     * all round it, the fortress it sees with no open cell beside it (as #690's WORN case's, a patch in its hall's wall); the rock as {@link #scene}; past the rock a floor at y -1 of basalt and blackstone in a checker, pools of lava
     * three by three, two deep (y -1 and -2), flush with it in a five-block grid starting two past the rock, magma beside
     * each pool on the floor; air over it to the roof, basalt under it.
     */
    private static BlockState deltas(int x, int y, int z) {
        int r = Math.max(Math.abs(x), Math.abs(z));
        if (r > REACH || y <= -DEPTH || y >= ROOF) return null;
        if (x == -ROOM - 1 && Math.abs(z) <= 1 && y >= 0 && y <= 2) return Blocks.NETHER_BRICKS.getDefaultState();
        if (r <= ROCK) return scene(x, y, z);
        if (y >= 0) return y <= ROOF - 3 ? Blocks.AIR.getDefaultState() : Blocks.NETHERRACK.getDefaultState();
        if (y < -2) return Blocks.BASALT.getDefaultState();
        if (pool(x, z)) return Blocks.LAVA.getDefaultState();
        if (y == -2) return Blocks.BASALT.getDefaultState();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (pool(x + dx, z + dz) && Math.max(Math.abs(x + dx), Math.abs(z + dz)) > ROCK) return Blocks.MAGMA_BLOCK.getDefaultState();
        }
        return ((x + z) & 1) == 0 ? Blocks.BASALT.getDefaultState() : Blocks.BLACKSTONE.getDefaultState();
    }

    /** A pool's cell: three by three in a five-block grid from two past the rock, on both axes. */
    private static boolean pool(int x, int z) {
        return Math.floorMod(x - ROCK - 2, 5) < 3 && Math.floorMod(z - ROCK - 2, 5) < 3;
    }

    /** The chunks round the hall at {@code p} held loaded until the case ends, as the fortress-walk stand's are. */
    private static void forced(TestContext context, ServerWorld nether, BlockPos p) {
        int r = REACH + 1;
        for (int cx = (p.getX() - r) >> 4; cx <= (p.getX() + r) >> 4; cx++)
            for (int cz = (p.getZ() - r) >> 4; cz <= (p.getZ() + r) >> 4; cz++) nether.setChunkForced(cx, cz, true);
        FixtureGround.whenDone(context, () -> {
            for (int cx = (p.getX() - r) >> 4; cx <= (p.getX() + r) >> 4; cx++)
                for (int cz = (p.getZ() - r) >> 4; cz <= (p.getZ() + r) >> 4; cz++) nether.setChunkForced(cx, cz, false);
        });
    }

    /** The player set at the hall's middle, still and unburnt, as {@link NetherHall#build} sets it. */
    private static void place(net.minecraft.server.network.ServerPlayerEntity player, BlockPos feet) {
        player.extinguish();
        player.setVelocity(0, 0, 0);
        player.fallDistance = 0;
        player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYaw(), 0);
    }

    /** The player's goal steps and death lines, as logged. */
    private static List<String> watch(TestContext context, String name) {
        List<String> steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("netherLavaExplore", null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " goal at ") || line.startsWith(name + " died at ") || line.startsWith(name + " native_")
                        || line.startsWith(name + " alight out of the lava")) steps.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return steps;
    }
}
