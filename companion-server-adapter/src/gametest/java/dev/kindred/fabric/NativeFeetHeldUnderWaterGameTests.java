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

/**
 * F-25c4fv: its feet in gravel and its head under flowing water, air a few blocks off, it swims out. STAGED: both grounds cut from
 * main-t72c's kept moments of the drownings, a shell of bedrock round them, the player where it drowned with the kit named here.
 *
 * <p>Criteria, fixed before the code and before any counted run. A case passes with the player alive and its breath back to 250 within 600
 * ticks of its goal. "Without" is the head this stands on: F-25c6k31's with the three water changes joined.
 * <ul>
 * <li>Sol, seed 404: 40 ticks of breath and 17 health, as kept. Without fails at least 7 of 10; with it 40 of 40.</li>
 * <li>Echo, seed 8675309, its breath whole, as it was when the gravel came down. Without fails at least 7 of 10; with it 40 of 40. (Meant for a
 * guard; three uncounted runs without the change all drowned.)</li>
 * <li>Echo with 11 ticks of breath, as kept: told, no bar, and so not in the suite ({@link #lastBreath}).</li>
 * </ul>
 * On dry ground the dig of its feet goes on as before: {@code NativeFeetInGravelGameTests}, 20 of 20.
 */
public final class NativeFeetHeldUnderWaterGameTests implements FabricGameTest {
    private static final int LIMIT = 600, BREATH = 250;

    @GameTest(templateName = "kindred_gametest:buried-404", batchId = "feetHeldSol", tickLimit = 1600)
    public void itsFeetInGravelUnderAFallItSwimsOut(TestContext context) {
        run(context, "Sol", new Vec3d(23.7, 5, 13.31), 40, 17);
    }

    @GameTest(templateName = "kindred_gametest:buried-8675309", batchId = "feetHeldEcho", tickLimit = 1600)
    public void itsFeetInGravelWithItsBreathWholeItGetsOut(TestContext context) {
        run(context, "Echo", new Vec3d(20.21, 7, 10.36), 300, 18.2f);
    }

    /** Echo with the breath of its last ten seconds: run by hand with KINDRED_LAST_BREATH set, the case above played so. */
    private static int lastBreath(int air) {
        return System.getenv("KINDRED_LAST_BREATH") == null ? air : 11;
    }

    private static void run(TestContext context, String name, Vec3d at, int breath, float health) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1500);
        Vec3d o = context.getAbsolute(at);
        BlockPos cell = BlockPos.ofFloored(o);
        int air = name.equals("Echo") ? lastBreath(breath) : breath;
        int[] n = {0, 300};
        String[] wrong = {null};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name + "Held"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && context.getTick() > 100, "Standing, the ground settled"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(name.equals("Sol") ? Items.WOODEN_PICKAXE : Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 16));
                    inventory.setStack(3, new ItemStack(Items.BREAD, 8));
                    player.refreshPositionAndAngles(o.x, o.y, o.z, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.setHealth(health);
                    player.setAir(air);
                    player.getHungerManager().setFoodLevel(17);
                    player.getHungerManager().setSaturationLevel(0);
                    var world = context.getWorld();
                    context.assertTrue(world.getBlockState(cell).isFullCube(world, cell) && !world.getFluidState(cell.up()).isEmpty(),
                            "Its feet in gravel, its head in water: " + world.getBlockState(cell) + ", " + world.getBlockState(cell.up()));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    // Kept: a step that fails is tried again the next tick, and a player that respawned would pass then.
                    if (wrong[0] == null && (player == null || player.isDead())) wrong[0] = "It drowned after " + n[0] + " ticks: " + seen;
                    context.assertTrue(wrong[0] == null, wrong[0]);
                    n[1] = Math.min(n[1], player.getAir());
                    var bots = f.runtime.panelBots(Actor.console());
                    if (n[0]++ % 40 == 0) seen.append(n[0]).append(": ").append(bots.isEmpty() ? "" : bots.getFirst().goalProgress()).append(" @ ")
                            .append(player.getBlockPos().subtract(cell).toShortString()).append(" air ").append(player.getAir()).append("; ");
                    if (n[0] > LIMIT) wrong[0] = "Its breath not back in " + LIMIT + " ticks: " + seen;
                    context.assertTrue(n[0] > 5 && !player.isSubmergedInWater() && player.getAir() >= BREATH, "Under water");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("F-25c4fv {}: its breath back after {} ticks at {}, least air {}, health {}", name, n[0],
                            f.player().getBlockPos().subtract(cell).toShortString(), n[1], f.player().getHealth());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
