package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms (F-25c6p3): in the Nether, a player with no armour, or under 12 health, that a piglin comes after turns
 * back the way it came at the fight's start, while that way is open, instead of fighting; at most three times a visit. With
 * no way back it fights as today; wearing gold nothing changes; armoured at 18 health against one piglin it fights as today.
 *
 * Technical: on e40c13's six piglin deaths the way back came only after "Badly hurt" (5 health), and five of the six died
 * on that very walk. STAGED, each in the Nether at this test's own spot, sealed in netherrack (F-25c6p1's site), with the
 * stronghold goal and the player's kit for the Nether.
 * <ul>
 * <li>COUNTED: a corridor 120 long, the fortress's bricks at its west end, the player 36 east of the middle with a stone
 * sword, no shield, no armour, 20 health. Three live adult piglins (two crossbows, a golden sword, vanilla's even split at
 * the nearest whole) wait in an alcove off the corridor's middle, behind a wall. Once a walk on toward the fortress is under
 * way and the player is 12 east of the alcove, the wall is taken out. Asserted (behaviour): a turn back is chosen, and no
 * "Fight piglin" before the first. Counted across runs, from its line, not per run: alive 1,200 ticks after the wall comes
 * out, and out of the piglins' reach then (every piglin alive more than 16 off or out of its sight). Main is to fail at
 * least 7 of 10; the change is to pass at least 19 of 20 (the lead's bar).</li>
 * <li>NO WAY BACK: a room 7 long; the player, the same kit, stands at its east end, no trail behind it; one live piglin
 * with a golden sword at its west end. "Fight piglin" is chosen, and no turn back before it.</li>
 * <li>GOLD: COUNTED's corridor and piglins, golden boots worn. No turn back, ever, in 600 ticks after the wall comes out.</li>
 * <li>ARMOURED: COUNTED's corridor, iron worn, 18 health, one live piglin with a golden sword. "Fight piglin" is chosen,
 * and no turn back before it.</li>
 * </ul>
 */
public final class NativePiglinTurnBackGameTests implements FabricGameTest {
    /** What a turn back's step says, as F-25c6p3 labels it. */
    static final String TURN_BACK = "Back off from piglin the way it came: turn back";
    /** How long after the wall comes out the counted case is judged, in ticks: 60 seconds. */
    private static final int JUDGED_AT = 1200;
    /** How far off a piglin it sees is still in reach: its follow range. */
    private static final double REACH = 16;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinTurnCounted", tickLimit = 6000)
    public void unarmouredAndHeldByArmedPiglinsItTurnsBackTheWayItCame(TestContext context) {
        corridor(context, "Turner", Kit.BARE, 3, true);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinTurnGold", tickLimit = 6000)
    public void wearingGoldNothingChanges(TestContext context) {
        corridor(context, "Goldturn", Kit.GOLD, 3, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinTurnArmoured", tickLimit = 6000)
    public void armouredAtEighteenAgainstOnePiglinItFightsAsToday(TestContext context) {
        corridor(context, "Ironturn", Kit.IRON, 1, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinTurnNoWay", tickLimit = 3000)
    public void withNoWayBackItFightsAsToday(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2600);
        BlockPos[] c = {null};
        PiglinEntity[] piglin = {null};
        int[] ticks = {0}, fightAt = {-1}, turnAt = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Noway"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    ServerWorld nether = context.getWorld().getServer().getWorld(World.NETHER);
                    c[0] = NativePiglinLedgeGameTests.site(context, nether, 3, 2, 4);
                    kit(f, nether, c[0].add(3, 1, 0), Kit.BARE);
                    piglin[0] = NativePiglinLedgeGameTests.piglin(nether, c[0].add(-3, 1, 0), true);
                    piglin[0].equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    ticks[0]++;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (turnAt[0] < 0 && progress.contains(TURN_BACK)) turnAt[0] = ticks[0];
                    if (fightAt[0] < 0 && progress.contains("Fight piglin")) fightAt[0] = ticks[0];
                    context.assertTrue(fightAt[0] >= 0 || turnAt[0] >= 0 || ticks[0] >= 2000 || !f.player().isAlive(), "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    String done = "fight chosen @" + fightAt[0] + ", turn back @" + turnAt[0] + ", health " + f.player().getHealth();
                    KindredMod.LOGGER.info("Noway F-25c6p3 NO WAY BACK: {}", done);
                    context.assertTrue(fightAt[0] >= 0 && (turnAt[0] < 0 || turnAt[0] > fightAt[0]),
                            "With no way back it fights as today, no turn back first: " + done);
                })
                .createAndAdd(() -> {
                    if (piglin[0] != null) piglin[0].discard();
                    NativePiglinLedgeGameTests.forced(context.getWorld().getServer().getWorld(World.NETHER), c[0], 3, false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    enum Kit { BARE, GOLD, IRON }

    /**
     * The corridor (F-25c6p1's RUNNING, 120 long so the way back stays open): {@code count} live piglins in the alcove
     * (crossbow, crossbow, golden sword; one: the golden sword), the wall out once a walk on is under way 12 east of it.
     */
    private static void corridor(TestContext context, String name, Kit kit, int count, boolean counted) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 5600);
        BlockPos[] c = {null};
        PiglinEntity[] piglins = new PiglinEntity[count];
        int[] ticks = {0}, openedAt = {-1}, firstHit = {-1}, diedAt = {-1}, turnAt = {-1}, fightAt = {-1}, turned = {0}, fought = {0};
        float[] least = {20};
        String[] last = {""};
        boolean[] said = {false};
        // As F-25c6p5's lines tell it: how it stood at the fight's start (its first turn back or fight) and at the first blow.
        String[] atStart = {"-"}, atBlow = {"-"};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    ServerWorld nether = context.getWorld().getServer().getWorld(World.NETHER);
                    c[0] = NativePiglinLedgeGameTests.site(context, nether, 60, 3, 5);
                    for (int x = -4; x <= 4; x++) for (int z = 4; z <= 6; z++) for (int y = 1; y <= 3; y++)
                        nether.setBlockState(c[0].add(x, y, z), (z == 4 ? Blocks.NETHERRACK : Blocks.AIR).getDefaultState());
                    kit(f, nether, c[0].add(36, 1, 0), kit);
                    BlockPos[] at = count == 1 ? new BlockPos[] {c[0].add(0, 1, 5)} : new BlockPos[] {c[0].add(0, 1, 5), c[0].add(-2, 1, 6), c[0].add(2, 1, 6)};
                    for (int i = 0; i < count; i++) {
                        piglins[i] = NativePiglinLedgeGameTests.piglin(nether, at[i], true);
                        boolean sword = count == 1 || i == 2;
                        piglins[i].equipStack(EquipmentSlot.MAINHAND, new ItemStack(sword ? Items.GOLDEN_SWORD : Items.CROSSBOW));
                    }
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    ticks[0]++;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    boolean busy = "RUNNING".equals(f.runtime.nativeTaskForTest(f.id)[1]);
                    if (openedAt[0] < 0 && busy && NativePiglinLedgeGameTests.onward(progress) && player.getX() <= c[0].getX() + 12.5) {
                        openedAt[0] = ticks[0];
                        for (int x = -4; x <= 4; x++) for (int y = 1; y <= 3; y++) nether.setBlockState(c[0].add(x, y, 4), Blocks.AIR.getDefaultState());
                    }
                    if (openedAt[0] >= 0) {
                        if (firstHit[0] < 0 && player.hurtTime > 0 && player.hurtTime == player.maxHurtTime - 1) {
                            firstHit[0] = ticks[0];
                            atBlow[0] = stood(player, piglins, progress);
                        }
                        if ("-".equals(atStart[0]) && (progress.contains(TURN_BACK) || progress.contains("Fight piglin"))) atStart[0] = stood(player, piglins, progress);
                        if (diedAt[0] < 0 && (!player.isAlive() || player.getHealth() <= 0)) diedAt[0] = ticks[0];
                        if (player.isAlive()) least[0] = Math.min(least[0], player.getHealth());
                        if (progress.contains(TURN_BACK)) { turned[0]++; if (turnAt[0] < 0) turnAt[0] = ticks[0]; }
                        if (progress.contains("Fight piglin")) { fought[0]++; if (fightAt[0] < 0) fightAt[0] = ticks[0]; }
                        if (!progress.equals(last[0]) && steps.length() < 900) {
                            last[0] = progress;
                            steps.append(" @").append(ticks[0] - openedAt[0]).append(' ').append(progress).append(';');
                        }
                    }
                    int watch = counted ? JUDGED_AT : 600;
                    boolean over = diedAt[0] >= 0 || openedAt[0] >= 0 && ticks[0] - openedAt[0] >= watch
                            || !counted && kit == Kit.IRON && fightAt[0] >= 0 || ticks[0] >= 5000;
                    context.assertTrue(over, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    boolean alive = diedAt[0] < 0 && player.isAlive();
                    boolean outOfReach = alive && java.util.Arrays.stream(piglins).allMatch(p -> p == null || !p.isAlive()
                            || p.squaredDistanceTo(player) > REACH * REACH || !p.canSee(player));
                    String done = "wall out @" + openedAt[0] + ", first hit @" + firstHit[0] + ", died @" + diedAt[0] + ", least health " + least[0]
                            + "; at the fight's start: " + atStart[0] + "; at the first blow: " + atBlow[0]
                            + "; first turn back @" + turnAt[0] + ", first fight @" + fightAt[0] + ", ticks turning back " + turned[0] + ", fighting " + fought[0]
                            + "; its steps:" + steps;
                    // Said once: a step that fails is tried again each tick until the test's end.
                    if (!said[0]) {
                        if (counted) KindredMod.LOGGER.info("{} F-25c6p3 COUNTED: {} at {} ticks ({}); {}", name, alive && outOfReach ? "PASS" : "FAIL",
                                JUDGED_AT, !alive ? "dead" : outOfReach ? "alive, out of reach" : "alive, in reach", done);
                        else KindredMod.LOGGER.info("{} F-25c6p3 {}: {}", name, kit, done);
                    }
                    said[0] = true;
                    context.assertTrue(openedAt[0] >= 0, "The wall came out: " + done);
                    if (counted) {
                        context.assertTrue(turnAt[0] >= 0 && (fightAt[0] < 0 || fightAt[0] > turnAt[0]),
                                "Unarmoured and held by piglins, it turns back the way it came, no fight first: " + done);
                    } else if (kit == Kit.GOLD) {
                        context.assertTrue(turnAt[0] < 0, "Wearing gold, no turn back: " + done);
                    } else {
                        context.assertTrue(fightAt[0] >= 0 && (turnAt[0] < 0 || turnAt[0] > fightAt[0]),
                                "Armoured at 18 against one piglin, it fights as today: " + done);
                    }
                })
                .createAndAdd(() -> {
                    for (var p : piglins) if (p != null) p.discard();
                    NativePiglinLedgeGameTests.forced(context.getWorld().getServer().getWorld(World.NETHER), c[0], 60, false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * How it stands, as F-25c6p5's lines say it: health, armour, the piglins it sees within 8 and 16 (its own eyes), and the
     * step it is on (a turn back, a fight, or other).
     */
    private static String stood(net.minecraft.server.network.ServerPlayerEntity player, PiglinEntity[] piglins, String progress) {
        int near = 0, mid = 0;
        for (var p : piglins) {
            if (p == null || !p.isAlive() || !player.canSee(p)) continue;
            double d = Math.sqrt(p.squaredDistanceTo(player));
            if (d <= 8) near++;
            if (d <= 16) mid++;
        }
        String step = progress.contains(TURN_BACK) ? "turn back" : progress.contains("Fight piglin") ? "fight" : "other";
        return String.format(java.util.Locale.ROOT, "health %.1f, armour %d, seen within 8 %d, within 16 %d, %s", player.getHealth(), player.getArmor(), near, mid, step);
    }

    /**
     * Its kit for the Nether and a stone sword. BARE: no armour, no shield, 20 health. GOLD: BARE with golden boots. IRON:
     * iron worn, a shield, 18 health. Set down at {@code at}, facing west.
     */
    private static void kit(NativePaidSkillsGameTests.Fixture f, ServerWorld nether, BlockPos at, Kit kit) {
        var player = f.player();
        var inventory = player.getInventory();
        inventory.clear();
        NativeStrongholdGameTests.stockedForTheNether(player);
        for (var slot : java.util.List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND))
            player.equipStack(slot, ItemStack.EMPTY);
        inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
        if (kit == Kit.GOLD) player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
        if (kit == Kit.IRON) {
            player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        }
        player.setHealth(kit == Kit.IRON ? 18 : 20);
        player.getHungerManager().setFoodLevel(20);
        player.teleport(nether, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), 90, 0);
        f.runtime.syncNativeDimensionAfterTransit(f.id);
    }
}
