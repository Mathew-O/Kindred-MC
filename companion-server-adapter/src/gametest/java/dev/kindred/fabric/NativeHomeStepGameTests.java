package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: hurt by a blaze, with nothing to eat and one step from its portal, an AI player takes that step.
 *
 * Technical: F-25c6n20. The hurt spell's short walk home asked for the portal's own cell and did not say it means to go in, so that
 * cell cost what any portal's costs a walk not going through it, and a search on open ground gave up before it: on e40's 303, 14,736
 * times in 23 minutes, Sol standing beside its portal.
 *
 * STAGED: {@link NativeBlazeWithdrawGameTests}' crossing, hall, hurt, hunger and blaze, the hall {@value #HALL} east of the portal it
 * came out by. The ground round that portal is Sol's own, recorded at tick 244,060, 33 by 17 by 33, with a plain added on its west, sealed in bedrock. The blaze never shoots. Once it has not seen
 * the player for {@value #GONE} ticks the blaze is taken away and the player is set where Sol stood. Beside: passes in the Overworld again
 * within {@value #WATCH} ticks, alive. Shut, the guard: both faces of the portal walled in bedrock, the player set three to the side; passes
 * when it is refused the walk and is alive in the Nether after {@value #WATCH} ticks. A STAGING ERROR when no step home was given.
 */
public final class NativeHomeStepGameTests implements FabricGameTest {
    static final int GONE = 20, OUT_BY = 400, WATCH = 400, HALL = 96, PLAIN = 75, PLAIN_WIDE = 93;
    /** Sol's ground: its size, the portal's cell in it and where Sol stood. */
    private static final int WIDE = 33, HIGH = 17, FLOOR = 8;
    private static final BlockPos PORTAL = new BlockPos(15, 9, 15);
    private static final double AT_X = 16.0104, AT_Y = 8.875, AT_Z = 16.604;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "homeStep", tickLimit = 3600)
    public void hurtAndUnfedBesideItsPortalItStepsIn(TestContext context) { run(context, "Beside", false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "homeStepShut", tickLimit = 3600)
    public void withItsPortalShutOffItIsRefusedAsBefore(TestContext context) { run(context, "Shut", true); }

    private static void run(TestContext context, String name, boolean shut) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3400);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_goto BLOCKED");
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, arrived = {-1}, unseen = {-1}, beside = {-1};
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
                    c[0] = p[0].add(HALL, 0, 0);
                    BlockPos corner = p[0].subtract(PORTAL), hall = c[0];
                    FixtureGround.keep(context, nether, corner.add(-PLAIN - 1, -1, -(PLAIN_WIDE - WIDE) / 2 - 1), hall.add(17, 10, PLAIN_WIDE - 15 - (PLAIN_WIDE - WIDE) / 2));
                    NativeBlazeWithdrawGameTests.hall(nether, hall, true);
                    ground(nether, corner, true);
                    plain(nether, corner, true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    FixtureGround.whenDone(context, () -> {
                        NativeBlazeWithdrawGameTests.hall(nether, hall, false);
                        ground(nether, corner, false);
                        plain(nether, corner, false);
                    });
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
                    if (context.getTick() - arrived[0] < NativeBlazeWithdrawGameTests.SETTLE) throw new GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out by its portal: at " + player.getBlockPos() + ", the portal at " + p[0]);
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(NativeBlazeWithdrawGameTests.HURT);
                    player.getHungerManager().setFoodLevel(NativeBlazeWithdrawGameTests.FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    ground(nether, p[0].subtract(PORTAL), true); // Its portal on Sol's ground, in the place of the one it came out by.
                    if (shut) for (BlockPos at : BlockPos.iterate(p[0].add(0, 0, -1), p[0].add(1, 2, 1))) {
                        if (at.getZ() != p[0].getZ()) nether.setBlockState(at, Blocks.BEDROCK.getDefaultState());
                    }
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(c[0].getX() + 0.5 + NativeBlazeWithdrawGameTests.OFF, c[0].getY() + 3, c[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    mob.setAiDisabled(true); // STAGED: seen, and never shoots.
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long now = context.getTick();
                        boolean dead = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        boolean home = !dead && player.getServerWorld().getRegistryKey() == World.OVERWORLD;
                        long asked = lines.stream().filter(l -> l.startsWith(name + " goal at ") && l.contains(PortalRunCampaign.HOME_FOR_FOOD)).count();
                        long refused = lines.stream().filter(l -> l.startsWith(name + " native_goto BLOCKED") && l.contains(PortalRunCampaign.HOME_FOR_FOOD)).count();
                        String failure = null;
                        if (beside[0] < 0) {
                            if (dead) failure = "STAGING ERROR: died in the blaze's sight";
                            else if (NativeBlazeWithdrawGameTests.seen(blaze[0], player)) unseen[0] = -1;
                            else if (unseen[0] < 0) unseen[0] = now;
                            else if (now - unseen[0] >= GONE) {
                                blaze[0].discard();
                                BlockPos corner = p[0].subtract(PORTAL);
                                player.refreshPositionAndAngles(corner.getX() + AT_X - (shut ? 3 : 0), corner.getY() + AT_Y, corner.getZ() + AT_Z, -84.5f, 18);
                                player.fallDistance = 0;
                                lines.clear();
                                beside[0] = now;
                            }
                            if (failure == null && beside[0] < 0 && now - set[0] >= OUT_BY) failure = "STAGING ERROR: not out of the blaze's sight in " + OUT_BY + " ticks";
                        } else {
                            boolean over = now - beside[0] >= WATCH;
                            if (dead) failure = "Died beside its portal";
                            else if (home) failure = shut ? "Through a portal that was shut off" : "";
                            else if (over && asked == 0) failure = "STAGING ERROR: no step home given";
                            else if (over) failure = !shut ? "Not through in " + WATCH + " ticks" : refused > 0 ? "" : "Never refused";
                        }
                        if (failure == null) throw new GameTestException("Watching: " + (now - set[0]));
                        String told = String.format(java.util.Locale.ROOT, "%s: %d ticks after, %d refused, health %.1f, in %s", name, beside[0] < 0 ? -1 : now - beside[0], refused,
                                player.getHealth(), player.getServerWorld().getRegistryKey().getValue().getPath());
                        KindredMod.LOGGER.info("Home-step fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at "))
                                .map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList()));
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The ground there ran on past what was recorded, and in a closed box of 33 the search came to the portal: so a plain of netherrack,
     * {@value #PLAIN} by {@value #PLAIN_WIDE}, runs west from Sol's at the level Sol stood on, bedrock round it.
     */
    private static void plain(ServerWorld world, BlockPos corner, boolean build) {
        int side = (PLAIN_WIDE - WIDE) / 2;
        BlockPos from = corner.add(-PLAIN - 1, FLOOR - 1, -side - 1), to = corner.add(-1, HIGH, WIDE + side);
        for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) world.setChunkForced(x, z, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(from, to)) {
            boolean open = at.getX() == to.getX() && at.getZ() >= corner.getZ() && at.getZ() < corner.getZ() + WIDE;
            boolean shell = at.getX() == from.getX() || at.getX() == to.getX() && !open || at.getY() == from.getY() || at.getY() == to.getY() || at.getZ() == from.getZ() || at.getZ() == to.getZ();
            world.setBlockState(at, shell ? Blocks.BEDROCK.getDefaultState() : at.getY() == corner.getY() + FLOOR ? Blocks.NETHERRACK.getDefaultState() : Blocks.AIR.getDefaultState(),
                    Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
    }

    /** Sol's ground with its low corner at {@code corner}, sealed in bedrock one round; with {@code build} false its chunks are let go. */
    private static void ground(ServerWorld world, BlockPos corner, boolean build) {
        BlockPos from = corner.add(-1, -1, -1), to = corner.add(WIDE, HIGH, WIDE);
        for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) world.setChunkForced(x, z, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(from, to)) {
            boolean shell = at.getX() == from.getX() && !(at.getY() > corner.getY() + FLOOR && at.getY() < to.getY() && at.getZ() > from.getZ() && at.getZ() < to.getZ()) || at.getX() == to.getX() || at.getY() == from.getY() || at.getY() == to.getY() || at.getZ() == from.getZ() || at.getZ() == to.getZ();
            world.setBlockState(at, shell ? Blocks.BEDROCK.getDefaultState() : Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
        try (var in = new java.util.zip.GZIPInputStream(NativeHomeStepGameTests.class.getResourceAsStream("/fixtures/e40-303-portal-step.snbt.gz"))) {
            var template = new StructureTemplate();
            template.readNbt(world.getRegistryManager().getWrapperOrThrow(RegistryKeys.BLOCK),
                    NbtHelper.fromNbtProviderString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)));
            template.place(world, corner, corner, new StructurePlacementData().setUpdateNeighbors(false).setIgnoreEntities(true), world.getRandom(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        } catch (java.io.IOException | com.mojang.brigadier.exceptions.CommandSyntaxException unreadable) {
            throw new AssertionError("Sol's ground could not be read", unreadable);
        }
    }
}
