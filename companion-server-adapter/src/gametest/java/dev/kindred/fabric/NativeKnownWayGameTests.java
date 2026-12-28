package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: a player that has been at its portal, deep down, goes back to it by the way it knows and digs no new one.
 *
 * Technical: F-25c6k50, STAGED; the read, the criteria and the bars are in {@code docs/evidence/F-25c6k50.md}. A lit portal {@value #DEPTH} down, stairs of
 * its own to it whose top is {@value #TOP} off. Its first flight leads away from the portal, as 505 Kindred's did: led toward it, main's own walk found the stairs. It is stood at the stairs' foot with the way in it took written into its campaign, for a few passes of its plan, and
 * then set back at the top. On a build without the memory of such ways nothing is kept.
 */
public final class NativeKnownWayGameTests implements FabricGameTest {
    static final int DEPTH = 60, TOP = 40;
    static final int KNOWN_WATCH = 3_000, DUG_WATCH = 8_000;
    private static final int WEST = -12, EAST = 66, SIDE = 12, RUN = 20;
    /** The open land round it, {@value #THIN} thick where nothing is dug: without it so little ground lies round the stairs that any walk finds them. */
    private static final int FAR_WEST = -40, FAR_EAST = 74, FAR_SIDE = 54, THIN = 4;
    /** Its level at the portal's foot: one below the portal's lowest cell. */
    private static final int FOOT = -DEPTH - 1;

    enum Case { KNOWN, DIED, BROKEN, NEVER, FRAME, SHUT, CLIMBING, CUT_BELOW, TABLED, WALLED, HALFWAY;

        /** On its way out from its portal, and not yet out. */
        boolean out() { return this == CLIMBING || this == CUT_BELOW; }

        /** It has no pickaxe. */
        boolean bare() { return this == KNOWN || this == DIED || out() || tables(); }

        /** It has a pickaxe's makings, and tables of its own (F-25c6n31). */
        boolean tables() { return this == TABLED || this == WALLED || this == HALFWAY; }
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayKnown", tickLimit = KNOWN_WATCH + 500)
    public void withNoPickaxeItGoesDownItsOwnStairs(TestContext context) { run(context, "Stairfirst", Case.KNOWN); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayDied", tickLimit = KNOWN_WATCH + 500)
    public void deadSinceItStillKnowsItsStairs(TestContext context) { run(context, "Stairafter", Case.DIED); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayBroken", tickLimit = DUG_WATCH + 500)
    public void cutSinceItGivesTheStairsUpAndDigs(TestContext context) { run(context, "Staircut", Case.BROKEN); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayNever", tickLimit = DUG_WATCH + 500)
    public void neverThereBeforeItDigsAsEver(TestContext context) { run(context, "Stairnew", Case.NEVER); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayFrame", tickLimit = DUG_WATCH + 500)
    public void aWayEndingAtTheFramesSideBreaksNoneOfIt(TestContext context) { run(context, "Stairframe", Case.FRAME); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayShut", tickLimit = DUG_WATCH + 500)
    public void aWayWithRockBeforeThePortalIsNoneOfIts(TestContext context) { run(context, "Stairshut", Case.SHUT); }

    /** As 31102026 Echo stood in e40c16: on its way out from its portal and not yet out, no pickaxe, its own blocks in its stairs behind it. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayClimbing", tickLimit = KNOWN_WATCH + 500)
    public void onItsWayOutItTurnsBackThroughItsOwnBlocks(TestContext context) { run(context, "Stairout", Case.CLIMBING); }

    /** The same with its stairs cut by a drop of ten behind it: the way out so far is taken once, found cut and dropped, and not found anew a few cells longer. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayCutBelow", tickLimit = DUG_WATCH + 500)
    public void onItsWayOutACutBelowItIsTriedOnce(TestContext context) { run(context, "Stairhole", Case.CUT_BELOW); }

    /** The height of the table it can't get to, on a post of its own; and how far into the rock the walled one is. */
    static final int POST = 8, WALLED_OFF = 3;

    /** STAGED ({@link NativeTableByPortalGameTests}): two tables of its own, set down by it as far as it knows; the second in the wall behind the portal, in the rock beside its stairs' foot, or in the wall of its stairs half-way down. */
    private static void tables(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos o, Case kind) {
        BlockPos post = o.add(6, POST, 8), low = kind == Case.TABLED ? o.add(-1, FOOT, 0) : kind == Case.WALLED ? o.add(3, FOOT, -WALLED_OFF)
                : o.add(TOP + RUN / 2, -RUN - RUN / 2, 4);
        for (int y = 0; y < POST; y++) context.getWorld().setBlockState(post.withY(o.getY() + y), Blocks.STONE_BRICK_WALL.getDefaultState());
        var campaign = f.runtime.campaignForTest(f.id);
        campaign.knowledge().in("minecraft:overworld");
        for (BlockPos table : List.of(post, low)) {
            context.getWorld().setBlockState(table, Blocks.CRAFTING_TABLE.getDefaultState());
            campaign.placedWorkstation(table);
            campaign.knowledge().remember(WorldKnowledge.Kind.CRAFTING_TABLE, table);
        }
    }

    /** Where it stands in its stairs on its way out, and where they are filled below it: so many steps from the top. */
    private static final int STANDS = 6, FILLED = 10;
    /** The same with its stairs cut behind it: deeper, so that it is under ground for the whole watch, and asked for a way after every few levels. */
    private static final int DEEP = 14;

    private static int stands(Case kind) { return kind == Case.CUT_BELOW ? DEEP : STANDS; }

    /** The feet cells of its stairs, from the top down: twenty down to the east, away from its portal, twenty back to the west, the rest on, and a tunnel to the portal. */
    private static List<BlockPos> stairs(Case kind) {
        var way = new ArrayList<BlockPos>();
        for (int i = 0; i <= RUN; i++) way.add(new BlockPos(TOP + i, -i, 0));
        for (int z = 1; z <= 3; z++) way.add(new BlockPos(TOP + RUN, -RUN, z));
        for (int i = 1; i <= RUN; i++) way.add(new BlockPos(TOP + RUN - i, -RUN - i, 3));
        for (int z = 2; z >= 0; z--) way.add(new BlockPos(TOP, -2 * RUN, z));
        int last = -FOOT - 2 * RUN;
        for (int i = 1; i <= last; i++) way.add(new BlockPos(TOP - i, -2 * RUN - i, 0));
        int foot = TOP - last;
        if (kind == Case.FRAME) {
            for (int z = 1; z <= 2; z++) way.add(new BlockPos(foot, FOOT, z));
            for (int x = foot - 1; x >= 1; x--) way.add(new BlockPos(x, FOOT, 2)); // The last beside the frame's south foot.
        } else for (int x = foot - 1; x >= (kind == Case.SHUT ? 5 : 2); x--) way.add(new BlockPos(x, FOOT, 0));
        if (kind.tables()) way.add(new BlockPos(1, FOOT + 1, 0)); // As 303 Kindred's, kept as it stood in its portal: the last walk of it ends in there.
        return way;
    }

    private static void ground(TestContext context, BlockPos o, Case kind) {
        var world = context.getWorld();
        int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
        FixtureGround.keep(context, o.add(WEST, FOOT - 2, -SIDE), o.add(EAST, 8, SIDE));
        FixtureGround.keep(context, o.add(FAR_WEST, -THIN, -FAR_SIDE), o.add(FAR_EAST, 4, FAR_SIDE));
        for (int x = FAR_WEST; x <= FAR_EAST; x++) for (int z = -FAR_SIDE; z <= FAR_SIDE; z++) for (int y = -THIN; y <= 4; y++) {
            world.setBlockState(o.add(x, y, z), (y >= 0 ? Blocks.AIR : y == -1 ? Blocks.GRASS_BLOCK : Blocks.STONE).getDefaultState(), quiet);
        }
        for (int x = WEST; x <= EAST; x++) for (int z = -SIDE; z <= SIDE; z++) for (int y = FOOT - 2; y <= 8; y++) {
            world.setBlockState(o.add(x, y, z), (y >= 0 ? Blocks.AIR : y == -1 ? Blocks.GRASS_BLOCK : Blocks.STONE).getDefaultState(), quiet);
        }
        for (int x = 0; x <= 2; x++) for (int z = -2; z <= 1; z++) for (int y = FOOT; y <= FOOT + 4; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState(), quiet);
        for (BlockPos cell : stairs(kind)) for (int up = 0; up <= 2; up++) world.setBlockState(o.add(cell).up(up), Blocks.AIR.getDefaultState(), quiet);
        if (kind == Case.FRAME) for (int up = 0; up <= 2; up++) world.setBlockState(o.add(2, FOOT + up, 1), Blocks.AIR.getDefaultState(), quiet);
        NativeSealedPortalGameTests.litFrame(world, frame(o));
        if (kind.out()) since(context, o, kind); // Shut from the first, so that its light is worked out before it stands there.
    }

    private static BlockPos frame(BlockPos o) { return o.add(1, FOOT, -2); }

    /** What changes at the stairs while it is away. */
    private static void since(TestContext context, BlockPos o, Case kind) {
        var world = context.getWorld();
        // Three of its second flight's steps gone, and ten below them.
        if (kind == Case.BROKEN) for (int x = 50; x <= 52; x++) for (int z = 2; z <= 4; z++) for (int y = -38; y <= -26; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
        if (kind.out()) for (int i = 0; i <= stands(kind) - 3; i++) for (int up = 0; up <= 2; up++) world.setBlockState(o.add(stairs(kind).get(i)).up(up), Blocks.STONE.getDefaultState());
        if (kind.out()) world.setBlockState(o.add(stairs(kind).get(stands(kind) - 2)).up(2), Blocks.STONE.getDefaultState());
        if (kind == Case.CLIMBING) for (int up = 0; up <= 2; up++) world.setBlockState(o.add(stairs(kind).get(FILLED)).up(up), Blocks.COBBLESTONE.getDefaultState());
        // Three steps of its first flight gone, and ten below them.
        if (kind == Case.CUT_BELOW) for (int x = 57; x <= 59; x++) for (int z = -1; z <= 1; z++) for (int y = -28; y <= -15; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
        if (kind == Case.FRAME) for (int up = 0; up <= 2; up++) for (int x = 2; x <= 3; x++) world.setBlockState(o.add(x, FOOT + up, x == 2 ? 1 : 2), Blocks.COBBLESTONE.getDefaultState());
    }

    private static boolean pickaxe(ServerPlayerEntity player) {
        for (int slot = 0; slot < player.getInventory().size(); slot++) if (player.getInventory().getStack(slot).isIn(ItemTags.PICKAXES)) return true;
        return false;
    }

    private static int obsidian(TestContext context, BlockPos o) {
        int whole = 0;
        for (int z = 0; z <= 3; z++) for (int up = 0; up <= 4; up++) if (context.getWorld().getBlockState(frame(o).south(z).up(up)).isOf(Blocks.OBSIDIAN)) whole++;
        return whole;
    }

    private static int open(TestContext context, BlockPos o) {
        int open = 0;
        for (BlockPos p : BlockPos.iterate(o.add(WEST, FOOT - 2, -SIDE), o.add(EAST, -1, SIDE))) if (context.getWorld().getBlockState(p).isAir()) open++;
        return open;
    }

    private static void kit(ServerPlayerEntity player, BlockPos at, Case kind) {
        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
        player.setVelocity(Vec3d.ZERO);
        player.getInventory().clear();
        NativeStrongholdGameTests.stockedForTheNether(player);
        boolean none = kind.bare();
        for (int slot : new int[] {1, 2}) player.getInventory().setStack(slot, none ? ItemStack.EMPTY : new ItemStack(Items.IRON_PICKAXE));
        player.getInventory().offHand.set(0, new ItemStack(Items.SHIELD));
        if (kind.tables()) {
            for (int slot = 0; slot < 36; slot++) {
                var stack = player.getInventory().getStack(slot);
                if (stack.isIn(ItemTags.PICKAXES) || stack.isIn(ItemTags.STONE_TOOL_MATERIALS) || stack.isIn(ItemTags.LOGS) || stack.isIn(ItemTags.PLANKS) || stack.isOf(Items.CRAFTING_TABLE) || stack.isOf(Items.STICK)) player.getInventory().setStack(slot, ItemStack.EMPTY);
            }
            player.getInventory().setStack(1, new ItemStack(Items.STICK, 10));
            player.getInventory().setStack(2, new ItemStack(Items.COBBLESTONE, 64));
        }
        player.getInventory().armor.set(2, new ItemStack(Items.IRON_CHESTPLATE));
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    /** STAGED: its gathering for the trip and for a spare pickaxe over, as they are after their time: it is bound for its portal. */
    private static void bound(PlayerRuntime runtime, java.util.UUID id, ServerPlayerEntity player) {
        var wants = runtime.campaignForTest(id).followUps();
        NativeDigBudgetGameTests.spareGivenUp(wants);
        wants.end(dev.kindred.core.guide.Objective.NETHER_TRIP, player, "STAGED: gathering for the Nether trip has stalled");
    }

    private static final int NO_MEMORY = -1;

    /** How often it set out on a way it knew, or dropped one; {@link #NO_MEMORY} on a build that keeps no such ways. */
    private static int told(PlayerRuntime runtime, java.util.UUID id, String what) {
        try {
            return (int) StrongholdLeg.class.getDeclaredMethod(what).invoke(runtime.campaignForTest(id).stronghold());
        } catch (NoSuchMethodException without) {
            return NO_MEMORY; // The build before F-25c6k50.
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void run(TestContext context, String name, Case kind) {
        int watch = kind.bare() && kind != Case.CUT_BELOW ? KNOWN_WATCH : DUG_WATCH;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 400);
        BlockPos o = context.getAbsolutePos(new BlockPos(43, 6, 60)).up(100).toImmutable(), start = o.add(0, 0, 4);
        var way = stairs(kind).stream().map(cell -> o.add(cell).toImmutable()).toList();
        ServerPlayerEntity[] dead = {null};
        int[] ticks = {0}, atFoot = {0}, dug = {0};
        boolean[] shut = {false};
        int[] inPortal = {0};
        String[] verdict = {null}, last = {""};
        StringBuilder seen = new StringBuilder();
        List<String> pickaxe = kind.tables() ? NativeBlazeHurtGameTests.watch(context, name, "F-25c6n31") : List.of();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    ground(context, o, kind);
                    BlockPos frame = frame(o);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    // With pickaxes down there, in every case: with none it set out up its stairs at once, and that walk, still running at the top, led it down them again.
                    kit(f.player(), kind == Case.NEVER ? start : way.getLast(), kind.bare() ? Case.NEVER : kind);
                    f.player().setSpawnPoint(context.getWorld().getRegistryKey(), start, 0, true, false);
                })
                // With the light of the ground just laid not worked out yet, the stairs' foot, or its stand in them, is under open sky, and its way in is forgotten there.
                .createAndAdd(() -> FixtureGround.lightSettled(context, kind.out() ? way.get(stands(kind)) : o.add(2, FOOT, 0)))
                .createAndAdd(() -> {
                    context.assertTrue(f.player().isOnGround(), "Set in place");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    if (kind != Case.NEVER && !kind.out()) f.runtime.campaignForTest(f.id).wayInForTest(context.getWorld(), way.getLast(), kind.tables() ? way.subList(3, way.size()) : way); // From three steps down: its last walk of fourteen steps then ends in the portal.
                })
                // At the foot of its stairs for a few passes of its plan, before it could be through.
                .createAndAdd(() -> context.assertTrue(kind == Case.NEVER || ++atFoot[0] > 12, "By its portal"))
                .createAndAdd(() -> {
                    if (kind == Case.NEVER) return;
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() != World.NETHER, "STAGING: not through yet");
                    if (!kind.out()) since(context, o, kind);
                    if (kind == Case.DIED) {
                        dead[0] = f.player();
                        dead[0].getInventory().clear();
                        dead[0].damage(context.getWorld().getDamageSources().genericKill(), 1000);
                    } else if (kind.out()) {
                        // What it has walked since: from the portal's foot up to where it stands, and nothing of how it came there.
                        kit(f.player(), way.get(stands(kind)), kind);
                        f.runtime.campaignForTest(f.id).wayInForTest(context.getWorld(), way.get(stands(kind)), way.subList(stands(kind), way.size()).reversed());
                    } else kit(f.player(), start, kind);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null && player != dead[0] && player.isAlive(), "Respawned as a fresh body");
                    if (kind == Case.DIED && player.getInventory().isEmpty()) kit(player, start, kind);
                    context.assertTrue(player.isOnGround() && player.getBlockY() >= o.getY() - (kind.out() ? stands(kind) : 0), "At the top");
                    bound(f.runtime, f.id, player);
                    if (kind.tables()) tables(context, f, o, kind);
                    dug[0] = open(context, o);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    int t = ticks[0]++;
                    boolean through = player != null && player.getServerWorld().getRegistryKey() == World.NETHER;
                    // STAGED: shut behind it once it is well down. With the open land in reach no plain walk of its finds a way into a portal, and 303 Kindred's last one did.
                    if (kind.tables() && !shut[0] && !through && player != null && player.getBlockY() < o.getY() - 2 * RUN) {
                        shut[0] = true;
                        for (int i = 0; i < 6; i++) for (int up = 0; up <= 2; up++) context.getWorld().setBlockState(way.get(i).up(up), Blocks.STONE.getDefaultState());
                    }
                    if (kind.tables() && !through && player != null && player.getBlockStateAtPos().isOf(Blocks.NETHER_PORTAL) && !pickaxe(player)) inPortal[0]++;
                    int whole = obsidian(context, o), taken = told(f.runtime, f.id, "knownWaysTakenForTest"), dropped = told(f.runtime, f.id, "knownWaysDroppedForTest");
                    if (whole < 14) verdict[0] = "A block of the portal's frame broken";
                    else if (player == null || !player.isAlive()) verdict[0] = through ? "" : "Died";
                    else if (through) verdict[0] = "";
                    else if (kind == Case.CUT_BELOW && (taken > 1 || dropped > 1)) verdict[0] = "The cut way taken again";
                    else if (t >= watch) verdict[0] = kind != Case.CUT_BELOW ? "Not through" : taken == NO_MEMORY || taken == 1 && dropped == 1 ? "" : "The cut way not tried and dropped";
                    if (kind == Case.CUT_BELOW && through) verdict[0] = "NOT TESTED: through, past its cut stairs";
                    if ((kind == Case.NEVER || kind == Case.SHUT) && taken > 0) verdict[0] = "A way taken it has none of";
                    if (kind.tables() && through && verdict[0].isEmpty()) {
                        long gaveUp = pickaxe.stream().filter(l -> l.contains("without a pickaxe")).count();
                        boolean held = pickaxe(player);
                        if (gaveUp == 0) verdict[0] = "STAGING: its pickaxe not given up at the top";
                        else if (kind != Case.WALLED && !held) verdict[0] = "Through without a pickaxe, past its table";
                        else if (kind == Case.WALLED && gaveUp > 2) verdict[0] = "Given up " + gaveUp + " times";
                        if (verdict[0].isEmpty()) KindredMod.LOGGER.info("Table-by-portal fixture ({}, {}): given up {} time(s), a pickaxe held: {}, {} ticks in its portal with none", name, kind, gaveUp, held, inPortal[0]);
                    }
                    if (!through && player != null) {
                        String progress = f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(f.id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
                        String step = progress.replaceAll("-?\\d+, ?-?\\d+, ?-?\\d+", "@");
                        if (!step.equals(last[0]) && seen.length() < 1_600) seen.append(' ').append(t).append(" @").append(player.getBlockPos().subtract(o).toShortString().replace(" ", "")).append(' ').append(progress).append(';');
                        last[0] = step;
                    }
                    context.assertTrue(verdict[0] != null, "On its way, " + t + ";" + seen);
                    KindredMod.LOGGER.info("Known way ({}, {}): {} after {} ticks, ways taken {}, dropped {}, {} cells opened, frame {} of 14;{}{}", name, kind,
                            verdict[0].isEmpty() ? "PASS" : verdict[0], t, taken, dropped, open(context, o) - dug[0], whole, kind.tables() ? " in its portal with none for " + inPortal[0] + " ticks;" + " " + String.join("; ", pickaxe.stream().filter(l -> l.startsWith("F-25c6n31")).toList()) + ";" : "", seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(name + ": " + verdict[0] + ";" + seen)))
                .completeIfSuccessful();
    }
}
