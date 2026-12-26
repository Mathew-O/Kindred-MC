package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms (F-25c6p11): in the Nether, an AI player badly hurt with nothing to eat, a shield in its off hand and
 * blocks for cover, that a piglin with a crossbow is shooting at, is not shot to death while it backs off or takes cover:
 * by the end it has killed the piglin or got out of its sight.
 *
 * Technical: F-25c6p11. In main-t73, 6 of its 15 piglin deaths were "shot by Piglin", none in the 9 of e40c14 and main-t72c
 * before it; all six had a shield in the off hand and blocks, a crossbow piglin in sight 2 to 11 off, and their last steps
 * were "Take cover from piglin" and "Back off from piglin" in turn (evidence/main-t73-piglin-deaths.md). The shield is
 * raised only inside a fight ({@code NativeFightAction}); no back-off, cover or walk raises it.
 *
 * STAGED, a scene, not an earned encounter: {@link NativeHoglinBlazeCoverGameTests}' way in (through a lit portal to
 * {@link NativeBlazeWorldCoverGameTests}' hall, by day), then the player at {@value #HEALTH} health, food {@value #FOOD}
 * (it does not heal), nothing to eat, no gold, a stone sword, a shield in its off hand and 64 cobblestone, set at the hall's
 * middle; then a shooter {@value #OFF} east of it on the floor, persistent, adult, in its clear sight and set on it: for
 * PIGLIN a piglin with a crossbow, for SKELETON a skeleton with a bow (the same gap, a figure). Every hit is read as it is
 * dealt: a shot blocked by the shield, a shot with the shield up but not yet blocking, a shot with none, anything else.
 * <ul>
 * <li>The bar (the lead's): alive at {@value #WATCH} ticks after the shooter was set, and by then the shooter dead, or the
 * shooter not seeing the player for the last {@value #HIDDEN} of them. Standing behind its shield for ever, at this health,
 * does not meet it. A shooter that follows it through the portal is the same shooter, followed into that world (in the first
 * base count, a piglin gone through the portal read as killed); one in another world from the player does not see it.</li>
 * <li>PIGLIN: the case. SKELETON: logged, ten plays a side as a figure.</li>
 * </ul>
 */
public final class NativeCrossbowShieldGameTests implements FabricGameTest {
    static final int HEALTH = 5, FOOD = 6, OFF = 6, WATCH = 400, HIDDEN = 60;

    /**
     * PIGLIN and SKELETON as above. The guards (the lead's, logged, 20 plays a side): ACROSS, the piglin behind a trench of
     * lava three wide across the whole hall, and the player must not stand {@value #STUCK} ticks on end in its sight with
     * only this fight given; FED, 8 cooked beef in the bag; WELL, at {@value #WELL_HEALTH} health, the time to the kill printed.
     */
    enum Case { PIGLIN, SKELETON, ACROSS, FED, WELL }
    static final int STUCK = 100, WELL_HEALTH = 14;

    /** Hits on each watched player, as dealt: [blocked shots, warm-up shots, open shots, other]. */
    private static final java.util.Map<java.util.UUID, int[]> HITS = new java.util.concurrent.ConcurrentHashMap<>();
    static {
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player) {
                int[] hits = HITS.get(player.getUuid());
                if (hits != null) {
                    boolean shot = source.getSource() instanceof PersistentProjectileEntity;
                    boolean up = player.isUsingItem() && player.getActiveItem().isOf(Items.SHIELD);
                    if (!shot) hits[3]++;
                    else if (player.isBlocking()) hits[0]++;
                    else if (up) hits[1]++;
                    else hits[2]++;
                }
            }
            return true;
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossbowShieldPiglin", tickLimit = 6000)
    public void badlyHurtAndShotAtByAPiglinWithACrossbowItIsNotShotToDeathBackingOff(TestContext context) { run(context, "Xbowpiglin", Case.PIGLIN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossbowShieldSkeleton", tickLimit = 6000)
    public void badlyHurtAndShotAtByASkeletonTheSameFigure(TestContext context) { run(context, "Xbowskeleton", Case.SKELETON); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossbowShieldAcross", tickLimit = 6000)
    public void thePiglinAcrossATrenchOfLavaItDoesNotStandInItsSightFightingForEver(TestContext context) { run(context, "Xbowacross", Case.ACROSS); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossbowShieldFed", tickLimit = 6000)
    public void withFoodInTheBagTheSameScene(TestContext context) { run(context, "Xbowfed", Case.FED); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossbowShieldWell", tickLimit = 6000)
    public void wellAndShotAtByAPiglinTheTimeToTheKill(TestContext context) { run(context, "Xbowwell", Case.WELL); }

    private static void run(TestContext context, String name, Case kase) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 5600);
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        MobEntity[] shooter = new MobEntity[1];
        long[] arrived = {-1}, set = {-1}, lastSeen = {-1}, killedAt = {-1};
        int[] crossed = {0}, stuck = {0, 0}; // ACROSS: ticks on end in its sight with only this fight given, and the most
        boolean[] died = {false};
        String[] last = {""};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    c[0] = p[0].add(NativeBlazeWorldCoverGameTests.PORTAL_BACK, 0, 0);
                    FixtureGround.keep(context, nether, c[0].add(-11, -4, -10), c[0].add(17, 10, 10));
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeWorldCoverGameTests.hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                            "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    arrived[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (context.getTick() - arrived[0] < NativeBlazeWorldCoverGameTests.SETTLE) throw new net.minecraft.test.GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(kase == Case.WELL ? WELL_HEALTH : HEALTH);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) {
                        var stack = inventory.getStack(i);
                        if (stack.contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    }
                    if (kase == Case.FED) context.assertTrue(inventory.insertStack(new ItemStack(Items.COOKED_BEEF, 8)), "Beef in the bag");
                    if (kase == Case.ACROSS) {
                        // STAGED: a trench of lava three wide across the whole hall, between the player and the piglin.
                        for (int dx = 2; dx <= 4; dx++) for (int dz = -9; dz <= 9; dz++) {
                            nether.setBlockState(c[0].add(dx, -1, dz), net.minecraft.block.Blocks.LAVA.getDefaultState());
                            nether.setBlockState(c[0].add(dx, 0, dz), net.minecraft.block.Blocks.AIR.getDefaultState());
                            nether.setBlockState(c[0].add(dx, 1, dz), net.minecraft.block.Blocks.AIR.getDefaultState());
                        }
                    }
                    MobEntity mob = kase != Case.SKELETON ? EntityType.PIGLIN.create(nether) : EntityType.SKELETON.create(nether);
                    mob.refreshPositionAndAngles(c[0].getX() + 0.5 + OFF, c[0].getY(), c[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    if (mob instanceof net.minecraft.entity.mob.PiglinEntity piglin) {
                        piglin.setBaby(false);
                        piglin.setImmuneToZombification(true);
                        piglin.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
                    } else {
                        mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                    }
                    context.assertTrue(nether.spawnEntity(mob), "Shooter set");
                    // STAGED: set on the player, as one that has seen it without gold.
                    mob.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                    if (kase != Case.SKELETON) mob.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ANGRY_AT, player.getUuid(), 600L);
                    mob.setTarget(player);
                    context.assertTrue(mob.canSee(player), "The shooter sees the player as it is set");
                    shooter[0] = mob;
                    HITS.put(player.getUuid(), new int[4]);
                    FixtureGround.whenDone(context, () -> HITS.remove(player.getUuid()));
                    set[0] = context.getTick();
                    lastSeen[0] = 0;
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    if (!died[0] && (player.isDead() || player.getHealth() <= 0)) died[0] = true;
                    // Through the portal after the player, a mob is a new entity in the other world under the same id: followed there.
                    if (shooter[0].isRemoved() && shooter[0].getRemovalReason() == net.minecraft.entity.Entity.RemovalReason.CHANGED_DIMENSION) {
                        for (ServerWorld world : player.getServer().getWorlds()) {
                            if (world.getEntity(shooter[0].getUuid()) instanceof MobEntity moved) {
                                shooter[0] = moved;
                                crossed[0]++;
                                break;
                            }
                        }
                    }
                    var mob = shooter[0];
                    if (killedAt[0] < 0 && mob.isDead()) killedAt[0] = t;
                    if (mob.isAlive() && !died[0] && mob.getWorld() == player.getWorld() && mob.canSee(player)) lastSeen[0] = t;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!died[0] && mob.isAlive() && mob.getWorld() == player.getWorld() && mob.canSee(player) && progress.contains("behind its shield")) {
                        stuck[1] = Math.max(stuck[1], ++stuck[0]);
                    } else {
                        stuck[0] = 0;
                    }
                    if (!progress.equals(last[0]) && steps.length() < 1500) {
                        last[0] = progress;
                        steps.append(" @").append(t).append(' ').append(progress).append(';');
                    }
                    if (!died[0] && t < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + t);
                    boolean alive = !died[0];
                    boolean killed = killedAt[0] >= 0;
                    boolean hidden = t - lastSeen[0] >= HIDDEN;
                    boolean pass = alive && (killed || hidden) && (kase != Case.ACROSS || stuck[1] < STUCK);
                    int[] hits = HITS.getOrDefault(player.getUuid(), new int[4]);
                    String done = String.format(java.util.Locale.ROOT,
                            "%s @%d, health %.1f, in %s; the %s %s, through a portal %d time(s); last seen by it @%d; shots blocked %d, in the warm-up %d, open %d, other hits %d",
                            alive ? "alive" : "died", t, player.getHealth(), player.getWorld().getRegistryKey().getValue().getPath(),
                            kase == Case.SKELETON ? "skeleton" : "piglin", killed ? "killed @" + killedAt[0] : "alive", crossed[0], lastSeen[0],
                            hits[0], hits[1], hits[2], hits[3]) + String.format(java.util.Locale.ROOT, "; in its sight with only this fight given %d ticks on end at most", stuck[1]) + "; its steps:" + steps;
                    KindredMod.LOGGER.info("{} F-25c6p11 {}: {}; {}", name, kase, pass ? "PASS" : "FAIL", GameTestMessages.cap(done));
                    if (mob.isAlive()) mob.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
