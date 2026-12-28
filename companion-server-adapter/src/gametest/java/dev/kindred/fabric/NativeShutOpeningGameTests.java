package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Map;

/**
 * In plain terms: a player that swam up out of its tunnel into a flooded cave, saw no air and came back, shuts the hole behind it and digs on
 * in the dry, and doesn't swim up there for the rest of the game (F-25c4eo7).
 *
 * <ul>
 * <li>SHORECAVE, STAGED: 8675309 Echo of e40c19 at the end of its tunnel under a lake's shore, as at tick 59,690; its bag and what it knew as kept at
 * tick 147,100, on the ground kept then laid over the ground its seed makes. Water is held in by glass at the sides, sandstone stands for the 44 blocks of
 * sand that hang over the water there and would come down as they are laid, rock lies round it, the hour is held. Alive, on dry ground, {@value #AWAY} blocks or more from where it began, at a step of its own work, within {@value #WITHIN} ticks. One
 * ground: forty plays are forty of one cave.</li>
 * <li>NO_PICKAXE, FEW_BLOCKS, STAGED: the same with no pickaxe, or seven blocks to put. Nothing is refused and nothing shut: it swims up and comes back
 * {@value #ROUNDS} times within {@value #WATCHED} ticks, as ever.</li>
 * <li>NOT_TURNED, STAGED: with a pickaxe and blocks, a way under water it has not turned back from is swum, within {@value #SWUM} ticks.</li>
 * </ul>
 */
public final class NativeShutOpeningGameTests implements FabricGameTest {
    static final int WITHIN = 3600, AWAY = 16, ROUNDS = 3, WATCHED = 2400, SWUM = 400;
    private static final String SCENE = "shorecave-8675309";
    /** Rock laid round the scene, along and under it, and how high over the flat ground the scene stands. */
    private static final int ROCK = 12, ROCK_UNDER = 8, UP = 14;

