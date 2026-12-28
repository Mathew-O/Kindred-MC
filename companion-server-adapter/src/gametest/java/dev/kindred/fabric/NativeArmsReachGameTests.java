package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalConnectingBlock;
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
 * In plain terms: a player that cannot get any nearer to the blaze it fights, but can hit it from where it stands, hits it.
 *
 * Technical: F-25c6i33. A fight struck its foe within 2.8 of it, feet to feet; a blow reaches 3 from the eyes to the body. Under a blaze on a wall, or at a ledge before one,
 * the player hopped or stepped to and fro for the fight's 300 ticks with the blaze in reach and never swung.
 *
 * STAGED, on ground of its own in the Overworld by day, the fight asked for directly and again whenever it ends: iron armour, a stone sword, 20 health, food 20. The foe is
 * held in its place each tick; its AI is on unless said.
 * <ul>
 *   <li><b>OVER</b>: the ground of e40c16 303 Kindred's fight at tick 119482: a wall of nether bricks {@value #WALL} high with a fence on it, the player at its foot, the blaze on the
 *   fence, {@value #OVER_BY} over the player's feet and 0.75 to the side.</li>
 *   <li><b>GAP</b>: a floor that ends before the blaze, a drop of seven under it, the blaze 1 over the floor and {@value #PAST} past its edge: in a blow's reach from the last place
 *   the player steps to, more than 2.8 off feet to feet.</li>
 *   <li><b>SHIELD</b>: as OVER, a shield in its off hand.</li>
 *   <li><b>SIX</b>, a guard: as OVER, the blaze {@value #SIX_UP} over the player's feet, out of a blow's reach, its AI off.</li>
 *   <li><b>CREEPER</b>, a guard: as OVER, a creeper with its AI off where the blaze was.</li>
 *   <li><b>ZOMBIE</b>, a guard: level ground, no wall, a zombie let go {@value #ZOMBIE_OFF} off. Its blows and how many were critical are in the fight's own line, to be set beside main's.</li>
 * </ul>
 */
public final class NativeArmsReachGameTests implements FabricGameTest {
    static final int MID = 30, UP = 8, WALL = 3, LIMIT = 300, GUARDED = 200, ZOMBIE_OFF = 6;
    static final double OVER_BY = 4.5, SIX_UP = 6, PAST = 2.0;

    enum Case { OVER, GAP, SHIELD, SIX, CREEPER, ZOMBIE }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "armOver", tickLimit = LIMIT + 500)
    public void aBlazeOnAWallOverItIsStruckFromItsFoot(TestContext context) { run(context, "Armover", Case.OVER); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "armGap", tickLimit = LIMIT + 500)
    public void aBlazePastALedgeIsStruckFromTheLedge(TestContext context) { run(context, "Armgap", Case.GAP); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "armShield", tickLimit = LIMIT + 500)
    public void aBlazeOnAWallOverItIsStruckBetweenItsShotsBehindTheShield(TestContext context) { run(context, "Armshield", Case.SHIELD); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "armSix", tickLimit = LIMIT + 500)
    public void aBlazeOutOfABlowsReachIsNotSwungAt(TestContext context) { run(context, "Armsix", Case.SIX); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "armCreeper", tickLimit = LIMIT + 500)
    public void aCreeperOverItIsNotStruck(TestContext context) { run(context, "Armcreeper", Case.CREEPER); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "armZombie", tickLimit = LIMIT + 500)
    public void aZombieOnLevelGroundIsFoughtAsBefore(TestContext context) { run(context, "Armzombie", Case.ZOMBIE); }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        boolean wall = kind == Case.OVER || kind == Case.SHIELD || kind == Case.SIX || kind == Case.CREEPER;
        boolean guard = kind == Case.SIX || kind == Case.CREEPER;
        MobEntity[] foe = {null};
        Vec3d[] held = {null};
        int[] tick = {0}, asked = {0}, swings = {0}, inReach = {0}, full = {0};
        float[] charge = {1}, health = {20};
        double[] nearest = {99};
        boolean[] died = {false}, struck = {false};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 8, 0, MID - 8)), context.getAbsolutePos(new BlockPos(MID + 8, UP + 8, MID + 8)));
                    for (int x = MID - 8; x <= MID + 8; x++) for (int z = MID - 8; z <= MID + 8; z++) for (int y = 1; y <= UP + 8; y++) {
                        boolean floor = y <= UP && (kind != Case.GAP || x <= MID + 2);
                        Block block = floor ? Blocks.NETHER_BRICKS : Blocks.AIR;
                        if (wall && x == MID + 1 && y > UP && y <= UP + WALL) block = Blocks.NETHER_BRICKS;
                        context.setBlockState(x, y, z, block);
                        if (wall && x == MID + 1 && y == UP + WALL + 1) context.getWorld().setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)),
                                Blocks.NETHER_BRICK_FENCE.getDefaultState().with(HorizontalConnectingBlock.NORTH, true).with(HorizontalConnectingBlock.SOUTH, true));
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
                    Vec3d by = switch (kind) {
                        // At the wall's foot the player stands 0.7 before it: 0.75 to the side, as in the game.
                        case OVER, SHIELD, CREEPER -> new Vec3d(0.95, OVER_BY, 0);
                        case SIX -> new Vec3d(0.95, SIX_UP, 0);
                        case GAP -> new Vec3d(2.5 + PAST, 1, 0);
                        case ZOMBIE -> new Vec3d(ZOMBIE_OFF, 0, 0);
                    };
                    held[0] = player.getPos().add(by);
                    EntityType<? extends MobEntity> type = kind == Case.ZOMBIE ? EntityType.ZOMBIE : kind == Case.CREEPER ? EntityType.CREEPER : EntityType.BLAZE;
                    foe[0] = context.spawnEntity(type, context.getRelative(held[0]));
                    foe[0].setPersistent();
                    foe[0].setAiDisabled(guard);
                    if (kind == Case.ZOMBIE) foe[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET)); // So the day does not burn it.
                    else foe[0].getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE).setBaseValue(1);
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
                        if (kind != Case.ZOMBIE && mob.isAlive()) {
                            mob.refreshPositionAndAngles(held[0].x, held[0].y, held[0].z, mob.getYaw(), mob.getPitch());
                            mob.setVelocity(Vec3d.ZERO);
                        }
                        float now = player.getAttackCooldownProgress(0.5f);
                        if (charge[0] >= 0.9f && now < 0.3f) swings[0]++;
                        charge[0] = now;
                        if (mob.isAlive() && !died[0]) {
                            nearest[0] = Math.min(nearest[0], player.distanceTo(mob));
                            if (player.canInteractWithEntity(mob, 0) && player.canSee(mob)) {
                                inReach[0]++;
                                if (now >= 1) full[0]++;
                            }
                        }
                        var source = mob.getRecentDamageSource();
                        struck[0] |= source != null && source.getAttacker() == player;
                        if (!died[0] && mob.isAlive() && !f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("ACTIVE")
                                && f.runtime.nativeFight(f.source, f.id, mob.getUuid(), 0) == 1) asked[0]++;
                        boolean over = died[0] || !mob.isAlive() || tick[0] >= (guard ? GUARDED : LIMIT);
                        context.assertTrue(over, "The fight goes on: " + tick[0]);
                        String told = String.format(Locale.ROOT, "%d ticks; fights %d; swings %d; in a blow's reach %d, the swing full %d; nearest %.2f; the foe %s, struck %s; health %.1f", tick[0], asked[0],
                                swings[0], inReach[0], full[0], nearest[0], mob.isAlive() ? "alive" : "dead", struck[0], died[0] ? 0 : health[0]);
                        String end = died[0] ? "Died" : guard ? kind == Case.CREEPER && inReach[0] == 0 ? "NOT TESTED: never in reach" : kind == Case.SIX && inReach[0] > 0 ? "NOT TESTED: in reach"
                                : struck[0] || swings[0] > 0 ? "Swung at it" : "" : mob.isAlive() ? "The foe alive" : "";
                        KindredMod.LOGGER.info("Arm's-reach fixture ({}): {}; {}", name, end.isEmpty() ? "PASS" : "FAIL " + end, told);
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
