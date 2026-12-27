package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: in the Nether with nothing to eat and too hungry to heal, an AI player goes home while it is still well; with bread it stays.
 *
 * Technical: F-25c4ea1. Main sends it home only once it is badly hurt: 22 of e40c14's 40 visits were told so at 1.5 to 11.5 health, and of the 7 told 148 or more from their portal none got through it.
 *
 * STAGED: {@link NativeHomeFarGameTests}' crossing, hall and corridor, with no blaze: {@value #SETTLE} ticks after it comes out it is set in the
 * hall at full health, food {@value #FOOD}, and what it had to eat taken away, or eight bread left it.
 *
 * Criteria, fixed before any counted run, over {@value #WATCH} ticks from then:
 * <ul>
 * <li>Hungryhome, its portal about {@value #NEAR} off: in the Overworld. Kept if the code without it fails at least 7 of 10; the change at least 19 of 20.</li>
 * <li>Hungryfar, about {@value #FAR} off: the same, a comparison with no bar.</li>
 * <li>Hungryonce, {@value #NEAR} off on five health, and Wellonce, on twenty: home, and in {@value #WATCH} ticks more not in the Nether again, or only once its hold has ended by its own line. The change 40 of 40.</li>
 * <li>Twotrips, {@value #NEAR} off, its food kept at {@value #LOW}: home; {@value #STAY} ticks later set in again at its portal (STAGED), if it isn't in by itself; home again within {@value #AGAIN} ticks,
 * and never "gets no nearer home". Without the trip's clock forgotten at home it fails at least 7 of 10; the change 40 of 40.</li>
 * <li>Fedtrip, {@value #NEAR} off with bread: alive and still in the Nether at the end. The code without it at least 9 of 10; the change at least 19 of 20.</li>
 * </ul>
 */
public final class NativeHungryTripGameTests implements FabricGameTest {
    static final int FOOD = 15, SETTLE = 10, WATCH = 2400, NEAR = 60, FAR = 200, LOW = 5, AGAIN = 600, STAY = 2000;
    private static final int PORTAL_Z = -7;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryTripHome", tickLimit = WATCH + 2400)
    public void wellButWithNothingToEatItGoesHome(TestContext context) {
        run(context, "Hungryhome", NEAR, 0);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryTripFar", tickLimit = WATCH + 2400, required = false)
    public void wellButWithNothingToEatFarOffItGoesHome(TestContext context) {
        run(context, "Hungryfar", FAR, 0);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryTripFed", tickLimit = WATCH + 2400)
    public void withBreadItStays(TestContext context) {
        run(context, "Fedtrip", NEAR, 8);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryTripOnce", tickLimit = 2 * WATCH + 2400)
    public void homeHungryItDoesNotGoStraightBackIn(TestContext context) {
        run(context, "Hungryonce", NEAR, 0);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryTripWellOnce", tickLimit = 2 * WATCH + 2400)
    public void homeHungryAndWellItDoesNotGoStraightBackIn(TestContext context) {
        run(context, "Wellonce", NEAR, 0);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryTripTwo", tickLimit = 2 * WATCH + 2400)
    public void inASecondTimeHungryItGoesHomeAsSoonAsTheFirst(TestContext context) {
        run(context, "Twotrips", NEAR, 0);
    }

    private static void run(TestContext context, String name, int far, int bread) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2 * WATCH + 2000);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " crossing held ", " gets no nearer home");
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        // Hungryonce, hurt too, on the hurt spell's own way home (F-25c6n20), and Wellonce: then watched as long again at home.
        boolean once = name.endsWith("once"), two = name.equals("Twotrips");
        long[] again = {-1};
        long[] set = {-1}, arrived = {-1}, homeAt = {-1};
        double[] nearest = {Double.MAX_VALUE};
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
                    c[0] = p[0].add(far, 0, -PORTAL_Z);
                    FixtureGround.keep(context, nether, c[0].add(-far - NativeHomeFarGameTests.PAST - 1, -4, -10), c[0].add(17, 10, 10));
                    NativeHomeFarGameTests.build(nether, c[0], far, true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> NativeHomeFarGameTests.build(nether, built, far, false));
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
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the corridor: at " + player.getBlockPos() + ", the portal at " + p[0]);
                    NativeHomeFarGameTests.build(nether, c[0], far, true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(name.equals("Hungryonce") ? 5 : 20);
                    player.getHungerManager().setFoodLevel(two ? LOW : FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    if (bread > 0) inventory.setStack(3, new ItemStack(Items.BREAD, bread));
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long t = context.getTick() - set[0];
                        boolean dead = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        boolean home = !dead && player.getServerWorld().getRegistryKey() == World.OVERWORLD;
                        double off = home || dead ? 0 : Math.sqrt(player.getBlockPos().getSquaredDistance(p[0]));
                        String failure = null;
                        if (!home && !dead) nearest[0] = Math.min(nearest[0], off);
                        if (two && !dead) player.getHungerManager().setFoodLevel(LOW); // STAGED: it eats nothing and gets no hungrier.
                        if (dead) failure = "Died";
                        else if (two && (homeAt[0] >= 0 || home)) {
                            if (homeAt[0] < 0) homeAt[0] = t;
                            if (home && again[0] < 0 && t - homeAt[0] >= STAY) { // STAGED: in again at its portal, which it takes to be where it comes in; by itself it comes in when its look for food at home is over, some time after its hold.
                                player.teleport(context.getWorld().getServer().getWorld(World.NETHER), p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                                f.runtime.interruptForFixtures(f.id, "Set in again"); // No walk of the Overworld's goes on in there, as none does through a real portal.
                                again[0] = t;
                                throw new GameTestException("Set in again: " + t);
                            }
                            if (!home && again[0] < 0) again[0] = t;
                            if (lines.stream().anyMatch(l -> l.contains(" gets no nearer home"))) failure = "Gave its way home up " + (again[0] < 0 ? "on its first trip" : (t - again[0]) + " ticks after it went in again");
                            else if (again[0] >= 0 && home) failure = "";
                            else if (again[0] >= 0 && t - again[0] > AGAIN) failure = "Not home " + AGAIN + " ticks after it went in again";
                        }
                        else if (once && (homeAt[0] >= 0 || home)) {
                            // Home hungry: not in again before it has eaten or its hold has given up, by the hold's own line.
                            if (homeAt[0] < 0) homeAt[0] = t;
                            boolean let = lines.stream().anyMatch(l -> l.startsWith(name + " crossing held ") && l.contains("; ended: "));
                            if (!home) failure = let ? "" : "In again " + (t - homeAt[0]) + " ticks after it came home, nothing eaten and not let through";
                            else if (t - homeAt[0] >= WATCH) failure = "";
                        }
                        else if (home) failure = bread > 0 ? "Home with bread in hand" : "";
                        else if (t >= WATCH) failure = bread > 0 ? "" : "Not home in " + WATCH + " ticks";
                        if (failure == null) throw new GameTestException("Watching: " + t);
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String counts = String.format(java.util.Locale.ROOT, "%s: %d ticks" + (two ? ", home first at " + homeAt[0] + ", in again at " + again[0] : "") + "; nearest %.0f; health %.1f, food %d; in %s", name, t,
                                home ? 0.0 : nearest[0] == Double.MAX_VALUE ? -1 : nearest[0], player.getHealth(), player.getHungerManager().getFoodLevel(),
                                player.getServerWorld().getRegistryKey().getValue().getPath());
                        KindredMod.LOGGER.info("Hungry-trip fixture: {}: {}; its steps: {}", failure.isEmpty() ? "PASSED" : failure, counts, GameTestMessages.cap(steps));
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; " + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
