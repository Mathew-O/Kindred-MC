package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;

/**
 * In plain terms: an AI player that fights on a magma floor steps off it first, if ground that doesn't burn is near, and fights then. If it can't get off, it crouches, where the floor does it no harm, and fights on.
 *
 * Technical: F-25c6i38, after e40c21's 707 Echo: its fight begun and cut for the hazard 2,843 times on magma, until the floor had killed it. STAGED: a closed hall of nether bricks in the Nether where the player comes through on its End
 * goal, healthy and fed, stocked as {@link NativeStrongholdGameTests} has it. A hoglin {@value #OFF} off, rooted, fireproof, its blows harmless and without a push, so that only the floor hurts and only the player moves. Once the
 * player's fight is on and it stands within {@value #NEAR} of the hoglin, it is set to the middle of its cell, the hoglin {@value #REACHED} off, and the floor turns to magma:
 * <ul>
 *   <li><b>BESIDE</b>: under it and seven of the eight cells round it. Passes when it stands on the free one, or on any ground that doesn't burn, within {@value #STEP} ticks.</li>
 *   <li><b>TWO OFF</b>: under it and all eight. Passes when it is off it within {@value #WALK} ticks.</li>
 *   <li><b>WIDE</b>: for {@value #ROUND} blocks round it, no ground within the walk's {@code OffHotFloor.WITHIN}. Passes when a blow of the player's lands within {@value #WATCHED} ticks and the floor has cost it nothing by their end.</li>
 *   <li><b>REFUSED</b>: BESIDE, with open trapdoors two high in its own cell between it and the free one, so that its step there gets nowhere. Passes as WIDE.</li>
 * </ul>
 */
public final class NativeMagmaFightGameTests implements FabricGameTest {
    static final int OFF = 6, NEAR = 3, STEP = 20, WALK = 100, ROUND = 5, WATCHED = 200;
    static final double REACHED = 2.4;

