package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Locale;

/**
 * In plain terms: a player killed by a zombie goes back for its armour by what it sees: with nothing to fight with it keeps away from a zombie it sees by it, arms itself and comes back.
 *
 * STAGED (F-25c4ir), on {@link NativeArmFirstGameTests}' field of grass, by day, its own lit portal known, the Dragon goal. It is struck dead by a zombie in an iron chestplate, some
 * {@value #APART} blocks each way from where it wakes, with nothing held. Three oaks stand the other way, so that a weapon is to be had there. The zombie wears a cap, so the day doesn't burn it.
 * <ul>
 *   <li><b>STANDS</b>: the zombie that killed it stands four blocks from the kit and is let loose as the player wakes. Good: its chestplate is on it or in its pack within {@value #BACK_IN} ticks of waking, with no second death.</li>
 *   <li><b>TURNS</b>: the zombie, its AI off, stands by turns in the open, {@value #SEES} ticks, and behind a wall, {@value #HIDDEN}, and is gone once the player is within {@value #GONE} of the kit. Good: the same. For
 *   what the change costs or saves in time.</li>
 * </ul>
 */
public final class NativeKitMobGameTests implements FabricGameTest {
    static final int APART = 44, SEES = 80, HIDDEN = 40, GONE = 24, BACK_IN = 5000;
    /** For a count: which start, 0 to 39 the trials and 40 to 79 the count, ten places for the kit by the zombie's four sides of it, and "off" for main's rule in the same build. */
    private static final int START = System.getenv("KINDRED_TEST_KIT_START") == null ? 0 : Integer.parseInt(System.getenv("KINDRED_TEST_KIT_START").trim());
    private static final boolean OFF = "off".equals(System.getenv("KINDRED_TEST_KIT_EYES"));

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitMobStands", tickLimit = BACK_IN + 1000)
    public void withTheZombieByItsKitItHasItBackAndLives(TestContext context) { run(context, "Kitmob", true); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitMobTurns", tickLimit = BACK_IN + 1000)
    public void withTheZombieInSightOfItByTurnsItHasItBack(TestContext context) { run(context, "Kitturns", false); }

    private static void run(TestContext context, String name, boolean stands) {
        PortalRunCampaign.kitByEyes = !OFF;
        FixtureGround.whenDone(context, () -> PortalRunCampaign.kitByEyes = true);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, BACK_IN + 900);
        BlockPos o = context.getAbsolutePos(new BlockPos(60, 15, 60)), wake = o.add(16, 0, 16), kit = wake.add(-APART + START % 10, 0, -APART + (START * 3 + START / 40 * 5) % 10);
        Direction side = new Direction[] {Direction.EAST, Direction.NORTH, Direction.WEST, Direction.SOUTH}[START / 10 % 4];
        int field = NativeArmFirstGameTests.FIELD;
        ZombieEntity[] foe = {null};
        ServerPlayerEntity[] dead = {null};
        int[] ticks = {0}, waited = {0}, turns = {0}, nearest = {999}, gone = {-1};
        String[] last = {""}, verdict = {null};
        StringBuilder trail = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-field, -9, -field), o.add(field, 8, field));
                    FixtureGround.simulated(context, o.add(-field, 0, -field), o.add(field, 0, field));
                    NativeArmFirstGameTests.field(world, o);
                    for (int i = -1; i <= 1; i++) NativeArmFirstGameTests.oak(world, o.add(38 + 4 * Math.abs(i), 0, 20 + 7 * i));
                    if (!stands) for (int z = -2; z <= 2; z++) for (int y = 0; y <= 2; y++) world.setBlockState(kit.add(6, y, z), Blocks.STONE.getDefaultState());
                    foe[0] = NativeArmFirstGameTests.still(world, stands ? kit.offset(side, 4) : kit.add(8, 0, 0));
                    FixtureGround.whenDone(context, () -> { if (foe[0].isAlive()) foe[0].discard(); });
                    BlockPos frame = o.add(28, -1, -32);
                    NativeArmFirstGameTests.litFrame(world, frame);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    NativeArmFirstGameTests.place(f.player(), wake);
                    f.player().setSpawnPoint(world.getRegistryKey(), wake, 0, true, false);
                })
                .createAndAdd(() -> context.assertTrue(++waited[0] > 80 && f.player().isOnGround(), "Past its first ticks, in place"))
                .createAndAdd(() -> f.runtime.setDragonFightForTest(true))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.DRAGON) == 1, "Goal accepted"))
                .createAndAdd(() -> context.assertTrue(++waited[0] > 110, "A look about before the death"))
                .createAndAdd(() -> {
                    dead[0] = f.player();
                    NativeArmFirstGameTests.place(dead[0], kit);
                    dead[0].equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    dead[0].getInventory().setStack(0, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(dead[0].getArmor() > 0, "In armour"))
                .createAndAdd(() -> {
                    dead[0].damage(context.getWorld().getDamageSources().mobAttack(foe[0]), 200); // Not more: a blow wears the chestplate too, and 10,000 broke it.
                    context.assertFalse(dead[0].isAlive(), "Killed");
                })
                .createAndAdd(() -> {
                    var fresh = f.player();
                    context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive() && !has(fresh), "Respawned with nothing");
                    dead[0] = fresh;
                    if (stands) foe[0].setAiDisabled(false);
                })
                .createAndAdd(() -> {
                    int now = ++ticks[0];
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    boolean alive = player == dead[0] && player.isAlive();
                    if (alive) nearest[0] = Math.min(nearest[0], (int) Math.sqrt(player.getBlockPos().getSquaredDistance(kit)));
                    if (!stands && gone[0] < 0 && nearest[0] <= GONE) {
                        gone[0] = now;
                        foe[0].discard();
                    }
                    int turn = now % (SEES + HIDDEN);
                    if (!stands && gone[0] < 0 && (turn == 1 || turn == SEES + 1)) {
                        BlockPos at = kit.add(turn == 1 ? 4 : 8, 0, 0);
                        foe[0].refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                    }
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    String kind = progress.contains("Recover") ? "walk" : progress.contains("a weapon first") ? "weapon" : progress;
                    if (!kind.equals(last[0])) {
                        if (last[0].equals("walk")) turns[0]++;
                        last[0] = kind;
                        if (trail.length() < 900) trail.append(" @").append(now).append(' ').append(kind).append(';');
                    }
                    boolean back = alive && has(player);
                    if (alive && !back && now < BACK_IN) throw new GameTestException("Watching: " + now);
                    if (verdict[0] == null) {
                        verdict[0] = !alive ? "died" : back ? "" : "its chestplate not back";
                        String told = String.format(Locale.ROOT, "%d ticks after waking, left off its walk %d time(s), nearest %d from it, health %.1f, the zombie %s; steps:%s", now, turns[0], nearest[0], alive ? player.getHealth() : 0, gone[0] >= 0 ? "gone at " + gone[0] : foe[0].isAlive() ? "alive" : "dead", trail);
                        KindredMod.LOGGER.info("KIT MOB {} (start {}, rule {}) {}: {}", stands ? "STANDS" : "TURNS", START, OFF ? "off" : "on", verdict[0].isEmpty() ? "held" : "FAILED: " + verdict[0], told);
                        if (!verdict[0].isEmpty()) verdict[0] = GameTestMessages.cap(verdict[0] + ": " + told);
                    }
                    if (!verdict[0].isEmpty()) FixtureGround.failNow(context, verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static boolean has(ServerPlayerEntity player) {
        return player.getInventory().count(Items.IRON_CHESTPLATE) > 0 || player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.IRON_CHESTPLATE);
    }
}
