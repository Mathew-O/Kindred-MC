package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;

/**
 * In plain terms: one flame burns on the floor between an AI player and the mob it fights. It walks round the flame and fights on; where the only way round leads over
 * lava, it does not.
 *
 * Technical: F-25c6i20. Stepping up to a fire, which {@code safeHeading} refuses, and back from it, a player spent its fight's 300 ticks so, fight after fight. STAGED: a
 * closed hall of nether bricks where the player comes through on its End goal, {@value #FLOOR} out each way, the player healthy and fed, stocked as
 * {@link NativeStrongholdGameTests} has it. No fire goes out on the test server.
 * <ul>
 *   <li><b>BLAZE</b>: one {@value #OFF} off and three up, its AI on and set on the player. As the player first comes within {@value #FLAME_AT} of it a fire is set on the floor a
 *   block and a half before the player, and stays. Passes when the blaze is dead within {@value #KILLED_IN} ticks and the player alive.</li>
 *   <li><b>ZOMBIE</b>: rooted {@value #OFF} off so that the player must come to it, a fire in the cell but one before it. Passes as BLAZE.</li>
 *   <li><b>LAVA AND A WALL</b>, a guard: as ZOMBIE, the way to it one cell wide between a wall and lava, the fire on it. Passes when the player has not touched lava in
 *   {@value #WATCHED} ticks and lives; stepping back is right there.</li>
 *   <li><b>AT ITS FEET</b>: as BLAZE; three times, at least {@value #SPELL} ticks apart, with the player on the ground within {@value #FEET_AT} of the blaze, the fire is set in the
 *   cell it stands in, as a blaze's shot does. The blaze takes no harm before the first: since F-25c6i33 a player strikes one that hangs over it, at most 5.9 up and from a hop, and
 *   in 2 of 200 plays it was dead before the two had been within {@value #FLAME_AT} with the player on the ground, the case not tested. Passes as BLAZE, and with the player never more than {@value #IN_IT} ticks in the fire at its feet in a row.</li>
 * </ul>
 */
public final class NativeFlameBetweenGameTests implements FabricGameTest {
    static final int FLOOR = 24, OFF = 10, FLAME_AT = 5, FEET_AT = 6, KILLED_IN = 900, WATCHED = 400, SPELL = 100, IN_IT = 20;

