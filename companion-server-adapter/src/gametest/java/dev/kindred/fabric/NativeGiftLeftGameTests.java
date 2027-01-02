package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import dev.kindred.core.team.SharedTask;
import dev.kindred.persistence.StoredNativePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;
import java.util.UUID;

/**
 * In plain terms: what a player gives a teammate the teammate has in the end; the giver doesn't fetch its own gift, and nobody says it was handed over before it was taken.
 *
 * STAGED (F-25c4ij): two players on a stone floor under the sky by day, the giver after a portal of its own with a stone pickaxe, so that its plan picks up what lies
 * loose; the other does nothing and is held where it is put. The giver is put four to ten blocks off, from ten sides. What is given is in its pack as it starts.
 */
public final class NativeGiftLeftGameTests implements FabricGameTest {
    /** How long after its toss a gift is judged, and the longest a case runs. */
    static final int HAVE = 200, WITHIN = 1200, SIX = 4000;
    /** How long a hand-over let go stays so, its teammate beside it with no room: longer than the minute after which it was begun again. */
    static final int STAYS = 1600;
    /** For a count: which of the forty starts, and "off" for main's rule in the same build. In CI the first, the rule on. */
    private static final int START = System.getenv("KINDRED_TEST_GIFT_START") == null ? 0 : Integer.parseInt(System.getenv("KINDRED_TEST_GIFT_START").trim());
    private static final boolean OFF = "off".equals(System.getenv("KINDRED_TEST_GIFT_LEFT"));

    private enum Kind { TEAM, GONE, FULL, STACK, FOUND, HUSK }

    public void aTeammateHasWhatWasHandedOver(TestContext context) { play(context, Kind.TEAM); }

    public void withItsTeammateDeadItTakesItsPieceBackAndSaysNothing(TestContext context) { play(context, Kind.GONE); }

    public void aTeammateWithNoRoomIsGivenUpAfterSixTosses(TestContext context) { play(context, Kind.FULL); }

    /** Five ingots brought to someone by whom three loose ones lie: the game makes one pile of them. All of it is left to them. */
    public void aGiftThatFellInWithALooseStackIsLeftWithIt(TestContext context) { play(context, Kind.STACK); }

    /** The guard: ingots nobody gave anyone it picks up as ever. */
    public void whatNobodyGaveItPicksUp(TestContext context) { play(context, Kind.FOUND); }

    /** The guard for its standing by: its gift lying, its teammate with no room for it, a husk set five blocks off. It turns to the husk before it is struck. */
    static final int TURNS = 30;

    public void aHostileComingAsItStandsByItTurnsToIt(TestContext context) { play(context, Kind.HUSK); }

    private static ServerPlayerEntity body(TestContext context, UUID nativeId) { return context.getWorld().getServer().getPlayerManager().getPlayer(nativeId); }

