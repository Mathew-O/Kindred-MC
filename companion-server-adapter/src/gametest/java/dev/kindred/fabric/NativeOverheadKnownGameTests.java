package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CodEntity;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;

/**
 * In plain terms: an AI player that opened its ceiling to the water over it, and is then taken off from there or finds a fish in the hole, closes it and plays on.
 * Before, it was out of the game for good, though nothing was lost and nothing in doubt.
 *
 * Technical: F-22c233, from e40c17's 606 Sol (run 52113845892, tick 72,100 of 288,000). STAGED: the sea, the tunnel, the kit and the start of
 * {@link NativeSeabedWaterGameTests} (seed 606's own ground).
 * <ul>
 *   <li><b>ELSEWHERE</b>: in the tick its ceiling is to be opened a move elsewhere is begun, {@value #OFF} blocks east along its tunnel, as the watchdog began Sol's, which dug its way
 *   five blocks off. The ground is plain here, its layers seed 606's.</li>
 *   <li><b>FISH</b>: once its bucket is filled a cod is in the opening, its mind off, so that the block will not go there; it is gone {@value #STAYS} ticks
 *   after the player first tries.</li>
 *   <li><b>FISH STAYS</b>: the cod never goes: the opening is let be, and the player plays on.</li>
 *   <li><b>TAKEN OFF</b>: once its bucket is filled the player is set {@value #AWAY} blocks along its tunnel, as a blow or a fight would take it: it goes back and closes it.</li>
 *   <li><b>DIES</b>: once its bucket is filled the player is killed under its open ceiling. Passes when it has come back, and {@value #AFTER} ticks on is alive, not held, and
 *   has not once been given a step of its opening.</li>
 * </ul>
 * Each of the others passes when, {@value #ON} ticks after its ceiling was opened, the player is in the world, alive and not held for a reconcile, and, but for FISH STAYS, the opening closed.
 */
public final class NativeOverheadKnownGameTests implements FabricGameTest {
    static final int OFF = 12, AWAY = 7, AFTER = 200, STAYS = 20, ON = 1200, OPEN_BY = 1200;

