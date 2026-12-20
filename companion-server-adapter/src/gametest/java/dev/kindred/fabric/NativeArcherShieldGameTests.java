package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player hurt, at night in the open, with a shield in its off hand and blocks to build cover with, a
 * skeleton shooting at it and a zombie at its side, holds the shield up toward the archer while no zombie is in reach, so it
 * is not shot to death while it takes cover or backs off; and with the zombie in reach it does not back off slowly behind
 * its shield into the zombie (F-25c4db2).
 *
 * Technical: F-25c4db2. In gate-main-8d5faef8, 60 skeleton deaths counted by what died (F-27a8): 12 winnable at their
 * start, 6 of those dying in "Take cover from skeleton" or holing up behind it, 4 of them with a shield in hand; of all 60,
 * 19 died in a skeleton's cover or back-off holding a shield. The cover places a block on the line to the shooter; the
 * shield is raised only against a mob striking in reach (F-25c4db), never against arrows. On main a skeleton alone did not
 * kill it (fought at health 8; at 5, dug in at night, or took cover and backed out of the bow's range by day; in a bedrock
 * pen the cover held, 1 death in 5): the deaths come when something besides the archer moves it off its cover.
 *
 * STAGED, a scene, not an earned encounter: level stone open to the sky, the time held at night; the player, health
 * {@value #HEALTH}, no armour, a shield in its off hand, a stone sword, a stone pickaxe and 64 cobblestone, on the portal
 * goal; a skeleton with a bow and a leather helmet {@value #OFF} blocks east and a zombie in a leather helmet two blocks
 * west, both spawned persistent and set on the player ({@code setTarget}). Every hit that reaches it is read as the damage
 * is dealt, before the shield's own check: an arrow blocked by the shield, an arrow while the shield was up but not yet
 * blocking (its warm-up), an arrow with no shield up, and anything else; an arrow not blocked, warm-up or none, while no
 * melee mob is within {@value #MELEE} of it, is an archer's hit it could have taken on the shield. Watches {@value #WATCH}
 * ticks: fails if it dies; if {@value #MAX_OPEN_ARROWS} or more such archer's hits reach it; or if, in a back-off with the
 * zombie in reach, its shield is up (the slowed walk into the zombie). Logs the counts and its steps.
 */
public final class NativeArcherShieldGameTests implements FabricGameTest {
    private static final int MID = 30;
    static final int HEALTH = 8, OFF = 10, WATCH = 600, MAX_OPEN_ARROWS = 2;
    /** Within this of the player a zombie strikes it. */
    static final double MELEE = 3.0;

    /**
     * Hits reaching each watched player, as the damage is dealt: [blocked arrows, warm-up arrows, open arrows, other,
     * arrows not blocked with no melee mob in reach].
     */
    private static final java.util.Map<java.util.UUID, int[]> HITS = new java.util.concurrent.ConcurrentHashMap<>();
    static {
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player) {
                int[] hits = HITS.get(player.getUuid());
                if (hits != null) {
                    boolean arrow = source.getSource() instanceof PersistentProjectileEntity;
                    boolean up = player.isUsingItem() && player.getActiveItem().isOf(Items.SHIELD);
                    if (!arrow) hits[3]++;
                    else if (player.blockedByShield(source)) hits[0]++;
                    else {
                        if (up) hits[1]++;
                        else hits[2]++;
                        if (!meleeInReach(player)) hits[4]++;
                    }
                }
            }
            return true;
        });
    }

    private static boolean meleeInReach(ServerPlayerEntity player) {
        return !player.getServerWorld().getEntitiesByClass(HostileEntity.class, player.getBoundingBox().expand(MELEE),
                mob -> mob.isAlive() && !(mob instanceof RangedAttackMob) && mob.distanceTo(player) <= MELEE).isEmpty();
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "archerShield", tickLimit = 1400)
    public void shotAtByASkeletonWithAZombieAtItsSideItShieldsAgainstTheArcherNotBackingIntoTheZombie(TestContext context) {
        String name = "Shieldguard";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        long[] since = {-1};
        int[] slowBackOff = {0}, shieldUp = {0};
        boolean[] died = {false};
        String[] last = {""}, failed = {null};
        StringBuilder steps = new StringBuilder();
        ZombieEntity[] zombie = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 20, 0, MID - 14)), context.getAbsolutePos(new BlockPos(MID + 20, 8, MID + 14)));
                    for (int x = MID - 20; x <= MID + 20; x++) for (int z = MID - 14; z <= MID + 14; z++) {
                        context.setBlockState(x, 0, z, Blocks.STONE);
                        context.setBlockState(x, 1, z, Blocks.STONE);
                        for (int y = 2; y <= 8; y++) context.setBlockState(x, y, z, Blocks.AIR);
                    }
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.setHealth(HEALTH);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    context.getWorld().setTimeOfDay(18000);
                    var s = context.spawnEntity(net.minecraft.entity.EntityType.SKELETON,
                            context.getRelative(new Vec3d(player.getX() + OFF, player.getY(), player.getZ())));
                    s.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                    s.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    s.setPersistent();
                    s.setTarget(player);
                    var z = context.spawnEntity(net.minecraft.entity.EntityType.ZOMBIE,
                            context.getRelative(new Vec3d(player.getX() - 2, player.getY(), player.getZ())));
                    z.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    z.setPersistent();
                    z.setTarget(player);
                    zombie[0] = z;
                    HITS.put(player.getUuid(), new int[5]);
                    since[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(18000);
                    long t = context.getTick() - since[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        steps.append(" @").append(t).append(' ').append(progress).append(';');
                    }
                    boolean up = player.isUsingItem() && player.getActiveItem().isOf(Items.SHIELD);
                    if (up) shieldUp[0]++;
                    if (up && progress.contains("Back off") && zombie[0] != null && zombie[0].isAlive()
                            && player.distanceTo(zombie[0]) <= MELEE) slowBackOff[0]++;
                    int[] hits = HITS.getOrDefault(player.getUuid(), new int[5]);
                    if (!died[0] && (player.isDead() || player.getHealth() <= 0)) died[0] = true;
                    String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: arrows blocked %d, in the shield's warm-up %d, with no shield up %d, "
                            + "not blocked with no melee mob in reach %d; other hits %d; shield up %d ticks; back-off ticks with the shield up and the zombie in reach %d; "
                            + "died %s; health %.1f", name, t, hits[0], hits[1], hits[2], hits[4], hits[3], shieldUp[0], slowBackOff[0], died[0], player.getHealth());
                    // Judged at its death or the watch's end, so each run's deaths and arrows are counted in full; latched, as
                    // a failed assert in a timed task is retried the next tick.
                    if (failed[0] == null && (died[0] || t >= WATCH)) {
                        if (died[0]) failed[0] = "Died";
                        else if (hits[4] >= MAX_OPEN_ARROWS) failed[0] = hits[4] + " archer's arrows not blocked with no melee mob in reach";
                        else if (slowBackOff[0] > 0) failed[0] = "Backing off behind its shield with the zombie in reach";
                        if (failed[0] != null) KindredMod.LOGGER.info("Archer-shield fixture: failed: {}; {}; its steps:{}", failed[0], counts, GameTestMessages.cap(steps.toString()));
                    }
                    context.assertTrue(failed[0] == null, GameTestMessages.cap(failed[0] + ": " + counts + "; its steps:" + steps));
                    if (t < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + progress);
                    KindredMod.LOGGER.info("Archer-shield fixture: {}; its steps:{}", counts, GameTestMessages.cap(steps.toString()));
                    HITS.remove(player.getUuid());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
