package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

import java.util.Locale;

/**
 * In plain terms: a player at the end of a narrow way over lava, with nowhere to step and a mob on it, hits back. It does
 * not jump there, as a blow in the air would carry it into the lava; it strikes from where it stands, and lives.
 *
 * Technical: E-07e5. E-07e2 takes the jump for a critical away while a blow could carry the player over an edge behind it,
 * but the swing still waited for that jump's fall, so with an edge behind, a player that would jump never swung.
 *
 * STAGED, both cases alike: a pool of lava, walled round, with a way one block wide over it from its east side to its
 * middle. The player at the way's end, facing east along it: lava behind it and on both sides, so no step off the edge is
 * safe. NORMAL difficulty, 20 health, food 20, an iron sword and a full set of iron armour. The fight is asked for directly.
 * <ul>
 * <li>Zombie: no shield; a zombie 2.3 east, after the player (a leather cap on it, so the day does not burn it).</li>
 * <li>Cube: a shield in the off hand, which a fight with a cube does not use (it is no {@code HostileEntity}); a medium
 * magma cube 2.3 east, after the player.</li>
 * </ul>
 * Asserted, within {@link #LIMIT} ticks of the fight's start (the criteria, committed before any run):
 * <ul>
 * <li>the mob is killed;</li>
 * <li>the player is alive and was never in lava;</li>
 * <li>it swings as its weapon recovers: never more than {@link #LATE} ticks in a row standing with its swing ready and the
 * mob within {@link #REACH}, without a swing.</li>
 * </ul>
 * The zombie's case is E-07e5's bar (main fails at least 7 of 10, the change passes at least 19 of 20). The cube's is a guard
 * (the change at least 19 of 20; main's count reported). Reported: the swings, the blows taken, the ticks from ready to swing.
 */
public final class NativeEdgeStrikeGameTests implements FabricGameTest {
    private static final int MID = 30, LIMIT = 400, LATE = 10;
    /** The fight's own strike range ({@code NativeFightAction.STRIKE_RANGE}). */
    private static final double REACH = 2.8;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "edgeStrikeZombie", tickLimit = LIMIT + 500)
    public void withLavaBehindAndNoStepOffItStrikesTheZombieFromWhereItStands(TestContext context) {
        run(context, "Edgezombie", false);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "edgeStrikeCube", tickLimit = LIMIT + 500)
    public void withLavaBehindAndAShieldInHandItStrikesTheMagmaCube(TestContext context) {
        run(context, "Edgecube", true);
    }

    private static void run(TestContext context, String name, boolean cube) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.NORMAL, true);
        MobEntity[] mob = {null};
        int[] tick = {0}, waited = {0}, worst = {0}, swings = {0}, blows = {0}, lastHurt = {0}, sum = {0};
        float[] charge = {1};
        boolean[] burned = {false}, died = {false}, logged = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 8, 0, MID - 8)), context.getAbsolutePos(new BlockPos(MID + 8, 7, MID + 8)));
                    for (int x = MID - 8; x <= MID + 8; x++) for (int z = MID - 8; z <= MID + 8; z++) {
                        boolean rim = Math.abs(x - MID) >= 7 || Math.abs(z - MID) >= 7;
                        boolean way = z == MID && x >= MID;
                        context.setBlockState(x, 0, z, Blocks.STONE);
                        context.setBlockState(x, 1, z, rim || way ? Blocks.STONE : Blocks.LAVA);
                        for (int y = 2; y <= 7; y++) context.setBlockState(x, y, z, Blocks.AIR);
                    }
                    var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround()
                        && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(MID, 2, MID))), "Standing at the way's end"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    if (cube) player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    context.getWorld().setTimeOfDay(6000);
                    Vec3d at = context.getRelative(player.getPos().add(2.3, 0, 0));
                    if (cube) {
                        MagmaCubeEntity c = context.spawnEntity(EntityType.MAGMA_CUBE, at);
                        c.setSize(2, true);
                        mob[0] = c;
                    } else {
                        mob[0] = context.spawnEntity(EntityType.ZOMBIE, at);
                        mob[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    }
                    mob[0].setPersistent();
                    mob[0].setTarget(player);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.nativeFight(f.source, f.id, mob[0].getUuid(), 0) == 1, "Fight requested");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    tick[0]++;
                    burned[0] |= player.isInLava();
                    died[0] |= !player.isAlive();
                    if (player.hurtTime > lastHurt[0]) blows[0]++;
                    lastHurt[0] = player.hurtTime;
                    float now = player.getAttackCooldownProgress(0.5f);
                    if (charge[0] >= 1 && now < 0.5f) {
                        swings[0]++;
                        sum[0] += waited[0];
                        waited[0] = 0;
                    }
                    charge[0] = now;
                    boolean over = !mob[0].isAlive() || died[0] || burned[0];
                    if (!over && now >= 1 && player.isOnGround() && player.distanceTo(mob[0]) <= REACH) worst[0] = Math.max(worst[0], ++waited[0]);
                    else waited[0] = 0;
                    context.assertTrue(over || tick[0] >= LIMIT, "The fight goes on: " + tick[0]);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    String report = String.format(Locale.ROOT, "%s dead %s, player alive %s at %.1f health, in lava %s, %d ticks, %d swings, %d blows taken, ready to swing %.1f ticks on average, %d at the longest",
                            mob[0].getType().getUntranslatedName(), !mob[0].isAlive(), !died[0], player.getHealth(), burned[0], tick[0], swings[0], blows[0],
                            swings[0] == 0 ? -1.0 : (double) sum[0] / swings[0], worst[0]);
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("Edge strike ({}): {}", name, report);
                    }
                    context.assertTrue(!died[0] && !burned[0], "Alive and never in the lava: " + report);
                    context.assertTrue(!mob[0].isAlive(), "The mob killed: " + report);
                    context.assertTrue(worst[0] <= LATE, "Swings as its weapon recovers: " + report);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
