package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a healthy player with a sword and a shield walls itself off from two zombies in its tunnel once. When its own work
 * opens the wall and they are still there, it fights them and goes on.
 *
 * Technical: F-25c6k40. STAGED, after main-t74's 505 Kindred, which sealed one passage 30 times in 57 minutes; no ground was kept from
 * there, as no one died. As in all three games read, what is open is one cell at the height of its head: the player's own dead end, one wide
 * and two high in solid stone, has just broken through into a dark hall whose floor lies one higher, with iron in its far wall, so that the
 * player's work lies past the mobs; two of them (or three) seven and more blocks off in the hall and after the player; AI on, easy; a stone
 * sword, a stone pickaxe, a shield, an iron chestplate, 20 health and a full bar, as 505 Kindred had. What
 * opens the seal is the player's own work; in the two guards the fixture takes its block out, once, for left to itself the hurt player
 * dug another way. As it first opens the fixture puts the mobs back where they came from (not with three): in the games they stood off
 * from it, and one in reach is past any seal, with this or without.
 */
public final class NativeSealsOnceGameTests implements FabricGameTest {
    /** Ticks from the seal's first opening in which it is to be done with them. */
    private static final int AFTER = 2400, WATCH = 7000;
    /** Ticks behind its seal before a guard's fixture opens it. */
    private static final int HELD = 100;
    /** Ticks behind a seal in all, one seal's two minutes and some: without the rule some 5,900 of 7,000 in half the plays. */
    private static final int BEHIND = 2600;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealsOnce", tickLimit = 9000)
    public void theSameTwoZombiesAreSealedOffOnceThenFought(TestContext context) { run(context, "Resealer", EntityType.ZOMBIE, 2, 20, 20); }

    /** The guard: at ten health it seals again, as it did. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealsOnceHurt", tickLimit = 9000)
    public void hurtItSealsThemOffAgain(TestContext context) { run(context, "Hurtsealer", EntityType.ZOMBIE, 2, 10, 17); }

    /** The guard: no zombies, so it seals again, as it did. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealsOncePiglins", tickLimit = 9000)
    public void twoPiglinsAreSealedOffAgain(TestContext context) { run(context, "Pigsealer", EntityType.PIGLIN, 2, 20, 20); }

    /** The same, the player put at the back of its dead end as its seal opens: what it sets there counts too (F-22c259). */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealsOncePiglinsBack", tickLimit = 9000)
    public void fromTheBackOfItsDeadEndTwoPiglinsAreSealedOffAgain(TestContext context) { run(context, "Backsealer", EntityType.PIGLIN, 2, 20, 20); }

