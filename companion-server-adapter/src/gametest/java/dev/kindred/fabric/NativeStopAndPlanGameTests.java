package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a player that something attacks fights back, though it is on its way somewhere else because it got stuck, or
 * its feet are in sand; it does not stand there being told to stop its work and given the same work again.
 *
 * Technical, STAGED, every case. The work under way is stopped for a mob on the player ("A hostile mob is attacking; fight back
 * first"), and two rules of the plan gave work again ahead of the fight. On 31102026 Sol, its feet in a block of sand and a husk
 * two blocks up beside it, was stopped 20,520 times in 53 minutes; on 8675309 a spider killed Kindred on its leg's move elsewhere,
 * no blow struck.
 *
 * <p>MOVE (F-25c6k30): on the End goal, its lit portal twenty off, on open stone by day; its leg's move elsewhere begun
 * ({@code moveForWeapon}, the leg's own move), then a husk {@value #HUSK_OFF} off, set on it. It has a stone sword, {@value #HEALTH}
 * health, nothing to eat. Passes when the husk is dead and the player alive, within {@value #WATCH} ticks. MOVE_GUARD: no husk; it
 * gets {@value #GONE} blocks along, on its move as it gets there, no step put before it.
 *
 * <p>SAND (F-25c6k31): one block of sand in its feet's cell, its eyes clear; HUSK_BY: a husk on a ledge two up beside it, its AI
 * off so that it stays, as Sol's did. Passes when the husk is dead and then the player out of the sand. HUSK_OFF_REACH: a husk
 * {@value #FAR} off down the tunnel, its AI off, in sight and out of its blow's reach. Passes when it is out of the sand. Both
 * alive and within {@value #WATCH} ticks. With no mob: {@link NativeFeetInGravelGameTests}.
 *
 * <p>No mob is set before the player has been in the world {@value #SETTLED} ticks: before sixty nothing hurts it.
 */
public final class NativeStopAndPlanGameTests implements FabricGameTest {
    static final int WATCH = 900, SETTLED = 80, HUSK_OFF = 5, FAR = 6, GONE = 8, OUT = 40;
    static final float HEALTH = 14;
    /** The stone's reach round the player: the move is some two dozen blocks along. */
    private static final int WIDE = 32;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stopAndPlanMove", tickLimit = 2400)
    public void attackedOnItsLegsMoveElsewhereItFightsAndLives(TestContext context) {
        move(context, "Mover", true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stopAndPlanMoveGuard", tickLimit = 2400)
    public void withNothingOnItItsLegsMoveElsewhereGoesOn(TestContext context) {
        move(context, "Goer", false);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stopAndPlanSand", tickLimit = 2400)
    public void itsFeetInSandItFightsTheHuskItsBlowReaches(TestContext context) {
        sand(context, "Sander", true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stopAndPlanSandFar", tickLimit = 2400)
    public void itsFeetInSandAndTheHuskOutOfReachItDigsOut(TestContext context) {
        sand(context, "Digger", false);
    }

    private static void move(TestContext context, String name, boolean attacked) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        HuskEntity[] husk = new HuskEntity[1];
        ServerPlayerEntity[] body = new ServerPlayerEntity[1];
        int[] ticks = {0};
        long[] begun = {-1};
        String[] offIt = {null};
        float[] lowest = {20};
        StringBuilder seen = new StringBuilder();
        start(context, f, name)
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-WIDE, -5, -WIDE), o.add(WIDE, 6, WIDE));
                    for (int x = -WIDE; x <= WIDE; x++) for (int z = -WIDE; z <= WIDE; z++) for (int y = -5; y <= 6; y++) {
                        world.setBlockState(o.add(x, y, z), (y < 0 ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    }
                    BlockPos frame = o.add(20, -1, -2);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    var player = body[0] = f.player();
                    bare(player);
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.getInventory().setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    player.getInventory().setStack(4, new ItemStack(Items.COBBLESTONE, 64));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o) && f.player().age > SETTLED, "In place, and settled"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> context.assertTrue(progress(f).contains("End"), "On its way to the End: " + progress(f)))
                // Its campaign has had a turn (F-22c263): a move begun before its first has its clock from tick 0, and was gone a tick later where the test
                // ran later than the watchdog's spell into the server's time. Both cases passed all the same.
                .createAndAdd(() -> context.assertTrue(f.runtime.campaignForTest(f.id).lastTickForTest() > 0, "Its campaign's first turn"))
                .createAndAdd(() -> {
                    var player = f.player();
                    if (attacked) {
                        player.setHealth(HEALTH);
                        player.getHungerManager().setFoodLevel(17);
                    }
                    f.runtime.campaignForTest(f.id).moveForWeapon(player, 1);
                    BlockPos to = f.runtime.campaignForTest(f.id).relocateTargetForTest();
                    context.assertTrue(to != null, "Its leg's move elsewhere begun");
                    if (!attacked) return;
                    Vec3d way = Vec3d.of(to.subtract(o)).multiply(1, 0, 1).normalize().multiply(HUSK_OFF);
                    husk[0] = husk(context, player, new Vec3d(o.getX() + 0.5 + way.x, o.getY(), o.getZ() + 0.5 + way.z), false);
                })
                .createAndAdd(() -> {
                    if (begun[0] < 0) begun[0] = context.getTick();
                    context.assertTrue(context.getTick() > begun[0], "A tick after its move began");
                    context.assertTrue(f.runtime.campaignForTest(f.id).relocateTargetForTest() != null, "Its leg's move elsewhere still on a tick later: " + progress(f));
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = body[0];
                    lowest[0] = Math.min(lowest[0], player.getHealth());
                    if (ticks[0]++ % 20 == 0) seen.append(ticks[0]).append(": ").append(progress(f)).append("; ");
                    context.assertTrue(player.isAlive() && !player.isRemoved() && f.player() == player, GameTestMessages.cap("It died: " + seen));
                    context.assertTrue(ticks[0] <= WATCH, GameTestMessages.cap("Not in " + WATCH + " ticks, health " + lowest[0] + ": " + seen));
                    if (attacked) {
                        if (husk[0].isAlive()) husk[0].setTarget(player); // STAGED: kept on it.
                        context.assertTrue(!husk[0].isAlive(), "The husk still alive");
                    } else {
                        context.assertTrue(Math.hypot(player.getX() - o.getX() - 0.5, player.getZ() - o.getZ() - 0.5) >= GONE, "Not yet " + GONE + " along");
                        // On its move as it gets there, judged once: off to look for animals it got as far, whatever went before the move (F-22c263).
                        if (offIt[0] == null) offIt[0] = progress(f).contains("try elsewhere, toward ") ? "" : "Got " + GONE + " off, but not on its move: " + progress(f);
                        context.assertTrue(offIt[0].isEmpty(), offIt[0]);
                    }
                })
                .createAndAdd(() -> done(f, name, ticks[0], lowest[0], seen))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void sand(TestContext context, String name, boolean near) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        HuskEntity[] husk = new HuskEntity[1];
        ServerPlayerEntity[] body = new ServerPlayerEntity[1];
        int[] ticks = {0}, out = {0};
        float[] lowest = {20};
        StringBuilder seen = new StringBuilder();
        start(context, f, name)
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-10, -3, -10), o.add(10, 14, 10));
                    FixtureGround.simulated(context, o.add(-10, -3, -10), o.add(10, -3, 10));
                    for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) for (int y = -3; y <= 14; y++) {
                        world.setBlockState(o.add(x, y, z), (y <= 12 ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    }
                    // The tunnel, east and west, two high; the ledge two up beside its middle, and the opening onto it.
                    for (int x = -8; x <= 8; x++) for (int y = 0; y <= 1; y++) world.setBlockState(o.add(x, y, 0), Blocks.AIR.getDefaultState());
                    if (near) for (int z = 0; z <= 1; z++) for (int y = 2; y <= 3; y++) world.setBlockState(o.add(0, y, z), Blocks.AIR.getDefaultState());
                    var player = body[0] = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    bare(player);
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.getInventory().setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    player.getInventory().setStack(2, new ItemStack(Items.BREAD, 8));
                    player.getInventory().setStack(3, new ItemStack(Items.COBBLESTONE, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o) && f.player().age > SETTLED, "In place, and settled"))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setBlockState(o, Blocks.SAND.getDefaultState());
                    context.assertTrue(!player.isInsideWall() && player.getBlockPos().equals(o), "Its feet in the sand, its eyes clear");
                    husk[0] = husk(context, player, near ? new Vec3d(o.getX() + 0.5, o.getY() + 2, o.getZ() + 1.4)
                            : new Vec3d(o.getX() + 0.5 + FAR, o.getY(), o.getZ() + 0.5), true);
                    context.assertTrue(player.canSee(husk[0]) && NativeFightAction.reaches(player, husk[0]) == near, "The husk in sight, " + (near ? "" : "not ") + "in its blow's reach");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = body[0];
                    lowest[0] = Math.min(lowest[0], player.getHealth());
                    if (ticks[0]++ % 20 == 0) seen.append(ticks[0]).append(": ").append(progress(f)).append("; ");
                    context.assertTrue(player.isAlive() && !player.isRemoved() && f.player() == player, GameTestMessages.cap("It died: " + seen));
                    context.assertTrue(ticks[0] <= WATCH, GameTestMessages.cap("Not in " + WATCH + " ticks, the husk "
                            + (husk[0].isAlive() ? "alive" : "dead") + ": " + seen));
                    if (husk[0].isAlive()) husk[0].setTarget(player); // STAGED: kept on it.
                    context.assertTrue(!near || !husk[0].isAlive(), "The husk still alive");
                    BlockPos feet = BlockPos.ofFloored(player.getX(), player.getY() + 0.2, player.getZ());
                    out[0] = player.getWorld().getBlockState(feet).isFullCube(player.getWorld(), feet) ? 0 : out[0] + 1;
                    context.assertTrue(out[0] >= OUT, "Not out of the sand for long enough yet");
                })
                .createAndAdd(() -> done(f, name, ticks[0], lowest[0], seen))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static net.minecraft.test.TimedTaskRunner start(TestContext context, NativePaidSkillsGameTests.Fixture f, String name) {
        return context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"));
    }

    private static void bare(ServerPlayerEntity player) {
        player.getInventory().clear();
        for (var slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
        }
    }

    /** STAGED: a grown husk with nothing on it, at {@code at}, set on the player; {@code held}, its AI off. */
    private static HuskEntity husk(TestContext context, ServerPlayerEntity player, Vec3d at, boolean held) {
        var world = context.getWorld();
        var husk = EntityType.HUSK.create(world);
        context.assertTrue(husk != null, "A husk");
        husk.setBaby(false);
        husk.setPersistent();
        husk.refreshPositionAndAngles(at.x, at.y, at.z, 0, 0);
        husk.setAiDisabled(held);
        context.assertTrue(world.spawnEntity(husk), "The husk there");
        husk.setTarget(player);
        return husk;
    }

    private static void done(NativePaidSkillsGameTests.Fixture f, String name, int ticks, float lowest, StringBuilder seen) {
        KindredMod.LOGGER.info("Stop and plan fixture: {} done after {} ticks, health down to {}; {}", name, ticks, lowest, seen);
        f.runtime.stop();
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        var bots = f.runtime.panelBots(Actor.console());
        return bots.isEmpty() ? "" : bots.getFirst().goalProgress();
    }
}
