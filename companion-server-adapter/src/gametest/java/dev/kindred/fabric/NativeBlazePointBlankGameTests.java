package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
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
 * In plain terms: in the Nether, an AI player badly hurt by a blaze and walking out of its sight keeps walking when the
 * blaze comes down close beside it; a zombie beside it still stops the walk for the fight.
 *
 * Technical: F-25c6i3f. In CI run 50874850291 (attempt 1, gametests (2)) {@link NativeBlazeWorldCoverGameTests}'s player,
 * at 5.0 health with nothing to eat, had "Withdraw out of the blaze's sight" cancelled "A hostile mob is attacking; fight
 * back first", backed off "the way it came" and was in the blaze's sight at the check. Below six health
 * {@code PortalRunCampaign.threats} is empty, so the stop was {@code onFootInReach}: a blaze is not a {@code RangedAttackMob}
 * nor airborne to {@code Threats}, so it counts as on foot within 3.0. That is INFERRED from the log, not seen: a ×10
 * diagnostic on main 406749ef did not reproduce it.
 *
 * STAGED: {@link NativeBlazeWorldCoverGameTests}' hall (CI's scene: its way home in the blaze's sight, a wall of the
 * fortress to get behind), health {@value #HURT}, nothing to eat, the blaze {@value #OFF} east
 * and three up, set on the player. As the first of its protected steps (below) starts (told by the runtime's
 * test-only {@code TaskStartHook}, which only times this; on the server thread, before its first tick), a mob is put on the floor {@value #REACH} off the player (east, or the first open cell in its sight round the compass from east), its AI off (a blaze 2 or less off strikes for 6 in vanilla, killing a
 * player at 5 either side, so it is kept from striking), set on the player, in its sight. BLAZE: that mob is the blaze
 * itself, moved down. ZOMBIE (control): a zombie, spawned with the blaze 14 east and 6 south with its AI off and moved in
 * then, the blaze left where it was. In both the blaze's AI is turned off then too, so it does not shoot in the window
 * and the cases differ only in the mob in reach. A STAGING ERROR (counted as neither pass nor
 * fail) is no such cell in any of the eight directions.
 *
 * Within {@value #WINDOW} ticks of staging: BLAZE fails on a death, or on any step whose label begins "Withdraw out of the
 * blaze's sight", "Keep behind cover from blaze" or "Out of the blaze's sight" (its "a moment" wait) ending CANCELLED "A hostile mob is attacking; fight back
 * first". ZOMBIE fails on a death, or on no such cancel (the stop did not fire). Both log whether the player is in the
 * blaze's sight at the window's end. Bars: BLAZE main fails at least 7 of 10; ZOMBIE passes at least 19 of 20 on main
 * and on the branch.
 */
public final class NativeBlazePointBlankGameTests implements FabricGameTest {
    static final int HURT = 5, FOOD = 16, OFF = 10, WINDOW = 100, SETTLE = 10, START_BY = 600;
    static final double REACH = 2.5;
    static final String STOP = "A hostile mob is attacking; fight back first";
    static final List<String> PROTECTED = List.of("Withdraw out of the blaze's sight", "Keep behind cover from blaze", "Out of the blaze's sight");

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazePointBlank", tickLimit = 3000)
    public void withdrawingBadlyHurtItKeepsWalkingWhenTheBlazeComesDownBesideIt(TestContext context) {
        run(context, "Blazenear", false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazePointBlankZombie", tickLimit = 3000)
    public void withdrawingBadlyHurtAZombieBesideItStillStopsTheWalk(TestContext context) {
        run(context, "Zombnear", true);
    }

    private static void run(TestContext context, String name, boolean zombie) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        Runnable[] onWithdraw = {null};
        List<String> lines = watch(context, name);
        // STAGED timing: the runtime's test-only start hook (TaskStartHook) only says when the withdraw starts; on the server
        // thread, before the withdraw's first tick.
        f.runtime.taskStartedForTest = (id, label) -> {
            if (onWithdraw[0] != null && id.equals(f.id) && PROTECTED.stream().anyMatch(label::startsWith)) {
                Runnable stage = onWithdraw[0];
                onWithdraw[0] = null;
                stage.run();
            }
        };
        FixtureGround.whenDone(context, () -> f.runtime.taskStartedForTest = null);
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        MobEntity[] near = new MobEntity[1];
        long[] set = {-1}, staged = {-1}, arrived = {-1}, stagedAt = {-1};
        boolean[] died = {false};
        String[] verdict = {null}, staging = {null};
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
                    if (context.getTick() - arrived[0] < SETTLE) throw new net.minecraft.test.GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + p[0]);
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(c[0].getX() + 0.5 + OFF, c[0].getY() + 3, c[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                    if (zombie) {
                        var z = new ZombieEntity(EntityType.ZOMBIE, nether);
                        z.refreshPositionAndAngles(c[0].getX() + 0.5 + 14, c[0].getY(), c[0].getZ() + 6.5, 90, 0);
                        z.setAiDisabled(true);
                        z.setPersistent();
                        context.assertTrue(nether.spawnEntity(z), "Zombie set");
                        near[0] = z;
                    } else near[0] = mob;
                    onWithdraw[0] = () -> {
                        MobEntity m = near[0];
                        // The first open floor cell REACH off in its sight: east first, then round the compass.
                        String tried = "";
                        boolean placed = false;
                        for (int k = 0; k < 8 && !placed; k++) {
                            double angle = Math.PI / 4 * k;
                            double x = player.getX() + REACH * Math.cos(angle), z = player.getZ() + REACH * Math.sin(angle);
                            // On the hall's floor, not at the player's height: the step can start mid-hop (F-25c6i3f3).
                            BlockPos foot = BlockPos.ofFloored(x, c[0].getY(), z);
                            boolean open = nether.getBlockState(foot).isAir() && nether.getBlockState(foot.up()).isAir() && nether.getBlockState(foot.down()).isSolidBlock(nether, foot.down());
                            if (!open) { tried += foot.toShortString() + " not open; "; continue; }
                            m.refreshPositionAndAngles(x, c[0].getY(), z, 90, 0);
                            if (!player.canSee(m)) { tried += foot.toShortString() + " out of its sight; "; continue; }
                            placed = true;
                        }
                        m.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                        m.setAiDisabled(true); // STAGED: kept from striking; still after the player.
                        m.setTarget(player);
                        // STAGED: the blaze kept from shooting in either case, so the cases differ only in the mob in reach.
                        blaze[0].setAiDisabled(true);
                        if (!placed) staging[0] = "STAGING ERROR: no open floor " + REACH + " off in its sight: " + tried;
                        stagedAt[0] = context.getTick();
                    };
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    if (!died[0] && (player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at ")))) died[0] = true;
                    if (staged[0] < 0) {
                        context.assertFalse(died[0], "Died before a protected step: " + t + " ticks in");
                        context.assertTrue(t < START_BY, "No protected step within " + START_BY + " ticks: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                        if (stagedAt[0] < 0) throw new net.minecraft.test.GameTestException("Waiting for the withdraw: " + t);
                        staged[0] = stagedAt[0] - set[0];
                    }
                    long w = t - staged[0];
                    if (!died[0] && w < WINDOW) throw new net.minecraft.test.GameTestException("Watching: " + w);
                    if (verdict[0] == null) {
                        var mob = blaze[0];
                        boolean inSight = !died[0] && mob.isAlive() && player.getServerWorld() == mob.getWorld() && NativeBlazeWithdrawGameTests.seen(mob, player);
                        List<String> cancels = lines.stream().filter(l -> l.startsWith(name + " ") && l.contains(" CANCELLED: " + STOP + " [")
                                && PROTECTED.stream().anyMatch(s -> l.endsWith("]") && l.contains(" [" + s))).toList();
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String counts = String.format(java.util.Locale.ROOT, "%s, %s, staged at %d, %d ticks after: died %s; health %.1f; protected steps stopped %d; in the blaze's sight %s",
                                name, zombie ? "ZOMBIE" : "BLAZE", staged[0], w, died[0], player.getHealth(), cancels.size(), inSight);
                        KindredMod.LOGGER.info("Blaze-point-blank fixture: {}; its steps: {}", counts, GameTestMessages.cap(steps));
                        String failure = staging[0] != null ? staging[0]
                                : died[0] ? "Died"
                                : zombie ? (cancels.isEmpty() ? "The zombie in reach did not stop the withdraw" : "")
                                : (cancels.isEmpty() ? "" : "The withdraw stopped for the blaze in reach");
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; " + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    if (near[0] != null && near[0].isAlive()) near[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Its goal lines, deaths and ended tasks, as logged under its name. */
    private static List<String> watch(TestContext context, String name) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("blazePointBlank-" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " goal at ") || line.startsWith(name + " died at ") || line.startsWith(name + " ") && line.contains(" CANCELLED: ")) lines.add(line);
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
