package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Held from backing off after a back-off that gained nothing, the fight the goal gives is fought, not broken off for the
 * player's health and given again every tick (F-25c4dh7).
 */
public final class NativeHeldToFightGameTests implements FabricGameTest {

    /**
     * In plain terms: an AI player that has just backed off from a zombie without getting away, badly hurt, with the
     * zombie a few steps behind, turns and fights it, rather than starting and stopping the same fight dozens of times a
     * second while the zombie walks up.
     *
     * Technical: F-25c4dh7, E-40 iteration 32 (#543): "Badly hurt" break-offs without a retreat were 55 and 33 a batch
     * against 5 and 6 in 31; 110 of 134 came within 6 s of a completed back-off, 80 of them after #532's turned heading. A
     * back-off that ended with a mob on foot in reach holds the player from backing off ({@code backOffGainlessUntil}), and
     * {@code defend} then fights "the one close behind it", a mob on foot within 4; the running fight's break-off counts the
     * player cornered only with one in reach (under 3), so below six health it cancels that fight at once, and the next
     * turn gives it again (707 Echo, 45 times inside 23:57:44). STAGED: a stone floor by day; a player at health 5, food 10
     * and nothing to eat (no regeneration), a stone sword; the goal started, and at its first turn a zombie, its AI off and
     * its target kept on the player, set down 3.5 east (within 4, not in reach) and the back-off marked as just ended
     * gainless, as the goal itself marks one. Fails on a second fight broken off for its health, or two in a row; passes
     * once the zombie is dead.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "heldToFight", tickLimit = 900)
    public void heldFromBackingOffWithAZombieCloseBehindItFightsItThrough(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = "Closed";
        // The player's own lines, in order: its fight outcomes and goal steps (not the fight's own start/end/hit lines).
        List<String> steps = watch(context, "heldToFight", name);
        ZombieEntity[] zombie = new ZombieEntity[1];
        BlockPos[] p = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    p[0] = f.player().getBlockPos().toImmutable();
                    arena(context, p[0]);
                    var player = f.player();
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.setHealth(5);
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0);
                    context.runAtEveryTick(() -> { if (zombie[0] != null && zombie[0].isAlive()) zombie[0].setTarget(f.player()); });
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.campaignForTest(f.id).lastTickForTest() > 0, "The goal's first turn"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var z = EntityType.ZOMBIE.create(world);
                    // 3.5 from the player where it stands now, toward the arena's middle: within 4, not in reach.
                    var at = f.player().getPos();
                    double dx = at.x > p[0].getX() + 0.5 ? -3.5 : 3.5;
                    z.refreshPositionAndAngles(at.x + dx, p[0].getY(), at.z, dx > 0 ? 90 : -90, 0);
                    z.setBaby(false);
                    z.setAiDisabled(true);
                    // Under the sky by day it would burn.
                    z.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    z.setPersistent();
                    world.spawnEntity(z);
                    zombie[0] = z;
                    f.runtime.campaignForTest(f.id).backOffGainlessForTest();
                })
                .createAndAdd(() -> {
                    String fault = flips(steps);
                    context.assertTrue(fault == null, fault == null ? "" : fault);
                    context.assertTrue(zombie[0].isDead(), "The zombie still stands, at health " + zombie[0].getHealth() + ", "
                            + breakOffs(steps) + " fight(s) broken off: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Held to fight: the zombie dead, {} fight(s) broken off, health {}", breakOffs(steps), f.player().getHealth());
                    zombie[0] = null;
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: the control. An AI player fighting a zombie that wears it down below six health, with no back-off
     * behind it, still breaks the fight off and gets away, as before.
     *
     * Technical: F-25c4dh7's control. No gainless spell: the break-off is unchanged, and the step after it is not the
     * fight again. STAGED: the arena of the case above; health 7, an iron chestplate, food 10 and nothing to eat, a stone
     * sword; a zombie of 200 health in a helmet, its own AI on, set down 1.5 from the player at the goal's first turn; once
     * the goal's fight with it is under way, the player's health set to 4 (a few blows' worth, which a 7-health player with
     * crits does not take from a plain zombie). Passes once a fight is broken off for its health and the step after it is
     * not a fight; fails if it is, or none is broken off.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "heldToFightControl", tickLimit = 900)
    public void woreDownInAFightWithNoBackOffBehindItStillBreaksItOff(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = "Worn";
        List<String> steps = watch(context, "heldToFightControl", name);
        ZombieEntity[] zombie = new ZombieEntity[1];
        BlockPos[] p = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    p[0] = f.player().getBlockPos().toImmutable();
                    arena(context, p[0]);
                    var player = f.player();
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(7);
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0);
                    // Worn down mid-fight (STAGED): once its fight is under way, its health is set to 4.
                    boolean[] worn = {false};
                    context.runAtEveryTick(() -> {
                        if (worn[0] || steps.stream().noneMatch(l -> l.startsWith(name + " fight starts with zombie"))) return;
                        worn[0] = true;
                        f.player().setHealth(4);
                    });
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.campaignForTest(f.id).lastTickForTest() > 0, "The goal's first turn"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var z = EntityType.ZOMBIE.create(world);
                    // 1.5 from the player where it stands now, toward the arena's middle; tough, so the fight wears the player down.
                    var at = f.player().getPos();
                    double dx = at.x > p[0].getX() + 0.5 ? -1.5 : 1.5;
                    z.refreshPositionAndAngles(at.x + dx, p[0].getY(), at.z, dx > 0 ? 90 : -90, 0);
                    z.setBaby(false);
                    z.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(200);
                    z.setHealth(200);
                    z.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    z.setPersistent();
                    world.spawnEntity(z);
                    z.setTarget(f.player());
                    zombie[0] = z;
                })
                .createAndAdd(() -> context.assertTrue(afterBreakOff(steps) != null, "No fight broken off for its health and a step after it yet ("
                        + breakOffs(steps) + " broken off)"))
                .createAndAdd(() -> {
                    String after = afterBreakOff(steps);
                    KindredMod.LOGGER.info("Held to fight, control: broken off, then {}", after);
                    context.assertTrue(!after.contains(" - Fight ") && !after.contains(" fight starts with "), "After the break-off the fight again: " + after);
                    if (zombie[0] != null && zombie[0].isAlive()) zombie[0].discard();
                    zombie[0] = null;
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static final String BREAK_OFF = " native_fight CANCELLED: Badly hurt; break off the fight";

    /** The player's fight outcomes, fight starts and goal steps, as logged, from now until the test ends. */
    private static List<String> watch(TestContext context, String label, String name) {
        List<String> steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender(label, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_") || line.startsWith(name + " goal at ") || line.startsWith(name + " fight starts with ")
                        || line.startsWith(name + " died at ")) steps.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return steps;
    }

