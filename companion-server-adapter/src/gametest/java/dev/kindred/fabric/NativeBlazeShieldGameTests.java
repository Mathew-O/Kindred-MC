package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: a badly hurt AI player with a shield, a blaze come round its own blocks and nowhere else to hide, puts the shield up
 * against the blaze's fire and lives.
 *
 * Technical: F-25c6i3k. In all four of Blazestarve's CI deaths and all six of NETHER LAVA's Blazestruck the blaze came round the
 * player's own blocks to three or four off, and a new block was too slow. STAGED, in {@link NativeBlazeHurtGameTests}' hall, come to
 * by the player's own End goal, stocked as there (a stone sword, 64 cobblestone, a shield), health {@value #HURT}, food
 * {@link NativeBlazeHurtGameTests#FOOD}, the portal taken away, a passage's roof {@value #HIGH} up (as in F-25c4fh's, so the blaze stays about the player's own height), a blaze {@link NativeBlazeHurtGameTests#OFF} east and one up, its AI on.
 * <ul>
 *   <li><b>STRUCK</b>: with 16 bread. Once it has rested {@value #RESTED} ticks out of the blaze's sight, a blaze lit {@value #LIT} ticks ago is set a block and
 *   a half behind it and strikes it once for six from 9.8, so to 3.8 (STAGED: the blow is dealt by the case; after F-25c4fh's case).</li>
 *   <li><b>BOTH SIDES</b>: as STRUCK with no blow, a second blaze set four off on the player's other side as the first is set four off behind it.</li>
 *   <li><b>WORN</b>: as STRUCK with no blow and the blaze four off, the shield with {@value #LEFT} points left, which two shots break.</li>
 *   <li><b>BROKEN OFF</b>: no block to put up, in the open at once, the blaze {@value #FAR} off, so that its fireball flies 20 ticks, and lit. As it goes dark, its
 *   third fireball still coming and the first two taken away, a zombie stands beside the player for a moment, so that its hold is broken off and begun again. Passes
 *   when that was so and it lost no health up to {@value #LANDS} ticks after.</li>
 *   <li><b>DARK UPON IT</b>: at once shut in two cells with a dark blaze in the other that is after no one, no block and no bread; {@value #FIRST_BLOW} ticks
 *   on it is after the player, and strikes.</li>
 *   <li><b>FAR OFF</b>: no block to put up, a lit blaze {@value #FAR_OFF} off down a passage. Passes when, 90 ticks on, it lost no health and its hold was begun
 *   once.</li>
 * </ul>
 * BOTH SIDES and WORN begin at 6.8 health and full food. Each passes when the player is alive {@value #AFTER} ticks on. A death not by a blaze or its fire is told as such, and fails too. A
 * STAGING ERROR, which fails, when it dies or never rests before the blaze is set.
 */
public final class NativeBlazeShieldGameTests implements FabricGameTest {
    static final int HURT = 5, RESTED = 20, AFTER = 400, STAGE_BY = 900, LEFT = 8, HIGH = 4, LIT = 40, LANDS = 30, FAR = 15, FAR_OFF = 28, FIRST_BLOW = 40;

    enum Case { STRUCK, BOTH_SIDES, WORN, BROKEN_OFF, DARK_UPON, FAR_OFF }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeShieldStruck", tickLimit = 3800)
    public void struckBehindItsBlocksItPutsItsShieldUpAndLives(TestContext context) { run(context, "Blazeshield", Case.STRUCK); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeShieldTwo", tickLimit = 3800)
    public void withABlazeOnEitherSideItLivesAsOftenAsBefore(TestContext context) { run(context, "Blazeboth", Case.BOTH_SIDES); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeShieldWorn", tickLimit = 3800)
    public void withAShieldAllButBrokenItLives(TestContext context) { run(context, "Blazeworn", Case.WORN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeShieldAgain", tickLimit = 3800)
    public void itsHoldBrokenOffWithTheLastFireballInTheAirTheShieldIsUpForIt(TestContext context) { run(context, "Blazeagain", Case.BROKEN_OFF); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeShieldDark", tickLimit = 3800)
    public void corneredByADarkBlazeWithNoBlockTheShieldStaysUp(TestContext context) { run(context, "Blazedark", Case.DARK_UPON); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeShieldFar", tickLimit = 3800)
    public void aLitBlazeTwentyEightOffItHoldsItsShieldUpInOneGo(TestContext context) { run(context, "Blazefar", Case.FAR_OFF); }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        BlockPos[] p = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[2];
        long[] set = {-1}, at = {-1}, darkAt = {-1};
        net.minecraft.entity.mob.ZombieEntity[] zombie = {null};
        int[] rested = {0}, guarded = {0}, seen = {0}, ate = {0};
        float[] least = {20};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    FixtureGround.keep(context, nether, p[0].add(-NativeBlazeHurtGameTests.WEST - 1, -4, -NativeBlazeHurtGameTests.SIDE - 1),
                            p[0].add(NativeBlazeHurtGameTests.EAST + 1, NativeBlazeHurtGameTests.ROOF + 1, NativeBlazeHurtGameTests.SIDE + 1));
                    if (kind == Case.FAR_OFF) {
                        FixtureGround.keep(context, nether, p[0].add(NativeBlazeHurtGameTests.EAST, -2, -3), p[0].add(FAR_OFF + 4, HIGH + 2, 3));
                        long far = p[0].getX() + FAR_OFF + 4;
                        for (int cx = p[0].getX() >> 4; cx <= far >> 4; cx++) for (int cz = (p[0].getZ() - 3) >> 4; cz <= (p[0].getZ() + 3) >> 4; cz++) {
                            nether.setChunkForced(cx, cz, true);
                            int x = cx, z = cz;
                            FixtureGround.whenDone(context, () -> nether.setChunkForced(x, z, false));
                        }
                    }
                    NativeBlazeHurtGameTests.hall(nether, p[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = p[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeHurtGameTests.hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos by = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(by.getX() + 0.5, by.getY(), by.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    var shield = new ItemStack(Items.SHIELD);
                    if (kind == Case.WORN) shield.setDamage(shield.getMaxDamage() - LEFT);
                    player.equipStack(EquipmentSlot.OFFHAND, shield);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + p[0]);
                    NativeBlazeHurtGameTests.hall(nether, p[0], true);
                    NativeBlazeHurtGameTests.clearDrops(nether, p[0]);
                    lid(nether, p[0]);
                    if (kind == Case.DARK_UPON) niche(nether, p[0]);
                    if (kind == Case.FAR_OFF) passage(nether, p[0]);
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(NativeBlazeHurtGameTests.FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    blaze[0] = put(nether, player, p[0].getX() + 0.5 + (kind == Case.BROKEN_OFF ? FAR : kind == Case.FAR_OFF ? FAR_OFF : kind == Case.DARK_UPON ? 1.1 : NativeBlazeHurtGameTests.OFF), p[0].getY() + (kind == Case.DARK_UPON ? 0 : 1), p[0].getZ() + 0.5);
                    lines.clear();
                    set[0] = context.getTick();
                    if (kind == Case.BROKEN_OFF || kind == Case.DARK_UPON || kind == Case.FAR_OFF) {
                        player.getInventory().remove(stack -> stack.isOf(Items.COBBLESTONE) || kind == Case.DARK_UPON && stack.isOf(Items.BREAD), 128, player.playerScreenHandler.getCraftingInput());
                        if (kind == Case.DARK_UPON) {
                            // Dark, the player lost to it: it strikes at nothing yet.
                            blaze[0].setTarget(null);
                            blaze[0].setAiDisabled(true);
                        }
                        else lit(blaze[0], LIT);
                        at[0] = set[0];
                        least[0] = HURT;
                    }
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (verdict[0] == null) {
                        long t = context.getTick() - (at[0] < 0 ? set[0] : at[0]);
                        String death = lines.stream().filter(l -> l.startsWith(name + " died at ")).findFirst().orElse(null);
                        boolean died = death != null || player.isDead() || player.getHealth() <= 0;
                        String doing = f.runtime.nativeSkillForTest(f.id);
                        if (at[0] < 0) {
                            rested[0] = !died && !blaze[0].canSee(player) && player.isOnGround() && doing.startsWith("native_wait") ? rested[0] + 1 : 0;
                            if (died || t > STAGE_BY || !blaze[0].isAlive()) verdict[0] = "STAGING ERROR: " + (died ? "died" : "never at rest behind its blocks") + " before the blaze was set, " + t + " ticks in";
                            else if (rested[0] >= RESTED) {
                                // The blaze, lit {@value #LIT} ticks ago, whatever its fire was at: both sides of a count then meet the same fire.
                                double near = kind == Case.STRUCK ? 1.5 : 4;
                                // The same one: a fresh one would be a second blaze to the player, which has seen the first.
                                blaze[0].refreshPositionAndAngles(player.getX() - near, player.getY(), player.getZ(), -90, 0);
                                blaze[0].setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                                blaze[0].setTarget(player);
                                lit(blaze[0], LIT);
                                if (kind == Case.BOTH_SIDES) {
                                    blaze[1] = put(player.getServerWorld(), player, player.getX() + near, player.getY() + 2, player.getZ() + 1);
                                    lit(blaze[1], LIT);
                                }
                                // The same health and food on both sides: how long it had rested by then is not the case's question.
                                player.setHealth(6.8f);
                                player.getHungerManager().setFoodLevel(20);
                                if (kind == Case.STRUCK) {
                                    player.setHealth(9.8f);
                                    player.timeUntilRegen = 0;
                                    player.damage(player.getDamageSources().mobAttack(blaze[0]), 6);
                                }
                                at[0] = context.getTick();
                                KindredMod.LOGGER.info("Blaze-shield fixture ({}): the blaze set {} ticks in, {} health", name, t, player.getHealth());
                            }
                            throw new GameTestException("Before the blaze: " + t + " " + doing);
                        }
                        least[0] = Math.min(least[0], player.getHealth());
                        if (player.isBlocking()) guarded[0]++;
                        if (blaze[0].isAlive() && blaze[0].canSee(player) || blaze[1] != null && blaze[1].isAlive() && blaze[1].canSee(player)) seen[0]++;
                        if (player.isUsingItem() && player.getActiveItem().contains(net.minecraft.component.DataComponentTypes.FOOD)
                                && (blaze[0].isAlive() && blaze[0].canSee(player) || blaze[1] != null && blaze[1].isAlive() && blaze[1].canSee(player))) ate[0]++;
                        if (kind == Case.DARK_UPON && t == FIRST_BLOW) {
                            blaze[0].setAiDisabled(false);
                            blaze[0].setTarget(player);
                            fire(blaze[0], 0, 0, false);
                        }
                        if (kind == Case.BROKEN_OFF) {
                            // As the blaze goes dark, its third fireball six ticks out: a zombie beside the player for a moment, which breaks the hold off.
                            if (darkAt[0] < 0 && blaze[0].isAlive() && !blaze[0].isOnFire() && t > 60 - LIT) {
                                darkAt[0] = t;
                                // The first two taken out of the air: they land in the ticks no shield can be up again in.
                                player.getServerWorld().getEntitiesByClass(net.minecraft.entity.projectile.SmallFireballEntity.class, player.getBoundingBox().expand(24), e -> true).stream()
                                        .sorted(java.util.Comparator.comparingInt(e -> e.age)).skip(1).forEach(net.minecraft.entity.Entity::discard);
                                zombie[0] = new net.minecraft.entity.mob.ZombieEntity(EntityType.ZOMBIE, player.getServerWorld());
                                zombie[0].refreshPositionAndAngles(player.getX() - 1.2, player.getY(), player.getZ(), -90, 0);
                                zombie[0].setAiDisabled(true);
                                player.getServerWorld().spawnEntity(zombie[0]);
                                zombie[0].setTarget(player);
                            }
                            if (zombie[0] != null && !zombie[0].isRemoved() && lines.stream().anyMatch(l -> l.startsWith(name + " fight ends CANCELLED")) || darkAt[0] >= 0 && t - darkAt[0] > 2 && zombie[0] != null) zombie[0].discard();
                        }
                        if (!died && t < (kind == Case.FAR_OFF ? 90 : kind != Case.BROKEN_OFF ? AFTER : darkAt[0] < 0 ? 200 : darkAt[0] + LANDS)) throw new GameTestException("Watching: " + t + " " + doing);
                        boolean byBlaze = death != null && (death.contains("Blaze") || death.contains("burn") || death.contains("flames"));
                        String told = String.format(Locale.ROOT, "%s%d ticks after the blaze was set; health %.1f, least %.1f; shield up %d ticks, seen by a blaze %d, eating so %d, wear %d; bread %d; the blaze %s; %s",
                                died ? byBlaze ? "Died, " : "Died, not of the blaze, " : "", t, player.getHealth(), least[0], guarded[0], seen[0], ate[0], player.getOffHandStack().isOf(Items.SHIELD) ? player.getOffHandStack().getDamage() : -1,
                                player.getInventory().count(Items.BREAD), blaze[0].isAlive() ? "alive" : "dead", death == null ? "" : death.replaceFirst("^.*?: ", ""));
                        if (kind == Case.BROKEN_OFF && !died) {
                            boolean again = darkAt[0] >= 0 && lines.stream().filter(l -> l.startsWith(name + " fight starts with blaze")).count() > 1;
                            died = least[0] < HURT || !again;
                            told = (darkAt[0] < 0 ? "The blaze never went dark; " : !again ? "Its hold was not broken off and begun again; " : died ? "Hit; " : "") + told;
                        }
                        if (kind == Case.FAR_OFF && !died) {
                            long holds = lines.stream().filter(l -> l.startsWith(name + " fight starts with blaze")).count();
                            died = least[0] < HURT || holds != 1;
                            told = "holds begun " + holds + "; " + told;
                        }
                        KindredMod.LOGGER.info("Blaze-shield fixture ({}): {}; {}", name, died ? "FAIL" : "PASS", GameTestMessages.cap(told));
                        verdict[0] = died ? GameTestMessages.cap(told) : "";
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    for (var b : blaze) if (b != null && b.isAlive()) b.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Bedrock round the player's cell and the one east of it, where the blaze stands: no way off it, for either. */
    private static void niche(ServerWorld world, BlockPos p) {
        for (BlockPos at : BlockPos.iterate(p.add(-1, 0, -1), p.add(2, 2, 1))) {
            int dx = at.getX() - p.getX();
            world.setBlockState(at, dx < 0 || dx > 1 || at.getZ() != p.getZ() || at.getY() == p.getY() + 2 ? net.minecraft.block.Blocks.BEDROCK.getDefaultState() : net.minecraft.block.Blocks.AIR.getDefaultState());
        }
    }

    /** A passage on east from the hall, three wide, for a blaze {@value #FAR_OFF} off in plain sight. */
    private static void passage(ServerWorld world, BlockPos p) {
        for (BlockPos at : BlockPos.iterate(p.add(NativeBlazeHurtGameTests.EAST + 1, -1, -2), p.add(FAR_OFF + 3, HIGH, 2))) {
            int dx = at.getX() - p.getX(), dy = at.getY() - p.getY(), dz = Math.abs(at.getZ() - p.getZ());
            world.setBlockState(at, dy < 0 || dy == HIGH || dz == 2 || dx == FAR_OFF + 3 ? net.minecraft.block.Blocks.BEDROCK.getDefaultState() : net.minecraft.block.Blocks.AIR.getDefaultState());
        }
    }

    private static void lid(ServerWorld world, BlockPos p) {
        for (BlockPos at : BlockPos.iterate(p.add(-NativeBlazeHurtGameTests.WEST, HIGH, -NativeBlazeHurtGameTests.SIDE),
                p.add(NativeBlazeHurtGameTests.EAST, HIGH, NativeBlazeHurtGameTests.SIDE))) world.setBlockState(at, net.minecraft.block.Blocks.NETHER_BRICKS.getDefaultState());
    }

    /**
     * {@code blaze} as one that lit up {@code ago} ticks back: its fire's goal begun and its count that far on (STAGED). Left to light by
     * itself, how long it had burned hung on when the player had last been out of its sight, which the change itself alters.
     */
    private static void lit(BlazeEntity blaze, int ago) { fire(blaze, 1, BlazeGuard.WIND_UP - ago, true); }

    /** Its fire's goal begun, {@code fired} and {@code cooldown} its counts, lit or dark (STAGED). */
    private static void fire(BlazeEntity blaze, int fired, int cooldown, boolean aflame) {
        try {
            var goals = net.minecraft.entity.mob.MobEntity.class.getDeclaredField("goalSelector");
            goals.setAccessible(true);
            for (var each : ((net.minecraft.entity.ai.goal.GoalSelector) goals.get(blaze)).getGoals()) {
                var goal = each.getGoal();
                if (!goal.getClass().getSimpleName().equals("ShootFireballGoal")) continue;
                each.start();
                for (var set : java.util.Map.of("fireballsFired", fired, "fireballCooldown", cooldown).entrySet()) {
                    var field = goal.getClass().getDeclaredField(set.getKey());
                    field.setAccessible(true);
                    field.setInt(goal, set.getValue());
                }
                var fire = BlazeEntity.class.getDeclaredMethod("setFireActive", boolean.class);
                fire.setAccessible(true);
                fire.invoke(blaze, aflame);
                return;
            }
            throw new IllegalStateException("No fire goal");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static BlazeEntity put(ServerWorld world, net.minecraft.server.network.ServerPlayerEntity player, double x, double y, double z) {
        var mob = new BlazeEntity(EntityType.BLAZE, world);
        mob.refreshPositionAndAngles(x, y, z, 90, 0);
        mob.setPersistent();
        world.spawnEntity(mob);
        mob.setTarget(player);
        return mob;
    }
}
