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

public final class NativeBlazeUponGameTests implements FabricGameTest {
    static final int RESTED = 20, AFTER = 200, STAGE_BY = 400;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUpona", tickLimit = 3400)
    public void a(TestContext context) { run(context, "Upona", 1.4, 0, 1.0); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUponb", tickLimit = 3400)
    public void b(TestContext context) { run(context, "Uponb", 1.4, 0, 1.0); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUponc", tickLimit = 3400)
    public void c(TestContext context) { run(context, "Uponc", 1.4, 0, 1.0); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUpond", tickLimit = 3400)
    public void d(TestContext context) { run(context, "Upond", 1.4, 0, 1.0); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUpone", tickLimit = 3400)
    public void e(TestContext context) { run(context, "Upone", 1.4, 0, 1.0); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUponf", tickLimit = 3400)
    public void f(TestContext context) { run(context, "Uponf", 1.4, 0, 1.0); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUpong", tickLimit = 3400)
    public void g(TestContext context) { run(context, "Upong", 1.4, 0, 1.0); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUponh", tickLimit = 3400)
    public void h(TestContext context) { run(context, "Uponh", 1.4, 0, 1.0); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUponi", tickLimit = 3400)
    public void i(TestContext context) { run(context, "Uponi", 1.4, 0, 1.0); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeUponj", tickLimit = 3400)
    public void j(TestContext context) { run(context, "Uponj", 1.4, 0, 1.0); }

    private static void run(TestContext context, String name, double east, double up, double south) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        BlockPos[] p = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, at = {-1}, seenAt = {-1}, struckAt = {-1};
        int[] rested = {0}, guarded = {0};
        double[] seenOff = {0};
        int[] spell = {0}, near = {0}, spellAt = {0}, nearAt = {0};
        java.util.ArrayDeque<String> last = new java.util.ArrayDeque<>();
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
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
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
                                blaze[0].refreshPositionAndAngles(player.getX() + east, player.getY() + up, player.getZ() + south, 90, 0);
                                blaze[0].setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                                blaze[0].setTarget(player);
                                at[0] = context.getTick();
                                var cells = new StringBuilder();
                                for (BlockPos c : BlockPos.iterate(player.getBlockPos().add(-1, 0, -1), player.getBlockPos().add(1, 2, 1)))
                                    if (!player.getServerWorld().getBlockState(c).isAir()) cells.append(c.subtract(player.getBlockPos()).toShortString()).append("; ");
                                KindredMod.LOGGER.info("UPON {}: set {} ticks in, seen {}, its blocks {}", name, t, player.canSee(blaze[0]), cells);
                            }
                            throw new GameTestException("Before the blaze: " + t + " " + doing);
                        }
                        if (player.isBlocking()) guarded[0]++;
                        if (sees && seenAt[0] < 0) { seenAt[0] = t; seenOff[0] = player.distanceTo(blaze[0]); }
                        if (struckAt[0] < 0 && player.hurtTime > 0) struckAt[0] = t;
                        if (struckAt[0] < 0 || struckAt[0] == t) {
                            spell[0] = sees ? spell[0] + 1 : 0;
                            near[0] = sees && player.distanceTo(blaze[0]) <= 2.4 ? near[0] + 1 : 0;
                            if (sees) { spellAt[0] = spell[0]; nearAt[0] = near[0]; }
                        }
                        last.add(inner(blaze[0]) + String.format(Locale.ROOT, "t%d %.2f (%.1f %.1f %.1f) %s%s %s h%.1f", t, player.distanceTo(blaze[0]), blaze[0].getX() - player.getX(), blaze[0].getY() - player.getY(), blaze[0].getZ() - player.getZ(), sees ? "SEEN" : "-", blaze[0].isOnFire() ? " lit" : "", doing.substring(0, Math.min(40, doing.length())), player.getHealth()));
                        if (last.size() > 30) last.removeFirst();
                        if (!died && t < AFTER) throw new GameTestException("Watching: " + t + " " + doing);
                        String told = String.format(Locale.ROOT, "%s %d ticks after; first seen at %d, %.1f off; first struck at %d; shield up %d ticks; health %.1f; blaze %s", died ? "DIED (in sight " + spellAt[0] + " ticks, within 2.4 " + nearAt[0] + ")" : "LIVED", t, seenAt[0], seenOff[0], struckAt[0],
                                guarded[0], player.getHealth(), blaze[0].isAlive() ? "alive" : "dead");
                        KindredMod.LOGGER.info("UPON {} END {}", name, told);
                        if (died) KindredMod.LOGGER.info("UPON {} LAST {}", name, String.join(" | ", last));
                        verdict[0] = died ? told : "";
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void justLostIt(BlazeEntity blaze) {
        try {
            var goals = net.minecraft.entity.mob.MobEntity.class.getDeclaredField("goalSelector");
            goals.setAccessible(true);
            for (var each : ((net.minecraft.entity.ai.goal.GoalSelector) goals.get(blaze)).getGoals()) {
                var goal = each.getGoal();
                if (!goal.getClass().getSimpleName().equals("ShootFireballGoal")) continue;
                each.start();
                for (var set : java.util.Map.of("fireballsFired", 0, "fireballCooldown", 0, "targetNotVisibleTicks", 0).entrySet()) {
                    var field = goal.getClass().getDeclaredField(set.getKey());
                    field.setAccessible(true);
                    field.setInt(goal, set.getValue());
                }
                var fire = BlazeEntity.class.getDeclaredMethod("setFireActive", boolean.class);
                fire.setAccessible(true);
                fire.invoke(blaze, false);
                return;
            }
            throw new IllegalStateException("No fire goal");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String inner(BlazeEntity blaze) {
        try {
            var goals = net.minecraft.entity.mob.MobEntity.class.getDeclaredField("goalSelector");
            goals.setAccessible(true);
            for (var each : ((net.minecraft.entity.ai.goal.GoalSelector) goals.get(blaze)).getGoals()) {
                var goal = each.getGoal();
                if (!goal.getClass().getSimpleName().equals("ShootFireballGoal")) continue;
                var out = new StringBuilder("[" + (blaze.getTarget() == null ? "no target" : "target") + (each.isRunning() ? " on" : " off"));
                for (var n : List.of("fireballsFired", "fireballCooldown", "targetNotVisibleTicks")) {
                    var field = goal.getClass().getDeclaredField(n);
                    field.setAccessible(true);
                    out.append(' ').append(field.getInt(goal));
                }
                return out.append(blaze.getMoveControl().isMoving() ? " moving" : "").append("] ").toString();
            }
            return "";
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
