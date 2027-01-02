package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * In plain terms: a player that died far from where it wakes goes back for its armour the way it had gone in, and lets it be for good when it can't get there.
 *
 * STAGED (F-25c4iq): a flat field of grass {@value #HALF} each way, by day, no mob, the Dragon goal. Four bare trunks stand by the place it wakes, as trees would by a home: with none on the field main went all over it for
 * logs and came by its things by chance. The player stands in an iron chestplate in one corner, or at the foot of a stair {@value #DEEP} down
 * there, is killed by the fixture, and wakes in the other corner. Its way in down the stair is put into its memory by the fixture, as its plan would have noted it.
 * <ul>
 *   <li><b>FAR</b>: dead on the grass. Good: the chestplate on it or in its pack within {@value #FAR_IN} ticks of waking, alive.</li>
 *   <li><b>MINE</b>: dead at the stair's foot. Good: the same, within {@value #MINE_IN}.</li>
 *   <li><b>BLOCKED</b>, a guard: the stair filled with rock partway after its death. Good: it says it lets go, after three tries at most, and sets out no more in the {@value #AFTER} ticks after; alive.</li>
 *   <li><b>EMPTY</b>, a guard: the pieces gone as it wakes. Good: it goes, lets go, and sets out no more; alive.</li>
 *   <li><b>AGAIN</b>, a guard: killed again halfway back. Good: no walk back after that.</li>
 *   <li><b>NIGHT</b>, a guard: night held from its waking. Good: it digs in, and no leg of the walk begins.</li>
 *   <li><b>MORNING</b>: as NIGHT, dead on the grass, and day comes {@value #AFTER} ticks after its waking. Good: out of its hole and the chestplate on it or in its pack within {@value #FAR_IN} ticks of daybreak and {@value #OUT} for the way out, alive.</li>
 *   <li><b>HOLE</b>: as FAR, but it wakes {@value #HOLE_DEEP} down a hole one block wide, with a stone pickaxe and a stone sword, as one that has dug for stone to arm itself. Good: as FAR, {@value #OUT} ticks more.</li>
 * </ul>
 */
public final class NativeKitWayGameTests implements FabricGameTest {
    static final int HALF = 54, EDGE = 52, DEEP = 34, BACK_IN = 3000, FAR_IN = 1000, MINE_IN = 1500, OUT = 500, HOLE_DEEP = 6, AFTER = 1200;
    /** For a count: which start, the four corners by ten places to wake along one side, 0 to 39 (the trials), or along the other, 40 to 79 (the count); and "off" for main's rule in the same build. */
    private static final int START = System.getenv("KINDRED_TEST_KIT_START") == null ? 0 : Integer.parseInt(System.getenv("KINDRED_TEST_KIT_START").trim());
    private static final boolean OFF = "off".equals(System.getenv("KINDRED_TEST_KIT_WALKS"));

    /** Told only, never judged: no trunk by the place it wakes, where main comes by its things by chance, and {@value #BACK_IN} ticks for FAR. */
    private static final boolean BARE = "on".equals(System.getenv("KINDRED_TEST_KIT_BARE"));

    private enum Kind { FAR, MINE, BLOCKED, EMPTY, AGAIN, NIGHT, MORNING, HOLE }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitWayFar", tickLimit = BACK_IN + 900)
    public void farOverOpenGroundItHasItsArmourBack(TestContext context) { run(context, Kind.FAR); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitWayMine", tickLimit = BACK_IN + 900)
    public void downItsOwnStairItHasItsArmourBack(TestContext context) { run(context, Kind.MINE); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitWayBlocked", tickLimit = BACK_IN + AFTER + 900)
    public void withItsStairFilledItLetsGoForGood(TestContext context) { run(context, Kind.BLOCKED); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitWayEmpty", tickLimit = BACK_IN + AFTER + 900)
    public void withNothingThereItLetsGoForGood(TestContext context) { run(context, Kind.EMPTY); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitWayAgain", tickLimit = BACK_IN + AFTER + 900)
    public void deadAgainOnTheWayItGoesBackNoMore(TestContext context) { run(context, Kind.AGAIN); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitWayNight", tickLimit = BACK_IN + 900)
    public void wokenAtNightUnarmedItSheltersFirst(TestContext context) { run(context, Kind.NIGHT); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitWayMorning", tickLimit = BACK_IN + 900)
    public void afterItsNightDugInItGoesBackForItsArmour(TestContext context) { run(context, Kind.MORNING); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "kitWayHole", tickLimit = BACK_IN + 900)
    public void fromDownAHoleItGoesBackForItsArmour(TestContext context) { run(context, Kind.HOLE); }

    private static void run(TestContext context, Kind kind) {
        if (BARE && kind != Kind.FAR) { // Asked for FAR alone: nothing is played here, and nothing here is counted.
            context.complete();
            return;
        }
        PortalRunCampaign.kitWalks = !OFF;
        FixtureGround.whenDone(context, () -> PortalRunCampaign.kitWalks = true);
        String name = "Kit" + kind.name().toLowerCase(Locale.ROOT);
        boolean mine = kind == Kind.MINE || kind == Kind.BLOCKED;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, BACK_IN + AFTER + 800);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c4iq", " native_goto ", " native_break ");
        int sx = START % 2 == 0 ? 1 : -1, sz = START / 2 % 2 == 0 ? 1 : -1, along = START < 40 ? START / 4 : 0, across = START < 40 ? 0 : START / 4 - 9;
        BlockPos o = context.getAbsolutePos(new BlockPos(60, 36, 60)), home = o.add(sx * (EDGE - along), 0, sz * (EDGE - across)), wake = kind == Kind.HOLE ? home.down(HOLE_DEEP) : home, dies = o.add(-sx * EDGE, mine ? -DEEP : 0, -sz * EDGE);
        // From the mouth, by daylight, down to the foot: each step one along and one down.
        List<BlockPos> stair = new ArrayList<>();
        if (mine) for (int step = 0; step <= DEEP; step++) stair.add(dies.add(sx * (DEEP - step), DEEP - step, 0));
        ServerPlayerEntity[] dead = {null};
        int[] ticks = {0}, waited = {0}, letGoAt = {-1}, killedAt = {-1}, seen = {0};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-HALF, -4, -HALF), o.add(HALF, 3, HALF));
                    FixtureGround.simulated(context, o.add(-HALF, 0, -HALF), o.add(HALF, 0, HALF));
                    for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) {
                        for (int y = -4; y < 0; y++) world.setBlockState(o.add(x, y, z), y == -1 ? Blocks.GRASS_BLOCK.getDefaultState() : y == -4 ? Blocks.BEDROCK.getDefaultState() : Blocks.STONE.getDefaultState());
                        // Walled: a death throws its pieces some blocks, and they fell over the edge.
                        for (int y = 0; y <= 3; y++) world.setBlockState(o.add(x, y, z), Math.max(Math.abs(x), Math.abs(z)) == HALF ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
                    }
                    if (!BARE) for (int trunk = 0; trunk < 4; trunk++) for (int y = 0; y < 4; y++) world.setBlockState(home.add(-sx * (5 + trunk % 2 * 3), y, -sz * (5 + trunk / 2 * 3)), Blocks.OAK_LOG.getDefaultState());
                    if (kind == Kind.HOLE) {
                        FixtureGround.keep(context, home.add(-2, -HOLE_DEEP - 2, -2), home.add(2, -1, 2));
                        for (BlockPos p : BlockPos.iterate(home.add(-2, -HOLE_DEEP - 2, -2), home.add(2, -2, 2))) world.setBlockState(p, Blocks.STONE.getDefaultState());
                        for (int down = 1; down <= HOLE_DEEP; down++) world.setBlockState(home.down(down), Blocks.AIR.getDefaultState());
                    }
                    if (mine) {
                        BlockPos mouth = stair.getFirst(), low = new BlockPos(Math.min(dies.getX(), mouth.getX()) - 2, dies.getY() - 1, dies.getZ() - 2), high = new BlockPos(Math.max(dies.getX(), mouth.getX()) + 2, o.getY() - 5, dies.getZ() + 2);
                        FixtureGround.keep(context, low, high);
                        for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                        for (BlockPos p : stair) for (int up = 0; up <= 2; up++) world.setBlockState(p.up(up), Blocks.AIR.getDefaultState());
                    }
                    NativeFoodStockGameTests.set(f.player(), dies);
                    f.player().getInventory().clear();
                    f.player().equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    f.player().setSpawnPoint(world.getRegistryKey(), wake, 0, true, false);
                })
                .createAndAdd(() -> context.assertTrue(++waited[0] > 80 && f.player().isOnGround(), "Past its first ticks, in place"))
                .createAndAdd(() -> f.runtime.setDragonFightForTest(true))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.DRAGON) == 1, "Goal accepted"))
                .createAndAdd(() -> context.assertTrue(f.runtime.campaignForTest(f.id) != null, "Its campaign under way"))
                .createAndAdd(() -> {
                    dead[0] = f.player();
                    dead[0].refreshPositionAndAngles(dies.getX() + 0.5, dies.getY(), dies.getZ() + 0.5, 0, 0);
                    if (mine) f.runtime.campaignForTest(f.id).wayInForTest(dies, stair);
                    context.assertTrue(dead[0].getArmor() > 0 && has(dead[0]), "In armour");
                    dead[0].kill();
                    context.assertFalse(dead[0].isAlive(), "Killed");
                })
                .createAndAdd(() -> {
                    var fresh = f.player();
                    context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive() && !has(fresh), "Woken with nothing");
                    dead[0] = fresh;
                    if (kind == Kind.HOLE) {
                        fresh.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                        fresh.getInventory().setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    }
                    if (kind == Kind.BLOCKED) for (int step = 14; step <= 20; step++) for (int up = 0; up <= 2; up++) context.getWorld().setBlockState(stair.get(step).up(up), Blocks.STONE.getDefaultState());
                    if (kind == Kind.EMPTY) context.getWorld().getEntitiesByClass(ItemEntity.class, new Box(dies).expand(10), e -> true).forEach(ItemEntity::discard);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(kind == Kind.NIGHT || kind == Kind.MORNING && ticks[0] < AFTER ? 14_000 : 1000);
                    int now = ++ticks[0];
                    var player = f.player();
                    boolean alive = player != null && player.isAlive();
                    double off = alive ? Math.sqrt(player.getBlockPos().getSquaredDistance(dies)) : -1;
                    if (kind == Kind.AGAIN && killedAt[0] < 0 && alive && (off < 70 || now > 1500)) {
                        killedAt[0] = now;
                        seen[0] = lines.size();
                        player.kill();
                        throw new GameTestException("Killed again");
                    }
                    List<String> told = lines.stream().filter(l -> l.startsWith("F-25c4iq")).toList();
                    if (letGoAt[0] < 0 && told.stream().anyMatch(l -> l.contains(" lets go of "))) {
                        letGoAt[0] = now;
                        seen[0] = lines.size();
                    }
                    // The leg it was on as it let go, or as it was killed, may still end: one more than that is a new one.
                    boolean after = lines.stream().skip(seen[0]).filter(l -> l.contains("[" + PortalRunCampaign.KIT_WAY)).count() > 1;
                    boolean legs = lines.stream().anyMatch(l -> l.contains("[" + PortalRunCampaign.KIT_WAY)), dug = lines.stream().anyMatch(l -> l.contains("Dig in for the night"));
                    boolean diedToo = player != null && player != dead[0] && kind != Kind.AGAIN || !alive && kind != Kind.AGAIN;
                    String end = diedToo ? "died on the way" : switch (kind) {
                        case FAR, MINE, HOLE -> has(player) ? "" : now >= (BARE ? BACK_IN : kind == Kind.FAR ? FAR_IN : kind == Kind.HOLE ? FAR_IN + OUT : MINE_IN) ? "its armour not back" : null;
                        case BLOCKED, EMPTY -> letGoAt[0] < 0 ? now >= BACK_IN ? "never let go" : null : after ? "set out again" : now - letGoAt[0] >= AFTER ? "" : null;
                        case AGAIN -> after ? "went back a third time" : now - killedAt[0] >= AFTER ? "" : null;
                        case MORNING -> legs && now <= AFTER ? "set out by night, unarmed" : !dug && now >= AFTER ? "NOT TESTED: never dug in" : has(player) ? "" : now >= AFTER + FAR_IN + OUT ? "its armour not back" : null;
                        case NIGHT -> legs ? "set out by night, unarmed" : now >= AFTER ? dug ? "" : "never dug in" : null;
                    };
                    if (end == null && verdict[0] == null) throw new GameTestException("Watching: " + now);
                    if (verdict[0] == null) {
                        String said = String.format(Locale.ROOT, "%d ticks after waking, %.0f off, let go at %d, killed again at %d; %s", now, off, letGoAt[0], killedAt[0], told);
                        KindredMod.LOGGER.info("KIT WAY {} (start {}, rule {}) {}: {}", BARE ? kind + " BARE" : kind, START, OFF ? "off" : "on", end.isEmpty() ? "held" : "FAILED: " + end, said);
                        verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + said);
                    }
                    if (!verdict[0].isEmpty()) FixtureGround.failNow(context, verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static boolean has(ServerPlayerEntity player) {
        return player.getInventory().count(Items.IRON_CHESTPLATE) > 0 || player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.IRON_CHESTPLATE);
    }
}
