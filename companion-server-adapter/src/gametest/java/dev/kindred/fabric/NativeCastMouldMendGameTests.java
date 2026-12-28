package dev.kindred.fabric;

import com.google.gson.JsonObject;
import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * In plain terms: a player pouring its portal's frame needs a block behind it to pour against, and can't set one, for a hole under its place.
 * It fills that and pours on, where it went to and fro before. Where nothing can be mended it leaves the frame and says why.
 *
 * Technical: F-25c4gb. HOLE is 202 Sol's kept moment in e40c17 (run 52113845892, tick 102,320), its ground, bag, memory and goal, played by {@link ReplayGameTests#play}:
 * passes once an obsidian more stands in the box than at first, alive, within {@value #KEPT} ticks. WEB is 8675309 Sol's on
 * main-t72c (tick 51,080), a cobweb where its top cell's water needs a face: one obsidian more in that same frame, within the same. FLOOR is STAGED on what 202 Sol had
 * later in that game: nine of ten cast in an open hall, the last one's water wanting a block that only the third of its front stands reaches, and the ground of that
 * stand and two more dug out one deep: the tenth cast within {@value #LET_GO} ticks. NOTHING, a guard, is STAGED as {@link NativeOreOverFrameGameTests}, nine of ten cast, and all behind and over the
 * frame open, so that the last one's water has no face and no mould can be set from in front: the frame let go with this row's words within {@value #LET_GO} ticks,
 * at most four blocks set for it.
 */
public final class NativeCastMouldMendGameTests implements FabricGameTest {
    static final int KEPT = 3000, LET_GO = 1200, BEDS_DOWN = 450, GOES = 900;

    @GameTest(templateName = "kindred_gametest:f25c4gb/sol-102320", batchId = "castMouldHole", tickLimit = KEPT + 1000)
    public void aHoleUnderItsMouldIsFilledAndTheFirstCast(TestContext context) { kept(context, "sol-102320", null); }

    /**
     * KEPT_UP, STAGED (F-25c4hz): HOLE's moment, its own creeper held unhurt where it was recorded, in the test plot's wall of barriers, where it chokes
     * within 200 ticks unless it walks out, and at tick {@value #BEDS_DOWN}, as the player makes room for its bed, set down where the player stood as the moment was kept, 6 blocks off and still held. The game refuses
     * the bed with it so near, within 8 across and 5 up or down. At tick {@value #GOES} it is taken out of the scene. As HOLE it passes:
     * an obsidian more, alive, within {@value #KEPT} ticks.
     */
    @GameTest(templateName = "kindred_gametest:f25c4gb/sol-102320", batchId = "castKeptUp", tickLimit = KEPT + 1000)
    public void keptUpByACreeperItSleepsOnceItIsGoneAndCastsOn(TestContext context) { kept(context, "sol-102320", null, true); }

    @GameTest(templateName = "kindred_gametest:f25c4gb/sol-51080", batchId = "castMouldWeb", tickLimit = KEPT + 1000)
    public void aCobwebInItsMouldsPlaceIsClearedAndTheFrameCastOn(TestContext context) {
        BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN.up()).add(17, 8, 17);
        kept(context, "sol-51080", new PortalRunCampaign.PortalSite(origin, Direction.WEST, Direction.SOUTH, origin.add(-1, 0, -2)));
    }

    private static void kept(TestContext context, String id, PortalRunCampaign.PortalSite frame) { kept(context, id, frame, false); }

    private static void kept(TestContext context, String id, PortalRunCampaign.PortalSite frame, boolean keptUp) {
        JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c4gb/" + id + ".json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The kept moment could not be read", unreadable);
        }
        int[] seen = {0, -1};
        String[] verdict = {null};
        net.minecraft.entity.mob.CreeperEntity[] creeper = {null};
        String said = keptUp ? "KEPT_UP" : id;
        ReplayGameTests.play(context, replay, "f25c4gb-" + said, 1, KEPT, body -> {
            if (!keptUp) return;
            creeper[0] = itsCreeper(context, replay);
            creeper[0].setAiDisabled(true);
            creeper[0].setInvulnerable(true);
            creeper[0].setHealth(creeper[0].getMaxHealth());
        }, body -> {
            if (verdict[0] != null) return verdict[0];
            int now = frame == null ? inBox(context, replay) : inFrame(context, frame);
            if (seen[1] < 0) seen[1] = now;
            seen[0]++;
            if (creeper[0] != null && seen[0] == BEDS_DOWN) {
                var at = replay.getAsJsonArray("at");
                Vec3d by = Vec3d.of(context.getAbsolutePos(BlockPos.ORIGIN.up())).add(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
                creeper[0].refreshPositionAndAngles(by.x, by.y, by.z, 0, 0);
                KindredMod.LOGGER.info("MOULDMEND {}: its creeper {} off at {}, alive {}", said, creeper[0].distanceTo(body), seen[0], creeper[0].isAlive());
            }
            if (creeper[0] != null && seen[0] == GOES) creeper[0].discard();
            if (body.isDead() || body.getHealth() <= 0) verdict[0] = "died after " + seen[0] + " ticks";
            else if (now > seen[1]) verdict[0] = "";
            if (verdict[0] != null) KindredMod.LOGGER.info("MOULDMEND {}: {} at {}, obsidian {} to {}", said, verdict[0].isEmpty() ? "AS MEANT" : verdict[0], seen[0], seen[1], now);
            return verdict[0];
        });
    }

    /** The one creeper the kept moment has. */
    private static net.minecraft.entity.mob.CreeperEntity itsCreeper(TestContext context, JsonObject replay) {
        BlockPos low = context.getAbsolutePos(BlockPos.ORIGIN.up());
        var size = replay.getAsJsonArray("size");
        var box = new net.minecraft.util.math.Box(low.down()).stretch(size.get(0).getAsInt(), size.get(1).getAsInt(), size.get(2).getAsInt());
        var creepers = context.getWorld().getEntitiesByClass(net.minecraft.entity.mob.CreeperEntity.class, box, creeper -> true);
        context.assertTrue(creepers.size() == 1, "Its kept creeper: " + creepers.size());
        return creepers.getFirst();
    }

    /** The obsidian standing in the recorded box. */
    private static int inBox(TestContext context, JsonObject replay) {
        BlockPos low = context.getAbsolutePos(BlockPos.ORIGIN.up());
        var size = replay.getAsJsonArray("size");
        int n = 0;
        for (BlockPos p : BlockPos.iterate(low, low.add(size.get(0).getAsInt() - 1, size.get(1).getAsInt() - 1, size.get(2).getAsInt() - 1))) if (context.getWorld().getBlockState(p).isOf(Blocks.OBSIDIAN)) n++;
        return n;
    }

    private static int inFrame(TestContext context, PortalRunCampaign.PortalSite site) {
        int n = 0;
        for (int across = 0; across <= 3; across++) for (int up = 0; up <= 4; up++) if (context.getWorld().getBlockState(site.at(across, up)).isOf(Blocks.OBSIDIAN)) n++;
        return n;
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castMouldNothing", tickLimit = LET_GO + 600)
    public void withNothingToMendItLetsTheFrameGoAndSaysWhy(TestContext context) { hall(context, "NoMould", false); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castMouldFloor", tickLimit = LET_GO + 600)
    public void itsStandsGroundDugOutItIsMendedAndTheTenthCast(TestContext context) { hall(context, "NoFloor", true); }

    /** An open hall with the frame in it, nine of ten cast; {@code floor}: its moulds standing but the last one's water's, three of the front row's four floors gone. */
    private static void hall(TestContext context, String name, boolean floor) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, LET_GO + 500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c4gb mends", "F-25c4gb lets go", " gives up the frame site");
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 8, 40));
        var site = new PortalRunCampaign.PortalSite(o.add(-1, 0, 0), Direction.EAST, Direction.NORTH, o.add(0, 0, 2));
        BlockPos start = site.front(floor ? 0 : 1, 0);
        int[] ticks = {0};
        String[] verdict = {null};
        boolean[] laid = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    if (laid[0]) return; // A step is asked again until it passes: the ground is laid once.
                    laid[0] = true;
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos min = o.add(-12, -6, -12), max = o.add(12, 12, 12);
                    FixtureGround.keep(context, min, max);
                    FixtureGround.simulated(context, min, max);
                    for (BlockPos p : BlockPos.iterate(min, max)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    for (BlockPos p : BlockPos.iterate(o.add(-9, 0, -9), o.add(9, 11, 9))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    for (int[] corner : new int[][]{{0, 0}, {3, 0}, {0, 4}, {3, 4}}) world.setBlockState(site.at(corner[0], corner[1]), Blocks.COBBLESTONE.getDefaultState());
                    for (int[] c : new int[][]{{1, 0}, {2, 0}, {0, 1}, {3, 1}, {0, 2}, {3, 2}, {0, 3}, {3, 3}, {floor ? 1 : 2, 4}}) world.setBlockState(site.at(c[0], c[1]), Blocks.OBSIDIAN.getDefaultState());
                    if (floor) {
                        for (int[] c : new int[][]{{0, 1}, {0, 2}, {0, 3}, {0, 4}, {3, 1}, {3, 2}, {3, 3}, {3, 4}, {1, 4}, {1, 5}, {2, 4}})
                            world.setBlockState(site.at(c[0], c[1]).offset(site.toward()), Blocks.COBBLESTONE.getDefaultState());
                        for (int across = 1; across <= 3; across++) world.setBlockState(site.front(across, -1), Blocks.AIR.getDefaultState());
                    }
                    for (int x : new int[]{-8, 8}) for (int z : new int[]{-8, 8}) world.setBlockState(o.add(x, 0, z), Blocks.GLOWSTONE.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    ItemStack[] kit = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.BREAD, 8), new ItemStack(Items.COBBLESTONE, 32),
                            new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.TORCH, 8), new ItemStack(Items.IRON_CHESTPLATE),
                            new ItemStack(Items.IRON_INGOT, 3), new ItemStack(Items.FLINT)};
                    for (int i = 0; i < kit.length; i++) inventory.setStack(i, kit[i]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start), "At its start"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    if (verdict[0] == null) {
                        var player = f.player();
                        long set = lines.stream().filter(l -> l.startsWith("F-25c4gb mends")).count();
                        if (player == null || player.isDead()) verdict[0] = "Died";
                        else if (set > 4) verdict[0] = "More than four blocks set";
                        else if (floor && inFrame(context, site) >= 10) verdict[0] = "";
                        else if (floor && lines.stream().anyMatch(l -> l.startsWith("F-25c4gb lets go"))) verdict[0] = "Let go";
                        else if (lines.stream().anyMatch(l -> l.startsWith("F-25c4gb lets go"))) verdict[0] = "";
                        else if (inFrame(context, site) >= 10) verdict[0] = "The tenth cast: the ground is not as meant";
                        else if (ticks[0] >= LET_GO) verdict[0] = floor ? "The tenth not cast" : "Not let go";
                        if (verdict[0] != null) KindredMod.LOGGER.info("MOULDMEND {}: {} at {}, {} set; {}", name, verdict[0].isEmpty() ? "AS MEANT" : verdict[0], ticks[0], set, String.join("; ", lines));
                    }
                    if (verdict[0] == null) throw new GameTestException("Watching: " + ticks[0]);
                    context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(verdict[0] + " at " + ticks[0] + "; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; " + String.join("; ", lines)));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
