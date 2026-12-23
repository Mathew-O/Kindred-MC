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
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: an AI player set alight and badly hurt by a blaze goes on getting itself out of the blaze's fire, behind a block or
 * round a corner, rather than have each step called off because it burns. With real fire at its feet it still gets out of that first.
 *
 * Technical: F-25c6i3e. The hazard interrupt calls a step off each tick the player is alight; a step aside puts out nothing, so it was
 * given the same step again, and stood in the open meanwhile. In seven of the thirteen blaze deaths of the third fortress batch that
 * was 3 to 54 times in the last eight seconds: its rest or hold behind cover in four, its walk out of the blaze's sight in three.
 * The cover case is MODES's (claude/movement-1221-alight-cover), judged now by what becomes of the player.
 *
 * STAGED: the crossing on its own End goal; the hall built before it set out, where it comes out, sealed in bedrock, kept and put back;
 * as it comes out, nothing to eat, alight for {@value #FIRE} ticks (what a blaze's fireball sets), a blaze three up with its AI on, set
 * on it with {@code setTarget}. What calls its steps off is the runtime's own interrupt.
 * <ul>
 * <li>Alightcover: {@link NativeBlazeHurtGameTests}'s hall, no ground out of the blaze's sight; 8.5 health, the blaze 10 east.</li>
 * <li>Alightleave: {@link NativeBlazeWithdrawGameTests}'s hall, 6 health, the corner of its passage 8 steps off, the blaze 18 east of it.</li>
 * <li>Alightfeet, the guard: as Alightleave, 20 health, a fire that lasts in the cell it stands in.</li>
 * </ul>
 * Asserted (the criteria, committed before any counted run):
 * <ul>
 * <li>Alightcover, Alightleave: alive at {@value #WATCH} ticks, out of the blaze's sight then, and none of those steps called off for
 * the hazard on a tick it was alight and nothing worse. Main fails at least 7 of 10, the change passes 40 of 40.</li>
 * <li>Alightfeet: its body out of that fire within {@value #OUT_BY} ticks, and alive at {@value #WATCH}. Main passes at least 9 of 10,
 * the change 40 of 40.</li>
 * </ul>
 * Reported: the steps called off so, the health it was at when the first was, when it was first out of the blaze's sight, its health at the end.
 */
public final class NativeBlazeAlightGameTests implements FabricGameTest {
    static final int FIRE = 100, WATCH = 200, OUT_BY = 20, SETTLE = 10;
    /** From the withdraw hall's middle to where its own portal stands, and to where the player is set. */
    private static final int PORTAL_X = -16, PORTAL_Z = -7, START_X = -8;

    private enum Kind { COVER, LEAVE, FEET }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeAlightCover", tickLimit = 3400)
    public void alightAndBadlyHurtItStaysBehindItsCover(TestContext context) { run(context, "Alightcover", Kind.COVER); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeAlightLeave", tickLimit = 3400)
    public void alightAndBadlyHurtItWalksOutOfTheBlazesSight(TestContext context) { run(context, "Alightleave", Kind.LEAVE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeAlightFeet", tickLimit = 3400)
    public void withFireAtItsFeetItGetsOutOfThatFirst(TestContext context) { run(context, "Alightfeet", Kind.FEET); }

    private static void run(TestContext context, String name, Kind kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = new CopyOnWriteArrayList<>();
        // Its steps against the blaze called off by the hazard while it was alight and nothing worse, and its health at the first.
        int[] cancelled = {0};
        float[] healthAtFirst = {-1};
        boolean[] watching = {false};
        var appender = new AbstractAppender("blazeAlight-" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!watching[0] || !line.startsWith(name + " ")) return;
                if (line.startsWith(name + " goal at ") || line.startsWith(name + " died at ") || line.contains("(F-25c6i3e)")) lines.add(line);
                int at = line.lastIndexOf('[');
                if (at < 0 || !line.contains(" CANCELLED: Hazard") || !PlayerRuntime.alightOnly(f.player())) return;
                String label = line.substring(at + 1);
                if (!List.of("Take cover from blaze", "Keep behind cover", "Rest behind cover", "Out of the blaze's sight", "Withdraw out of").stream().anyMatch(label::startsWith)) return;
                if (cancelled[0]++ == 0) healthAtFirst[0] = f.player().getHealth();
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        // p: where it comes out, by its own portal; c: the hall's middle; s: where it is set.
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1], s = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, arrived = {-1}, outAt = {-1}, clearAt = {-1};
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
                    c[0] = kind == Kind.COVER ? p[0] : p[0].add(-PORTAL_X, 0, -PORTAL_Z);
                    s[0] = kind == Kind.COVER ? c[0] : c[0].add(START_X, 0, 0);
                    FixtureGround.keep(context, nether, c[0].add(-19, -4, -10), c[0].add(17, 10, 10));
                    hall(nether, c[0], kind, true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> hall(nether, built, kind, false));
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
                .createAndAdd(() -> { if (context.getTick() - arrived[0] < SETTLE) throw new GameTestException("Coming out"); })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + p[0]);
                    hall(nether, c[0], kind, true);
                    if (kind != Kind.COVER) NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    if (kind == Kind.FEET) {
                        nether.setBlockState(s[0].down(), Blocks.NETHERRACK.getDefaultState());
                        nether.setBlockState(s[0], Blocks.FIRE.getDefaultState());
                    }
                    player.refreshPositionAndAngles(s[0].getX() + 0.5, s[0].getY(), s[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(kind == Kind.COVER ? 8.5f : kind == Kind.LEAVE ? 6 : 20);
                    player.getHungerManager().setFoodLevel(kind == Kind.COVER ? 6 : 16);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    player.setFireTicks(FIRE);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(c[0].getX() + 10.5, c[0].getY() + 3, c[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                    set[0] = context.getTick();
                    watching[0] = true;
                })
                .createAndAdd(() -> {
                    // Judged once, on the tick the watch ends: a failed step is asked again each tick while the game goes on.
                    if (verdict[0] == null) {
                        var player = f.player();
                        long t = context.getTick() - set[0];
                        if (player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "))) died[0] = true;
                        var mob = blaze[0];
                        boolean seen = !died[0] && mob.isAlive() && player.getServerWorld() == mob.getWorld() && NativeBlazeWithdrawGameTests.seen(mob, player);
                        if (outAt[0] < 0 && !died[0] && !seen) outAt[0] = t;
                        boolean inFire = !died[0] && BlockPos.stream(player.getBoundingBox().contract(1.0E-5)).anyMatch(cell -> player.getServerWorld().getBlockState(cell).isIn(BlockTags.FIRE));
                        if (clearAt[0] < 0 && !died[0] && !inFire && t > 0) clearAt[0] = t;
                        if (!died[0] && t < WATCH) throw new GameTestException("Watching: " + t);
                        watching[0] = false;
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String counts = String.format(Locale.ROOT, "%s, %d ticks in: died %s; health %.1f; %d step(s) called off for its burning, the first at %.1f health; first out of the "
                                        + "blaze's sight at %d, in it now %s; out of the fire's cell at %d; in %s; %d F-25c6i3e line(s)", name, t, died[0], player.getHealth(), cancelled[0],
                                healthAtFirst[0], outAt[0], seen, clearAt[0], player.getServerWorld().getRegistryKey().getValue().getPath(),
                                lines.stream().filter(l -> l.contains("(F-25c6i3e)")).count());
                        KindredMod.LOGGER.info("Blaze-alight fixture: {}; its steps: {}", counts, GameTestMessages.cap(steps));
                        String failure = died[0] ? "Died"
                                : kind == Kind.FEET ? clearAt[0] < 0 || clearAt[0] > OUT_BY ? "Not out of the fire within " + OUT_BY + " ticks" : ""
                                : cancelled[0] > 0 ? "A step called off for its burning"
                                : seen ? "In the blaze's sight at the end" : "";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; its steps: " + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The withdraw case's hall with its passage, or for the cover case the same with the passage bricked up: no ground out of the blaze's sight. */
    private static void hall(ServerWorld world, BlockPos middle, Kind kind, boolean build) {
        NativeBlazeWithdrawGameTests.hall(world, middle, build);
        if (!build || kind != Kind.COVER) return;
        for (BlockPos at : BlockPos.iterate(middle.add(-17, 0, -8), middle.add(-11, 2, 1))) world.setBlockState(at, Blocks.NETHER_BRICKS.getDefaultState());
    }
}
