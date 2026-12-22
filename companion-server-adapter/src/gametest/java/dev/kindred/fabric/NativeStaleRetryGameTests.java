package dev.kindred.fabric;

import dev.kindred.core.ActionAdmission;
import dev.kindred.core.ActionRecord;
import dev.kindred.core.Actor;
import dev.kindred.core.construction.BlockSpec;
import dev.kindred.core.construction.Blueprint;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * In plain terms: an AI player whose block or bed is refused only because it picked something up just as it went to set
 * it down, with nothing placed, sets it down again straight away: it does not pass the spot over, wall itself in short, sit
 * the night out without its bed, or stand waiting at a build it can no longer reach. And a spot refused so every time is
 * not tried without end.
 *
 * Technical: F-25c4eg. A placement's whole-inventory snapshot no longer matching when its admission came back ready is
 * refused before anything is taken or placed (`NativePlaceAction`: "Placement preconditions, claim, or policy no longer
 * valid; no block placed"; `NativeBedAction`: "Owned inventory changed before the bed was set down; nothing placed"). On
 * main, `PortalRunCampaign.taskFinished`'s general failure rule sets the refused cell aside, its bed chore counts the
 * bed's refusal and waits {@value PortalRunCampaign#BED_DOWN_BACKOFF} ticks, and `BuildRunner.finished` shuns the
 * stance the place was issued from: #745's job 157360495402 (Mason, its pasture's first block, refused as it picked up
 * dirt, then 982 waits "No way to reach … (standing at …)" over 5 m 19 s with no other stance).
 *
 * STAGED, each case: the pickup is staged: as the player's first placement (or bed) after staging takes its inventory
 * snapshot (told by the placement's test-only {@code PlaceSnapshotHook}, which only times this), one flint is put in its
 * inventory, as a drop picked up then would be. ENDLESS puts one in at every snapshot.
 *
 * <ul>
 *   <li>SEAL: {@code NativePortalCampaignGameTests}' creeper dead end (its tunnel's end, one cell of passage, a dark cave
 *   with a creeper; stone tools, cobblestone, bread; the portal's goal). Fails on a STAGING ERROR when its first refused
 *   placement is not a "Hole up: seal" within {@value #WATCH} ticks, or when the passage's two cells are not both walled
 *   within {@value #SEAL_BY} ticks of the refusal.</li>
 *   <li>BED: {@code NativeBedRetryGameTests}' sealed pocket (stone round it, its bed's room open north, the kit as made
 *   by the iron stage with its bed, night held, the portal's goal), as the six earned cases of the e40c10 and p11 census
 *   were under a goal: one stale refusal, then "its shelter sealed for the night - Wait for daylight", the bed down 2 to 12
 *   minutes on or not that night. Fails on a STAGING ERROR when its first bed is not refused so within {@value #BED_WATCH}
 *   ticks, or when its bed is not set down within {@value #BED_BY} ticks of the refusal.</li>
 *   <li>BUILD: a one-block build whose only stance is the shaft it stands in (stone all round, one cell open beside its
 *   feet for the block). Fails on a STAGING ERROR when its place is not refused so, or when the block does not stand
 *   within {@value #BUILD_BY} ticks of the refusal.</li>
 *   <li>ENDLESS: {@code NativeBlazeHurtGameTests}' NO FOOD scene, every placement refused so. Fails on a STAGING ERROR
 *   with fewer than {@value #ENDLESS_LEAST} placements refused in {@value #WATCH} ticks, or when any one cell's placement
 *   starts more than {@value #ENDLESS_MOST} times within {@value #ENDLESS_WINDOW} ticks.</li>
 * </ul>
 * Bar: main fails SEAL, BED and BUILD at least 7 of 10 each; the branch passes each at least 19 of 20, and ENDLESS 20 of 20.
 */
public final class NativeStaleRetryGameTests implements FabricGameTest {
    static final int WATCH = 600, SEAL_BY = 60, BED_BY = 600, BED_WATCH = 2400, BED_FIELD = 20, BUILD_BY = 200;
    static final int ENDLESS_LEAST = 3, ENDLESS_MOST = 3, ENDLESS_WINDOW = 200;
    static final String PLACE_STALE = "native_place BLOCKED: Placement preconditions, claim, or policy no longer valid";
    static final String BED_STALE = "native_bed BLOCKED: Owned inventory changed before the bed was set down";
    private static final Pattern POS = Pattern.compile("pos=(-?\\d+), (-?\\d+), (-?\\d+)");

    /** SEAL (above). */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "staleSeal", tickLimit = 1400)
    public void aSealRefusedForAPickupIsPutUpAgain(TestContext context) {
        String name = "Stalesealer";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = watch(context, name);
        BlockPos[] way = new BlockPos[2];
        var creeper = new net.minecraft.entity.mob.CreeperEntity[1];
        int[] settle = {0};
        long[] set = {-1}, refusedAt = {-1}, walledAt = {-1};
        String[] refusedWhat = {null}, verdict = {null};
        FixtureGround.whenDone(context, () -> NativePlaceAction.snapshotTakenForTest = null);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos p = f.player().getBlockPos().toImmutable();
                    FixtureGround.keep(context, p.add(-4, -2, -3), p.add(4, 5, 6));
                    for (int x = -3; x <= 3; x++) for (int z = -2; z <= 5; z++) for (int y = -1; y <= 3; y++) {
                        boolean air = (x == 0 && (z == 0 || z == 1) && (y == 0 || y == 1))
                                || (Math.abs(x) <= 2 && z >= 2 && z <= 4 && y >= 0 && y <= 2);
                        world.setBlockState(p.add(x, y, z), air ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                    }
                    way[0] = p.add(0, 0, 1);
                    way[1] = p.add(0, 1, 1);
                    var player = f.player();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    player.getInventory().setStack(1, new ItemStack(Items.STONE_SWORD));
                    player.getInventory().setStack(2, new ItemStack(Items.COBBLESTONE, 16));
                    player.getInventory().setStack(3, new ItemStack(Items.BREAD, 5));
                })
                // Sky light reaches the new stone a tick or two late; until then the player would not count as underground.
                .createAndAdd(() -> context.assertTrue(++settle[0] >= 20, "Light settles"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var player = f.player();
                    BlockPos p = way[0].north();
                    creeper[0] = EntityType.CREEPER.create(world);
                    creeper[0].refreshPositionAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 4.5, 180, 0);
                    creeper[0].setPersistent();
                    world.spawnEntity(creeper[0]);
                    creeper[0].setTarget(player);
                    NativePlaceAction.snapshotTakenForTest = once(name);
                    lines.clear();
                    set[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    long t = context.getTick() - set[0];
                    if (refusedAt[0] < 0) {
                        for (String l : lines) if (l.startsWith(name + " " + PLACE_STALE)) { refusedAt[0] = t; refusedWhat[0] = l; break; }
                    }
                    if (refusedAt[0] >= 0 && walledAt[0] < 0 && !world.getBlockState(way[0]).isAir() && !world.getBlockState(way[1]).isAir()) walledAt[0] = t;
                    boolean decided = t >= WATCH || refusedAt[0] >= 0 && (walledAt[0] >= 0 || t - refusedAt[0] > SEAL_BY);
                    if (!decided) throw new GameTestException("Watching: " + t);
                    if (verdict[0] == null) {
                        String counts = name + ", " + t + " ticks in: refused at " + refusedAt[0] + " (" + refusedWhat[0] + "); walled at " + walledAt[0]
                                + "; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        KindredMod.LOGGER.info("Stale-retry fixture SEAL: {}", counts);
                        String failure = refusedAt[0] < 0 ? "STAGING ERROR: no placement refused so"
                                : !refusedWhat[0].contains("[Hole up: seal") ? "STAGING ERROR: the refused placement was no seal"
                                : walledAt[0] < 0 ? "The passage not walled within " + SEAL_BY + " ticks of the refusal" : "";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (creeper[0].isAlive()) creeper[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** BED (above). */
    @GameTest(templateName = FixtureGround.WIDE, batchId = "staleBed", tickLimit = BED_WATCH + 1600)
    public void aBedRefusedForAPickupIsSetDownAgain(TestContext context) {
        String name = "Stalebedder";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, BED_WATCH + 1500);
        List<String> lines = watch(context, name);
        BlockPos o = context.getAbsolutePos(new BlockPos(60, 8, 60));
        long[] set = {-1}, refusedAt = {-1}, downAt = {-1};
        String[] verdict = {null};
        FixtureGround.whenDone(context, () -> NativeBedAction.snapshotTakenForTest = null);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, o.add(-BED_FIELD, -2, -BED_FIELD), o.add(BED_FIELD, 6, BED_FIELD));
                    for (BlockPos cell : BlockPos.iterate(o.add(-BED_FIELD, -2, -BED_FIELD), o.add(BED_FIELD, 6, BED_FIELD))) {
                        world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    }
                    for (BlockPos cell : BlockPos.iterate(o.add(0, 0, -2), o.add(0, 1, 0))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 16));
                    inventory.setStack(3, new ItemStack(Items.TORCH, 32));
                    inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(5, new ItemStack(Items.CRAFTING_TABLE));
                    inventory.setStack(6, new ItemStack(Items.FURNACE));
                    inventory.setStack(7, new ItemStack(Items.COAL, 8));
                    inventory.setStack(8, new ItemStack(Items.WHITE_BED));
                    inventory.setStack(9, new ItemStack(Items.STICK, 8));
                    inventory.setStack(10, new ItemStack(Items.STONE_PICKAXE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    world.setWeather(12_000, 0, false, false);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 180, 10);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    world.setTimeOfDay(14_000);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "In its pocket"))
                .createAndAdd(() -> {
                    NativeBedAction.snapshotTakenForTest = once(name);
                    lines.clear();
                    set[0] = context.getTick();
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    if (verdict[0] != null) {
                        context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                        return;
                    }
                    var world = context.getWorld();
                    world.setTimeOfDay(14_000);
                    long t = context.getTick() - set[0];
                    if (refusedAt[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " " + BED_STALE))) refusedAt[0] = t;
                    if (refusedAt[0] >= 0 && downAt[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " native_bed COMPLETED"))) downAt[0] = t;
                    boolean decided = t >= BED_WATCH || f.player().isDead() || refusedAt[0] >= 0 && (downAt[0] >= 0 || t - refusedAt[0] > BED_BY);
                    if (!decided) throw new GameTestException("Watching: " + t);
                    String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                    String counts = name + ", " + t + " ticks in: refused at " + refusedAt[0] + "; its bed down at " + downAt[0] + "; "
                            + f.runtime.lifeNote(f.id) + "; its steps: " + steps;
                    KindredMod.LOGGER.info("Stale-retry fixture BED: {}", GameTestMessages.cap(counts));
                    String failure = refusedAt[0] < 0 ? "STAGING ERROR: no bed refused so"
                            : downAt[0] < 0 ? "Its bed not down within " + BED_BY + " ticks of the refusal" : "";
                    verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts);
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** BUILD (above). */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "staleBuild", tickLimit = 1600)
    public void aBuildsBlockRefusedForAPickupIsPlacedAgainFromItsOnlyStance(TestContext context) {
        String name = "Stalemason";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = watch(context, name);
        var pad = new Blueprint("stale pad", "F-25c4eg fixture", "Kindred", "CC0-1.0",
                List.of(new Blueprint.Block(new dev.kindred.core.construction.Pos(0, 0, 0), BlockSpec.of("minecraft:cobblestone"))));
        BlockPos[] cell = new BlockPos[1];
        long[] set = {-1}, refusedAt = {-1}, placedAt = {-1};
        String[] verdict = {null};
        FixtureGround.whenDone(context, () -> NativePlaceAction.snapshotTakenForTest = null);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos p = f.player().getBlockPos().toImmutable();
                    // Stone all round its shaft (its feet and head), with one cell open beside its feet: the block's.
                    FixtureGround.keep(context, p.add(-3, -2, -3), p.add(3, 4, 3));
                    for (BlockPos c : BlockPos.iterate(p.add(-2, -1, -2), p.add(2, 3, 2))) {
                        boolean air = c.getX() == p.getX() && c.getZ() == p.getZ() && (c.getY() == p.getY() || c.getY() == p.getY() + 1)
                                || c.equals(p.east());
                        world.setBlockState(c, air ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                    }
                    cell[0] = p.east().toImmutable();
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.COBBLESTONE, 4));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 4));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, -90, 0);
                    NativePlaceAction.snapshotTakenForTest = once(name);
                    lines.clear();
                    set[0] = context.getTick();
                    context.assertTrue(f.runtime.startBuild(f.source, f.id, pad, cell[0], 0) == 1, "Build started");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    long t = context.getTick() - set[0];
                    if (refusedAt[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " " + PLACE_STALE))) refusedAt[0] = t;
                    if (placedAt[0] < 0 && world.getBlockState(cell[0]).isOf(Blocks.COBBLESTONE)) placedAt[0] = t;
                    boolean decided = t >= WATCH || placedAt[0] >= 0 || refusedAt[0] >= 0 && t - refusedAt[0] > BUILD_BY;
                    if (!decided) throw new GameTestException("Watching: " + t);
                    if (verdict[0] == null) {
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " build: ")).map(l -> l.substring(name.length() + 1)).distinct().toList());
                        String counts = name + ", " + t + " ticks in: refused at " + refusedAt[0] + "; placed at " + placedAt[0] + "; "
                                + f.runtime.buildStatus(f.id).orElse("no build") + "; its steps: " + steps;
                        KindredMod.LOGGER.info("Stale-retry fixture BUILD: {}", GameTestMessages.cap(counts));
                        String failure = refusedAt[0] < 0 ? "STAGING ERROR: " + (placedAt[0] >= 0 ? "placed with no refusal" : "no placement refused so")
                                : placedAt[0] < 0 ? "The block not placed within " + BUILD_BY + " ticks of the refusal"
                                : placedAt[0] - refusedAt[0] > BUILD_BY ? "The block placed only " + (placedAt[0] - refusedAt[0]) + " ticks after the refusal" : "";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** ENDLESS (above). */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "staleEndless", tickLimit = 3400)
    public void aCellRefusedSoEveryTimeIsNotTriedWithoutEnd(TestContext context) {
        String name = "Staleblaze";
        Map<String, List<Long>> starts = new HashMap<>();
        long[] now = {0};
        java.util.function.UnaryOperator<ActionAdmission.Writer> count = writer -> new ActionAdmission.Writer() {
            @Override
            public CompletableFuture<ActionRecord> prepare(ActionRecord intent) {
                if ("native_place".equals(intent.kind()) && intent.preconditions() != null) {
                    var m = POS.matcher(intent.preconditions());
                    if (m.find()) synchronized (starts) { starts.computeIfAbsent(m.group(1) + ", " + m.group(2) + ", " + m.group(3), k -> new ArrayList<>()).add(now[0]); }
                }
                return writer.prepare(intent);
            }

            @Override
            public CompletableFuture<ActionRecord> transition(ActionRecord next, long expectedRevision) {
                return writer.transition(next, expectedRevision);
            }
        };
        var f = new NativePaidSkillsGameTests.Fixture(context, count, true);
        List<String> lines = watch(context, name);
        BlockPos[] p = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1};
        boolean[] armed = {false};
        String[] verdict = {null};
        FixtureGround.whenDone(context, () -> NativePlaceAction.snapshotTakenForTest = null);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    FixtureGround.keep(context, nether, p[0].add(-NativeBlazeHurtGameTests.WEST - 1, -4, -NativeBlazeHurtGameTests.SIDE - 1),
                            p[0].add(NativeBlazeHurtGameTests.EAST + 1, NativeBlazeHurtGameTests.ROOF + 1, NativeBlazeHurtGameTests.SIDE + 1));
                    NativeBlazeHurtGameTests.hall(nether, p[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = p[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeHurtGameTests.hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + p[0]);
                    NativeBlazeHurtGameTests.hall(nether, p[0], true);
                    NativeBlazeHurtGameTests.clearDrops(nether, p[0]);
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(NativeCoverStaleGameTests.HURT);
                    player.getHungerManager().setFoodLevel(NativeCoverStaleGameTests.FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(p[0].getX() + 0.5 + NativeCoverStaleGameTests.OFF, p[0].getY() + 3, p[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player);
                    blaze[0] = mob;
                    // STAGED: every placement's snapshot stale from here on.
                    NativePlaceAction.snapshotTakenForTest = who -> {
                        if (who.getName().getString().equals(name)) who.getInventory().insertStack(new ItemStack(Items.FLINT));
                    };
                    synchronized (starts) { starts.clear(); }
                    armed[0] = true;
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] != null) {
                        context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                        return;
                    }
                    var player = f.player();
                    now[0] = context.getTick();
                    long t = now[0] - set[0];
                    boolean died = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                    long refused = lines.stream().filter(l -> l.startsWith(name + " " + PLACE_STALE)).count();
                    String worst = null;
                    int most = 0;
                    synchronized (starts) {
                        for (var e : starts.entrySet()) {
                            var at = e.getValue();
                            for (int i = 0; i < at.size(); i++) {
                                int j = i;
                                while (j + 1 < at.size() && at.get(j + 1) - at.get(i) < ENDLESS_WINDOW) j++;
                                if (j - i + 1 > most) { most = j - i + 1; worst = e.getKey() + " " + at.subList(i, j + 1); }
                            }
                        }
                    }
                    String counts = name + ", " + t + " ticks in: died " + died + "; " + refused + " placements refused; the most starts at one cell within "
                            + ENDLESS_WINDOW + " ticks " + most + " (" + worst + "); cells " + starts.size();
                    if (most <= ENDLESS_MOST && !died && t < WATCH) throw new GameTestException("Watching: " + t);
                    KindredMod.LOGGER.info("Stale-retry fixture ENDLESS: {}", counts);
                    verdict[0] = most > ENDLESS_MOST ? GameTestMessages.cap("One cell tried " + most + " times within " + ENDLESS_WINDOW + " ticks: " + counts)
                            : refused < ENDLESS_LEAST ? GameTestMessages.cap("STAGING ERROR: only " + refused + " placements refused: " + counts) : "";
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    NativePlaceAction.snapshotTakenForTest = null;
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** One flint into {@code name}'s inventory at its next snapshot, and no more. */
    private static java.util.function.Consumer<net.minecraft.server.network.ServerPlayerEntity> once(String name) {
        boolean[] done = {false};
        return who -> {
            if (done[0] || !who.getName().getString().equals(name)) return;
            done[0] = true;
            who.getInventory().insertStack(new ItemStack(Items.FLINT));
        };
    }

    /** Its action, build, goal and death lines, as logged under its name. */
    private static List<String> watch(TestContext context, String name) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("staleRetry-" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_") || line.startsWith(name + " build: ") || line.startsWith(name + " died at ")
                        || line.startsWith(name + " goal at ")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }
}
