package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

import java.util.Locale;

/**
 * In plain terms: a player that steps back in a fight and touches a wall doesn't hop into lava or over a drop beside it; on dry ground it still hops up a step as it
 * runs from a creeper, and off a wall as before.
 *
 * Technical: F-25c6n40. STAGED in the Nether, by hand, after six deaths of e40c18: the places' own measures, not their blocks one for one. NORMAL difficulty, iron armour, an iron
 * sword, food 20, no shield. The foe is held (no mind of its own, no gravity), so that no blow falls and only the player's own steps move it. The fight asked for directly
 * and again whenever it ends, as the hunts in those games did.
 * <ul>
 * <li>Portalhop (606 Sol, 125192): the frame of 606's portal, two panes along z (a sign in each, as {@link NativeLavaFootingGameTests}' Frame has), lava down its east side and
 * lava level with the feet on its west; an enderman 13.9 west, 6 south and 9 up. {@value #WATCH} ticks.</li>
 * <li>Pillarhop (303 Kindred, 282048): two blocks of its own by a fortress's wall, lava 14 under them; begun as in the game, 1.18 up in a pillar's hop that was cut; a blaze 9.7 north and
 * 4 up, moved as it moved there. {@value #WATCH} ticks.</li>
 * <li>Creeperstep: a dry lane three wide, a step one high three blocks along it, the player between it and a creeper 2 off, its fuse lit.</li>
 * <li>Wallhop: a dry niche one wide, the player at its end and the creeper at its mouth, so that every way off is a wall. {@value #WALL} ticks, before the creeper goes off.</li>
 * </ul>
 * Restaged once, before any count: main never went in in three trials a case. The lava by the portal had been laid as if it ran, with nothing to feed it, and dried up; the blaze stood
 * still and the player began on its feet; and by an edge with a plain wall behind it the player never came to the wall (nor in a lane, where it turns along; hence the niche).
 * Asserted (the criteria, committed before any run):
 * <ul>
 * <li>Portalhop: never in lava. Main goes in at least 14 times in 20 (its missing line is not counted as a failure) and the change passes 40 of 40, with the line of F-25c6n40 said.
 * Told: its fights, ticks and least health.</li>
 * <li>Pillarhop, a guard (the lead's, before the count: main never fell there in 13 trials): never off its two blocks, with the line said. The change 40 of 40. Told on both sides: how far
 * its middle goes out over the side, and in how many fights.</li>
 * <li>Creeperstep: up on the step within {@value #UP} ticks and alive. Main told beside it; the change 40 of 40, with no line of F-25c6n40's.</li>
 * <li>Wallhop: it hops at least once, and no line of F-25c6n40's. Main told beside it; the change 40 of 40.</li>
 * </ul>
 */
