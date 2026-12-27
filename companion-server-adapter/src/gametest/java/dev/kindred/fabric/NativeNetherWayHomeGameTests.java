package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: a player in the Nether that cannot walk to its portal makes its way there. With no pickaxe and the makings of one in
 * its pack it makes one first; hurt by a blaze and with nothing to eat, under its portal in the open, it builds its way up.
 *
 * Technical: F-25c6n24, STAGED, every case. It crosses by its own portal and is set aside of it, its food taken, so that, badly hurt, it asks for home.
 *
 * <p>PICK, after main-t73's 606 Kindred: a pocket in solid netherrack {@value #ACROSS} along and {@value #OVER} above its portal, no
 * pickaxe, its makings held and no table. Kindred stood 119,000 ticks so. TABLE: the same with a table and two logs, as 606 Sol. Both
 * pass in the Overworld again within {@value #PICK_WITHIN} ticks.
 *
 * <p>BLACK, after e40c16's 404 Echo (F-25c6n31): PICK's pocket, its stone 36 blackstone and no cobblestone. As PICK.
 *
 * <p>UNDER, after main-t73's 303 Kindred: it has seen a blaze (which never shoots, and is taken away once it is out of its sight, as in
 * {@link NativeHomeStepGameTests}), and is set on open ground {@value #UNDER} below its portal, cobblestone in its pack. Passes in the
 * Overworld again within {@value #UNDER_WITHIN} ticks.
 *
 * <p>HIGH, UNDER turned over: hurt and hungry by the same blaze, a pickaxe in its pack, it is set in PICK's pocket {@value #HIGH_OVER} above its portal
 * and {@value #DEEP_ACROSS} along. Passes in the Overworld again within {@value #UNDER_WITHIN} ticks.
 *
 * <p>The guards: NONE, PICK's pocket and no sticks nor wood: its pack is as it was after {@value #WATCH} ticks. OPEN, badly hurt, the
 * makings held and an open walk home: it goes home by it, no pickaxe begun.
 *
 * <p>The dig down's own two. SHEET, PICK's pocket {@value #SHEET_OVER} above the portal and lava two thick under it, from end to end of the
 * block, so that nothing gets home that way: after {@value #PICK_WITHIN} ticks it is alive, no lava is anywhere it was not, and by its own
 * position it was never more than {@value #OFF} further across from the portal than where its dig down first began. SPRING, PICK's pocket with
 * three lava sources, each alone in the rock by the straight stair down: it passes in the Overworld again within {@value #PICK_WITHIN} ticks.
 *
 * <p>DEEP, after 606 Sol: PICK's pocket {@value #DEEP_OVER} above the portal and {@value #DEEP_ACROSS} along, where a stair has to wind further
 * across than it began. It passes in the Overworld again within {@value #DEEP_WITHIN} ticks.
 *
 * <p>CAVE, after 606 Sol's rests: PICK's pocket {@value #CAVE_OVER} above the portal, over a cave eleven wide and too deep to step into that lies
 * between it and the portal's level. It passes in the Overworld again within {@value #CAVE_WITHIN} ticks.
 */
public final class NativeNetherWayHomeGameTests implements FabricGameTest {
    static final int ACROSS = 14, OVER = 6, UNDER = 12, PICK_WITHIN = 1500, UNDER_WITHIN = 900, WATCH = 600, HALL = 96, GONE = 20, OUT_BY = 400, SHEET_OVER = 10, DEEP_OVER = 30, DEEP_ACROSS = 5, DEEP_WITHIN = 3000, CAVE_OVER = 12, CAVE_WITHIN = 3000, HIGH_OVER = 12, SHEET_WEST = -40, OFF = 8;
    /** SPRING's sources, from the portal: beside the stair from its dig's start, or on it. */
    static final List<BlockPos> SPRINGS = List.of(new BlockPos(11, 4, 0), new BlockPos(9, 3, -2), new BlockPos(8, 2, 0));

    enum Scene {
        PICK, TABLE, UNDER, NONE, OPEN, SHEET, SPRING, DEEP, CAVE, HIGH, BLACK;
        /** Hurt by a blaze it has seen, so that it asks for home itself, and its pickaxe left to it. */
        boolean blaze() { return this == UNDER || this == HIGH; }
        boolean planks() { return this == PICK || this == OPEN || this == SHEET || this == SPRING || this == DEEP || this == CAVE || this == BLACK; }
        int over() { return this == SHEET ? SHEET_OVER : this == DEEP ? DEEP_OVER : this == CAVE ? CAVE_OVER : this == HIGH ? HIGH_OVER : OVER; }
        /** How far the block of ground goes to either side of the portal's line. */
        int side() { return this == CAVE ? 18 : 8; }
        int across() { return this == DEEP || this == HIGH ? DEEP_ACROSS : ACROSS; }
        int west() { return this == SHEET ? SHEET_WEST : this == DEEP ? -23 : -8; }
        int high() { return over() + 5; }
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomePick", tickLimit = 3600)
    public void withNoPickaxeAndItsMakingsItMakesOneAndDigsHome(TestContext context) { run(context, "Picker", Scene.PICK); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomeTable", tickLimit = 3600)
    public void withATableAndLogsItMakesOneAndDigsHome(TestContext context) { run(context, "Tabler", Scene.TABLE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomeUnder", tickLimit = 3600)
    public void hurtUnderItsPortalItMakesItsWayUp(TestContext context) { run(context, "Under", Scene.UNDER); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomeNone", tickLimit = 3600)
    public void withNoMakingsItsPackIsLeftAsItWas(TestContext context) { run(context, "Woodless", Scene.NONE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomeOpen", tickLimit = 3600)
    public void badlyHurtWithAnOpenWalkItJustWalksHome(TestContext context) { run(context, "Walker", Scene.OPEN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomeSheet", tickLimit = 3600)
    public void overASheetOfLavaItDigsNoneInAndKeepsNearItsPortal(TestContext context) { run(context, "Sheeted", Scene.SHEET); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomeSpring", tickLimit = 3600)
    public void withLavaByItsStairItTurnsAndDigsHome(TestContext context) { run(context, "Springer", Scene.SPRING); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomeDeep", tickLimit = 5000)
    public void farAboveItsPortalItWindsDownAndGetsHome(TestContext context) { run(context, "Deeper", Scene.DEEP); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomeCave", tickLimit = 5000)
    public void overACaveItGoesAsideAndGetsHome(TestContext context) { run(context, "Caver", Scene.CAVE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomeHigh", tickLimit = 3600)
    public void hurtAboveItsPortalItDigsDownToIt(TestContext context) { run(context, "Higher", Scene.HIGH); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomeBlack", tickLimit = 3600)
    public void withBlackstoneForItsStoneItMakesOneAndDigsHome(TestContext context) { run(context, "Blacker", Scene.BLACK); }

    private static boolean food(ItemStack stack) { return stack.contains(net.minecraft.component.DataComponentTypes.FOOD); }

    private static int count(ServerPlayerEntity player, java.util.function.Predicate<ItemStack> of) {
        int n = 0;
        for (int s = 0; s < player.getInventory().size(); s++) if (of.test(player.getInventory().getStack(s))) n += player.getInventory().getStack(s).getCount();
        return n;
    }

    /** Pickaxes, planks, sticks, logs, tables. */
    private static List<Integer> held(ServerPlayerEntity player) {
        return List.of(count(player, s -> s.isIn(ItemTags.PICKAXES)), count(player, s -> s.isIn(ItemTags.PLANKS)), count(player, s -> s.isOf(Items.STICK)),
                count(player, s -> s.isIn(ItemTags.LOGS)), count(player, s -> s.isOf(Items.CRAFTING_TABLE)));
    }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, scene == Scene.DEEP || scene == Scene.CAVE ? 4900 : 3500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_goto BLOCKED", " makes ", " digs down ", " leaves its dig ");
        BlockPos[] p = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] arrived = {-1}, hurt = {-1}, unseen = {-1}, set = {-1};
        List<?>[] given = new List<?>[1];
        double[] off = {-1, 0, 0}; // Across from the portal: where its dig first began, the furthest since, the most aside of the line to it.
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    BlockPos portal = p[0], hall = portal.add(HALL, 0, 0);
                    FixtureGround.keep(context, nether, portal.add(scene.west() - 1, -UNDER - 3, -scene.side() - 1), scene.blaze() ? hall.add(17, Math.max(12, scene.high() + 1), 10) : portal.add(24, scene.high() + 1, scene.side() + 1));
                    if (scene.blaze()) NativeBlazeWithdrawGameTests.hall(nether, hall, true);
                    ground(nether, portal, scene, true);
                    NativeFortressWalkGameTests.portal(context, nether, portal);
                    FixtureGround.whenDone(context, () -> {
                        if (scene.blaze()) NativeBlazeWithdrawGameTests.hall(nether, hall, false);
                        ground(nether, portal, scene, false);
                    });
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
                    if (hurt[0] >= 0) return;
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    BlockPos portal = p[0];
                    context.assertTrue(player.getBlockPos().isWithinDistance(portal, 4), "Came out by its portal: at " + player.getBlockPos() + ", the portal at " + portal);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (food(inventory.getStack(i)) || !scene.blaze() && inventory.getStack(i).isIn(ItemTags.PICKAXES)) inventory.setStack(i, ItemStack.EMPTY);
                    if (scene.planks()) {
                        inventory.setStack(6, new ItemStack(Items.OAK_PLANKS, 5));
                        inventory.setStack(7, new ItemStack(Items.STICK, 28));
                    }
                    if (scene == Scene.BLACK) for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).isIn(ItemTags.STONE_TOOL_MATERIALS))
                        inventory.setStack(i, new ItemStack(Items.BLACKSTONE, 36));
                    if (scene == Scene.TABLE) {
                        inventory.setStack(6, new ItemStack(Items.OAK_LOG, 2));
                        inventory.setStack(7, new ItemStack(Items.CRAFTING_TABLE));
                        inventory.setStack(8, new ItemStack(Items.STICK, 20));
                    }
                    if (scene == Scene.NONE) inventory.setStack(6, new ItemStack(Items.OAK_PLANKS, 1));
                    player.getHungerManager().setSaturationLevel(0);
                    player.getHungerManager().setFoodLevel(NativeBlazeWithdrawGameTests.FOOD);
                    player.setHealth(NativeBlazeWithdrawGameTests.HURT);
                    player.fallDistance = 0;
                    hurt[0] = context.getTick();
                    given[0] = held(player);
                    if (!scene.blaze()) {
                        BlockPos at = scene == Scene.OPEN ? portal.add(ACROSS, 0, 0) : portal.add(scene.across(), scene.over(), 0);
                        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                        lines.clear();
                        set[0] = context.getTick();
                        return;
                    }
                    BlockPos hall = portal.add(HALL, 0, 0);
                    player.refreshPositionAndAngles(hall.getX() + 0.5, hall.getY(), hall.getZ() + 0.5, -90, 0);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(hall.getX() + 0.5 + NativeBlazeWithdrawGameTests.OFF, hall.getY() + 3, hall.getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    mob.setAiDisabled(true); // STAGED: seen, and never shoots.
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) verdict[0] = judge(context, f, name, scene, p[0], blaze[0], lines, given[0], hurt[0], unseen, set, off);
                    if (verdict[0] == null) throw new GameTestException("Watching: " + (context.getTick() - hurt[0]));
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0] != null && blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Null while it is watched, empty when it did as meant, else what went wrong; set once. */
    private static String judge(TestContext context, NativePaidSkillsGameTests.Fixture f, String name, Scene scene, BlockPos portal, BlazeEntity blaze,
                                List<String> lines, List<?> given, long hurt, long[] unseen, long[] set, double[] off) {
        var player = f.player();
        long now = context.getTick();
        boolean dead = player == null || player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
        String failure = null;
        if (set[0] < 0) {
            if (dead) failure = "STAGING ERROR: died in the blaze's sight";
            else if (NativeBlazeWithdrawGameTests.seen(blaze, player)) unseen[0] = -1;
            else if (unseen[0] < 0) unseen[0] = now;
            else if (now - unseen[0] >= GONE) {
                blaze.discard();
                BlockPos at = scene == Scene.HIGH ? portal.add(scene.across(), scene.over(), 0) : portal.add(5, -UNDER, 0);
                player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                player.fallDistance = 0;
                lines.clear();
                set[0] = now;
            }
            if (failure == null && set[0] < 0 && now - hurt >= OUT_BY) failure = "STAGING ERROR: not out of the blaze's sight in " + OUT_BY + " ticks";
        } else {
            long after = now - set[0];
            boolean home = !dead && player.getServerWorld().getRegistryKey() == World.OVERWORLD;
            boolean made = !held(player).equals(given) || lines.stream().anyMatch(l -> l.startsWith(name + " makes "));
            if (!dead && !home) {
                double across = Math.hypot(player.getX() - portal.getX() - 0.5, player.getZ() - portal.getZ() - 0.5);
                if (off[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " digs down "))) off[0] = across;
                if (off[0] >= 0) off[1] = Math.max(off[1], across);
                off[2] = Math.max(off[2], Math.abs(player.getZ() - portal.getZ() - 0.5));
            }
            if (dead) failure = "Died on its way home";
            else if (scene == Scene.SHEET && home) failure = "STAGING ERROR: home through a sheet of lava";
            else if (scene == Scene.SHEET && off[0] >= 0 && off[1] > off[0] + OFF + 0.5) failure = "Led off from its portal";
            else if (scene == Scene.SHEET) {
                if (after >= PICK_WITHIN) failure = strayLava(player.getServerWorld(), portal, scene) > 0 ? "Lava let in" : "";
            }
            else if (scene == Scene.NONE) failure = home ? "STAGING ERROR: home through solid rock" : !held(player).equals(given) ? "Its pack changed" : after >= WATCH ? "" : null;
            else if (home) failure = scene == Scene.OPEN && made ? "A pickaxe begun with the walk open" : "";
            else if (after >= (scene.blaze() ? UNDER_WITHIN : scene == Scene.OPEN ? WATCH : scene == Scene.DEEP ? DEEP_WITHIN : scene == Scene.CAVE ? CAVE_WITHIN : PICK_WITHIN)) failure = "Not home";
        }
        if (failure == null) return null;
        String told = String.format(java.util.Locale.ROOT, "%s: %d ticks after, health %.1f, at %s from its portal, pickaxes, planks, sticks, logs, tables %s, given %s", name,
                set[0] < 0 ? -1 : now - set[0], dead ? 0 : player.getHealth(), dead ? "-" : player.getBlockPos().subtract(portal).toShortString(), dead ? "-" : held(player), given)
                + String.format(java.util.Locale.ROOT, "; its dig began %.1f across, at most %.1f since, %.1f aside", off[0], off[1], off[2]);
        KindredMod.LOGGER.info("Nether way-home fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
        return failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at "))
                .map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList()));
    }

    /** Whether lava is laid there, from the portal: SHEET's two layers, SPRING's sources. */
    private static boolean lava(Scene scene, int x, int y, int z) {
        return scene == Scene.SHEET ? y == OVER || y == OVER + 1 : scene == Scene.SPRING && SPRINGS.contains(new BlockPos(x, y, z));
    }

    /** Cells of the block with lava in them and none laid there. */
    private static int strayLava(ServerWorld world, BlockPos portal, Scene scene) {
        int stray = 0;
        for (int x = scene.west() + 1; x < 23; x++) for (int y = -UNDER - 1; y < scene.high(); y++) for (int z = -7; z <= 7; z++)
            if (!lava(scene, x, y, z) && world.getFluidState(portal.add(x, y, z)).isIn(net.minecraft.registry.tag.FluidTags.LAVA)) stray++;
        return stray;
    }

    /**
     * The ground round {@code portal}, one round of bedrock about it. UNDER: open, its floor of netherrack {@value #UNDER} below, the portal on
     * a shelf of its own. The others: solid netherrack, a chamber round the portal, and PICK's pocket or OPEN's passage.
     */
    private static void ground(ServerWorld world, BlockPos portal, Scene scene, boolean build) {
        int low = -UNDER - 2, high = scene.high(), west = scene.west(), east = 23, side = scene.side();
        for (int x = (portal.getX() + west) >> 4; x <= (portal.getX() + east) >> 4; x++)
            for (int z = (portal.getZ() - side) >> 4; z <= (portal.getZ() + side) >> 4; z++) world.setChunkForced(x, z, build);
        if (!build) return;
        for (int x = west; x <= east; x++) for (int y = low; y <= high; y++) for (int z = -side; z <= side; z++) {
            boolean shell = x == west || x == east || y == low || y == high || z == -side || z == side, open;
            if (scene == Scene.UNDER) open = y >= -UNDER && !(y == -1 && Math.abs(x) <= 2 && z >= -3 && z <= 4);
            else open = Math.abs(x) <= 3 && y >= 0 && y <= 3 && z >= -3 && z <= 4
                    || (scene == Scene.OPEN ? x >= 0 && x <= ACROSS + 1 && y >= 0 && y <= 2 && Math.abs(z) <= 1
                            : Math.abs(x - scene.across()) <= 1 && y >= scene.over() && y <= scene.over() + 2 && Math.abs(z) <= 1);
            // CAVE: from end to end of the pocket's way to the portal, four high, its roof two thick and its floor over the portal's roof.
            if (scene == Scene.CAVE && x >= -6 && x <= 19 && Math.abs(z) <= 5 && y >= 5 && y <= 8) open = true;
            world.setBlockState(portal.add(x, y, z), (shell ? Blocks.BEDROCK : lava(scene, x, y, z) ? Blocks.LAVA : open ? Blocks.AIR : Blocks.NETHERRACK).getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
    }
}
