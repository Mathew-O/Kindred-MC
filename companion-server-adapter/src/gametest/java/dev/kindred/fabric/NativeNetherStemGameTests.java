package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/**
 * In plain terms: in the Nether with no pickaxe, but stone and sticks for one, a player cuts a stem close by, makes its table and its pickaxe, and goes on.
 * Not with a pickaxe in its pack, not across lava, and not up to a hoglin.
 *
 * Technical: F-25c4io, STAGED, after e40c22's 202 Echo. It crosses by its own portal to an open floor of netherrack walled and roofed in bedrock, and is set {@value #FROM}
 * along with 15 sticks and 64 cobbled deepslate, no pickaxe, table, planks nor logs, fed and whole. A crimson stem six high stands {@value #OFF} on. No mob but the case's own.
 * <ul>
 * <li>ECHO: the moment 202 Echo was kept in at tick 192,340, played again by the replay harness, its mobs as kept: a pickaxe held, alive, within {@value #MADE} ticks.</li>
 * <li>STEM: a pickaxe held within {@value #MADE} ticks; its table in its pack within {@value #BACK} more; a step of its trip again within {@value #ONWARD} of the pickaxe.</li>
 * <li>FULL: the same with no slot free.</li>
 * <li>HAS, a guard: a stone pickaxe held. No log of it cut in {@value #WATCH} ticks.</li>
 * <li>LAVA, a guard: lava three wide from wall to wall between. Never in it, alive, and a step of its trip its last at {@value #LONG} ticks.</li>
 * <li>HOGLIN, a guard: one by the stem that does nothing (no mind of its own). No log cut in {@value #MADE} ticks, and alive.</li>
 * <li>PASSING: as STEM, and as it sets out for the stem a hoglin stands in its sight for {@value #SEEN} ticks, with no mind of its own, and is gone (STAGED). A pickaxe held within {@value #MADE} ticks
 * after those it minds a hoglin it no longer sees.</li>
 * <li>CORNER: as PASSING, and from just before it stops minding the hoglin till {@value #HELD} ticks after, it is held in the corner of the hall, fifteen from the stem, as after three walks refused there (STAGED). The same.</li>
 * <li>FAR: as CORNER, held 20 blocks from the stem on its other side, no walk refused, as where its trip's own walk carried it (STAGED). The same.</li>
 * <li>ENDERMAN, a guard: one by the stem, its own mind, the player's pearls held already, so that its trip has no business with it. Never angry at the player, and the player alive, till it has its pickaxe and its table and is on its trip again, or {@value #MADE} ticks: what it looks at on its trip
 * is not this change's.</li>
 * </ul>
 */
public final class NativeNetherStemGameTests implements FabricGameTest {
    static final int FROM = 8, OFF = 8, MADE = 1200, BACK = 400, ONWARD = 600, WATCH = 600, LONG = 2400, SEEN = 60, HELD = 120, EAST = 27, SIDE = 12, HIGH = 11;