    enum Case { SHORECAVE, NO_PICKAXE, FEW_BLOCKS }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "shutOpening", tickLimit = WITHIN + 700)
    public void itShutsTheOpeningItSwamOutBy(TestContext context) { run(context, "Shorecave", Case.SHORECAVE); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "shutOpeningNoPickaxe", tickLimit = WATCHED + 700)
    public void withNoPickaxeItSwimsAsEver(TestContext context) { run(context, "Pickless", Case.NO_PICKAXE); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "shutOpeningFewBlocks", tickLimit = WATCHED + 700)
    public void withFewBlocksItSwimsAsEver(TestContext context) { run(context, "Sevenbricks", Case.FEW_BLOCKS); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "shutOpeningNotTurned", tickLimit = SWUM + 500)
    public void aWayItDidNotTurnBackFromIsSwum(TestContext context) { walk(context, "Swimmer"); }

    private static void run(TestContext context, String name, Case kase) {
        JsonObject state = read();
        int limit = kase == Case.SHORECAVE ? WITHIN : WATCHED;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, limit + 600, ReplayGameTests.edits(state));
        var made = state.getAsJsonArray("sceneOrigin");
        var kept = state.getAsJsonArray("origin");
        BlockPos plot = context.getAbsolutePos(BlockPos.ORIGIN);
        BlockPos box = new BlockPos(plot.getX() + 4000, plot.getY() + UP, plot.getZ()).toImmutable();
        BlockPos old = box.add(kept.get(0).getAsInt() - made.get(0).getAsInt(), kept.get(1).getAsInt() - made.get(1).getAsInt(), kept.get(2).getAsInt() - made.get(2).getAsInt());
        // The wet end of its tunnel.
        Vec3d from = Vec3d.ofBottomCenter(box.add(202 - made.get(0).getAsInt(), 47 - made.get(1).getAsInt(), 234 - made.get(2).getAsInt()));
        int[] watched = {0}, wet = {0}, rounds = {0}, shut = {0};
        boolean[] up = {false};
        double[] far = {0};
        long[] laid = {0};
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var ground = world.getStructureTemplateManager().getTemplate(Identifier.of("kindred_gametest", SCENE)).orElseThrow();
                    BlockPos end = box.add(ground.getSize()).add(-1, -1, -1);
                    BlockPos low = box.add(-ROCK, -ROCK_UNDER, -ROCK), high = end.add(ROCK, 0, ROCK);
                    FixtureGround.farGround(context, low, high);
                    // Rock to the lake's level; over it the air there was.
                    int lake = box.getY() + SeaWayOut.SEA_TOP - made.get(1).getAsInt();
                    for (BlockPos p : BlockPos.iterate(low, high.withY(lake))) {
                        boolean inside = p.getY() >= box.getY() && p.getX() >= box.getX() && p.getX() <= end.getX() && p.getZ() >= box.getZ() && p.getZ() <= end.getZ();
                        if (!inside) world.setBlockState(p, Blocks.STONE.getDefaultState(), Block.FORCE_STATE);
                    }
                    ground.place(world, box, box, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);
                    long hour = world.getTimeOfDay();
                    FixtureGround.whenDone(context, () -> world.setTimeOfDay(hour));
                    world.setTimeOfDay(1_000);
                    laid[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    player.refreshPositionAndAngles(from.x, from.y, from.z, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.setAir(player.getMaxAir());
                    player.fallDistance = 0;
                    context.assertTrue(context.getTick() - laid[0] >= 100, "Its light and its water settling");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ReplayGameTests.restore(player, state);
                    player.setAir(player.getMaxAir());
                    var inventory = player.getInventory();
                    if (kase == Case.NO_PICKAXE) inventory.remove(stack -> stack.isIn(ItemTags.PICKAXES), -1, player.playerScreenHandler.getCraftingInput());
                    if (kase == Case.FEW_BLOCKS) {
                        inventory.remove(stack -> stack.getItem() instanceof net.minecraft.item.BlockItem, -1, player.playerScreenHandler.getCraftingInput());
                        inventory.insertStack(new ItemStack(Items.COBBLESTONE, 7));
                    }
                    if (f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) != 1) throw new GameTestException("Goal not accepted");
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.seaTopForTest(box.getY() + SeaWayOut.SEA_TOP - made.get(1).getAsInt());
                    campaign.restoreMemory(state.getAsJsonObject("memory"), old, 33, 17, context.getWorld().getServer().getTicks(), state.get("dimension").getAsString());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    var player = f.player();
                    int t = ++watched[0];
                    if (player == null || !player.isAlive()) FixtureGround.failNow(context, "It died after " + t + " ticks; last " + last[0]);
                    String step = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!step.equals(last[0]) && step.contains("shut the opening")) shut[0]++;
                    last[0] = step;
                    double off = player.getPos().distanceTo(from);
                    far[0] = Math.max(far[0], off);
                    if (player.isSubmergedInWater()) wet[0]++;
                    // Up in the cave, and back at the height of its tunnel.
                    if (player.getY() >= from.y + 4) up[0] = true;
                    else if (up[0] && player.getY() < from.y + 1.5) {
                        up[0] = false;
                        rounds[0]++;
                    }
                    String now = kase + " after " + t + " ticks at " + player.getBlockPos().subtract(box).toShortString() + ", " + String.format(Locale.ROOT, "%.1f off, farthest %.1f", off, far[0])
                            + ", up and back " + rounds[0] + " time(s), under water " + wet[0] + " ticks, asked to shut it " + shut[0] + " time(s), health " + player.getHealth() + ": " + step;
                    if (kase != Case.SHORECAVE && shut[0] > 0) FixtureGround.failNow(context, "Shut: " + now);
                    if (t > limit) FixtureGround.failNow(context, "Not met: " + now);
                    boolean met = kase == Case.SHORECAVE ? off >= AWAY && player.isOnGround() && !player.isTouchingWater() && NativeCleftDiveGameTests.ownWork(step) : rounds[0] >= ROUNDS;
                    context.assertTrue(met, "Not yet: " + now);
                    KindredMod.LOGGER.info("OPENING met: {}", now);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A shaft with air over it, a passage two high under water three down and four along, and a dry room; with a pickaxe and blocks, its walk may be refused. */
    private static void walk(TestContext context, String name) {
        boolean afloat = true;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, SWUM + 400);
        BlockPos o = context.getAbsolutePos(new BlockPos(20, 6, 20)).toImmutable();
        // Unfinished: to a cell in the rock behind the dry room. Else to the dry room itself.
        BlockPos goal = afloat ? o.add(10, 4, 0) : o.add(20, 4, 0);
        int[] n = {0, 0};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos low = o.add(-3, -1, -4), high = o.add(24, 8, 4);
                    FixtureGround.keep(context, low, high);
                    for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    for (int x = 4; x <= 8; x++) for (int y = 1; y <= (x == 4 || x == 8 ? 3 : 2); y++) world.setBlockState(o.add(x, y, 0), Blocks.WATER.getDefaultState());
                    for (int x = afloat ? 4 : 1; x <= 11; x++) if (x <= 4 || x >= 8) for (int y = 4; y <= 6; y++) world.setBlockState(o.add(x, y, 0), Blocks.AIR.getDefaultState());
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.IRON_PICKAXE));
                    player.getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + (afloat ? 4.5 : 1.5), o.getY() + (afloat ? 3.2 : 4), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (player == null || !player.isAlive()) FixtureGround.failNow(context, "Drowned: " + seen);
                    BlockPos at = player.getBlockPos().subtract(o);
                    String doing = String.valueOf(f.runtime.nativeActivityStatus(Actor.console(), f.id));
                    boolean there = at.getX() >= 9 && at.getY() >= 4 && player.isOnGround();
                    if (!there && n[0] % 20 == 0 && !doing.contains("native_goto")) f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(goal.getX()),
                            "y", String.valueOf(goal.getY()), "z", String.valueOf(goal.getZ()), "range", "1", "partial", "true", "shuts", "true"));
                    if (player.isSubmergedInWater()) n[1]++;
                    if (n[0]++ % 20 == 0) seen.append(n[0]).append(": ").append(at.toShortString()).append(" air ").append(player.getAir()).append("; ");
                    if (n[0] > SWUM) FixtureGround.failNow(context, "Not there: " + seen);
                    context.assertTrue(there, "On its way: " + seen);
                    context.assertTrue(n[1] > 0, "There, but not under water: " + seen);
                    KindredMod.LOGGER.info("OPENING {}: there after {} ticks, {} under water", name, n[0], n[1]);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static JsonObject read() {
        var file = FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/recorded/" + SCENE + ".json"))
                .orElseThrow(() -> new GameTestException("No recording for " + SCENE));
        try {
            return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new GameTestException("The recording does not read: " + unreadable);
        }
    }
}
