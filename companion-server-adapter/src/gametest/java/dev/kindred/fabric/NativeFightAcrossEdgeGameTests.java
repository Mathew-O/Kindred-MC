package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;

/**
 * In plain terms: a blaze shoots at an AI player from the far side of a gap the player cannot cross. The player does not stand at the edge in its fire; it
 * gives that fight up, or goes round to the blaze where it knows a way.
 *
 * Technical: F-25c6i18, from the tick recordings of 72 fortress games: half of all health lost in 192 blaze fights was lost at an edge, the player stepping to and
 * fro there till the fight's 300 ticks ran out. STAGED: a closed hall of nether bricks where the player comes through on its End goal, {@value #FLOOR} out each
 * way, the player healthy and fed, stocked as {@link NativeStrongholdGameTests} has it. A trench of lava {@value #WIDE} wide lies across it, {@value #NEAR} east of
 * the player; the foe is set {@value #OFF} east, its AI on and set on the player.
 * <ul>
 *   <li><b>NO WAY ROUND</b>: the trench from wall to wall, a blaze three up. Fails if one fight is on for more than {@value #AT_EDGE} ticks at the edge, or it begins again within {@value #AGAIN} ticks
 *   of its end, within {@value #SPOT} blocks of that spot and the blaze no nearer, or the player dies. Tells the health lost in the first {@value #LOST_IN} ticks.</li>
 *   <li><b>A WAY ROUND</b>: the trench ends {@value #ROUND} south of the player. Passes when a blow of the player's has hurt the blaze within {@value #REACHED} ticks.</li>
 *   <li><b>OPEN FLOOR</b>, a guard: no trench. Fails with no blow landed; played on until one is dead, to tell the kills.</li>
 *   <li><b>COMES ROUND</b>, a guard: as A WAY ROUND, the foe a zombie. Passes when the player's first fight with it is still on as it comes within {@value #ARRIVED} blocks.</li>
 *   <li><b>LIT ON ITS WAY</b>: as A WAY ROUND, the player set alight as its walk round begins, {@value #ALIGHT} ticks.</li>
 *   <li><b>FLAMES</b>: no trench, but fire on the floor in the eight cells about the player for {@value #BURNS} ticks once it is within six of the blaze. Fails if a fight is given up there as at an edge, or the player dies, up to {@value #AFTER_FIRE} ticks after the fire is out.</li>
 *   <li><b>HURT</b>: as NO WAY ROUND, the player's health set to {@value #HURT_TO} as it lets the blaze be. Fails if it stops to rest where the blaze sees it within {@value #RESTS} ticks.</li>
 *   <li><b>PAIR</b>, a guard: as NO WAY ROUND with a second blaze six blocks aside, set {@value #OUT_OF_STEP} ticks later, so that one is nearly always alight. Passes when the player has got on through {@value #SQUARES} squares, four blocks across, within {@value #WATCH} ticks, dead then or not.</li>
 *   <li><b>COVER AT AN EDGE</b>, <b>COVER OFF ITS MIDDLE</b>: as NO WAY ROUND, the player at once at {@value #COVER_HEALTH} health at the trench's edge, or further back with its body across its block's side toward the blaze. Fails if a shot hits it within {@value #COVER_FOR} ticks, or it dies.</li>
 *   <li><b>SHIELDED</b>: as NO WAY ROUND, a shield in its off hand. Told, no bar.</li>
 * </ul>
 * NOT TESTED, which fails, when no fight began.
 */
public final class NativeFightAcrossEdgeGameTests implements FabricGameTest {
    static final int FLOOR = 24, NEAR = 4, WIDE = 5, OFF = 14, ROUND = 7, AT_EDGE = 100, AGAIN = 600, SPOT = 4, LOST_IN = 300, WATCH = 900, REACHED = 900;
    static final double ARRIVED = 4;

