package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a player after ender pearls finishes the enderman it fights: it walks up to one too far off to fight
 * before fighting it, and it does not look the enderman in the eye as it strikes, which makes an enderman blink away.
 *
 * Technical: F-25c6i11. FAR: the plan sees an enderman in a box 24 each way, the fight ends at once past 24 in a straight
 * line, so one off toward the box's corner is asked for and broken off three times in a second (e40c12r 606 Echo, e40c13 303
 * Kindred and 606 Echo). EYES: a blow is aimed at its eyes, and vanilla's enderman, stared at from within four blocks by the
 * player it is after, blinks up to 32 away ({@code EndermanEntity.TeleportTowardsPlayerGoal}).
 *
 * STAGED, as {@link NativeHurtPearlGameTests}: raised 105 above the test's floor, a closed box of barrier round a floor of
 * grass, a lit portal of its own inside handed over; six rods and no pearl, so the trip is after pearls; an iron sword, iron
 * armour, bread, full health and food; at night, so no daylight moves the enderman. FAR's stands at (19, 19), 26.9 off, its
 * AI off. EYES's is six off, its AI on. Every block set is put back as the case ends.
 */
public final class NativeEndermanFightGameTests implements FabricGameTest {
    /** Half the inside of the box, each way across. */
    static final int REACH = 22;
    /** Ticks from the goal within which the far enderman is struck, and the near one killed. */
    static final int BOUND = 1000;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "endermanFar", tickLimit = 2600)
    public void anEndermanSeenBeyondTheFightsReachIsClosedOnThenFought(TestContext context) {
        run(context, "Farsight", 19, 19, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "endermanEyes", tickLimit = 2600)
    public void anEndermanFoughtIsNotLookedInTheEyeAndDoesNotBlinkAway(TestContext context) {
        run(context, "Downcast", 6, 0, true);
    }

    private static void run(TestContext context, String name, int east, int south, boolean alive) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var brokeOff = new AtomicInteger();
        watch(context, name, brokeOff);
        BlockPos[] origin = new BlockPos[1];
        EndermanEntity[] mob = new EndermanEntity[1];
        Vec3d[] was = new Vec3d[1];
        boolean[] said = {false};
        int[] ticks = {-1}, blinks = {0}, stared = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = REACH + 1;
                    FixtureGround.keep(context, o.add(-r - 1, -3, -r - 1), o.add(r + 1, 9, r + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 8, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean face = y == -2 || y == 8 || Math.abs(x) == r || Math.abs(z) == r;
                        world.setBlockState(cell, face ? Blocks.BARRIER.getDefaultState()
                                : y == -1 ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.AIR.getDefaultState());
                    }
                    BlockPos frame = o.add(-20, -1, -20);
                    NativeHurtPearlGameTests.litFrame(world, frame);
                    world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, new net.minecraft.util.math.Box(o).expand(r + 32), e -> true)
                            .forEach(net.minecraft.entity.mob.MobEntity::discard);
                    world.setTimeOfDay(18000);
                    var enderman = EntityType.ENDERMAN.create(world);
                    context.assertTrue(enderman != null, "An enderman");
                    enderman.refreshPositionAndAngles(o.getX() + 0.5 + east, o.getY(), o.getZ() + 0.5 + south, 90, 0);
                    enderman.setAiDisabled(!alive);
                    enderman.setPersistent();
                    world.spawnEntity(enderman);
                    mob[0] = enderman;
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(3, new ItemStack(Items.BREAD, 16));
                    inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(5, new ItemStack(Items.BLAZE_ROD, 6));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its box"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    ticks[0] = 0;
                    was[0] = mob[0].getPos();
                    context.runAtEveryTick(() -> {
                        if (ticks[0] < 0 || f.player() == null || !mob[0].isAlive()) return;
                        ticks[0]++;
                        context.getWorld().setTimeOfDay(18000);
                        // Further in a tick than it can walk: a blink.
                        if (mob[0].getPos().distanceTo(was[0]) > 2) blinks[0]++;
                        was[0] = mob[0].getPos();
                        if (staring(f.player(), mob[0]) && f.player().squaredDistanceTo(mob[0]) < 16) stared[0]++;
                    });
                })
                .createAndAdd(() -> {
                    boolean done = alive ? !mob[0].isAlive() : mob[0].getHealth() < mob[0].getMaxHealth();
                    context.assertTrue(done || ticks[0] > BOUND, "Fighting: " + ticks[0] + " ticks");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (!said[0]) KindredMod.LOGGER.info("Enderman fight ({}): {} ticks, {} fight(s) broke off, {} blink(s), looked in the eye within four {} ticks, its health {}, the player's {} - {}",
                            name, ticks[0], brokeOff.get(), blinks[0], stared[0], mob[0].getHealth(),
                            player == null ? "gone" : String.format(Locale.ROOT, "%.1f", player.getHealth()),
                            f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    said[0] = true;
                    context.assertTrue(player != null && player.isAlive(), "Alive");
                    context.assertTrue(brokeOff.get() == 0, "No fight broke off: " + brokeOff.get());
                    if (alive) {
                        context.assertTrue(blinks[0] == 0, "It never blinked away: " + blinks[0]);
                        context.assertTrue(!mob[0].isAlive(), "Killed within " + BOUND + " ticks, its health " + mob[0].getHealth());
                    } else {
                        context.assertTrue(mob[0].getHealth() < mob[0].getMaxHealth(), "Struck within " + BOUND + " ticks");
                    }
                    if (mob[0].isAlive()) mob[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Vanilla's own test of a player looking an enderman in the eye ({@code EndermanEntity.isPlayerStaring}), which is not public. */
    static boolean staring(net.minecraft.server.network.ServerPlayerEntity player, EndermanEntity mob) {
        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d to = new Vec3d(mob.getX() - player.getX(), mob.getEyeY() - player.getEyeY(), mob.getZ() - player.getZ());
        return look.dotProduct(to.normalize()) > 1.0 - 0.025 / to.length() && player.canSee(mob);
    }

    /** {@code name}'s fights that broke off, as logged, until the case ends. */
    private static void watch(TestContext context, String name, AtomicInteger count) {
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("endermanFight-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                if (event.getMessage().getFormattedMessage().startsWith(name + " native_fight BLOCKED: The fight broke off")) count.incrementAndGet();
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
    }
}