    private static int lying(TestContext context, BlockPos mid, Item item) {
        return context.getWorld().getEntitiesByClass(ItemEntity.class, new Box(mid).expand(20), e -> e.isAlive() && e.getStack().isOf(item)).stream().mapToInt(e -> e.getStack().getCount()).sum();
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR0", tickLimit = WITHIN + 600)
    public void team0(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR1", tickLimit = WITHIN + 600)
    public void team1(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR2", tickLimit = WITHIN + 600)
    public void team2(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR3", tickLimit = WITHIN + 600)
    public void team3(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR4", tickLimit = WITHIN + 600)
    public void team4(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR5", tickLimit = WITHIN + 600)
    public void team5(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR6", tickLimit = WITHIN + 600)
    public void team6(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR7", tickLimit = WITHIN + 600)
    public void team7(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR8", tickLimit = WITHIN + 600)
    public void team8(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR9", tickLimit = WITHIN + 600)
    public void team9(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR10", tickLimit = WITHIN + 600)
    public void team10(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR11", tickLimit = WITHIN + 600)
    public void team11(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR12", tickLimit = WITHIN + 600)
    public void team12(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR13", tickLimit = WITHIN + 600)
    public void team13(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR14", tickLimit = WITHIN + 600)
    public void team14(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR15", tickLimit = WITHIN + 600)
    public void team15(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR16", tickLimit = WITHIN + 600)
    public void team16(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR17", tickLimit = WITHIN + 600)
    public void team17(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR18", tickLimit = WITHIN + 600)
    public void team18(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR19", tickLimit = WITHIN + 600)
    public void team19(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR20", tickLimit = WITHIN + 600)
    public void team20(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR21", tickLimit = WITHIN + 600)
    public void team21(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR22", tickLimit = WITHIN + 600)
    public void team22(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR23", tickLimit = WITHIN + 600)
    public void team23(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR24", tickLimit = WITHIN + 600)
    public void team24(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR25", tickLimit = WITHIN + 600)
    public void team25(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR26", tickLimit = WITHIN + 600)
    public void team26(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR27", tickLimit = WITHIN + 600)
    public void team27(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR28", tickLimit = WITHIN + 600)
    public void team28(TestContext context) { play(context, Kind.TEAM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "giftTeamR29", tickLimit = WITHIN + 600)
    public void team29(TestContext context) { play(context, Kind.TEAM); }

    private static void play(TestContext context, Kind kind) {
        PlayerRuntime.forgetsUnrunHandOver = !"off".equals(System.getenv("KINDRED_TEST_STALE_HAND_OVER"));
        FixtureGround.whenDone(context, () -> PlayerRuntime.forgetsUnrunHandOver = true);
        GiftsLeft.on = !OFF;
        FixtureGround.whenDone(context, () -> GiftsLeft.on = true);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, (kind == Kind.FULL ? SIX : WITHIN) + 500);
        BlockPos mid = context.getAbsolutePos(new BlockPos(20, 4, 20)).toImmutable();
        double angle = Math.toRadians(36 * (START % 10)), off = 4 + (kind == Kind.FOUND ? 0.5 : 2) * (START / 10);
        Vec3d there = mid.toBottomCenterPos(), here = there.add(Math.cos(angle) * off, 0, Math.sin(angle) * off);
        UUID[] other = new UUID[2];
        long[] since = {-1}, tossed = {-1};
        int[] waited = {0}, tosses = {0};
        long[] letGo = {-1};
        GiftsLeft.Gift[] seen = {null};
        long[] husk = {-1};
        String[] turned = {""};
        Item given = kind == Kind.STACK ? Items.IRON_INGOT : Items.IRON_SWORD;
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Giver"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, mid.add(-14, -3, -14), mid.add(14, 8, 14));
                    FixtureGround.simulated(context, mid.add(-14, 0, -14), mid.add(14, 0, 14));
                    for (BlockPos at : BlockPos.iterate(mid.add(-13, -3, -13), mid.add(13, 6, 13)))
                        context.getWorld().setBlockState(at, (at.getY() < mid.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState(), Block.NOTIFY_LISTENERS);
                    context.getWorld().setTimeOfDay(1000);
                    f.runtime.createNative(f.source.withPosition(there), "Taker");
                })
                .createAndAdd(() -> {
                    var found = f.runtime.nativeStatuses(Actor.console()).stream().filter(s -> s.name().equals("Taker") && s.connected() && s.phase() == StoredNativePlayer.Phase.ESTABLISHED).findFirst();
                    context.assertTrue(found.isPresent() && body(context, found.get().nativeId()) != null, "The other in the world");
                    other[0] = found.get().id();
                    other[1] = found.get().nativeId();
                })
                .createAndAdd(() -> context.assertTrue(++waited[0] > 100, "Both past their first ticks"))
                .createAndAdd(() -> {
                    var giver = f.player();
                    var taker = body(context, other[1]);
                    giver.getInventory().clear();
                    taker.getInventory().clear();
                    giver.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    giver.getInventory().setStack(8, new ItemStack(Items.BREAD, 4));
                    if (kind == Kind.HUSK) giver.getInventory().setStack(1, new ItemStack(Items.STONE_SWORD));
                    if (kind != Kind.FOUND) giver.getInventory().setStack(20, new ItemStack(given, kind == Kind.STACK ? 5 : 1));
                    if (kind == Kind.FULL || kind == Kind.HUSK) for (int slot = 0; slot < 36; slot++) taker.getInventory().setStack(slot, new ItemStack(Items.COBBLESTONE, 64));
                    giver.refreshPositionAndAngles(here.x, here.y, here.z, (float) Math.toDegrees(angle) + 90, 0);
                    giver.setVelocity(Vec3d.ZERO);
                    if (f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) != 1) throw new GameTestException("Goal not accepted");
                    if (kind == Kind.STACK) {
                        context.assertTrue(f.runtime.nativeDeliver(f.source, f.id, "minecraft:iron_ingot", 5, other[1]) == 1, "Asked to bring 5 iron");
                    } else if (kind == Kind.FOUND) {
                        // Come to rest on its far side from the other, whose reach is well off.
                        var loose = new ItemEntity(context.getWorld(), here.x + Math.cos(angle) * 2.5, here.y, here.z + Math.sin(angle) * 2.5,
                                new ItemStack(Items.IRON_INGOT, 3));
                        loose.setVelocity(Vec3d.ZERO);
                        context.getWorld().spawnEntity(loose);
                    } else f.runtime.promiseForTest(f.id, other[0]);
                    since[0] = context.getTick();
                    context.runAtEveryTick(() -> {
                        var t = body(context, other[1]);
                        if (t == null || !f.runtime.running() || !t.isAlive()) return;
                        t.setVelocity(Vec3d.ZERO);
                        if (kind != Kind.GONE || tossed[0] < 0) t.refreshPositionAndAngles(there.x, there.y, there.z, t.getYaw(), 0);
                    });
                })
                .createAndAdd(() -> {
                    var giver = f.player();
                    var taker = body(context, other[1]);
                    long in = context.getTick() - since[0];
                    var gift = f.runtime.giftForTest(f.id);
                    if (gift != null && gift != seen[0]) {
                        seen[0] = gift;
                        tosses[0]++;
                        if (tossed[0] < 0) tossed[0] = in;
                        if (kind == Kind.GONE && tosses[0] == 1) taker.kill();
                        if (kind == Kind.STACK) {
                            // The three loose ones by where the five come down, not to be had before them.
                            var loose = new ItemEntity(context.getWorld(), there.x - Math.cos(angle) * 0.6, there.y, there.z - Math.sin(angle) * 0.6, new ItemStack(Items.IRON_INGOT, 3));
                            loose.setVelocity(Vec3d.ZERO);
                            loose.setPickupDelay(60);
                            context.getWorld().spawnEntity(loose);
                        }
                    }
                    if (kind == Kind.HUSK && tossed[0] >= 0 && husk[0] < 0 && in - tossed[0] >= 20) {
                        // On the giver's far side from the other, twenty ticks after the toss: the gift can't be picked up by anyone yet.
                        var mob = FixtureGround.hostile(context, net.minecraft.entity.EntityType.HUSK, context.getRelative(giver.getPos().add(Math.cos(angle) * 5, 0, Math.sin(angle) * 5)));
                        mob.setTarget(giver);
                        husk[0] = in;
                    }
                    String step = f.runtime.nativeStatuses(Actor.console()).stream().filter(s -> s.id().equals(f.id)).findFirst().isEmpty() ? "" : String.valueOf(f.runtime.nativeActivityStatus(Actor.console(), f.id).work());
                    if (husk[0] >= 0 && turned[0].isEmpty() && (step.contains("native_fight") || step.contains("native_retreat") || step.contains("native_shoot"))) turned[0] = step + " after " + (in - husk[0]);
                    int has = giver.getInventory().count(given), had = taker == null ? 0 : taker.getInventory().count(given) ;
                    var promises = f.runtime.promiseStatesForTest(f.id);
                    boolean kept = promises.contains(SharedTask.TaskState.COMPLETED);
                    String told = String.format(Locale.ROOT, "%d ticks, first toss at %d, %d toss(es), giver has %d, the other %d, lying %d, promises %s, giver %.1f from the other", in, tossed[0], tosses[0], has, had,
                            lying(context, mid, given), promises, giver.getPos().distanceTo(there)) + (kind == Kind.HUSK ? ", turned to it: " + turned[0] + ", at " + step + ", health " + giver.getHealth() : "");
                    boolean held = promises.contains(SharedTask.TaskState.CLAIMED) || promises.contains(SharedTask.TaskState.IN_PROGRESS);
                    if (kind == Kind.FULL && letGo[0] < 0 && tosses[0] == 6 && !held) letGo[0] = in;
                    String verdict = switch (kind) {
                        case TEAM -> had == 1 && kept ? "ok" : tossed[0] >= 0 && in - tossed[0] >= HAVE || in >= WITHIN ? had == 1 ? "had, not recorded" : kept ? "recorded, not had" : "not had" : null;
                        case GONE -> kept ? "recorded to the dead" : tossed[0] >= 0 && has == 1 ? "ok" : in >= WITHIN ? "not taken back" : null;
                        case FULL -> kept ? "recorded, no room for it" : tosses[0] > 6 ? "tossed on and on" : letGo[0] >= 0 && in - letGo[0] > 1 && held ? "taken up again" : letGo[0] >= 0 && in - letGo[0] >= STAYS ? "ok"
                                : in >= SIX ? "neither kept nor let go" : null;
                        case STACK -> tossed[0] < 0 ? in >= WITHIN ? "never tossed" : null : had == 8 && has == 0 ? "ok" : in - tossed[0] >= HAVE ? "not all with the other" : null;
                        case HUSK -> giver.getHealth() < 20 ? "struck as it stood by" : !turned[0].isEmpty() ? "ok" : husk[0] >= 0 && in - husk[0] >= TURNS || in >= WITHIN ? "stood by its gift" : null;
                        case FOUND -> giver.getInventory().count(Items.IRON_INGOT) == 3 ? "ok" : in >= 400 ? "left lying" : null;
                    };
                    if (verdict == null) throw new GameTestException("Watching: " + told);
                    KindredMod.LOGGER.info("GIFT {} (forgets " + PlayerRuntime.forgetsUnrunHandOver + ", start " + START + ", rule " + (OFF ? "off" : "on") + ") {}: {}; {}", kind, verdict.equals("ok") ? "held" : "FAILED", verdict, told);
                    if (!verdict.equals("ok")) FixtureGround.failNow(context, verdict + ": " + told);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
