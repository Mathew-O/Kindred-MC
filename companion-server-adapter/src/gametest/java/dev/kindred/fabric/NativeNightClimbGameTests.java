package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player deep in the ground at night, wanting wood, climbs on through the rock and waits for day only
 * near the top, instead of sitting the night out far below.
 *
 * Technical, STAGED (F-25c6k16a): 303 Kindred's own ground ({@link NativeWayBackGameTests}), bare-handed, night held, no
 * mobs. STAGED starts at the bottom of its way, 26 blocks under daylight: within {@value #CLIMB} ticks no more than
 * {@value #NEAR} under it and still under rock, never under open sky in the {@value #HELD} ticks after, and out within
 * {@value #OUT} of day. GUARD 1 starts 5 under daylight, GUARD 2 at the bottom with no open sky on its way in: each waits as
 * before for {@value #HELD} ticks.
 */
public final class NativeNightClimbGameTests implements FabricGameTest {
    static final int CLIMB = 1_500, HELD = 600, OUT = 1_200, NEAR = 10;
    private static final long NIGHT = 18_000, DAY = 1_000;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "nightClimbDeep", tickLimit = CLIMB + HELD + OUT + 400)
    public void deepAtNightItClimbsOnAndWaitsNearTheTop(TestContext context) {
        run(context, "Nightclimb", 150, true, true);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "nightClimbNear", tickLimit = HELD + 400)
    public void nearTheTopAtNightItWaitsAsBefore(TestContext context) {
        run(context, "Nearthetop", -6, true, false);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "nightClimbUnknown", tickLimit = HELD + 400)
    public void knowingNoOpenSkyItWaitsAsBefore(TestContext context) {
        run(context, "Knowsnosky", 150, false, false);
    }

    /** {@code from}: the cell of its way it starts at, from the end when negative. */
    private static void run(TestContext context, String name, int from, boolean wayKnown, boolean deep) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, CLIMB + HELD + OUT + 390);
        List<BlockPos> whole = NativeWayBackGameTests.cells(NativeWayBackGameTests.DEEP, context.getAbsolutePos(new BlockPos(12, 4, 20)));
        List<BlockPos> way = whole.subList(from < 0 ? whole.size() + from : from, whole.size());
        BlockPos start = way.getFirst(), daylight = way.getLast();
        long[] began = {-1};
        int[] near = {-1}, out = {-1}, waits = {0};
        String[] last = {""}, verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    NativeWayBackGameTests.ground(context, whole, NativeWayBackGameTests.Kind.OPEN);
                    context.getWorld().setTimeOfDay(NIGHT);
                    began[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - began[0] >= 60, "The light settling"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, 32));
                    player.getInventory().setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    if (wayKnown) f.runtime.campaignForTest(f.id).wayInForTest(start, way.reversed());
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start), "At its start: "
                        + f.player().getBlockPos().subtract(start).toShortString()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    began[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    // Decided once: a runner asks again each tick, and a failed case must not pass on a later one.
                    if (verdict[0] != null) {
                        context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                        return;
                    }
                    int on = (int) (context.getTick() - began[0]);
                    var bots = f.runtime.panelBots(Actor.console());
                    context.assertTrue(!bots.isEmpty() && f.player() != null && f.player().isAlive(), "Alive; last " + last[0]);
                    String progress = bots.getFirst().goalProgress();
                    if (!progress.equals(last[0]) && progress.contains("aylight")) waits[0]++;
                    last[0] = progress;
                    BlockPos feet = f.player().getBlockPos();
                    boolean open = context.getWorld().isSkyVisible(feet.up());
                    int below = daylight.getY() - feet.getY();
                    if (near[0] < 0 && deep && below <= NEAR && !open) near[0] = on;
                    int nightEnds = !deep ? HELD : near[0] < 0 ? CLIMB : near[0] + HELD;
                    boolean night = on <= nightEnds;
                    context.getWorld().setTimeOfDay(night ? NIGHT : DAY);
                    String said = on + " ticks on, " + below + " under daylight, near the top at " + near[0] + ", " + waits[0] + " waits; last " + progress;
                    String wrong = null;
                    if (night && open) wrong = "Under open sky at night";
                    else if (deep && near[0] < 0 && on >= CLIMB) wrong = "Not near the top in " + CLIMB + " ticks of night";
                    else if (!deep && on >= HELD) wrong = waits[0] == 0 ? "It did not wait" : feet.getY() > start.getY() + 2 ? "It climbed on" : "";
                    else if (deep && !night && open) wrong = "";
                    else if (deep && !night && on > nightEnds + OUT) wrong = "Not out in " + OUT + " ticks of day";
                    context.assertTrue(wrong != null, "Going on: " + said);
                    verdict[0] = wrong.isEmpty() ? "" : wrong + ": " + said;
                    KindredMod.LOGGER.info("Night climb fixture {} {}: {}", deep ? "DEEP" : wayKnown ? "NEAR" : "UNKNOWN", wrong.isEmpty() ? "held" : "FAILED (" + wrong + ")", said);
                    context.assertTrue(wrong.isEmpty(), verdict[0]);
                })
                .createAndAdd(() -> {
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