    enum Case { NO_WAY, WAY_ROUND, OPEN, COMES, LIT, FLAMES, HURT, PAIR, COVER_EDGE, COVER_OFF, SHIELDED }
    /** COVER AT AN EDGE and OFF ITS MIDDLE: the player's health, and how long no shot may hit it; PAIR: the second blaze's ticks behind the first, and the squares, four across, it is to come through. */
    static final int COVER_FOR = 300, OUT_OF_STEP = 89, SQUARES = 4;
    static final float COVER_HEALTH = 5.9f;
    /** LIT: alight for this long. FLAMES: the fire is kept up for this long. */
    static final int ALIGHT = 60, BURNS = 35, AFTER_FIRE = 100;
    /** HURT: its health as the blaze is let be, and how long it is watched after. */
    static final int HURT_TO = 9, RESTS = 60;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "acrossEdgeNoWay", tickLimit = 3000)
    public void aBlazeAcrossAGapItCannotCrossIsNotFoughtFromTheEdge(TestContext context) { run(context, "Gapless", Case.NO_WAY); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "acrossEdgeRound", tickLimit = 3000)
    public void aBlazeAcrossAGapWithAWayRoundIsGoneRoundTo(TestContext context) { run(context, "Rounder", Case.WAY_ROUND); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "acrossEdgeOpen", tickLimit = 3000)
    public void onOpenFloorABlazeIsFoughtAsBefore(TestContext context) { run(context, "Plainer", Case.OPEN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "acrossEdgeComes", tickLimit = 3000)
    public void aZombieOnItsWayRoundAGapIsWaitedForInTheFight(TestContext context) { run(context, "Waiter", Case.COMES); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "acrossEdgeLit", tickLimit = 3000)
    public void setAlightOnItsWayRoundItGoesOnRound(TestContext context) { run(context, "Kindled", Case.LIT); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "acrossEdgeFlames", tickLimit = 3000)
    public void aFireOnTheGroundBetweenThemIsNoEdge(TestContext context) { run(context, "Flamed", Case.FLAMES); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "acrossEdgeHurt", tickLimit = 3000)
    public void hurtInTheSightOfTheBlazeItLetsBeItDoesNotRestThere(TestContext context) { run(context, "Aching", Case.HURT); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "acrossEdgePair", tickLimit = 3000)
    public void withTwoBlazesOutOfStepItGetsOn(TestContext context) { run(context, "Paired", Case.PAIR); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "acrossEdgeCover", tickLimit = 3000)
    public void hurtAtAnEdgeItsCoverGoesUp(TestContext context) { run(context, "Brinked", Case.COVER_EDGE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "acrossEdgeOff", tickLimit = 3000)
    public void hurtOffTheMiddleOfItsBlockItsCoverGoesUp(TestContext context) { run(context, "Offside", Case.COVER_OFF); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "acrossEdgeShield", tickLimit = 3000)
    public void withAShieldABlazeAcrossAGapIsNotFoughtFromTheEdge(TestContext context) { run(context, "Shielded", Case.SHIELDED); }

    private static boolean noWay(Case kind) { return switch (kind) { case NO_WAY, HURT, PAIR, COVER_EDGE, COVER_OFF, SHIELDED -> true; default -> false; }; }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        MobEntity[] foe = {null};
        BlockPos[] feet = {null};
        long[] set = {-1}, ended = {-1};
        int[] atEdge = {0}, most = {0}, edgeAll = {0}, starts = {0}, blows = {0};
        float[] was = {20}, lost = {0}, lostSoon = {0}, soonLetBe = {0};
        double[] endX = {0}, endZ = {0}, endOff = {0}, nearest = {99};
        boolean[] on = {false}, lit = {false};
        long[] burnsFrom = {-1}, hurtAt = {-1};
        int[] waits = {0}, shot = {0};
        var squares = new java.util.HashSet<Long>();
        MobEntity[] second = {null};
        boolean[] rested = {false};
        var fires = new java.util.ArrayList<BlockPos>();
        String[] verdict = {null}, again = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    // A portal under the Nether's roof leaves the hall no room: it is built further down (F-25c6i20).
                    int room = nether.getLogicalHeight() - NetherHall.BEDROCK - 9 - 1;
                    if (player.getBlockY() > room) player.refreshPositionAndAngles(player.getX(), room, player.getZ(), player.getYaw(), 0);
                    feet[0] = NetherHall.build(context, player, FLOOR, 9, 2, Blocks.NETHER_BRICKS.getDefaultState(), kind == Case.OPEN || kind == Case.FLAMES ? null
                            : (x, y, z) -> y == -1 && x >= NEAR && x < NEAR + WIDE && Math.abs(x) <= FLOOR && z >= -FLOOR && z <= (noWay(kind) ? FLOOR : ROUND)
                                    ? Blocks.LAVA.getDefaultState() : null, false);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    var mob = kind == Case.COMES ? new ZombieEntity(EntityType.ZOMBIE, nether) : new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(feet[0].getX() + 0.5 + OFF, feet[0].getY() + (kind == Case.COMES ? 0 : 3), feet[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "The foe set");
                    mob.setTarget(player);
                    foe[0] = mob;
                    if (kind == Case.SHIELDED) player.equipStack(net.minecraft.entity.EquipmentSlot.OFFHAND, new net.minecraft.item.ItemStack(net.minecraft.item.Items.SHIELD));
                    if (kind == Case.COVER_EDGE || kind == Case.COVER_OFF) {
                        player.setHealth(COVER_HEALTH);
                        player.refreshPositionAndAngles(feet[0].getX() + (kind == Case.COVER_EDGE ? NEAR - 0.5 : -4.15), feet[0].getY(), feet[0].getZ() + 0.5, -90, 0);
                    }
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        var mob = foe[0];
                        long t = context.getTick() - set[0];
                        if (kind == Case.PAIR && t == OUT_OF_STEP) {
                            var other = new BlazeEntity(EntityType.BLAZE, player.getServerWorld());
                            other.refreshPositionAndAngles(feet[0].getX() + 0.5 + OFF, feet[0].getY() + 3, feet[0].getZ() + 6.5, 90, 0);
                            other.setPersistent();
                            player.getServerWorld().spawnEntity(other);
                            other.setTarget(player);
                            second[0] = other;
                        }
                        if (kind == Case.FLAMES) {
                            // About its own feet, as fireballs that miss light the floor there, from when it is within six of the blaze.
                            var world = player.getServerWorld();
                            int how = net.minecraft.block.Block.NOTIFY_LISTENERS | net.minecraft.block.Block.FORCE_STATE;
                            if (burnsFrom[0] < 0 && mob.isAlive() && player.distanceTo(mob) <= 6) {
                                burnsFrom[0] = t;
                                for (BlockPos at : BlockPos.iterate(player.getBlockPos().add(-1, 0, -1), player.getBlockPos().add(1, 0, 1))) {
                                    if (world.isAir(at) && !at.equals(player.getBlockPos())) fires.add(at.toImmutable());
                                }
                            }
                            boolean burns = burnsFrom[0] >= 0 && t - burnsFrom[0] < BURNS;
                            fires.forEach(at -> world.setBlockState(at, (burns ? Blocks.FIRE : Blocks.AIR).getDefaultState(), how));
                            if (!burns) fires.clear();
                        }
                        if (kind == Case.HURT && !player.isDead() && mob.isAlive()) {
                            if (hurtAt[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " fight ends BLOCKED (The way to the target is unsafe)"))) {
                                hurtAt[0] = t;
                                player.setHealth(HURT_TO);
                            }
                            if (hurtAt[0] >= 0 && player.canSee(mob) && f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("heal before going on")) rested[0] = true;
                        }
                        if (kind == Case.LIT && !lit[0] && lines.stream().anyMatch(l -> l.contains(" - Go round to the "))) {
                            lit[0] = true;
                            player.setFireTicks(ALIGHT);
                        }
                        boolean died = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        // How it gets on after its fight: the ticks it waits out shots or keeps to cover, and the squares it comes through.
                        if (ended[0] >= 0 && !died) {
                            String doing = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                            if (doing.contains("Wait out the blaze's shots") || doing.contains("over from blaze") || doing.contains("ehind cover")) waits[0]++;
                            squares.add(net.minecraft.util.math.ChunkPos.toLong(player.getBlockX() >> 2, player.getBlockZ() >> 2));
                        }
                        if (player.hurtTime > 0 && player.hurtTime == player.maxHurtTime && player.getRecentDamageSource() != null
                                && player.getRecentDamageSource().getSource() instanceof net.minecraft.entity.projectile.SmallFireballEntity) shot[0]++;
                        float health = died ? 0 : player.getHealth();
                        if (health < was[0]) {
                            lost[0] += was[0] - health;
                            if (t <= LOST_IN) lostSoon[0] += was[0] - health;
                            // Its fight over and none on: let be. A burn caught in the fight and felt after it is counted here too.
                            if (t <= LOST_IN && ended[0] >= 0 && !on[0]) soonLetBe[0] += was[0] - health;
                        }
                        was[0] = health;
                        double off = died || !mob.isAlive() ? 99 : player.distanceTo(mob);
                        nearest[0] = Math.min(nearest[0], off);
                        blows[0] = mob.getHealth() < mob.getMaxHealth() ? 1 : 0;
                        long begun = lines.stream().filter(l -> l.startsWith(name + " fight starts with ")).count(), over = lines.stream().filter(l -> l.startsWith(name + " fight ends ")).count();
                        boolean now = begun > over;
                        boolean edge = now && !died && player.getX() >= feet[0].getX() + NEAR - 2 && player.getX() < feet[0].getX() + NEAR + 0.4;
                        if (begun > starts[0]) {
                            starts[0] = (int) begun;
                            atEdge[0] = 0;
                            if (ended[0] >= 0 && t - ended[0] <= AGAIN && Math.hypot(player.getX() - endX[0], player.getZ() - endZ[0]) <= SPOT && off > endOff[0] - 1 && again[0] == null)
                                again[0] = String.format(Locale.ROOT, "begun again %d ticks after its end, the foe %.1f off, %.1f as it ended", t - ended[0], off, endOff[0]);
                        }
                        if (edge) {
                            most[0] = Math.max(most[0], ++atEdge[0]);
                            edgeAll[0]++;
                        }
                        if (on[0] && !now && !died) {
                            ended[0] = t;
                            endX[0] = player.getX();
                            endZ[0] = player.getZ();
                            endOff[0] = off;
                        }
                        on[0] = now;
                        String end = switch (kind) {
                            case PAIR -> squares.size() >= SQUARES ? "" : died || t >= WATCH ? ended[0] < 0 ? "NOT TESTED: no fight over" : "It did not get on" : null;
                            case COVER_EDGE, COVER_OFF -> died ? "Died" : shot[0] > 0 ? "A shot hit it" : t >= COVER_FOR ? "" : null;
                            case NO_WAY, SHIELDED -> died ? "Died" : most[0] > AT_EDGE ? "One fight on for more than " + AT_EDGE + " ticks at the edge" : again[0] != null ? "The same fight " + again[0] : t >= WATCH ? starts[0] == 0 ? "NOT TESTED: no fight" : "" : null;
                            // The fire at its own feet may end a fight as well, as it always has; only one given up as at an edge is asked about.
                            case FLAMES -> lines.stream().anyMatch(l -> l.startsWith(name + " fight ends BLOCKED (The way to the target is unsafe)")) ? "Its fight given up at the fire as at an edge"
                                    : died ? "Died" : burnsFrom[0] >= 0 && t - burnsFrom[0] >= BURNS + AFTER_FIRE ? "" : t >= REACHED ? "NOT TESTED: never near it" : null;
                            case HURT -> rested[0] ? "It rested in the blaze's sight" : hurtAt[0] >= 0 && t - hurtAt[0] >= RESTS ? "" : died ? "Died" : t >= REACHED ? "NOT TESTED: the blaze never let be" : null;
                            case LIT -> died ? "Died" : blows[0] > 0 ? lit[0] ? "" : "NOT TESTED: never on its way round" : t >= REACHED ? "No blow at the blaze" : null;
                            case WAY_ROUND -> died ? "Died" : blows[0] > 0 ? "" : t >= REACHED ? "No blow at the blaze" : null;
                            // Played on past the first blow, for the kills to be told on both sides: a death after it is the fight's own, and told.
                            case OPEN -> blows[0] == 0 ? died ? "Died" : t >= REACHED ? "No blow at the blaze" : null : died || !mob.isAlive() || t >= REACHED ? "" : null;
                            case COMES -> died ? "Died" : off <= ARRIVED ? starts[0] == 1 && now ? "" : starts[0] == 0 ? "NOT TESTED: no fight" : "Its first fight over before it came" : t >= REACHED ? "It never came" : null;
                        };
                        // NO WAY goes on to its 300 ticks when it has failed, so that the health lost is told for both sides alike.
                        if (end == null || (kind == Case.NO_WAY || kind == Case.SHIELDED) && !died && t < LOST_IN || kind == Case.PAIR && !died && t < WATCH) throw new GameTestException("Watching: " + t);
                        String told = String.format(Locale.ROOT, "%d ticks in; fights %d; at the edge %d ticks, %d in one fight; health lost %.1f, %.1f in the first %d (%.1f in the fight, %.1f after it was let be); nearest %.1f; shots that hit %d; waited %d of %d ticks after its fight, through %d squares; the foe %s, %.1f of %.0f health; steps: %s",
                                t, starts[0], edgeAll[0], most[0], lost[0], lostSoon[0], LOST_IN, lostSoon[0] - soonLetBe[0], soonLetBe[0], nearest[0], shot[0], waits[0], ended[0] < 0 ? 0 : t - ended[0], squares.size(), (mob.isAlive() ? "alive" : "dead") + (died ? ", the player dead" : ""), mob.getHealth(), mob.getMaxHealth(),
                                String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().limit(8).toList()));
                        KindredMod.LOGGER.info("Across-edge fixture ({}): {}; {}", name, end.isEmpty() ? "PASS" : "FAIL " + end, GameTestMessages.cap(told));
                        verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (foe[0].isAlive()) foe[0].discard();
                    if (second[0] != null && second[0].isAlive()) second[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
