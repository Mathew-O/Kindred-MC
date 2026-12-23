package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: hurt by a blaze with nothing to eat, far along a fortress, an AI player walks all the way home to its
 * portal, in stages, rather than stand asking for a walk too long to be given.
 *
 * Technical: F-25c6i7. The hurt spell's walk home asked for its portal in one walk, and a walk over 160 off is refused at its
 * start: on e40c13's 303, 24,802 times, Echo at 173 to 175 off and Sol at 331 to 354.
 *
 * STAGED: {@link NativeBlazeWithdrawGameTests}' crossing, hall, passage, hurt, hunger and blaze; but its portal is not in the
 * passage's north arm: a level corridor {@value #WIDE} wide runs west from there, and the portal it came out by stands lit
 * near its far end: {@value #ECHO} west of the hall's middle, so about 174 from where it gets out of the blaze's sight, as Echo
 * was; or {@value #SOL}, about 331, as Sol was. {@value #SETTLE} ticks after it comes out there it is set in the hall. Once the blaze has not seen it for {@value #GONE}
 * ticks the blaze is taken away, so what is judged is the walk and not the chase.
 *
 * Passes when it is in the Overworld again within {@value #WATCH} ticks of that. Fails when it is not, or dies; and, once a step
 * home has been given, when it dies in the blaze's sight or is not out of it in {@value #OUT_BY} ticks: refused its walk home, it
 * stands where it was hurt. A STAGING ERROR when either comes with no step home given, or it is first hidden under 161 off. Bar: main fails at least 7 of 10, the
 * branch passes at least 19 of 20.
 */
public final class NativeHomeFarGameTests implements FabricGameTest {
    static final int HURT = 5, FOOD = 16, OFF = 10, SETTLE = 10, GONE = 20, OUT_BY = 400, WATCH = 2400;
    /** The portal from the hall's middle, and the corridor: how far it runs past the portal, its width and its height. */
    static final int ECHO = 190, SOL = 347, PAST = 4, WIDE = 7, HIGH = 5;
    /** Where the corridor leaves the withdraw's hall: that hall's west shell, and the north arm's far end. */
    private static final int HALL_WEST = 18, PORTAL_Z = -7;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "homeFar", tickLimit = WATCH + 2400)
    public void hurtAndUnfedFarFromItsPortalItWalksAllTheWayHome(TestContext context) {
        run(context, "Farhome", ECHO);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "homeFarther", tickLimit = WATCH + 2400)
    public void hurtAndUnfedTwiceAsFarItWalksAllTheWayHomeToo(TestContext context) {
        run(context, "Fartherhome", SOL);
    }

    private static void run(TestContext context, String name, int far) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 2000);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, arrived = {-1}, unseen = {-1}, gone = {-1};
        double[] from = {0}, nearest = {Double.MAX_VALUE};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    c[0] = p[0].add(far, 0, -PORTAL_Z);
                    FixtureGround.keep(context, nether, c[0].add(-far - PAST - 1, -4, -10), c[0].add(17, 10, 10));
                    build(nether, c[0], far, true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> build(nether, built, far, false));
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
                    if (context.getTick() - arrived[0] < SETTLE) throw new GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the corridor: at " + player.getBlockPos() + ", the portal at " + p[0]);
                    build(nether, c[0], far, true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(c[0].getX() + 0.5 + OFF, c[0].getY() + 3, c[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long now = context.getTick(), t = now - set[0];
                        boolean dead = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        boolean home = !dead && player.getServerWorld().getRegistryKey() == World.OVERWORLD;
                        double off = home || dead ? 0 : Math.sqrt(player.getBlockPos().getSquaredDistance(p[0]));
                        String failure = null;
                        if (gone[0] < 0) {
                            boolean asked = lines.stream().anyMatch(l -> l.startsWith(name + " goal at ") && l.contains("Back through the portal for food"));
                            String fault = asked ? "" : "STAGING ERROR: no step home given; ";
                            // STAGED: out of its sight a second, the blaze is taken away.
                            if (dead) failure = fault + "Died in the blaze's sight, not on its way home";
                            else if (NativeBlazeWithdrawGameTests.seen(blaze[0], player)) unseen[0] = -1;
                            else if (unseen[0] < 0) unseen[0] = now;
                            else if (now - unseen[0] >= GONE) {
                                blaze[0].discard();
                                gone[0] = now;
                                from[0] = off;
                                if (off <= 160) failure = "STAGING ERROR: its walk home begins " + Math.round(off) + " off";
                            }
                            if (failure == null && gone[0] < 0 && t >= OUT_BY) failure = fault + "Not out of the blaze's sight in " + OUT_BY + " ticks";
                        } else {
                            if (!home && !dead) nearest[0] = Math.min(nearest[0], off);
                            if (home) failure = "";
                            else if (dead) failure = "Died on its way home";
                            else if (now - gone[0] >= WATCH) failure = "Not home in " + WATCH + " ticks";
                        }
                        if (failure == null) throw new GameTestException("Watching: " + t);
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String counts = String.format(java.util.Locale.ROOT, "%s: from %.0f off, %d ticks after; nearest %.0f; health %.1f; in %s", name, from[0],
                                gone[0] < 0 ? -1 : now - gone[0], home ? 0.0 : nearest[0] == Double.MAX_VALUE ? -1 : nearest[0], player.getHealth(),
                                player.getServerWorld().getRegistryKey().getValue().getPath());
                        KindredMod.LOGGER.info("Home-far fixture: {}: {}; its steps: {}", failure.isEmpty() ? "HOME" : failure, counts, GameTestMessages.cap(steps));
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; " + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The withdraw's hall round {@code c}, and the corridor west from its passage's north arm (STAGED, in the Nether): bricks
     * for its floor, air over it, sealed in bedrock one round. With {@code build} false the chunks are let go.
     */
    private static void build(ServerWorld world, BlockPos c, int far, boolean build) {
        NativeBlazeWithdrawGameTests.hall(world, c, build);
        int west = -far - PAST - 1, z0 = PORTAL_Z - WIDE / 2, z1 = PORTAL_Z + WIDE / 2;
        for (int cx = (c.getX() + west) >> 4; cx <= (c.getX() - HALL_WEST) >> 4; cx++)
            for (int cz = (c.getZ() + z0 - 1) >> 4; cz <= (c.getZ() + z1 + 1) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(c.add(west, -4, z0), c.add(-HALL_WEST - 1, HIGH, z1))) {
            int dx = at.getX() - c.getX(), dy = at.getY() - c.getY(), dz = at.getZ() - c.getZ();
            boolean shell = dx == west || dz == z0 || dz == z1 || dy == -4 || dy == HIGH;
            world.setBlockState(at, shell ? Blocks.BEDROCK.getDefaultState() : dy < 0 ? Blocks.NETHER_BRICKS.getDefaultState() : Blocks.AIR.getDefaultState());
        }
        // The doorway from the north arm's far end, through the hall's west side.
        for (BlockPos at : BlockPos.iterate(c.add(-HALL_WEST, 0, PORTAL_Z - 1), c.add(-HALL_WEST + 1, 2, PORTAL_Z))) world.setBlockState(at, Blocks.AIR.getDefaultState());
    }
}
