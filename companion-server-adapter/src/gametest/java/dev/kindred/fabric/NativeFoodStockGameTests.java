package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * In plain terms: an AI player starting out beside a herd takes enough food for a trip below before it walks off, shares a
 * herd with a teammate, goes a real distance to look for game when none is about, and does not look for ever.
 *
 * Technical: F-25c4ej, slices A and B; the design and the criteria in {@code docs/evidence/F-25c4ej.md}. Of 15 first deaths
 * read (e40c12's four container seeds and e40c12r's 20261030), 11 had nothing left to eat; players that spawned beside
 * animals left them with 3 to 6 raw pieces, since the plan wants 3 items until a stone pickaxe is held; and the look for game
 * was one walk of about 13 blocks where the first game was 87 to 182 off. Food is counted in points, as each stack gives.
 *
 * STAGED, all: a level field of grass on solid stone, walled, day held, no hostile mobs; still cows (no AI).
 * <ul>
 *   <li><b>Herd</b> (A): a player with a stone sword and nothing else (so no work below yet, as at a spawn), {@value #HERD}
 *   cows in sight within 20. Judged at its first goal step that is no part of getting food once it has struck a cow or has
 *   meat: fails if it then holds under {@value #STOCK} points, or takes {@value #HERD_CAP} ticks or more, or dies.</li>
 *   <li><b>Shared</b> (A): two such players, a teammate each, beside the same {@value #HERD} cows. Judged when both have
 *   taken that step: fails if either then holds under {@value #LOW} points, or if either ever holds {@value #STOCK} or more
 *   while the other holds under {@value #LOW}.</li>
 *   <li><b>Far</b> (B): the iron's kit, no food, the field a strip {@value #STRIP} wide, four cows {@value #FAR} blocks down it.
 *   Judged at the first step of its iron's work: fails if it holds under {@value #LOW} points, or dies.</li>
 *   <li><b>None</b> (B): as Far with no cows. Fails if its iron's work has not begun in {@value #NONE_CAP} ticks (the look's
 *   three minutes and a tenth over; two until slice E gave each life three of its own, the lead's), or it dies.</li>
 *   <li><b>Flesh</b> (C): a full pack, {@value #FLESH} rotten flesh its only surplus, nothing else to eat, not hungry. Its
 *   fewest over {@value #FLESH_WATCH} ticks is judged: fails unless it is {@value #FLESH_LEFT}, so it must drop some and keep some.</li>
 *   <li><b>Fleshfed</b> (C, a guard): the same with 16 raw beef. Fails unless its fewest is none: with food enough it makes room
 *   as before.</li>
 * </ul>
 * NOT TESTED (told apart, not a pass) when the judged step never comes in {@value #WATCH} ticks.
 */
public final class NativeFoodStockGameTests implements FabricGameTest {
    static final int STOCK = 24, LOW = 12, HERD = 8, FAR = 100, STRIP = 21;
    static final int HERD_CAP = 1800, NONE_CAP = 3960, WATCH = 6000;
    static final int FLESH = 10, FLESH_LEFT = 4, FLESH_WATCH = 300;
    /** The middle of the herd's field, and how far it runs each way. */
    private static final int MID = 60, FIELD = 30;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "foodStockHerd", tickLimit = WATCH + 800)
    public void startingOutBesideAHerdItTakesFoodForATripBeforeItWalksOff(TestContext context) {
        herd(context, "Herdsolo", null);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "foodStockShared", tickLimit = WATCH + 800)
    public void besideOneHerdWithATeammateNeitherIsLeftShort(TestContext context) {
        herd(context, "Herdone", "Herdtwo");
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "foodStockFar", tickLimit = WATCH + 800)
    public void withNoGameAboutItLooksFarEnoughToFindSomeBeforeItsWorkBelow(TestContext context) {
        strip(context, "Foodfar", true);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "foodStockNone", tickLimit = WATCH + 800)
    public void withNoGameAnywhereItGoesToItsWorkWithinItsLooksTime(TestContext context) {
        strip(context, "Foodnone", false);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "foodStockFlesh", tickLimit = FLESH_WATCH + 600)
    public void shortOfFoodWithAFullPackItKeepsALittleRottenFlesh(TestContext context) {
        flesh(context, "Fleshpoor", 0, FLESH_LEFT);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "foodStockFleshfed", tickLimit = FLESH_WATCH + 600)
    public void withFoodEnoughItDropsItsRottenFleshToMakeRoom(TestContext context) {
        flesh(context, "Fleshfed", 16, 0);
    }

    private static void flesh(TestContext context, String name, int beef, int left) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, FLESH_WATCH + 500);
        int[] ticks = {0}, fewest = {FLESH};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 8, MID));
                    ground(context, context.getWorld(), o.add(-FIELD, 0, -FIELD), o.add(FIELD, 0, FIELD));
                    set(f.player(), o);
                    var inventory = f.player().getInventory();
                    for (int slot = 0; slot < 36; slot++) inventory.setStack(slot, new ItemStack(Items.GLASS, 64));
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(20, new ItemStack(Items.ROTTEN_FLESH, FLESH));
                    if (beef > 0) inventory.setStack(21, new ItemStack(Items.BEEF, beef));
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().isOnGround(), "Set in place");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    if (verdict[0] == null) {
                        fewest[0] = Math.min(fewest[0], f.player().getInventory().count(Items.ROTTEN_FLESH));
                        if (++ticks[0] < FLESH_WATCH) throw new GameTestException("Watching: " + ticks[0]);
                        String told = "its fewest rotten flesh " + fewest[0] + " of " + FLESH + ", wanted " + left;
                        verdict[0] = fewest[0] == left ? "" : told;
                        KindredMod.LOGGER.info("Food stock fixture ({}): {}; {}", name, fewest[0] == left ? "ok" : "wrong", told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void herd(TestContext context, String name, String mateName) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 700);
        UUID[] ids = new UUID[2];
        long[] started = {-1};
        int players = mateName == null ? 1 : 2;
        long[] left = {-1, -1};
        int[] held = {0, 0};
        String[] step = {"", ""}, verdict = {null}, hoard = {null};
        boolean[] began = {false, false};
        List<CowEntity> cows = new ArrayList<>();
        var run = context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    ids[0] = f.id;
                    if (mateName != null) f.runtime.createNative(f.source, mateName);
                })
                .createAndAdd(() -> {
                    var statuses = f.runtime.nativeStatuses(Actor.console());
                    context.assertTrue(statuses.size() == players && statuses.stream().allMatch(s -> s.connected()), "All here");
                    for (var status : statuses) if (!status.id().equals(f.id)) ids[1] = status.id();
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 8, MID));
                    ground(context, world, o.add(-FIELD, 0, -FIELD), o.add(FIELD, 0, FIELD));
                    for (int i = 0; i < HERD; i++) cows.add(cow(context, world, o.add(10 + 2 * (i / 4), 0, -3 + 2 * (i % 4))));
                    for (int i = 0; i < players; i++) {
                        var player = body(f, ids[i]);
                        set(player, o.add(0, 0, 2 * i));
                        player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    }
                })
                .createAndAdd(() -> {
                    for (int i = 0; i < players; i++) context.assertTrue(body(f, ids[i]).isOnGround(), "Set in place");
                    for (int i = 0; i < players; i++) context.assertTrue(f.runtime.startGoal(f.source, ids[i], SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    started[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    long since = context.getTick() - started[0];
                    if (verdict[0] == null) {
                        for (int i = 0; i < players; i++) {
                            var player = body(f, ids[i]);
                            if (player == null || !player.isAlive()) { verdict[0] = "Died: " + (i == 0 ? name : mateName) + " at " + since; break; }
                            int points = points(player);
                            if (left[i] >= 0) continue;
                            held[i] = points;
                            String progress = progress(f, ids[i]);
                            if (points > 0 || food(progress) && progress.contains("Hunt ")) began[i] = true;
                            if (began[i] && !food(progress) && !progress.isEmpty()) { left[i] = since; step[i] = progress; }
                        }
                        if (verdict[0] == null && players == 2 && hoard[0] == null) {
                            int a = points(body(f, ids[0])), b = points(body(f, ids[1]));
                            if (a >= STOCK && b < LOW || b >= STOCK && a < LOW) hoard[0] = "at " + since + " ticks, " + a + " and " + b;
                        }
                        boolean all = left[0] >= 0 && (players == 1 || left[1] >= 0);
                        if (verdict[0] == null && all) {
                            int need = players == 1 ? STOCK : LOW;
                            verdict[0] = held[0] < need || players == 2 && held[1] < need ? "Walked off short of food"
                                    : players == 1 && left[0] >= HERD_CAP ? "Took too long at the herd" : hoard[0] != null ? "Stocked up with its teammate short" : "";
                        }
                        if (verdict[0] == null && since >= WATCH) verdict[0] = "NOT TESTED: never walked off";
                        if (verdict[0] == null) throw new GameTestException("Watching: " + since);
                        String told = name + " left at " + left[0] + " holding " + held[0] + " points (" + step[0] + ")"
                                + (players == 2 ? "; " + mateName + " left at " + left[1] + " holding " + held[1] + " (" + step[1] + "); hoard " + hoard[0] : "")
                                + "; cows left " + cows.stream().filter(CowEntity::isAlive).count() + " of " + HERD;
                        KindredMod.LOGGER.info("Food stock fixture ({}): {}; {}", name, verdict[0].isEmpty() ? "ok" : verdict[0], told);
                        if (!verdict[0].isEmpty()) verdict[0] = GameTestMessages.cap(verdict[0] + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"));
        run.completeIfSuccessful();
    }

    private static void strip(TestContext context, String name, boolean game) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 700);
        long[] started = {-1};
        String[] verdict = {null};
        int[] far = {0};
        BlockPos[] from = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(new BlockPos(8, 8, MID));
                    ground(context, world, o.add(-6, 0, -STRIP / 2), o.add(FAR + 9, 0, STRIP / 2));
                    if (game) for (int i = 0; i < 4; i++) cow(context, world, o.add(FAR + 2 * (i / 2), 0, -1 + 2 * (i % 2)));
                    var player = f.player();
                    set(player, o);
                    from[0] = o;
                    Item[] kit = {new Item(Items.STONE_PICKAXE, 1), new Item(Items.STONE_PICKAXE, 1), new Item(Items.STONE_SWORD, 1), new Item(Items.COBBLESTONE, 32),
                            new Item(Items.STICK, 8), new Item(Items.COAL, 8), new Item(Items.CRAFTING_TABLE, 1), new Item(Items.FURNACE, 1), new Item(Items.TORCH, 16)};
                    for (int i = 0; i < kit.length; i++) player.getInventory().setStack(i, new ItemStack(kit[i].item(), kit[i].count()));
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().isOnGround(), "Set in place");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    started[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    if (verdict[0] == null) {
                        long since = context.getTick() - started[0];
                        var player = f.player();
                        String progress = progress(f, f.id);
                        if (player != null) far[0] = Math.max(far[0], (int) Math.sqrt(player.getBlockPos().getSquaredDistance(from[0])));
                        int points = player == null ? 0 : points(player);
                        if (player == null || !player.isAlive()) verdict[0] = "Died";
                        else if (progress.startsWith("Iron: Mine iron ore")) verdict[0] = game && points < LOW ? "Went to its work short of food" : "";
                        else if (!game && since >= NONE_CAP) verdict[0] = "Still looking past its time";
                        else if (since >= WATCH) verdict[0] = "NOT TESTED: never went to its work";
                        if (verdict[0] == null) throw new GameTestException("Watching: " + since);
                        String told = "at " + since + " ticks holding " + points + " points, " + far[0] + " blocks out at the farthest (" + progress + ")";
                        KindredMod.LOGGER.info("Food stock fixture ({}): {}; {}", name, verdict[0].isEmpty() ? "ok" : verdict[0], told);
                        if (!verdict[0].isEmpty()) verdict[0] = GameTestMessages.cap(verdict[0] + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private record Item(net.minecraft.item.Item item, int count) { }

    private static String progress(NativePaidSkillsGameTests.Fixture f, UUID id) {
        return f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
    }

    /** A step of getting food, by its words: the hunt, its walks and pickups, a look for animals, cooking, and waits for a drop. */
    private static boolean food(String progress) {
        for (String word : new String[] {"Hunt ", "Approach ", "Pick up", "last saw game", "saw game", "animals", "Food", "Cook", "food", "drop to settle", "Starting"}) {
            if (progress.contains(word)) return true;
        }
        return false;
    }

    private static ServerPlayerEntity body(NativePaidSkillsGameTests.Fixture f, UUID id) {
        return f.runtime.nativeStatuses(Actor.console()).stream().filter(s -> s.id().equals(id)).findFirst()
                .map(s -> f.source.getServer().getPlayerManager().getPlayer(s.nativeId())).orElse(null);
    }

    /** The food points it holds: what each stack of food it would eat gives, as it is (raw meat raw). */
    static int points(ServerPlayerEntity player) {
        int n = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            var food = stack.get(DataComponentTypes.FOOD);
            if (stack.isEmpty() || food == null || stack.isOf(Items.ROTTEN_FLESH) || stack.isOf(Items.SPIDER_EYE)
                    || stack.isOf(Items.POISONOUS_POTATO) || stack.isOf(Items.PUFFERFISH) || stack.isOf(Items.CHICKEN)) continue;
            n += stack.getCount() * food.nutrition();
        }
        return n;
    }

    static void set(ServerPlayerEntity player, BlockPos at) {
        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
        player.getInventory().clear();
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
        player.getHungerManager().setSaturationLevel(5);
    }

    /** Grass on solid stone from {@code a} to {@code b}, open to the sky, walled four high; stone for eight under it. */
    static void ground(TestContext context, ServerWorld world, BlockPos a, BlockPos b) {
        world.setTimeOfDay(1000);
        FixtureGround.keep(context, a.add(-1, -9, -1), b.add(1, 5, 1));
        FixtureGround.simulated(context, a, b);
        for (BlockPos p : BlockPos.iterate(a.add(-1, -9, -1), b.add(1, 5, 1))) {
            int y = p.getY() - a.getY();
            boolean edge = p.getX() < a.getX() || p.getX() > b.getX() || p.getZ() < a.getZ() || p.getZ() > b.getZ();
            world.setBlockState(p, y < -1 ? Blocks.STONE.getDefaultState() : y == -1 ? Blocks.GRASS_BLOCK.getDefaultState()
                    : edge && y < 4 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
        }
    }

    static CowEntity cow(TestContext context, ServerWorld world, BlockPos at) {
        CowEntity cow = EntityType.COW.create(world);
        cow.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        cow.setAiDisabled(true);
        cow.setPersistent();
        world.spawnEntity(cow);
        FixtureGround.whenDone(context, () -> { if (cow.isAlive()) cow.discard(); });
        return cow;
    }
}
