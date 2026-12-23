package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a player after ender pearls picks a fight with an enderman only when it is well enough for it, and once
 * it has won one it heals before it picks the next.
 *
 * Technical: F-25c6i17. The plan's hunt asked for a weapon and no hurt spell (under six health), not for health: in e40c14
 * 606 Kindred was given it at 12.3 beside two endermen and died of it; in e40c13 20261030 Echo at 14.2, 10.4, 10.4 and 6.5.
 *
 * STAGED, as {@link NativeEndermanFightGameTests}: raised 105 above the test's floor, a closed box 22 each way inside, its walls
 * of barrier, its floor stone two deep and its roof glowstone, a lit portal of its own inside handed over; six rods and no
 * pearl, so the trip is after pearls; a stone sword, an iron chestplate; by day; on EASY, as every recorded game is (the test
 * world is on normal). The first enderman stands six off, a second of TWO's four further on. In WELL and TWO they have their
 * AI; in HEALS, UNFED and UNDER WAY the one's is off, so it stands in sight and never strikes, and what the player does is
 * the plan's own choice and no fighting back. In UNDER WAY the player's health is set to twelve once the fight is on: the fight
 * goes on, and so does the plan's step.
 *
 * A hunt is told by the fight's own line and, before the next fight's, the look kept low (F-25c6i11), which only a hunt has.
 */
public final class NativeHealedHuntGameTests implements FabricGameTest {
    /** Half the inside of the box, each way across. */
    static final int REACH = 22;
    /** The health a hunt is to be begun at: written here, not read from the code, so main is held to it too. */
    static final float BEGIN = 16;
    /** Ticks watched: a round, the healing after it and the next. */
    static final int WATCH = 1000;
    /** Ticks watched unfed: long enough to stand still in, were it to. */
    static final int UNFED_WATCH = 600;
    /** Ticks on end with nothing under way: at most this. */
    static final int IDLE = 100;

