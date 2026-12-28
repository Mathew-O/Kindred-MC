package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;

/**
 * In plain terms: having failed three times at a fight it cannot get at, a player goes on with the next thing it has to do. It does not stand there and be shot at.
 *
 * Technical: F-25c6i34. The End trip's plan gave the fight that had just been set aside, and the campaign dropped the whole plan for it: "waiting for a feasible step", in the blaze's
 * sight. STAGED: a closed hall in the Nether where the player comes through on its End goal, {@value #FLOOR} out each way, a stream of lava {@value #WIDE} wide across all of it,
 * {@value #EDGE} east of the player: no way over, and no ledge to jump from. The foe stands {@value #PAST} past the lava, held in its place each tick, in plain view. Past the lava the hall is of obsidian:
 * of brick, the player looked for blazes along bricks it could not walk to, four times on end in one play of forty, and had gone 3.9 blocks when its time was up. The player is
 * stocked as {@link NativeStrongholdGameTests} has it, fed; its health is put back up as it falls under 14, so that no volley decides.
 * <ul>
 *   <li><b>BLAZE</b>: at the rods' stage, the hall of nether bricks; a blaze, its AI on: it shoots.</li>
 *   <li><b>ENDERMAN</b>: at the pearls' stage, eight blaze rods in its bag; an enderman, its AI off.</li>
 *   <li><b>NOTHING ELSE</b>, a guard: as BLAZE, the hall of obsidian: no fortress to walk along, and no way out of it.</li>
 * </ul>
 * BLAZE and ENDERMAN pass when the player is alive and more than {@value #OFF} from the place where its third fight ended (a blaze's shots alone throw it 2 or 3) within {@value #WITHIN} ticks of that end; ticks of a meal are
 * not counted, as no plan decides that. They fail also when the fight is passed over before the third has ended, or when it is not begun again within {@value #AGAIN} ticks of the first
 * or second end (a guard: a fight not set aside is given as before).
 * NOTHING ELSE passes when in the {@value #GUARDED} ticks after the third fight's end no fight begins or is given, nor the
 * walk up to the foe: it does not turn between the fight and another step. The steps it is given by turns are told, not judged: a dig goes "advance", "clear", "advance".
 */
public final class NativeFightPassedOverGameTests implements FabricGameTest {
    static final int FLOOR = 24, ROOF = 9, EDGE = 5, WIDE = 5, PAST = 3, OFF = 6, WITHIN = 100, AGAIN = 100, GUARDED = 600;

