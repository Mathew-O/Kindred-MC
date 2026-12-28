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
 * In plain terms: a player with most of its portal's frame cast doesn't leave it because a block there is out of its reach from where it happens to stand: it goes
 * back to the frame first. And it clears what a player's arm reaches.
 *
 * Technical: F-25c4hk, its parts A and B. BELOW and FAR are 8675309 Sol's kept moment in e40c16's arm A (run 52068583141, tick 80,600), played by
 * {@link ReplayGameTests#play}. BELOW, STAGED in this: its frame of 76,332, eight of ten cast and given up from three below it, is its site again; passes once a ninth
 * stands in it, alive, within {@value #KEPT} ticks. FAR, a guard: nothing given back; passes when this row's lines name no going back to that frame in
 * {@value #WATCHED} ticks. The rest STAGED in a block of stone, the frame's room open but for one cobblestone in the row in front. ABOVE: eight cast, the player in a
 * pocket six over the floor and seven off: passes once a ninth is cast in it, or it is let go with a reason; fails if it pours off its stands, or stands on one block
 * for over {@value #STILL} ticks. NONE, a guard: the same from three below, nothing cast: given up as before, no going back. OVERHEAD: nine cast, the floor of the
 * row in front dug out, so that it stands in the row behind, and stone over the last one, its middle 4.36 from its eyes: the tenth cast within {@value #WATCHED}.
 * WET, a guard: 20261030 Kindred's kept moment in e40a20 (tick 77,460), nothing cast, the site it takes under water: passes once it begins a cast, at that site or
 * another, within {@value #WET_FOR} ticks. In the joint gate, its room cleared by the longer reach, it went to and fro there at a fill it could not get to, 20 of 20.
 */
public final class NativeFrameKeptGameTests implements FabricGameTest {
    static final int KEPT = 3000, WATCHED = 1200, STILL = 1200, ABOVE_FOR = 4000, WET_FOR = 3600;

    private enum Case { ABOVE, NONE, OVERHEAD }

    @GameTest(templateName = "kindred_gametest:f25c4hk/sol-80600", batchId = "frameKeptBelow", tickLimit = KEPT + 1000)
    public void fromBelowItGoesBackToItsFrameAndCastsOn(TestContext context) { kept(context, true); }

    @GameTest(templateName = "kindred_gametest:f25c4hk/sol-80600", batchId = "frameKeptFar", tickLimit = KEPT + 1000)
    public void aFrameLetGoLongAgoIsNotGoneBackTo(TestContext context) { kept(context, false); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "frameKeptAbove", tickLimit = ABOVE_FOR + 600)
    public void fromAboveItComesBackOrLetsItGoAndNeverPoursFromThere(TestContext context) { staged(context, "FrameAbove", Case.ABOVE, ABOVE_FOR); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "frameKeptNone", tickLimit = WATCHED + 600)
    public void withNothingCastItIsGivenUpAsBefore(TestContext context) { staged(context, "FrameEmpty", Case.NONE, WATCHED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "frameKeptOverhead", tickLimit = WATCHED + 600)
    public void aBlockWithinItsArmsReachIsClearedAndTheTenthCast(TestContext context) { staged(context, "FrameOverhead", Case.OVERHEAD, WATCHED); }

    @GameTest(templateName = "kindred_gametest:f25c4hk/kindred-77460", skyAccess = true, batchId = "frameKeptWet", tickLimit = WET_FOR + 1000)
    public void withNothingCastASiteUnderWaterIsLeftAsBefore(TestContext context) {
        JsonObject replay = moment("kindred-77460");
        String name = ReplayGameTests.replayName("f25c4hk-wet", replay.get("player").getAsString(), replay.get("tick").getAsLong(), 1);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c4hk reach", " gives up the frame site");
        int[] ticks = {0};
        String[] verdict = {null};
        ReplayGameTests.play(context, replay, "f25c4hk-wet", 1, WET_FOR, body -> { }, body -> {
            if (verdict[0] != null) return verdict[0];
            ticks[0]++;
            if (body.isDead() || body.getHealth() <= 0) verdict[0] = "died after " + ticks[0] + " ticks";
            else if (lines.stream().anyMatch(l -> l.startsWith(name + " goal at ") && l.contains("Cast obsidian at"))) verdict[0] = "";
            if (verdict[0] != null || ticks[0] == WET_FOR - 5) KindredMod.LOGGER.info("FRAMEKEPT wet: {} at {}, {} cells by the longer reach; {}", verdict[0] == null ? "undecided" : verdict[0].isEmpty() ? "AS MEANT" : verdict[0],
                    ticks[0], lines.stream().filter(l -> l.startsWith("F-25c4hk reach")).count(), said(lines));
            return verdict[0];
        });
    }

    private static JsonObject moment(String kept) {
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c4hk/" + kept + ".json")).orElseThrow();
            return com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The kept moment could not be read", unreadable);
        }
    }

    private static void kept(TestContext context, boolean givenBack) {
        JsonObject replay = moment("sol-80600");
        // Recorded with its corner at -41, -62, 49; the frame at -17, -51, 50.
        BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN.up()).add(24, 11, 1);
        var site = new PortalRunCampaign.PortalSite(origin, Direction.EAST, Direction.NORTH, origin.add(1, 0, 2));
        String who = replay.get("player").getAsString(), id = givenBack ? "below" : "far";
        if (givenBack) ReplayGameTests.ON_RESTORE.put(who, (campaign, dropped) -> {
            ReplayGameTests.ON_RESTORE.remove(who);
            campaign.portalSiteForTest(site);
        });
        List<String> lines = NativeBlazeHurtGameTests.watch(context, ReplayGameTests.replayName("f25c4hk-" + id, who, replay.get("tick").getAsLong(), 1), "F-25c4hk back", "F-25c4hk lets go", " gives up the frame site");
        int[] ticks = {0};
        String[] verdict = {null};
        ReplayGameTests.play(context, replay, "f25c4hk-" + id, 1, KEPT, body -> { }, body -> {
            if (verdict[0] != null) return verdict[0];
            ticks[0]++;
            int cast = cast(context, site);
            if (body.isDead() || body.getHealth() <= 0) verdict[0] = "died after " + ticks[0] + " ticks";
            else if (givenBack && cast >= 9) verdict[0] = "";
            else if (!givenBack && lines.stream().anyMatch(l -> l.startsWith("F-25c4hk back") && l.contains("frame at " + origin.toShortString()))) verdict[0] = "went back to it";
            else if (!givenBack && ticks[0] >= WATCHED) verdict[0] = "";
            if (verdict[0] != null || ticks[0] == KEPT - 5) KindredMod.LOGGER.info("FRAMEKEPT {}: {} at {}, {} cast; {}", id, verdict[0] == null ? "undecided" : verdict[0].isEmpty() ? "AS MEANT" : verdict[0],
                    ticks[0], cast, said(lines));
            return verdict[0];
        });
    }

    private static String said(List<String> lines) { return String.join("; ", lines.stream().filter(l -> l.startsWith("F-25c4hk") || l.contains("gives up the frame")).toList()); }

    private static int cast(TestContext context, PortalRunCampaign.PortalSite site) {
        int n = 0;
        for (int across = 0; across <= 3; across++) for (int up = 0; up <= 4; up++) if (context.getWorld().getBlockState(site.at(across, up)).isOf(Blocks.OBSIDIAN)) n++;
        return n;
    }

    private static void staged(TestContext context, String name, Case kind, int budget) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, budget + 500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c4hk back", "F-25c4hk lets go", "F-25c4hk reach", " gives up the frame site", " native_cast");
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 8, 40));
        var site = new PortalRunCampaign.PortalSite(o.add(-1, 0, 0), Direction.EAST, Direction.NORTH, o.add(0, 0, 2));
        BlockPos start = switch (kind) {
            case ABOVE -> o.add(5, 6, 5);
            case NONE -> o.add(5, -3, 7);
            case OVERHEAD -> site.stand();
        };
        int before = kind == Case.NONE ? 0 : kind == Case.ABOVE ? 8 : 9;
        int[] ticks = {0}, still = {0};
        BlockPos[] at = {null};
        String[] verdict = {null};
        boolean[] laid = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    if (laid[0]) return; // A step is asked again until it passes: the rock is laid once.
                    laid[0] = true;
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos min = o.add(-12, -6, -12), max = o.add(12, 12, 12);
                    FixtureGround.keep(context, min, max);
                    FixtureGround.simulated(context, min, max);
                    for (BlockPos p : BlockPos.iterate(min, max)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    for (int across = 0; across <= 3; across++) for (int up = 0; up <= 5; up++) world.setBlockState(site.front(across, up), Blocks.AIR.getDefaultState());
                    for (int across = 0; across <= 3; across++) for (int up = 0; up <= (kind == Case.OVERHEAD ? 4 : 1); up++) world.setBlockState(site.front(across, up).offset(Direction.SOUTH), Blocks.AIR.getDefaultState());
                    for (int across = 1; across <= 2; across++) for (int up = 1; up <= 4; up++) world.setBlockState(site.at(across, up), Blocks.AIR.getDefaultState());
                    for (int[] corner : new int[][]{{0, 0}, {3, 0}, {0, 4}, {3, 4}}) world.setBlockState(site.at(corner[0], corner[1]), Blocks.COBBLESTONE.getDefaultState());
                    int[][] order = {{1, 0}, {2, 0}, {0, 1}, {3, 1}, {0, 2}, {3, 2}, {0, 3}, {3, 3}, {2, 4}};
                    for (int i = 0; i < order.length; i++) world.setBlockState(site.at(order[i][0], order[i][1]), (i < before ? Blocks.OBSIDIAN : i == 8 ? Blocks.AIR : Blocks.STONE).getDefaultState());
                    world.setBlockState(site.at(1, 5), (kind == Case.OVERHEAD ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    world.setBlockState(site.at(2, 5), Blocks.AIR.getDefaultState());
                    if (kind == Case.OVERHEAD) for (int across = 0; across <= 3; across++) for (int down = 1; down <= 3; down++) world.setBlockState(site.front(across, -down), Blocks.AIR.getDefaultState());
                    else world.setBlockState(site.front(2, 0), Blocks.COBBLESTONE.getDefaultState());
                    world.setBlockState(site.front(0, 5), Blocks.GLOWSTONE.getDefaultState());
                    world.setBlockState(site.front(3, 5), Blocks.GLOWSTONE.getDefaultState());
                    if (kind != Case.OVERHEAD) for (int x = 0; x <= 1; x++) for (int up = 0; up <= 1; up++) world.setBlockState(start.add(x, up, 0), Blocks.AIR.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    ItemStack[] kit = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.BREAD, 8), new ItemStack(Items.COBBLESTONE, 48),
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
                        verdict[0] = judge(context, f, kind, site, before, budget, lines, ticks, still, at);
                        if (verdict[0] != null) KindredMod.LOGGER.info("FRAMEKEPT {}: {} at {}, {} cast, at {}; {}", name, verdict[0].isEmpty() ? "AS MEANT" : verdict[0], ticks[0], cast(context, site),
                                f.player() == null ? "-" : f.player().getBlockPos().subtract(site.origin()).toShortString(), said(lines));
                    }
                    if (verdict[0] == null) throw new GameTestException("Watching: " + ticks[0]);
                    context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(verdict[0] + " at " + ticks[0] + "; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; " + said(lines)));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Null while it is watched, empty when it did as meant, else what went wrong. */
    private static String judge(TestContext context, NativePaidSkillsGameTests.Fixture f, Case kind, PortalRunCampaign.PortalSite site, int before, int budget, List<String> lines,
                                int[] ticks, int[] still, BlockPos[] at) {
        var player = f.player();
        if (player == null || player.isDead()) return "Died";
        still[0] = player.getBlockPos().equals(at[0]) ? still[0] + 1 : 0;
        at[0] = player.getBlockPos().toImmutable();
        boolean givenUp = lines.stream().anyMatch(l -> l.contains(" gives up the frame site at " + site.origin().toShortString()));
        boolean back = lines.stream().anyMatch(l -> l.startsWith("F-25c4hk back"));
        boolean more = cast(context, site) > before;
        if (kind == Case.NONE) return back ? "Went back for a frame with nothing in it" : givenUp || !site.equals(f.runtime.campaignForTest(f.id).portalSiteForTest()) ? "" : ticks[0] >= budget ? "Not given up" : null;
        if (kind == Case.OVERHEAD) return more ? "" : givenUp ? "Given up" : ticks[0] >= budget ? "The tenth not cast" : null;
        if (more || givenUp) return "";
        if (still[0] > STILL) return "Stood still";
        // Off its stands: over the floor or away from the two rows in front.
        BlockPos off = player.getBlockPos().subtract(site.stand());
        if ((off.getY() != 0 || Math.abs(off.getX()) > 2 || Math.abs(off.getZ()) > 1) && lines.stream().anyMatch(l -> l.contains(" native_cast"))) return "Poured off its stands";
        return ticks[0] >= budget ? "Neither back nor let go" : null;
    }
}
