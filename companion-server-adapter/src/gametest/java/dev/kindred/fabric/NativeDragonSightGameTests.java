package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player in the End goes for the perched dragon only when it can see it, not because the dragon
 * is somewhere in the End.
 *
 * Technical, STAGED (F-22c135k): in the End, forty off the middle, a flat obsidian floor (x 30 to 50, z -10 to 10, top
 * at Y 80) with the air over it cleared, kept and put back. The player is put in its place and waits forty ticks in the
 * End (the fight's one scan for a dragon, which removes one it finds with no exit portal, has then been). Every live dragon in the End is removed first (logged: the
 * fight's own, if any), and one dragon is spawned over the floor's middle, put on its perch (SITTING_SCANNING), with no
 * gravity. The player holds a stone sword. Each case is asked on one tick through the leg's own decisions
 * ({@link EndFightLeg#strikeForTest}, {@link EndFightLeg#snapshotForTest}), five ticks after the dragon is spawned, its head
 * in its place and the dragon still on its perch.
 * <ul>
 *   <li>(a) UNSEEN: the player shut in an obsidian box (inside 3 by 3 by 3) at z 16, beside the floor; the fight's bar
 *   shown to it at full. Pass: no strike decision (no walk to the perched head, no strike), and the snapshot does not
 *   count the dragon dead. On main the dragon is read anywhere in the End: a strike decision.</li>
 *   <li>(b) SEEN: the player on the floor at z 8, the dragon in sight. Pass: a strike decision (guard).</li>
 *   <li>(c) GONE: (b)'s scene asked once (the dragon seen), then the dragon removed and the fight's bar shown to it at
 *   nothing. Pass: the snapshot counts the dragon dead (guard, F-22c135h's path).</li>
 * </ul>
 * The bar's players and health are put back, and the staged dragon removed, as each case ends.
 */
public final class NativeDragonSightGameTests implements FabricGameTest {
    static final int UNSEEN = 0, SEEN = 1, GONE = 2;
    static final BlockPos MIDDLE = new BlockPos(40, 80, 0);

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dragonUnseen", tickLimit = 500)
    public void aPerchedDragonOutOfSightIsNotGoneFor(TestContext context) {
        run(context, UNSEEN);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dragonSeen", tickLimit = 500)
    public void aPerchedDragonInSightIsGoneFor(TestContext context) {
        run(context, SEEN);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dragonGone", tickLimit = 500)
    public void aDragonSeenThenGoneWithTheBarAtNothingIsDead(TestContext context) {
        run(context, GONE);
    }

    private static void box(ServerWorld world, BlockPos a, BlockPos b, BlockState state) {
        for (BlockPos cell : BlockPos.iterate(a, b)) world.setBlockState(cell, state);
    }

    private static void run(TestContext context, int kind) {
        String name = kind == UNSEEN ? "UNSEEN" : kind == SEEN ? "SEEN" : "GONE";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        List<String> answers = new ArrayList<>();
        Vec3d[] home = new Vec3d[1];
        EnderDragonEntity[] dragon = new EnderDragonEntity[1];
        float[] percent = {1};
        boolean[] among = {false};
        int[] waited = {0}, settled = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Watcher"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var end = context.getWorld().getServer().getWorld(World.END);
                    context.assertTrue(end != null && end.getEnderDragonFight() != null, "The End and its dragon fight");
                    BlockPos low = MIDDLE.add(-10, -1, -10), high = MIDDLE.add(10, 12, 20);
                    FixtureGround.keep(context, end, low, high);
                    NativeEndGameTests.forceChunks(end, MIDDLE, true);
                    box(end, MIDDLE.add(-10, 0, -10), high, Blocks.AIR.getDefaultState());
                    box(end, MIDDLE.add(-10, -1, -10), MIDDLE.add(10, -1, 10), Blocks.OBSIDIAN.getDefaultState());
                    BlockPos feet = kind == UNSEEN ? MIDDLE.add(0, 0, 16) : MIDDLE.add(0, 0, 8);
                    if (kind == UNSEEN) {
                        box(end, feet.add(-2, -1, -2), feet.add(2, 3, 2), Blocks.OBSIDIAN.getDefaultState());
                        box(end, feet.add(-1, 0, -1), feet.add(1, 2, 1), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    home[0] = player.getPos();
                    player.teleport(end, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().getWorld().getRegistryKey() == World.END, "In the End"))
                // The fight's first look at its world (vanilla's scan for a dragon, once, when a player is first in the End) removes
                // a dragon it finds with no exit portal: forty ticks in the End before one is staged, so the scan has been.
                .createAndAdd(() -> context.assertTrue(++settled[0] >= 40, "Forty ticks in the End before the dragon"))
                .createAndAdd(() -> {
                    var end = f.player().getServerWorld();
                    // STAGED: every live dragon in the End removed, the fight's own included, before one is set on a perch.
                    int removed = 0;
                    for (var other : List.copyOf(end.getAliveEnderDragons())) {
                        other.discard();
                        removed++;
                    }
                    var made = EntityType.ENDER_DRAGON.create(end);
                    context.assertTrue(made != null, "A dragon");
                    made.refreshPositionAndAngles(MIDDLE.getX() + 0.5, MIDDLE.getY(), MIDDLE.getZ() + 0.5, 180, 0);
                    made.setNoGravity(true);
                    made.getPhaseManager().setPhase(PhaseType.SITTING_SCANNING);
                    end.spawnEntity(made);
                    dragon[0] = made;
                    KindredMod.LOGGER.info("Dragon sight fixture {}: {} live dragons removed, one staged on its perch at {}", name, removed,
                            MIDDLE.toShortString());
                })
                // Its parts take their places on its own ticks: five of them before it is asked (the steps above run on one tick).
                .createAndAdd(() -> context.assertTrue(++waited[0] >= 5, "Five ticks for the dragon's parts"))
                .createAndAdd(() -> {
                    var head = NativeDragonAction.part(dragon[0], "head");
                    context.assertTrue(head != null && head.getPos().squaredDistanceTo(dragon[0].getPos()) > 1, "The staged dragon's head in its place");
                    context.assertTrue(dragon[0].isAlive() && NativeDragonAction.perched(dragon[0]), "The staged dragon on its perch");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var body = f.runtime.nativeBodyForTest(f.id);
                    var leg = f.runtime.campaignForTest(f.id).endFightForTest();
                    var bar = ((dev.kindred.fabric.mixin.DragonFightBarAccessor) player.getServerWorld().getEnderDragonFight()).kindred$bossBar();
                    percent[0] = bar.getPercent();
                    among[0] = bar.getPlayers().contains(player);
                    if (kind == UNSEEN) {
                        bar.addPlayer(player);
                        bar.setPercent(1);
                    }
                    var first = leg.snapshotForTest(body);
                    var strike = leg.strikeForTest(body);
                    answers.add(strike.map(PortalRunCampaign.Task::label).orElse("none"));
                    answers.add(String.valueOf(first.dragonKilled()));
                    if (kind == GONE) {
                        dragon[0].discard();
                        bar.addPlayer(player);
                        bar.setPercent(0);
                        answers.add(String.valueOf(leg.snapshotForTest(body).dragonKilled()));
                    }
                    bar.setPercent(percent[0]);
                    if (!among[0]) bar.removePlayer(player);
                    if (dragon[0].isAlive()) dragon[0].discard();
                    KindredMod.LOGGER.info("Dragon sight fixture {}: strike {}, dead {}{}", name, answers.get(0), answers.get(1),
                            kind == GONE ? ", after it is gone with the bar at nothing: dead " + answers.get(2) : "");
                    player.teleport(context.getWorld(), home[0].x, home[0].y, home[0].z, 0, 0);
                    NativeEndGameTests.forceChunks(player.getServer().getWorld(World.END), MIDDLE, false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    switch (kind) {
                        case UNSEEN -> {
                            context.assertTrue(answers.get(0).equals("none"), "UNSEEN: no strike decision for a dragon out of sight: " + answers.get(0));
                            context.assertTrue(answers.get(1).equals("false"), "UNSEEN: the dragon not counted dead");
                        }
                        case SEEN -> context.assertTrue(!answers.get(0).equals("none"), "SEEN: a strike decision for the perched dragon in sight");
                        default -> context.assertTrue(answers.get(2).equals("true"), "GONE: dead, seen and then gone with the bar at nothing: " + answers);
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
