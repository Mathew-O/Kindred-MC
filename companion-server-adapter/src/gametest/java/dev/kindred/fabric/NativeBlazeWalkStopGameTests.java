package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: an AI player walking across a fortress hall, hurt by a blaze ahead of it with nothing to eat, stops that
 * walk and gets out of the blaze's sight at once, rather than walk on toward the blaze first.
 *
 * Technical: F-25c6i3f3. In the ×40 run's main side (run 51059571011, main-3/run-5, Blazewall) the hurt spell began with
 * "Explore east for blazes" under way; the goal decided "Withdraw out of the blaze's sight", 4 off, but a running skill goes
 * on until `stopFor` stops it, and nothing there stops a walk for the withdraw (below six health `threats()` is empty; a
 * blaze is in reach only within POINT_BLANK). The walk carried it about 6 cells east, toward the blaze, until "A hostile
 * mob is attacking; fight back first"; the next decision, the blaze point-blank, was "Back off from blaze the way it came",
 * and the withdraw, now 7 off, crossed the open and it was fireballed, 86 ticks in. In 25 of those 40 runs a pre-spell walk
 * was under way when the spell began and finished first.
 *
 * STAGED, copied from main-3/run-5 where it can be: Blazewall's hall, wall and portal ({@link NativeBlazeWorldCoverGameTests},
 * its crossing on its own End goal, a moment in its portal, then set in the hall's middle, a shield in the off hand). Not hurt yet, and no blaze, so the goal's own walk for blazes begins (its target the
 * goal's own, not staged; run-5's log does not record it). Once a goal walk east ("Explore … east …" or "Make a way …
 * east …", as run-5's was) is under way with at least {@value #ROOM_AHEAD} cells of the hall still ahead of it, or its walk
 * along the fortress to a brick at least that far east (since F-25c6n8 it walks the hall brick by brick, and no walk of
 * run-5's kind came in 400 ticks), and has moved it a cell: health {@value #HURT}, food {@value #FOOD} with nothing to eat, and a blaze {@value #BLAZE_EAST} east and {@value #BLAZE_UP} up of the
 * player (the offset recorded at run-5's spell: the hall's middle to the blaze's start), persistent, its AI on, set on the
 * player with {@code setTarget}. The cover is the hall's wall, as in Blazewall.
 *
 * WALK STOP judges the time between the goal deciding its first blaze withdraw or blaze cover step and that step starting:
 * fails when the step starts {@value #LATE} or more ticks after it was decided, or the player has gone {@value #CELLS} or
 * more cells from where it stood when it was decided, or it is not started within {@value #WATCH} ticks, or it dies before
 * it starts; passes otherwise. A STAGING ERROR when no goal walk is under way within {@value #WALK_WAIT} ticks of being set
 * in the hall, when no such step is decided within {@value #WATCH} ticks of the staging, or when the walk under way at the
 * staging ended before one was. Bar: main fails at least 7 of 10; the branch passes at least 19 of 20. Guard: Blazewall,
 * untouched, ×20 on main and ×20 on the branch: "still in sight" not worse (one-sided Fisher p &lt; 0.10), deaths not worse.
 */
public final class NativeBlazeWalkStopGameTests implements FabricGameTest {
    static final int HURT = 5, FOOD = 16, BLAZE_EAST = 10, BLAZE_UP = 3;
    static final int LATE = 20, CELLS = 3, WATCH = 100, WALK_WAIT = 1600, SETTLE = 10;
    /** The hall's east end from its middle (Blazewall's), and the room a walk east must still have ahead of it. */
    static final int EAST_ROOM = 16, ROOM_AHEAD = 8;
    static final String ALONG = "Walk along the fortress for blazes";

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeWalkStop", tickLimit = 4600)
    public void walkingTheHallWhenHurtByABlazeAheadItStopsTheWalkAndWithdrawsAtOnce(TestContext context) {
        String name = "Blazewalk";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 4500);
        int[] brickX = {Integer.MIN_VALUE};
        List<String> lines = watch(context, name, brickX);
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, arrived = {-1}, staged = {-1}, decided = {-1};
        String[] walk = {null}, verdict = {null}, decidedStep = {null};
        Vec3d[] walkFrom = {null}, decidedAt = {null};
        List<String> started = new CopyOnWriteArrayList<>();
        // Each walk with the brick it set out for: the next hop's brick is logged while the hop before it is still on its last steps.
        Walk[] last = {null}, chosen = {null};
        f.runtime.taskStartedForTest = (id, label) -> {
            if (!id.equals(f.id)) return;
            started.add(context.getTick() + " " + label);
            last[0] = new Walk(String.valueOf(label), brickX[0], lines.size());
        };
        FixtureGround.whenDone(context, () -> f.runtime.taskStartedForTest = null);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    c[0] = p[0].add(NativeBlazeWorldCoverGameTests.PORTAL_BACK, 0, 0);
                    FixtureGround.keep(context, nether, c[0].add(-11, -4, -10), c[0].add(17, 10, 10));
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeWorldCoverGameTests.hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                            "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    arrived[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (context.getTick() - arrived[0] < SETTLE) throw new GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + p[0]);
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    started.clear();
                    last[0] = null;
                    set[0] = context.getTick();
                })
                // The goal's own walk for blazes under way, a cell along: then hurt, and the blaze ahead, as run-5 had it.
                .createAndAdd(() -> {
                    var player = f.player();
                    // A walk that has ended, or given way to another, is not the one under way.
                    if (walk[0] != null && (chosen[0] != last[0] || chosen[0].ended(lines))) walk[0] = null;
                    if (walk[0] == null && last[0] != null && !last[0].ended(lines)) {
                        String label = last[0].label();
                        // East, toward where run-5's blaze was, with the hall's length still ahead of it; or along the fortress, its brick as far east.
                        boolean east = (label.startsWith("Explore ") || label.startsWith("Make a way ")) && label.contains(" east")
                                && c[0].getX() + EAST_ROOM - player.getX() >= ROOM_AHEAD;
                        if (east || label.equals(ALONG) && last[0].brickX() - player.getX() >= ROOM_AHEAD) {
                            chosen[0] = last[0];
                            walk[0] = label;
                            walkFrom[0] = player.getPos();
                        }
                    }
                    if (walk[0] == null || walkFrom[0].distanceTo(player.getPos()) < 1.0) {
                        if (context.getTick() - set[0] >= WALK_WAIT) {
                            verdict[0] = "STAGING ERROR: no goal walk east under way in " + WALK_WAIT + " ticks; started " + GameTestMessages.cap(String.join("; ", started));
                            return;
                        }
                        throw new GameTestException("Waiting for its walk: " + started);
                    }
                    var nether = player.getServerWorld();
                    player.setHealth(HURT);
                    // Its food gone only now (F-25c4ea1): well, hungry and with nothing to eat, it would be on its way home and not on this walk.
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    var start = player.getPos().add(BLAZE_EAST, BLAZE_UP, 0);
                    mob.refreshPositionAndAngles(start.x, start.y, start.z, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                    lines.clear();
                    started.clear();
                    staged[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (verdict[0] == null) {
                        long t = context.getTick() - staged[0];
                        boolean dead = player.isDead() || player.getHealth() <= 0;
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        if (decided[0] < 0 && blazeAway(progress)) {
                            decided[0] = context.getTick();
                            decidedAt[0] = player.getPos();
                            decidedStep[0] = progress;
                        }
                        String walkEnd = lines.stream().filter(l -> l.contains("[" + walk[0] + "]")).findFirst().orElse(null);
                        String begun = started.stream().filter(s -> blazeAway(s)).findFirst().orElse(null);
                        long late = decided[0] < 0 ? 0 : context.getTick() - decided[0];
                        double cells = decidedAt[0] == null ? 0 : decidedAt[0].distanceTo(player.getPos());
                        String failure = null;
                        if (decided[0] < 0) {
                            if (walkEnd != null) failure = "STAGING ERROR: its walk ended before a withdraw was decided: " + walkEnd;
                            else if (dead) failure = "STAGING ERROR: died before a withdraw was decided";
                            else if (t >= WATCH) failure = "STAGING ERROR: no withdraw decided in " + WATCH + " ticks";
                        } else if (begun == null) {
                            if (dead) failure = "Died before its withdraw began";
                            else if (cells >= CELLS) failure = String.format(java.util.Locale.ROOT, "Walked on %.1f cells after its withdraw was decided", cells);
                            else if (late >= LATE) failure = "Its withdraw not begun " + late + " ticks after it was decided";
                        } else {
                            failure = cells >= CELLS ? String.format(java.util.Locale.ROOT, "Walked on %.1f cells after its withdraw was decided", cells)
                                    : late >= LATE ? "Its withdraw begun " + late + " ticks after it was decided" : "";
                        }
                        if (failure == null) throw new GameTestException("Watching: " + t);
                        String counts = String.format(java.util.Locale.ROOT, "%s: its walk %s; decided %s at %d; begun %s; %d ticks, %.1f cells; the walk ended %s; health %.1f",
                                name, walk[0], decidedStep[0], decided[0] < 0 ? -1 : decided[0] - staged[0], begun, late, cells, walkEnd, player.getHealth());
                        KindredMod.LOGGER.info("Blaze-walk-stop fixture: {}", GameTestMessages.cap(counts));
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0] != null && blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A walk as it began: the brick last named by then, and how many task ends were logged before it. */
    private record Walk(String label, int brickX, int endsBefore) {
        boolean ended(List<String> ends) {
            return ends.stream().skip(endsBefore).anyMatch(l -> l.contains("[" + label + "]"));
        }
    }

    /** A blaze withdraw or blaze cover step, by its words (`PortalRunCampaign.BLAZE_WITHDRAW_STEPS`, F-25c6i3's cover). */
    static boolean blazeAway(String text) {
        return PortalRunCampaign.BLAZE_WITHDRAW_STEPS.stream().anyMatch(text::contains)
                || text.contains("Take cover from blaze") || text.contains("Rest behind cover from blaze");
    }

    /** The player's task ends, from the log ("native_… COMPLETED / CANCELLED / BLOCKED … [label]"). */
    private static List<String> watch(TestContext context, String name, int[] brickX) {
        var along = java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(name) + " walks along the fortress to the brick at (-?\\d+), .*");
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("blazeWalkStop-" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_")) lines.add(line);
                var brick = along.matcher(line);
                if (brick.matches()) brickX[0] = Integer.parseInt(brick.group(1));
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
