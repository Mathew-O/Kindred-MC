package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: a player searching the Nether loses its pickaxe with nothing to make another of, and gets stuck. It walks back to the portal it came by
 * and goes home, instead of climbing by hand into the rock.
 *
 * Technical: F-25c6n50, part 1. STAGED, every case: it crosses by its own portal, its pickaxes are taken, and it is set down at the end of a tunnel two high in
 * solid netherrack, one bend in it, the only way being the one to its portal.
 *
 * <p>TUNNEL: {@value #LONG} along and {@value #TURN} aside. In the Overworld again within {@value #HOME_WITHIN} ticks.
 *
 * <p>SHUT: TUNNEL with nine of its cells by the portal filled, so there is no walk home. Its turn back is over at the spell after, and it moves elsewhere as
 * without it: alive, and at least {@value #MOVED} off where it was set, {@value #SHUT_WITHIN} ticks after.
 *
 * <p>The guards, TUNNEL each, and none of them turns back so. MAKINGS, planks and sticks in its pack: it has a pickaxe within {@value #MADE_WITHIN} ticks. HELD, a
 * pickaxe in its pack, and HOGLIN, a room at the tunnel's end, the player on a pillar {@value #PILLAR} high in it and a hoglin under it, after it, past killing and its blows harmless: watched {@value #WATCH} ticks, over the first spell.
 */
public final class NativeHomeForPickaxeGameTests implements FabricGameTest {
    static final int LONG = 40, TURN = 20, HOME_WITHIN = 6000, SHUT_WITHIN = 11000, MOVED = 4, MADE_WITHIN = 1500, WATCH = 4500, PILLAR = 5;

    enum Scene {
        TUNNEL, FAR, SHUT, MAKINGS, HELD, HOGLIN;
        int along() { return this == FAR ? 148 : LONG; }
        int aside() { return TURN; }
        int within() { return this == SHUT ? SHUT_WITHIN : this == MAKINGS ? MADE_WITHIN : this == HELD || this == HOGLIN ? WATCH : HOME_WITHIN; }
        /** The tunnel's floor cell over the portal's at {@code x} along: FAR goes six up and down again. */
        int over(int x) { return this != FAR || x < 30 ? 0 : x < 36 ? x - 29 : x <= 70 ? 6 : x <= 76 ? 76 - x : 0; }
        /** FAR's pit, a bridge one wide over it. */
        boolean pit(int x, int z) { return this == FAR && x >= 100 && x <= 112 && Math.abs(z) <= 4; }
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "homeForPickaxeTunnel", tickLimit = HOME_WITHIN + 1600)
    public void stuckWithNoPickaxeItWalksHomeByItsTunnel(TestContext context) { run(context, "Homer", Scene.TUNNEL, HOME_WITHIN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "homeForPickaxeShut", tickLimit = SHUT_WITHIN + 1600)
    public void withItsWayHomeShutItMovesElsewhereAsBefore(TestContext context) { run(context, "Shutter", Scene.SHUT, SHUT_WITHIN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "homeForPickaxeMakings", tickLimit = MADE_WITHIN + 1600)
    public void withTheMakingsItMakesOneAndDoesNotTurnBack(TestContext context) { run(context, "Maker", Scene.MAKINGS, MADE_WITHIN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "homeForPickaxeHeld", tickLimit = WATCH + 1600)
    public void withAPickaxeItDoesNotTurnBack(TestContext context) { run(context, "Holder", Scene.HELD, WATCH); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "homeForPickaxeHoglin", tickLimit = WATCH + 1600)
    public void withAHoglinAfterItItDoesNotTurnBack(TestContext context) { run(context, "Treer", Scene.HOGLIN, WATCH); }

    /** Told only, no test of the class's: 148 along and {@value #TURN} aside, steps six up and down again, and a bridge one wide over a pit. */
    static void far(TestContext context) { run(context, "Farer", Scene.FAR, HOME_WITHIN); }

    /** Told only: TUNNEL watched to twice its time. */
    static void longer(TestContext context) { run(context, "Homer", Scene.TUNNEL, 2 * HOME_WITHIN); }

    /** {@code watch}: how long it is watched where it isn't home in time, told and failed at the end of it. */
    static void run(TestContext context, String name, Scene scene, int watch) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 1500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c6n50", " makes ");
        BlockPos[] p = new BlockPos[1];
        HoglinEntity[] hoglin = new HoglinEntity[1];
        long[] arrived = {-1}, set = {-1};
        String[] late = {""}, verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    BlockPos portal = p[0] = NativeFortressWalkGameTests.standFor(lit);
                    FixtureGround.keep(context, nether, portal.add(WEST - 1, LOW - 1, NORTH - 1), portal.add(scene.along() + 7, HIGH + 1, scene.aside() + 7));
                    ground(nether, portal, scene, true);
                    NativeFortressWalkGameTests.portal(context, nether, portal);
                    FixtureGround.whenDone(context, () -> ground(nether, portal, scene, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                            "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    arrived[0] = context.getTick();
                })
                .createAndAdd(() -> { if (context.getTick() - arrived[0] < NativeBlazeWithdrawGameTests.SETTLE) throw new GameTestException("Coming out"); })
                .createAndAdd(() -> {
                    if (set[0] >= 0) return;
                    var player = f.player();
                    BlockPos portal = p[0], end = portal.add(scene.along(), 0, scene.aside());
                    context.assertTrue(player.getBlockPos().isWithinDistance(portal, 4), "Came out by its portal: at " + player.getBlockPos() + ", the portal at " + portal);
                    var inventory = player.getInventory();
                    if (scene != Scene.HELD) for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).isIn(ItemTags.PICKAXES)) inventory.setStack(i, ItemStack.EMPTY);
                    if (scene == Scene.MAKINGS) {
                        inventory.setStack(6, new ItemStack(Items.OAK_PLANKS, 5));
                        inventory.setStack(7, new ItemStack(Items.STICK, 4));
                    }
                    player.refreshPositionAndAngles(end.getX() + 0.5, end.getY() + (scene == Scene.HOGLIN ? PILLAR : 0), end.getZ() + 0.5, 180, 0);
                    player.fallDistance = 0;
                    if (scene == Scene.HOGLIN) {
                        var mob = new HoglinEntity(EntityType.HOGLIN, player.getServerWorld());
                        mob.refreshPositionAndAngles(end.getX() + 3.5, end.getY(), end.getZ() + 3.5, 90, 0);
                        mob.setPersistent();
                        mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(1000);
                        mob.setHealth(1000); // STAGED: past killing, and its blows do no harm: dead, the player shows nothing.
                        mob.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(0);
                        context.assertTrue(player.getServerWorld().spawnEntity(mob), "Hoglin set");
                        hoglin[0] = mob;
                    }
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) verdict[0] = judge(context, f, name, scene, p[0], hoglin[0], lines, set[0], watch, late);
                    if (verdict[0] == null) throw new GameTestException("Watching: " + (context.getTick() - set[0]));
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (hoglin[0] != null) hoglin[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Null while it is watched, empty when it did as meant, else what went wrong; set once. */
    private static String judge(TestContext context, NativePaidSkillsGameTests.Fixture f, String name, Scene scene, BlockPos portal, HoglinEntity hoglin,
                                List<String> lines, long set, int watch, String[] late) {
        var player = f.player();
        long after = context.getTick() - set;
        BlockPos end = portal.add(scene.along(), 0, scene.aside());
        boolean dead = player == null || player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
        boolean home = !dead && player.getServerWorld().getRegistryKey() == World.OVERWORLD;
        boolean turned = lines.stream().anyMatch(l -> l.contains(" turns back toward its Nether entry"));
        long moves = lines.stream().filter(l -> l.startsWith("Goal made no progress") && l.contains("; trying ")).count();
        boolean pickaxe = !dead && java.util.stream.IntStream.range(0, player.getInventory().size()).anyMatch(s -> player.getInventory().getStack(s).isIn(ItemTags.PICKAXES));
        if (hoglin != null && hoglin.isAlive()) {
            hoglin.setHealth(hoglin.getMaxHealth());
            if (!dead && after % 20 == 0) hoglin.setTarget(player); // STAGED: it stays after the player.
        }
        String failure = null;
        if (dead) failure = "Died";
        else switch (scene) {
            case TUNNEL, FAR -> {
                if (home) failure = late[0];
                else if (after >= HOME_WITHIN && late[0].isEmpty()) late[0] = "Not home in " + HOME_WITHIN + ": then at " + player.getBlockPos().subtract(portal).toShortString() + " from its portal";
                if (failure == null && after >= watch) failure = late[0];
            }
            case SHUT -> {
                if (home) failure = "STAGING ERROR: home through solid rock";
                else if (after >= watch) failure = moves == 0 ? "No move elsewhere" : player.getBlockPos().isWithinDistance(end, MOVED) ? "Still where it was" : "";
            }
            case MAKINGS -> failure = turned ? "Turned back with the makings" : pickaxe ? "" : after >= watch ? "No pickaxe made" : null;
            case HELD, HOGLIN -> failure = turned ? "Turned back" : home ? "Went home" : after >= watch ? "" : null;
        }
        if (failure == null) return null;
        String told = String.format(java.util.Locale.ROOT, "%s, %s: %d ticks after, health %.1f, %s, at %s from its portal, %s turned back, %d moves elsewhere%s", scene, name, after,
                dead ? 0 : player.getHealth(), home ? "home" : "not home", dead || home ? "-" : player.getBlockPos().subtract(portal).toShortString(), turned ? "it" : "not", moves,
                hoglin == null ? "" : String.format(java.util.Locale.ROOT, ", the hoglin %s %.1f off", hoglin.isAlive() ? "alive," : "gone,", dead ? -1 : hoglin.distanceTo(player)));
        KindredMod.LOGGER.info("Home for a pickaxe fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
        return failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at "))
                .map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList()));
    }

    private static final int WEST = -8, NORTH = -8, LOW = -8, HIGH = 34;

    /** Solid netherrack within one round of bedrock, a chamber round {@code portal}, and the tunnel: along x, then aside along z to its end. */
    private static void ground(ServerWorld world, BlockPos portal, Scene scene, boolean build) {
        int along = scene.along(), aside = scene.aside(), east = along + 6, south = aside + 6;
        for (int x = (portal.getX() + WEST) >> 4; x <= (portal.getX() + east) >> 4; x++)
            for (int z = (portal.getZ() + NORTH) >> 4; z <= (portal.getZ() + south) >> 4; z++) world.setChunkForced(x, z, build);
        if (!build) return;
        for (int x = WEST; x <= east; x++) for (int y = LOW; y <= HIGH; y++) for (int z = NORTH; z <= south; z++) {
            boolean shell = x == WEST || x == east || y == LOW || y == HIGH || z == NORTH || z == south;
            int over = scene.over(x);
            boolean open = Math.abs(x) <= 3 && y >= 0 && y <= 3 && z >= -3 && z <= 4
                    || x >= 0 && x <= along && z == 0 && y >= over && y <= over + 2 && !(scene == Scene.SHUT && x >= 4 && x <= 12)
                    || x == along && z >= 0 && z <= aside && y >= 0 && y <= 2
                    || scene.pit(x, z) && y >= -6 && y <= 3
                    || scene == Scene.HOGLIN && Math.abs(x - along) <= 4 && Math.abs(z - aside) <= 4 && y >= 0 && y <= 10 && !(x == along && z == aside && y < PILLAR);
            boolean bridge = scene.pit(x, z) && z == 0 && y == -1;
            world.setBlockState(portal.add(x, y, z), (shell ? Blocks.BEDROCK : bridge ? Blocks.COBBLESTONE : open ? Blocks.AIR : Blocks.NETHERRACK).getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
    }
}