public final class NativeFightHopGameTests implements FabricGameTest {
    static final int WATCH = 400, WALL = 25, UP = 60;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fightHopPortal", tickLimit = WATCH + 400)
    public void inItsPortalBetweenLavaItNeverHopsOffTheFrameIntoIt(TestContext context) { run(context, "Portalhop"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fightHopPillar", tickLimit = WATCH + 400)
    public void onItsPillarByAWallItNeverHopsOverTheSide(TestContext context) { run(context, "Pillarhop"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fightHopStep", tickLimit = WATCH + 400)
    public void runningFromACreeperItStillHopsUpAStep(TestContext context) { run(context, "Creeperstep"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fightHopWall", tickLimit = WATCH + 400)
    public void besideAWallWithNoLavaItHopsAsBefore(TestContext context) { run(context, "Wallhop"); }

    /** The ground round {@code o}, the player's own cell; {@code clear} puts air back. */
    private static void ground(ServerWorld world, BlockPos o, String name, boolean clear) {
        for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) for (int y = -17; y <= 14; y++) {
            BlockState block = Blocks.AIR.getDefaultState();
            if (clear) ;
            else if (Math.abs(x) == 16 || Math.abs(z) == 16 || y == -17 || y == 14) block = Blocks.BLACKSTONE.getDefaultState();
            else switch (name) {
                case "Portalhop" -> { // Panes at z 0 and 1.
                    boolean frame = x == 0 && z >= -1 && z <= 2 && y >= -1 && y <= 3;
                    if (frame) block = (y == -1 || y == 3 || z == -1 || z == 2 ? Blocks.OBSIDIAN : Blocks.OAK_SIGN).getDefaultState();
                    else if (y < 0 || x > 1) block = Blocks.BASALT.getDefaultState();
                    else if (x == 1) block = (z >= -1 && z <= 2 ? Blocks.LAVA : Blocks.BASALT).getDefaultState();
                    else if (y == 0 && x >= -4 && x < 0) block = Blocks.LAVA.getDefaultState();
                }
                case "Pillarhop" -> {
                    if (y <= -14) block = Blocks.LAVA.getDefaultState();
                    else if (x == 1 && z >= -6 && z <= 1 && y <= 8) block = Blocks.NETHER_BRICKS.getDefaultState();
                    else if (x == 0 && (z == 0 || z == 1) && y < 0) block = Blocks.NETHERRACK.getDefaultState();
                }
                default -> {
                    boolean niche = name.equals("Wallhop");
                    if (Math.abs(z) > (niche ? 0 : 1) || y < 0 || x < -5 || x >= (niche ? 1 : 3) && (niche || y < 1)) block = Blocks.BLACKSTONE.getDefaultState();
                }
            }
            world.setBlockState(o.add(x, y, z), block, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }

    private static void run(TestContext context, String name) {
        boolean portal = name.equals("Portalhop"), pillar = name.equals("Pillarhop"), wall = name.equals("Wallhop"), creeper = !portal && !pillar;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.NORMAL, true);
        ServerWorld nether = server.getWorld(World.NETHER);
        BlockPos[] o = {null};
        MobEntity[] foe = {null};
        int[] tick = {0}, asked = {0}, fights = {0}, hops = {0}, up = {0};
        double[] was = {0}, over = {0}, least = {20};
        var outIn = new java.util.HashSet<Integer>();
        boolean[] stood = {true};
        String[] verdict = {null};
        var trail = new java.util.ArrayDeque<String>();
        var said = watch(context, name);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    o[0] = NativeFortressWalkGameTests.standFor(player.getBlockPos()).withY(90);
                    FixtureGround.keep(context, nether, o[0].add(-17, -18, -17), o[0].add(17, 15, 17));
                    ground(nether, o[0], name, false);
                    FixtureGround.whenDone(context, () -> ground(nether, o[0], name, true));
                    player.teleport(nether, o[0].getX() + (portal ? 0.47 : 0.5), o[0].getY(), o[0].getZ() + (portal ? 0.34 : 0.5), portal ? 66 : pillar ? 180 : 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld() == nether && f.player().isOnGround(), "In the Nether, standing: " + f.player().getPos()))
                // Its ground ticks before a mob is put on it, or the ask for the fight doesn't find it and the step puts down another (F-22c273).
                .createAndAdd(() -> context.assertTrue(nether.shouldTickEntity(o[0]), "Its ground ticks"))
                .createAndAdd(() -> {
                    foe[0] = creeper ? EntityType.CREEPER.create(nether) : pillar ? EntityType.BLAZE.create(nether) : EntityType.ENDERMAN.create(nether);
                    foe[0].setPersistent();
                    foe[0].setAiDisabled(true);
                    foe[0].setNoGravity(true);
                    Vec3d at = portal ? new Vec3d(-13.44, 9, 6.39) : pillar ? new Vec3d(0.4, 4, -9.25) : new Vec3d(-1.5, 0, 0.5);
                    foe[0].refreshPositionAndAngles(o[0].getX() + at.x, o[0].getY() + at.y, o[0].getZ() + at.z, -90, 0);
                    nether.spawnEntity(foe[0]);
                    if (foe[0] instanceof CreeperEntity lit) lit.ignite();
                    context.assertTrue(f.runtime.nativeFight(f.source, f.id, foe[0].getUuid(), 0) == 1, "Fight requested");
                    fights[0]++;
                    if (pillar) { // Its pillar's hop, cut: at the height and with the fall the game's recording has.
                        f.player().teleport(nether, o[0].getX() + 0.5, o[0].getY() + 1.18, o[0].getZ() + 0.5, 180, 0);
                        f.player().setVelocity(0, -0.083, 0);
                    }
                    was[0] = f.player().getY();
                })
                .createAndAdd(() -> {
                    if (verdict[0] != null) return;
                    var player = f.player();
                    tick[0]++;
                    if (pillar && tick[0] == 8) foe[0].refreshPositionAndAngles(o[0].getX() + 0.31, o[0].getY() + 4, o[0].getZ() - 8.87, -90, 0); // As it moved in the game.
                    double x = player.getX() - o[0].getX(), y = player.getY() - o[0].getY(), z = player.getZ() - o[0].getZ();
                    if (stood[0] && !player.isOnGround() && player.getY() - was[0] > 0.3) hops[0]++;
                    stood[0] = player.isOnGround();
                    was[0] = player.getY();
                    least[0] = Math.min(least[0], player.getHealth());
                    double out = pillar ? Math.max(z - 2, Math.max(-x, -z)) : 0;
                    if (out > 0) outIn.add(fights[0]);
                    over[0] = Math.max(over[0], out);
                    if (up[0] == 0 && player.isOnGround() && y >= 0.99) up[0] = tick[0];
                    boolean died = !player.isAlive(), off = player.isInLava() || pillar && y < -1.5;
                    trail.addLast(String.format(Locale.ROOT, "%d:%.2f/%.2f/%.2f%s", tick[0], x, y, z, player.isOnGround() ? "g" : "a"));
                    if (tick[0] == 45) KindredMod.LOGGER.info("Fight hop trail ({}), its first ticks: {}", name, String.join(" ", trail));
                    if (trail.size() > 60) trail.removeFirst();
                    if (!died && !off && foe[0].isAlive()) {
                        if (!creeper) foe[0].setTarget(player);
                        if (!f.runtime.nativeActivityStatus(Actor.console(), f.id).work().startsWith("Running") && tick[0] - asked[0] > 5) {
                            asked[0] = tick[0];
                            if (f.runtime.nativeFight(f.source, f.id, foe[0].getUuid(), 0) == 1) fights[0]++;
                        }
                    }
                    context.assertTrue(off || died || tick[0] >= (wall ? WALL : creeper ? UP : WATCH), "The fight goes on: " + tick[0]);
                    String report = String.format(Locale.ROOT, "in lava or off its ground %s, died %s; %d ticks, %d fights, %d hops, least health %.1f, its middle out over the side by %.2f in %d fights, up the step at %d; at %.2f %.2f %.2f; %d lines of F-25c6n40's%s",
                            off, died, tick[0], fights[0], hops[0], least[0], over[0], outIn.size(), up[0], x, y, z, said.size(), said.isEmpty() ? "" : ": " + said.getFirst());
                    KindredMod.LOGGER.info("Fight hop ({}): {}", name, report);
                    KindredMod.LOGGER.info("Fight hop trail ({}): {}", name, String.join(" ", trail));
                    String failure = off ? "Into the lava or over the side" : died ? "Died"
                            : (portal || pillar) && said.isEmpty() ? "Its line was never said: the hop was not asked for"
                            : creeper && !wall && (up[0] == 0 || up[0] > UP) ? "Not up the step in time"
                            : wall && hops[0] == 0 ? "It never hopped"
                            : !portal && !pillar && !said.isEmpty() ? "It minded a hop on dry ground" : "";
                    verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + report);
                })
                .createAndAdd(() -> {
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    foe[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Its own lines of F-25c6n40 as they are logged, until the fixture ends. */
    private static java.util.List<String> watch(TestContext context, String name) {
        var said = new java.util.concurrent.CopyOnWriteArrayList<String>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("fightHop" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith("F-25c6n40: " + name + " ")) said.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return said;
    }
}
