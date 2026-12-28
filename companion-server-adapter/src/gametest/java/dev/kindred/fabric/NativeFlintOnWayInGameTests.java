package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Flint that falls out of the gravel on the last blocks into a lit portal (F-25c6k24e).
 *
 * In plain terms: a player digging its way into its portal goes on into it, rather than stopping for each piece of flint its digging throws out.
 *
 * Technical: the ground of {@link NativeWayInGameTests}, whose four red plays all came down at the foot (-4, 1, 5) from the portal. STAGED: the
 * player in a cell cut for it 8 over the portal, from where its own stairs end at that foot; and what its gravel gives, chance in the game, is
 * set by hand: the first {@value #PIECES} drops at the turn before the portal are flint, as in those plays, every other one is gravel. Its way
 * and its digging are its own. Judged by the ticks from that foot to the tick it is through. The guard: all its gravel gives is gravel, and at
 * drop {@value #PIECES} at the turn the portal goes out and {@value #PIECES} pieces lie behind it, where its way doesn't go: it picks them up. So it
 * does where the portal is out from the time it comes to its level, the pieces on its own stairs, four up.
 */
public final class NativeFlintOnWayInGameTests implements FabricGameTest {
    private static final int IN_WITHIN = 600, WATCH = 4000, WIDER = 16, PIECES = 3, PICKED_WITHIN = 400, UNLIT_WITHIN = 60;
    private static final String BOX = "/fixtures/e40c12-20261030-way-in";
    private static final BlockPos FOOT = new BlockPos(-4, 1, 5), START = new BlockPos(-7, 8, 1);

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "flintWayIn", tickLimit = WATCH + 200)
    public void onItsWayIntoItsLitPortalItGoesOnPastFlint(TestContext context) { run(context, "Flintpast", Integer.MAX_VALUE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "flintWayOut", tickLimit = WATCH + 200)
    public void withItsPortalOutItPicksTheFlintUp(TestContext context) { run(context, "Flintkept", PIECES); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "flintUnlit", tickLimit = WATCH + 200)
    public void withItsPortalUnlitItPicksTheFlintUp(TestContext context) { run(context, "Flintdark", 0); }

    /** {@code outAt}: at which drop at the turn the portal goes out; 0 as it comes to its level, {@code MAX_VALUE} never. */
    private static void run(TestContext context, String name, int outAt) {
        boolean lit = outAt == Integer.MAX_VALUE;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        BlockPos[] portal = new BlockPos[1], foot = new BlockPos[1], behind = new BlockPos[1];
        int[] ticks = new int[1], level = {-1}, flintTicks = new int[1], out = {-1}, had = new int[1], turned = new int[1];
        Set<UUID> seen = new HashSet<>(), pieces = new HashSet<>();
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    BlockPos shift = new BlockPos((p.getX() >> 4 << 4) + 4000 - NativeDeepWalkGameTests.X0, 0, (p.getZ() >> 4 << 4) + 137);
                    NativeDeepWalkGameTests.layCave(context, shift, BOX, WIDER);
                    portal[0] = NativeDeepWalkGameTests.PORTAL.add(shift);
                    BlockPos at = portal[0].add(START), frame = portal[0].west().down();
                    for (BlockPos cell : new BlockPos[] {at, at.up()}) context.getWorld().setBlockState(cell, Blocks.AIR.getDefaultState());
                    NativeDeepWalkGameTests.stand(context, f, at, new PortalRunCampaign.PortalSite(frame, Direction.EAST, Direction.NORTH, frame.east().south()));
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Not there by the watch's end: " + trace);
                    var world = context.getWorld();
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos at = player.getBlockPos().subtract(portal[0]);
                    String doing = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    ticks[0]++;
                    // What the laying of the ground shook loose is no part of its digging.
                    if (level[0] < 0) for (ItemEntity drop : world.getEntitiesByClass(ItemEntity.class, new Box(portal[0]).expand(16), d -> d.getStack().isOf(Items.GRAVEL) || d.getStack().isOf(Items.FLINT))) drop.discard();
                    if (level[0] < 0 && !through && at.getY() == 5) behind[0] = at;
                    if (level[0] < 0 && !through && at.getY() <= 1) {
                        level[0] = ticks[0];
                        foot[0] = at;
                        had[0] = player.getInventory().count(Items.FLINT);
                    }
                    if (level[0] >= 0 && !through) {
                        if (doing.contains("Pick up flint")) flintTicks[0]++;
                        // What its gravel gives, set by hand: each drop once, in the tick it is there.
                        for (ItemEntity drop : world.getEntitiesByClass(ItemEntity.class, new Box(portal[0]).expand(8), d -> d.getStack().isOf(Items.GRAVEL) || d.getStack().isOf(Items.FLINT))) {
                            if (!seen.add(drop.getUuid())) continue;
                            BlockPos lies = drop.getBlockPos().subtract(portal[0]);
                            boolean piece = lies.getX() >= -1 && turned[0]++ < PIECES && lit;
                            drop.setStack(new ItemStack(piece ? Items.FLINT : Items.GRAVEL));
                            if (piece) {
                                pieces.add(drop.getUuid());
                                trace.append(ticks[0] - level[0]).append(": flint at ").append(lies.toShortString()).append("; ");
                            }
                        }
                        if (out[0] < 0 && turned[0] >= outAt) {
                            out[0] = ticks[0];
                            BlockPos lie = outAt == 0 ? behind[0] : FOOT.add(0, 1, -1);
                            for (int i = 0; i < PIECES; i++) {
                                var piece = new ItemEntity(world, portal[0].getX() + lie.getX() + .5, portal[0].getY() + lie.getY(), portal[0].getZ() + lie.getZ() + .3 + .2 * i,
                                        new ItemStack(Items.FLINT), 0, 0, 0);
                                seen.add(piece.getUuid());
                                pieces.add(piece.getUuid());
                                world.spawnEntity(piece);
                            }
                            for (BlockPos cell : BlockPos.iterate(portal[0].add(-1, -1, -1), portal[0].add(2, 3, 1)))
                                if (world.getBlockState(cell).isOf(Blocks.NETHER_PORTAL)) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                        }
                    }
                    if (level[0] >= 0 && (ticks[0] - level[0]) % 100 == 0 && trace.length() < 3000) trace.append(ticks[0] - level[0]).append(": ").append(at.toShortString()).append(' ').append(doing).append("; ");
                    int has = player.getInventory().count(Items.FLINT) - had[0];
                    if (lit) context.assertTrue(through && level[0] >= 0, "Into the portal: " + trace);
                    else context.assertTrue(out[0] >= 0 && has >= PIECES, "Its flint picked up, " + has + " held: " + trace);
                })
                .createAndAdd(() -> KindredMod.LOGGER.info("FLINTWAY {} foot {} ticks {} flint steps {} pieces {} held {} portal out at {}: {}", name, foot[0].toShortString(), ticks[0] - level[0],
                        flintTicks[0], pieces.size(), f.player().getInventory().count(Items.FLINT) - had[0], out[0] < 0 ? "-" : (out[0] - level[0]) + ", picked up after " + (ticks[0] - out[0]), trace))
                .createAndAdd(() -> {
                    context.assertTrue(foot[0].equals(FOOT) && pieces.size() == PIECES, "Staged: down at " + foot[0].toShortString() + ", " + pieces.size() + " pieces");
                    if (lit) context.assertTrue(ticks[0] - level[0] <= IN_WITHIN, "In within " + IN_WITHIN + " ticks of coming to its level: " + (ticks[0] - level[0]) + "; " + trace);
                    else context.assertTrue(ticks[0] - out[0] <= (outAt == 0 ? UNLIT_WITHIN : PICKED_WITHIN), "Picked up within " + (outAt == 0 ? UNLIT_WITHIN : PICKED_WITHIN) + " ticks: " + (ticks[0] - out[0]) + "; " + trace);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
