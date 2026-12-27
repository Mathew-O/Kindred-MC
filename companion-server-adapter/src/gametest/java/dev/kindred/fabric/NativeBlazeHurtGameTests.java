package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: in the Nether, an AI player badly hurt by a blaze's fire is not sent back into the fight with it again and
 * again, broken off each time, until a fireball kills it; it gets out of the blaze's fire and eats, and fights it again once
 * it is well. A player in good health still fights the blaze for its rod.
 *
 * Technical: F-25c6i3. e40c8 606 Echo, on "End: Blaze rods: A blaze in sight: its rod - Fight blaze": worn from 19.2 to 5.7
 * by fireballs, then "Fight blaze" started and ended "CANCELLED (Badly hurt; break off the fight)" about twenty times a
 * second, 5.7 to 3.7, no cover, and "fireballed by Blaze" doing "Fight blaze"; 108 of its blaze fights broken off so, 12
 * completed, no rod. `StrongholdRunPlanner.plan` gives FIGHT_BLAZE with no health in it while `PortalRunCampaign.stopFor`
 * breaks the fight off below six (the line of F-25c6i), and below six `threats()` is empty, so nothing takes cover.
 *
 * STAGED: the player crosses into the Nether through a lit portal on its own End goal ({@link NativeStrongholdGameTests#stockedForTheNether}:
 * a stone sword, two stone pickaxes, 16 bread, 64 cobblestone; a shield added) and comes out in a hall built before it set
 * out where it comes out ({@link NativeFortressWalkGameTests#standFor}, F-25c6n4a): nether-brick floor, air over it, sealed
 * in bedrock, kept and put back; the portal it came out by is taken away as it comes out (STAGED, as F-25c6n4a stages it:
 * no way home in the hall, so the NO FOOD case also holds that a portal seen gone is no way home, F-25c6i3a). As it comes
 * out its health is set ({@value #HURT} hurt, 20 for the control), its food at
 * {@value #FOOD} (too little to heal by itself), and a blaze is spawned {@value #OFF} blocks east and three up, its AI on,
 * set on the player ({@code setTarget}) and persistent. The case with no food has its bread taken. Watches {@value #WATCH}
 * ticks. HURT and NO FOOD fail if it dies, or if {@value #MAX_BREAKS} or more fights are broken off "Badly hurt"; CONTROL
 * fails if no fight with the blaze ever starts. Each logs its deaths, the fights started and broken off, the stuck spells
 * ("Goal made no progress") and rescues asked, and its steps.
 */
public final class NativeBlazeHurtGameTests implements FabricGameTest {
    static final int HURT = 5, FOOD = 16, OFF = 10, WATCH = 600, MAX_BREAKS = 5;
    /** The hall round the stand: this far west, east, north and south, and up to its roof. */
    static final int WEST = 10, EAST = 16, SIDE = 9, ROOF = 9;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeHurt", tickLimit = 3400)
    public void badlyHurtByABlazeItIsNotSentBackIntoTheFightAgainAndAgain(TestContext context) {
        run(context, "Blazehurt", HURT, true);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeHurtNoFood", tickLimit = 3400)
    public void badlyHurtByABlazeWithNothingToEatItIsNotSentBackIntoTheFightAgainAndAgain(TestContext context) {
        run(context, "Blazestarve", HURT, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeHurtControl", tickLimit = 3400)
    public void inGoodHealthItFightsTheBlazeForItsRod(TestContext context) {
        run(context, "Blazewell", 20, true);
    }

    private static void run(TestContext context, String name, int health, boolean food) {
        boolean control = health >= 20;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = watch(context, name);
        BlockPos[] p = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1};
        boolean[] died = {false};
        // The verdict, reached once (at its death or the watch's end) and kept: a failed assert in a timed task is retried
        // every tick, and each retry logged its line again.
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    FixtureGround.keep(context, nether, p[0].add(-WEST - 1, -4, -SIDE - 1), p[0].add(EAST + 1, ROOF + 1, SIDE + 1));
                    hall(nether, p[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = p[0];
                    FixtureGround.whenDone(context, () -> hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + p[0]);
                    hall(nether, p[0], true);
                    // The hall staged bare: what its building knocked loose (a crimson root, a warped fungus off the netherrack
                    // it replaced) is not part of the scene. Picked up there, such a drop staged F-25c6i3g's refusal by chance;
                    // that is staged on purpose in NativeCoverStaleGameTests. Cleared only with F-25c6i3g's fix, never alone.
                    clearDrops(nether, p[0]);
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    if (!food) {
                        var inventory = player.getInventory();
                        for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    }
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(p[0].getX() + 0.5 + OFF, p[0].getY() + 3, p[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player);
                    blaze[0] = mob;
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    if (!died[0] && (player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at ")))) died[0] = true;
                    long breaks = lines.stream().filter(l -> l.startsWith(name + " fight ends CANCELLED (Badly hurt")).count();
                    long starts = lines.stream().filter(l -> l.startsWith(name + " fight starts with blaze")).count();
                    if (!died[0] && t < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + t);
                    if (verdict[0] == null) {
                        long stuck = lines.stream().filter(l -> l.startsWith("Goal made no progress")).count();
                        long rescues = lines.stream().filter(l -> l.startsWith(name + " rescue: asked")).count();
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: died %s; health %.1f; blaze fights started %d, broken off \"Badly hurt\" %d; "
                                        + "stuck spells %d, rescues asked %d; the blaze %s", name, t, died[0], player.getHealth(), starts, breaks, stuck, rescues,
                                blaze[0].isAlive() ? "alive" : "dead");
                        KindredMod.LOGGER.info("Blaze-hurt fixture: {}; its steps: {}", counts, GameTestMessages.cap(steps));
                        String failure = control ? (starts > 0 ? "" : "Never fought the blaze")
                                : died[0] ? "Died" : breaks >= MAX_BREAKS ? breaks + " fights broken off \"Badly hurt\"" : "";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; " + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The hall round {@code p}, the player's feet (STAGED, in the Nether): nether bricks for its floor one below, air over it
     * to its roof, from {@value #WEST} west to {@value #EAST} east and {@value #SIDE} either side, sealed in bedrock one
     * round. With {@code build} false the chunks are let go.
     */
    static void hall(ServerWorld world, BlockPos p, boolean build) {
        for (int cx = (p.getX() - WEST - 1) >> 4; cx <= (p.getX() + EAST + 1) >> 4; cx++)
            for (int cz = (p.getZ() - SIDE - 1) >> 4; cz <= (p.getZ() + SIDE + 1) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(p.add(-WEST - 1, -4, -SIDE - 1), p.add(EAST + 1, ROOF + 1, SIDE + 1))) {
            int dx = at.getX() - p.getX(), dy = at.getY() - p.getY(), dz = at.getZ() - p.getZ();
            var state = Blocks.AIR.getDefaultState();
            if (dx == -WEST - 1 || dx == EAST + 1 || Math.abs(dz) == SIDE + 1 || dy == -4 || dy == ROOF + 1) state = Blocks.BEDROCK.getDefaultState();
            else if (dy < 0) state = Blocks.NETHER_BRICKS.getDefaultState();
            world.setBlockState(at, state);
        }
    }

    /** Item drops lying in the hall round {@code p} (STAGED), discarded: the hall is staged bare. */
    static void clearDrops(ServerWorld world, BlockPos p) {
        var box = new net.minecraft.util.math.Box(p.add(-WEST - 1, -4, -SIDE - 1).toCenterPos(), p.add(EAST + 1, ROOF + 1, SIDE + 1).toCenterPos()).expand(1);
        world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, box, e -> true).forEach(net.minecraft.entity.Entity::discard);
    }

    /** The player's fight, goal, rescue and death lines and the stuck spells, as logged. */
    /** As told below, and the lines that begin with its name and one of {@code also}, or with that, a row's ID, and then its name. */
    static List<String> watch(TestContext context, String name, String... also) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("blazeHurt-" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " fight ") || line.startsWith(name + " goal at ") || line.startsWith(name + " rescue: ") || line.startsWith(name + " died at ")
                        || line.startsWith("Goal made no progress") || java.util.Arrays.stream(also).anyMatch(a -> line.startsWith(name + a) || line.startsWith(a + ": " + name + " "))) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }
}