    enum Scene { STEM, FULL, HAS, LAVA, HOGLIN, PASSING, CORNER, FAR, ENDERMAN }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherStem", tickLimit = 4400)
    public void withStoneAndSticksItCutsAStemAndMakesItsPickaxe(TestContext context) { run(context, "Stemmer", Scene.STEM); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherStemFull", tickLimit = 4400)
    public void withItsPackFullItCutsAStemAndMakesItsPickaxe(TestContext context) { run(context, "Fuller", Scene.FULL); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherStemHas", tickLimit = 4400)
    public void withAPickaxeItLeavesTheStem(TestContext context) { run(context, "Haver", Scene.HAS); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherStemLava", tickLimit = 4400)
    public void acrossLavaItLeavesTheStemAndGoesOn(TestContext context) { run(context, "Banker", Scene.LAVA); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherStemHoglin", tickLimit = 4400)
    public void byAHoglinItLeavesTheStem(TestContext context) { run(context, "Hogshy", Scene.HOGLIN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherStemPassing", tickLimit = 4400)
    public void aHoglinPastItGoesForTheStemAgain(TestContext context) { run(context, "Patient", Scene.PASSING); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherStemCorner", tickLimit = 4400)
    public void whereItsWalksWereRefusedItGoesForTheStemAgain(TestContext context) { run(context, "Cornered", Scene.CORNER); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherStemFar", tickLimit = 4400)
    public void carriedOnByItsWayItGoesBackForTheStem(TestContext context) { run(context, "Carried", Scene.FAR); }

    /** A cell refused for its table as its own body stood in it is free again in {@value PortalRunCampaign#STOOD_IN} ticks; one refused for another reason is not (F-25c4io, FULL). */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherStemStoodIn", tickLimit = 600)
    public void aCellItStoodInIsNotSetAsideForItsTable(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 500);
        long[] since = {-1};
        BlockPos mine = context.getAbsolutePos(new BlockPos(2, 2, 2)), other = mine.south(3);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Stoodin"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> context.assertTrue(f.runtime.campaignForTest(f.id) != null && f.runtime.campaignForTest(f.id).lastTick() > 0, "Planning"))
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    since[0] = campaign.lastTick();
                    campaign.taskFinished(table(mine), false, since[0], NativePlaceAction.NO_EFFECT + NativePlaceAction.OWN_BODY);
                    campaign.taskFinished(table(other), false, since[0], NativePlaceAction.NO_EFFECT);
                    context.assertTrue(campaign.blocked(mine) && campaign.blocked(other), "Passed over at first");
                })
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    context.assertTrue(campaign.lastTick() > since[0] + PortalRunCampaign.STOOD_IN, "Waiting");
                    context.assertTrue(!campaign.blocked(mine), "Still set aside for its own body");
                    context.assertTrue(campaign.blocked(other), "The other cell free already");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static PortalRunCampaign.Task table(BlockPos at) {
        return new PortalRunCampaign.Task("native_place", java.util.Map.of("x", "" + at.getX(), "y", "" + at.getY(), "z", "" + at.getZ()), PortalRunCampaign.TABLE_LABEL);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherStemEnderman", tickLimit = 4400)
    public void byAnEndermanItAngersNone(TestContext context) { run(context, "Lowlook", Scene.ENDERMAN); }

    /** e40c22, seed 202, {@code replays/world/Echo-192340}: as kept, with its ground. */
    @GameTest(templateName = "kindred_gametest:f25c4io/echo-192340", batchId = "netherStemEcho", tickLimit = 2400)
    public void whereEchoStoodWithoutOneItMakesItsPickaxe(TestContext context) {
        com.google.gson.JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c4io/echo-192340.json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The kept moment could not be read", unreadable);
        }
        int[] t = {0};
        String[] verdict = {null};
        ReplayGameTests.play(context, replay, "f25c4io-echo-192340", 1, MADE + 200, body -> { }, body -> {
            if (verdict[0] != null) return verdict[0];
            t[0]++;
            boolean died = body.isDead() || body.getHealth() <= 0, made = !died && count(body, s -> s.isIn(ItemTags.PICKAXES)) > 0;
            if (!died && !made && t[0] < MADE) return null;
            verdict[0] = made ? "" : died ? "Died with no pickaxe" : "No pickaxe in " + MADE + " ticks";
            KindredMod.LOGGER.info("Nether stem fixture (ECHO): {}: {} ticks, health {}", made ? "AS MEANT" : verdict[0], t[0], died ? 0 : body.getHealth());
            return verdict[0];
        });
    }

    private static int count(ServerPlayerEntity player, java.util.function.Predicate<ItemStack> of) {
        int n = 0;
        for (int s = 0; s < player.getInventory().size(); s++) if (of.test(player.getInventory().getStack(s))) n += player.getInventory().getStack(s).getCount();
        return n;
    }

    private static BlockState at(Scene scene, int x, int y, int z) {
        if (x == -8 || x == EAST || y == -4 || y == HIGH || Math.abs(z) == SIDE) return Blocks.BEDROCK.getDefaultState();
        boolean channel = scene == Scene.LAVA && x >= FROM + 3 && x <= FROM + 5;
        if (y < 0) return (channel && y >= -2 ? Blocks.LAVA : Blocks.NETHERRACK).getDefaultState();
        int dx = x - FROM - OFF;
        if (dx == 0 && z == 0 && y < 6) return Blocks.CRIMSON_STEM.getDefaultState();
        return (y >= 5 && y <= 6 && Math.abs(dx) <= 1 && Math.abs(z) <= 1 ? Blocks.NETHER_WART_BLOCK : Blocks.AIR).getDefaultState();
    }

    private static void ground(ServerWorld world, BlockPos portal, Scene scene, boolean build) {
        for (int x = (portal.getX() - 8) >> 4; x <= (portal.getX() + EAST) >> 4; x++)
            for (int z = (portal.getZ() - SIDE) >> 4; z <= (portal.getZ() + SIDE) >> 4; z++) world.setChunkForced(x, z, build);
        if (!build) return;
        for (int x = -8; x <= EAST; x++) for (int y = -4; y <= HIGH; y++) for (int z = -SIDE; z <= SIDE; z++)
            world.setBlockState(portal.add(x, y, z), at(scene, x, y, z), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
    }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 4300);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " goal at ", "F-25c4io");
        BlockPos[] p = {null};
        MobEntity[] mob = {null};
        long[] arrived = {-1}, set = {-1}, made = {-1}, back = {-1}, onward = {-1};
        String[] verdict = {null};
        boolean[] lava = {false}, angry = {false};
        float[] low = {20};
        long[] came = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    BlockPos portal = p[0] = NativeFortressWalkGameTests.standFor(lit);
                    FixtureGround.keep(context, nether, portal.add(-9, -5, -SIDE - 1), portal.add(EAST + 1, HIGH + 1, SIDE + 1));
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
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER, "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    arrived[0] = context.getTick();
                })
                .createAndAdd(() -> { if (context.getTick() - arrived[0] < 40 || f.player().age <= 80) throw new GameTestException("Coming out"); })
                .createAndAdd(() -> {
                    var player = f.player();
                    var nether = player.getServerWorld();
                    var inventory = player.getInventory();
                    for (int s = 0; s < 36; s++) {
                        var stack = inventory.getStack(s);
                        if (stack.isIn(ItemTags.PICKAXES) || stack.isIn(ItemTags.PLANKS) || stack.isIn(ItemTags.LOGS) || stack.isIn(ItemTags.STONE_TOOL_MATERIALS) || stack.isOf(Items.STICK)
                                || stack.isOf(Items.CRAFTING_TABLE)) inventory.setStack(s, ItemStack.EMPTY);
                    }
                    inventory.insertStack(new ItemStack(Items.STICK, 15));
                    inventory.insertStack(new ItemStack(Items.COBBLED_DEEPSLATE, 64));
                    if (scene == Scene.HAS) inventory.insertStack(new ItemStack(Items.STONE_PICKAXE));
                    if (scene == Scene.FULL) {
                        Item[] fill = {Items.CLAY_BALL, Items.BRICK, Items.QUARTZ}; // On no list of junk, so that it throws none of it by itself (F-25c4dn1).
                        for (int s = 0, n = 0; s < 36; s++) if (inventory.getStack(s).isEmpty()) inventory.setStack(s, new ItemStack(fill[n++ % fill.length], 64));
                    }
                    // Its pearls held, or it goes for the enderman by its trip's own step.
                    if (scene == Scene.ENDERMAN) inventory.insertStack(new ItemStack(Items.ENDER_PEARL, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos from = p[0].add(FROM, 0, 0), stem = from.add(OFF, 0, 0);
                    player.refreshPositionAndAngles(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    if (scene == Scene.HOGLIN || scene == Scene.ENDERMAN) {
                        mob[0] = scene == Scene.HOGLIN ? EntityType.HOGLIN.create(nether) : EntityType.ENDERMAN.create(nether);
                        mob[0].refreshPositionAndAngles(stem.getX() + 1.5, stem.getY(), stem.getZ() + 2.5, 90, 0);
                        mob[0].setPersistent();
                        mob[0].setAiDisabled(scene == Scene.HOGLIN);
                        context.assertTrue(nether.spawnEntity(mob[0]), "The mob set");
                    }
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    BlockPos stem = p[0].add(FROM + OFF, 0, 0);
                    boolean dead = player == null || !player.isAlive();
                    if (!dead) {
                        var nether = player.getServerWorld();
                        for (var other : nether.getEntitiesByClass(MobEntity.class, new Box(p[0]).expand(48), m -> m != mob[0])) other.discard();
                        lava[0] |= player.isInLava();
                        if (passes(scene) && came[0] < 0 && lines.stream().anyMatch(l -> l.contains("goes for a stem"))) {
                            came[0] = t;
                            mob[0] = EntityType.HOGLIN.create(nether);
                            mob[0].refreshPositionAndAngles(player.getX() + 3, p[0].getY(), player.getZ() + 5, 90, 0);
                            mob[0].setAiDisabled(true);
                            nether.spawnEntity(mob[0]);
                        } else if (mob[0] != null && passes(scene) && t - came[0] == SEEN) mob[0].discard();
                        if ((scene == Scene.CORNER || scene == Scene.FAR) && came[0] >= 0 && t - came[0] - SEEN - StrongholdLeg.HOGLIN_MINDED >= -10 && t - came[0] - SEEN - StrongholdLeg.HOGLIN_MINDED <= HELD) {
                            BlockPos corner = scene == Scene.FAR ? p[0].add(-1, 0, SIDE - 1) : p[0].add(EAST - 1, 0, SIDE - 1);
                            player.refreshPositionAndAngles(corner.getX() + 0.5, corner.getY(), corner.getZ() + 0.5, -90, 0);
                            if (scene == Scene.CORNER) f.runtime.campaignForTest(f.id).strandedForTest(corner);
                        }
                        low[0] = Math.min(low[0], player.getHealth());
                        angry[0] |= mob[0] instanceof EndermanEntity e && (e.isAngry() || e.getTarget() == player);
                        if (made[0] < 0 && scene != Scene.HAS && count(player, s -> s.isIn(ItemTags.PICKAXES)) > 0) made[0] = t;
                        if (made[0] >= 0 && back[0] < 0 && count(player, s -> s.isOf(Items.CRAFTING_TABLE)) > 0) back[0] = t;
                        if (made[0] >= 0 && onward[0] < 0 && onItsTrip(f)) onward[0] = t;
                    }
                    int cut = 0;
                    if (!dead) for (int y = 0; y < 6; y++) if (!player.getServerWorld().getBlockState(stem.up(y)).isIn(BlockTags.LOGS)) cut++;
                    if (verdict[0] == null) {
                        String failure = dead ? "Died" : lava[0] ? "In the lava" : switch (scene) {
                            case STEM, FULL -> made[0] < 0 ? t >= MADE ? "No pickaxe" : null : back[0] < 0 && t - made[0] >= BACK ? "Its table not back in its pack"
                                    : onward[0] < 0 && t - made[0] >= ONWARD ? "Not on its trip again" : back[0] >= 0 && onward[0] >= 0 ? "" : null;
                            case HAS, HOGLIN -> cut > 0 ? "The stem cut" : t >= (scene == Scene.HAS ? WATCH : MADE) ? "" : null;
                            case LAVA -> t < LONG ? null : onItsTrip(f) ? "" : "Not on its trip at the end";
                            case PASSING, CORNER, FAR -> made[0] >= 0 ? came[0] < 0 || made[0] < came[0] + SEEN ? "STAGING: no hoglin on its way" : "" : t >= SEEN + StrongholdLeg.HOGLIN_MINDED + 2 * MADE ? "No pickaxe" : null;
                            case ENDERMAN -> angry[0] ? "The enderman angered" : back[0] >= 0 && onward[0] >= 0 || t >= MADE ? "" : null;
                        };
                        if (failure == null) throw new GameTestException("Watching: " + t);
                        String told = String.format(Locale.ROOT, "%d ticks; pickaxe at %d, table back at %d, on at %d; %d logs cut, least health %.1f, angry %s; %s; %s", t, made[0], back[0], onward[0], cut, low[0],
                                angry[0], dead ? "-" : doing(f), String.join("; ", lines.stream().filter(l -> l.startsWith("F-25c4io")).limit(4).toList()));
                        KindredMod.LOGGER.info("Nether stem fixture ({}): {}: {}", scene, failure.isEmpty() ? "AS MEANT" : failure, told);
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.stream().filter(l -> l.contains(" goal at "))
                                .map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList()));
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (mob[0] != null) mob[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static boolean passes(Scene scene) { return scene == Scene.PASSING || scene == Scene.CORNER || scene == Scene.FAR; }

    /** A step of its search for a fortress itself, not one toward its pickaxe or its table under that head. */
    private static boolean onItsTrip(NativePaidSkillsGameTests.Fixture f) { return doing(f).contains(" for a fortress"); }

    private static String doing(NativePaidSkillsGameTests.Fixture f) { return f.runtime.panelBots(Actor.console()).getFirst().goalProgress(); }
}