    /**
     * The guard: three are too many to fight beside its own dig (F-25c6k35), so it goes another way, and doesn't stay behind one seal after another:
     * no more than {@link #BEHIND} ticks in all.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealsOnceThree", tickLimit = 9000)
    public void beforeThreeItDoesNotStayBehindItsSeals(TestContext context) { run(context, "Threesealer", EntityType.ZOMBIE, 3, 20, 20); }

    private static void run(TestContext context, String name, EntityType<? extends MobEntity> kind, int count, float health, int food) {
        boolean again = name.equals("Hurtsealer") || name.equals("Pigsealer") || name.equals("Backsealer");
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = new BlockPos[1];
        List<MobEntity> mobs = new ArrayList<>();
        int[] joined = {0}, ticks = {-1}, died = {-1}, killed = {0}, waited = {0}, seals = {0}, opened = {-1}, blocks = {0}, iron = {-1}, shutIn = {0}, shutAt = {0}, behind = {0}, left = {0};
        boolean[] shut = {false}, told = {false}, back = {false};
        float[] lowest = {20};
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
                        world.setBlockState(cell, open(x, y, z) ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                    }
                    world.setBlockState(o.add(13, 2, 0), Blocks.IRON_ORE.getDefaultState());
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
                    // No coal, as 505 Kindred had none: with a torch up the passage is lit, and never sealed.
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(food);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && context.getWorld().getLightLevel(origin[0].add(-1, 1, 0)) == 0, "In its tunnel, and dark there"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    waited[0] = context.getWorld().getServer().getTicks();
                })
                .createAndAdd(() -> {
                    if (ticks[0] >= 0) return;
                    for (int i = 0; i < count; i++) mobs.add(spawn(context, kind, origin[0], i, f));
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        if (told[0] || died[0] >= 0) return;
                        ticks[0]++;
                        var player = f.player();
                        if (player == null || !player.isAlive()) { died[0] = ticks[0]; return; }
                        var world = context.getWorld();
                        world.setTimeOfDay(1000);
                        lowest[0] = Math.min(lowest[0], player.getHealth());
                        int now = 0;
                        for (int x = -4; x <= 1; x++) for (int y = 0; y <= 2; y++) if (world.getBlockState(origin[0].add(x, y, 0)).isOf(Blocks.COBBLESTONE)) now++;
                        String progress = progress(f);
                        if (shut[0] && now < blocks[0]) {
                            shut[0] = false;
                            if (opened[0] < 0) opened[0] = ticks[0];
                            left[0] = now;
                        }
                        left[0] = Math.min(left[0], now);
                        // The guards' second seal may stand anywhere in its tunnel (F-22c259): a block more than its opened one left there.
                        boolean elsewhere = again && opened[0] > 0 && now > left[0];
                        if (!shut[0] && progress.contains("wait behind the seal") && (elsewhere || world.getBlockState(origin[0].up()).isOf(Blocks.COBBLESTONE))) { // Its block in, not the last tick's word.
                            shut[0] = true;
                            shutAt[0] = ticks[0];
                            seals[0]++;
                        }
                        if (progress.contains("wait behind the seal")) behind[0]++; // Wherever it stands: a seal in its new tunnel counts too.
                        if (progress.contains("Hole up")) shutIn[0]++;
                        blocks[0] = now;
                        if (count == 2 && !again && !back[0] && opened[0] > 0 && world.getBlockState(origin[0].up()).isAir()) {
                            back[0] = true;
                            for (int i = 0; i < count; i++) if (mobs.get(i).isAlive()) place(mobs.get(i), origin[0], i, f);
                        }
                        // A piglin forgets one it lost sight of behind a wall: kept after the player till the block is back in, or a while.
                        if (again && !shut[0] && opened[0] > 0 && ticks[0] < opened[0] + HELD) for (var mob : mobs) if (mob instanceof PiglinEntity piglin) piglin.getBrain().remember(MemoryModuleType.ATTACK_TARGET, player);
                        if (again && shut[0] && seals[0] == 1 && ticks[0] == shutAt[0] + HELD) {
                            world.setBlockState(origin[0].up(), Blocks.AIR.getDefaultState());
                            for (int i = 0; i < count; i++) place(mobs.get(i), origin[0], i, f);
                            if (name.equals("Backsealer")) { // Three back, and they three nearer: as far off as before.
                                player.refreshPositionAndAngles(origin[0].getX() - 3.5, origin[0].getY(), origin[0].getZ() + 0.5, -90, 0);
                                for (var mob : mobs) {
                                    mob.refreshPositionAndAngles(mob.getX() - 3, mob.getY(), mob.getZ(), 90, 0);
                                    // The rock over the opening hides it from them there: angry, a piglin stays after one it doesn't see.
                                    if (mob instanceof PiglinEntity piglin) piglin.getBrain().remember(MemoryModuleType.ANGRY_AT, player.getUuid(), 600);
                                }
                            }
                        }
                        if (iron[0] < 0 && player.getInventory().count(Items.RAW_IRON) + player.getInventory().count(Items.IRON_INGOT) > 0) iron[0] = ticks[0];
                        killed[0] = (int) mobs.stream().filter(mob -> !mob.isAlive()).count();
                    });
                })
                .createAndAdd(() -> context.assertTrue(died[0] >= 0 || killed[0] == count || iron[0] > 0 || again && seals[0] >= 2 || count == 2 && opened[0] >= 0 && ticks[0] > opened[0] + AFTER || ticks[0] > WATCH, "Watched: " + ticks[0]))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("SEALSONCE {}: {} seal(s), first opened at {}, {} of {} killed, iron at {}, died at {}, lowest {}, holed up {} ticks, {} ticks behind a seal, {} ticks | {}", name, seals[0], opened[0], killed[0], count, iron[0], died[0],
                                lowest[0], shutIn[0], behind[0], ticks[0], progress(f));
                    }
                    mobs.forEach(MobEntity::discard);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    String saw = name + ": " + seals[0] + " seal(s), first opened at " + opened[0] + ", " + killed[0] + " of " + count + " killed, iron at " + iron[0] + ", died at " + died[0];
                    if (count == 3) {
                        context.assertTrue(died[0] < 0 && behind[0] <= BEHIND, saw + ", " + behind[0] + " ticks behind a seal");
                        return;
                    }
                    context.assertTrue(seals[0] > 0 && opened[0] > 0, "STAGING: no seal of its own opened; " + saw);
                    context.assertTrue(died[0] < 0, saw);
                    if (again) context.assertTrue(seals[0] >= 2, saw);
                    else context.assertTrue(seals[0] == 1 && (killed[0] == count || iron[0] > 0), saw);
                })
                .completeIfSuccessful();
    }

    /** Its dead end, the one cell it broke through, and the hall. */
    private static boolean open(int x, int y, int z) {
        return z == 0 && x >= -4 && x <= -1 && y >= 0 && y <= 1 || x == 0 && y == 1 && z == 0 || x >= 1 && x <= 12 && Math.abs(z) <= 1 && y >= 1 && y <= 3;
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) { return f.runtime.panelBots(Actor.console()).getFirst().goalProgress(); }

    private static MobEntity spawn(TestContext context, EntityType<? extends MobEntity> kind, BlockPos o, int i, NativePaidSkillsGameTests.Fixture f) {
        var mob = kind.create(context.getWorld());
        mob.setBaby(false);
        mob.setPersistent();
        mob.equipStack(EquipmentSlot.MAINHAND, mob instanceof PiglinEntity ? new ItemStack(Items.GOLDEN_SWORD) : ItemStack.EMPTY);
        if (mob instanceof PiglinEntity piglin) piglin.setImmuneToZombification(true); // Out of the Nether it would turn.
        place(mob, o, i, f);
        context.getWorld().spawnEntity(mob);
        place(mob, o, i, f);
        return mob;
    }

    /** In the hall, seven or more blocks off, and after the player. */
    private static void place(MobEntity mob, BlockPos o, int i, NativePaidSkillsGameTests.Fixture f) {
        // The piglins further off: they are quick, and one in reach is past any seal.
        mob.refreshPositionAndAngles(o.getX() + (mob instanceof PiglinEntity ? 10.5 + i : 7.5 + 2 * i), o.getY() + 1, o.getZ() + 0.5, 90, 0);
        if (mob instanceof PiglinEntity piglin) piglin.getBrain().remember(MemoryModuleType.ATTACK_TARGET, f.player());
        else mob.setTarget(f.player());
    }
}
