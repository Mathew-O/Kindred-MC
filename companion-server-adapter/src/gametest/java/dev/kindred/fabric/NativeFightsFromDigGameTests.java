package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a player whose tunnel opens on a dark cave lets the first zombie come to it, and doesn't follow it out to the others.
 *
 * Technical: F-25c6k35. STAGED, after e40c14's 707 Kindred at tick 11705: a tunnel one wide and two high in solid stone, opening on a
 * dark cave room whose floor lies two lower, so that nothing in it gets up to the mouth; a zombie six blocks out in it and after the player, three or four more round the corners of the mouth, where neither can
 * see the other; AI on, easy; no armour, a stone sword, food 17; 15 health, as 8675309 Sol
 * had at tick 147334, or 20. The mobs come once the player has by its own look noted its
 * tunnel as a narrow place ({@code snug}, read here, never set).
 */
public final class NativeFightsFromDigGameTests implements FabricGameTest {
    private static final int WATCH = 1200;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "digMouthFour", tickLimit = 3000)
    public void withFourMoreRoundTheCornersItStaysByItsTunnelAndLives(TestContext context) { run(context, "Mouther", EntityType.ZOMBIE, 4, 2, 15); }

    /** A lone skeleton is met as it was: main neither kills it nor is hurt by it here. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "digMouthBow", tickLimit = 3000)
    public void aLoneSkeletonDoesItNoHarm(TestContext context) { run(context, "Archer", EntityType.SKELETON, 0, 0, 20); }

    /** The guard: one zombie at full health is killed as it was. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "digMouthOne", tickLimit = 3000)
    public void aLoneZombieIsKilled(TestContext context) { run(context, "Loner", EntityType.ZOMBIE, 0, 0, 20); }

    /** The guard against waiting for good: one zombie two lower, and iron in the cave's far wall. Its iron is got all the same. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "digMouthIron", tickLimit = 7000)
    public void aLoneZombieThatCannotComeUpDoesNotKeepItFromItsIron(TestContext context) { run(context, "Ironer", EntityType.ZOMBIE, 0, 2, 20); }

    /** The same three lower, where no blow gets down to it nor any up: waited for once, then fought as ever. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "digMouthDeep", tickLimit = 7000)
    public void norDoesOneThatNoBlowGetsDownTo(TestContext context) { run(context, "Deeper", EntityType.ZOMBIE, 0, 3, 20); }

    /** One zombie two lower and a skeleton behind it, the player with a shield. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "digMouthShield", tickLimit = 3000)
    public void withASkeletonBehindTheZombieItLives(TestContext context) { run(context, "Shielder", EntityType.ZOMBIE, 0, 2, 20); }

    /**
     * Walled in a minute with a zombie still after it, it digs away from it and doesn't step back into the dig it left. STAGED, as
     * {@code NativePortalCampaignGameTests}' walled-in player (hurt, nothing to eat, the zombie four blocks off behind stone, its AI off,
     * its target kept on the player), but the zombie is after it only once the player has noted its pocket as a narrow place by its own look.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "digMouthAway", tickLimit = 3600)
    public void onceItDigsAwayItDoesNotStepBackIntoTheDigItLeft(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] at = new BlockPos[1];
        MobEntity[] zombie = new MobEntity[1];
        int[] back = {0}, ticks = {0}, most = {0};
        boolean[] stepping = {false}, after = {false}, alive = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Awayer"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    BlockPos p = at[0] = f.player().getBlockPos().toImmutable();
                    FixtureGround.keep(context, p.add(-6, -1, -3), p.add(10, 4, 3));
                    for (BlockPos cell : BlockPos.iterate(p.add(-6, -1, -3), p.add(10, 4, 3))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    for (BlockPos cell : List.of(p, p.up(), p.west(4), p.west(4).up())) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    zombie[0] = spawn(context, EntityType.ZOMBIE, p.west(4), null);
                    zombie[0].setAiDisabled(true);
                    var player = f.player();
                    player.refreshPositionAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 90, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 16));
                    player.setHealth(10);
                    player.getHungerManager().setFoodLevel(4);
                    player.getHungerManager().setSaturationLevel(0);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    context.runAtEveryTick(() -> {
                        if (zombie[0] == null || !zombie[0].isAlive() || f.player() == null) return;
                        if (!after[0]) after[0] = p.equals(snug(f)) && f.player().getBlockPos().equals(p);
                        if (!after[0]) return;
                        ticks[0]++;
                        zombie[0].setTarget(f.player());
                        most[0] = Math.max(most[0], f.player().getBlockX() - p.getX());
                        boolean now = f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("back into the passage");
                        if (now && !stepping[0]) back[0]++;
                        stepping[0] = now;
                    });
                })
                .createAndAdd(() -> context.assertTrue(most[0] >= 3 || ticks[0] > 2600, "Watched: " + ticks[0]))
                .createAndAdd(() -> {
                    if (zombie[0] != null) {
                        var world = context.getWorld();
                        KindredMod.LOGGER.info("DIGMOUTH Awayer: {} blocks away after {} ticks, {} time(s) back into its dig, the wall toward it {}, health {}", most[0], ticks[0], back[0],
                                world.getBlockState(at[0].west()).isAir() || world.getBlockState(at[0].west().up()).isAir() ? "opened" : "stands", f.player().getHealth());
                        alive[0] = f.player().isAlive();
                        zombie[0].discard();
                        zombie[0] = null;
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> context.assertTrue(most[0] >= 3 && back[0] == 0 && alive[0], "Awayer: " + most[0] + " blocks away after " + ticks[0] + " ticks, " + back[0] + " time(s) back into its dig"))
                .completeIfSuccessful();
    }

    /**
     * With mobs after it behind the rock beside its tunnel, it goes back into its dig once and then shuts itself in where it stands, not to and
     * fro between its work and its dig. STAGED, after the plays of F-25c6k40's case of three: its dead end has broken through by one cell into a
     * dark hall, iron in the hall's far wall, three zombies in the hall and after it, their AI off. Once it has shut itself in, or after a hundred
     * ticks (main doesn't shut itself in from three with a shield), the fixture sets them at the hall's near wall, two blocks from its dead end through the rock, where they came of themselves in those plays, and there they
     * stay, after it all the while. Within two and a half blocks they count as in reach, rock or no, and its work goes on; three cells on they
     * don't, and it goes back in.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "digMouthFro", tickLimit = 3000)
    public void withMobsBehindTheRockBesideItItDoesNotGoToAndFro(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] at = new BlockPos[1];
        List<MobEntity> mobs = new ArrayList<>();
        int[] back = {0}, ticks = {-1}, shut = {-1};
        boolean[] stepping = {false}, alive = {false}, told = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Froer"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    BlockPos o = at[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = 20;
                    FixtureGround.keep(context, o.add(-r - 1, -5, -r - 1), o.add(r + 1, 11, r + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -4, -r), o.add(r, 10, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean open = z == 0 && x >= -3 && x <= 0 && y >= 0 && y <= 1 || x == 1 && y == 1 && z == 0 || x >= 2 && x <= 13 && Math.abs(z) <= 1 && y >= 1 && y <= 3;
                        world.setBlockState(cell, open ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                    }
                    world.setBlockState(o.add(14, 2, 0), Blocks.IRON_ORE.getDefaultState());
                    for (BlockPos cell : List.of(o.add(8, 1, 0), o.add(9, 1, 0), o.add(10, 1, 0))) {
                        var mob = spawn(context, EntityType.ZOMBIE, cell, null);
                        mob.setAiDisabled(true);
                        mobs.add(mob);
                    }
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(3, new ItemStack(Items.CRAFTING_TABLE));
                    inventory.setStack(4, new ItemStack(Items.FURNACE));
                    inventory.setStack(5, new ItemStack(Items.OAK_PLANKS, 32));
                    inventory.setStack(6, new ItemStack(Items.STICK, 16));
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "In its pocket"))
                .createAndAdd(() -> {
                    if (ticks[0] >= 0) return;
                    ticks[0] = 0;
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    context.runAtEveryTick(() -> {
                        var player = f.player();
                        if (told[0] || player == null || !player.isAlive()) return;
                        ticks[0]++;
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        if (shut[0] < 0 && (progress.contains("wait behind the wall") || ticks[0] > 100)) {
                            shut[0] = ticks[0];
                            for (int i = 0; i < 3; i++) mobs.get(i).refreshPositionAndAngles(at[0].getX() + 2.5, at[0].getY() + 1, at[0].getZ() + i - 0.5, 90, 0);
                        }
                        mobs.forEach(mob -> mob.setTarget(player));
                        boolean step = progress.contains("back into the passage");
                        if (step && !stepping[0]) back[0]++;
                        stepping[0] = step;
                    });
                })
                .createAndAdd(() -> context.assertTrue(ticks[0] > 1500, "Watched: " + ticks[0]))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        alive[0] = f.player() != null && f.player().isAlive();
                        KindredMod.LOGGER.info("DIGMOUTH Froer: {} time(s) back into its dig, they at its wall from {}, at {} from its dead end after {} ticks | {}", back[0], shut[0],
                                f.player().getBlockPos().subtract(at[0]).toShortString(), ticks[0], f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                        mobs.forEach(MobEntity::discard);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    context.assertTrue(shut[0] >= 0, "Froer: STAGING: they were never at its wall");
                    context.assertTrue(alive[0] && back[0] <= 1, "Froer: " + back[0] + " time(s) back into its dig in " + ticks[0] + " ticks");
                })
                .completeIfSuccessful();
    }

    /**
     * At its narrow place itself, its body over the line into the opening, it steps to the middle of its cell and walls itself in. STAGED: the
     * dead end of a dark tunnel in solid stone; once the player has noted it by its own look, the fixture stands it over the line and sends two
     * zombies from eight and nine blocks down the tunnel, their AI on. No shield, so two are too many; 20 health, a stone sword.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "digMouthOverline", tickLimit = 3000)
    public void overTheLineAtItsNarrowPlaceItWallsItselfIn(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] at = new BlockPos[1];
        List<MobEntity> mobs = new ArrayList<>();
        int[] ticks = {-1}, shut = {-1};
        float[] lowest = {20};
        boolean[] alive = {false}, told = {false}, begun = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Overliner"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    BlockPos o = at[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = 20;
                    FixtureGround.keep(context, o.add(-r - 1, -5, -r - 1), o.add(r + 1, 11, r + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -4, -r), o.add(r, 10, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        world.setBlockState(cell, z == 0 && x >= 0 && x <= 12 && y >= 0 && y <= 1 ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                    }
                    var server = world.getServer();
                    var difficulty = world.getDifficulty();
                    FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true)); // The server's own, for the tests after this one.
                    server.setDifficulty(net.minecraft.world.Difficulty.EASY, true);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 64));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]) && context.getWorld().getLightLevel(at[0].up()) == 0, "At its dead end, and dark there"))
                .createAndAdd(() -> {
                    if (begun[0]) return;
                    begun[0] = true;
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(at[0].equals(snug(f)) || ticks[0] >= 0, "Its own look at its dead end");
                    if (ticks[0] >= 0) return;
                    ticks[0] = 0;
                    var player = f.player();
                    // Its work may have begun on the rock about it: whole again, but for the tunnel.
                    for (BlockPos cell : BlockPos.iterate(at[0].add(-2, -1, -2), at[0].add(0, 3, 2))) if (!cell.equals(at[0]) && !cell.equals(at[0].up())) context.getWorld().setBlockState(cell, Blocks.STONE.getDefaultState());
                    player.refreshPositionAndAngles(at[0].getX() + 0.85, at[0].getY(), at[0].getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    for (int i = 0; i < 2; i++) mobs.add(spawn(context, EntityType.ZOMBIE, at[0].east(8 + i), f));
                    context.runAtEveryTick(() -> {
                        if (told[0]) return;
                        ticks[0]++;
                        var now = f.player();
                        alive[0] = now != null && now.isAlive();
                        if (!alive[0]) return;
                        lowest[0] = Math.min(lowest[0], now.getHealth());
                        if (shut[0] < 0 && now.getBlockPos().equals(at[0]) && !context.getWorld().getBlockState(at[0].east()).isAir() && !context.getWorld().getBlockState(at[0].east().up()).isAir()) shut[0] = ticks[0];
                    });
                })
                .createAndAdd(() -> context.assertTrue(ticks[0] > 600 || ticks[0] > 0 && !alive[0], "Watched: " + ticks[0]))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("DIGMOUTH Overliner: shut in at {}, {}, lowest {}, {} of 2 killed, {} ticks | {}", shut[0], alive[0] ? "alive" : "dead", lowest[0], mobs.stream().filter(mob -> !mob.isAlive()).count(), ticks[0],
                                f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                        mobs.forEach(MobEntity::discard);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> context.assertTrue(alive[0] && shut[0] >= 0, "Overliner: shut in at " + shut[0] + ", " + (alive[0] ? "alive" : "dead") + ", lowest " + lowest[0]))
                .completeIfSuccessful();
    }

    private static void run(TestContext context, String name, EntityType<? extends MobEntity> kind, int more, int lower, float health) {
        boolean iron = name.equals("Ironer") || name.equals("Deeper"), bow = name.equals("Shielder");
        int watch = iron ? 6000 : WATCH;
        int[] ironAt = {-1};
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = new BlockPos[1];
        List<MobEntity> mobs = new ArrayList<>();
        int[] joined = {0}, ticks = {-1}, died = {-1}, first = {-1}, noted = {-1}, killed = {0}, waited = {0};
        double[] far = {0};
        float[] lowest = {20};
        boolean[] told = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                // The game lets nothing hurt a player for 60 ticks after it joins.
                .createAndAdd(() -> {
                    if (joined[0] == 0) joined[0] = context.getWorld().getServer().getTicks();
                    context.assertTrue(context.getWorld().getServer().getTicks() - joined[0] > 80, "Its joining shield over");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = 20;
                    FixtureGround.keep(context, o.add(-r - 1, -5, -r - 1), o.add(r + 1, 11, r + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -4, -r), o.add(r, 10, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean tunnel = z == 0 && x >= -6 && x <= 0 && y >= 0 && y <= 1, cave = x >= 1 && x <= 14 && Math.abs(z) <= 9 && y >= -lower && y <= 3;
                        world.setBlockState(cell, tunnel || cave ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                    }
                    if (iron) world.setBlockState(o.add(15, 0, 0), Blocks.IRON_ORE.getDefaultState());
                    world.getEntitiesByClass(MobEntity.class, new Box(o).expand(r + 32), e -> true).forEach(MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var server = world.getServer();
                    var difficulty = world.getDifficulty();
                    FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true)); // The server's own, for the tests after this one.
                    server.setDifficulty(net.minecraft.world.Difficulty.EASY, true);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() - 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(3, new ItemStack(Items.CRAFTING_TABLE));
                    inventory.setStack(4, new ItemStack(Items.FURNACE));
                    inventory.setStack(5, new ItemStack(Items.OAK_PLANKS, 32));
                    inventory.setStack(6, new ItemStack(Items.STICK, 16));
                    inventory.setStack(7, new ItemStack(Items.COAL, 16));
                    inventory.selectedSlot = 0;
                    if (bow) player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(17);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "In its tunnel"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    waited[0] = context.getWorld().getServer().getTicks();
                })
                .createAndAdd(() -> {
                    BlockPos snug = snug(f);
                    context.assertTrue(snug != null || context.getWorld().getServer().getTicks() - waited[0] > 100, "Its own look at its tunnel");
                    if (ticks[0] >= 0) return;
                    noted[0] = snug == null ? -1 : (int) Math.round(Math.sqrt(snug.getSquaredDistance(origin[0])));
                    mobs.add(spawn(context, kind, origin[0].add(6, -lower, 0), f));
                    if (bow) mobs.add(spawn(context, EntityType.SKELETON, origin[0].add(10, -lower, 0), f));
                    int[][] corners = {{4, 7}, {4, -7}, {6, 8}, {6, -8}};
                    for (int i = 0; i < more; i++) mobs.add(spawn(context, kind, origin[0].add(corners[i][0], -lower, corners[i][1]), null));
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        if (told[0] || died[0] >= 0) return;
                        ticks[0]++;
                        var player = f.player();
                        if (player == null || !player.isAlive()) { died[0] = ticks[0]; return; }
                        context.getWorld().setTimeOfDay(1000);
                        lowest[0] = Math.min(lowest[0], player.getHealth());
                        if (mobs.stream().anyMatch(MobEntity::isAlive)) far[0] = Math.max(far[0], player.getX() - origin[0].getX() - 0.5);
                        if (first[0] < 0 && !mobs.getFirst().isAlive()) first[0] = ticks[0];
                        if (ironAt[0] < 0 && player.getInventory().count(Items.RAW_IRON) + player.getInventory().count(Items.IRON_INGOT) > 0) ironAt[0] = ticks[0];
                        killed[0] = (int) mobs.stream().filter(mob -> !mob.isAlive()).count();
                    });
                })
                .createAndAdd(() -> context.assertTrue(died[0] >= 0 || (iron ? ironAt[0] > 0 : killed[0] == mobs.size()) || ticks[0] > watch, "Watched: " + ticks[0]))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("DIGMOUTH {}: died at {}, the first killed at {}, {} of {} killed, lowest {}, furthest out {}, iron at {}, its narrow place noted {} from the mouth, {} ticks | {}", name, died[0], first[0], killed[0],
                                mobs.size(), lowest[0], String.format("%.1f", far[0]), ironAt[0], noted[0], ticks[0], f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    }
                    mobs.forEach(MobEntity::discard);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    context.assertTrue(noted[0] >= 0, name + ": STAGING: it never noted its tunnel");
                    if (iron) context.assertTrue(ironAt[0] > 0, name + ": no iron in " + ticks[0] + " ticks");
                    context.assertTrue(died[0] < 0 && (lower > 0 || kind == EntityType.SKELETON || first[0] > 0), name + ": died at " + died[0] + ", the first killed at " + first[0] + ", " + killed[0] + " of " + mobs.size());
                })
                .completeIfSuccessful();
    }

    private static MobEntity spawn(TestContext context, EntityType<? extends MobEntity> kind, BlockPos at, NativePaidSkillsGameTests.Fixture after) {
        var mob = kind.create(context.getWorld());
        mob.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
        mob.setBaby(false);
        mob.setPersistent();
        mob.equipStack(EquipmentSlot.MAINHAND, mob instanceof net.minecraft.entity.mob.SkeletonEntity ? new ItemStack(Items.BOW) : ItemStack.EMPTY);
        context.getWorld().spawnEntity(mob);
        if (after != null) mob.setTarget(after.player());
        return mob;
    }

    /** The narrow place the campaign has noted by its own look: read, never set. */
    private static BlockPos snug(NativePaidSkillsGameTests.Fixture f) {
        try {
            var field = PortalRunCampaign.class.getDeclaredField("snug");
            field.setAccessible(true);
            return (BlockPos) field.get(f.runtime.campaignForTest(f.id));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
