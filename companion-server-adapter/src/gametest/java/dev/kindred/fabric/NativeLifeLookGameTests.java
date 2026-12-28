package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * In plain terms: in each of its lives a player with no food looks for animals while it still can: before it first digs down,
 * again after a death, far from home too, and up out of the ground for it before it goes through its portal.
 *
 * Technical: F-25c4ej, slice E; the read and the criteria in {@code docs/evidence/F-25c4ej-e.md}. In e40c14, 21 of 40 visits to
 * the Nether began with an empty bag: 6 players were never asked for food before they were below ground, 7 had no time left to
 * look from an earlier life, 2 stood past 192 blocks from home, where every way was refused.
 *
 * STAGED, all: a strip of grass on stone, walled, {@value #WIDTH} wide and {@value #LONG} long, the player at its west end, day
 * held (NIGHT: night), no hostile mobs, full health and food, nothing to eat in the bag.
 * <ul>
 *   <li><b>FIRST DIG</b>: a wooden pickaxe and a table's wood, four still cows {@value #COWS} off, past its sight. Judged at its first step
 *   down for stone, or with a stone pickaxe made: passes with {@value #LOW} food points or more.</li>
 *   <li><b>SECOND LIFE</b>: the iron's kit, no cows; its look taken and ended, it is killed (STAGED), and set back at the west end with
 *   the same kit. Passes when it is {@value #OUT} blocks out within {@value #AGAIN} ticks.</li>
 *   <li><b>PAST THE RING</b>: the iron's kit, its home set {@value #HOME_OFF} to the west (STAGED: the field written), so that east is
 *   farther from it. Passes when it is {@value #OUT} blocks out within {@value #AGAIN} ticks.</li>
 *   <li><b>BELOW GROUND</b>: the End goal, its lit portal by it in a room {@value #DEPTH} below the surface, by day, and its gathering of food
 *   for the trip given up. Passes when it has been up on the ground and {@value #OUT} blocks out within {@value #UP_BY} ticks, and
 *   no second climb for the look was begun by then.</li>
 *   <li><b>NO GAME</b>, a guard: FIRST DIG with no cows. Passes when it has its stone pickaxe within {@value #STONE_BY} ticks: main's
 *   median, {@value #MAIN_STONE}, and three minutes and a half.</li>
 *   <li><b>NIGHT</b>, a guard: FIRST DIG by night, no cows. Passes when no look for animals is given in {@value #WATCH_NIGHT} ticks.</li>
 * </ul>
 */
public final class NativeLifeLookGameTests implements FabricGameTest {
    static final int LONG = 75, WIDTH = 21, COWS = 60, LOW = 12, OUT = 28, AGAIN = 1200, HOME_OFF = 230, DEPTH = 10, UP_BY = 4800;
    static final int MAIN_STONE = 200, STONE_BY = MAIN_STONE + 4200, WATCH_NIGHT = 1200, WATCH = 7000;
    private static final int MID = 60;

    private enum Case { FIRST_DIG, SECOND_LIFE, PAST_RING, BELOW, NO_GAME, NIGHT }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "lifeLookDig", tickLimit = WATCH + 900)
    public void aFreshPlayerFindsFoodBeforeItFirstDigsDown(TestContext context) { run(context, "Firstdig", Case.FIRST_DIG); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "lifeLookSecond", tickLimit = WATCH + 900)
    public void aLaterLifeHasALookOfItsOwn(TestContext context) { run(context, "Secondlife", Case.SECOND_LIFE); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "lifeLookRing", tickLimit = WATCH + 900)
    public void farFromHomeItStillLooks(TestContext context) { run(context, "Faraway", Case.PAST_RING); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "lifeLookBelow", tickLimit = WATCH + 900)
    public void belowGroundByItsPortalItClimbsOutToLookOnce(TestContext context) { run(context, "Undercroft", Case.BELOW); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "lifeLookNone", tickLimit = WATCH + 900)
    public void withNoGameItIsSoonAtItsStone(TestContext context) { run(context, "Barefield", Case.NO_GAME); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "lifeLookNight", tickLimit = WATCH + 900)
    public void byNightItTakesNoLook(TestContext context) { run(context, "Nightfall", Case.NIGHT); }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 800);
        BlockPos o = context.getAbsolutePos(new BlockPos(8, 20, MID));
        BlockPos start = kind == Case.BELOW ? o.down(DEPTH) : o;
        List<String> lines = listen(context, name);
        long[] began = {-1}, again = {-1};
        double[] far = {0};
        boolean[] up = {false};
        String[] verdict = {null}, was = {""};
        ServerPlayerEntity[] dead = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos a = o.add(-6, 0, -WIDTH / 2), b = o.add(LONG, 0, WIDTH / 2);
                    FixtureGround.keep(context, a.add(-1, -DEPTH - 6, -1), b.add(1, -10, 1));
                    for (BlockPos p : BlockPos.iterate(a.add(-1, -DEPTH - 6, -1), b.add(1, -10, 1))) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    NativeFoodStockGameTests.ground(context, world, a, b);
                    if (kind == Case.FIRST_DIG) for (int i = 0; i < 4; i++) NativeFoodStockGameTests.cow(context, world, o.add(COWS + 2 * (i / 2), 0, -1 + 2 * (i % 2)));
                    if (kind == Case.BELOW) {
                        for (BlockPos p : BlockPos.iterate(start.add(-1, 0, -1), start.add(6, 4, 4))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                        BlockPos frame = start.add(1, -1, 3);
                        NativeFoodLookEndGameTests.litFrame(world, frame);
                        f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    }
                    kit(f.player(), start, kind);
                    f.player().setSpawnPoint(world.getRegistryKey(), o, 0, true, false);
                    world.setTimeOfDay(kind == Case.NIGHT ? 14000 : 1000);
                })
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> {
                    context.assertTrue(f.player().isOnGround(), "Set in place");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, kind == Case.BELOW ? SurvivalGoal.STRONGHOLD : SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    // Its climb and look want up to 6,000 ticks of day before 12,500: begun later, it would not climb by rule.
                    if (kind == Case.BELOW) context.assertTrue(context.getWorld().getTimeOfDay() % 24_000 <= 6500, "STAGING ERROR: too late in the day for its climb");
                    if (kind == Case.PAST_RING) write(f.runtime.campaignForTest(f.id), "home", o.west(HOME_OFF));
                    if (kind == Case.BELOW) {
                        // STAGED: its gathering for the trip given up, by its own call, as it is after its time.
                        f.runtime.campaignForTest(f.id).followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, f.player(), "STAGED: gathering for the Nether trip has stalled");
                    }
                    began[0] = context.getTick();
                })
                // SECOND LIFE: its first look over, killed, and set back as it was.
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(kind == Case.NIGHT ? 14000 : 1000);
                    if (kind != Case.SECOND_LIFE || verdict[0] != null) return;
                    if (dead[0] == null) {
                        boolean over = lines.stream().anyMatch(l -> l.contains("its one look for animals ended"));
                        context.assertTrue(over || context.getTick() - began[0] > WATCH / 2, "Its first look: " + progress(f));
                        if (!over) { verdict[0] = "STAGING ERROR: its first look never ended"; return; }
                        dead[0] = f.player();
                        dead[0].getInventory().clear();
                        dead[0].damage(context.getWorld().getDamageSources().genericKill(), 1000);
                        throw new GameTestException("Killed");
                    }
                    var fresh = f.player();
                    context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive(), "Respawned as a fresh body");
                })
                .createAndAdd(() -> {
                    if (kind != Case.SECOND_LIFE || verdict[0] != null) return;
                    if (again[0] < 0) {
                        kit(f.player(), o, kind);
                        again[0] = context.getTick();
                        lines.clear();
                    }
                    context.assertTrue(f.player().isOnGround(), "Set in place again");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(kind == Case.NIGHT ? 14000 : 1000);
                    if (verdict[0] == null) {
                        long since = context.getTick() - (kind == Case.SECOND_LIFE ? again[0] : began[0]);
                        var player = f.player();
                        String progress = progress(f);
                        if (!progress.isEmpty()) was[0] = progress;
                        boolean alive = player != null && player.isAlive();
                        int points = alive ? NativeFoodStockGameTests.points(player) : 0;
                        if (alive && player.getBlockY() >= o.getY()) {
                            up[0] = true;
                            // Only what it goes on a look: its way to a cave for iron is no look.
                            if (progress.contains("look for animals")) far[0] = Math.max(far[0], Math.hypot(player.getX() - o.getX(), player.getZ() - o.getZ()));
                        }
                        boolean stone = alive && player.getInventory().count(Items.STONE_PICKAXE) > 0;
                        long climbs = lines.stream().filter(l -> l.contains("climbs out for its look")).count();
                        long looks = lines.stream().filter(l -> l.contains("goal at") && l.contains("Explore") && l.contains("animals")).count();
                        verdict[0] = !alive ? "Died" : switch (kind) {
                            case FIRST_DIG -> points >= LOW ? "" : stone || progress.contains(" - ") && progress.contains("Mine cobblestone for a stone pickaxe") ? "Down for stone short of food" : null;
                            case SECOND_LIFE, PAST_RING -> far[0] >= OUT ? "" : since >= AGAIN ? "No look " + OUT + " out" : null;
                            case BELOW -> far[0] >= OUT ? climbs > 1 ? "A second climb for one look" : "" : player.getServerWorld().getRegistryKey() != net.minecraft.world.World.OVERWORLD ? "Through its portal with no look" : since >= UP_BY ? up[0] ? "Up, and no look " + OUT + " out" : "Never up" : null;
                            case NO_GAME -> stone ? "" : since >= STONE_BY ? "No stone pickaxe" : null;
                            case NIGHT -> looks > 0 ? "A look by night" : since >= WATCH_NIGHT ? "" : null;
                        };
                        if (verdict[0] == null && since >= WATCH) verdict[0] = "NOT TESTED: never came to it";
                        if (verdict[0] == null) throw new GameTestException("Watching: " + since + " " + progress);
                        String told = String.format(Locale.ROOT, "at %d ticks, %d points, %.0f blocks out at the farthest, up %s, %d climb(s) out, %d look step(s) (%s); %s", since, points, far[0], up[0],
                                climbs, looks, was[0], String.join("; ", lines.stream().filter(l -> l.contains("(F-25c4e") && !l.contains("not offered") && !l.contains("before going")).limit(5).toList()));
                        KindredMod.LOGGER.info("Life look ({}): {}; {}", name, verdict[0].isEmpty() ? "PASS" : verdict[0], GameTestMessages.cap(told));
                        if (!verdict[0].isEmpty()) verdict[0] = GameTestMessages.cap(verdict[0] + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        return f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(f.id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
    }

    private static void kit(ServerPlayerEntity player, BlockPos at, Case kind) {
        NativeFoodStockGameTests.set(player, at);
        var inventory = player.getInventory();
        boolean fresh = kind == Case.FIRST_DIG || kind == Case.NO_GAME || kind == Case.NIGHT;
        Item[] items = fresh ? new Item[] {Items.WOODEN_PICKAXE, Items.WOODEN_SWORD, Items.CRAFTING_TABLE, Items.STICK, Items.OAK_PLANKS, Items.OAK_LOG}
                : new Item[] {Items.STONE_PICKAXE, Items.STONE_PICKAXE, Items.STONE_SWORD, Items.COBBLESTONE, Items.STICK, Items.COAL, Items.CRAFTING_TABLE, Items.FURNACE, Items.TORCH,
                        Items.STONE_PICKAXE, Items.OAK_PLANKS};
        int[] counts = fresh ? new int[] {1, 1, 1, 8, 24, 8} : new int[] {1, 1, 1, 32, 8, 8, 1, 1, 16, 1, 24};
        for (int i = 0; i < items.length; i++) inventory.setStack(i, new ItemStack(items[i], counts[i]));
    }

    /** STAGED: a field of the campaign's written: its home, as if its first plan had been made there. */
    static void write(PortalRunCampaign campaign, String name, Object value) {
        try {
            var field = PortalRunCampaign.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(campaign, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The lines that begin with {@code name}, as logged, until the case ends. */
    private static List<String> listen(TestContext context, String name) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("lifeLook-" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " ")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }
}
