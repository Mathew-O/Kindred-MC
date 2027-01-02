package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.BatEntity;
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
 * In plain terms: a player that can't set a block of its portal frame because it stands in the place itself, or a bat hangs there, steps off or waits a moment and
 * sets it, and finishes the frame.
 *
 * Technical: F-25c4hq. STAGED in an open hall of stone: a frame with nine of its ten cast and its moulds behind it, its first bottom corner wanting, lava for the
 * tenth in hand. STANDING: the player in that corner's place, as in F-25c4hp's count. BAT: a bat without will in it, gone {@value #GONE_AFTER} ticks after the first refusal, as
 * 202 Sol met one in e40c17 at tick 96,140. Both pass as the tenth stands in that frame within {@value #SOON} ticks. FOR_GOOD, a guard: the bat stays; the corner is
 * tried ten times at most and then let be, to {@value #WATCHED} ticks.
 * REFUSED (F-25c4is): the corner set; the player is held against the frame in the row in front of it until three pours have been refused. The tenth within the same ticks.
 */
public final class NativeFramePlaceTakenGameTests implements FabricGameTest {
    static final int SOON = 600, WATCHED = 1000, GONE_AFTER = 60;

    private enum Case { STANDING, BAT, FOR_GOOD, REFUSED }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "framePlaceStanding", tickLimit = SOON + 600)
    public void standingInItsCornersPlaceItStepsOffAndSetsIt(TestContext context) { staged(context, "PlaceStanding", Case.STANDING, SOON); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "framePlaceBat", tickLimit = SOON + 600)
    public void aBatInItsCornersPlaceIsWaitedFor(TestContext context) { staged(context, "PlaceBat", Case.BAT, SOON); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "framePlaceForGood", tickLimit = WATCHED + 600)
    public void aPlaceTakenForGoodIsLetBeAfterTenTries(TestContext context) { staged(context, "PlaceForGood", Case.FOR_GOOD, WATCHED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "framePlaceRefused", tickLimit = SOON + 600)
    public void refusedFromThreeStandsItPoursFromTheNext(TestContext context) { staged(context, "PlaceRefused", Case.REFUSED, SOON); }

    private static final int[][] CORNERS = {{0, 0}, {3, 0}, {0, 4}, {3, 4}}, RING = {{1, 0}, {2, 0}, {0, 1}, {3, 1}, {0, 2}, {3, 2}, {0, 3}, {3, 3}, {2, 4}, {1, 4}};

    private static int cast(TestContext context, PortalRunCampaign.PortalSite site) {
        int n = 0;
        for (int[] c : RING) if (context.getWorld().getBlockState(site.at(c[0], c[1])).isOf(Blocks.OBSIDIAN)) n++;
        return n;
    }

    private static void staged(TestContext context, String name, Case kind, int budget) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, budget + 500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_place BLOCKED", " native_cast ", "F-25c4hq", " gives up the frame site");
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 8, 40));
        var site = new PortalRunCampaign.PortalSite(o.add(-1, 0, 0), Direction.EAST, Direction.NORTH, o.add(0, 0, 2));
        BlockPos corner = site.at(0, 0), start = kind == Case.STANDING ? corner : kind == Case.REFUSED ? site.front(1, 0) : site.stand();
        int[] ticks = {0}, first = {-1};
        boolean[] laid = {false};
        BatEntity[] bat = {null};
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
                    for (BlockPos p : BlockPos.iterate(min, max)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    for (BlockPos p : BlockPos.iterate(o.add(-12, 0, -12), o.add(12, 11, 12))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    for (int[] c : CORNERS) if (c[0] + c[1] > 0) world.setBlockState(site.at(c[0], c[1]), Blocks.COBBLESTONE.getDefaultState());
                    for (int[] c : RING) if (c[0] != 1 || c[1] != 4) world.setBlockState(site.at(c[0], c[1]), Blocks.OBSIDIAN.getDefaultState());
                    for (int across = 0; across <= 3; across++) for (int up = 0; up <= 5; up++) world.setBlockState(site.at(across, up).offset(site.toward()), Blocks.COBBLESTONE.getDefaultState());
                    for (int x : new int[]{-11, 11}) for (int z : new int[]{-11, 11}) world.setBlockState(o.add(x, 0, z), Blocks.GLOWSTONE.getDefaultState());
                    if (kind == Case.REFUSED) world.setBlockState(corner, Blocks.COBBLESTONE.getDefaultState());
                    if (kind == Case.BAT || kind == Case.FOR_GOOD) {
                        bat[0] = EntityType.BAT.create(world);
                        bat[0].setAiDisabled(true);
                        bat[0].setNoGravity(true);
                        bat[0].setPersistent();
                        bat[0].setInvulnerable(true);
                        bat[0].refreshPositionAndAngles(corner.getX() + 0.5, corner.getY() + 0.05, corner.getZ() + 0.5, 0, 0);
                        world.spawnEntity(bat[0]);
                        FixtureGround.whenDone(context, () -> bat[0].discard());
                    }
                    var player = f.player();
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    ItemStack[] kit = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.BREAD, 8), new ItemStack(Items.COBBLESTONE, 64),
                            new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.TORCH, 8), new ItemStack(Items.IRON_CHESTPLATE),
                            new ItemStack(Items.IRON_INGOT, 3), new ItemStack(Items.FLINT), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STICK, 16),
                            new ItemStack(Items.OAK_LOG, 16), new ItemStack(Items.CRAFTING_TABLE), new ItemStack(Items.LAVA_BUCKET)};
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
                    int tries = (int) lines.stream().filter(l -> l.contains(" native_place BLOCKED") && l.contains("corner at " + corner.toShortString())).count();
                    if (tries > 0 && first[0] < 0) first[0] = ticks[0];
                    // STAGED: held against the frame in the row in front of it, from where the water over the top can't be taken back, until three pours have been refused.
                    if (kind == Case.REFUSED && refusals(lines) < 3 && f.player() != null && f.player().getBlockZ() == site.front(0, 0).getZ())
                        f.player().setPosition(f.player().getX(), f.player().getY(), site.front(0, 0).getZ() + 0.3);
                    if (kind == Case.BAT && first[0] >= 0 && ticks[0] - first[0] == GONE_AFTER) bat[0].discard();
                    if (verdict[0] == null) {
                        verdict[0] = judge(context, f, kind, site, budget, tries, refusals(lines), ticks[0]);
                        if (verdict[0] != null) KindredMod.LOGGER.info("PLACETAKEN {}: {} at {}, {} cast, {} tries, first at {}, corner {}; {}", name, verdict[0].isEmpty() ? "AS MEANT" : verdict[0], ticks[0],
                                cast(context, site), tries, first[0], context.getWorld().getBlockState(corner).isAir() ? "open" : "set", said(lines));
                    }
                    if (verdict[0] == null) throw new GameTestException("Watching: " + ticks[0]);
                    context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(verdict[0] + " at " + ticks[0] + "; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; " + said(lines)));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static long refusals(List<String> lines) { return lines.stream().filter(l -> l.contains(" native_cast refused") || l.contains(" native_cast BLOCKED")).count(); }

    private static String said(List<String> lines) { return String.join("; ", lines.stream().filter(l -> l.startsWith("F-25c4hq") || l.contains(" native_cast ") || l.contains("gives up the frame")).toList()); }

    /** Null while it is watched, empty when it did as meant, else what went wrong. */
    private static String judge(TestContext context, NativePaidSkillsGameTests.Fixture f, Case kind, PortalRunCampaign.PortalSite site, int budget, int tries, long refused, int at) {
        var player = f.player();
        if (player == null || player.isDead()) return "Died";
        if (kind == Case.FOR_GOOD) return tries > FramePlaceTaken.TRIES ? "Tried " + tries + " times" : at < budget ? null : tries == 0 ? "Never tried" : "";
        if (kind == Case.REFUSED && cast(context, site) == 10 && refused < 3) return "STAGING: poured after " + refused + " refusals";
        return cast(context, site) == 10 ? "" : at < budget ? null : "The tenth not cast";
    }
}
