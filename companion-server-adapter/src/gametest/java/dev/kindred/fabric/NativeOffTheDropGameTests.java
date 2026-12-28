package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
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

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: over the Nether's lava a player walks down the middle of a fortress's deck and not along its side, and closing in on a mob it doesn't hop over a cliff's edge. A deck one
 * wide it still walks, and up a step on open ground it still hops.
 *
 * Technical: F-25c6n45 and F-25c6n44. STAGED in the Nether, by hand, after e40c19's deaths: the places' own measures, not their blocks one for one. EASY difficulty, as in
 * those games; iron armour, an iron sword, 64 cobblestone, food 20. The criteria are in docs/evidence/F-25c6n45.md, committed before any code.
 * <ul>
 * <li>Deckwalk: a deck of nether bricks {@value #LONG} long and five wide, lava {@value #DEEP} under it; the player at one end in its outermost row, on its own goal, looking for blazes. Passes
 * when it comes to the far end with no more than 3 in 10 of its ticks within one block of the side.</li>
 * <li>Narrowdeck, a guard: the same one wide. Passes when it comes to the far end.</li>
 * <li>Closehop: 303 Echo's cliff (194787): one block of its own, a step one high before it and two high to its left, over the drop; a held piglin 13 off and 6 up. Passes when it never goes
 * over the edge in {@value #CLOSE} ticks.</li>
 * <li>Stephop, a guard: a step one high on open ground, the piglin held on it 8 off. Passes when it hops up and comes within reach in {@value #CLOSE} ticks.</li>
 * </ul>
 */
public final class NativeOffTheDropGameTests implements FabricGameTest {
    static final int LONG = 26, DEEP = 12, WALK = 900, CLOSE = 100;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "offDropDeckwalk", tickLimit = WALK + 600)
    public void itWalksDownTheMiddleOfAFortresssDeck(TestContext context) { run(context, "Deckwalk"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "offDropNarrow", tickLimit = WALK + 600)
    public void aDeckOneWideIsWalkedToItsEnd(TestContext context) { run(context, "Narrowdeck"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "offDropClosehop", tickLimit = CLOSE + 600)
    public void closingInByACliffItDoesNotHopOverIt(TestContext context) { run(context, "Closehop"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "offDropStephop", tickLimit = CLOSE + 600)
    public void closingInOnOpenGroundItHopsUpAStep(TestContext context) { run(context, "Stephop"); }

    private static final int WEST = -10, EAST = 29, NORTH = -12, SOUTH = 14, DOWN = 18, UP = 14;

    /** The ground round {@code o}, the player's own cell; {@code clear} puts air back. */
    private static void ground(ServerWorld world, BlockPos o, String name, boolean clear) {
        for (int x = WEST; x <= EAST; x++) for (int z = NORTH; z <= SOUTH; z++) for (int y = -DOWN; y <= UP; y++) {
            BlockState block = Blocks.AIR.getDefaultState();
            boolean shell = x == WEST || x == EAST || z == NORTH || z == SOUTH || y == -DOWN || y == UP;
            if (clear) ;
            else if (shell) block = Blocks.BEDROCK.getDefaultState();
            else switch (name) {
                case "Deckwalk", "Narrowdeck" -> {
                    if (y <= -DEEP - 1) block = Blocks.LAVA.getDefaultState();
                    else if (y == -1 && x >= -1 && x < LONG - 1 && z >= 0 && z < (name.equals("Narrowdeck") ? 1 : 5)) block = Blocks.NETHER_BRICKS.getDefaultState();
                }
                case "Closehop" -> {
                    if (y <= -DEEP - 1) block = Blocks.LAVA.getDefaultState();
                    else if (x >= 1 && z <= 0 && y < (z == 0 ? 1 : z >= -2 ? 2 : 3)) block = Blocks.NETHERRACK.getDefaultState();
                    else if (z == 0 && x <= 0 && x >= -4 && y == -1) block = Blocks.COBBLESTONE.getDefaultState();
                }
                default -> {
                    if (y < (x >= 1 ? 1 : 0)) block = Blocks.NETHERRACK.getDefaultState();
                }
            }
            world.setBlockState(o.add(x, y, z), block, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }

    private static void run(TestContext context, String name) {
        boolean walk = name.equals("Deckwalk") || name.equals("Narrowdeck");
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.EASY, true);
        ServerWorld nether = server.getWorld(World.NETHER);
        BlockPos[] o = {null};
        MobEntity[] foe = {null};
        int[] tick = {0}, bySide = {0}, onGround = {0}, fights = {0}, asked = {0};
        double[] least = {20}, nearest = {99};
        String[] verdict = {null};
        var trail = new java.util.ArrayDeque<String>();
        List<String> said = watch(context, name);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    o[0] = NativeFortressWalkGameTests.standFor(player.getBlockPos()).withY(84);
                    FixtureGround.keep(context, nether, o[0].add(WEST, -DOWN, NORTH), o[0].add(EAST, UP, SOUTH));
                    ground(nether, o[0], name, false);
                    FixtureGround.whenDone(context, () -> ground(nether, o[0], name, true));
                    boolean cliff = name.equals("Closehop");
                    player.teleport(nether, o[0].getX() + (cliff ? 0.36 : 0.5), o[0].getY(), o[0].getZ() + (cliff ? 0.53 : 0.5), -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld() == nether && f.player().isOnGround(), "In the Nether, standing: " + f.player().getPos()))
                // Its ground ticks before a mob is put on it, or the ask for the fight doesn't find it and the step puts down another (F-22c273).
                .createAndAdd(() -> context.assertTrue(nether.shouldTickEntity(o[0]), "Its ground ticks"))
                .createAndAdd(() -> {
                    if (!walk) {
                        var piglin = EntityType.PIGLIN.create(nether);
                        foe[0] = piglin;
                        piglin.setPersistent();
                        piglin.setAiDisabled(true);
                        piglin.setNoGravity(true);
                        piglin.setImmuneToZombification(true);
                        Vec3d at = name.equals("Closehop") ? new Vec3d(12, 6, -6) : new Vec3d(8.5, 1, 0.5);
                        piglin.refreshPositionAndAngles(o[0].getX() + at.x, o[0].getY() + at.y, o[0].getZ() + at.z, 90, 0);
                        context.assertTrue(nether.spawnEntity(piglin), "Set");
                        piglin.setTarget(f.player());
                        context.assertTrue(f.runtime.nativeFight(f.source, f.id, piglin.getUuid(), 0) == 1, "Fight requested");
                        fights[0]++;
                    } else context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    if (verdict[0] != null) return;
                    var player = f.player();
                    tick[0]++;
                    double x = player.getX() - o[0].getX(), y = player.getY() - o[0].getY(), z = player.getZ() - o[0].getZ();
                    boolean died = !player.isAlive() || said.stream().anyMatch(line -> line.startsWith(name + " died at ")), off = !died && (y < -1.5 || player.isInLava());
                    least[0] = Math.min(least[0], player.getHealth());
                    if (foe[0] != null) nearest[0] = Math.min(nearest[0], player.distanceTo(foe[0]));
                    if (player.isOnGround() && x > 1 && x < LONG - 6) {
                        onGround[0]++;
                        if (z < 1 || z >= 4) bySide[0]++;
                    }
                    if (tick[0] % 5 == 0 || !walk) trail.addLast(String.format(Locale.ROOT, "%d:%.2f/%.2f/%.2f%s", tick[0], x, y, z, player.isOnGround() ? "g" : "a"));
                    if (trail.size() > 120) trail.removeFirst();
                    if (!died && !off && foe[0] != null && foe[0].isAlive()) {
                        if (foe[0].getTarget() == null) foe[0].setTarget(player);
                        if (!f.runtime.nativeActivityStatus(Actor.console(), f.id).work().startsWith("Running") && tick[0] - asked[0] > 5) {
                            asked[0] = tick[0];
                            if (f.runtime.nativeFight(f.source, f.id, foe[0].getUuid(), 0) == 1) fights[0]++;
                        }
                    }
                    boolean there = walk && x >= LONG - 6, up = name.equals("Stephop") && y >= 0.99 && player.isOnGround() && nearest[0] < 3.6;
                    context.assertTrue(died || off || there || up || tick[0] >= (walk ? WALK : CLOSE), "It goes on: " + tick[0]);
                    String report = String.format(Locale.ROOT, "died %s, over the side %s; %d ticks, %d of %d within a block of the side; %d fights, foe nearest %.1f, least health %.1f; "
                            + "at %.2f %.2f %.2f; %d lines%s", died, off, tick[0], bySide[0], onGround[0], fights[0], nearest[0], least[0], x, y, z, said.size(),
                            said.isEmpty() ? "" : ": " + String.join(" | ", said.stream().distinct().limit(8).toList()));
                    KindredMod.LOGGER.info("Off the drop ({}): {}", name, report);
                    KindredMod.LOGGER.info("Off the drop trail ({}): {}", name, String.join(" ", trail));
                    String failure = off ? "Over the side" : died ? "Died"
                            : walk && !there ? "Not at the far end"
                            : name.equals("Deckwalk") && bySide[0] * 10 > onGround[0] * 3 ? "Along the side"
                            : name.equals("Stephop") && !up ? "Not up the step and by its foe" : "";
                    verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + report);
                })
                .createAndAdd(() -> {
                    if (foe[0] != null) foe[0].discard();
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Its own lines the cases ask of, as they are logged, until the fixture ends. */
    private static List<String> watch(TestContext context, String name) {
        var said = new CopyOnWriteArrayList<String>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("offDrop" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.matches("F-25c6n4[45]: " + name + " .*") || line.startsWith(name + " died at ") || line.startsWith(name + " walks along the fortress")) said.add(line);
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
