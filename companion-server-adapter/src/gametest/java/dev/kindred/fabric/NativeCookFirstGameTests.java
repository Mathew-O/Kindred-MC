package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a hurt, hungry player with raw beef, a furnace and coal in its bag and nothing after it cooks the beef before it eats it, and goes on with its
 * furnace in its bag (F-25c4ea2).
 *
 * STAGED throughout: a pen of bedrock seventeen across, open to the sky, with six blocks of ground in it; the portal goal; its bag as each
 * case gives it, and once its goal has run for {@value #READY} ticks its beef, its health and its hunger. All but NIGHT hold the hour at morning.
 * <ul>
 * <li>HURT: 8 health, food 12, three beef. At 19 health or more with the bar at 17 or more within {@value #WITHIN} ticks, its furnace in its bag: by what the
 * meal did, not by what it ate. Raw, three beef can't take it there.</li>
 * <li>HUNGRY: the same at food 4. One piece raw, the others cooked; the bar at 17 or more, its furnace in its bag.</li>
 * <li>ZOMBIE: a zombie that doesn't stir eight blocks off, seen. No furnace set down in {@value #RAW} ticks, and it eats raw.</li>
 * <li>NO_FUEL: nothing that burns. As ZOMBIE.</li>
 * <li>KEPT_WOOD: no coal, and only the planks its plan keeps. As ZOMBIE, its planks untouched.</li>
 * <li>COMES: a zombie set seven blocks off once its furnace is lit. It lives, and has its furnace and all its meat, cooked, raw or eaten, within {@value #BACK}
 * ticks.</li>
 * <li>NIGHT: night falls once its furnace is lit. As COMES.</li>
 * <li>SHUT_IN, on other ground: below ground, walled in from a creeper; then 8 health, food 12 and three beef. No cooking begun and no furnace set down in
 * {@value #RAW} ticks. When it eats is said, not asked: with or without this rule the wait behind its wall ranks over a meal.</li>
 * </ul>
 */
public final class NativeCookFirstGameTests implements FabricGameTest {
    static final int READY = 20, WITHIN = 1_500, RAW = 400, BACK = 2_400;

    enum Case { HURT, HUNGRY, ZOMBIE, NO_FUEL, KEPT_WOOD, COMES, NIGHT }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "cookFirstHurt", tickLimit = 3_000)
    public void hurtWithRawBeefAndAFurnaceItCooksBeforeItEats(TestContext context) { run(context, "Griller", Case.HURT); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "cookFirstHungry", tickLimit = 3_000)
    public void tooHungryToRunItEatsOneRawAndCooksTheOthers(TestContext context) { run(context, "Starver", Case.HUNGRY); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "cookFirstZombie", tickLimit = 3_000)
    public void withAZombieInSightItSetsNoFurnaceDown(TestContext context) { run(context, "Watcher", Case.ZOMBIE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "cookFirstNoFuel", tickLimit = 3_000)
    public void withNothingToBurnItEatsItRaw(TestContext context) { run(context, "Coalless", Case.NO_FUEL); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "cookFirstKeptWood", tickLimit = 3_000)
    public void theWoodItsPlanKeepsIsNoFuelForItsMeal(TestContext context) { run(context, "Woodkeeper", Case.KEPT_WOOD); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "cookFirstComes", tickLimit = 4_000)
    public void aZombieComesAsItCooksAndItHasItsFurnaceAndMeatAfter(TestContext context) { run(context, "Beset", Case.COMES); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "cookFirstNight", tickLimit = 4_000)
    public void nightFallsAsItCooksAndItTakesItsFurnaceAndMeatAlong(TestContext context) { run(context, "Dusker", Case.NIGHT); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "cookFirstShutIn", tickLimit = 3_000)
    public void walledInFromADangerItBeginsNoCooking(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        PortalRunCampaign[] campaign = new PortalRunCampaign[1];
        net.minecraft.entity.mob.CreeperEntity[] creeper = new net.minecraft.entity.mob.CreeperEntity[1];
        BlockPos[] at = new BlockPos[1];
        int[] settle = {0}, watched = {0}, eaten = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Walled"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().age > 80, "Standing, past the join's grace"))
                .createAndAdd(() -> {
                    // As NativePortalCampaignGameTests' wall before a cave: the dead end of a tunnel in rock, one cell of passage south, a dark cave beyond.
                    var world = context.getWorld();
                    BlockPos p = f.player().getBlockPos().toImmutable();
                    at[0] = p;
                    FixtureGround.keep(context, p.add(-4, -2, -3), p.add(4, 5, 6));
                    for (int x = -3; x <= 3; x++) for (int z = -2; z <= 5; z++) for (int y = -1; y <= 3; y++) {
                        boolean air = x == 0 && (z == 0 || z == 1) && (y == 0 || y == 1) || Math.abs(x) <= 2 && z >= 2 && z <= 4 && y >= 0 && y <= 2;
                        world.setBlockState(p.add(x, y, z), (air ? Blocks.AIR : Blocks.STONE).getDefaultState());
                    }
                    var inventory = f.player().getInventory();
                    inventory.clear();
                    Item[] bag = {Items.STONE_SWORD, Items.STONE_PICKAXE, Items.FURNACE, Items.CRAFTING_TABLE};
                    for (int slot = 0; slot < bag.length; slot++) inventory.setStack(slot, new ItemStack(bag[slot]));
                    inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 16));
                    inventory.setStack(5, new ItemStack(Items.COAL, 4));
                    campaign[0] = f.runtime.campaignForTest(f.id);
                })
                .createAndAdd(() -> context.assertTrue(++settle[0] >= 20, "Light settles"))
                .createAndAdd(() -> {
                    creeper[0] = EntityType.CREEPER.create(context.getWorld());
                    creeper[0].refreshPositionAndAngles(at[0].getX() + 0.5, at[0].getY(), at[0].getZ() + 4.5, 180, 0);
                    creeper[0].setPersistent();
                    context.getWorld().spawnEntity(creeper[0]);
                    creeper[0].setTarget(f.player());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(campaign[0].shutInForTest() && !context.getWorld().getBlockState(at[0].south()).isAir()
                        && !context.getWorld().getBlockState(at[0].south().up()).isAir(), "Walled in: " + f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().insertStack(new ItemStack(Items.BEEF, 3));
                    player.setHealth(8);
                    player.getHungerManager().setFoodLevel(12);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    int t = ++watched[0], raw = player.getInventory().count(Items.BEEF);
                    if (raw < 3 && eaten[0] < 0) eaten[0] = t;
                    String now = "SHUT_IN after " + t + " ticks: " + player.getHealth() + " health, bar " + player.getHungerManager().getFoodLevel() + ", " + raw + " raw, first eaten at "
                            + eaten[0] + ", walled in " + campaign[0].shutInForTest() + ", begun " + campaign[0].cooksForTest()[0] + "; "
                            + f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress();
                    if (player.getInventory().count(Items.FURNACE) == 0 && t <= RAW) ReplayGameTests.failNow(context, "Its furnace set down: " + now);
                    if (campaign[0].cooksForTest()[0] > 0) ReplayGameTests.failNow(context, "Its cooking begun: " + now);
                    context.assertTrue(t >= RAW, now);
                    KindredMod.LOGGER.info("COOKFIRST met: {}", now);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> creeper[0].discard())
                .completeIfSuccessful();
    }

    private static void run(TestContext context, String name, Case kase) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        PortalRunCampaign[] campaign = new PortalRunCampaign[1];
        boolean raw = kase == Case.ZOMBIE || kase == Case.NO_FUEL || kase == Case.KEPT_WOOD, called = kase == Case.COMES || kase == Case.NIGHT;
        int[] begun = {0}, watched = {0}, down = {-1}, lit = {-1};
        long[] hour = {1000};
        BlockPos[] at = new BlockPos[1];
        ZombieEntity[] zombie = new ZombieEntity[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().age > 80, "Standing, past the join's grace"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos p = f.player().getBlockPos().up(6).toImmutable();
                    at[0] = p;
                    FixtureGround.keep(context, p.add(-10, -7, -10), p.add(10, 8, 10));
                    for (BlockPos c : BlockPos.iterate(p.add(-10, -7, -10), p.add(10, 8, 10))) {
                        int ring = Math.max(Math.abs(c.getX() - p.getX()), Math.abs(c.getZ() - p.getZ())), dy = c.getY() - p.getY();
                        world.setBlockState(c, (ring > 8 ? (ring == 9 && dy <= 5 ? Blocks.BEDROCK : Blocks.AIR) : dy == -7 ? Blocks.BEDROCK : dy < -1 ? Blocks.STONE
                                : dy == -1 ? Blocks.GRASS_BLOCK : Blocks.AIR).getDefaultState());
                    }
                    long before = world.getTimeOfDay();
                    FixtureGround.whenDone(context, () -> world.setTimeOfDay(before));
                    world.setTimeOfDay(hour[0]);
                    var player = f.player();
                    player.refreshPositionAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    Item[] tools = {Items.STONE_SWORD, Items.STONE_PICKAXE, Items.FURNACE};
                    for (int slot = 0; slot < tools.length; slot++) inventory.setStack(slot, new ItemStack(tools[slot]));
                    inventory.setStack(4, new ItemStack(Items.CRAFTING_TABLE));
                    inventory.setStack(5, new ItemStack(Items.COBBLESTONE, 16));
                    if (kase == Case.KEPT_WOOD) inventory.setStack(6, new ItemStack(Items.OAK_PLANKS, 6));
                    else if (kase != Case.NO_FUEL) inventory.setStack(6, new ItemStack(Items.COAL, 4));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    if (kase == Case.ZOMBIE) {
                        zombie(context, zombie, p.add(8, 0, 0));
                        zombie[0].setAiDisabled(true);
                    }
                    campaign[0] = f.runtime.campaignForTest(f.id);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(++begun[0] >= READY, "Its goal under way"))
                .createAndAdd(() -> {
                    // Its meal now, its plan running as in a game: before that, the eating asks no plan.
                    var player = f.player();
                    player.getInventory().insertStack(new ItemStack(Items.BEEF, 3));
                    player.setHealth(called ? 16 : 8);
                    player.getHungerManager().setFoodLevel(kase == Case.HUNGRY ? 4 : 12);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(hour[0]);
                    var player = f.player();
                    if (player == null || !player.isAlive()) throw new GameTestException(kase + ": the player died");
                    int t = ++watched[0];
                    var bag = player.getInventory();
                    boolean furnace = bag.count(Items.FURNACE) > 0;
                    if (!furnace && down[0] < 0) down[0] = t;
                    if (lit[0] < 0 && !furnace && burning(context, at[0])) {
                        lit[0] = t;
                        if (kase == Case.NIGHT) hour[0] = 14_000;
                        if (kase == Case.COMES) zombie(context, zombie, at[0].add(0, 0, player.getBlockZ() > at[0].getZ() ? -6 : 6));
                    }
                    int rawHeld = bag.count(Items.BEEF), cooked = bag.count(Items.COOKED_BEEF), bar = player.getHungerManager().getFoodLevel();
                    int[] cooks = campaign[0].cooksForTest();
                    String now = kase + " after " + t + " ticks: " + player.getHealth() + " health, bar " + bar + ", " + rawHeld + " raw, " + cooked + " cooked, furnace "
                            + (furnace ? "in its bag" : "down") + ", first down at " + down[0] + ", lit at " + lit[0] + ", begun " + cooks[0] + " done " + cooks[1] + " let go " + cooks[2]
                            + "; " + (f.runtime.panelBots(dev.kindred.core.Actor.console()).isEmpty() ? "" : f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress());
                    boolean met = switch (kase) {
                        case HURT -> player.getHealth() >= 19 && bar >= 17 && furnace;
                        case HUNGRY -> bar >= 17 && furnace;
                        case ZOMBIE, NO_FUEL, KEPT_WOOD -> t >= RAW && rawHeld < 3;
                        case COMES -> lit[0] > 0 && furnace && (zombie[0] == null || !zombie[0].isAlive()) && !lying(context, at[0]);
                        case NIGHT -> lit[0] > 0 && t > lit[0] + 100 && furnace && !lying(context, at[0]);
                    };
                    if (raw && down[0] > 0) ReplayGameTests.failNow(context, "Its furnace set down: " + now);
                    if (kase == Case.KEPT_WOOD && bag.count(Items.OAK_PLANKS) < 6) ReplayGameTests.failNow(context, "Its kept wood burnt or used: " + now);
                    if (!met && t > (called ? BACK : raw ? RAW + 200 : WITHIN)) ReplayGameTests.failNow(context, "Not met: " + now);
                    context.assertTrue(met, now);
                    KindredMod.LOGGER.info("COOKFIRST met: {}", now);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> { if (zombie[0] != null) zombie[0].discard(); })
                .completeIfSuccessful();
    }

    private static void zombie(TestContext context, ZombieEntity[] zombie, BlockPos at) {
        var world = context.getWorld();
        zombie[0] = EntityType.ZOMBIE.create(world);
        zombie[0].refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        zombie[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET)); // No burning by day.
        zombie[0].setPersistent();
        world.spawnEntity(zombie[0]);
    }

    /** A furnace burning in the pen. */
    private static boolean burning(TestContext context, BlockPos p) {
        for (BlockPos c : BlockPos.iterate(p.add(-8, -6, -8), p.add(8, 3, 8))) {
            var state = context.getWorld().getBlockState(c);
            if (state.isOf(Blocks.FURNACE) && state.get(net.minecraft.block.AbstractFurnaceBlock.LIT)) return true;
        }
        return false;
    }

    /** Beef, raw or cooked, or a furnace left in the pen. */
    private static boolean lying(TestContext context, BlockPos p) {
        var world = context.getWorld();
        for (BlockPos c : BlockPos.iterate(p.add(-8, -6, -8), p.add(8, 3, 8))) if (world.getBlockState(c).isOf(Blocks.FURNACE)) return true;
        return !world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(p).expand(10),
                item -> item.getStack().isOf(Items.BEEF) || item.getStack().isOf(Items.COOKED_BEEF) || item.getStack().isOf(Items.FURNACE)).isEmpty();
    }
}