    enum Kind { WELL, HEALS, UNFED, UNDER_WAY, TWO }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "healedHuntWell16", tickLimit = 2600)
    public void atSixteenItBeginsTheHuntAsBefore(TestContext context) { run(context, "Huntwella", Kind.WELL, 16); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "healedHuntWell20", tickLimit = 2600)
    public void atFullHealthItBeginsTheHuntAsBefore(TestContext context) { run(context, "Huntwellb", Kind.WELL, 20); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "healedHuntHeals", tickLimit = 2600)
    public void atThirteenFedItHealsFirstAndThenBeginsTheHunt(TestContext context) { run(context, "Huntheals", Kind.HEALS, 13); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "healedHuntUnfed", tickLimit = 2600)
    public void atThirteenUnfedItLeavesTheEndermanAndGoesOnWithItsWork(TestContext context) { run(context, "Huntunfed", Kind.UNFED, 13); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "healedHuntUnderWay", tickLimit = 2600)
    public void aHuntUnderWayIsNotCutAsItsHealthFallsUnderSixteen(TestContext context) { run(context, "Huntgoing", Kind.UNDER_WAY, 16); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "healedHuntTwo16", tickLimit = 2600)
    public void withASecondEndermanAtSixteenItHealsBeforeTheNext(TestContext context) { run(context, "Hunttwoa", Kind.TWO, 16); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "healedHuntTwo20", tickLimit = 2600)
    public void withASecondEndermanAtFullHealthItHealsBeforeTheNext(TestContext context) { run(context, "Hunttwob", Kind.TWO, 20); }

    /** A fight with an enderman as it started: the player's health, and whether it is a hunt's. */
    private static final class Begun {
        final float health;
        boolean hunt;
        Begun(float health) { this.health = health; }
    }

    private static void run(TestContext context, String name, Kind kind, float health) {
        boolean ai = kind == Kind.WELL || kind == Kind.TWO;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<Begun> fights = new ArrayList<>();
        List<String> said = new ArrayList<>(), ends = new ArrayList<>();
        watch(context, name, fights, said, ends);
        BlockPos[] origin = new BlockPos[1];
        List<EndermanEntity> mobs = new ArrayList<>();
        int[] ticks = {-1}, idle = {0, 0}, turned = {0}; // turned: ticks of the hunt under way, its health lowered, with the plan on another step.
        float[] lowest = {health};
        boolean[] died = {false}, lowered = {false};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = REACH + 1;
                    FixtureGround.keep(context, o.add(-r - 1, -3, -r - 1), o.add(r + 1, 9, r + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 8, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean face = y == -2 || y == 8 || Math.abs(x) == r || Math.abs(z) == r;
                        world.setBlockState(cell, y == 8 ? Blocks.GLOWSTONE.getDefaultState() : y == -2 ? Blocks.STONE.getDefaultState() : face ? Blocks.BARRIER.getDefaultState()
                                : y == -1 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
                    }
                    BlockPos frame = o.add(-20, -1, -20);
                    NativeHurtPearlGameTests.litFrame(world, frame);
                    world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, new net.minecraft.util.math.Box(o).expand(r + 32), e -> true)
                            .forEach(net.minecraft.entity.mob.MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var server = world.getServer();
                    var difficulty = world.getDifficulty();
                    FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
                    server.setDifficulty(net.minecraft.world.Difficulty.EASY, true);
                    mobs.add(enderman(world, o.getX() + 6.5, o.getY(), o.getZ() + 0.5, ai));
                    if (kind == Kind.TWO) mobs.add(enderman(world, o.getX() + 7.5, o.getY(), o.getZ() + 4.5, true));
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    if (kind != Kind.UNFED) inventory.setStack(3, new ItemStack(Items.BREAD, 16));
                    inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(5, new ItemStack(Items.BLAZE_ROD, 6));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(kind == Kind.UNFED ? 6 : 20);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its box"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        if (ticks[0] < 0 || verdict[0] != null || f.player() == null) return;
                        ticks[0]++;
                        context.getWorld().setTimeOfDay(1000);
                        if (!f.player().isAlive()) died[0] = true;
                        lowest[0] = Math.min(lowest[0], f.player().getHealth());
                        idle[0] = f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("IDLE") ? idle[0] + 1 : 0;
                        idle[1] = Math.max(idle[1], idle[0]);
                        // STAGED: its health taken down with the hunt on, as another mob's blow would.
                        boolean onIt = f.runtime.panelBots(Actor.console()).getFirst().goalProgress().endsWith("Fight enderman");
                        if (kind == Kind.UNDER_WAY && !lowered[0] && onIt && fights.stream().anyMatch(b -> b.hunt)) {
                            lowered[0] = true;
                            f.player().setHealth(12);
                        } else if (lowered[0] && mobs.getFirst().isAlive() && !onIt) turned[0]++;
                    });
                })
                .createAndAdd(() -> {
                    boolean first = !mobs.getFirst().isAlive();
                    boolean over = switch (kind) {
                        case WELL, HEALS, UNDER_WAY -> first || ticks[0] > WATCH;
                        case UNFED -> ticks[0] > UNFED_WATCH;
                        case TWO -> ticks[0] > WATCH;
                    };
                    context.assertTrue(died[0] || over, "Watched: " + ticks[0] + " ticks");
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var hunts = fights.stream().filter(b -> b.hunt).map(b -> b.health).toList();
                        long low = hunts.stream().filter(h -> h < BEGIN).count();
                        long killed = mobs.stream().filter(m -> !m.isAlive()).count();
                        boolean bad = died[0] || lowest[0] < 6;
                        String counts = String.format(Locale.ROOT, "%d ticks, hunts begun at %s, %d of them under %.0f, %d enderman(s) killed, lowest %.1f%s, idle %d at most, fights ended %s, said %s",
                                ticks[0], hunts, low, BEGIN, killed, lowest[0], died[0] ? ", DIED" : "", idle[1], ends, said);
                        String wrong = low > 0 ? "a hunt begun under sixteen" : switch (kind) {
                            case WELL -> hunts.isEmpty() ? "no hunt begun" : "";
                            case HEALS -> hunts.isEmpty() ? "never begun" : said.stream().noneMatch(s -> s.startsWith("held off")) || said.stream().noneMatch(s -> s.startsWith("begun after all"))
                                    ? "held off and begun after all not both said" : "";
                            case UNFED -> !hunts.isEmpty() ? "a hunt begun unfed" : idle[1] > IDLE ? "it stood idle" : "";
                            case UNDER_WAY -> !lowered[0] ? "STAGING ERROR: no hunt to lower its health in" : killed == 0 || hunts.size() != 1 ? "the hunt under way was cut"
                                    : turned[0] > 0 ? "the plan turned from the hunt under way for " + turned[0] + " ticks" : "";
                            case TWO -> hunts.isEmpty() ? "no hunt begun" : "";
                        };
                        verdict[0] = wrong.isEmpty() ? "" : wrong + ": " + counts;
                        KindredMod.LOGGER.info("HEALEDHUNT {} {} {} {}", name, wrong.isEmpty() ? "MET" : "NOTMET", bad ? "BAD" : "WELL", counts + (wrong.isEmpty() ? "" : "; " + wrong));
                    }
                    mobs.forEach(EndermanEntity::discard);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), verdict[0]))
                .completeIfSuccessful();
    }

    private static EndermanEntity enderman(net.minecraft.server.world.ServerWorld world, double x, double y, double z, boolean ai) {
        var mob = EntityType.ENDERMAN.create(world);
        mob.refreshPositionAndAngles(x, y, z, 90, 0);
        mob.setAiDisabled(!ai);
        mob.setPersistent();
        world.spawnEntity(mob);
        return mob;
    }

    /** {@code name}'s fights with an enderman as they start and end, and what F-25c6i17 says of it, until the case ends. */
    private static void watch(TestContext context, String name, List<Begun> fights, List<String> said, List<String> ends) {
        String start = name + " fight starts with enderman: health ", look = "F-25c6i11: " + name + " keeps its look below", hunt = "F-25c6i17: " + name + " pearl hunt ",
                end = name + " native_fight ";
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("healedHunt-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(start)) fights.add(new Begun(Float.parseFloat(line.substring(start.length(), line.indexOf(',', start.length())))));
                else if (line.startsWith(look) && !fights.isEmpty()) fights.getLast().hunt = true;
                else if (line.startsWith(hunt)) said.add(line.substring(hunt.length()));
                else if (line.startsWith(end)) ends.add(line.substring(end.length()));
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
    }
}
