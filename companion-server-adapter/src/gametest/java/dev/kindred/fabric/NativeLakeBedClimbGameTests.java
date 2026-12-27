package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** On 707, under a frozen lake's bed with no pickaxe: out from under it to dry ground, not to and fro beneath it (F-25c4cq). */
public final class NativeLakeBedClimbGameTests implements FabricGameTest {
    /**
     * Climbing by hand toward the surface for logs, its pickaxe worn out, it comes up under a lake's bed: it gets out from
     * under the lake onto dry ground under the sky, rather than stepping aside and back to the wall beneath it. In E-40's
     * iteration 15 (`e40a15-dbf4e5c`) on 707 Echo's stone pickaxe wore out branch mining at Y=19. It climbed by hand toward
     * the surface for logs for sticks and came up under the bed of a frozen lake, 18 across, at 29, 55, -132. There, for 10
     * stuck spells, it went "step aside" to 29, 55, -131 and "to the wall" back, 10,564 such lines in its console. Staged:
     * the block of the run's kept world round it (read offline, diagnosis only), 28 by 17 by 23, the liquid on the block's
     * faces made stone; daylight held; the player where Echo stood, with what Echo had left: a stone sword, seven raw
     * iron, cobblestone, coal and bread, no pickaxe and no wood. Passes once it stands on dry ground under the open sky,
     * within 12,000 ticks, alive (by hand, stone takes it some seven seconds a block, and the way out is a score of them),
     * having stepped aside and back to the wall fewer than 100 times on the way: Echo's loop was those two steps, over and
     * over, and with them the watchdog's moves came only after three minutes of it.
     */
    @GameTest(templateName = "kindred_gametest:lakebed-707", skyAccess = true, batchId = "lakeBed707", tickLimit = 12600)
    public void underALakesBedWithNoPickaxeItGetsOutFromUnderTheLake(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 12500);
        // The structure is placed one above the test's origin: the file's 11, 5, 10 (29, 55, -132 in the world) is here 11, 6, 10.
        BlockPos o = context.getAbsolutePos(new BlockPos(11, 6, 10));
        int[] watched = new int[1];
        int[] turns = {0};
        String[] last = {""};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "LakeBed"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(3, new ItemStack(Items.RAW_IRON, 7));
                    inventory.setStack(4, new ItemStack(Items.COAL, 6));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "Under the lake: at "
                        + f.player().getBlockPos().subtract(o).toShortString()))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), (player == null ? "No body" : "The player died ("
                            + (player.getRecentDamageSource() == null ? "no damage source" : player.getRecentDamageSource().getName()) + " at "
                            + player.getBlockPos().subtract(o).toShortString() + ")") + "; " + seen);
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    if ((progress.endsWith(": step aside") || progress.endsWith(": to the wall")) && !progress.equals(last[0])) turns[0]++;
                    last[0] = progress;
                    if (watched[0]++ % 1000 == 0) seen.append(watched[0]).append(": ").append(progress).append(" @ ")
                            .append(player.getBlockPos().subtract(o).toShortString()).append("; ");
                    BlockPos at = player.getBlockPos();
                    String tail = seen.length() > 600 ? "..." + seen.substring(seen.length() - 600) : seen.toString();
                    context.assertTrue(turns[0] < 100, "To and fro under the lake: " + turns[0] + " steps aside and back to the wall in "
                            + watched[0] + " ticks; " + tail);
                    context.assertTrue(watched[0] <= 12000, "Still under the lake after 12,000 ticks, " + turns[0] + " steps aside and to the wall: " + tail
                            + " now " + progress + " @ " + at.subtract(o).toShortString());
                    boolean out = player.isOnGround() && !player.isTouchingWater() && context.getWorld().isSkyVisible(at.up());
                    context.assertTrue(out, "Not out from under the lake yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Lake bed 707: out under the sky after {} ticks at {}, {} steps aside and to the wall; {}", watched[0],
                            f.player().getBlockPos().subtract(o).toShortString(), turns[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** By when it is out under the sky, by its own climb: a player that gets nowhere for so long is moved on by its watchdog, which the staged ground lets it. */
    static final int OUT_BY = 3_600;

    /**
     * Digging by hand out from under a lake, it comes to the lake's edge: the gravel over it dry on top, the water beside it. It digs on along
     * there, and gets out under the open sky (F-25c4gp). In main-t76 (run 52014239859) on 202 Kindred, its pickaxe gone, came so to 99, 57, -16 at
     * tick 92,248 and stood there to the end of the run: every ceiling round it was refused for the water, and none counted as under it. Staged: the
     * moment kept of it at tick 95,280, 33 by 17 by 33, the water on the block's faces made stone so that it does not spill out; daylight held; the
     * player where Kindred stood, with what matters of its pack: no pickaxe, one plank and no stick. Passes once it stands on dry ground under the
     * open sky within {@value #OUT_BY} ticks, alive.
     */
    @GameTest(templateName = "kindred_gametest:lake-edge-202", skyAccess = true, batchId = "lakeEdge202", tickLimit = OUT_BY + 600)
    public void atALakesEdgeWithNoPickaxeItDigsOnAlongAndGetsOut(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, OUT_BY + 500);
        // The structure is placed one above the test's origin: the file's 16, 8, 16 (99, 57, -16 in the world) is here 16, 9, 16.
        BlockPos o = context.getAbsolutePos(new BlockPos(16, 9, 16));
        long[] start = {0};
        String[] verdict = {null};
        int[] steps = {0};
        String[] last = {""};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Shored"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.CRAFTING_TABLE));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 59));
                    inventory.setStack(2, new ItemStack(Items.DIRT, 64));
                    inventory.setStack(3, new ItemStack(Items.RAW_IRON));
                    inventory.setStack(5, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(10, new ItemStack(Items.COOKED_CHICKEN, 4));
                    inventory.setStack(11, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(12, new ItemStack(Items.OAK_PLANKS));
                    inventory.setStack(20, new ItemStack(Items.GRAVEL, 62));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "At the lake's edge: at "
                        + f.player().getBlockPos().subtract(o).toShortString()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    start[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    long t = context.getTick() - start[0];
                    context.assertTrue(player != null && player.isAlive(), "Not alive any more; " + seen);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    BlockPos at = player.getBlockPos();
                    if (!progress.equals(last[0])) {
                        steps[0]++;
                        if (seen.length() < 2000) seen.append(t).append(": ").append(at.subtract(o).toShortString()).append(' ').append(progress).append("; ");
                    }
                    last[0] = progress;
                    boolean out = player.isOnGround() && !player.isTouchingWater() && context.getWorld().isSkyVisible(at.up()) && at.getY() > o.getY() + 3;
                    if (verdict[0] == null && (out || t > OUT_BY)) {
                        verdict[0] = out && t <= OUT_BY ? "" : "Under the ground still, " + t + " ticks on, at " + at.subtract(o).toShortString() + ", " + steps[0] + " steps; " + seen;
                        KindredMod.LOGGER.info("Lake edge 202: {} {} ticks on at {}, {} steps; {}", out ? "out" : "still under", t, at.subtract(o).toShortString(), steps[0], seen);
                        f.runtime.stop();
                    }
                    context.assertTrue(verdict[0] != null, "Under the ground still, " + t + " ticks on, at " + at.subtract(o).toShortString() + ", " + steps[0] + " steps; " + seen);
                })
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), verdict[0]))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
