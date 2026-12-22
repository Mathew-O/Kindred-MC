package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: in the Nether, an AI player that sees piglins and wears no gold does not press on toward the fortress:
 * it gets a piece of gold on first where it can, and where it cannot it keeps back; wearing gold it goes on as before.
 *
 * Technical: F-25c6p. e40c9 202 Sol found the fortress 37 s into the Nether, its gold step refused, and two piglins took it
 * from 20 to 3 health in 5 s; slain by a piglin with 0 rods. STAGED: a sealed netherrack hall in the Nether (x -20..20,
 * z -4..4); a patch of nether bricks in its west wall, the fortress it knows ahead (STAGED), so that pressing on
 * toward it is going toward the piglins; three piglins 14 blocks west of the
 * player, inside their follow range of 16, with their AI off (present and seen, never staged to attack); a seam of nether gold ore in the west wall beside them,
 * which no player may mine there ({@code clearOfPiglins}). The player in iron, its kit for the Nether, the stronghold goal,
 * put at the hall's middle. Cases: no other gold; a second seam in the east wall, clear of the piglins; and a golden helmet
 * worn. Each tick it is watched for a Fortress or Blaze step under way while it sees a piglin ({@code canSee} from its own
 * eyes, within the piglin's follow range) and wears no gold.
 */
public final class NativePiglinGoldFirstGameTests implements FabricGameTest {
    private static final int WATCH = 2400;
    /** Ticks of a Fortress or Blaze step under way, piglins seen and no gold worn, that are pressing on. */
    private static final int PRESSED = 20;

    /** No gold to be had: it does not press on toward the fortress while it sees the piglins. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinGoldNone", tickLimit = 4000)
    public void seeingPiglinsWithNoGoldToBeHadItDoesNotPressOnTowardTheFortress(TestContext context) {
        run(context, "Goldless", false, false);
    }

    /** Gold ore in sight clear of the piglins: a piece of gold made and worn before it presses on; the seam by them never mined. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinGoldOre", tickLimit = 4000)
    public void seeingPiglinsWithGoldOreClearOfThemItWearsGoldBeforePressingOn(TestContext context) {
        run(context, "Goldseeker", true, false);
    }

    /** Gold already worn: it presses on toward the fortress as before. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinGoldWorn", tickLimit = 4000)
    public void seeingPiglinsWearingGoldItPressesOnAsBefore(TestContext context) {
        run(context, "Goldwearer", false, true);
    }

    /**
     * BOOTS (F-25c6p4, criteria committed before any counted run; the staging amended at the lead's word): held by the
     * piglins, carrying three gold ingots and seven nuggets (STAGED), with one nether gold ore in sight in the east wall,
     * clear of the piglins and no other gold ore anywhere: 36 to 40 nuggets' worth, always boots and never a helmet, where
     * e40c12r's two players at four ingots died at "Gather 1". It makes golden boots at a table and wears them within
     * {@value #PIECE_TICKS} ticks. Counted: F-25c6p2's head (the helmet at five, nothing at four) fails in at least 7 of 10;
     * the branch passes in at least 19 of 20.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinGoldBoots", tickLimit = 4000)
    public void carryingFourIngotsItMakesAndWearsGoldenBoots(TestContext context) {
        piece(context, "Bootmaker", 3, 7, true, Items.GOLDEN_BOOTS);
    }

    /** HELMET (F-25c6p4's guard): carrying five ingots, it keeps to the helmet, as before, on both sides. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinGoldHelmet", tickLimit = 4000)
    public void carryingFiveIngotsItStillMakesAndWearsTheHelmet(TestContext context) {
        piece(context, "Helmeter", 5, 0, false, Items.GOLDEN_HELMET);
    }

    /** Ticks it has to make and wear its piece. */
    private static final int PIECE_TICKS = 1200;

    private static void piece(TestContext context, String name, int ingots, int nuggets, boolean oneOre, net.minecraft.item.Item expected) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3800);
        BlockPos[] hall = {null};
        net.minecraft.entity.mob.PiglinEntity[] piglins = new net.minecraft.entity.mob.PiglinEntity[3];
        int[] ticks = {0}, wornAt = {-1};
        String[] worn = {"none"};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    hall[0] = hall(context, f, false, false);
                    ServerWorld nether = f.player().getServerWorld();
                    // No gold ore at all: the west seam by the piglins made netherrack.
                    for (int z = -1; z <= 1; z++) for (int y = 1; y <= 3; y++) nether.setBlockState(hall[0].add(-21, y, z), Blocks.NETHERRACK.getDefaultState());
                    for (int i = 0; i < 3; i++) piglins[i] = piglin(nether, hall[0].add(-14, 1, -2 + 2 * i));
                    f.player().getInventory().setStack(6, new ItemStack(Items.GOLD_INGOT, ingots));
                    if (nuggets > 0) f.player().getInventory().setStack(7, new ItemStack(Items.GOLD_NUGGET, nuggets));
                    // One nether gold ore at eye height in the east wall, 35 from the piglins: clear of them, in sight.
                    if (oneOre) nether.setBlockState(hall[0].add(21, 2, 0), Blocks.NETHER_GOLD_ORE.getDefaultState());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ticks[0]++;
                    for (var slot : java.util.List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                        if (wornAt[0] < 0 && FollowUps.golden(player.getEquippedStack(slot))) {
                            wornAt[0] = ticks[0];
                            worn[0] = net.minecraft.registry.Registries.ITEM.getId(player.getEquippedStack(slot).getItem()).getPath();
                        }
                    }
                    context.assertTrue(ticks[0] >= PIECE_TICKS || wornAt[0] >= 0, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    ServerWorld nether = context.getWorld().getServer().getWorld(World.NETHER);
                    String done = "carrying " + ingots + " ingots, " + nuggets + " nuggets" + (oneOre ? ", one ore" : "") + ": worn " + worn[0] + " at tick " + wornAt[0] + "; ingots left "
                            + f.player().getInventory().count(Items.GOLD_INGOT);
                    KindredMod.LOGGER.info("{} piglin gold piece (F-25c6p4 fixture): {}", name, done);
                    context.assertTrue(wornAt[0] >= 0 && worn[0].equals(net.minecraft.registry.Registries.ITEM.getId(expected).getPath()),
                            "F-25c6p4: a golden piece made and worn, " + net.minecraft.registry.Registries.ITEM.getId(expected).getPath() + ": " + done);
                    for (var p : piglins) if (p != null) p.discard();
                    forced(nether, hall[0], false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The tick a wall goes up between it and the piglins in the REMEMBERED case. */
    private static final int HIDDEN_AT = 100;

    /**
     * REMEMBERED (F-25c6p2 (i), the lead's guard): no gold to be had, the piglins seen, then a wall of netherrack raised
     * across the hall between them and the player at tick {@value #HIDDEN_AT}, so it sees them no more and cannot see their
     * spots. Held while it remembers them, as while it saw them (onward steps under way fewer than {@value #PRESSED} ticks
     * in the memory's 600 ticks); and it gets away once the memory ends: an onward step under way
     * within 400 ticks of its end. Criteria (the lead's word, committed before any run): F-25c6p1's head fails it in at
     * least 7 of 10 (on toward the fortress while it remembers the piglins); the branch with (i) passes in at least 19 of 20.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinGoldRemembered", tickLimit = 4000)
    public void heldByPiglinsItRemembersItGoesOnOnceTheMemoryEnds(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3800);
        BlockPos[] hall = {null};
        net.minecraft.entity.mob.PiglinEntity[] piglins = new net.minecraft.entity.mob.PiglinEntity[3];
        int[] ticks = {0}, heldOnward = {0}, firstAfter = {-1}, seenAfter = {0};
        StringBuilder trail = new StringBuilder();
        String[] last = {""};
        int ends = HIDDEN_AT + 600; // The memory's bound (F-25c6p2 (i)), 600 ticks unseen.
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Rememberer"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    hall[0] = hall(context, f, false, false);
                    ServerWorld nether = f.player().getServerWorld();
                    for (int i = 0; i < 3; i++) piglins[i] = piglin(nether, hall[0].add(-14, 1, -2 + 2 * i));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = context.getWorld().getServer().getWorld(World.NETHER);
                    ticks[0]++;
                    if (ticks[0] == HIDDEN_AT) {
                        for (int z = -4; z <= 4; z++) for (int y = 1; y <= 5; y++) nether.setBlockState(hall[0].add(-9, y, z), Blocks.NETHERRACK.getDefaultState());
                    }
                    boolean seen = false;
                    for (var p : piglins) seen |= p != null && p.isAlive() && player.canSee(p);
                    if (ticks[0] > HIDDEN_AT && seen) seenAfter[0]++;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    boolean stageStep = progress.startsWith("End: Fortress: ") || progress.startsWith("End: Blaze rods: ");
                    String step = stageStep ? progress.substring(progress.indexOf(": ", 5) + 2).toLowerCase(java.util.Locale.ROOT) : "";
                    boolean onwardStep = stageStep && !step.contains("gold") && (step.contains("fortress") || step.contains("blaze"));
                    if (onwardStep && ticks[0] > HIDDEN_AT && ticks[0] < ends) heldOnward[0]++;
                    if (onwardStep && ticks[0] >= ends && firstAfter[0] < 0) firstAfter[0] = ticks[0];
                    if (!progress.equals(last[0]) && trail.length() < 1200) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(seen ? " (seen)" : " (unseen)").append(';');
                    }
                    context.assertTrue(ticks[0] >= ends + 400 || firstAfter[0] >= 0 && ticks[0] >= ends, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    ServerWorld nether = context.getWorld().getServer().getWorld(World.NETHER);
                    String done = "onward steps under way while it remembered them (ticks " + HIDDEN_AT + " to " + ends + ") " + heldOnward[0]
                            + " ticks; first onward step after the memory's end @" + firstAfter[0] + "; piglins seen after the wall " + seenAfter[0]
                            + " ticks; its steps:" + trail;
                    KindredMod.LOGGER.info("Rememberer piglin gold (F-25c6p2 (i) guard): {}", done);
                    context.assertTrue(heldOnward[0] < PRESSED, "Held while it remembered the piglins: " + done);
                    context.assertTrue(firstAfter[0] >= 0, "On again once the memory ended: " + done);
                    for (var p : piglins) if (p != null) p.discard();
                    forced(nether, hall[0], false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void run(TestContext context, String name, boolean eastSeam, boolean wearing) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3800);
        BlockPos[] hall = {null};
        net.minecraft.entity.mob.PiglinEntity[] piglins = new net.minecraft.entity.mob.PiglinEntity[3];
        int[] ticks = {0}, pressed = {0}, heldTicks = {0}, westBefore = {0}, eastBefore = {0}, firstGold = {-1}, onward = {0};
        StringBuilder trail = new StringBuilder();
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    hall[0] = hall(context, f, eastSeam, wearing);
                    ServerWorld nether = f.player().getServerWorld();
                    for (int i = 0; i < 3; i++) piglins[i] = piglin(nether, hall[0].add(-14, 1, -2 + 2 * i));
                    westBefore[0] = ore(nether, hall[0], -20);
                    eastBefore[0] = ore(nether, hall[0], 20);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ticks[0]++;
                    boolean gold = false;
                    for (var slot : java.util.List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET))
                        gold |= FollowUps.golden(player.getEquippedStack(slot));
                    if (gold && firstGold[0] < 0) firstGold[0] = ticks[0];
                    boolean seen = false;
                    // Seen from its own eyes, within the piglin's own follow range (the distance it notices a player at).
                    for (var p : piglins) seen |= p != null && p.isAlive() && player.canSee(p)
                            && p.squaredDistanceTo(player) <= Math.pow(p.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FOLLOW_RANGE), 2);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    // The stage's own steps toward the fortress or its blazes, not a follow-up taken on the way (its gold).
                    boolean stageStep = progress.startsWith("End: Fortress: ") || progress.startsWith("End: Blaze rods: ");
                    String step = stageStep ? progress.substring(progress.indexOf(": ", 5) + 2).toLowerCase(java.util.Locale.ROOT) : "";
                    boolean onwardStep = stageStep && !step.contains("gold") && (step.contains("fortress") || step.contains("blaze"));
                    if (onwardStep) onward[0]++;
                    if (onwardStep && seen && !gold) pressed[0]++;
                    if (!onwardStep && seen && !gold) heldTicks[0]++;
                    if (!progress.equals(last[0]) && trail.length() < 900) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(seen ? " (seen" : " (unseen").append(gold ? ", gold)" : ")").append(';');
                    }
                    context.assertTrue(ticks[0] >= WATCH, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    // The Nether itself, not the player's world: a body that died there has respawned in the overworld,
                    // where the hall's cells hold no ore (train 36, WORN read "mined west 9" after a death in lava).
                    ServerWorld nether = context.getWorld().getServer().getWorld(World.NETHER);
                    int westMined = westBefore[0] - ore(nether, hall[0], -20), eastMined = eastBefore[0] - ore(nether, hall[0], 20);
                    String done = "pressed on " + pressed[0] + " ticks with piglins seen and no gold; not on an onward step " + heldTicks[0]
                            + " such ticks; onward steps " + onward[0] + " ticks; gold worn from tick " + firstGold[0] + "; ore mined west (by the piglins) "
                            + westMined + ", east " + eastMined + "; its steps:" + trail;
                    KindredMod.LOGGER.info("{} piglin gold (F-25c6p fixture): {}", name, done);
                    context.assertTrue(westMined == 0, "No gold mined beside the piglins: " + done);
                    if (wearing) {
                        context.assertTrue(onward[0] > 0, "Gold worn, it pressed on: " + done);
                    } else {
                        context.assertTrue(pressed[0] < PRESSED, "Not pressing on toward the fortress, piglins seen and no gold worn: " + done);
                        if (eastSeam) context.assertTrue(firstGold[0] >= 0 && eastMined > 0, "A piece of gold made from the ore clear of them and worn: " + done);
                    }
                    for (var p : piglins) if (p != null) p.discard();
                    forced(nether, hall[0], false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The hall (STAGED), in the Nether at this test's own spot: air at x -20..20, z -4..4, y 1..5 over a netherrack floor,
     * sealed in netherrack to x ±22, z ±6, y -1..7; nether bricks in the west wall (x -21, z -4..-2, y 1..3), the
     * fortress it knows ahead, beyond the piglins; a seam of nether gold ore in the west wall (x -21, z -1..1, y 1..3) by the piglins; with
     * {@code eastSeam} another in the east wall (x 21, z 1..3, y 1..5). The player in iron with its kit for the Nether, at
     * the middle facing east; with {@code wearing} a golden helmet on. Returns the hall's floor centre.
     */
    private static BlockPos hall(TestContext context, NativePaidSkillsGameTests.Fixture f, boolean eastSeam, boolean wearing) {
        ServerWorld nether = context.getWorld().getServer().getWorld(World.NETHER);
        BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
        // Its image in the Nether floored, as the reach reserves it (F-22c151a): a plain "/ 8" rounds a negative eighth up.
        BlockPos c = new BlockPos(Math.floorDiv(o.getX(), 8), 100, Math.floorDiv(o.getZ(), 8));
        forced(nether, c, true);
        nether.getEntitiesByClass(net.minecraft.entity.mob.PiglinEntity.class, new net.minecraft.util.math.Box(c).expand(40), e -> true)
                .forEach(net.minecraft.entity.Entity::discard);
        FixtureGround.keep(context, nether, c.add(-22, -1, -6), c.add(22, 7, 6));
        for (int x = -22; x <= 22; x++) for (int z = -6; z <= 6; z++) for (int y = -1; y <= 7; y++) {
            boolean inside = Math.abs(x) <= 20 && Math.abs(z) <= 4 && y >= 1 && y <= 5;
            nether.setBlockState(c.add(x, y, z), inside ? Blocks.AIR.getDefaultState() : Blocks.NETHERRACK.getDefaultState());
        }
        for (int z = -4; z <= -2; z++) for (int y = 1; y <= 3; y++) nether.setBlockState(c.add(-21, y, z), Blocks.NETHER_BRICKS.getDefaultState());
        for (int z = -1; z <= 1; z++) for (int y = 1; y <= 3; y++) nether.setBlockState(c.add(-21, y, z), Blocks.NETHER_GOLD_ORE.getDefaultState());
        if (eastSeam) for (int z = 1; z <= 3; z++) for (int y = 1; y <= 5; y++) nether.setBlockState(c.add(21, y, z), Blocks.NETHER_GOLD_ORE.getDefaultState());
        var player = f.player();
        var inventory = player.getInventory();
        inventory.clear();
        NativeStrongholdGameTests.stockedForTheNether(player);
        inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
        inventory.setStack(5, new ItemStack(Items.CRAFTING_TABLE));
        player.equipStack(EquipmentSlot.HEAD, new ItemStack(wearing ? Items.GOLDEN_HELMET : Items.IRON_HELMET));
        player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
        player.teleport(nether, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, java.util.Set.of(), 270, 0);
        f.runtime.syncNativeDimensionAfterTransit(f.id);
        return c;
    }

    private static void forced(ServerWorld nether, BlockPos hall, boolean forced) {
        for (int x = (hall.getX() - 38) >> 4; x <= (hall.getX() + 38) >> 4; x++)
            for (int z = (hall.getZ() - 22) >> 4; z <= (hall.getZ() + 22) >> 4; z++) nether.setChunkForced(x, z, forced);
    }

    /** The gold ore left in the seam in the wall at {@code wallX} (-20: the west, by the piglins; 20: the east). */
    private static int ore(ServerWorld nether, BlockPos hall, int wallX) {
        int x = wallX < 0 ? -21 : 21, z0 = wallX < 0 ? -1 : 1, z1 = wallX < 0 ? 1 : 3, y1 = wallX < 0 ? 3 : 5, n = 0;
        for (int z = z0; z <= z1; z++) for (int y = 1; y <= y1; y++) if (nether.getBlockState(hall.add(x, y, z)).isOf(Blocks.NETHER_GOLD_ORE)) n++;
        return n;
    }

    /** An adult piglin, its AI off (STAGED: present and seen, never made to attack), kept from despawning. */
    private static net.minecraft.entity.mob.PiglinEntity piglin(ServerWorld nether, BlockPos at) {
        var piglin = net.minecraft.entity.EntityType.PIGLIN.create(nether);
        piglin.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
        piglin.setBaby(false);
        piglin.setPersistent();
        piglin.setAiDisabled(true);
        piglin.setImmuneToZombification(true);
        nether.spawnEntity(piglin);
        return piglin;
    }
}