    private static long breakOffs(List<String> steps) {
        return steps.stream().filter(l -> l.endsWith(BREAK_OFF + " [Fight zombie]") || l.contains(BREAK_OFF)).count();
    }

    /** A second fight broken off for its health, or two in a row with only a fight's start between them; else null. */
    private static String flips(List<String> steps) {
        boolean last = false;
        for (String line : steps) {
            if (line.contains(" fight starts with ")) continue;
            boolean breakOff = line.contains(BREAK_OFF);
            if (breakOff && last) return "Two fights in a row broken off for its health: " + line;
            last = breakOff;
        }
        long n = breakOffs(steps);
        return n > 1 ? n + " fights broken off for its health" : null;
    }

    /** The first step after the first fight broken off for its health (a goal step or a fight start), or null. */
    private static String afterBreakOff(List<String> steps) {
        boolean seen = false;
        for (String line : steps) {
            if (seen && (line.contains(" goal at ") || line.contains(" fight starts with "))) return line;
            if (line.contains(BREAK_OFF)) seen = true;
        }
        return null;
    }

    /**
     * An obsidian box round {@code p}, nine across inside and three high, with a stone floor: no sky (no sun for the
     * zombie), lit by a torch in each corner, and no way out for a player with no pickaxe, so its hungry search does not carry it off.
     */
    private static void arena(TestContext context, BlockPos p) {
        var world = context.getWorld();
        FixtureGround.keep(context, p.add(-5, -1, -5), p.add(5, 3, 5));
        for (BlockPos at : BlockPos.iterate(p.add(-5, -1, -5), p.add(5, 3, 5))) {
            boolean shell = Math.abs(at.getX() - p.getX()) == 5 || Math.abs(at.getZ() - p.getZ()) == 5 || at.getY() == p.getY() + 3;
            world.setBlockState(at, at.getY() == p.getY() - 1 ? Blocks.STONE.getDefaultState()
                    : shell ? Blocks.OBSIDIAN.getDefaultState() : Blocks.AIR.getDefaultState());
        }
        // Lit, so nothing spawns in it: a torch in each corner.
        for (int x : new int[] {-4, 4}) for (int z : new int[] {-4, 4}) world.setBlockState(p.add(x, 0, z), Blocks.TORCH.getDefaultState());
    }
}