    enum Case { BESIDE, TWO_OFF, WIDE, REFUSED }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "magmaFightBeside", tickLimit = 3000)
    public void withFreeGroundBesideItItStepsOffAndFightsThen(TestContext context) { run(context, "Magmabeside", Case.BESIDE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "magmaFightTwo", tickLimit = 3000)
    public void withFreeGroundTwoOffItWalksOffAndFightsThen(TestContext context) { run(context, "Magmatwo", Case.TWO_OFF); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "magmaFightWide", tickLimit = 3000)
    public void withNoneNearItFightsOnCrouched(TestContext context) { run(context, "Magmawide", Case.WIDE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "magmaFightRefused", tickLimit = 3000)
    public void withItsStepOffRefusedItFightsOnCrouched(TestContext context) { run(context, "Magmashut", Case.REFUSED); }

    /**
     * A guard: with no fight on, a walk over one block of magma goes upright, as before, and is not slowed. On the test's own plot, a walled way one wide of stone, its third cell magma, walked to the end.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "magmaWalk", tickLimit = 1200)
    public void withNoFightOnAWalkOverMagmaGoesUpright(TestContext context) {
        String name = "Magmawalk";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        long[] set = {-1};
        int[] on = {0}, crouched = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    for (int x = 0; x <= 7; x++) for (int z = 2; z <= 4; z++) for (int y = 1; y <= 7; y++)
                        context.setBlockState(x, y, z, z != 3 || x < 1 || x > 6 || y < 3 ? Blocks.STONE : y > 3 ? Blocks.AIR : x == 3 ? Blocks.MAGMA_BLOCK : Blocks.STONE);
                    BlockPos at = context.getAbsolutePos(new BlockPos(1, 4, 3)), end = context.getAbsolutePos(new BlockPos(6, 4, 3));
                    var player = f.player();
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", java.util.Map.of("x", String.valueOf(end.getX()), "y", String.valueOf(end.getY()), "z", String.valueOf(end.getZ()), "range", "0.5", "partial", "true"));
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (onMagma(player)) { on[0]++; if (player.isSneaking()) crouched[0]++; }
                    context.assertTrue(player.getX() >= context.getAbsolutePos(new BlockPos(5, 4, 3)).getX(), "On its way over it");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Magma-fight fixture ({}, WALK): {} ticks to the far side, {} on the magma, {} of them crouched", name, context.getTick() - set[0], on[0], crouched[0]);
                    context.assertTrue(on[0] > 0, "STAGING: never on the magma");
                    context.assertTrue(crouched[0] == 0, "Crouched for " + crouched[0] + " ticks of " + on[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static boolean onMagma(net.minecraft.server.network.ServerPlayerEntity player) {
        return player.getServerWorld().getBlockState(PlayerRuntime.supportOf(player)).isOf(Blocks.MAGMA_BLOCK);
    }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_", "F-25c6i38");
        HoglinEntity[] foe = {null};
        long[] set = {-1}, off = {-1}, blow = {-1};
        float[] was = {0}, burnt = {0}, foeWas = {0};
        int[] crouched = {0}, on = {0};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NetherHall.ownWayOut(context, NativeStrongholdGameTests.litPortal(context));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    int room = nether.getLogicalHeight() - NetherHall.BEDROCK - 9 - 1;
                    if (player.getBlockY() > room) player.refreshPositionAndAngles(player.getX(), room, player.getZ(), player.getYaw(), 0);
                    BlockPos feet = NetherHall.build(context, player, 16, 9, 2, Blocks.NETHER_BRICKS.getDefaultState(), null, false);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    var mob = new HoglinEntity(EntityType.HOGLIN, nether);
                    mob.refreshPositionAndAngles(feet.getX() + 0.5 + OFF, feet.getY(), feet.getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    mob.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0);
                    mob.getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE).setBaseValue(1);
                    mob.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_KNOCKBACK).setBaseValue(0);
                    mob.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(0);
                    mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(200);
                    mob.setHealth(200);
                    mob.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, StatusEffectInstance.INFINITE));
                    context.assertTrue(nether.spawnEntity(mob), "The foe set");
                    mob.setTarget(player);
                    foe[0] = mob;
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.isAlive() && f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("Fight hoglin") && player.isOnGround() && player.distanceTo(foe[0]) <= NEAR,
                            "Its fight on, near the hoglin: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    ServerWorld nether = player.getServerWorld();
                    BlockPos feet = player.getBlockPos();
                    int round = kind == Case.WIDE ? ROUND : 1;
                    BlockPos free = kind == Case.BESIDE || kind == Case.REFUSED ? feet.add(0, 0, 1) : null;
                    for (BlockPos p : BlockPos.iterate(feet.add(-round, -1, -round), feet.add(round, -1, round))) if (free == null || !p.up().equals(free)) nether.setBlockState(p, Blocks.MAGMA_BLOCK.getDefaultState());
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYaw(), player.getPitch());
                    if (kind == Case.REFUSED) for (int up = 0; up <= 1; up++) nether.setBlockState(feet.up(up), Blocks.IRON_TRAPDOOR.getDefaultState().with(TrapdoorBlock.OPEN, true).with(TrapdoorBlock.FACING, Direction.NORTH));
                    // Within its reach from where it stands: a fight takes no step onto magma towards a foe that doesn't come.
                    foe[0].refreshPositionAndAngles(feet.getX() + 0.5 + REACHED, feet.getY(), feet.getZ() + 0.5, 90, 0);
                    player.setHealth(20);
                    was[0] = 20;
                    foeWas[0] = foe[0].getHealth();
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long t = context.getTick() - set[0];
                        boolean died = !player.isAlive();
                        float health = died ? 0 : player.getHealth();
                        if (health < was[0] && player.getRecentDamageSource() != null && player.getRecentDamageSource().isOf(DamageTypes.HOT_FLOOR)) burnt[0] += was[0] - health;
                        was[0] = health;
                        if (foe[0].getHealth() < foeWas[0] && blow[0] < 0) blow[0] = t;
                        if (!died && t > 1 && player.isOnGround()) {
                            if (!onMagma(player)) { if (off[0] < 0) off[0] = t; } else { on[0]++; if (player.isSneaking()) crouched[0]++; }
                        }
                        String end = died ? "Died" : switch (kind) {
                            case BESIDE -> off[0] >= 0 && off[0] <= STEP ? "" : t >= STEP ? "Still on the magma" : null;
                            case TWO_OFF -> off[0] >= 0 && off[0] <= WALK ? "" : t >= WALK ? "Still on the magma" : null;
                            default -> t < WATCHED ? null : blow[0] < 0 ? "No blow landed" : burnt[0] > 0 ? "Burnt by the floor" : "";
                        };
                        // Watched on to the same length in every case, for what is told beside it.
                        if (!died && t < WATCHED) throw new GameTestException("Watching: " + t);
                        long cuts = lines.stream().filter(l -> l.startsWith(name + " native_fight CANCELLED: Hazard/threat")).count();
                        String told = String.format(Locale.ROOT, "%d ticks; off it at %d; first blow at %d; %.1f lost to the floor; %d fights cut for the hazard; %d ticks on it, %d of them crouched; health %.1f; %s", t, off[0], blow[0], burnt[0], cuts, on[0], crouched[0], health,
                                String.join("; ", lines.stream().filter(l -> l.startsWith("F-25c6i38")).toList()));
                        KindredMod.LOGGER.info("Magma-fight fixture ({}, {}): {}; {}", name, kind, end.isEmpty() ? "PASS" : "FAIL " + end, told);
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
