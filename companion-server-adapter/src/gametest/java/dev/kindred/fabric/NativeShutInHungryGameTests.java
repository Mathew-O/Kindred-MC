package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a badly hurt player with nothing to eat, on its way up by day, shuts itself in from the zombie that comes for it, and goes
 * on up from behind its wall. With nothing after it, it climbs and does not wait.
 *
 * Technical: F-25c4gh. STAGED, after nine deaths of main-t74: four health, food 14, nothing to eat, no armour, a stone sword, 64 cobblestone,
 * easy, day. CLIMBER (606 Kindred 215385, 8675309 Sol 196182): at the top of its own stair in stone, {@value #COVER} under the
 * sky, the stair behind it leading down {@value #DOWN}; it has just come out in a dark cave, with a zombie {@value #OUT} off in it, after the player; a stone pickaxe. WALKER (31102026 Sol 174882): a level way one wide, its way in
 * leading out past the zombie, {@value #OFF} off; no pickaxe. NOBODY: CLIMBER with no zombie (live run 70, which waited sixteen minutes behind its
 * wall). ON IT: CLIMBER with the zombie beside it as it begins.
 */
public final class NativeShutInHungryGameTests implements FabricGameTest {
    static final int COVER = 10, DOWN = 8, OFF = 10, OUT = 7, WATCH = 1200, RISE = 3;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "shutInClimber", tickLimit = 2400)
    public void onItsOwnStairItShutsItselfInAndGoesOnUp(TestContext context) { run(context, "Climber", true, OUT); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "shutInWalker", tickLimit = 2400)
    public void onANarrowWayWithNoPickaxeItShutsItselfInAndLives(TestContext context) { run(context, "Walker", false, OFF); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "shutInNobody", tickLimit = 2400)
    public void withNothingAfterItItClimbsAndDoesNotWait(TestContext context) { run(context, "Nobody", true, 0); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "shutInOnIt", tickLimit = 2400)
    public void withTheZombieOnItItDoesAsBefore(TestContext context) { run(context, "Onit", true, 1); }

    private static void run(TestContext context, String name, boolean stair, int zombie) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = new BlockPos[1];
        MobEntity[] mob = {null};
        int[] joined = {0}, ticks = {-1}, died = {-1}, killed = {-1}, highest = {0};
        boolean[] told = {false};
        AtomicInteger shut = count(context, name);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                // The game lets nothing hurt a player for 60 ticks after it joins.
                .createAndAdd(() -> {
                    if (joined[0] == 0) joined[0] = context.getWorld().getServer().getTicks();
                    context.assertTrue(context.getWorld().getServer().getTicks() - joined[0] > 80, "Its joining shield over");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    FixtureGround.keep(context, o.add(-21, -DOWN - 4, -21), o.add(21, COVER + 6, 21));
                    for (BlockPos cell : BlockPos.iterate(o.add(-20, -DOWN - 3, -20), o.add(20, COVER + 5, 20)))
                        world.setBlockState(cell, (cell.getY() - o.getY() < COVER ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    List<BlockPos> way = new ArrayList<>();
                    // CLIMBER's stair goes down to the east, three high; WALKER's way is level, two high.
                    int far = stair ? DOWN : OFF + 2;
                    for (int i = far; i >= 0; i--) {
                        BlockPos cell = stair ? o.add(i, -i, 0) : o.add(i, 0, 0);
                        way.add(cell);
                        for (int y = 0; y < (stair ? 3 : 2); y++) world.setBlockState(cell.up(y), Blocks.AIR.getDefaultState());
                    }
                    // CLIMBER's cave is before it, WALKER's at its way's far end.
                    BlockPos end = way.getFirst();
                    for (BlockPos cell : stair ? BlockPos.iterate(o.add(-11, 0, -4), o.add(-1, 3, 4)) : BlockPos.iterate(end.add(1, 0, -3), end.add(6, 3, 3))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    world.getEntitiesByClass(MobEntity.class, new Box(o).expand(52), e -> true).forEach(MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var server = world.getServer();
                    var difficulty = world.getDifficulty();
                    FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
                    server.setDifficulty(net.minecraft.world.Difficulty.EASY, true);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, stair ? 90 : -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    if (stair) inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    inventory.selectedSlot = 0;
                    player.setHealth(4);
                    player.getHungerManager().setFoodLevel(14);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.campaignForTest(f.id).wayInForTest(o, way);
                    joined[0] = world.getServer().getTicks();
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && context.getWorld().getServer().getTicks() - joined[0] > 40, "On its way, the light settled"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    if (zombie > 0) {
                        mob[0] = EntityType.ZOMBIE.create(context.getWorld());
                        BlockPos at = origin[0].add(stair ? -zombie : zombie, 0, 0);
                        mob[0].refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, stair ? -90 : 90, 0);
                        mob[0].setBaby(false);
                        mob[0].setPersistent();
                        mob[0].equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                        context.getWorld().spawnEntity(mob[0]);
                        mob[0].setTarget(f.player());
                    }
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        if (told[0] || died[0] >= 0) return;
                        ticks[0]++;
                        var player = f.player();
                        if (player == null || !player.isAlive()) { died[0] = ticks[0]; return; }
                        context.getWorld().setTimeOfDay(1000);
                        highest[0] = Math.max(highest[0], player.getBlockY() - origin[0].getY());
                        if (killed[0] < 0 && mob[0] != null && !mob[0].isAlive()) killed[0] = ticks[0];
                    });
                })
                .createAndAdd(() -> context.assertTrue(died[0] >= 0 || ticks[0] > WATCH, "Watched: " + ticks[0]))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("SHUTIN {}: died at {}, {} up, the zombie killed at {}, {} hole-up step(s), health {}, {} ticks | {}", name, died[0], highest[0], killed[0], shut.get(),
                                died[0] >= 0 ? "0" : String.format(java.util.Locale.ROOT, "%.1f", f.player().getHealth()), ticks[0], f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    }
                    if (mob[0] != null) mob[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    // ON IT is told, and laid beside main's: a zombie on it at four health kills it as often as before.
                    context.assertTrue(died[0] < 0 || zombie == 1, name + ": died at " + died[0] + ", " + shut.get() + " hole-up step(s)");
                    if (stair && zombie != 1) context.assertTrue(highest[0] >= RISE, name + ": only " + highest[0] + " up in " + ticks[0] + " ticks");
                    if (zombie == 1) context.assertTrue(shut.get() == 0 || died[0] < 0, name + ": " + shut.get() + " hole-up step(s) with the zombie on it, died at " + died[0]);
                    if (zombie == 0) context.assertTrue(shut.get() == 0, name + ": " + shut.get() + " hole-up step(s) with nothing after it");
                })
                .completeIfSuccessful();
    }

    /** The hole-up steps {@code name} is given, from now till the test's end. */
    private static AtomicInteger count(TestContext context, String name) {
        AtomicInteger steps = new AtomicInteger();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("shutIn-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " goal at ") && line.contains(" - Hole up")) steps.incrementAndGet();
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return steps;
    }
}