    enum Case { BLAZE, ENDERMAN, NOTHING_ELSE }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "passedBlaze", tickLimit = 4000)
    public void aBlazeItCannotGetAtIsPassedOverForItsNextStep(TestContext context) { run(context, "Passblaze", Case.BLAZE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "passedEnderman", tickLimit = 4000)
    public void anEndermanItCannotGetAtIsPassedOverForItsNextStep(TestContext context) { run(context, "Passender", Case.ENDERMAN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "passedNothing", tickLimit = 4000)
    public void withNothingElseToDoItDoesNotTurnToAndFro(TestContext context) { run(context, "Passnothing", Case.NOTHING_ELSE); }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c6i34");
        MobEntity[] foe = {null};
        Vec3d[] held = {null}, place = {null};
        int[] tick = {0}, end = {-1}, ends = {0}, endedAt = {0}, begun = {0}, waited = {0}, goals = {0}, fights = {0};
        float[] least = {20};
        String[] verdict = {null};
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
                    int room = nether.getLogicalHeight() - NetherHall.BEDROCK - ROOF - 1; // As NativeFlameBetweenGameTests: a portal under the roof leaves the hall no room.
                    if (player.getBlockY() > room) player.refreshPositionAndAngles(player.getX(), room, player.getZ(), player.getYaw(), 0);
                    BlockPos feet = NetherHall.build(context, player, FLOOR, ROOF, 2, (kind == Case.NOTHING_ELSE ? Blocks.OBSIDIAN : Blocks.NETHER_BRICKS).getDefaultState(),
                            (x, y, z) -> y == -1 && x >= EDGE && x < EDGE + WIDE && Math.abs(z) <= FLOOR ? Blocks.LAVA.getDefaultState()
                                    : x >= EDGE + WIDE && (y < 0 || y == ROOF || x > FLOOR || Math.abs(z) > FLOOR) ? Blocks.OBSIDIAN.getDefaultState() : null, false);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    boolean ender = kind == Case.ENDERMAN;
                    if (ender) player.getInventory().setStack(9, new ItemStack(Items.BLAZE_ROD, 8)); // Only here: with them it looks for its pearls at home.
                    held[0] = new Vec3d(feet.getX() + EDGE + WIDE + PAST + 0.5, feet.getY() + (ender ? 0 : 1), feet.getZ() + 0.5);
                    MobEntity mob = ender ? EntityType.ENDERMAN.create(nether) : EntityType.BLAZE.create(nether);
                    mob.refreshPositionAndAngles(held[0].x, held[0].y, held[0].z, 90, 0);
                    mob.getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE).setBaseValue(1);
                    mob.setPersistent();
                    mob.setAiDisabled(ender);
                    context.assertTrue(nether.spawnEntity(mob), "The foe set");
                    if (!ender) mob.setTarget(player);
                    foe[0] = mob;
                    lines.clear();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        tick[0]++;
                        boolean died = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        if (!died) {
                            least[0] = Math.min(least[0], player.getHealth());
                            if (player.getHealth() < 14) player.setHealth(20);
                        }
                        foe[0].refreshPositionAndAngles(held[0].x, held[0].y, held[0].z, foe[0].getYaw(), foe[0].getPitch());
                        foe[0].setVelocity(Vec3d.ZERO);
                        int starts = (int) lines.stream().filter(l -> l.startsWith(name + " fight starts with ")).count(), over = (int) lines.stream().filter(l -> l.startsWith(name + " fight ends ")).count();
                        boolean passed = lines.stream().anyMatch(l -> l.startsWith("F-25c6i34: " + name + " passes over"));
                        String wrong = died ? "Died" : null;
                        if (end[0] < 0 && wrong == null) {
                            if (starts > begun[0]) {
                                begun[0] = starts;
                                if (starts > 1 && tick[0] - endedAt[0] > AGAIN) wrong = "NOT AS BEFORE: fight " + starts + " begun " + (tick[0] - endedAt[0]) + " ticks after the last";
                            }
                            if (over > ends[0]) {
                                ends[0] = over;
                                endedAt[0] = tick[0];
                            }
                            if (passed && over < 3) wrong = "NOT AS BEFORE: passed over after " + over + " fights";
                            else if (over >= 3) {
                                end[0] = tick[0];
                                place[0] = player.getPos();
                                goals[0] = (int) lines.stream().filter(l -> l.startsWith(name + " goal at ")).count();
                                fights[0] = starts;
                            }
                        } else if (wrong == null && !(player.isUsingItem() && player.getActiveItem().contains(DataComponentTypes.FOOD))) waited[0]++;
                        double off = place[0] == null ? 0 : player.getPos().distanceTo(place[0]);
                        var given = lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.substring(l.indexOf(": ") + 2)).skip(goals[0]).toList();
                        int turns = 0, more = starts - fights[0] + (int) given.stream().filter(l -> l.contains("- Fight ") || l.contains("- Close on the ")).count();
                        for (int i = 2; i < given.size(); i++) if (given.get(i).equals(given.get(i - 2)) && !given.get(i).equals(given.get(i - 1))) turns++;
                        boolean done = end[0] >= 0 && (kind == Case.NOTHING_ELSE ? tick[0] - end[0] >= GUARDED : off > OFF || waited[0] > WITHIN);
                        if (wrong == null && !done) throw new GameTestException("Watching: " + tick[0] + ", " + over + " fights over");
                        if (wrong == null) wrong = kind == Case.NOTHING_ELSE ? more > 0 ? "Back to the foe" : "" : off > OFF ? "" : "Still there";
                        String told = String.format(Locale.ROOT, "%d fights over by tick %d; %.1f from there after %d ticks and %d of meals; given %d steps, %d by turns, %d fights since; passed over %s; least health %.1f; %s", over, end[0],
                                off, waited[0], end[0] < 0 ? 0 : tick[0] - end[0] - waited[0], given.size(), turns, more, passed, least[0], f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                        KindredMod.LOGGER.info("Passed-over fixture ({}): {}; {}", name, wrong.isEmpty() ? "PASS" : "FAIL " + wrong, told);
                        verdict[0] = wrong.isEmpty() ? "" : GameTestMessages.cap(wrong + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    foe[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
