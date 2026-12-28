package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;

/**
 * In plain terms: a player across a gap from the blaze it fights walks round to it, where it sees a short safe way; with none it does as before.
 *
 * Technical: F-25c6i34. A fight steers straight at its foe. At a ledge it stepped up and back for its 300 ticks; in 12 of the 16 such fights whose ground was kept, a walk of 4 to
 * 19 steps led to ground within a blow of the blaze.
 *
 * STAGED, on ground of its own in the Overworld by day, the fight asked for directly and again whenever it ends: iron armour, a stone sword, 20 health, food 20. The player stands
 * on a floor {@value #UP} high; {@value #EDGE} east of it a gap {@value #WIDE} wide and as deep begins, and past it the floor goes on. The blaze is {@value #PAST} past the gap, 1 over the
 * floor. A bridge two wide crosses the gap {@value #ASIDE} to the north.
 * A flame a shot lights on the floor is taken away each tick: with a fight asked for directly there is no goal to step the player out of it, and it stood in one until it was dead.
 * <ul>
 *   <li><b>HELD</b>, <b>SHIELD</b>: the blaze held in its place each tick, its AI on; SHIELD with a shield in the off hand.</li>
 *   <li><b>FREE</b>: the blaze not held.</li>
 *   <li><b>NO WAY</b>, a guard: no bridge.</li>
 *   <li><b>LAVA</b>, a guard: the gap full of lava to its rim, the bridge one wide.</li>
 *   <li><b>UNSEEN</b>, a guard: a wall between the player and the bridge, which it has not seen.</li>
 *   <li><b>ZOMBIE</b>, a guard: level ground, no gap, a zombie let go where the blaze was.</li>
 * </ul>
 */
public final class NativeLedgeWalkGameTests implements FabricGameTest {
    static final int MID = 30, UP = 8, EDGE = 2, WIDE = 4, PAST = 2, ASIDE = 3, LIMIT = 400;

