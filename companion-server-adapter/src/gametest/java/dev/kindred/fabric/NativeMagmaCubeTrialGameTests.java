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
 * In plain terms (F-25c6p13, a trial, logged): in the Nether, an AI player with one piece of armour, a stone sword, a shield
 * and blocks, that a big magma cube comes for, lives, and the cubes are dead or have lost it by the end.
 *
 * Technical: F-25c6p13. In e40c14 to main-t74, 21 deaths to magma cubes with a replay kept: a big cube within three blocks
 * at 14 of them; 17 had a shield, never raised, the fight's guard asking for a HostileEntity, which a cube is not.
 * STAGED, a scene: {@link NativeHoglinBlazeCoverGameTests}' way in to {@link NativeBlazeWorldCoverGameTests}' hall by day, its
 * floor basalt; the player at {@value #HIGH} or {@value #LOW} health, food {@value #FOOD} (it does not heal), nothing to eat, an
 * iron chestplate, a stone sword, a shield in its off hand and 64 cobblestone; a big magma cube (size 4) {@value #OFF} east,
 * set on it. Watched {@value #WATCH} ticks. Good: alive, and every cube about dead, or none of them after it and seeing it
 * for the last {@value #LOST} ticks. The arm under trial is KINDRED_P13_TRIAL (none: main; S0; S; B; SB).
 */
public final class NativeMagmaCubeTrialGameTests implements FabricGameTest {
    static final int HIGH = 20, LOW = 10, FOOD = 6, OFF = 6, WATCH = 900, LOST = 60;

    /** Hits on each watched player, as dealt: [blocked, in the warm-up, open, other]. */
    private static final java.util.Map<java.util.UUID, int[]> HITS = new java.util.concurrent.ConcurrentHashMap<>();
    static {
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player) {
                int[] hits = HITS.get(player.getUuid());
                if (hits != null) {
                    boolean cube = source.getAttacker() instanceof net.minecraft.entity.mob.SlimeEntity;
                    boolean up = player.isUsingItem() && player.getActiveItem().isOf(Items.SHIELD);
                    if (!cube) hits[3]++;
                    else if (player.isBlocking()) hits[0]++;
                    else if (up) hits[1]++;
                    else hits[2]++;
                }
            }
            return true;
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "magmaCubeHigh", tickLimit = 6000)
    public void aBigMagmaCubeComesAtFullHealth(TestContext context) { run(context, "Cubehigh", HIGH); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "magmaCubeLow", tickLimit = 6000)
    public void aBigMagmaCubeComesAtTenHealth(TestContext context) { run(context, "Cubelow", LOW); }

    private static void run(TestContext context, String name, int health) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 5600);
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        long[] arrived = {-1}, set = {-1}, lastSeen = {-1};
        boolean[] died = {false};
        String[] last = {""};
        StringBuilder steps = new StringBuilder();
        java.util.Set<java.util.UUID> cubes = new java.util.HashSet<>();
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
                    // STAGED: the hall's floor basalt round the player and the cube.
                    for (int dx = -4; dx <= 12; dx++) for (int dz = -8; dz <= 8; dz++)
                        nether.setBlockState(c[0].add(dx, -1, dz), net.minecraft.block.Blocks.BASALT.getDefaultState());
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) {
                        var stack = inventory.getStack(i);
                        if (stack.contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    }
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    var cube = EntityType.MAGMA_CUBE.create(nether);
                    cube.setSize(4, true);
                    cube.refreshPositionAndAngles(c[0].getX() + 0.5 + OFF, c[0].getY(), c[0].getZ() + 0.5, 90, 0);
                    cube.setPersistent();
                    context.assertTrue(nether.spawnEntity(cube), "Cube set");
                    cube.setTarget(player); // STAGED: set on the player.
                    cubes.add(cube.getUuid());
                    HITS.put(player.getUuid(), new int[4]);
                    FixtureGround.whenDone(context, () -> HITS.remove(player.getUuid()));
                    set[0] = context.getTick();
                    lastSeen[0] = 0;
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    long t = context.getTick() - set[0];
                    if (!died[0] && (player.isDead() || player.getHealth() <= 0)) died[0] = true;
                    // Every cube about, its splits too: one near the cube's start or the player's is one of them.
                    var about = nether.getEntitiesByClass(net.minecraft.entity.mob.MagmaCubeEntity.class,
                            new net.minecraft.util.math.Box(c[0]).expand(24, 12, 24), cube -> true);
                    for (var cube : about) cubes.add(cube.getUuid());
                    int alive = 0;
                    for (var cube : about) {
                        if (!cube.isAlive()) continue;
                        alive++;
                        if (!died[0] && cube.getWorld() == player.getWorld() && cube.getTarget() == player && cube.canSee(player)) lastSeen[0] = t;
                    }
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0]) && steps.length() < 1500) {
                        last[0] = progress;
                        steps.append(" @").append(t).append(' ').append(progress).append(';');
                    }
                    if (!died[0] && t < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + t);
                    boolean alive0 = !died[0];
                    boolean good = alive0 && (alive == 0 || t - lastSeen[0] >= LOST);
                    boolean boxed = alive0 && boxedIn(nether, player.getBlockPos());
                    int[] hits = HITS.getOrDefault(player.getUuid(), new int[4]);
                    String done = String.format(java.util.Locale.ROOT,
                            "%s @%d, health %.1f; cubes %d about, %d alive; last after it and seeing it @%d; cube blows blocked %d, in the warm-up %d, open %d, other hits %d",
                            alive0 ? "alive" : "died", t, player.getHealth(), cubes.size(), alive, lastSeen[0], hits[0], hits[1], hits[2], hits[3]) + "; its steps:" + steps;
                    KindredMod.LOGGER.info("{} F-25c6p13 health {} arm {}: {}; {}", name, health,
                            NativeFightAction.P13_TRIAL.isEmpty() ? "main" : NativeFightAction.P13_TRIAL, good ? "GOOD" : "NOT GOOD", (boxed ? "boxed in at the end; " : "") + GameTestMessages.cap(done));
                    for (var cube : about) if (cube.isAlive()) cube.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** In a box at its feet: every side shut at its feet or at its head. */
    private static boolean boxedIn(ServerWorld world, BlockPos feet) {
        for (net.minecraft.util.math.Direction side : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
            BlockPos at = feet.offset(side);
            if (world.getBlockState(at).getCollisionShape(world, at).isEmpty() && world.getBlockState(at.up()).getCollisionShape(world, at.up()).isEmpty()) return false;
        }
        return true;
    }
}
