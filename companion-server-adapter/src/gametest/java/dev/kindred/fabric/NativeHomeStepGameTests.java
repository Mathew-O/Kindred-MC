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
 * came out by. The ground round that portal is Sol's own, recorded at tick 244,060, 33 by 17 by 33, turned a quarter, with a plain added on its west, sealed in bedrock. The blaze never shoots. Once it has not seen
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
        BlockPos[] kept = {null};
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
                    BlockPos portal = p[0], hall = c[0];
                    FixtureGround.keep(context, nether, portal.add(-PLAIN_WIDE / 2 - 2, -PORTAL.getY() - 1, -PLAIN - PORTAL.getX() - 1), hall.add(17, 10, WIDE - PORTAL.getX()));
                    NativeBlazeWithdrawGameTests.hall(nether, hall, true);
                    ground(nether, portal, true);
                    plain(nether, portal, true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    FixtureGround.whenDone(context, () -> {
                        NativeBlazeWithdrawGameTests.hall(nether, hall, false);
                        ground(nether, portal, false);
                        plain(nether, portal, false);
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
                    ground(nether, p[0], true); // Its portal on Sol's ground, in the place of the one it came out by.
                    if (shut) for (BlockPos at : BlockPos.iterate(p[0].add(-1, 0, 0), p[0].add(1, 2, 1))) {
                        if (at.getX() != p[0].getX()) nether.setBlockState(at, Blocks.BEDROCK.getDefaultState());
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
                                player.refreshPositionAndAngles(p[0].getX() + PORTAL.getZ() + 1 - AT_Z, p[0].getY() - PORTAL.getY() + AT_Y,
                                        p[0].getZ() - PORTAL.getX() + AT_X - (shut ? 3 : 0), 5.5f, 18);
                                player.fallDistance = 0;
                                lines.clear();
                                kept[0] = f.runtime.campaignForTest(f.id).stronghold().netherPortal(player);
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
                        KindredMod.LOGGER.info("Home-step fixture: {}: {}, its way home the portal's cell {}", failure.isEmpty() ? "AS MEANT" : failure, told, kept[0] == null ? "?" : kept[0].getZ() - p[0].getZ());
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
     * Sol's cell {@code x, y, z} in the stage: a quarter turned about the portal, so that both cells of the portal it came out by, which stands
     * north and south, are the portal's own here too. It keeps either as its way home, and laid as recorded one of the two was no portal.
     */
    private static BlockPos turned(BlockPos portal, int x, int y, int z) {
        return portal.add(PORTAL.getZ() - z, y - PORTAL.getY(), x - PORTAL.getX());
    }

    private static void force(ServerWorld world, BlockPos a, BlockPos b, boolean build) {
        for (int x = Math.min(a.getX(), b.getX()) >> 4; x <= Math.max(a.getX(), b.getX()) >> 4; x++)
            for (int z = Math.min(a.getZ(), b.getZ()) >> 4; z <= Math.max(a.getZ(), b.getZ()) >> 4; z++) world.setChunkForced(x, z, build);
    }

    /**
     * The ground there ran on past what was recorded, and in a closed box of 33 the search came to the portal: so a plain of netherrack,
     * {@value #PLAIN} by {@value #PLAIN_WIDE}, runs on from Sol's western side at the level Sol stood on, bedrock round it.
     */
    private static void plain(ServerWorld world, BlockPos portal, boolean build) {
        int side = (PLAIN_WIDE - WIDE) / 2;
        force(world, turned(portal, -PLAIN - 1, 0, -side - 1), turned(portal, -1, 0, WIDE + side), build);
        if (!build) return;
        for (int x = -PLAIN - 1; x <= -1; x++) for (int y = FLOOR - 1; y <= HIGH; y++) for (int z = -side - 1; z <= WIDE + side; z++) {
            boolean open = x == -1 && z >= 0 && z < WIDE;
            boolean shell = x == -PLAIN - 1 || x == -1 && !open || y == FLOOR - 1 || y == HIGH || z == -side - 1 || z == WIDE + side;
            world.setBlockState(turned(portal, x, y, z), shell ? Blocks.BEDROCK.getDefaultState() : y == FLOOR ? Blocks.NETHERRACK.getDefaultState() : Blocks.AIR.getDefaultState(),
                    Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
    }

    /** Sol's ground turned about {@code portal}, sealed in bedrock one round but for the plain's side; with {@code build} false its chunks are let go. */
    private static void ground(ServerWorld world, BlockPos portal, boolean build) {
        force(world, turned(portal, -1, 0, -1), turned(portal, WIDE, 0, WIDE), build);
        if (!build) return;
        for (int x = -1; x <= WIDE; x++) for (int y = -1; y <= HIGH; y++) for (int z = -1; z <= WIDE; z++) {
            boolean open = x == -1 && y > FLOOR && y < HIGH && z >= 0 && z < WIDE;
            boolean shell = !open && (x == -1 || x == WIDE || y == -1 || y == HIGH || z == -1 || z == WIDE);
            if (x == -1 && y == FLOOR && z >= 0 && z < WIDE) continue; // The plain's edge.
            world.setBlockState(turned(portal, x, y, z), shell ? Blocks.BEDROCK.getDefaultState() : Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
        try (var in = new java.util.zip.GZIPInputStream(NativeHomeStepGameTests.class.getResourceAsStream("/fixtures/e40-303-portal-step.snbt.gz"))) {
            var template = new StructureTemplate();
            template.readNbt(world.getRegistryManager().getWrapperOrThrow(RegistryKeys.BLOCK),
                    NbtHelper.fromNbtProviderString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)));
            BlockPos corner = turned(portal, 0, 0, 0);
            template.place(world, corner, corner, new StructurePlacementData().setRotation(net.minecraft.util.BlockRotation.CLOCKWISE_90).setUpdateNeighbors(false)
                    .setIgnoreEntities(true), world.getRandom(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            for (int z = 0; z <= 1; z++) if (!world.getBlockState(portal.add(0, 0, z)).isOf(Blocks.NETHER_PORTAL)) throw new AssertionError("STAGING ERROR: no portal at its own cell " + z);
        } catch (java.io.IOException | com.mojang.brigadier.exceptions.CommandSyntaxException unreadable) {
            throw new AssertionError("Sol's ground could not be read", unreadable);
        }
    }
}
