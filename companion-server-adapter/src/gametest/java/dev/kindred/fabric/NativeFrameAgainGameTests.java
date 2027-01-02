package dev.kindred.fabric;

import com.google.gson.JsonObject;
import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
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
 * In plain terms: a player that let a portal frame go with most of it cast takes it up again when it stands near it from another place, once, and builds no new frame
 * across it meanwhile.
 *
 * Technical: F-25c4hp. BESIDE is 404 Echo's kept moment in e40c16's arm B (run 52070287297, tick 53,360), a block from the stand of the frame it had let go at 46,245
 * with nine of ten cast, played by {@link ReplayGameTests#play}. A kept moment of that day holds no frame let go: the test puts it in, as let go from where it was.
 * Passes once the tenth stands in it within {@value #SOON} ticks. The rest STAGED in an open hall of stone, a frame in its middle with its moulds behind it. OTHER_SIDE, a guard: eight cast, the
 * player three behind it, as 202 Sol gave its frame up in e40c17 at 97,549 and then took it from its other side; lava for sixteen casts in a corner: passes once ten stand
 * in one frame it has held, whichever, none of the eight lost, within {@value #WATCHED} ticks. ONCE: nine cast and no moulds, so that no stand can pour the tenth, put in as let go; taken up again once, let go for good, and not again to
 * {@value #LONG} ticks. FEWER: the frame let go has six, the one it works on beside it seven: passes as the eighth is cast in that. NO_ROOM: shut in bedrock behind the
 * frame, the only site the one across its moulds: they are given free and it holds a site within {@value #LONG}. FAR_ROUND: a bedrock wall between, the frame six off
 * and over thirty steps round, by a second wall across its end (F-22c280: with the one it was about 25, one over the limit, and a player a block nearer after picking up its table took it up): passes as it casts in a frame of its own, the old one not taken up.
 */
public final class NativeFrameAgainGameTests implements FabricGameTest {
    static final int SOON = 300, WATCHED = 1200, LONG = 2400;

    private enum Case { OTHER_SIDE, ONCE, FEWER, NO_ROOM, FAR_ROUND }

    @GameTest(templateName = "kindred_gametest:f25c4hp/echo-53360", batchId = "frameAgainBeside", tickLimit = SOON + 1000)
    public void besideTheFrameItLetGoItCastsTheTenth(TestContext context) {
        JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c4hp/echo-53360.json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The kept moment could not be read", unreadable);
        }
        // Recorded with its corner at 38, -59, -81; the frame at 55, -51, -62, let go from 58, -54, -64.
        BlockPos low = context.getAbsolutePos(BlockPos.ORIGIN.up()), origin = low.add(17, 8, 19), from = low.add(20, 5, 17);
        var site = new PortalRunCampaign.PortalSite(origin, Direction.WEST, Direction.SOUTH, origin.add(-1, 0, -2));
        String who = replay.get("player").getAsString();
        PortalRunCampaign[] goal = {null};
        ReplayGameTests.ON_RESTORE.put(who, (campaign, dropped) -> {
            ReplayGameTests.ON_RESTORE.remove(who);
            goal[0] = campaign;
        });
        int[] ticks = {0};
        String[] verdict = {null};
        ReplayGameTests.play(context, replay, "f25c4hp-beside", 1, SOON, body -> { }, body -> {
            if (verdict[0] != null) return verdict[0];
            if (ticks[0]++ == 0) goal[0].keptFrameForTest(body, site, from);
            int cast = cast(context, site);
            if (body.isDead() || body.getHealth() <= 0) verdict[0] = "died after " + ticks[0] + " ticks";
            else if (cast >= 10) verdict[0] = "";
            if (verdict[0] != null || ticks[0] == SOON - 5) KindredMod.LOGGER.info("FRAMEAGAIN beside: {} at {}, {} cast", verdict[0] == null ? "undecided" : verdict[0].isEmpty() ? "AS MEANT" : verdict[0], ticks[0], cast);
            return verdict[0];
        });
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "frameAgainOther", tickLimit = WATCHED + 600)
    public void fromBehindItFinishesAFrameAsSoonAsBefore(TestContext context) { staged(context, "FrameOther", Case.OTHER_SIDE, WATCHED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "frameAgainOnce", tickLimit = LONG + 600)
    public void letGoASecondTimeItIsLeftForGood(TestContext context) { staged(context, "FrameOnce", Case.ONCE, LONG); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "frameAgainFewer", tickLimit = WATCHED + 600)
    public void withMoreCastInTheOneItWorksOnItStaysWithIt(TestContext context) { staged(context, "FrameFewer", Case.FEWER, WATCHED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "frameAgainNoRoom", tickLimit = LONG + 600)
    public void withNoOtherRoomItsMouldsAreGivenFree(TestContext context) { staged(context, "FrameNoRoom", Case.NO_ROOM, LONG); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "frameAgainFarRound", tickLimit = LONG + 600)
    public void aFrameFarRoundIsNotGoneBackTo(TestContext context) { staged(context, "FrameFarRound", Case.FAR_ROUND, LONG); }

    private static final java.util.Map<java.util.UUID, java.util.LinkedHashMap<PortalRunCampaign.PortalSite, Integer>> HELD = new java.util.concurrent.ConcurrentHashMap<>();

    private static int cast(TestContext context, PortalRunCampaign.PortalSite site) {
        int n = 0;
        for (int across = 0; across <= 3; across++) for (int up = 0; up <= 4; up++) if (context.getWorld().getBlockState(site.at(across, up)).isOf(Blocks.OBSIDIAN)) n++;
        return n;
    }

    /** Whether two sites' frames share no cell: the same frame taken from its other side does. */
    private static boolean apart(PortalRunCampaign.PortalSite one, PortalRunCampaign.PortalSite other) {
        for (int a = 0; a <= 3; a++) for (int up = 0; up <= 4; up++) for (int b = 0; b <= 3; b++) if (one.at(a, up).equals(other.at(b, up))) return false;
        return true;
    }

    private static final int[][] ORDER = {{1, 0}, {2, 0}, {0, 1}, {3, 1}, {0, 2}, {3, 2}, {0, 3}, {3, 3}, {2, 4}}, CORNERS = {{0, 0}, {3, 0}, {0, 4}, {3, 4}};
    private static final int[][] MOULDS = {{0, 1}, {0, 2}, {0, 3}, {0, 4}, {3, 1}, {3, 2}, {3, 3}, {3, 4}, {1, 0}, {1, 1}, {2, 1}};

    private static void lay(TestContext context, PortalRunCampaign.PortalSite site, int cast, boolean moulds) {
        var world = context.getWorld();
        for (int[] c : CORNERS) world.setBlockState(site.at(c[0], c[1]), Blocks.COBBLESTONE.getDefaultState());
        for (int i = 0; i < cast; i++) world.setBlockState(site.at(ORDER[i][0], ORDER[i][1]), Blocks.OBSIDIAN.getDefaultState());
        if (moulds) for (int[] c : MOULDS) world.setBlockState(site.at(c[0], c[1]).offset(site.toward()), Blocks.COBBLESTONE.getDefaultState());
    }

    private static void staged(TestContext context, String name, Case kind, int budget) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, budget + 500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c4hp keeps", "F-25c4hp takes up again", "F-25c4hp forgets", "F-25c4hp gives the moulds free", " gives up the frame site");
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 8, 40));
        var site = new PortalRunCampaign.PortalSite(o.add(-1, 0, 0), Direction.EAST, Direction.NORTH, o.add(0, 0, 2));
        // FEWER: the one it works on, six east of the other.
        var other = new PortalRunCampaign.PortalSite(o.add(5, 0, 0), Direction.EAST, Direction.NORTH, o.add(6, 0, 2));
        BlockPos start = switch (kind) {
            case OTHER_SIDE -> o.add(0, 0, -3);
            case ONCE -> site.stand().add(0, 0, 4);
            case FEWER -> other.stand();
            case NO_ROOM -> o.add(0, 0, -3);
            case FAR_ROUND -> o.add(-3, 0, 8);
        };
        int before = switch (kind) { case OTHER_SIDE, NO_ROOM, FAR_ROUND -> 8; case ONCE -> 9; case FEWER -> 6; };
        int[] ticks = {0};
        boolean[] laid = {false}, another = {false};
        String[] verdict = {null};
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
                    BlockPos min = o.add(-13, -6, -13), max = o.add(13, 12, 13);
                    FixtureGround.keep(context, min, max);
                    FixtureGround.simulated(context, min, max);
                    Block rock = kind == Case.NO_ROOM ? Blocks.BEDROCK : Blocks.STONE;
                    for (BlockPos p : BlockPos.iterate(min, max)) world.setBlockState(p, rock.getDefaultState());
                    // NO_ROOM: a room behind the frame, as wide as it, and the frame's own; nothing else.
                    BlockPos low = kind == Case.NO_ROOM ? o.add(-1, 0, -3) : o.add(-12, 0, -12), high = kind == Case.NO_ROOM ? o.add(2, 6, 0) : o.add(12, 11, 12);
                    for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    // OTHER_SIDE: a pool of lava in a corner, sixteen, for as many casts as it takes.
                    if (kind == Case.OTHER_SIDE) for (BlockPos p : BlockPos.iterate(o.add(-11, -1, -11), o.add(-8, -1, -8))) world.setBlockState(p, Blocks.LAVA.getDefaultState());
                    lay(context, site, before, kind != Case.ONCE);
                    if (kind == Case.FEWER) lay(context, other, 7, true);
                    if (kind == Case.NO_ROOM) for (int across = 1; across <= 2; across++) for (int up = 1; up <= 3; up++) world.setBlockState(site.at(across, up), Blocks.BEDROCK.getDefaultState());
                    if (kind == Case.FAR_ROUND) for (int y = 0; y <= 11; y++) {
                        for (int x = -12; x <= 10; x++) world.setBlockState(o.add(x, y, 4), Blocks.BEDROCK.getDefaultState());
                        for (int z = -5; z <= 3; z++) world.setBlockState(o.add(10, y, z), Blocks.BEDROCK.getDefaultState());
                    }
                    if (kind != Case.NO_ROOM) for (int x : new int[]{-11, 11}) for (int z : new int[]{-11, 11}) world.setBlockState(o.add(x, 0, z), Blocks.GLOWSTONE.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, kind == Case.NO_ROOM ? 0 : 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    ItemStack[] kit = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.BREAD, 8), new ItemStack(Items.COBBLESTONE, 64),
                            new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.TORCH, 8), new ItemStack(Items.IRON_CHESTPLATE),
                            new ItemStack(Items.IRON_INGOT, 3), new ItemStack(Items.FLINT), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STICK, 16),
                            new ItemStack(Items.OAK_LOG, 16), new ItemStack(Items.CRAFTING_TABLE), new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.LAVA_BUCKET)};
                    for (int i = 0; i < kit.length; i++) inventory.setStack(i, kit[i]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start), "At its start"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.keptFrameForTest(f.player(), site, kind == Case.OTHER_SIDE ? start : null);
                    if (kind == Case.FEWER) campaign.portalSiteForTest(other);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    if (verdict[0] == null) {
                        var held = f.runtime.campaignForTest(f.id) == null ? null : f.runtime.campaignForTest(f.id).portalSiteForTest();
                        if (held != null && !held.equals(site)) another[0] = true;
                        verdict[0] = judge(context, f, kind, site, other, held, before, budget, lines, ticks[0], another[0]);
                        if (verdict[0] != null) KindredMod.LOGGER.info("FRAMEAGAIN {}: {} at {}, {} cast, its site {}; {}", name, verdict[0].isEmpty() ? "AS MEANT" : verdict[0], ticks[0], cast(context, site),
                                held == null ? "none" : held.origin().subtract(o).toShortString() + " facing " + held.toward(), said(lines));
                    }
                    if (verdict[0] == null) throw new GameTestException("Watching: " + ticks[0]);
                    context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(verdict[0] + " at " + ticks[0] + "; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; " + said(lines)));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static String said(List<String> lines) { return String.join("; ", lines.stream().filter(l -> l.startsWith("F-25c4hp") || l.contains("gives up the frame")).toList()); }

    /** Null while it is watched, empty when it did as meant, else what went wrong. */
    private static String judge(TestContext context, NativePaidSkillsGameTests.Fixture f, Case kind, PortalRunCampaign.PortalSite site, PortalRunCampaign.PortalSite other,
                                PortalRunCampaign.PortalSite held, int before, int budget, List<String> lines, int at, boolean another) {
        var player = f.player();
        if (player == null || player.isDead()) return "Died";
        long again = lines.stream().filter(l -> l.startsWith("F-25c4hp takes up again")).count();
        switch (kind) {
            case OTHER_SIDE -> {
                if (cast(context, site) < before) return "Its obsidian gone";
                if (held != null && HELD.computeIfAbsent(player.getUuid(), k -> new java.util.LinkedHashMap<>()).putIfAbsent(held, 0) == null)
                    KindredMod.LOGGER.info("FRAMEMOULDS {} tick {}: its site {} facing {}", player.getName().getString(), at, held.origin().subtract(site.origin()).toShortString(), held.toward());
                for (var one : HELD.getOrDefault(player.getUuid(), new java.util.LinkedHashMap<>()).entrySet()) {
                    int cast = cast(context, one.getKey());
                    if (cast != one.getValue()) {
                        KindredMod.LOGGER.info("FRAMEMOULDS {} tick {}: {} cast at {} facing {}", player.getName().getString(), at, cast, one.getKey().origin().subtract(site.origin()).toShortString(), one.getKey().toward());
                        one.setValue(cast);
                    }
                    if (cast >= 10) return "";
                }
                return at < budget ? null : "No frame with ten cast";
            }
            case ONCE -> {
                if (again > 1) return "Taken up twice";
                return at < budget ? null : again == 0 ? "Not taken up again" : lines.stream().anyMatch(l -> l.startsWith("F-25c4hp forgets")) ? "" : "Not let go again";
            }
            case FEWER -> {
                if (again > 0) return "Taken up again";
                return cast(context, other) >= 8 ? "" : at < budget ? null : "The eighth not cast";
            }
            case NO_ROOM -> {
                boolean free = lines.stream().anyMatch(l -> l.startsWith("F-25c4hp gives the moulds free"));
                if (another && !free) return "Another site, its moulds not given free";
                return free && another ? "" : at < budget ? null : free ? "No site after it" : "Not given free";
            }
            default -> {
                if (again > 0) return "Taken up again";
                if (held == null || held.equals(site)) return at < budget ? null : "No site of its own";
                return cast(context, held) > 0 ? "" : at < budget ? null : "None cast in its own";
            }
        }
    }
}