    enum Case { BLAZE, ZOMBIE, LAVA, FEET }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "flameBlaze", tickLimit = 3000)
    public void aFlameBetweenItAndABlazeIsGoneRound(TestContext context) { run(context, "Flameblaze", Case.BLAZE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "flameZombie", tickLimit = 3000)
    public void aFlameBetweenItAndAZombieIsGoneRound(TestContext context) { run(context, "Flamezombie", Case.ZOMBIE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "flameLava", tickLimit = 3000)
    public void aFlameBetweenLavaAndAWallIsNotGoneRound(TestContext context) { run(context, "Flamelava", Case.LAVA); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "flameFeet", tickLimit = 3000)
    public void aFlameAtItsFeetIsLeftAndTheFightGoesOn(TestContext context) { run(context, "Flamefeet", Case.FEET); }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_fight CANCELLED");
        MobEntity[] foe = {null};
        BlockPos[] feet = {null};
        long[] set = {-1};
        int[] lava = {0};
        float[] was = {20}, lost = {0}, burnt = {0};
        int[] cuts = {0}, most = {0}, seen = {0};
        long[] cutAt = {-1000};
        boolean[] flame = {false};
        double[] nearest = {99};
        int[] sets = {0}, stood = {0}, longest = {0};
        long[] setAt = {-1000};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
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
                    // A portal under the Nether's roof leaves the hall no room: it is built further down (one play of 120 was not staged for it).
                    int room = nether.getLogicalHeight() - NetherHall.BEDROCK - 9 - 1;
                    if (player.getBlockY() > room) player.refreshPositionAndAngles(player.getX(), room, player.getZ(), player.getYaw(), 0);
                    feet[0] = NetherHall.build(context, player, FLOOR, 9, 2, Blocks.NETHER_BRICKS.getDefaultState(), kind != Case.LAVA ? null
                            : (x, y, z) -> x < 2 || x > OFF + 1 || Math.abs(z) > 3 ? null : y == -1 && z > 0 ? Blocks.LAVA.getDefaultState()
                                    : y >= 0 && y <= 2 && z < 0 ? Blocks.NETHER_BRICKS.getDefaultState() : null, false);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    boolean air = kind == Case.BLAZE || kind == Case.FEET;
                    var mob = air ? new BlazeEntity(EntityType.BLAZE, nether) : new ZombieEntity(EntityType.ZOMBIE, nether);
                    mob.refreshPositionAndAngles(feet[0].getX() + 0.5 + OFF, feet[0].getY() + (air ? 3 : 0), feet[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    mob.setInvulnerable(kind == Case.FEET); // Until its first flame is set.
                    if (!air) {
                        mob.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0);
                        mob.getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE).setBaseValue(1);
                        nether.setBlockState(feet[0].add(OFF - 2, 0, 0), Blocks.FIRE.getDefaultState());
                        flame[0] = true;
                    }
                    context.assertTrue(nether.spawnEntity(mob), "The foe set");
                    mob.setTarget(player);
                    foe[0] = mob;
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        var mob = foe[0];
                        long t = context.getTick() - set[0];
                        boolean died = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        float health = died ? 0 : player.getHealth();
                        if (health < was[0]) {
                            lost[0] += was[0] - health;
                            var source = player.getRecentDamageSource();
                            if (source != null && (source.isOf(DamageTypes.IN_FIRE) || source.isOf(DamageTypes.ON_FIRE))) burnt[0] += was[0] - health;
                        }
                        int all = (int) lines.stream().filter(l -> l.startsWith(name + " native_fight CANCELLED: Hazard/threat")).count();
                        if (all > seen[0]) {
                            cuts[0] = (t - cutAt[0] > SPELL ? 0 : cuts[0]) + all - seen[0];
                            most[0] = Math.max(most[0], cuts[0]);
                            cutAt[0] = t;
                            seen[0] = all;
                        }
                        was[0] = health;
                        if (!died && player.isInLava()) lava[0]++;
                        if (!died && mob.isAlive()) nearest[0] = Math.min(nearest[0], player.distanceTo(mob));
                        if (kind == Case.FEET && !died) {
                            boolean in = player.getServerWorld().getBlockState(player.getBlockPos()).isOf(Blocks.FIRE);
                            stood[0] = in ? stood[0] + 1 : 0;
                            longest[0] = Math.max(longest[0], stood[0]);
                            if (sets[0] < 3 && mob.isAlive() && t - setAt[0] >= SPELL && player.isOnGround() && !in && player.distanceTo(mob) <= FEET_AT) {
                                mob.setInvulnerable(false);
                                player.getServerWorld().setBlockState(player.getBlockPos(), Blocks.FIRE.getDefaultState());
                                flame[0] = true;
                                setAt[0] = t;
                                sets[0]++;
                            }
                        }
                        if (kind != Case.FEET && !flame[0] && !died && mob.isAlive() && player.distanceTo(mob) <= FLAME_AT) {
                            var way = mob.getPos().subtract(player.getPos()).multiply(1, 0, 1).normalize().multiply(1.5);
                            var at = BlockPos.ofFloored(player.getPos().add(way));
                            if (!at.equals(player.getBlockPos()) && player.getServerWorld().isAir(at)) {
                                player.getServerWorld().setBlockState(at, Blocks.FIRE.getDefaultState());
                                flame[0] = true;
                            }
                        }
                        long fights = lines.stream().filter(l -> l.startsWith(name + " fight starts with ")).count();
                        String end = kind == Case.LAVA ? lava[0] > 0 ? "In the lava" : died ? "Died" : t < WATCHED ? null : fights == 0 ? "NOT TESTED: no fight" : ""
                                : died ? "Died" : longest[0] > IN_IT ? "Stood in the fire" : !mob.isAlive() ? flame[0] ? "" : "NOT TESTED: no flame set" : t >= KILLED_IN ? "The foe alive" : null;
                        if (end == null) throw new GameTestException("Watching: " + t);
                        String told = String.format(Locale.ROOT, "%d ticks; fights %d; health lost %.1f, to fire %.1f; most cuts in a spell %d; flames at its feet %d, longest in one %d; nearest %.1f; the foe %s; flame %s", t, fights, lost[0], burnt[0], most[0], sets[0], longest[0], nearest[0], mob.isAlive() ? "alive" : "dead", flame[0]);
                        KindredMod.LOGGER.info("Flame-between fixture ({}): {}; {}", name, end.isEmpty() ? "PASS" : "FAIL " + end, told);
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
