package dev.kindred.fabric;

import com.google.gson.JsonObject;
import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: a player shut in by soft rock in the Nether, with no pickaxe and nothing to make one of, digs its way out by hand. It breaks no
 * hard rock so, lets no lava in, and where there is no way out it gives up for a while and still eats, fights and goes home.
 *
 * Technical: F-25c6n25, STAGED, every case.
 *
 * <p>The two REAL cases: main-t76's 202 Sol, kept at ticks 180,680 and 260,980 of its game, on its own ground with its own memory, the sticks, the plank and
 * the table taken from its pack (STAGED). Each passes once it is {@value #OUT} blocks from where it stood, alive, within the replay's 4,800 ticks.
 *
 * <p>The others cross by their own portal and are set aside of it as in {@link NativeNetherWayHomeGameTests}, no pickaxe, sticks or wood in the pack.
 * POCKET: a pocket in solid netherrack {@value #ACROSS} along and {@value #OVER} above the portal, hurt and hungry, so that it asks for home. LAVA: the same
 * with three lava sources by the straight stair down. CAVE: {@value #CAVE_OVER} above, a cave too deep to step into between. All three pass in the
 * Overworld again within {@value #HOME_WITHIN} ticks, CAVE within {@value #CAVE_WITHIN}, alive, no lava where none was laid.
 *
 * <p>The guards. WALL: POCKET with a wall of nether brick from end to end of the block before the portal: after {@value #LONG_WATCH} ticks it has dug
 * by hand, no brick is broken, and it is alive. MAKINGS: planks and sticks in the pack: home, a pickaxe made, no dig by hand. HARD: a pocket in basalt and
 * blackstone: after {@value #WATCH} ticks no dig by hand has begun. EAT, FIGHT and HOME: a pocket with two blocks of netherrack round it and bedrock round that. It
 * gives up, by its line or by no block dug for {@value #DONE} ticks, the room dug out; then, within {@value #REST} ticks, it eats what it is given, kills the zombie set beside it, or goes home by a way that is opened.
 */
public final class NativeNetherByHandGameTests implements FabricGameTest {
    static final int ACROSS = 14, OVER = 6, CAVE_OVER = 12, OUT = 12, WATCH = 600, LONG_WATCH = 2400, HOME_WITHIN = 3600, CAVE_WITHIN = 4400, REST = 600, GIVES_UP_WITHIN = 3000, WALL_AT = 7, DONE = 200;
    static final List<BlockPos> SPRINGS = NativeNetherWayHomeGameTests.SPRINGS;

    enum Scene {
        POCKET, LAVA, CAVE, WALL, MAKINGS, HARD, EAT, FIGHT, HOME;
        boolean shut() { return this == EAT || this == FIGHT || this == HOME; }
        int over() { return this == CAVE ? CAVE_OVER : shut() ? 0 : OVER; }
        int side() { return this == CAVE ? 18 : 8; }
        int high() { return over() + 6; }
        boolean goesHome() { return this == POCKET || this == LAVA || this == CAVE || this == MAKINGS; }
        /** Well and fed at first, so that it looks for its fortress and does not ask for home. */
        boolean well() { return this == EAT || this == FIGHT; }
    }

    @GameTest(templateName = "kindred_gametest:f25c6n25/sol-180680", batchId = "netherHandRealA", tickLimit = 5600)
    public void solInItsPocketByTheFortressDigsOut(TestContext context) { real(context, "sol-180680"); }

    @GameTest(templateName = "kindred_gametest:f25c6n25/sol-260980", batchId = "netherHandRealB", tickLimit = 5600)
    public void solOverTheFortressDigsOut(TestContext context) { real(context, "sol-260980"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHandPocket", tickLimit = 4800)
    public void aboveItsPortalItDigsHomeByHand(TestContext context) { run(context, "HandPocket", Scene.POCKET); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHandLava", tickLimit = 4800)
    public void withLavaByTheStraightWayItGetsHomeByHand(TestContext context) { run(context, "HandLava", Scene.LAVA); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHandCave", tickLimit = 4800)
    public void overACaveItGetsHomeByHand(TestContext context) { run(context, "HandCave", Scene.CAVE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHandWall", tickLimit = 4800)
    public void itBreaksNoFortressWallByHand(TestContext context) { run(context, "HandWall", Scene.WALL); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHandMakings", tickLimit = 4800)
    public void withTheMakingsItMakesAPickaxeAndDigsNothingByHand(TestContext context) { run(context, "HandMakings", Scene.MAKINGS); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHandHard", tickLimit = 4800)
    public void inBasaltAndBlackstoneItBeginsNoDigByHand(TestContext context) { run(context, "HandHard", Scene.HARD); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHandEat", tickLimit = 4800)
    public void withNoWayOutItRestsAndStillEats(TestContext context) { run(context, "HandEat", Scene.EAT); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHandFight", tickLimit = 4800)
    public void withNoWayOutItRestsAndStillFights(TestContext context) { run(context, "HandFight", Scene.FIGHT); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHandHome", tickLimit = 4800)
    public void withNoWayOutItRestsAndGoesHomeOnceItCan(TestContext context) { run(context, "HandHome", Scene.HOME); }

    private static void real(TestContext context, String which) {
        JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c6n25/" + which + ".json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The kept moment could not be read", unreadable);
        }
        Vec3d[] from = {null};
        String[] verdict = {null};
        ReplayGameTests.play(context, replay, "f25c6n25-" + which, 1, replay.get("ticks").getAsInt(), body -> from[0] = body.getPos(), body -> {
            if (verdict[0] != null) return verdict[0];
            if (body.isDead() || body.getHealth() <= 0) return verdict[0] = "died";
            if (from[0] == null || body.getPos().distanceTo(from[0]) < OUT) return null;
            KindredMod.LOGGER.info("Nether by-hand fixture: AS MEANT: {} {} is {} from where it stood, health {}", which, body.getName().getString(),
                    String.format(java.util.Locale.ROOT, "%.1f", body.getPos().distanceTo(from[0])), body.getHealth());
            return verdict[0] = "";
        });
    }

    private static int count(ServerPlayerEntity player, java.util.function.Predicate<ItemStack> of) {
        int n = 0;
        for (int s = 0; s < player.getInventory().size(); s++) if (of.test(player.getInventory().getStack(s))) n += player.getInventory().getStack(s).getCount();
        return n;
    }

    private static boolean food(ItemStack stack) { return stack.contains(DataComponentTypes.FOOD); }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 4700);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_goto BLOCKED", " makes ", " digs ", " leaves its dig ", " gives up its dig ");
        BlockPos[] p = {null};
        long[] dug = {-1, 0};
        MobEntity[] mob = {null};
        long[] arrived = {-1}, set = {-1}, gaveUp = {-1};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    BlockPos portal = p[0] = NativeFortressWalkGameTests.standFor(lit);
                    FixtureGround.keep(context, nether, portal.add(-9, -7, -scene.side() - 1), portal.add(24, scene.high() + 1, scene.side() + 1));
                    ground(nether, portal, scene, true);
                    NativeFortressWalkGameTests.portal(context, nether, portal);
                    FixtureGround.whenDone(context, () -> ground(nether, portal, scene, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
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
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out by its portal: at " + player.getBlockPos() + ", the portal at " + p[0]);
                    // STAGED: no pickaxe, nothing to eat, and no makings but MAKINGS's own.
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (food(inventory.getStack(i)) || inventory.getStack(i).isIn(ItemTags.PICKAXES)) inventory.setStack(i, ItemStack.EMPTY);
                    if (scene == Scene.MAKINGS) {
                        inventory.setStack(6, new ItemStack(Items.OAK_PLANKS, 5));
                        inventory.setStack(7, new ItemStack(Items.STICK, 28));
                    }
                    player.getHungerManager().setSaturationLevel(scene.well() ? 5 : 0);
                    player.getHungerManager().setFoodLevel(scene.well() ? 20 : NativeBlazeWithdrawGameTests.FOOD);
                    player.setHealth(scene.well() ? 20 : NativeBlazeWithdrawGameTests.HURT);
                    player.fallDistance = 0;
                    BlockPos at = p[0].add(ACROSS, scene.over(), 0);
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) verdict[0] = judge(context, f, name, scene, p[0], lines, set[0], gaveUp, mob, dug);
                    if (verdict[0] == null) throw new GameTestException("Watching: " + (context.getTick() - set[0]));
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (mob[0] != null && mob[0].isAlive()) mob[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Null while it is watched, empty when it did as meant, else what went wrong; set once. */
    private static String judge(TestContext context, NativePaidSkillsGameTests.Fixture f, String name, Scene scene, BlockPos portal, List<String> lines, long set,
                                long[] gaveUp, MobEntity[] mob, long[] dug) {
        var player = f.player();
        long now = context.getTick(), after = now - set;
        var nether = context.getWorld().getServer().getWorld(World.NETHER);
        boolean dead = player == null || player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
        boolean home = !dead && player.getServerWorld().getRegistryKey() == World.OVERWORLD;
        boolean byHand = lines.stream().anyMatch(l -> l.contains(" by hand ") && l.contains("(F-25c6n25)"));
        long clears = lines.stream().filter(l -> l.startsWith(name + " goal at ") && l.contains(": clear ") && l.contains(" by hand")).count();
        if (clears > dug[1]) {
            dug[0] = now;
            dug[1] = clears;
        }
        String failure = null;
        if (dead) failure = "Died";
        else if (scene.goesHome()) {
            if (home) failure = stray(nether, portal, scene) > 0 ? "Lava let in" : scene != Scene.MAKINGS ? ""
                    : byHand ? "A dig by hand with the makings in its pack" : count(player, s -> s.isIn(ItemTags.PICKAXES)) == 0 ? "Home, and no pickaxe made" : "";
            else if (after >= (scene == Scene.CAVE ? CAVE_WITHIN : HOME_WITHIN)) failure = "Not home";
        } else if (scene == Scene.WALL) {
            if (home) failure = "STAGING ERROR: home through the wall";
            else if (after >= LONG_WATCH) failure = bricksGone(nether, portal, scene) > 0 ? "A brick of the wall broken" : byHand ? "" : "No dig by hand";
        } else if (scene == Scene.HARD) {
            if (byHand) failure = "A dig by hand in hard rock";
            else if (home) failure = "STAGING ERROR: home out of hard rock";
            else if (after >= WATCH) failure = "";
        } else if (gaveUp[0] < 0) {
            if (home) failure = "STAGING ERROR: home out of bedrock";
            else if (lines.stream().anyMatch(l -> l.startsWith(name + " leaves its dig by hand ") || l.startsWith(name + " gives up its dig by hand ") && l.contains("; it rests"))
                    || dug[0] >= 0 && now - dug[0] >= DONE) {
                gaveUp[0] = now;
                if (scene == Scene.EAT) {
                    player.getHungerManager().setSaturationLevel(0);
                    player.getHungerManager().setFoodLevel(8);
                    player.getInventory().insertStack(new ItemStack(Items.COOKED_BEEF, 4));
                } else if (scene == Scene.FIGHT) {
                    BlockPos feet = player.getBlockPos();
                    BlockPos beside = BlockPos.stream(feet.add(-2, 0, -2), feet.add(2, 0, 2)).map(BlockPos::toImmutable)
                            .filter(c -> !c.equals(feet) && nether.isAir(c) && nether.isAir(c.up()) && !nether.isAir(c.down()))
                            .max(java.util.Comparator.comparingDouble(c -> c.getSquaredDistance(feet))).orElse(null);
                    if (beside == null) failure = "STAGING ERROR: no room for the zombie";
                    else {
                        mob[0] = EntityType.ZOMBIE.create(nether);
                        mob[0].refreshPositionAndAngles(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5, 0, 0);
                        mob[0].setPersistent();
                        nether.spawnEntity(mob[0]);
                        mob[0].setTarget(player);
                    }
                } else for (int x = 3; x <= ACROSS; x++) for (int y = 0; y <= 2; y++) for (int z = -1; z <= 1; z++)
                    nether.setBlockState(portal.add(x, y, z), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            } else if (after >= GIVES_UP_WITHIN) failure = "Never gave up";
        } else {
            boolean did = scene == Scene.EAT ? count(player, NativeNetherByHandGameTests::food) < 4 && player.getHungerManager().getFoodLevel() > 8 : scene == Scene.FIGHT ? !mob[0].isAlive() : home;
            if (did) failure = "";
            else if (home) failure = "STAGING ERROR: home out of bedrock";
            else if (now - gaveUp[0] >= REST) failure = scene == Scene.EAT ? "Not eaten while it rests" : scene == Scene.FIGHT ? "Not fought while it rests" : "Not home while it rests";
        }
        if (failure == null) return null;
        String told = String.format(java.util.Locale.ROOT, "%s: %d ticks after, gave up at %d, by hand %s, health %.1f, at %s from its portal", name, after, gaveUp[0] < 0 ? -1 : gaveUp[0] - set,
                byHand, dead ? 0 : player.getHealth(), dead ? "-" : home ? "home" : player.getBlockPos().subtract(portal).toShortString());
        KindredMod.LOGGER.info("Nether by-hand fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
        return failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at "))
                .map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList()));
    }

    private static boolean laid(Scene scene, int x, int y, int z) { return scene == Scene.LAVA && SPRINGS.contains(new BlockPos(x, y, z)); }

    private static int stray(ServerWorld world, BlockPos portal, Scene scene) {
        int n = 0;
        for (int x = -7; x < 23; x++) for (int y = -5; y < scene.high(); y++) for (int z = 1 - scene.side(); z < scene.side(); z++)
            if (!laid(scene, x, y, z) && world.getFluidState(portal.add(x, y, z)).isIn(FluidTags.LAVA)) n++;
        return n;
    }

    private static int bricksGone(ServerWorld world, BlockPos portal, Scene scene) {
        int n = 0;
        for (int x = WALL_AT; x <= WALL_AT + 1; x++) for (int y = -5; y < scene.high(); y++) for (int z = 1 - scene.side(); z < scene.side(); z++)
            if (!world.getBlockState(portal.add(x, y, z)).isOf(Blocks.NETHER_BRICKS)) n++;
        return n;
    }

    /** What stands at a cell of the block of ground, measured from the portal; one round of bedrock about it all. */
    private static BlockState at(Scene scene, int x, int y, int z) {
        int over = scene.over(), px = Math.abs(x - ACROSS);
        if (x == -8 || x == 23 || y == -6 || y == scene.high() || Math.abs(z) == scene.side()) return Blocks.BEDROCK.getDefaultState();
        if (Math.abs(x) <= 3 && y >= 0 && y <= 3 && z >= -3 && z <= 4) return Blocks.AIR.getDefaultState();
        if (px <= 1 && y >= over && y <= over + 2 && Math.abs(z) <= 1) return Blocks.AIR.getDefaultState();
        // Two of netherrack round the pocket, and bedrock.
        if (scene.shut()) return (px <= 3 && y >= over - 2 && y <= over + 4 && Math.abs(z) <= 3 ? Blocks.NETHERRACK : Blocks.BEDROCK).getDefaultState();
        if (scene == Scene.CAVE && x >= -6 && x <= 19 && Math.abs(z) <= 5 && y >= 5 && y <= 8) return Blocks.AIR.getDefaultState();
        if (scene == Scene.WALL && (x == WALL_AT || x == WALL_AT + 1)) return Blocks.NETHER_BRICKS.getDefaultState();
        if (scene == Scene.HARD) return (x < ACROSS ? Blocks.BASALT : Blocks.BLACKSTONE).getDefaultState();
        return (laid(scene, x, y, z) ? Blocks.LAVA : Blocks.NETHERRACK).getDefaultState();
    }

    private static void ground(ServerWorld world, BlockPos portal, Scene scene, boolean build) {
        for (int x = (portal.getX() - 8) >> 4; x <= (portal.getX() + 23) >> 4; x++)
            for (int z = (portal.getZ() - scene.side()) >> 4; z <= (portal.getZ() + scene.side()) >> 4; z++) world.setChunkForced(x, z, build);
        if (!build) return;
        for (int x = -8; x <= 23; x++) for (int y = -6; y <= scene.high(); y++) for (int z = -scene.side(); z <= scene.side(); z++)
            world.setBlockState(portal.add(x, y, z), at(scene, x, y, z), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
    }
}
