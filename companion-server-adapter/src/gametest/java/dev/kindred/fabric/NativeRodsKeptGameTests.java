package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.persistence.StoredNativePlayer;
import dev.kindred.core.guide.Objective;
import dev.kindred.core.survival.RodsKept;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: a player home from the Nether with a blaze rod puts it in a chest it sets by its portal before it goes back in.
 * So a death over there does not lose it, and with enough together it takes them out and makes its eyes.
 *
 * Technical: F-25c6i10. STAGED, all of them: at home by its own lit portal, on its own goal, the trip's gathering given up (but
 * for WOOD), its rods given, and a chest in its bag as it comes along with it (but for KEPT, NO_WOOD and WOOD). A death is given it once it is through. The bars are F-25c6i10's evidence page's,
 * fixed before any count.
 * <ul>
 * <li>KEPT: one rod, {@value #PLANKS} planks and no table; through, and killed there. The rod lies in a chest by the portal, and it counts it.</li>
 * <li>TOGETHER: two rods, as KEPT; then at home again with one rod more and six pearls: six eyes in its bag.</li>
 * <li>RESTART: as TOGETHER, the runtime stopped and started again between.</li>
 * <li>GONE: as KEPT, its chest taken away while it is over there: counted till it is back, then not, and it goes in again.</li>
 * <li>WALLED: three rods, as KEPT, its chest shut in bedrock while it is over there; then at home with six pearls: it says so
 * and goes in again.</li>
 * <li>NO_WOOD: one rod, no wood anywhere: through within {@link RodsKept#WAIT} ticks, its rod in its bag.</li>
 * <li>ZOMBIE: as KEPT with a zombie by the portal: no chest while it lives and is in sight.</li>
 * <li>PIGLIN: as KEPT with a zombified piglin standing by the portal, after nobody: its rod in its chest.</li>
 * <li>NARROW: as KEPT at the foot of a stair one wide in stone: through, and every cell of the stair still free.</li>
 * <li>WOOD: no rod; short of wood for its spare pickaxe, a trunk of seven logs by it: with a chest in its bag as it goes through.</li>
 * </ul>
 */
public final class NativeRodsKeptGameTests implements FabricGameTest {
    /** Ticks given to each trip through its portal, and to the end of it at home. */
    static final int THROUGH_BY = 2000, HOME_BY = 2400;

    /** Planks for a table, a chest and the sticks it makes before it has seen its portal. */
    static final int PLANKS = 16;

    enum Case { KEPT, TOGETHER, RESTART, GONE, WALLED, NO_WOOD, ZOMBIE, PIGLIN, NARROW, WOOD }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsKept", tickLimit = 8500)
    public void aRodBroughtHomeIsStillThereWhenItDiesOnItsNextTrip(TestContext context) { run(context, Case.KEPT); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsTogether", tickLimit = 8500)
    public void withAllItNeedsTogetherItTakesThemOutAndMakesItsEyes(TestContext context) { run(context, Case.TOGETHER); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsRestart", tickLimit = 8500)
    public void acrossARestartItStillKnowsWhatLiesInItsChest(TestContext context) { run(context, Case.RESTART); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsGone", tickLimit = 8500)
    public void itsChestGoneItCountsThemNoMoreAndGoesForOthers(TestContext context) { run(context, Case.GONE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsWalled", tickLimit = 8500)
    public void aChestItCannotGetToDoesNotHoldItUpForGood(TestContext context) { run(context, Case.WALLED); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsNoWood", tickLimit = 8500)
    public void withNoWoodForAChestItGoesThroughWithItsRod(TestContext context) { run(context, Case.NO_WOOD); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsZombie", tickLimit = 8500)
    public void withAZombieInSightItSetsNoChest(TestContext context) { run(context, Case.ZOMBIE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsPiglin", tickLimit = 8500)
    public void aZombifiedPiglinThatLeavesItAloneDoesNotKeepItFromIt(TestContext context) { run(context, Case.PIGLIN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsNarrow", tickLimit = 8500)
    public void atTheFootOfANarrowStairItsChestLeavesTheWayFree(TestContext context) { run(context, Case.NARROW); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsWood", tickLimit = 8500)
    public void atItsStopForWoodItTakesEnoughForAChestAlong(TestContext context) { run(context, Case.WOOD); }

    private static void run(TestContext context, Case which) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        String name = "Keeper";
        List<String> lines = listen(context);
        long[] set = {-1};
        String[] verdict = {null}, told = {""};
        net.minecraft.entity.mob.MobEntity[] zombie = {null};
        boolean again = which == Case.TOGETHER || which == Case.RESTART || which == Case.GONE || which == Case.WALLED;
        var runner = context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NetherHall.ownWayOut(context, NativeStrongholdGameTests.litPortal(context));
                    if (which == Case.NARROW) stair(context);
                    atHome(context, f, which);
                    var bag = f.player().getInventory();
                    if (which != Case.WOOD) bag.setStack(5, new ItemStack(Items.BLAZE_ROD, which == Case.WALLED ? 3 : which == Case.TOGETHER || which == Case.RESTART ? 2 : 1));
                    if (which == Case.KEPT) bag.setStack(6, new ItemStack(Items.OAK_PLANKS, PLANKS));
                    else if (which != Case.NO_WOOD && which != Case.WOOD) bag.setStack(6, new ItemStack(Items.CHEST));
                    if (which == Case.WOOD) {
                        bag.setStack(2, ItemStack.EMPTY);
                        for (int y = 2; y <= 8; y++) context.getWorld().setBlockState(context.getAbsolutePos(new BlockPos(6, y, 6)), Blocks.OAK_LOG.getDefaultState());
                    }
                    if (which == Case.PIGLIN) {
                        // STAGED: it stands where it is.
                        BlockPos by = context.getAbsolutePos(new BlockPos(6, 2, 5));
                        var mob = new net.minecraft.entity.mob.ZombifiedPiglinEntity(EntityType.ZOMBIFIED_PIGLIN, context.getWorld());
                        mob.refreshPositionAndAngles(by.getX() + 0.5, by.getY(), by.getZ() + 0.5, 90, 0);
                        mob.setAiDisabled(true);
                        mob.setPersistent();
                        context.getWorld().spawnEntity(mob);
                        zombie[0] = mob;
                    }
                    if (which == Case.ZOMBIE) {
                        BlockPos by = context.getAbsolutePos(new BlockPos(7, 2, 5));
                        var mob = new ZombieEntity(EntityType.ZOMBIE, context.getWorld());
                        mob.refreshPositionAndAngles(by.getX() + 0.5, by.getY(), by.getZ() + 0.5, 90, 0);
                        mob.setPersistent();
                        mob.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                        context.getWorld().spawnEntity(mob);
                        zombie[0] = mob;
                    }
                    goes(context, f, which);
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    long t = context.getTick() - set[0];
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    if (which == Case.ZOMBIE && zombie[0].isAlive() && !chests(context).isEmpty()) told[0] = "A chest while the zombie lived, " + t + " ticks in";
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    if (!through && t < THROUGH_BY && player.isAlive()) throw new net.minecraft.test.GameTestException("Not through yet, " + t + ": " + progress(f));
                    if (verdict[0] == null) verdict[0] = !player.isAlive() ? "Died at home" : !through ? "Not through in " + t + " ticks: " + progress(f) : first(context, f, which, t, told[0]);
                    if (!verdict[0].isEmpty() || !again) return;
                    var chests = chests(context);
                    // STAGED: what becomes of its chest while it is away.
                    if (which == Case.GONE) for (BlockPos at : chests) {
                        ((ChestBlockEntity) context.getWorld().getBlockEntity(at)).clear();
                        context.getWorld().setBlockState(at, Blocks.AIR.getDefaultState());
                    }
                    if (which == Case.WALLED) for (BlockPos at : chests) for (BlockPos cell : BlockPos.iterate(at.add(-1, -1, -1), at.add(1, 1, 1))) {
                        if (!cell.equals(at) && !context.getWorld().getBlockState(cell).isOf(Blocks.OBSIDIAN)) context.getWorld().setBlockState(cell, Blocks.BEDROCK.getDefaultState());
                    }
                })
                .createAndAdd(() -> { if (verdict[0].isEmpty() || which == Case.KEPT) f.player().kill(); })
                .createAndAdd(() -> context.assertTrue(!verdict[0].isEmpty() || f.player().isAlive() && f.player().getServerWorld().getRegistryKey() == World.OVERWORLD, "Alive at home again"))
                .createAndAdd(() -> {
                    if (!verdict[0].isEmpty() || which != Case.KEPT && !again) return;
                    int kept = in(context, Items.BLAZE_ROD), counted = f.runtime.storedCount(f.id, "minecraft:blaze_rod");
                    int wanted = which == Case.GONE ? 0 : which == Case.WALLED ? 3 : which == Case.KEPT ? 1 : 2, known = which == Case.GONE ? 1 : wanted;
                    if (kept != wanted || counted != known) verdict[0] = "After its death " + kept + " rod(s) in its chest and " + counted + " counted, " + wanted + " and " + known + " wanted";
                });
        if (which == Case.RESTART) runner = runner.createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Stopped for the restart"))
                .createAndAdd(() -> { f.runtime = new PlayerRuntime(server, f.directory, NativePlayerSaves::read, writer -> writer); f.runtime.start(); })
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Restarted"))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeLifecycle(f.source, "connect", f.id) == 1, "Connected again"))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeStatuses(Actor.console()).stream().anyMatch(s -> s.id().equals(f.id)
                        && s.phase() == StoredNativePlayer.Phase.ESTABLISHED && s.connected()), "Established again"))
                .createAndAdd(() -> context.assertTrue(f.runtime.storesReadForTest(f.id), "What it knows of its stores read back"))
                .createAndAdd(() -> f.runtime.nativeLifecycle(f.source, "resume", f.id));
        runner.createAndAdd(() -> {
                    if (!again || !verdict[0].isEmpty()) return;
                    atHome(context, f, which);
                    var bag = f.player().getInventory();
                    if (which == Case.TOGETHER || which == Case.RESTART) bag.setStack(5, new ItemStack(Items.BLAZE_ROD));
                    if (which != Case.GONE) bag.setStack(6, new ItemStack(Items.ENDER_PEARL, 6));
                    // The kit a trip after a death wants first, which is not what is tried here.
                    bag.setStack(7, new ItemStack(Items.SHIELD));
                    bag.setStack(8, new ItemStack(Items.IRON_CHESTPLATE));
                    goes(context, f, which);
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (again && verdict[0].isEmpty()) {
                        long t = context.getTick() - set[0];
                        var player = f.player();
                        context.getWorld().setTimeOfDay(1000);
                        int eyes = player.getInventory().count(Items.ENDER_EYE);
                        boolean through = player.getServerWorld().getRegistryKey() == World.NETHER, makes = which == Case.TOGETHER || which == Case.RESTART;
                        boolean over = !player.isAlive() || through || makes && eyes >= 6 || t >= HOME_BY;
                        if (!over) throw new net.minecraft.test.GameTestException("Watching, " + t + ": " + progress(f));
                        String at = ", " + t + " ticks in, " + eyes + " eye(s): " + progress(f);
                        if (!player.isAlive()) verdict[0] = "Died at home" + at;
                        else if (makes) verdict[0] = eyes >= 6 ? "" : (through ? "Through again without its eyes" : "No six eyes") + at;
                        else if (!through) verdict[0] = "Not through again" + at;
                        else if (which == Case.GONE && lines.stream().noneMatch(l -> l.contains("counts 0 rod(s)"))) verdict[0] = "It never said that its rods are gone" + at;
                        else if (which == Case.WALLED && lines.stream().noneMatch(l -> l.contains("can't get to its chest"))) verdict[0] = "It never said that it can't get to them" + at;
                        KindredMod.LOGGER.info("Rods kept ({}), again: {}{}", which, verdict[0].isEmpty() ? "as wanted" : verdict[0], at);
                    }
                    KindredMod.LOGGER.info("Rods kept ({}): {}; {}", which, verdict[0].isEmpty() ? "PASS" : "FAIL: " + verdict[0], lines.stream().limit(6).toList());
                    if (zombie[0] != null && zombie[0].isAlive()) zombie[0].discard();
                    for (BlockPos at : chests(context)) ((ChestBlockEntity) context.getWorld().getBlockEntity(at)).clear();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(verdict[0])))
                .completeIfSuccessful();
    }

    /** What its first trip through is judged by; empty as wanted. */
    private static String first(TestContext context, NativePaidSkillsGameTests.Fixture f, Case which, long t, String told) {
        int held = f.player().getInventory().count(Items.BLAZE_ROD), kept = in(context, Items.BLAZE_ROD);
        String at = ", through after " + t + " ticks, " + held + " rod(s) held, " + kept + " in " + chests(context).size() + " chest(s)";
        KindredMod.LOGGER.info("Rods kept ({}), first trip{}", which, at);
        if (!told.isEmpty()) return told + at;
        return switch (which) {
            case NO_WOOD -> t <= RodsKept.WAIT && held == 1 ? "" : "Held up, or without its rod" + at;
            case WOOD -> f.player().getInventory().count(Items.CHEST) > 0 ? "" : "No chest along" + at;
            // On main a rod goes through in its bag: its death is what the case is about, so not judged here.
            case KEPT, TOGETHER, RESTART, GONE, WALLED -> "";
            case ZOMBIE, PIGLIN -> kept == 1 ? "" : "Its rod not put away" + at;
            case NARROW -> {
                if (kept != 1) yield "Its rod not put away" + at;
                for (BlockPos cell : STAIR) for (int up = 0; up < 3; up++) {
                    if (!context.getWorld().getBlockState(context.getAbsolutePos(cell.up(up))).isAir()) yield "In the way at " + cell.up(up).toShortString() + at;
                }
                yield "";
            }
        };
    }

    /** The stair's treads, from the portal's stand up: one wide, in solid stone. */
    private static final List<BlockPos> STAIR = List.of(new BlockPos(3, 2, 4), new BlockPos(3, 3, 5), new BlockPos(3, 4, 6), new BlockPos(3, 4, 7));

    private static void stair(TestContext context) {
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(0, 1, 0)), context.getAbsolutePos(new BlockPos(7, 9, 7)));
        for (int x = 0; x <= 7; x++) for (int y = 1; y <= 9; y++) for (int z = 4; z <= 7; z++) context.setBlockState(x, y, z, Blocks.STONE);
        for (BlockPos cell : STAIR) for (int up = 0; up < 3; up++) context.setBlockState(cell.up(up), Blocks.AIR);
    }

    /** STAGED: by its portal, whole and fed, with a trip's stock and nothing else. */
    private static void atHome(TestContext context, NativePaidSkillsGameTests.Fixture f, Case which) {
        context.getWorld().setTimeOfDay(1000);
        var player = f.player();
        BlockPos stand = context.getAbsolutePos(which == Case.NARROW ? new BlockPos(3, 4, 7) : new BlockPos(3, 2, 6));
        // The bedrock round its chest may stand where it stood.
        for (int x = 0; x <= 7 && !context.getWorld().getBlockState(stand).isAir(); x++) stand = context.getAbsolutePos(new BlockPos(x, 2, 5));
        player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
        player.getInventory().clear();
        NativeStrongholdGameTests.stockedForTheNether(player);
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    private static void goes(TestContext context, NativePaidSkillsGameTests.Fixture f, Case which) {
        context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
        if (which != Case.WOOD) f.runtime.campaignForTest(f.id).followUps().end(Objective.NETHER_TRIP, f.player(), "STAGED: the trip's gathering given up");
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) { return f.runtime.panelBots(Actor.console()).getFirst().goalProgress(); }

    private static List<BlockPos> chests(TestContext context) {
        var out = new ArrayList<BlockPos>();
        for (BlockPos at : BlockPos.iterate(context.getAbsolutePos(new BlockPos(-6, 0, -6)), context.getAbsolutePos(new BlockPos(13, 9, 13)))) {
            if (context.getWorld().getBlockState(at).isOf(Blocks.CHEST)) out.add(at.toImmutable());
        }
        return out;
    }

    private static int in(TestContext context, Item item) {
        return chests(context).stream().mapToInt(at -> ((ChestBlockEntity) context.getWorld().getBlockEntity(at)).count(item)).sum();
    }

    /** F-25c6i10's lines logged until the case ends. */
    private static List<String> listen(TestContext context) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("rodsKept", null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith("F-25c6i10")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }
}
