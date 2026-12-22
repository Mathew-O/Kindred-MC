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
 * In plain terms: in the Nether, an AI player badly hurt by a blaze, with nothing to eat, that picks something up just as
 * it puts up its cover, puts the cover up again; it does not wait in the open behind no block.
 *
 * Technical: F-25c6i3g. On main 97a9e8f7's own CI (run 50949292104, attempt 2) {@link NativeBlazeHurtGameTests}' NO FOOD
 * case picked up crimson_roots in its hall as "Take cover from blaze" was placed; `NativePlaceAction`'s whole-inventory
 * precondition refused it ("Placement preconditions, claim, or policy no longer valid; no block placed"); the general
 * failure rule in `PortalRunCampaign.taskFinished` (`avoid`) set the refused cell aside a minute; the cell above it had
 * nothing to place against, so `cover()` gave nothing and `keepCover` waited "Keep behind cover from blaze" behind no
 * block, the blaze in sight, until fireballed at 83 ticks with no fight. About 4 in 40 CI runs.
 *
 * STAGED: {@link NativeBlazeHurtGameTests}' NO FOOD scene (its hall, health {@value #HURT}, food {@value #FOOD} with the
 * bread taken, a blaze {@value #OFF} east and three up, set on the player). The pickup is staged: as the player's first
 * placement after staging takes its inventory snapshot (told by `NativePlaceAction`'s test-only {@code PlaceSnapshotHook},
 * which only times this), one crimson_roots is put in its inventory, as a drop picked up then would be.
 *
 * STALE fails on: a STAGING ERROR when no "Take cover from" placement is refused so within {@value #WATCH} ticks; a death
 * within {@value #WATCH} ticks; or no "Take cover from" placement COMPLETED within {@value #COVER_BY} ticks of the refusal.
 * Bar: main fails at least 7 of 10; the branch passes at least 19 of 20.
 */
public final class NativeCoverStaleGameTests implements FabricGameTest {
    static final int HURT = 5, FOOD = 16, OFF = 10, WATCH = 600, COVER_BY = 40;
    static final String STALE = "native_place BLOCKED: Placement preconditions, claim, or policy no longer valid";

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "coverStale", tickLimit = 3400)
    public void badlyHurtByABlazeAPickupAsItPutsUpCoverItPutsTheCoverUpAgain(TestContext context) {
        String name = "Blazestale";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = watch(context, name);
        BlockPos[] p = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, refusedAt = {-1}, coveredAt = {-1};
        boolean[] died = {false};
        String[] verdict = {null};
        FixtureGround.whenDone(context, () -> NativePlaceAction.snapshotTakenForTest = null);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    FixtureGround.keep(context, nether, p[0].add(-NativeBlazeHurtGameTests.WEST - 1, -4, -NativeBlazeHurtGameTests.SIDE - 1),
                            p[0].add(NativeBlazeHurtGameTests.EAST + 1, NativeBlazeHurtGameTests.ROOF + 1, NativeBlazeHurtGameTests.SIDE + 1));
                    NativeBlazeHurtGameTests.hall(nether, p[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = p[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeHurtGameTests.hall(nether, built, false));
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
                    NativeBlazeHurtGameTests.hall(nether, p[0], true);
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(p[0].getX() + 0.5 + OFF, p[0].getY() + 3, p[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player);
                    blaze[0] = mob;
                    // STAGED timing: one pickup into the window between the placement's snapshot and its admission.
                    NativePlaceAction.snapshotTakenForTest = who -> {
                        if (!who.getName().getString().equals(name)) return;
                        NativePlaceAction.snapshotTakenForTest = null;
                        who.getInventory().insertStack(new ItemStack(Items.CRIMSON_ROOTS));
                    };
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    if (!died[0] && (player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at ")))) died[0] = true;
                    if (refusedAt[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " " + STALE) && l.endsWith("[Take cover from blaze]"))) refusedAt[0] = t;
                    if (refusedAt[0] >= 0 && coveredAt[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " native_place COMPLETED [Take cover from"))) coveredAt[0] = t;
                    boolean decided = died[0] || t >= WATCH || refusedAt[0] >= 0 && (coveredAt[0] >= 0 || t - refusedAt[0] > COVER_BY);
                    if (!decided) throw new net.minecraft.test.GameTestException("Watching: " + t);
                    if (verdict[0] == null) {
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: died %s; health %.1f; refused at %d; cover put up again at %d; the blaze %s",
                                name, t, died[0], player.getHealth(), refusedAt[0], coveredAt[0], blaze[0].isAlive() ? "alive" : "dead");
                        KindredMod.LOGGER.info("Cover-stale fixture: {}; its steps: {}", counts, GameTestMessages.cap(steps));
                        String failure = refusedAt[0] < 0 ? (died[0] ? "STAGING ERROR (died before any refusal)" : "STAGING ERROR: no cover placement refused so")
                                : died[0] && coveredAt[0] < 0 ? "Died behind no cover"
                                : coveredAt[0] < 0 ? "No cover put up within " + COVER_BY + " ticks of the refusal"
                                : coveredAt[0] - refusedAt[0] > COVER_BY ? "Cover put up again only " + (coveredAt[0] - refusedAt[0]) + " ticks after the refusal"
                                : died[0] ? "Died" : "";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; " + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Its goal, place and death lines, as logged under its name. */
    private static List<String> watch(TestContext context, String name) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("coverStale-" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " goal at ") || line.startsWith(name + " died at ") || line.startsWith(name + " native_place ")) lines.add(line);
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
