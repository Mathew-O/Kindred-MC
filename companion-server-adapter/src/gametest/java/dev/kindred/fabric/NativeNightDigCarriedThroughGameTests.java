package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player that begins to dig itself in for the night finishes: it shuts the hole before it goes on with
 * anything else, works below it if there is work there, and does not come up before day. A walk it was on stops for the dig.
 *
 * Technical: F-25c6k36, STAGED from the nights of main-t72c and e40c14 with many turns between dig and errand. The cases and
 * the bars are in its evidence. Flat ground, three of dirt over stone, no mob near. "Shut": no way through open cells from
 * where it stands to one under the open sky.
 */
public final class NativeNightDigCarriedThroughGameTests implements FabricGameTest {
    static final int SHUT = 1_200, MOVING = 400, WALK_ENDS = 40, DIG_BROKEN = 200, WALK_WATCH = 1_500;
    private static final long FROM = 18_000, DAWN = 23_460, DUSK_WALK = 11_000, NIGHTFALL = 14_000;
    private static final int DEEP = 14, HIGH = 8, IRON_DOWN = 12, TREE_OFF = 54, WIDE = 34, VEIN = 8, LOAD = 24;

    private enum Scene { STONE, REOPENED, TURNS, DOWN, CRAFT, BELOW, WALK }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK0", tickLimit = 6_600)
    public void walk0(TestContext context) { night(context, "WalksA", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW0", tickLimit = 6_600)
    public void below0(TestContext context) { night(context, "BelowA", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK1", tickLimit = 6_600)
    public void walk1(TestContext context) { night(context, "WalksB", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW1", tickLimit = 6_600)
    public void below1(TestContext context) { night(context, "BelowB", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK2", tickLimit = 6_600)
    public void walk2(TestContext context) { night(context, "WalksC", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW2", tickLimit = 6_600)
    public void below2(TestContext context) { night(context, "BelowC", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK3", tickLimit = 6_600)
    public void walk3(TestContext context) { night(context, "WalksD", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW3", tickLimit = 6_600)
    public void below3(TestContext context) { night(context, "BelowD", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK4", tickLimit = 6_600)
    public void walk4(TestContext context) { night(context, "WalksE", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW4", tickLimit = 6_600)
    public void below4(TestContext context) { night(context, "BelowE", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK5", tickLimit = 6_600)
    public void walk5(TestContext context) { night(context, "WalksF", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW5", tickLimit = 6_600)
    public void below5(TestContext context) { night(context, "BelowF", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK6", tickLimit = 6_600)
    public void walk6(TestContext context) { night(context, "WalksG", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW6", tickLimit = 6_600)
    public void below6(TestContext context) { night(context, "BelowG", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK7", tickLimit = 6_600)
    public void walk7(TestContext context) { night(context, "WalksH", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW7", tickLimit = 6_600)
    public void below7(TestContext context) { night(context, "BelowH", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK8", tickLimit = 6_600)
    public void walk8(TestContext context) { night(context, "WalksI", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW8", tickLimit = 6_600)
    public void below8(TestContext context) { night(context, "BelowI", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK9", tickLimit = 6_600)
    public void walk9(TestContext context) { night(context, "WalksJ", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW9", tickLimit = 6_600)
    public void below9(TestContext context) { night(context, "BelowJ", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK10", tickLimit = 6_600)
    public void walk10(TestContext context) { night(context, "WalksK", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW10", tickLimit = 6_600)
    public void below10(TestContext context) { night(context, "BelowK", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK11", tickLimit = 6_600)
    public void walk11(TestContext context) { night(context, "WalksL", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW11", tickLimit = 6_600)
    public void below11(TestContext context) { night(context, "BelowL", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK12", tickLimit = 6_600)
    public void walk12(TestContext context) { night(context, "WalksM", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW12", tickLimit = 6_600)
    public void below12(TestContext context) { night(context, "BelowM", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK13", tickLimit = 6_600)
    public void walk13(TestContext context) { night(context, "WalksN", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW13", tickLimit = 6_600)
    public void below13(TestContext context) { night(context, "BelowN", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK14", tickLimit = 6_600)
    public void walk14(TestContext context) { night(context, "WalksO", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW14", tickLimit = 6_600)
    public void below14(TestContext context) { night(context, "BelowO", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK15", tickLimit = 6_600)
    public void walk15(TestContext context) { night(context, "WalksP", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW15", tickLimit = 6_600)
    public void below15(TestContext context) { night(context, "BelowP", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK16", tickLimit = 6_600)
    public void walk16(TestContext context) { night(context, "WalksQ", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW16", tickLimit = 6_600)
    public void below16(TestContext context) { night(context, "BelowQ", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK17", tickLimit = 6_600)
    public void walk17(TestContext context) { night(context, "WalksR", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW17", tickLimit = 6_600)
    public void below17(TestContext context) { night(context, "BelowR", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK18", tickLimit = 6_600)
    public void walk18(TestContext context) { night(context, "WalksS", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW18", tickLimit = 6_600)
    public void below18(TestContext context) { night(context, "BelowS", Scene.BELOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigWALK19", tickLimit = 6_600)
    public void walk19(TestContext context) { night(context, "WalksT", Scene.WALK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "nightDigBELOW19", tickLimit = 6_600)
    public void below19(TestContext context) { night(context, "BelowT", Scene.BELOW); }

    private static boolean open(TestContext context, BlockPos cell) {
        return context.getWorld().getBlockState(cell).getCollisionShape(context.getWorld(), cell).isEmpty();
    }

    /** The way through open cells, side by side or one over another, from {@code feet} to one under the open sky; empty with none: shut in. */
    private static java.util.List<BlockPos> wayOut(TestContext context, BlockPos feet) {
        var world = context.getWorld();
        var from = new java.util.HashMap<BlockPos, BlockPos>();
        var next = new java.util.ArrayDeque<BlockPos>();
        BlockPos start = feet.toImmutable();
        next.add(start);
        from.put(start, start);
        while (!next.isEmpty() && from.size() < 12_000) {
            BlockPos cell = next.poll();
            if (!open(context, cell)) continue;
            if (world.isSkyVisible(cell)) {
                var way = new java.util.ArrayList<BlockPos>();
                for (BlockPos at = cell; ; at = from.get(at)) {
                    way.add(0, at);
                    if (at.equals(start)) return way;
                }
            }
            for (Direction side : Direction.values()) if (from.putIfAbsent(cell.offset(side), cell) == null) next.add(cell.offset(side));
        }
        return java.util.List.of();
    }

    /** A wall or roof block of the cell it stands in with the open sky just beyond it; null with none. */
    private static BlockPos outerWall(TestContext context, BlockPos feet) {
        var cells = new java.util.ArrayList<BlockPos>();
        for (Direction side : Direction.Type.HORIZONTAL) { cells.add(feet.offset(side)); cells.add(feet.up().offset(side)); }
        cells.add(feet.up(2));
        for (BlockPos cell : cells) {
            if (open(context, cell)) continue;
            for (Direction side : Direction.values()) if (open(context, cell.offset(side)) && context.getWorld().isSkyVisible(cell.offset(side))) return cell;
        }
        return null;
    }

    private static void lay(TestContext context, BlockPos o, Scene scene) {
        var world = context.getWorld();
        BlockPos low = scene == Scene.WALK ? o.add(-6, -DEEP, -10) : o.add(-WIDE, -DEEP, -WIDE), high = scene == Scene.WALK ? o.add(TREE_OFF + 6, HIGH, 10) : o.add(WIDE, HIGH, WIDE);
        FixtureGround.keep(context, low, high);
        for (BlockPos cell : BlockPos.iterate(low, high)) {
            int down = o.getY() - cell.getY();
            world.setBlockState(cell, (down <= 0 ? Blocks.AIR : down <= 3 ? Blocks.DIRT : Blocks.STONE).getDefaultState());
        }
        if (scene == Scene.DOWN) for (BlockPos ore : iron(o, scene)) world.setBlockState(ore, Blocks.IRON_ORE.getDefaultState());
        if (scene == Scene.WALK) for (BlockPos log : tree(o)) world.setBlockState(log, Blocks.OAK_LOG.getDefaultState());
        if (scene == Scene.TURNS) {
            // A trunk over it, its two lowest logs cut, as e40c14's 707 Kindred stood; the dirt deeper, so the stone is well below.
            for (BlockPos cell : BlockPos.iterate(o.add(-WIDE, -6, -WIDE), o.add(WIDE, -1, WIDE))) world.setBlockState(cell, Blocks.DIRT.getDefaultState());
            var leaves = Blocks.OAK_LEAVES.getDefaultState().with(net.minecraft.block.LeavesBlock.PERSISTENT, true);
            for (BlockPos cell : BlockPos.iterate(o.add(-2, 4, -2), o.add(2, 7, 2))) world.setBlockState(cell, leaves);
            for (int y = 2; y <= 6; y++) world.setBlockState(o.up(y), Blocks.OAK_LOG.getDefaultState());
        }
        if (scene == Scene.BELOW) {
            BlockPos feet = o.down(8);
            for (int x = 0; x <= 5; x++) for (int y = 0; y <= 1; y++) world.setBlockState(feet.add(x, y, 0), Blocks.AIR.getDefaultState());
            for (BlockPos ore : iron(o, scene)) world.setBlockState(ore, Blocks.IRON_ORE.getDefaultState());
        }
    }

    private static java.util.List<BlockPos> iron(BlockPos o, Scene scene) {
        var ore = new java.util.ArrayList<BlockPos>();
        // A vein all round where its shelter comes to be, eight off, from its level down: whichever way it mines on, it meets it.
        if (scene == Scene.DOWN) for (int x = -VEIN; x <= VEIN; x++) for (int z = -VEIN; z <= VEIN; z++) for (int y = -IRON_DOWN; y <= -4; y++) {
            if (Math.max(Math.abs(x), Math.abs(z)) == VEIN) ore.add(o.add(x, y, z - 4));
        }
        if (scene == Scene.BELOW) for (int x = 3; x <= 5; x++) ore.add(o.add(x, -8, 1));
        return ore;
    }

    private static java.util.List<BlockPos> tree(BlockPos o) {
        var logs = new java.util.ArrayList<BlockPos>();
        for (int y = 0; y <= 3; y++) logs.add(o.add(TREE_OFF, y, 0));
        return logs;
    }

    private static void night(TestContext context, String name, Scene scene) {
        boolean walk = scene == Scene.WALK;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, walk ? 3_400 : (int) (DAWN - FROM) + 800);
        BlockPos o = context.getAbsolutePos(new BlockPos(walk ? 12 : 40, 16, 40)), start = scene == Scene.BELOW ? o.down(8) : o;
        int[] ticks = {0}, open = {0}, shutAt = {-1}, shutFor = {0}, turns = {0}, turnsOpen = {0}, askedAt = {-1}, brokenAt = {-1}, walkEnded = {-1}, nightAt = {-1}, ore = {-1}, made = {-1}, takenAt = {-1}, againAt = {-1}, waited = {0};
        boolean[] digging = {false}, wasShut = {false};
        String[] failed = {null}, last = {""}, lastBroken = {"-"};
        double[] from = {0};
        StringBuilder trail = new StringBuilder(), opened = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    lay(context, o, scene);
                    var world = context.getWorld();
                    var player = f.player();
                    var held = player.getInventory();
                    held.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    ItemStack[] kit = walk ? new ItemStack[0] : scene == Scene.STONE || scene == Scene.REOPENED || scene == Scene.TURNS ? new ItemStack[] {new ItemStack(Items.WOODEN_PICKAXE), new ItemStack(Items.STICK, 8), new ItemStack(Items.OAK_LOG, 16)}
                            : new ItemStack[] {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STICK, 8), new ItemStack(Items.OAK_LOG, 16),
                                    new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.CRAFTING_TABLE), new ItemStack(Items.FURNACE), new ItemStack(Items.COAL, 16),
                                    new ItemStack(Items.BREAD, 16), scene == Scene.CRAFT ? new ItemStack(Items.RAW_IRON, LOAD) : ItemStack.EMPTY};
                    for (int slot = 0; slot < kit.length; slot++) held.setStack(slot, kit[slot]);
                    if (scene != Scene.STONE && scene != Scene.REOPENED && scene != Scene.TURNS && !walk) held.setStack(40, new ItemStack(Items.SHIELD));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    world.setWeather(12_000, 0, false, false);
                    world.setTimeOfDay(walk ? DUSK_WALK : FROM);
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, walk ? -90 : 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start), "Set in place"))
                // The light of ground just laid comes some ticks after it: until then the sky is "seen" down there.
                .createAndAdd(() -> context.assertTrue(scene != Scene.BELOW || wayOut(context, start).isEmpty() && !context.getWorld().isSkyVisible(start.up()), "Dark below"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(walk ? DUSK_WALK : FROM);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    // STAGED: the tree it knows from before, its world named first.
                    if (walk) {
                        var knowledge = f.runtime.campaignForTest(f.id).knowledge();
                        knowledge.in(context.getWorld().getRegistryKey().getValue().toString());
                        for (BlockPos at : tree(o)) knowledge.remember(WorldKnowledge.Kind.LOG, at);
                    }
                    f.runtime.observeRun(new RunObserver() {
                        @Override
                        public void ended(String p, String skill, String state, String label) {
                            if (label == null) return;
                            if ("native_break".equals(skill) && "COMPLETED".equals(state)) lastBroken[0] = label;
                            if (brokenAt[0] < 0 && "native_break".equals(skill) && "COMPLETED".equals(state) && label.startsWith("Dig in for the night")) brokenAt[0] = ticks[0];
                            // From nightfall on, not from the dig seen given: a walk ended in that very tick was missed.
                            if ((walk ? nightAt[0] >= 0 : askedAt[0] >= 0) && walkEnded[0] < 0 && "native_goto".equals(skill) && !label.startsWith("Dig in")) walkEnded[0] = ticks[0];
                        }
                    });
                })
                .createAndAdd(() -> {
                    int t = ticks[0]++;
                    var player = f.player();
                    BlockPos feet = player.getBlockPos();
                    // STAGED: night falls once it is six blocks into its walk.
                    if (walk && nightAt[0] < 0 && feet.getX() >= o.getX() + 6) nightAt[0] = t;
                    context.getWorld().setTimeOfDay(walk ? nightAt[0] < 0 ? DUSK_WALK : NIGHTFALL : FROM + t);
                    var out = wayOut(context, feet);
                    boolean shut = out.isEmpty();
                    if (!shut && wasShut[0] && shutAt[0] >= 0 && opened.length() < 600) {
                        opened.append(" at ").append(t).append(" after ").append(lastBroken[0]).append(", its way out");
                        for (BlockPos cell : out) opened.append(' ').append(cell.subtract(o).toShortString().replace(" ", ""));
                        opened.append(';');
                    }
                    wasShut[0] = shut;
                    if (shut) shutFor[0]++;
                    open[0] = shut ? 0 : open[0] + 1;
                    if (shut && askedAt[0] >= 0 && shutAt[0] < 0) shutAt[0] = t;
                    // STAGED: a wall of its shelter taken out from outside, twenty ticks or more after it was shut in.
                    if (scene == Scene.REOPENED && takenAt[0] < 0 && shutAt[0] >= 0 && t >= shutAt[0] + 20 && shut && player.isOnGround()) {
                        BlockPos wall = outerWall(context, feet);
                        if (wall != null) {
                            context.getWorld().setBlockState(wall, Blocks.AIR.getDefaultState());
                            takenAt[0] = t;
                            lastBroken[0] = "the fixture, at " + wall.subtract(o).toShortString();
                        }
                    } else if (takenAt[0] >= 0 && againAt[0] < 0 && shut) againAt[0] = t;
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        boolean dig = progress.contains("Dig in for the night") || progress.contains("Seal the shelter") || progress.contains("aylight");
                        if (progress.contains("Dig in for the night") && askedAt[0] < 0) { askedAt[0] = t; from[0] = player.getX(); }
                        if (askedAt[0] >= 0 && digging[0] && !dig) { turns[0]++; if (shutAt[0] < 0) turnsOpen[0]++; }
                        digging[0] = dig;
                        if (trail.length() < 2500) trail.append(' ').append(t).append(" @").append(feet.subtract(o).toShortString()).append(shut ? " shut " : " ").append(progress).append(';');
                    }
                    if (last[0].endsWith("Wait for daylight")) waited[0]++;
                    if (ore[0] < 0 && player.getInventory().count(Items.RAW_IRON) > (scene == Scene.CRAFT ? LOAD : 0)) ore[0] = t;
                    if (made[0] < 0 && player.getInventory().count(Items.IRON_PICKAXE) > 0) made[0] = shut ? t : 100_000 + t;
                    String at = " (tick " + t + ", at " + feet.subtract(o).toShortString() + (shut ? ", shut" : ", open") + ")";
                    boolean holds = scene == Scene.STONE || scene == Scene.REOPENED || scene == Scene.TURNS || scene == Scene.DOWN || scene == Scene.CRAFT;
                    if (failed[0] == null) {
                        if (!player.isAlive()) failed[0] = "Dead" + at;
                        else if (holds && shutAt[0] < 0 && t > SHUT) failed[0] = "Not shut in within " + SHUT + ", " + turns[0] + " turns" + at;
                        else if (holds && turnsOpen[0] > 0) failed[0] = "Back to an errand before it was shut in" + at;
                        else if (holds && shutAt[0] >= 0 && open[0] > MOVING) failed[0] = "Open again for more than " + MOVING + at;
                        else if (takenAt[0] >= 0 && againAt[0] < 0 && t > takenAt[0] + MOVING) failed[0] = "Not shut again " + MOVING + " ticks after a wall was taken out" + at;
                        else if (scene == Scene.BELOW && askedAt[0] >= 0) failed[0] = "A dig for the night from below" + at;
                        else if (walk && askedAt[0] >= 0 && walkEnded[0] < 0 && t > askedAt[0] + WALK_ENDS) failed[0] = "Its walk not ended " + WALK_ENDS + " ticks after the dig was given" + at;
                        else if (walk && askedAt[0] >= 0 && brokenAt[0] < 0 && t > askedAt[0] + DIG_BROKEN) failed[0] = "No block of the dig broken " + DIG_BROKEN + " ticks after it was given" + at;
                        else if (walk && t > WALK_WATCH) failed[0] = "No dig for the night given within " + WALK_WATCH + at;
                    }
                    // A failure stands, but the night is watched to its end, for what is printed.
                    boolean over = !player.isAlive() || (walk ? failed[0] != null || brokenAt[0] >= 0 && walkEnded[0] >= 0 : FROM + t >= DAWN)
                            || scene == Scene.BELOW && (failed[0] != null || ore[0] >= 0 || t >= SHUT);
                    context.assertTrue(over, "Watching: " + t);
                    if (failed[0] == null && scene == Scene.BELOW && ore[0] < 0) failed[0] = "No iron mined within " + SHUT + at;
                    if (failed[0] == null && scene == Scene.REOPENED && takenAt[0] < 0) failed[0] = "Never by an outer wall to take out" + at;
                    if (failed[0] == null && scene == Scene.DOWN && (ore[0] < 0 || !shut)) failed[0] = (shut ? "No iron mined that night" : "Not shut at dawn") + at;
                    if (failed[0] == null && scene == Scene.CRAFT && (made[0] < 0 || made[0] >= 100_000)) failed[0] = "No iron pickaxe made shut in that night" + at;
                    KindredMod.LOGGER.info("Night dig carried through ({}): {}; the dig given at {}, shut in at {}, {} of {} ticks shut, turns {} ({} before it was shut), iron mined at {} ({} held), a pickaxe at {}, the walk ended at {}, a block of the dig at {}, {} blocks on from where it was given; waited for daylight {} ticks; a wall taken out at {}, shut again at {}; came open:{}; its steps:{}",
                            name, failed[0] == null ? "passed" : "failed: " + failed[0], askedAt[0], shutAt[0], shutFor[0], t, turns[0], turnsOpen[0], ore[0], player.getInventory().count(Items.RAW_IRON), made[0],
                            walkEnded[0], brokenAt[0], askedAt[0] < 0 ? 0 : Math.round(player.getX() - from[0]), waited[0], takenAt[0], againAt[0], opened.isEmpty() ? " never" : opened, trail);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .createAndAdd(() -> context.assertTrue(failed[0] == null, GameTestMessages.cap(name + ": " + failed[0] + "; its steps:" + trail)))
                .completeIfSuccessful();
    }
}
