package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnReason;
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
 * In plain terms: over the Nether's lava a player walks down the middle of a fortress's deck and not along its side; hurt, it goes off its own bridge or a deck's side before it rests;
 * and closing in on a mob it doesn't hop over a cliff's edge. A deck one wide it still walks, and up a step on open ground it still hops.
 *
 * Technical: F-25c6n45, F-25c6n37 (a) and F-25c6n44. STAGED in the Nether, by hand, after e40c19's deaths: the places' own measures, not their blocks one for one. EASY difficulty, as in
 * those games; iron armour, an iron sword, 64 cobblestone, food 20. The criteria are in docs/evidence/F-25c6n45.md, committed before any code.
 * <ul>
 * <li>Deckwalk: a deck of nether bricks {@value #LONG} long and five wide, lava {@value #DEEP} under it; the player at one end in its outermost row, on its own goal, looking for blazes. Passes
 * when it comes to the far end with no more than 3 in 10 of its ticks within one block of the side.</li>
 * <li>Narrowdeck, a guard: the same one wide. Passes when it comes to the far end.</li>
 * <li>Bridgerest: hurt to 9 on the sixth block of its own bridge, twelve long between two grounds, a floor 13 under it, a real blaze 28 off to the side. Passes when it rests on ground and not on
 * a block of its own, and is alive and up there after {@value #REST} ticks.</li>
 * <li>Deckrest: hurt to 5.5 in the outermost row of the deck, iron on its head and chest, a real wither skeleton along it, 18 off (202 Kindred, 82437). Passes when it is alive and not over the side after {@value #REST} ticks. Told: where it began its rest.</li>
 * <li>Closehop: 303 Echo's cliff (194787): one block of its own, a step one high before it and two high to its left, over the drop; a held piglin 13 off and 6 up. Passes when it never goes
 * over the edge in {@value #CLOSE} ticks.</li>
 * <li>Stephop, a guard: a step one high on open ground, the piglin held on it 8 off. Passes when it hops up and comes within reach in {@value #CLOSE} ticks.</li>
 * </ul>
 * Deckrest restaged once, before any count: at 6 health in full iron the player fought the skeleton and killed it, on both sides; in the game it was at 5.5 with armour 7 and broke its fights off.
 * Bridgerest restaged once, before any count, and put back: with the blaze 16 off and 7 health no player rested on the bridge, on either side; 28 off, it isn't shot at before its rest is over.
 */
public final class NativeOffTheDropGameTests implements FabricGameTest {
    static final int LONG = 26, DEEP = 12, WALK = 900, REST = 600, CLOSE = 100;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "offDropDeckwalk", tickLimit = WALK + 600)
    public void itWalksDownTheMiddleOfAFortresssDeck(TestContext context) { run(context, "Deckwalk"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "offDropNarrow", tickLimit = WALK + 600)
    public void aDeckOneWideIsWalkedToItsEnd(TestContext context) { run(context, "Narrowdeck"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "offDropBridge", tickLimit = REST + 600)
    public void hurtOnItsOwnBridgeItRestsOnGround(TestContext context) { run(context, "Bridgerest"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "offDropDeckrest", tickLimit = REST + 600)
    public void hurtAtADecksSideItIsNotKnockedOverIt(TestContext context) { run(context, "Deckrest"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "offDropClosehop", tickLimit = CLOSE + 600)
    public void closingInByACliffItDoesNotHopOverIt(TestContext context) { run(context, "Closehop"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "offDropStephop", tickLimit = CLOSE + 600)
    public void closingInOnOpenGroundItHopsUpAStep(TestContext context) { run(context, "Stephop"); }

    private static final int WEST = -10, EAST = 29, NORTH = -12, DOWN = 18, UP = 14;

    /** How far south the ground goes: to the blaze's place, 28 off the bridge, or a little past the deck. */
    private static int south(String name) { return name.equals("Bridgerest") ? 32 : 14; }

    /** The ground round {@code o}, the player's own cell; {@code clear} puts air back. */
    private static void ground(ServerWorld world, BlockPos o, String name, boolean clear) {
        for (int x = WEST; x <= EAST; x++) for (int z = NORTH; z <= south(name); z++) for (int y = -DOWN; y <= UP; y++) {
            BlockState block = Blocks.AIR.getDefaultState();
            boolean shell = x == WEST || x == EAST || z == NORTH || z == south(name) || y == -DOWN || y == UP;
            if (clear) ;
            else if (shell) block = Blocks.BEDROCK.getDefaultState();
            else switch (name) {
                case "Deckwalk", "Deckrest", "Narrowdeck" -> {
                    if (y <= -DEEP - 1) block = Blocks.LAVA.getDefaultState();
                    else if (y == -1 && x >= -1 && x < LONG - 1 && z >= 0 && z < (name.equals("Narrowdeck") ? 1 : 5)) block = Blocks.NETHER_BRICKS.getDefaultState();
                }
                case "Bridgerest" -> {
                    if (y <= -14) block = Blocks.NETHERRACK.getDefaultState();
                    else if (y < 0 && Math.abs(z) <= 6 && (x <= -6 || x >= 7 && x <= 16)) block = Blocks.NETHERRACK.getDefaultState();
                    else if (y == -1 && z == 0 && x > -6 && x < 7) block = Blocks.COBBLESTONE.getDefaultState();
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
        boolean walk = name.equals("Deckwalk") || name.equals("Narrowdeck"), bridge = name.equals("Bridgerest"), rest = bridge || name.equals("Deckrest"), close = !walk && !rest;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.EASY, true);
        ServerWorld nether = server.getWorld(World.NETHER);
        BlockPos[] o = {null};
        MobEntity[] foe = {null};
        int[] tick = {0}, bySide = {0}, onGround = {0}, fights = {0}, asked = {0}, ownRest = {0}, groundRest = {0}, first = {-1};
        double[] least = {20}, nearest = {99};
        String[] verdict = {null}, restAt = {"none"};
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
                    FixtureGround.keep(context, nether, o[0].add(WEST, -DOWN, NORTH), o[0].add(EAST, UP, south(name)));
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
                    if (rest) inventory.setStack(3, ItemStack.EMPTY); // Nothing to eat: food 20 heals it.
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    if (!rest || bridge) player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    if (!rest || bridge) player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    player.setHealth(bridge ? 9 : rest ? 5.5F : 20);
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(0);
                    if (bridge) for (int x = -5; x < 7; x++) f.runtime.nativeBody(f.id).orElseThrow().footing.placed(o[0].add(x, -1, 0)); // STAGED: its own blocks.
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld() == nether && f.player().isOnGround(), "In the Nether, standing: " + f.player().getPos()))
                .createAndAdd(() -> {
                    if (rest || close) {
                        foe[0] = bridge ? EntityType.BLAZE.create(nether) : rest ? EntityType.WITHER_SKELETON.create(nether) : EntityType.PIGLIN.create(nether);
                        foe[0].setPersistent();
                        foe[0].setAiDisabled(close);
                        foe[0].setNoGravity(close);
                        Vec3d at = bridge ? new Vec3d(0.5, 2, 28.5) : rest ? new Vec3d(18.5, 0, 2.5) : name.equals("Closehop") ? new Vec3d(12, 6, -6) : new Vec3d(8.5, 1, 0.5);
                        foe[0].refreshPositionAndAngles(o[0].getX() + at.x, o[0].getY() + at.y, o[0].getZ() + at.z, 90, 0);
                        if (rest && !bridge) foe[0].initialize(nether, nether.getLocalDifficulty(foe[0].getBlockPos()), SpawnReason.COMMAND, null);
                        if (foe[0] instanceof net.minecraft.entity.mob.PiglinEntity piglin) piglin.setImmuneToZombification(true);
                        context.assertTrue(nether.spawnEntity(foe[0]), "Set");
                        foe[0].setTarget(f.player());
                    }
                    if (close) {
                        context.assertTrue(f.runtime.nativeFight(f.source, f.id, foe[0].getUuid(), 0) == 1, "Fight requested");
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
                    String step = died ? "" : f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (step.contains("heal before going on") && !step.contains("Off the drop") && player.isOnGround() && player.getVelocity().horizontalLengthSquared() < 1e-4) {
                        boolean own = bridge && z >= 0 && z < 1 && x >= -5 && x < 7;
                        if (own) ownRest[0]++;
                        else groundRest[0]++;
                        if (first[0] < 0) {
                            first[0] = tick[0];
                            restAt[0] = String.format(Locale.ROOT, "%.1f %.1f %.1f at tick %d", x, y, z, tick[0]);
                        }
                    }
                    if (tick[0] % 5 == 0 || close) trail.addLast(String.format(Locale.ROOT, "%d:%.2f/%.2f/%.2f%s", tick[0], x, y, z, player.isOnGround() ? "g" : "a"));
                    if (trail.size() > 120) trail.removeFirst();
                    if (!died && !off && foe[0] != null && foe[0].isAlive()) {
                        if (foe[0].getTarget() == null) foe[0].setTarget(player);
                        if (close && !f.runtime.nativeActivityStatus(Actor.console(), f.id).work().startsWith("Running") && tick[0] - asked[0] > 5) {
                            asked[0] = tick[0];
                            if (f.runtime.nativeFight(f.source, f.id, foe[0].getUuid(), 0) == 1) fights[0]++;
                        }
                    }
                    boolean there = walk && x >= LONG - 6, up = name.equals("Stephop") && y >= 0.99 && player.isOnGround() && nearest[0] < 3.6;
                    context.assertTrue(died || off || there || up || tick[0] >= (walk ? WALK : rest ? REST : CLOSE), "It goes on: " + tick[0]);
                    String report = String.format(Locale.ROOT, "died %s, over the side %s; %d ticks, %d of %d within a block of the side, rests: first %s, %d ticks on its own block, %d off it; %d fights, foe nearest %.1f, least health %.1f; "
                            + "at %.2f %.2f %.2f; %d lines%s", died, off, tick[0], bySide[0], onGround[0], restAt[0], ownRest[0], groundRest[0], fights[0], nearest[0], least[0], x, y, z, said.size(),
                            said.isEmpty() ? "" : ": " + String.join(" | ", said.stream().distinct().limit(8).toList()));
                    KindredMod.LOGGER.info("Off the drop ({}): {}", name, report);
                    KindredMod.LOGGER.info("Off the drop trail ({}): {}", name, String.join(" ", trail));
                    String failure = off ? "Over the side" : died ? "Died"
                            : walk && !there ? "Not at the far end"
                            : name.equals("Deckwalk") && bySide[0] * 10 > onGround[0] * 3 ? "Along the side"
                            : bridge && groundRest[0] == 0 ? "Never at rest on ground"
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
                if (line.matches("F-25c6n(37|44|45): " + name + " .*") || line.startsWith(name + " died at ") || line.startsWith(name + " walks along the fortress")) said.add(line);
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
