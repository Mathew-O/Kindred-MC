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
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: a badly hurt AI player with nothing to eat waits behind its own blocks for a blaze to go. The blaze has lost track of it, drifts round the
 * corner, notices it and strikes. The player had its shield up as it waited, and lives.
 *
 * Technical: F-25c6i3k. Five CI deaths of Blazestarve ({@link NativeBlazeHurtGameTests}, NO FOOD) and nine of 122 local plays went so: one blow at arm's length,
 * 2 to 16 ticks after the blaze came in sight, the shield in the off hand and never up. The start is Blazestarve's: its hall, its stock, {@link NativeBlazeHurtGameTests#HURT}
 * health, nothing to eat, a blaze ten off, and the blocks the player puts up by itself. STAGED, once it has waited {@value #RESTED} ticks with no blaze in sight, about when a blaze forgets it: the blaze is
 * set at the block's far corner with its mind off (no AI) and moved {@value #DRIFT} a tick past the corner, the way and the pace it drifted in those plays, till it is beside the player. So many
 * ticks after it comes in the player's sight it has its mind again, the player for its target and its blow ready.
 * <ul>
 *   <li><b>EIGHT</b> ticks from sight to notice, near the middle of the nine: the bar.</li>
 *   <li><b>THREE</b>, less than a shield takes to guard: told beside it.</li>
 *   <li><b>NO SHIELD</b>: EIGHT with none in its hand, told: nothing changes for it.</li>
 *   <li><b>WALKS ON</b>, a guard: five ticks after the blow, taken or caught (STAGED: its health set to {@value #WELL} as the blaze is set, so that it lives through one, and back to badly
 *   hurt here), the blaze is {@value #OFF_AGAIN} off, alight, its mind off, and a wall of bedrock stands so that the cell two steps south is out of its sight. Passes when, within {@value #WALKS} ticks, it is out of the
 *   blaze's sight more than a block from where it stood, or behind a block of its own.</li>
 * </ul>
 * Passes when the player is alive {@value #AFTER} ticks on. A STAGING ERROR, which fails, when it dies or never waits before the blaze is set.
 */
public final class NativeBlazeUponGameTests implements FabricGameTest {
    static final int RESTED = 60, AFTER = 400, STAGE_BY = 400;
    static final double DRIFT = 0.11;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUponEight", tickLimit = 3400)
    public void aBlazeDriftsRoundItsCoverAndStrikesEightTicksOnTheShieldIsUp(TestContext context) { run(context, "Uponeight", 8); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUponThree", tickLimit = 3400)
    public void aBlazeDriftsRoundItsCoverAndStrikesThreeTicksOnTheShieldIsUp(TestContext context) { run(context, "Uponthree", 3); }

    public void withNoShieldNothingChangesForIt(TestContext context) { run(context, "Uponbare", 8); }

    public void theBlazeTwelveOffAndAlightItWalksOnToACellOutOfItsSight(TestContext context) { run(context, "Uponwalks", 8); }

    static final int WELL = 12, OFF_AGAIN = 12, WALKS = 100;

    /** WALKS ON: the blaze struck, then {@value #OFF_AGAIN} off east, alight, its mind off; a wall three high south of the player's cover, two steps off. */
    private static void farOff(BlazeEntity blaze, net.minecraft.server.network.ServerPlayerEntity player, BlockPos p) {
        var world = player.getServerWorld();
        for (int dy = 0; dy <= 2; dy++) for (int dz = 2; dz <= 4; dz++) world.setBlockState(p.add(2, dy, dz), net.minecraft.block.Blocks.BEDROCK.getDefaultState());
        blaze.setAiDisabled(true);
        blaze.setTarget(player);
        blaze.refreshPositionAndAngles(p.getX() + 0.5 + OFF_AGAIN, p.getY() + 2, p.getZ() - 1.5, 90, 0);
        try {
            var fire = BlazeEntity.class.getDeclaredMethod("setFireActive", boolean.class);
            fire.setAccessible(true);
            fire.invoke(blaze, true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Per player under trace: its last 30 ticks, one letter each (G guarding, r raised less than five, d down), and what it does. */
    static final java.util.Map<String, StringBuilder> TRACE = new java.util.concurrent.ConcurrentHashMap<>();
    static final java.util.Map<String, java.util.function.Supplier<String>> DOES = new java.util.concurrent.ConcurrentHashMap<>();
    static {
        // At the very hit, before the game asks the shield.
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof net.minecraft.server.network.ServerPlayerEntity player && TRACE.containsKey(player.getName().getString())) told(player, source, amount);
            return true;
        });
    }

    private static void told(net.minecraft.server.network.ServerPlayerEntity player, net.minecraft.entity.damage.DamageSource source, float amount) {
        String name = player.getName().getString();
        Vec3d from = source.getPosition();
        double angle = -1, off = -1;
        if (from != null) {
            Vec3d to = new Vec3d(from.x - player.getX(), 0, from.z - player.getZ()), look = player.getRotationVector(0, player.getHeadYaw());
            off = to.length();
            angle = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, to.normalize().dotProduct(look)))));
        }
        double by = source.getAttacker() == null ? -1 : source.getAttacker().distanceTo(player);
        double wide = source.getAttacker() == null ? -1 : Math.abs(net.minecraft.util.math.MathHelper.wrapDegrees(CoverGuardSkill.toward(player, source.getAttacker().getPos()) - player.getHeadYaw()));
        boolean up = player.isUsingItem() && player.getActiveItem().isOf(Items.SHIELD);
        KindredMod.LOGGER.info(String.format(Locale.ROOT, "XTR %s hit %s %.1f health %.1f tick %d: shield %s, up for %d, guarding %s, source %.0f degrees off its look at %.2f, shooter %.0f degrees at %.1f, invulnerable %d, swing %s, last ticks %s, does %s",
                name, source.getName(), amount, player.getHealth(), player.age, up ? "UP" : "DOWN", up ? player.getItemUseTime() : -1, player.isBlocking(), angle, off, wide, by, player.timeUntilRegen,
                player.handSwinging, TRACE.get(name), DOES.get(name).get()));
    }

    private static void run(TestContext context, String name, int notices) {
        boolean walks = name.equals("Uponwalks"), bare = name.equals("Uponbare");
        long[] offAt = {-1}, blow = {-1};
        Vec3d[] stood = {null};
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        BlockPos[] p = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, at = {-1}, seenAt = {-1}, struckAt = {-1};
        int[] rested = {0}, guarded = {0};
        double[] seenOff = {0};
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
                    NativeBlazeHurtGameTests.hall(nether, p[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = p[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeHurtGameTests.hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos by = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(by.getX() + 0.5, by.getY(), by.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    if (!bare) player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall");
                    NativeBlazeHurtGameTests.hall(nether, p[0], true);
                    NativeBlazeHurtGameTests.clearDrops(nether, p[0]);
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(NativeBlazeHurtGameTests.HURT);
                    player.getHungerManager().setFoodLevel(NativeBlazeHurtGameTests.FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(p[0].getX() + 0.5 + NativeBlazeHurtGameTests.OFF, p[0].getY() + 3, p[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player);
                    blaze[0] = mob;
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (verdict[0] == null) {
                        long t = context.getTick() - (at[0] < 0 ? set[0] : at[0]);
                        boolean died = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        boolean sees = !died && player.canSee(blaze[0]);
                        String doing = f.runtime.nativeSkillForTest(f.id);
                        if (at[0] < 0) {
                            rested[0] = !died && !sees && player.isOnGround() && doing.startsWith("native_wait") ? rested[0] + 1 : 0;
                            if (died || t > STAGE_BY) verdict[0] = "STAGING ERROR: " + (died ? "died" : "never at rest") + " " + t;
                            else if (rested[0] >= RESTED) {
                                if (walks) player.setHealth(WELL);
                                // Forgotten its target, dark, at the block's far corner.
                                blaze[0].setTarget(null);
                                blaze[0].setAiDisabled(true);
                                strikes(blaze[0]);
                                blaze[0].refreshPositionAndAngles(player.getX() + 1.7, player.getY(), player.getZ() + 1, 90, 0);
                                at[0] = context.getTick();
                                KindredMod.LOGGER.info("Blaze-upon fixture ({}): the blaze set {} ticks in, in sight {}, {} health", name, t, player.canSee(blaze[0]), player.getHealth());
                            }
                            throw new GameTestException("Before the blaze: " + t + " " + doing);
                        }
                        if (player.isBlocking()) guarded[0]++;
                        var trace = TRACE.computeIfAbsent(name, n -> new StringBuilder());
                        DOES.put(name, () -> f.runtime.nativeSkillForTest(f.id) + " | " + f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress());
                        trace.append(player.isBlocking() ? 'G' : player.isUsingItem() && player.getActiveItem().isOf(Items.SHIELD) ? 'r' : 'd');
                        if (trace.length() > 30) trace.deleteCharAt(0);
                        if (sees && seenAt[0] < 0) { seenAt[0] = t; seenOff[0] = player.distanceTo(blaze[0]); }
                        if (struckAt[0] < 0 && player.hurtTime > 0) struckAt[0] = t;
                        if (blaze[0].isAiDisabled()) {
                            if (blaze[0].getX() > player.getX() + 0.2) blaze[0].refreshPositionAndAngles(blaze[0].getX() - DRIFT, player.getY(), blaze[0].getZ(), 90, 0);
                            if (seenAt[0] >= 0 && t - seenAt[0] >= notices) {
                                blaze[0].setAiDisabled(false);
                                blaze[0].setTarget(player);
                            }
                        }
                        if (walks && !died) {
                            if (blow[0] < 0 && player.getAttacker() == blaze[0]) blow[0] = t;
                            // A few ticks on, so that the player has taken note of the blow, caught or not.
                            if (offAt[0] < 0 && blow[0] >= 0 && t - blow[0] >= 5) {
                                farOff(blaze[0], player, p[0]);
                                // As hurt on both sides from here, whether the blow was caught or not.
                                player.setHealth(NativeBlazeHurtGameTests.HURT);
                                player.extinguish();
                                offAt[0] = t;
                                stood[0] = player.getPos();
                            } else if (offAt[0] >= 0) {
                                boolean hidden = !player.canSee(blaze[0]) && player.isOnGround();
                                if (hidden && t - offAt[0] > 5 || t - offAt[0] > WALKS) {
                                    String told = String.format(Locale.ROOT, "%s %d ticks after the blaze was far off, %.1f from where it stood, shield up %d ticks, health %.1f", hidden ? "out of its sight" : "still in its sight",
                                            t - offAt[0], player.getPos().distanceTo(stood[0]), guarded[0], player.getHealth());
                                    KindredMod.LOGGER.info("Blaze-upon fixture ({}): {}; {}", name, hidden ? "PASS" : "FAIL", told);
                                    verdict[0] = hidden ? "" : told;
                                }
                            }
                        }
                        if (verdict[0] == null && !died && t < AFTER) throw new GameTestException("Watching: " + t + " " + doing);
                        if (verdict[0] == null) {
                        String told = String.format(Locale.ROOT, "%s%d ticks after the blaze was set; it came in sight at %d, %.1f off; first hurt at %d; shield up %d ticks; health %.1f; the blaze %s; %s", died ? "Died, " : "", t,
                                seenAt[0], seenOff[0], struckAt[0], guarded[0], player.getHealth(), blaze[0].isAlive() ? "alive" : "dead",
                                lines.stream().filter(l -> l.startsWith(name + " died at ")).findFirst().map(l -> l.replaceFirst("^.*?: ", "")).orElse(""));
                        KindredMod.LOGGER.info("Blaze-upon fixture ({}): {}; {}", name, died ? "FAIL" : "PASS", GameTestMessages.cap(told));
                        verdict[0] = died || walks ? GameTestMessages.cap(told) : "";
                        }
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Its blow ready, and dark (STAGED). */
    private static void strikes(BlazeEntity blaze) {
        try {
            var goals = net.minecraft.entity.mob.MobEntity.class.getDeclaredField("goalSelector");
            goals.setAccessible(true);
            for (var each : ((net.minecraft.entity.ai.goal.GoalSelector) goals.get(blaze)).getGoals()) {
                if (!each.getGoal().getClass().getSimpleName().equals("ShootFireballGoal")) continue;
                if (each.isRunning()) each.stop();
                var field = each.getGoal().getClass().getDeclaredField("fireballCooldown");
                field.setAccessible(true);
                field.setInt(each.getGoal(), 0);
                return;
            }
            throw new IllegalStateException("No fire goal");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
