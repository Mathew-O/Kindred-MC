package dev.kindred.fabric;

import com.google.gson.JsonObject;
import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * In plain terms: a player below ground, badly hurt, with nothing to eat and no pickaxe, but the wood and stone for one in its pack. It makes the
 * pickaxe first and then climbs for food, rather than climb by hand or walk the open cave without.
 *
 * Technical: F-25c4gc, STAGED but the last. A cave five by five and three high, {@value #DEEP} below the top of a block of stone, a stair three high from it
 * to the sky; health {@value #HURT}, food 8, nothing to eat, by day, the Nether portal's goal.
 *
 * <p>MAKINGS: two logs, thirteen sticks, a stack of cobblestone. A pickaxe within {@value #WITHIN} ticks of the goal's start, its table back within
 * {@value #TABLE_WITHIN} more. SHORT, a guard: two sticks and three planks, a plank short of its table: for {@value #WATCH} ticks its wood stays as it is, and
 * it climbs for food. MOB, a guard: MAKINGS with no stair and a zombie after it from {@value #OFF} off along a
 * passage, slowed so that it is still coming at the end: for {@value #COMING} ticks nothing is begun.
 *
 * <p>REAL: e40c17's 606 Echo, kept at tick 177,140 of its game, on its own ground with its own memory and pack: one health, three sticks, a plank, a log and
 * 52 cobbled deepslate, climbing by hand; it died so at 197,698. A pickaxe within the replay's 1,200 ticks.
 */
public final class NativeHungryPickaxeGameTests implements FabricGameTest {
    static final int DEEP = 20, HURT = 5, WITHIN = 200, TABLE_WITHIN = 200, WATCH = 600, OFF = 12, COMING = 300, NONE_IN = 1200;
    /** Within this a mob after it keeps it from making one ({@code StrongholdLeg.PICKAXE_MOB_NEAR}). */
    static final double PICKAXE_MOB = 16;

    enum Scene { MAKINGS, SHORT, MOB }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "hungryPickaxe", tickLimit = 2000)
    public void hurtWithNothingToEatItMakesItsPickaxeBeforeItClimbs(TestContext context) { scene(context, "HungryMaker", Scene.MAKINGS); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "hungryPickaxeShort", tickLimit = 2000)
    public void aPlankShortItClimbsAsBefore(TestContext context) { scene(context, "HungryShort", Scene.SHORT); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "hungryPickaxeMob", tickLimit = 2000)
    public void withAZombieAfterItItBeginsNone(TestContext context) { scene(context, "HungryChased", Scene.MOB); }

    @GameTest(templateName = "kindred_gametest:f25c4gc/echo-177140", batchId = "hungryPickaxeReal", tickLimit = 2000)
    public void echoOnOneHealthMakesItsPickaxe(TestContext context) {
        JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c4gc/echo-177140.json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The kept moment could not be read", unreadable);
        }
        int[] ticks = {0};
        String[] verdict = {null};
        ReplayGameTests.play(context, replay, "f25c4gc-echo-177140", 1, replay.get("ticks").getAsInt(), body -> { }, body -> {
            if (verdict[0] != null) return verdict[0];
            ticks[0]++;
            if (body.isDead() || body.getHealth() <= 0) return verdict[0] = "died after " + ticks[0] + " ticks";
            if (count(body, s -> s.isIn(ItemTags.PICKAXES)) == 0) return null;
            KindredMod.LOGGER.info("HUNGRYPICKAXE real: made at {}, health {}", ticks[0], body.getHealth());
            return verdict[0] = "";
        });
    }

    private static int count(ServerPlayerEntity player, java.util.function.Predicate<ItemStack> of) {
        int n = 0;
        for (int s = 0; s < player.getInventory().size(); s++) if (of.test(player.getInventory().getStack(s))) n += player.getInventory().getStack(s).getCount();
        return n;
    }

    /** Pickaxes, logs, planks, sticks, tables. */
    private static List<Integer> held(ServerPlayerEntity player) {
        return List.of(count(player, s -> s.isIn(ItemTags.PICKAXES)), count(player, s -> s.isIn(ItemTags.LOGS)), count(player, s -> s.isIn(ItemTags.PLANKS)),
                count(player, s -> s.isOf(Items.STICK)), count(player, s -> s.isOf(Items.CRAFTING_TABLE)));
    }

    private static void scene(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " makes a pickaxe ");
        BlockPos[] origin = {null};
        int[] ticks = {0}, made = {-1}, light = {-1, 0};
        List<?>[] given = {null};
        ZombieEntity[] zombie = {null};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    if (origin[0] != null) return; // A step is asked again until it passes: the rock is laid once.
                    var world = context.getWorld();
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(20, 6, 12)).toImmutable();
                    // MOB: a passage west of the cave, for the zombie to come along.
                    BlockPos low = o.add(-18, -4, -6), high = o.add(28, DEEP - 1, 6);
                    FixtureGround.keep(context, low, high.up(4));
                    for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    for (BlockPos p : BlockPos.iterate(new BlockPos(low.getX(), high.getY() + 1, low.getZ()), high.up(4))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    for (BlockPos p : BlockPos.iterate(o.add(-2, 0, -2), o.add(2, 2, 2))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    if (scene != Scene.MOB) for (int k = 1; k <= DEEP; k++) for (int y = k; y <= k + 2; y++) world.setBlockState(o.add(2 + k, y, 0), Blocks.AIR.getDefaultState());
                    if (scene == Scene.MOB) for (BlockPos p : BlockPos.iterate(o.add(-15, 0, 0), o.add(-3, 2, 0))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    world.setTimeOfDay(1000);
                    f.player().refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its cave"))
                .createAndAdd(() -> {
                    if (given[0] != null) return;
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(6, scene == Scene.SHORT ? new ItemStack(Items.OAK_PLANKS, 3) : new ItemStack(Items.OAK_LOG, 2));
                    inventory.setStack(7, new ItemStack(Items.STICK, scene == Scene.SHORT ? 2 : 13));
                    player.setHealth(HURT);
                    player.getHungerManager().setSaturationLevel(0);
                    player.getHungerManager().setFoodLevel(8);
                    given[0] = held(player);
                    if (scene == Scene.MOB) {
                        BlockPos at = origin[0].add(-OFF, 0, 0);
                        zombie[0] = EntityType.ZOMBIE.create(context.getWorld());
                        zombie[0].refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                        zombie[0].setPersistent();
                        zombie[0].getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0.02); // STAGED: it comes, and is still coming at the end.
                        context.getWorld().spawnEntity(zombie[0]);
                        zombie[0].setTarget(player);
                    }
                    KindredMod.LOGGER.info("HUNGRYPICKAXE {}: sky light at the goal's start {}, sky seen {}", name, context.getWorld().getLightLevel(net.minecraft.world.LightType.SKY, player.getBlockPos().up()),
                            context.getWorld().isSkyVisible(player.getBlockPos().up()));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    tellLight(context, f.player(), name, lines, ticks[0], light);
                    if (verdict[0] == null) verdict[0] = judge(f, name, scene, origin[0], given[0], lines, ticks, made, zombie[0]);
                    if (verdict[0] == null) throw new GameTestException("Watching: " + ticks[0]);
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (zombie[0] != null) zombie[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Log only: the sky's light at the player's head at each choice of a step and as it first comes to 0, by which it knows itself below ground. */
    private static void tellLight(TestContext context, ServerPlayerEntity player, String name, List<String> lines, int at, int[] told) {
        if (player == null) return;
        int now = context.getWorld().getLightLevel(net.minecraft.world.LightType.SKY, player.getBlockPos().up());
        long choices = lines.stream().filter(l -> l.startsWith(name + " goal at ")).count();
        if (choices > told[1] || now == 0 && told[0] != 0) KindredMod.LOGGER.info("HUNGRYPICKAXE {}: sky light {} at tick {}, {}", name, now, at, choices > told[1] ? "a step chosen" : "come to 0");
        told[0] = now;
        told[1] = (int) choices;
    }

    /** Null while it is watched, empty when it did as meant, else what went wrong; set once. */
    private static String judge(NativePaidSkillsGameTests.Fixture f, String name, Scene scene, BlockPos origin, List<?> given, List<String> lines, int[] ticks, int[] made, ZombieEntity zombie) {
        var player = f.player();
        int at = ticks[0]++;
        String failure = null;
        if (player == null || player.isDead() || player.getHealth() <= 0) failure = "Died";
        else {
            boolean pickaxe = count(player, s -> s.isIn(ItemTags.PICKAXES)) > 0, changed = !held(player).equals(given);
            if (made[0] < 0 && pickaxe) made[0] = at;
            if (scene == Scene.MAKINGS) {
                // Watched on once it is late, so that the line tells a late one from none.
                if (made[0] < 0) failure = at >= NONE_IN ? "No pickaxe in " + NONE_IN + " ticks" : null;
                else if (made[0] > WITHIN) failure = "No pickaxe within " + WITHIN + " ticks, one later";
                else if (count(player, s -> s.isOf(Items.CRAFTING_TABLE)) == 1)
                    failure = lines.stream().anyMatch(l -> l.contains("before it climbs for food") && l.contains("(F-25c4gc)")) ? "" : "A pickaxe, and not by this rule's line";
                else if (at > made[0] + TABLE_WITHIN) failure = "Its table not back within " + TABLE_WITHIN + " more";
            } else if (changed) failure = "Begun";
            else if (scene == Scene.SHORT) {
                if (at >= WATCH) failure = lines.stream().anyMatch(l -> l.contains("Climb toward the surface for food")) ? "" : "No climb for food";
            } else if (!zombie.isAlive() || zombie.distanceTo(player) > PICKAXE_MOB) failure = "STAGING ERROR: the zombie no longer coming, " + zombie.distanceTo(player) + " off";
            else if (at >= COMING) failure = "";
            else zombie.setTarget(player); // STAGED: it does not lose it.
        }
        if (failure == null) return null;
        String told = name + ": at tick " + at + ", made at " + made[0] + ", " + (player == null ? "-" : player.getBlockPos().subtract(origin).toShortString() + ", health " + player.getHealth()
                + ", pickaxes, logs, planks, sticks, tables " + held(player)) + ", given " + given;
        KindredMod.LOGGER.info("HUNGRYPICKAXE {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
        return failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + told + "; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; "
                + String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList()));
    }
}