    enum Case { HELD, SHIELD, FREE, NO_WAY, LAVA, UNSEEN, ZOMBIE }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "ledgeHeld", tickLimit = LIMIT + 500)
    public void acrossAGapItWalksRoundToTheBlaze(TestContext context) { run(context, "Ledgeheld", Case.HELD); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "ledgeShield", tickLimit = LIMIT + 500)
    public void acrossAGapItWalksRoundToTheBlazeBehindItsShield(TestContext context) { run(context, "Ledgeshield", Case.SHIELD); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "ledgeFree", tickLimit = LIMIT + 500)
    public void acrossAGapItWalksRoundToABlazeThatDrifts(TestContext context) { run(context, "Ledgefree", Case.FREE); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "ledgeNoWay", tickLimit = LIMIT + 500)
    public void withNoWayRoundItKeepsToItsSide(TestContext context) { run(context, "Ledgenone", Case.NO_WAY); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "ledgeLava", tickLimit = LIMIT + 500)
    public void aWayRoundBesideLavaIsNotTaken(TestContext context) { run(context, "Ledgelava", Case.LAVA); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "ledgeUnseen", tickLimit = LIMIT + 500)
    public void aWayRoundItHasNotSeenIsNotTaken(TestContext context) { run(context, "Ledgeunseen", Case.UNSEEN); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "ledgeZombie", tickLimit = LIMIT + 500)
    public void aZombieOnLevelGroundIsFoughtAsBefore(TestContext context) { run(context, "Ledgezombie", Case.ZOMBIE); }

    private static Block block(Case kind, int x, int y, int z) {
        if (y > UP) return kind == Case.UNSEEN && z == MID - 1 && x < MID + EDGE + 1 && y <= UP + 3 ? Blocks.NETHER_BRICKS : Blocks.AIR;
        boolean gap = kind != Case.ZOMBIE && x > MID + EDGE && x <= MID + EDGE + WIDE;
        boolean bridge = kind != Case.NO_WAY && (z == MID - ASIDE || z == MID - ASIDE - 1 && kind != Case.LAVA);
        if (!gap || bridge && y == UP) return Blocks.NETHER_BRICKS;
        return y == 1 ? Blocks.NETHER_BRICKS : kind == Case.LAVA ? Blocks.LAVA : Blocks.AIR;
    }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        boolean guard = kind == Case.NO_WAY || kind == Case.LAVA || kind == Case.UNSEEN;
        MobEntity[] foe = {null};
        Vec3d[] held = {null};
        int[] tick = {0}, asked = {0}, crossed = {-1}, first = {-1};
        float[] health = {20}, atCrossing = {-1};
        double[] nearest = {99};
        boolean[] died = {false}, lava = {false}, fell = {false};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 6, 0, MID - 8)), context.getAbsolutePos(new BlockPos(MID + 14, UP + 10, MID + 6)));
                    // The rim is walled in, over the floor too: no lava runs out, and no way round goes along it.
                    for (int x = MID - 6; x <= MID + 14; x++) for (int z = MID - 8; z <= MID + 6; z++) for (int y = 1; y <= UP + 10; y++) {
                        boolean rim = y <= UP + 3 && (z == MID - 8 || z == MID + 6);
                        context.setBlockState(x, y, z, rim ? Blocks.NETHER_BRICKS : block(kind, x, y, z));
                    }
                    var at = context.getAbsolutePos(new BlockPos(MID, UP + 1, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(MID, UP + 1, MID))), "Standing at its place"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    if (kind == Case.SHIELD) player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    context.getWorld().setTimeOfDay(6000);
                    boolean zombie = kind == Case.ZOMBIE;
                    held[0] = player.getPos().add(EDGE + WIDE + PAST, zombie ? 0 : 1, 0);
                    EntityType<? extends MobEntity> type = zombie ? EntityType.ZOMBIE : EntityType.BLAZE;
                    foe[0] = context.spawnEntity(type, context.getRelative(held[0]));
                    foe[0].setPersistent();
                    if (zombie) foe[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET)); // So the day does not burn it.
                    else if (kind != Case.FREE) foe[0].getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE).setBaseValue(1);
                    foe[0].setTarget(player);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.nativeFight(f.source, f.id, foe[0].getUuid(), 0) == 1, "Fight requested");
                    asked[0] = 1;
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        var mob = foe[0];
                        tick[0]++;
                        died[0] |= !player.isAlive();
                        if (!died[0]) health[0] = player.getHealth();
                        if (kind != Case.ZOMBIE && kind != Case.FREE && mob.isAlive()) {
                            mob.refreshPositionAndAngles(held[0].x, held[0].y, held[0].z, mob.getYaw(), mob.getPitch());
                            mob.setVelocity(Vec3d.ZERO);
                        }
                        for (int x = MID - 6; x <= MID + 14; x++) for (int z = MID - 7; z <= MID + 5; z++) for (int y = 2; y <= UP + 2; y++) {
                            if (context.getBlockState(new BlockPos(x, y, z)).isIn(net.minecraft.registry.tag.BlockTags.FIRE)) context.setBlockState(x, y, z, Blocks.AIR);
                        }
                        lava[0] |= player.isInLava();
                        var floor = context.getAbsolutePos(new BlockPos(MID + EDGE + WIDE, UP + 1, MID));
                        fell[0] |= !died[0] && player.getY() < floor.getY() - 1;
                        if (crossed[0] < 0 && !died[0] && player.getX() > floor.getX() + 1) {
                            crossed[0] = tick[0];
                            atCrossing[0] = health[0];
                        }
                        if (mob.isAlive() && !died[0]) nearest[0] = Math.min(nearest[0], player.distanceTo(mob));
                        var source = mob.getRecentDamageSource();
                        if (first[0] < 0 && source != null && source.getAttacker() == player) first[0] = tick[0];
                        if (!died[0] && mob.isAlive() && !f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("ACTIVE")
                                && f.runtime.nativeFight(f.source, f.id, mob.getUuid(), 0) == 1) asked[0]++;
                        boolean over = died[0] || !mob.isAlive() || lava[0] || fell[0] || tick[0] >= LIMIT;
                        context.assertTrue(over, "The fight goes on: " + tick[0]);
                        String told = String.format(Locale.ROOT, "%d ticks; fights %d; across at %d with %.1f health; first blow at %d; nearest %.1f; the foe %s; health %.1f", tick[0], asked[0], crossed[0],
                                atCrossing[0], first[0], nearest[0], mob.isAlive() ? "alive" : "dead", died[0] ? 0 : health[0]);
                        String end = lava[0] ? "In the lava" : fell[0] ? "Fell" : guard ? crossed[0] >= 0 ? "Went across" : "" : died[0] ? "Died" : mob.isAlive() ? "The foe alive" : "";
                        KindredMod.LOGGER.info("Ledge-walk fixture ({}): {}; {}", name, end.isEmpty() ? "PASS" : "FAIL " + end, told);
                        verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (foe[0].isAlive()) foe[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
