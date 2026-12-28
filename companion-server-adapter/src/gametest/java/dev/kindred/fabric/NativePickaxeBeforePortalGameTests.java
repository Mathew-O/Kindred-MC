package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: a player on its way through its portal has lost its last pickaxe and could soon have another. It makes one before it goes.
 *
 * Technical: F-25c6n31, STAGED, every case, after e40c16's eleven crossings with none: open ground by day, the lit portal of its own {@value #OFF} along,
 * the crossing kit so that its Prepare is over; as it makes for the portal its pickaxes, wood and tables are taken and the case's own pack is given,
 * a spare pickaxe given up for the trip.
 *
 * <p>CARRIED, 101 Kindred, and FULL, 404 Kindred: the portal {@value #DEEP} down, at the foot of a stair, a table of its own in the wall there, the pack
 * given half-way down, its walk to the portal under way: thirteen sticks and a plank; seven sticks, and every slot of its pack taken, by stone for the most part. TABLE, 707 Kindred: sticks, and a table of its own {@value #TABLE_OFF} away. WOOD, 303 Sol and
 * others: eleven sticks, no wood and no table, a tree {@value #TREE_OFF} away, the portal {@value #DEEP} down at the foot of a stair.
 *
 * <p>MOVED, e40c19's 606 Kindred: FULL's ground and pack, its table in the pack, and its leg's own move elsewhere under way, to be dug by hand; it fails too as its pickaxe is given up. TABLED, e40c18's 505 Echo:
 * WOOD's ground, the tree gone as it sets out for it, so that it gives its pickaxe up; on its last steps into the portal it comes by a table.
 *
 * <p>Each passes when it comes into the Nether with a pickaxe held within {@value #WITHIN} ticks of its pack, and fails as it comes in without one. The
 * guards: NOTHING, stone and four sticks, no tree and no table: it goes through within {@value #SOON} ticks, as before. HELD, a stone pickaxe held: through
 * within {@value #SOON}, no other made and nothing said. CHASED, TABLE's ground: once its making has begun a zombie is after it, one it doesn't fight (STAGED: in
 * the stone under its feet, moved along with it, unhurt and out of its sight): it goes on through its portal without, and its way there isn't stopped once.
 */
public final class NativePickaxeBeforePortalGameTests implements FabricGameTest {
    static final int OFF = 12, TABLE_OFF = 21, TREE_OFF = 40, DEEP = 10, WITHIN = 2400, SOON = 400;

    enum Scene {
        CARRIED, FULL, TABLE, WOOD, MOVED, TABLED, NOTHING, HELD, CHASED;
        boolean guard() { return this == NOTHING || this == HELD; }
        boolean deep() { return this == CARRIED || full() || this == WOOD || this == TABLED; }
        boolean full() { return this == FULL || this == MOVED; }
        boolean tree() { return this == WOOD || this == TABLED; }
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxePortalCarried", tickLimit = WITHIN + 900)
    public void withAllItTakesItIsNotCarriedInAsItMakesIt(TestContext context) { run(context, "Carried", Scene.CARRIED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxePortalFull", tickLimit = WITHIN + 900)
    public void withAFullPackItMakesRoomForItsPickaxe(TestContext context) { run(context, "Fuller", Scene.FULL); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxePortalTable", tickLimit = WITHIN + 900)
    public void itWalksToItsOwnTableForItsPickaxe(TestContext context) { run(context, "Tableward", Scene.TABLE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxePortalWood", tickLimit = WITHIN + 900)
    public void withATreeNearItFetchesItsWoodBeforeTheWayDown(TestContext context) { run(context, "Woodward", Scene.WOOD); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxePortalMoved", tickLimit = WITHIN + 900)
    public void digsOfItsMoveElsewhereStopForItsPickaxe(TestContext context) { run(context, "Mover", Scene.MOVED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxePortalTabled", tickLimit = WITHIN + 900)
    public void givenUpItMakesItAfterAllOnceItHasATable(TestContext context) { run(context, "Tabler", Scene.TABLED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxePortalNothing", tickLimit = SOON + 900)
    public void withNothingInReachItGoesThrough(TestContext context) { run(context, "Bare", Scene.NOTHING); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxePortalHeld", tickLimit = SOON + 900)
    public void withAPickaxeItGoesThroughAsBefore(TestContext context) { run(context, "Held", Scene.HELD); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxePortalChased", tickLimit = WITHIN + 900)
    public void withAMobAfterItItsWayOnIsNotStopped(TestContext context) { run(context, "Chased", Scene.CHASED); }

    private static int count(ServerPlayerEntity player, java.util.function.Predicate<ItemStack> of) {
        int n = 0;
        for (int s = 0; s < player.getInventory().size(); s++) if (of.test(player.getInventory().getStack(s))) n += player.getInventory().getStack(s).getCount();
        return n;
    }

    private static List<Integer> held(ServerPlayerEntity player) {
        return List.of(count(player, s -> s.isIn(ItemTags.PICKAXES)), count(player, s -> s.isIn(ItemTags.LOGS)), count(player, s -> s.isIn(ItemTags.PLANKS)),
                count(player, s -> s.isOf(Items.STICK)), count(player, s -> s.isOf(Items.CRAFTING_TABLE)));
    }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, scene.guard() ? SOON + 800 : WITHIN + 800);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_", "F-25c6n31");
        BlockPos o = context.getAbsolutePos(new BlockPos(50, scene.deep() ? DEEP + 2 : 1, 40)).toImmutable();
        long[] given = {-1};
        String[] verdict = {null};
        List<?>[] pack = new List<?>[1];
        boolean[] felled = {false}, tabled = {false};
        net.minecraft.entity.mob.ZombieEntity[] after = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    int down = scene.deep() ? DEEP : 0;
                    BlockPos low = o.add(-46, -down - 3, -10), high = o.add(24, 12, 10);
                    FixtureGround.keep(context, low, high);
                    for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, (p.getY() < o.getY() - 1 ? Blocks.STONE : p.getY() < o.getY() ? Blocks.GRASS_BLOCK : Blocks.AIR).getDefaultState());
                    // A stair three wide from the ground down to the portal's own floor.
                    for (int step = 0; step < down; step++) for (int z = -1; z <= 1; z++)
                        for (BlockPos p : BlockPos.iterate(o.add(3 + step, -step - 1, z), o.add(3 + step, 3, z))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    // CARRIED and FULL: right at the stair's foot, for CARRIED its next step down, as 101 Kindred's was: the walk there ends on the stair.
                    boolean foot = scene == Scene.CARRIED || scene.full();
                    BlockPos frame = o.add(foot ? 3 + down : OFF + (down > 0 ? 5 : 0), -down - (scene == Scene.CARRIED ? 2 : 1), -2);
                    if (down > 0) for (BlockPos p : BlockPos.iterate(o.add(3 + down, scene == Scene.CARRIED ? -down - 1 : -down, -3), frame.add(2, 5, 4))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    if (scene.tree()) {
                        BlockPos trunk = o.add(-TREE_OFF, 0, 0);
                        for (BlockPos p : BlockPos.iterate(trunk.add(-2, 3, -2), trunk.add(2, 5, 2))) world.setBlockState(p, Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.DISTANCE, 1));
                        for (int up = 0; up < 5; up++) world.setBlockState(trunk.up(up), Blocks.OAK_LOG.getDefaultState());
                    }
                    BlockPos table = scene == Scene.TABLE || scene == Scene.CHASED ? o.add(OFF - TABLE_OFF, 0, 2) : o.add(1 + down, 1 - down, 2); // In the wall by the last stair but one.
                    if (scene == Scene.CARRIED || scene == Scene.FULL || scene == Scene.TABLE || scene == Scene.CHASED) {
                        world.setBlockState(table, Blocks.CRAFTING_TABLE.getDefaultState());
                        f.runtime.campaignForTest(f.id).placedWorkstation(table); // STAGED: its own, as one it set down.
                        f.runtime.campaignForTest(f.id).knowledge().in("minecraft:overworld");
                        f.runtime.campaignForTest(f.id).knowledge().remember(WorldKnowledge.Kind.CRAFTING_TABLE, table);
                    }
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    if (given[0] >= 0) return;
                    String on = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.OVERWORLD, "STAGING ERROR: through before its pack was given");
                    context.assertTrue(on.contains("Through the portal"), "Its Prepare over and on its way: " + on);
                    // CARRIED and FULL: half-way down the stair, its walk under way; the others as soon as it is on its way.
                    context.assertTrue(scene != Scene.CARRIED && !scene.full() || f.player().getBlockY() <= o.getY() - (scene == Scene.MOVED ? DEEP - 2 : DEEP / 2), "Half-way down");
                    f.runtime.campaignForTest(f.id).followUps().spareGivenUpForTest();
                    var inventory = f.player().getInventory();
                    for (int s = 0; s < inventory.size(); s++) {
                        var stack = inventory.getStack(s);
                        if (stack.isIn(ItemTags.PICKAXES) && scene != Scene.HELD || stack.isIn(ItemTags.LOGS) || stack.isIn(ItemTags.PLANKS) || stack.isOf(Items.STICK) || stack.isOf(Items.CRAFTING_TABLE))
                            inventory.setStack(s, ItemStack.EMPTY);
                    }
                    if (scene == Scene.CARRIED) inventory.setStack(6, new ItemStack(Items.OAK_PLANKS, 1));
                    if (scene != Scene.HELD) inventory.setStack(7, new ItemStack(Items.STICK, scene == Scene.CARRIED ? 13 : scene == Scene.NOTHING ? 4 : scene.tree() ? 11 : 7));
                    if (scene == Scene.MOVED) inventory.setStack(6, new ItemStack(Items.CRAFTING_TABLE));
                    // Every slot taken: stone of three kinds, more of it than it keeps.
                    if (scene.full()) for (int s = 0; s < 36; s++) if (inventory.getStack(s).isEmpty())
                        inventory.setStack(s, new ItemStack(s % 3 == 0 ? Items.COBBLESTONE : s % 3 == 1 ? Items.COBBLED_DEEPSLATE : Items.ANDESITE, 64));
                    pack[0] = held(f.player());
                    lines.clear();
                    // MOVED, STAGED: its leg's move elsewhere begun, as after a spell with no headway, to a place in the rock beside the stair's foot, nearer by it than by the ground.
                    if (scene == Scene.MOVED) f.runtime.campaignForTest(f.id).legMoveForTest(f.player(), o.add(DEEP, -DEEP - 2, -10));
                    given[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.assertTrue(verdict[0] == null, verdict[0]); // Once it has failed, it has failed.
                    var player = f.player();
                    long ticks = context.getTick() - given[0];
                    boolean dead = player == null || !player.isAlive(), through = !dead && player.getServerWorld().getRegistryKey() == World.NETHER;
                    if (scene == Scene.CHASED && !dead && !through && (after[0] != null || lines.stream().anyMatch(l -> l.startsWith("F-25c6n31") && l.contains("makes a pickaxe")))) {
                        if (after[0] == null) {
                            after[0] = net.minecraft.entity.EntityType.ZOMBIE.create(player.getServerWorld());
                            after[0].setAiDisabled(true);
                            after[0].setInvulnerable(true);
                            after[0].setSilent(true);
                            after[0].setNoGravity(true);
                            after[0].setPersistent();
                            after[0].refreshPositionAndAngles(player.getX(), o.getY() - 3, player.getZ(), 0, 0);
                            player.getServerWorld().spawnEntity(after[0]);
                            lines.clear();
                        }
                        after[0].refreshPositionAndAngles(player.getX(), o.getY() - 3, player.getZ(), 0, 0);
                        after[0].setTarget(player);
                    }
                    if (scene == Scene.TABLED && !dead && !through) {
                        // STAGED: the tree gone as it sets out for it; and, given up for that, a table come by when it is close to its portal.
                        if (!felled[0] && lines.stream().anyMatch(l -> l.startsWith("F-25c6n31") && l.contains("makes a pickaxe"))) {
                            BlockPos trunk = o.add(-TREE_OFF, 0, 0);
                            for (BlockPos p : BlockPos.iterate(trunk.add(-2, 0, -2), trunk.add(2, 5, 2))) context.getWorld().setBlockState(p, Blocks.AIR.getDefaultState());
                            felled[0] = true;
                        }
                        if (!tabled[0] && f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("Walk into the portal") && player.getBlockX() >= o.getX() + OFF + 3 && lines.stream().anyMatch(l -> l.startsWith("F-25c6n31") && l.contains("without a pickaxe"))) {
                            player.getInventory().offer(new ItemStack(Items.CRAFTING_TABLE), false);
                            tabled[0] = true;
                        }
                    }
                    boolean gaveUp = scene == Scene.MOVED && lines.stream().anyMatch(l -> l.startsWith("F-25c6n31") && l.contains("without a pickaxe"));
                    long stops = lines.stream().filter(l -> l.contains("made before it goes through its portal [")).count();
                    int pickaxes = dead ? 0 : count(player, s -> s.isIn(ItemTags.PICKAXES));
                    boolean said = lines.stream().anyMatch(l -> l.startsWith("F-25c6n31"));
                    String failure = dead ? "The player died" : gaveUp ? "Given up with all it takes in its pack" : through && scene == Scene.TABLED && !tabled[0] ? "STAGING ERROR: through before its table" : through ? scene == Scene.HELD ? said || !held(player).equals(pack[0]) ? "Its pack or its way changed" : ""
                            : scene == Scene.CHASED ? after[0] == null ? "STAGING ERROR: through before its making began" : pickaxes > 0 ? "STAGING ERROR: made before it was after it" : stops > 0 ? "Its way on stopped" : ""
                            : scene == Scene.NOTHING || pickaxes > 0 ? "" : "Through without a pickaxe"
                            : ticks >= (scene.guard() ? SOON : WITHIN) ? "Not through" : null;
                    if (failure == null) throw new GameTestException("Watching: " + ticks);
                    String told = scene + ": " + ticks + " ticks after its pack was given, " + (scene == Scene.CHASED ? stops + " stops of its way with a mob after it, " : "") + (dead ? "" : "pickaxes, logs, planks, sticks, tables " + held(player)) + ", given " + pack[0];
                    KindredMod.LOGGER.info("Pickaxe-before-portal fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
                    if (!failure.isEmpty()) verdict[0] = GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.subList(Math.max(0, lines.size() - 8), lines.size())));
                    context.assertTrue(failure.isEmpty(), verdict[0]);
                })
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
