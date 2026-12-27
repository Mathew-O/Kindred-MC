package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.item.Items;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * In plain terms: a player with gold to smelt puts its furnace down and smelts it, instead of taking the furnace along again
 * before it has been used, and putting it down again, for minutes on end (F-25c4hn).
 *
 * 303 Sol at tick 23,860 of e40c16's first arm, as its recording kept it: the ground 33 by 17 by 33, its bag with four raw gold, a
 * furnace and three coal. STAGED in two points everywhere: the hour is held, and stone lies under the recorded ground.
 * <ul>
 * <li>GOLD: the recording as it is. Its four gold are in its furnace, raw or smelted, within {@value #WITHIN} ticks.</li>
 * <li>NO_GOLD, STAGED: the raw gold taken from its bag and its furnace set down beside it. It takes the furnace along within
 * {@value #ALONG} ticks, as before.</li>
 * <li>LONG, STAGED: its furnace beside it, left down for its gold since more than 400 ticks ago and the gold still in its bag. It takes the furnace along
 * within {@value #ALONG} ticks and doesn't set it down for the gold again in the {@value #AFTER} after that (for raw iron it finds it may).</li>
 * <li>NIGHT, STAGED: the same with the furnace just set down, by night, when no smelting on its way is given. As LONG.</li>
 * <li>NO_FUEL, STAGED: nothing in its bag that burns. Its furnace is still in its bag at each of {@value #AFTER} ticks.</li>
 * <li>IRON_FIRST, STAGED: its furnace beside it, empty, as left by iron smelted in it long before. Its four gold are in it within
 * {@value #WITHIN} ticks. How long ago it was set down counts for nothing, so no age is staged.</li>
 * </ul>
 * NO_GOLD and NIGHT are guards, met on main too; GOLD, LONG, NO_FUEL and IRON_FIRST are bars for the change.
 */
public final class NativeFurnaceStaysForGoldGameTests implements FabricGameTest {
    static final int WITHIN = 1200, ALONG = 300, AFTER = 600;
    private static final String SCENE = "furnace-gold-303";

    enum Case { GOLD, NO_GOLD, LONG, NIGHT, NO_FUEL, IRON_FIRST }

    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "furnaceGold", tickLimit = 2400)
    public void itsGoldGoesIntoTheFurnaceItSetDownForIt(TestContext context) { run(context, "Smelter", Case.GOLD); }

    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "furnaceNoGold", tickLimit = 2400)
    public void withNoGoldItsEmptyFurnaceComesAlong(TestContext context) { run(context, "Goldless", Case.NO_GOLD); }

    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "furnaceLong", tickLimit = 2400)
    public void aFurnaceItsGoldDidNotGetIntoComesAlong(TestContext context) { run(context, "Waiter", Case.LONG); }

    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "furnaceNight", tickLimit = 2400)
    public void byNightItsFurnaceComesAlong(TestContext context) { run(context, "Nightly", Case.NIGHT); }

    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "furnaceNoFuel", tickLimit = 2400)
    public void withNothingToBurnItsFurnaceStaysInItsBag(TestContext context) { run(context, "Fuelless", Case.NO_FUEL); }

    @GameTest(templateName = "kindred_gametest:" + SCENE, skyAccess = true, batchId = "furnaceIronFirst", tickLimit = 2400)
    public void itsGoldGoesIntoTheFurnaceItsIronWasIn(TestContext context) { run(context, "Ironfirst", Case.IRON_FIRST); }

    private static void run(TestContext context, String name, Case kase) {
        JsonObject state = read();
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, 2300, ReplayGameTests.edits(state));
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        var at = state.getAsJsonArray("at");
        Vec3d start = Vec3d.of(box).add(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
        long hour = kase == Case.NIGHT ? 15_000 : state.get("timeOfDay").getAsLong();
        boolean beside = kase == Case.NO_GOLD || kase == Case.LONG || kase == Case.NIGHT || kase == Case.IRON_FIRST;
        // Ticks watched; when its furnace was first down, and first taken along; how often it was set down for the gold.
        int[] watched = {0}, down = {-1}, along = {-1}, times = {0};
        boolean[] held = {true};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // The corner the fixture made its body in, back to the recorded ground.
                    var ground = world.getStructureTemplateManager().getTemplate(Identifier.of("kindred_gametest", SCENE)).orElseThrow();
                    ground.place(world, box, box, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);
                    var size = ground.getSize();
                    ReplayGameTests.groundUnder(world, box, size.getX(), size.getZ(), SCENE);
                    long before = world.getTimeOfDay();
                    FixtureGround.whenDone(context, () -> world.setTimeOfDay(before));
                    world.setTimeOfDay(hour);
                    var player = f.player();
                    player.refreshPositionAndAngles(start.x, start.y, start.z, state.get("yaw").getAsFloat(), state.get("pitch").getAsFloat());
                    player.setVelocity(Vec3d.ZERO);
                    ReplayGameTests.restore(player, state);
                    var inventory = player.getInventory();
                    inventory.remove(stack -> beside && stack.isOf(Items.FURNACE) || kase == Case.NO_GOLD && stack.isOf(Items.RAW_GOLD)
                            || kase == Case.NO_FUEL && AbstractFurnaceBlockEntity.canUseAsFuel(stack), -1, player.playerScreenHandler.getCraftingInput());
                    if (f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) != 1) throw new GameTestException("Goal not accepted");
                    var campaign = f.runtime.campaignForTest(f.id);
                    var dropped = campaign.restoreMemory(state.getAsJsonObject("memory"), box, size.getX(), size.getY(),
                            world.getServer().getTicks(), state.get("dimension").getAsString());
                    if (beside) {
                        BlockPos cell = beside(world, player.getBlockPos());
                        world.setBlockState(cell, Blocks.FURNACE.getDefaultState());
                        campaign.placedWorkstation(cell);
                        if (kase == Case.LONG) campaign.heldForGoldForTest(cell, world.getServer().getTicks() - PortalRunCampaign.GOLD_HELD_TICKS - 1);
                        held[0] = false;
                        down[0] = 0;
                    }
                    KindredMod.LOGGER.info("FURNACEGOLD {} begins, {} raw gold, {} of its memory dropped", kase, inventory.count(Items.RAW_GOLD), dropped.size());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(hour);
                    var player = f.player();
                    if (player == null || !player.isAlive()) throw new GameTestException("The player died");
                    int t = ++watched[0];
                    boolean has = player.getInventory().count(Items.FURNACE) > 0;
                    // For raw iron it found meanwhile it may: only a furnace set down with none in its bag is one for the gold.
                    if (held[0] && !has && player.getInventory().count(Items.RAW_IRON) == 0) {
                        times[0]++;
                        if (down[0] < 0) down[0] = t;
                    }
                    if (!held[0] && has && along[0] < 0) along[0] = t;
                    held[0] = has;
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    String now = kase + " after " + t + " ticks: down first at " + down[0] + ", along first at " + along[0] + ", set down " + times[0] + " time(s); "
                            + (bots.isEmpty() ? "" : bots.getFirst().goalProgress()) + " @ " + player.getBlockPos().subtract(box).toShortString();
                    boolean met = switch (kase) {
                        case GOLD, IRON_FIRST -> t % 5 == 0 && t <= WITHIN && goldIn(context, box) >= 4;
                        case NO_GOLD -> along[0] > 0 && along[0] <= ALONG;
                        case LONG, NIGHT -> along[0] > 0 && along[0] <= ALONG && t >= along[0] + AFTER;
                        case NO_FUEL -> t >= AFTER;
                    };
                    // Set down again, or at all with nothing to burn: missed for good, said with what it did.
                    if ((kase == Case.LONG || kase == Case.NIGHT || kase == Case.NO_FUEL) && times[0] > 0) ReplayGameTests.failNow(context, "Set down: " + now);
                    context.assertTrue(met, now);
                    KindredMod.LOGGER.info("FURNACEGOLD met: {}", now);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The gold in furnaces on the recorded ground, raw or made. */
    private static int goldIn(TestContext context, BlockPos box) {
        int gold = 0;
        for (BlockPos at : BlockPos.iterate(box, box.add(32, 16, 32))) {
            if (context.getWorld().getBlockState(at).isOf(Blocks.FURNACE) && context.getWorld().getBlockEntity(at) instanceof AbstractFurnaceBlockEntity furnace) {
                if (furnace.getStack(0).isOf(Items.RAW_GOLD)) gold += furnace.getStack(0).getCount();
                if (furnace.getStack(2).isOf(Items.GOLD_INGOT)) gold += furnace.getStack(2).getCount();
            }
        }
        return gold;
    }

    /** An open cell beside it, on solid ground. */
    private static BlockPos beside(net.minecraft.server.world.ServerWorld world, BlockPos feet) {
        for (int dy : new int[] {0, 1, -1}) for (Direction way : Direction.Type.HORIZONTAL) {
            BlockPos cell = feet.offset(way).up(dy);
            if (world.getBlockState(cell).isAir() && world.getBlockState(cell.down()).isSolidBlock(world, cell.down())) return cell;
        }
        throw new GameTestException("No open cell beside it for its furnace");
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