    private enum Case { ELSEWHERE, FISH, FISH_STAYS, TAKEN_OFF, DIES }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "overheadKnown1", tickLimit = 3200)
    public void aMoveElsewhereBegunAsItsCeilingOpensWaitsUntilItIsClosed(TestContext context) { run(context, "Overaway", Case.ELSEWHERE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "overheadKnown2", tickLimit = 3200)
    public void aFishInTheOpeningAsItClosesItIsNoReasonToBeLost(TestContext context) { run(context, "Overfish", Case.FISH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "overheadKnown3", tickLimit = 3200)
    public void anOpeningItCannotCloseIsLetBeAndItPlaysOn(TestContext context) { run(context, "Overstays", Case.FISH_STAYS); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "overheadKnown4", tickLimit = 3200)
    public void takenOffFromUnderItsOpeningItGoesBackAndClosesIt(TestContext context) { run(context, "Overback", Case.TAKEN_OFF); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "overheadKnown5", tickLimit = 3200)
    public void deadUnderItsOpeningItWakesToItsPlanNotToTheOpening(TestContext context) { run(context, "Overdies", Case.DIES); }

    private static void run(TestContext context, String name, Case which) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3100);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        BlockPos[] opening = {null};
        CodEntity[] cod = {null};
        net.minecraft.entity.Entity[] killed = {null};
        int[] steps = {0};
        long[] began = {-1}, opened = {-1}, tried = {-1}, woke = {-1}, lost = {-1};
        String[] last = {""}, verdict = {null};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    int sea = NativeSeabedWaterGameTests.SEA;
                    FixtureGround.keep(context, o.add(-sea - 2, -4, -sea - 2), o.add(sea + 2, 10, sea + 2));
                    NativeSeabedWaterGameTests.sea(context, o, which == Case.FISH || which == Case.FISH_STAYS, Blocks.DIRT.getDefaultState());
                    // Open to walk off along, as Sol dug itself five blocks off.
                    if (which == Case.ELSEWHERE || which == Case.TAKEN_OFF || which == Case.DIES) for (int x = 2; x <= OFF; x++) for (int y = 0; y <= 1; y++) context.getWorld().setBlockState(o.add(x, y, 0), Blocks.AIR.getDefaultState());
                    context.getWorld().setTimeOfDay(6000);
                    NativeSeabedWaterGameTests.kit(f.player(), true);
                    NativeSeabedWaterGameTests.seeTheSea(context, f, o, o);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "In its tunnel"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    began[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    if (verdict[0] != null) { context.assertTrue(verdict[0].isEmpty(), verdict[0]); return; }
                    long now = context.getTick();
                    var player = f.player();
                    boolean held = f.runtime.reconciliationBlockedForFixtures(f.id);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    // Held by its goal, it is lost already: the runtime takes it out only as its next step ends, and it has none.
                    if ((held || progress.contains("held for reconciliation")) && lost[0] < 0) lost[0] = now;
                    if (!progress.equals(last[0])) seen.append(now - began[0]).append(": ").append(progress).append("; ");
                    last[0] = progress;
                    int at = progress.indexOf("Water over its head: open ");
                    if (opening[0] == null && at >= 0) {
                        String[] c = progress.substring(at + "Water over its head: open ".length()).replaceAll(" \\(.*", "").split(", ");
                        opening[0] = new BlockPos(Integer.parseInt(c[0].trim()), Integer.parseInt(c[1].trim()), Integer.parseInt(c[2].trim()));
                        opened[0] = now;
                        if (which == Case.ELSEWHERE) f.runtime.campaignForTest(f.id).relocateForTest(opening[0].down(2).east(OFF));
                    }
                    if (opening[0] == null) {
                        context.assertTrue(now - began[0] <= OPEN_BY, "STAGING ERROR: its ceiling never opened; " + GameTestMessages.cap(seen.toString()));
                        throw new GameTestException("Before its ceiling opens");
                    }
                    if (which == Case.TAKEN_OFF && tried[0] < 0 && player != null && player.getInventory().count(Items.WATER_BUCKET) > 0) {
                        tried[0] = now;
                        player.refreshPositionAndAngles(o.getX() + AWAY + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    }
                    if ((which == Case.FISH || which == Case.FISH_STAYS) && cod[0] == null && player != null && player.getInventory().count(Items.WATER_BUCKET) > 0) {
                        var world = context.getWorld();
                        cod[0] = new CodEntity(EntityType.COD, world);
                        cod[0].refreshPositionAndAngles(opening[0].getX() + 0.5, opening[0].getY() + 0.3, opening[0].getZ() + 0.5, 0, 0);
                        cod[0].setAiDisabled(true);
                        cod[0].setInvulnerable(true);
                        cod[0].setPersistent();
                        world.spawnEntity(cod[0]);
                    }
                    if (tried[0] < 0 && cod[0] != null && progress.contains("Water over its head: reseal ")) tried[0] = now;
                    if (which == Case.FISH && tried[0] >= 0 && now - tried[0] >= STAYS) cod[0].discard();
                    if (which == Case.DIES) {
                        if (tried[0] < 0 && player != null && player.getInventory().count(Items.WATER_BUCKET) > 0) {
                            tried[0] = now;
                            killed[0] = player;
                            player.damage(player.getDamageSources().outOfWorld(), 1000);
                            throw new GameTestException("Killed");
                        }
                        if (tried[0] >= 0 && woke[0] < 0 && player != null && player != killed[0] && player.isAlive()) woke[0] = now;
                        // From the tick after: on the waking tick its panel still tells its last step.
                        if (woke[0] >= 0 && now > woke[0] && progress.contains("Water over its head")) steps[0]++;
                        if (lost[0] < 0 && (woke[0] < 0 || now - woke[0] < AFTER) && now - opened[0] < ON) throw new GameTestException("Until it has woken: " + (now - opened[0]));
                        boolean fine = lost[0] < 0 && woke[0] >= 0 && steps[0] == 0 && player != null && player.isAlive();
                        String said = String.format(Locale.ROOT, "%s; woke %d ticks after its death; %d ticks with a step of its opening since; %s", lost[0] >= 0 ? "held for a reconcile" : "not held",
                                woke[0] < 0 ? -1 : woke[0] - tried[0], steps[0], seen.length() > 500 ? "..." + seen.substring(seen.length() - 500) : seen);
                        KindredMod.LOGGER.info("Overhead-known fixture ({}): {}; {}", name, fine ? "PASS" : "FAIL", GameTestMessages.cap(said));
                        verdict[0] = fine ? "" : GameTestMessages.cap(said);
                        context.assertTrue(fine, verdict[0]);
                        f.runtime.stop();
                        return;
                    }
                    boolean dead = player != null && !player.isAlive();
                    if (lost[0] < 0 && !dead && now - opened[0] < ON) throw new GameTestException("Watching: " + (now - opened[0]));
                    boolean closed = !context.getWorld().getBlockState(opening[0]).getCollisionShape(context.getWorld(), opening[0]).isEmpty();
                    boolean pass = lost[0] < 0 && !dead && player != null && (closed || which == Case.FISH_STAYS);
                    String told = String.format(Locale.ROOT, "%s; %s after its ceiling at %s was opened; it %s; the opening %s; water buckets %d; %s", lost[0] >= 0 ? "held for a reconcile" : dead ? "dead" : "playing on",
                            (now - opened[0]) + " ticks", opening[0].subtract(o).toShortString(), player == null ? "gone" : "at " + player.getBlockPos().subtract(o).toShortString(), closed ? "closed" : "open",
                            player == null ? -1 : player.getInventory().count(Items.WATER_BUCKET), seen.length() > 700 ? "..." + seen.substring(seen.length() - 700) : seen);
                    KindredMod.LOGGER.info("Overhead-known fixture ({}): {}; {}", name, pass ? "PASS" : "FAIL", GameTestMessages.cap(told));
                    if (cod[0] != null) cod[0].discard();
                    verdict[0] = pass ? "" : GameTestMessages.cap(told);
                    context.assertTrue(pass, verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
