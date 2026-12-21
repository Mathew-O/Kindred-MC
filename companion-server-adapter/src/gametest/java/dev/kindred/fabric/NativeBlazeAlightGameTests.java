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
 * In plain terms: in the Nether, an AI player alight and badly hurt by a blaze puts a block between itself and the blaze and
 * stays behind it, rather than have its cover and its wait behind it called off again and again because it is on fire. In
 * lava it still gets out of the lava first.
 *
 * Technical: F-25c6i3e. In e40c10 303 Kindred (tick 196006, Nether Y73), alight at 5.6 with nothing to eat, F-25c6i3 gave
 * "Take cover from blaze", ended `native_place CANCELLED: Hazard/threat detected: urgent retreat required`; then its hold,
 * "Keep behind cover from blaze", was cancelled so 37 times in 113 ticks of the hazard spell ("saw alight", nothing else),
 * and it was fireballed. F-25c6n5's `coveringAlight` exempts "Take cover from …" from that interrupt while alight only and a
 * shooter is in sight; it did not hold there, and nothing exempts the hold.
 *
 * STAGED: as {@link NativeBlazeHurtGameTests} (the crossing on its own End goal; the hall built before it set out, where it
 * comes out, sealed in bedrock, kept and put back), and as it comes out: health {@value #HEALTH}, food {@value #FOOD}, nothing
 * to eat, set alight for {@value #FIRE} ticks, a blaze {@value #OFF} east and three up, persistent, its AI on, set on it with
 * {@code setTarget}. The cancellations are the runtime's own hazard interrupt, not staged. ALIGHT: so. LAVA (the guard): as
 * ALIGHT, standing in a lava source one deep, where the interrupt must still take it out of the lava. Watches {@value #WATCH}
 * ticks.
 *
 * ALIGHT fails on a death; on no "Take cover from blaze" block placed within {@value #COVER_BY} ticks of its hurt spell's
 * start (F-25c6i3's "badly hurt" line); or on the hazard cancelling its cover's place or a hold ("Keep behind cover from …",
 * "Out of the blaze's sight: a moment") on a tick it was alight only ({@code PlayerRuntime.alightOnly}) and had seen the blaze
 * within the {@value #SEEN_WITHIN} ticks before (the fixture's own {@code canSee}, kept each tick). LAVA (a guard) fails if a
 * cover or hold task completes while it stands in lava; it is not asked to live. Each logs its cover placed and cancelled,
 * its holds cancelled, those cancelled so, its ticks in lava, and how it ended.
 *
 * Corrected after the first main ×10 at {@code dd2cdeff}, at the lead's word: LAVA read the panel's step label, which stays
 * "Take cover from blaze" while the hazard cancels the tasks under it (a measuring error: it failed 10 of 10 on main though
 * its tasks were cancelled); ALIGHT's cancels while alight with the blaze lately seen were what the lead's approval asked to
 * be measured, not yet a failure (it failed 3 of 10, deaths only).
 */
public final class NativeBlazeAlightGameTests implements FabricGameTest {
    static final float HEALTH = 8.5f;
    static final int FOOD = 6, FIRE = 100, OFF = 10, WATCH = 300, COVER_BY = 60, SEEN_WITHIN = 40;
    private static final int WEST = 10, EAST = 16, SIDE = 9, ROOF = 9;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeAlight", tickLimit = 3400)
    public void alightAndBadlyHurtByABlazeItPutsUpItsCoverAndStaysBehindIt(TestContext context) {
        run(context, "Blazealight", false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeAlightLava", tickLimit = 3400)
    public void alightInLavaWithABlazeAboutItStillGetsOutOfTheLava(TestContext context) {
        run(context, "Blazelava", true);
    }

    private static void run(TestContext context, String name, boolean lava) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        // When its hurt spell began and its first cover block went down, and when it last saw the blaze, in test ticks; -1 while
        // not. Cover or hold cancelled by the hazard while alight only and the blaze lately seen; cover or hold done in lava.
        long[] spellAt = {-1}, coverAt = {-1}, sawAt = {Long.MIN_VALUE / 2}, cancelledSeen = {0}, doneInLava = {0};
        BlazeEntity[] seenBlaze = new BlazeEntity[1];
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("blazeAlight-" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " ") || line.startsWith("F-25c6i3: " + name + " ")) lines.add(line);
                if (spellAt[0] < 0 && line.startsWith("F-25c6i3: " + name + " badly hurt")) spellAt[0] = context.getTick();
                if (coverAt[0] < 0 && line.startsWith(name + " native_place COMPLETED [Take cover from blaze")) coverAt[0] = context.getTick();
                boolean coverTask = line.contains("[Take cover from blaze") || line.contains("[Keep behind cover from") || line.contains("[Out of the blaze's sight");
                if (!coverTask || seenBlaze[0] == null) return;
                var player = f.player();
                if ((line.startsWith(name + " native_place CANCELLED: Hazard") || line.startsWith(name + " native_wait CANCELLED: Hazard"))
                        && PlayerRuntime.alightOnly(player) && context.getTick() - sawAt[0] <= SEEN_WITHIN) cancelledSeen[0]++;
                if ((line.startsWith(name + " native_place COMPLETED") || line.startsWith(name + " native_wait COMPLETED")) && player.isInLava()) doneInLava[0]++;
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
        long[] set = {-1}, inLava = {0};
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
                    hall(nether, p[0], true, lava);
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY() - (lava ? 1 : 0), p[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    // STAGED: its health, food, nothing to eat, and the fire.
                    player.setHealth(HEALTH);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    player.setFireTicks(FIRE);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(p[0].getX() + 0.5 + OFF, p[0].getY() + 3, p[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                    seenBlaze[0] = mob;
                    lines.clear();
                    cancelledSeen[0] = 0;
                    doneInLava[0] = 0;
                    spellAt[0] = -1;
                    coverAt[0] = -1;
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    if (!died[0] && (player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at ")))) died[0] = true;
                    if (!died[0] && player.isInLava()) inLava[0]++;
                    if (!died[0] && blaze[0].isAlive() && player.canSee(blaze[0])) sawAt[0] = context.getTick();
                    if (!died[0] && t < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + t);
                    if (verdict[0] == null) {
                        long placed = lines.stream().filter(l -> l.startsWith(name + " native_place COMPLETED [Take cover from blaze")).count();
                        long placeCancelled = lines.stream().filter(l -> l.startsWith(name + " native_place CANCELLED: Hazard") && l.contains("[Take cover from")).count();
                        long holdCancelled = lines.stream().filter(l -> l.startsWith(name + " native_wait CANCELLED: Hazard")
                                && (l.contains("[Keep behind cover from") || l.contains("[Out of the blaze's sight"))).count();
                        long coverAfter = spellAt[0] < 0 || coverAt[0] < 0 ? -1 : coverAt[0] - spellAt[0];
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: died %s; health %.1f; cover placed %d, its place cancelled by the hazard %d, "
                                        + "its holds cancelled by the hazard %d; cover or hold cancelled alight only with the blaze seen within %d: %d; spell at %d, first cover "
                                        + "%d ticks after; ticks in lava %d, cover or hold done in lava %d; the blaze %s", name, t, died[0], player.getHealth(), placed,
                                placeCancelled, holdCancelled, SEEN_WITHIN, cancelledSeen[0], spellAt[0] < 0 ? -1 : spellAt[0] - set[0], coverAfter, inLava[0],
                                doneInLava[0], blaze[0].isAlive() ? "alive" : "dead");
                        KindredMod.LOGGER.info("Blaze-alight fixture: {}; its steps: {}", counts, GameTestMessages.cap(steps));
                        String failure = lava ? (doneInLava[0] > 0 ? doneInLava[0] + " cover or hold task(s) done in lava" : "")
                                : died[0] ? "Died"
                                : cancelledSeen[0] > 0 ? cancelledSeen[0] + " cover or hold task(s) cancelled alight only with the blaze lately seen"
                                : spellAt[0] < 0 ? "No hurt spell"
                                : coverAt[0] < 0 || coverAt[0] - spellAt[0] > COVER_BY ? "No cover within " + COVER_BY + " ticks of its spell" : "";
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
