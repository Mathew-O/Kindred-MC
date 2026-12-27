package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms (F-25c6p17): in the Nether, a whole AI player in armour, with a sword and a shield, that a piglin with a
 * crossbow is shooting at from about five off, closes on it and kills it, rather than being shot down as it walks at a
 * fifth of its pace behind a shield raised while the crossbow loads.
 *
 * Technical: F-25c6p17. Of the 15 piglin deaths in e40c16 (both arms) and e40c17, 6 had the same last piglin fight: a piglin
 * that kept about 5 off, 122 to 299 frames of "close in", within 3 in 0 to 30 of them, the shield up in about half, 0 to 2
 * blows landed and 16 hurting hits taken from beyond 3, 13 of them with the shield down; then "Badly hurt", and dead backing
 * off or behind cover (evidence/F-25c6p17.md). Main's {@code guardClosingIn} raises the shield while the shooter is using
 * its weapon (the crossbow loading) and 12 ticks after; the bolt comes 20 ticks or more after the load ends.
 *
 * STAGED, a scene, not an earned encounter, as the six had it: {@link NativeCrossbowShieldGameTests}' way in (through a lit
 * portal to {@link NativeBlazeWorldCoverGameTests}' hall, by day), then the player at its middle at {@value #HEALTH} health,
 * food {@value #FOOD} (it does not heal), nothing to eat, no gold, an iron sword, an iron chestplate (armour 6), a shield in
 * its off hand and 64 cobblestone; a piglin with a crossbow {@value #OFF} east of it on the open floor, persistent, adult, in
 * its clear sight and set on it. Every hit is read as it is dealt (a shot blocked, a shot with the shield up but not yet
 * blocking, a shot with none, a blow).
 * <ul>
 * <li>ONE (the case): good when by tick {@value #WATCH} after the piglin was set the piglin is dead and the player alive at
 * {@value #GOOD_HEALTH} health or more. Out of its sight does not count: that is how the six broke off and died. Main is to
 * fail at least 7 of 10; the change 19 of 20, then 40 of 40, and ONE is then asserted in CI.</li>
 * <li>ACROSS (a guard): as ONE, the piglin behind a trench of lava three wide across the whole hall (F-25c6p11's).</li>
 * <li>TWO (a guard): as ONE, a piglin with a golden sword {@value #BEHIND} behind the crossbow piglin, set on the player too:
 * a sprint must not carry the player into the second.</li>
 * </ul>
 * The guards are logged, 20 plays a side, their deaths compared (stopped at p 0.10 or under for more deaths). Each play logs
 * "F-25c6p17 &lt;CASE&gt;: GOOD/NOT GOOD; ..." once, before its runtime is stopped; ONE's verdict is kept for a retry.
 */
public final class NativeCrossbowCloseGameTests implements FabricGameTest {
    static final int HEALTH = 20, FOOD = 17, OFF = 6, BEHIND = 4, WATCH = 600, GOOD_HEALTH = 10;

    enum Case { ONE, ACROSS, TWO, REAL_SOL, REAL_ECHO }

    /**
     * A fight of the six on its own ground (the lead's step 2): the ground its death's recording holds (33 wide, 17 high, read
     * as the recording kept it 1,200 ticks before the death; its mobs and items left out), and where the fight's first "close
     * in" frame has the player and its piglin, relative to that ground's corner; the player's health then, its food from the
     * fight's first line, and its pack as the recording holds it. STAGED: only that the fight begins there.
     */
    record Ground(String file, double[] player, double[] piglin, float health, int food, int selected, Object[][] pack) { }

    static final Ground SOL = new Ground("sol-42084", new double[] {8.700, 11.000, 12.306}, new double[] {15.413, 9.000, 13.686}, 20.0f, 16, 0,
            new Object[][] {{0, "stone_sword", 1}, {1, "iron_pickaxe", 1}, {2, "water_bucket", 1}, {3, "cooked_porkchop", 2}, {4, "dirt", 2},
                    {5, "stone_pickaxe", 1}, {6, "torch", 3}, {7, "flint_and_steel", 1}, {8, "bucket", 1}, {9, "cobbled_deepslate", 3},
                    {10, "cobbled_deepslate", 64}, {11, "birch_planks", 1}, {12, "feather", 1}, {13, "cooked_chicken", 6}, {14, "netherrack", 12},
                    {15, "stick", 44}, {16, "arrow", 32}, {18, "andesite", 64}, {19, "cobblestone", 64}, {20, "cobblestone", 64}, {21, "gravel", 12},
                    {22, "andesite", 20}, {23, "furnace", 1}, {24, "cobblestone", 64}, {26, "raw_copper", 2}, {28, "granite", 15},
                    {29, "cobblestone", 64}, {30, "cobbled_deepslate", 64}, {31, "raw_gold", 3}, {32, "cobbled_deepslate", 64}, {33, "tuff", 2},
                    {34, "birch_boat", 1}, {35, "cobblestone", 46}, {38, "iron_chestplate", 1}, {40, "shield", 1}});
    static final Ground ECHO = new Ground("echo-138490", new double[] {17.099, 7.965, 13.284}, new double[] {12.287, 7.000, 14.355}, 12.72f, 15, 3,
            new Object[][] {{0, "stone_pickaxe", 1}, {1, "water_bucket", 1}, {2, "iron_axe", 1}, {3, "iron_sword", 1}, {4, "cobbled_deepslate", 62},
                    {5, "stone_sword", 1}, {6, "bow", 1}, {7, "flint_and_steel", 1}, {8, "bone", 1}, {9, "flint", 6}, {10, "stick", 5},
                    {11, "iron_ingot", 1}, {12, "gravel", 8}, {13, "tuff", 6}, {14, "cobbled_deepslate", 43}, {15, "andesite", 2},
                    {16, "netherrack", 64}, {17, "arrow", 23}, {18, "leather", 6}, {19, "soul_sand", 5}, {20, "lapis_lazuli", 26},
                    {22, "white_wool", 2}, {23, "netherrack", 53}, {24, "coal", 3}, {25, "soul_soil", 3}, {26, "bow", 1}, {27, "cobblestone", 55},
                    {28, "cobbled_deepslate", 64}, {29, "bucket", 1}, {30, "dirt", 3}, {31, "crossbow", 1}, {32, "furnace", 1}, {35, "oak_planks", 1},
                    {38, "iron_chestplate", 1}, {40, "shield", 1}});
    static final String FIGHTS = "data/kindred_gametest/gametest/fights";
    static final int GROUND_W = 33, GROUND_H = 17;

    /** The recorded ground placed with its corner at {@code at}, walled and roofed in barrier as a replay is; returns the corner. */
    private static void placeGround(TestContext context, ServerWorld nether, Ground ground, BlockPos at) {
        var path = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                .flatMap(mod -> mod.findPath(FIGHTS + "/" + ground.file() + ".snbt")).orElseThrow();
        net.minecraft.nbt.NbtCompound nbt;
        try {
            nbt = net.minecraft.nbt.NbtHelper.fromNbtProviderString(java.nio.file.Files.readString(path));
        } catch (Exception unreadable) {
            throw new net.minecraft.test.GameTestException("Its ground, " + ground.file() + ", could not be read: " + unreadable);
        }
        var template = new net.minecraft.structure.StructureTemplate();
        template.readNbt(nether.getRegistryManager().getWrapperOrThrow(net.minecraft.registry.RegistryKeys.BLOCK), nbt);
        var air = net.minecraft.block.Blocks.AIR.getDefaultState();
        for (BlockPos cell : BlockPos.iterate(at, at.add(GROUND_W - 1, GROUND_H - 1, GROUND_W - 1))) nether.setBlockState(cell, air, net.minecraft.block.Block.NOTIFY_LISTENERS);
        template.place(nether, at, at, new net.minecraft.structure.StructurePlacementData(), nether.getRandom(), net.minecraft.block.Block.NOTIFY_LISTENERS);
        var barrier = net.minecraft.block.Blocks.BARRIER.getDefaultState();
        for (int dx = -1; dx <= GROUND_W; dx++) for (int dz = -1; dz <= GROUND_W; dz++) {
            boolean side = dx == -1 || dx == GROUND_W || dz == -1 || dz == GROUND_W;
            if (side) for (int dy = -1; dy <= GROUND_H; dy++) nether.setBlockState(at.add(dx, dy, dz), barrier, net.minecraft.block.Block.NOTIFY_LISTENERS);
            nether.setBlockState(at.add(dx, GROUND_H, dz), barrier, net.minecraft.block.Block.NOTIFY_LISTENERS);
            nether.setBlockState(at.add(dx, -1, dz), barrier, net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        var box = new net.minecraft.util.math.Box(at.getX() - 1, at.getY() - 1, at.getZ() - 1, at.getX() + GROUND_W + 1, at.getY() + GROUND_H + 1, at.getZ() + GROUND_W + 1);
        for (var other : nether.getOtherEntities(null, box, e -> !(e instanceof net.minecraft.entity.player.PlayerEntity))) other.discard();
    }

    /** Hits on each watched player, as dealt: [blocked shots, warm-up shots, open shots, blows and other]. */
    private static final java.util.Map<java.util.UUID, int[]> HITS = new java.util.concurrent.ConcurrentHashMap<>();
    static {
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player) {
                int[] hits = HITS.get(player.getUuid());
                if (hits != null) {
                    boolean shot = source.getSource() instanceof PersistentProjectileEntity;
                    boolean up = player.isUsingItem() && player.getActiveItem().isOf(Items.SHIELD);
                    if (!shot) hits[3]++;
                    else if (player.isBlocking()) hits[0]++;
                    else if (up) hits[1]++;
                    else hits[2]++;
                }
            }
            return true;
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossbowCloseOne", tickLimit = 6000)
    public void wholeAndShotAtByACrossbowPiglinItClosesAndKillsIt(TestContext context) { run(context, "Xcloseone", Case.ONE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossbowCloseAcross", tickLimit = 6000)
    public void theCrossbowPiglinAcrossATrenchOfLavaTheDeathsAsMain(TestContext context) { run(context, "Xcloseacross", Case.ACROSS); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossbowCloseTwo", tickLimit = 6000)
    public void aSwordPiglinBehindTheCrossbowPiglinTheDeathsAsMain(TestContext context) { run(context, "Xclosetwo", Case.TWO); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossbowCloseRealSol", tickLimit = 6000)
    public void onSolsOwnGroundItClosesOnTheCrossbowPiglinAndKillsIt(TestContext context) { run(context, "Xclosesol", Case.REAL_SOL); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossbowCloseRealEcho", tickLimit = 6000)
    public void onEchosOwnGroundItClosesOnTheCrossbowPiglinAndKillsIt(TestContext context) { run(context, "Xcloseecho", Case.REAL_ECHO); }

    private static PiglinEntity piglin(ServerWorld nether, BlockPos at, net.minecraft.item.Item weapon, ServerPlayerEntity player) {
        var mob = EntityType.PIGLIN.create(nether);
        mob.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
        mob.setPersistent();
        mob.setBaby(false);
        mob.setImmuneToZombification(true);
        mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        nether.spawnEntity(mob);
        // STAGED: set on the player, as one that has seen it without gold.
        mob.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
        mob.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ANGRY_AT, player.getUuid(), 600L);
        mob.setTarget(player);
        return mob;
    }

    private static void run(TestContext context, String name, Case kase) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 5600);
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        MobEntity[] shooter = new MobEntity[1], second = new MobEntity[1];
        long[] arrived = {-1}, set = {-1}, killedAt = {-1}, diedAt = {-1};
        float[] low = {HEALTH}, start = {HEALTH};
        String[] last = {""}, told = {null};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    c[0] = p[0].add(NativeBlazeWorldCoverGameTests.PORTAL_BACK, 0, 0);
                    FixtureGround.keep(context, nether, c[0].add(-11, -4, -10), c[0].add(17, 10, 10));
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeWorldCoverGameTests.hall(nether, built, false));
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
                .createAndAdd(() -> {
                    if (context.getTick() - arrived[0] < NativeBlazeWorldCoverGameTests.SETTLE) throw new net.minecraft.test.GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    Ground ground = kase == Case.REAL_SOL ? SOL : kase == Case.REAL_ECHO ? ECHO : null;
                    if (ground != null) {
                        // STAGED: the fight's own ground, its corner put so that the player stands where the hall's middle is.
                        BlockPos at = c[0].add(-(int) Math.floor(ground.player()[0]), -(int) Math.floor(ground.player()[1]), -(int) Math.floor(ground.player()[2]));
                        FixtureGround.keep(context, nether, at.add(-1, -1, -1), at.add(GROUND_W, GROUND_H, GROUND_W));
                        placeGround(context, nether, ground, at);
                        player.refreshPositionAndAngles(at.getX() + ground.player()[0], at.getY() + ground.player()[1], at.getZ() + ground.player()[2], 0, 0);
                        player.lookAt(net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor.EYES,
                                new net.minecraft.util.math.Vec3d(at.getX() + ground.piglin()[0], at.getY() + ground.piglin()[1] + 1.5, at.getZ() + ground.piglin()[2]));
                        player.fallDistance = 0;
                        player.setHealth(ground.health());
                        player.getHungerManager().setFoodLevel(ground.food());
                        player.getHungerManager().setSaturationLevel(0);
                        var inventory = player.getInventory();
                        inventory.clear();
                        for (Object[] slot : ground.pack()) {
                            var item = net.minecraft.registry.Registries.ITEM.get(net.minecraft.util.Identifier.ofVanilla((String) slot[1]));
                            inventory.setStack((Integer) slot[0], new ItemStack(item, (Integer) slot[2]));
                        }
                        inventory.selectedSlot = ground.selected();
                        var mob = EntityType.PIGLIN.create(nether);
                        mob.refreshPositionAndAngles(at.getX() + ground.piglin()[0], at.getY() + ground.piglin()[1], at.getZ() + ground.piglin()[2], 0, 0);
                        mob.setPersistent();
                        mob.setBaby(false);
                        mob.setImmuneToZombification(true);
                        mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
                        nether.spawnEntity(mob);
                        mob.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                        mob.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ANGRY_AT, player.getUuid(), 600L);
                        mob.setTarget(player);
                        shooter[0] = mob;
                        start[0] = player.getHealth();
                        HITS.put(player.getUuid(), new int[4]);
                        FixtureGround.whenDone(context, () -> HITS.remove(player.getUuid()));
                        set[0] = context.getTick();
                        return;
                    }
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(HEALTH);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    // As the six had it: an iron sword in place of the stone one, armour 6, a shield; nothing to eat.
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) {
                        var stack = inventory.getStack(i);
                        if (stack.contains(net.minecraft.component.DataComponentTypes.FOOD) || stack.isOf(Items.STONE_SWORD)) inventory.setStack(i, ItemStack.EMPTY);
                    }
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    if (kase == Case.ACROSS) {
                        // STAGED: a trench of lava three wide across the whole hall, between the player and the piglin.
                        for (int dx = 2; dx <= 4; dx++) for (int dz = -9; dz <= 9; dz++) {
                            nether.setBlockState(c[0].add(dx, -1, dz), net.minecraft.block.Blocks.LAVA.getDefaultState());
                            nether.setBlockState(c[0].add(dx, 0, dz), net.minecraft.block.Blocks.AIR.getDefaultState());
                            nether.setBlockState(c[0].add(dx, 1, dz), net.minecraft.block.Blocks.AIR.getDefaultState());
                        }
                        // A rim one high along the piglin's side (the lead's): on the first staging its piglin walked into the lava, 5 of 5.
                        for (int dz = -9; dz <= 9; dz++) nether.setBlockState(c[0].add(5, 0, dz), net.minecraft.block.Blocks.NETHER_BRICKS.getDefaultState());
                    }
                    shooter[0] = piglin(nether, c[0].add(OFF, 0, 0), Items.CROSSBOW, player);
                    context.assertTrue(shooter[0].isAlive() && shooter[0].canSee(player), "The crossbow piglin set, and it sees the player");
                    if (kase == Case.TWO) second[0] = piglin(nether, c[0].add(OFF + BEHIND, 0, 0), Items.GOLDEN_SWORD, player);
                    HITS.put(player.getUuid(), new int[4]);
                    FixtureGround.whenDone(context, () -> HITS.remove(player.getUuid()));
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    if (diedAt[0] < 0 && (player.isDead() || player.getHealth() <= 0)) diedAt[0] = t;
                    if (diedAt[0] < 0) low[0] = Math.min(low[0], player.getHealth());
                    if (killedAt[0] < 0 && shooter[0].isDead()) killedAt[0] = t;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0]) && steps.length() < 1500) {
                        last[0] = progress;
                        steps.append(" @").append(t).append(' ').append(progress).append(';');
                    }
                    if (diedAt[0] < 0 && t < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + t);
                    // Tried again after its verdict (F-22c181): that verdict, kept.
                    if (told[0] != null) {
                        context.assertTrue(false, told[0]);
                        return;
                    }
                    boolean alive = diedAt[0] < 0;
                    // On its own ground (REAL_*): the piglin dead and the player alive by then, its health told; as staged, at 10 or more.
                    boolean real = kase == Case.REAL_SOL || kase == Case.REAL_ECHO;
                    boolean good = alive && killedAt[0] >= 0 && (real || player.getHealth() >= GOOD_HEALTH);
                    int[] hits = HITS.getOrDefault(player.getUuid(), new int[4]);
                    String done = String.format(java.util.Locale.ROOT,
                            "%s, health %.1f (began %.1f, lowest %.1f); the crossbow piglin %s%s; shots blocked %d, in the warm-up %d, open %d, blows and other %d; its steps:%s",
                            alive ? "alive @" + t : "died @" + diedAt[0], player.getHealth(), start[0], low[0], killedAt[0] >= 0 ? "killed @" + killedAt[0] : "alive",
                            kase == Case.TWO ? ", the sword piglin " + (second[0].isDead() ? "killed" : "alive") : "", hits[0], hits[1], hits[2], hits[3], steps);
                    KindredMod.LOGGER.info("{} F-25c6p17 {}: {}; {}", name, kase, good ? "GOOD" : "NOT GOOD", GameTestMessages.cap(done));
                    if (shooter[0].isAlive()) shooter[0].discard();
                    if (second[0] != null && second[0].isAlive()) second[0].discard();
                    // ONE is asserted, checked before its runtime is stopped; the guards are logged and counted.
                    if (kase == Case.ONE && !good) {
                        told[0] = "F-25c6p17 ONE: the piglin dead and the player at " + GOOD_HEALTH + " health or more by " + WATCH + ": " + GameTestMessages.cap(done);
                        context.assertTrue(false, told[0]);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
