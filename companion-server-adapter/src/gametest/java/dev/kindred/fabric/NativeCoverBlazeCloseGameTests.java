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
 * In plain terms: a badly hurt AI player with a blaze close above it, whose own body is in the first place its cover would
 * go, still gets a block up between them.
 *
 * Technical: F-25c4eb's control. Cover passing over every cell a body is in, its own included, left no cell on a short line
 * up to a blaze close above it; {@code cover} gave nothing, and it kept behind cover with no block up and was fireballed
 * (F-25c6i3e's ALIGHT stacked on F-25c4eb: 7 of 20 so, no cover placed). Its own box is tried once and refused; that cell is
 * passed over a while ({@code COVER_REFUSED_FOR}), and the next try takes the next cell.
 *
 * STAGED: as {@link NativeBlazeHurtGameTests} (the crossing on its own End goal; F-25c6i3's sealed hall, built before it set
 * out, where it comes out, kept and put back), and as it comes out: its feet {@value #EDGE} from its cell's edge toward the
 * blaze, so its own box is in the first cover cell on the line; health {@value #HEALTH} and bread (cover from the blaze, not a
 * withdraw); a blaze {@value #OFF} east and {@value #UP} up, persistent, its AI on, set on it with {@code setTarget}. Watches
 * {@value #WATCH} ticks.
 *
 * CLOSE BLAZE fails on a death, or on no "Take cover from blaze" block placed within {@value #COVER_BY} ticks of its first
 * "Take cover from blaze" step (the cover design: the refusal, its strike-off, the next cell). It logs its cover placed and
 * refused, its cells passed over, and how it ended.
 */
public final class NativeCoverBlazeCloseGameTests implements FabricGameTest {
    static final float HEALTH = 5f;
    static final int FOOD = 16, OFF = 2, UP = 3, WATCH = 200, COVER_BY = 60;
    static final double EDGE = 0.25;
    private static final int WEST = 10, EAST = 16, SIDE = 9, ROOF = 9;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "coverBlazeClose", tickLimit = 3400)
    public void badlyHurtWithABlazeCloseAboveItStillPutsUpItsCover(TestContext context) {
        run(context, "Coverclose", false);
    }

    private static void run(TestContext context, String name, boolean lava) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        // Its first "Take cover from blaze" step and its first cover block, in test ticks; -1 while not.
        long[] stepAt = {-1}, coverAt = {-1}, refused = {0}, passed = {0};
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("coverBlazeClose-" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " ")) lines.add(line);
                if (stepAt[0] < 0 && line.startsWith(name + " goal at ") && line.contains("Take cover from blaze")) stepAt[0] = context.getTick();
                if (coverAt[0] < 0 && line.startsWith(name + " native_place COMPLETED [Take cover from blaze")) coverAt[0] = context.getTick();
                if (line.startsWith(name + " native_place BLOCKED: ") && line.contains("[Take cover from blaze")) refused[0]++;
                if (line.startsWith("F-25c4eb: " + name + " passed over")) passed[0]++;
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        BlockPos[] p = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1};
        boolean[] died = {false};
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
                    hall(nether, p[0], true, false);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = p[0];
                    FixtureGround.whenDone(context, () -> hall(nether, built, false, false));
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
                    hall(nether, p[0], true, false);
                    // STAGED: its feet EDGE from its cell's east edge, toward the blaze: its own box is in the first cover cell.
                    player.refreshPositionAndAngles(p[0].getX() + 1 - EDGE, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    // STAGED: its health and food; its bread kept.
                    player.setHealth(HEALTH);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(p[0].getX() + 1 - EDGE + OFF, p[0].getY() + UP, p[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                    lines.clear();
                    stepAt[0] = -1;
                    coverAt[0] = -1;
                    refused[0] = 0;
                    passed[0] = 0;
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    if (!died[0] && (player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at ")))) died[0] = true;
                    if (!died[0] && t < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + t);
                    if (verdict[0] == null) {
                        long coverAfter = stepAt[0] < 0 || coverAt[0] < 0 ? -1 : coverAt[0] - stepAt[0];
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: died %s; health %.1f; first cover step at %d, first cover %d ticks after; "
                                        + "cover refused %d, cells passed over %d; the blaze %s", name, t, died[0], player.getHealth(),
                                stepAt[0] < 0 ? -1 : stepAt[0] - set[0], coverAfter, refused[0], passed[0], blaze[0].isAlive() ? "alive" : "dead");
                        KindredMod.LOGGER.info("Cover-blaze-close fixture: {}; its steps: {}", counts, GameTestMessages.cap(steps));
                        String failure = died[0] ? "Died"
                                : stepAt[0] < 0 ? "Never took cover from the blaze"
                                : coverAfter < 0 || coverAfter > COVER_BY ? "No cover within " + COVER_BY + " ticks of its first cover step" : "";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; its steps: " + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The hall round {@code p}, the player's feet (STAGED, in the Nether), as {@link NativeBlazeHurtGameTests}'s; with
     * {@code lava}, a lava source in the floor cell under {@code p}, its way out level on every side.
     */
    private static void hall(ServerWorld world, BlockPos p, boolean build, boolean lava) {
        for (int cx = (p.getX() - WEST - 1) >> 4; cx <= (p.getX() + EAST + 1) >> 4; cx++)
            for (int cz = (p.getZ() - SIDE - 1) >> 4; cz <= (p.getZ() + SIDE + 1) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(p.add(-WEST - 1, -4, -SIDE - 1), p.add(EAST + 1, ROOF + 1, SIDE + 1))) {
            int dx = at.getX() - p.getX(), dy = at.getY() - p.getY(), dz = at.getZ() - p.getZ();
            var state = Blocks.AIR.getDefaultState();
            if (dx == -WEST - 1 || dx == EAST + 1 || Math.abs(dz) == SIDE + 1 || dy == -4 || dy == ROOF + 1) state = Blocks.BEDROCK.getDefaultState();
            else if (dy < 0) state = lava && dx == 0 && dy == -1 && dz == 0 ? Blocks.LAVA.getDefaultState() : Blocks.NETHER_BRICKS.getDefaultState();
            world.setBlockState(at, state);
        }
    }
}
