package dev.kindred.fabric;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: an AI player up on its own pillar with a hoglin after it below strikes it from up there with whatever
 * hits hardest in its hotbar, a pickaxe if it has no sword; and up three or more, it takes its own blocks from under its
 * feet one at a time down to two above the hoglin, then strikes. It no longer waits up there half an hour, gives up, and
 * goes up again for the same hoglin.
 *
 * <p>Technical: F-25c6p9 commit 2, part 1, as the lead restated it on 2026-12-27 after the read of the forty "treed spell
 * given up" lines of e40c16 (A, B) and e40c17: 110 treed spells, 74 minutes, a blow from above in three. Of the forty
 * give-ups, 11 were e40c16 B's 505 Sol 2.0 above a hoglin 1.2 to 1.6 across with three stone pickaxes in its hotbar and
 * "armed no" (no sword or axe), and 20 were players 3.0 above one 1.2 to 2.3 across, armed, one block too high for the arm.
 * Criteria, committed before any counted run (the lead's):
 * <ul>
 *   <li><b>PICKS</b> (e40c16 B 505 {@code Sol-97640}) and <b>HIGH</b> (e40c16 B 505 {@code Sol-279760}, at 11, 47, 9, 3.0
 *   above the hoglin, armed): the hoglin that holds it up is dead, and the player alive and off its pillar, within
 *   {@value #WITHIN} ticks of the scene's start. Main red in at least 14 of 20, 40 of 40 with the change.</li>
 *   <li>Guards, 40 each, on flat ground: <b>STEP</b> (3.0 above, ground beside the pillar one higher: no block of its pillar
 *   taken, alive, never hurt by the hoglin, to {@value #STEP_WINDOW} ticks, inside the treed wait); <b>SWORD</b> (2.0 above with a stone sword, the hoglin within the arm's reach:
 *   killed with the sword from above, never hurt, as on main); <b>LOW</b> (on the ground with the hoglin after it from 6
 *   across: up out of its reach, as on main).</li>
 *   <li><b>HAND</b> (cobblestone and bread only, 2.0 above): told, no bar.</li>
 * </ul>
 * STAGED in every case: the player's own pillar put in its memory as its own pillar-up would have left it (in PICKS and
 * HIGH, its three blocks as the game's console shows it set them, added to the kept replay's memory; main drops the
 * entry as not known, and has no use for it). The flat guards hold the hoglin's AI so it stays where it is put (said so: a
 * hoglin's own wandering would make the distances a matter of chance). PICKS and HIGH hold the nearest hoglin likewise,
 * after the player, where the scene has it, as the game's lines give it (the same place spell after spell); any other is
 * left free. Staging amended after the criteria and before any counted run, the criteria unchanged: in a first play the
 * free hoglin wandered off.
 */
public final class NativeTreedStrikeGameTests implements FabricGameTest {
    /** PICKS and HIGH: the hoglin dead and the player off its pillar within this many ticks of the scene's start. */
    static final int WITHIN = 3000;
    /**
     * STEP is judged while its spell holds, before the treed wait's give-up at {@code TREED_GIVE_UP} (1,800): once given up,
     * the player goes on with its work, on main too, and one first play on main broke its pillar's block 336 ticks after.
     */
    static final int STEP_WINDOW = 1700;

    @GameTest(templateName = "kindred_gametest:f25c6p9/sol-97640", batchId = "treedStrikePicks", tickLimit = 4300)
    public void treedAboveAHoglinWithOnlyPickaxesItStrikesItDeadWithOneAndComesDown(TestContext context) {
        replay(context, "PICKS", "data/kindred_gametest/gametest/f25c6p9/sol-97640.json", "f25c6p9-sol-97640");
    }

    @GameTest(templateName = "kindred_gametest:f25c6p9/sol-279760", batchId = "treedStrikeHigh", tickLimit = 4300)
    public void treedThreeAboveAHoglinItTakesItsOwnBlockDownAStepStrikesItDeadAndComesDown(TestContext context) {
        replay(context, "HIGH", "data/kindred_gametest/gametest/f25c6p9/sol-279760.json", "f25c6p9-sol-279760");
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "treedStrikeStep", tickLimit = 3000)
    public void threeAboveWithGroundBesideItsPillarOneHigherItTakesNoBlock(TestContext context) {
        flat(context, Ground.STEP);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "treedStrikeSword", tickLimit = 3000)
    public void twoAboveWithASwordItStrikesWithTheSwordAsBefore(TestContext context) {
        flat(context, Ground.SWORD);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "treedStrikeLow", tickLimit = 3000)
    public void onTheGroundWithAHoglinAfterItItGoesUpOutOfItsReachAsBefore(TestContext context) {
        flat(context, Ground.LOW);
    }

    /**
     * FREE, told only (the lead's, before the change's count): SWORD's ground and kit with the hoglin's AI free. Is the player
     * ever hurt while it stands on its pillar, 2.0 above? Once or more and the whole step down is wrong.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "treedStrikeFree", tickLimit = 3000)
    public void twoAboveWithASwordAndTheHoglinFreeWhetherItIsHurtOnItsPillarIsTold(TestContext context) {
        flat(context, Ground.FREE);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "treedStrikeHand", tickLimit = 3000)
    public void twoAboveWithNothingButBlocksAndFoodWhatItDoesIsTold(TestContext context) {
        flat(context, Ground.HAND);
    }

    /** The flat cases. */
    enum Ground { STEP, SWORD, LOW, HAND, FREE }

    // Watched once for the whole suite: players hurt by a hoglin; and for a hoglin a player killed, the player, how far
    // above it stood (feet to feet) and what it held.
    private static final java.util.Set<String> HURT_BY_HOGLIN = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final java.util.Map<java.util.UUID, String> KILLED = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.atomic.AtomicBoolean WATCHING = new java.util.concurrent.atomic.AtomicBoolean();

    private static void watch() {
        if (!WATCHING.compareAndSet(false, true)) return;
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof ServerPlayerEntity player && source.getAttacker() instanceof HoglinEntity) HURT_BY_HOGLIN.add(player.getName().getString());
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof HoglinEntity && source.getAttacker() instanceof ServerPlayerEntity player) {
                KILLED.put(entity.getUuid(), player.getName().getString() + " from " + String.format(Locale.ROOT, "%.2f", player.getY() - entity.getY())
                        + " above with " + Registries.ITEM.getId(player.getMainHandStack().getItem()).getPath());
            }
        });
    }

    private static List<String> lines(TestContext context, String name) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("treedStrike" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " treed spell") || line.startsWith(name + " F-25c6p9") || line.startsWith(name + " F-25c6p14")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }

    private static String spells(List<String> lines) {
        long started = lines.stream().filter(l -> l.contains(" treed spell at ") && !l.contains(" still on after ")).count();
        long givenUp = lines.stream().filter(l -> l.contains(" treed spell given up ")).count();
        long ours = lines.stream().filter(l -> l.contains(" F-25c6p9")).count();
        return started + " spell(s), " + givenUp + " given up, " + ours + " F-25c6p9 line(s)";
    }

    /**
     * The held hoglin's place from the player's, as each kept moment has them: PICKS {@code Sol-97640}, the hoglin at
     * (16.21, 6.0, 17.77) less Sol at (16.45, 8.0, 16.51); HIGH {@code Sol-279760}, (17.96, 5.0, 17.08) less (16.40, 8.0, 16.50).
     */
    private static final java.util.Map<String, double[]> HOGLIN_FROM = java.util.Map.of(
            "PICKS", new double[] {16.20963720361012 - 16.450531152688523, -2.0, 17.766282030019056 - 16.514153214239442},
            "HIGH", new double[] {17.955200297118566 - 16.40481028679345, -3.0, 17.075017541186398 - 16.5016233779202});

    /** PICKS, HIGH: the game's own moment, played again by the replay harness. */
    private static void replay(TestContext context, String label, String path, String scene) {
        watch();
        JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath(path)).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException(label + ": the kept moment could not be read", unreadable);
        }
        HoglinEntity[] hoglin = {null};
        long[] start = {-1};
        double[] pillar = new double[3];
        String[] verdict = {null}, left = {null};
        List<String>[] said = new List[] {null};
        ReplayGameTests.play(context, replay, scene, 1, replay.get("ticks").getAsInt(), body -> {
            said[0] = lines(context, body.getName().getString());
            var hoglins = body.getServerWorld().getEntitiesByClass(HoglinEntity.class, body.getBoundingBox().expand(8), HoglinEntity::isAlive);
            if (hoglins.isEmpty()) throw new net.minecraft.test.GameTestException(label + ": no hoglin in the scene");
            hoglins.sort(java.util.Comparator.comparingDouble(body::squaredDistanceTo));
            hoglin[0] = hoglins.getFirst();
            hoglin[0].setImmuneToZombification(true);
            // STAGED: the nearest held where it stands and after the player, as the game's lines give it (after it, the same
            // place across 20 spells in PICKS and 9 in HIGH); a scene's mob starts with no target, and a free one wandered
            // off 139 ticks into a first play, leaving nothing to strike. Any other hoglin in the scene is left free.
            hoglin[0].setAiDisabled(true);
            // Where it stood in the game, from the player's recorded spot (the body stands on it now), as F-25c6p14's REAL:
            // the scene's own placement of the body varies a little, and in a first count with the change put the hoglin
            // from 1.75 to 2.61 across, past the rule's 2.5, where the game's line says 1.7.
            double[] from = HOGLIN_FROM.get(label);
            hoglin[0].refreshPositionAndAngles(body.getX() + from[0], body.getY() + from[1], body.getZ() + from[2], hoglin[0].getYaw(), hoglin[0].getPitch());
            hoglin[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, body);
            start[0] = body.getServerWorld().getTime();
            pillar[0] = Math.floor(body.getX()) + 0.5;
            pillar[1] = body.getY();
            pillar[2] = Math.floor(body.getZ()) + 0.5;
            KindredMod.LOGGER.info("F-25c6p9 fixture {}: {} at {}, its hoglin at {} ({} across, {} below), {} hoglin(s) in 8, health {}, hotbar {}", label,
                    body.getName().getString(), body.getPos(), hoglin[0].getPos(), across(body, hoglin[0]),
                    String.format(Locale.ROOT, "%.2f", body.getY() - hoglin[0].getY()), hoglins.size(), body.getHealth(), hotbar(body));
        }, body -> {
            if (verdict[0] != null) return verdict[0];
            String name = body.getName().getString();
            long now = body.getServerWorld().getTime() - start[0];
            if (!body.isAlive()) return verdict[0] = tell(label, name, now, "died", said[0], body, left[0]);
            boolean off = Math.hypot(body.getX() - pillar[0], body.getZ() - pillar[2]) >= 1.0 && body.isOnGround();
            // Told, not judged (the lead's): as it first leaves its pillar, any other hoglin in sight, and how far.
            if (left[0] == null && Math.hypot(body.getX() - pillar[0], body.getZ() - pillar[2]) >= 1.0) {
                var others = body.getServerWorld().getEntitiesByClass(HoglinEntity.class, body.getBoundingBox().expand(16, 8, 16),
                        h -> h.isAlive() && h != hoglin[0] && body.canSee(h));
                left[0] = others.isEmpty() ? "none in sight" : others.size() + " in sight, the nearest "
                        + String.format(Locale.ROOT, "%.1f", others.stream().mapToDouble(body::distanceTo).min().orElse(-1)) + " off";
                KindredMod.LOGGER.info("F-25c6p9 fixture {}: {} leaves its pillar at {} ticks, health {}, the hoglin it was up for {}; another hoglin: {}",
                        label, name, now, body.getHealth(), hoglin[0].isAlive() ? "alive" : "dead", left[0]);
            }
            if (!hoglin[0].isAlive() && off) return verdict[0] = tell(label, name, now, "", said[0], body, left[0]);
            if (now > WITHIN) return verdict[0] = tell(label, name, now, "not within " + WITHIN + " ticks: the hoglin "
                    + (hoglin[0].isAlive() ? "alive" : "dead") + ", " + (off ? "off its pillar" : "on its pillar"), said[0], body, left[0]);
            return null;
        });
    }

    private static String tell(String label, String name, long now, String verdict, List<String> said, ServerPlayerEntity body, String left) {
        KindredMod.LOGGER.info("F-25c6p9 fixture {}: {} at {} ticks, {}; killed {}; hurt by a hoglin {}; health at the end {}; leaving its pillar, another hoglin: {}; {}",
                label, name, now, verdict.isEmpty() ? "PASS" : "FAIL " + verdict, KILLED.values().stream().filter(k -> k.startsWith(name + " ")).toList(),
                HURT_BY_HOGLIN.contains(name), body.getHealth(), left == null ? "never left" : left, said == null ? "no lines" : spells(said));
        return verdict;
    }

    private static String across(ServerPlayerEntity player, HoglinEntity hoglin) {
        return String.format(Locale.ROOT, "%.2f", Math.hypot(player.getX() - hoglin.getX(), player.getZ() - hoglin.getZ()));
    }

    private static String hotbar(ServerPlayerEntity player) {
        var out = new StringBuilder();
        for (int s = 0; s < 9; s++) {
            var stack = player.getInventory().getStack(s);
            if (!stack.isEmpty()) out.append(out.isEmpty() ? "" : ", ").append(Registries.ITEM.getId(stack.getItem()).getPath());
        }
        return out.toString();
    }

    /** STEP, SWORD, LOW, HAND: staged on flat stone. */
    private static void flat(TestContext context, Ground ground) {
        watch();
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = switch (ground) { case STEP -> "TreedStep"; case SWORD -> "TreedSword"; case LOW -> "TreedLow"; case HAND -> "TreedHand"; case FREE -> "TreedFree"; };
        List<String> said = lines(context, name);
        HoglinEntity[] hoglin = {null};
        long[] start = {-1}, upAt = {-1}, hurtOnPillar = {0};
        List<BlockPos> own = new java.util.ArrayList<>();
        String[] verdict = {null};
        int[] told = {0};
        int height = switch (ground) { case STEP -> 3; case SWORD, HAND, FREE -> 2; case LOW -> 0; };
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-6, 1, -6)), context.getAbsolutePos(new BlockPos(12, 10, 16)));
                    for (int x = -6; x <= 12; x++) for (int z = -6; z <= 16; z++) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.STONE.getDefaultState());
                        for (int y = 2; y <= 10; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    // STAGED: its pillar of cobblestone, as its own pillar-up would leave it, and put in its memory as its own.
                    for (int y = 0; y < height; y++) {
                        BlockPos cell = context.getAbsolutePos(new BlockPos(3, 2 + y, 3));
                        world.setBlockState(cell, Blocks.COBBLESTONE.getDefaultState());
                        own.add(cell.toImmutable());
                    }
                    // STEP: the ground beside the pillar one higher, where the hoglin could stand were the player one lower.
                    if (ground == Ground.STEP) world.setBlockState(context.getAbsolutePos(new BlockPos(4, 2, 3)), Blocks.STONE.getDefaultState());
                    var player = f.player();
                    BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN);
                    player.refreshPositionAndAngles(origin.getX() + 3.5, origin.getY() + 2 + height, origin.getZ() + 3.5, 0, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    if (ground != Ground.HAND) inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    // The hoglin on the ground after it: 1.5 across (STEP, 3.0 below and beyond the arm), 2.5 across (SWORD and
                    // HAND, 2.0 below and within the arm's reach, as F-25c6p14's near case), 6 across (LOW, beyond HOGLIN_CLOSE).
                    double off = switch (ground) { case STEP -> 1.5; case SWORD, HAND, FREE -> 2.5; case LOW -> 6.0; };
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    hoglin[0].refreshPositionAndAngles(origin.getX() + 3.5, origin.getY() + 2, origin.getZ() + 3.5 + off, 180, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    hoglin[0].setAiDisabled(ground != Ground.FREE);
                    world.spawnEntity(hoglin[0]);
                    hoglin[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    var memory = new JsonObject();
                    memory.addProperty("version", 1);
                    var pillared = new JsonArray();
                    for (BlockPos cell : own) {
                        var at = new JsonArray();
                        at.add(cell.getX() - origin.getX() + 16);
                        at.add(cell.getY() - origin.getY());
                        at.add(cell.getZ() - origin.getZ() + 16);
                        pillared.add(at);
                    }
                    memory.add("pillared", pillared);
                    var dropped = f.runtime.campaignForTest(f.id).restoreMemory(memory, origin.add(-16, 0, -16), 33, 17, world.getServer().getTicks(), "minecraft:overworld");
                    KindredMod.LOGGER.info("F-25c6p9 fixture {}: its own pillar {} put in its memory, dropped {}", ground, own.size(), dropped);
                    start[0] = world.getTime();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(hoglin[0].getTarget() == player, "The hoglin after it: " + hoglin[0].getTarget());
                    KindredMod.LOGGER.info("F-25c6p9 fixture {}: {} above, {} across, arm's reach {}, in sight {}", ground,
                            String.format(Locale.ROOT, "%.2f", player.getY() - hoglin[0].getY()), across(player, hoglin[0]),
                            player.canInteractWithEntity(hoglin[0], 0), player.canSee(hoglin[0]));
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    long now = world.getTime() - start[0];
                    var player = f.player();
                    // FREE: a blow from a hoglin while it stands on its pillar (on it, 2.0 above the ground), counted by the hurt's start.
                    if (ground == Ground.FREE && player.hurtTime == 9 && player.getRecentDamageSource() != null
                            && player.getRecentDamageSource().getAttacker() instanceof HoglinEntity
                            && Math.hypot(player.getX() - (context.getAbsolutePos(BlockPos.ORIGIN).getX() + 3.5), player.getZ() - (context.getAbsolutePos(BlockPos.ORIGIN).getZ() + 3.5)) < 0.8
                            && player.getY() >= context.getAbsolutePos(BlockPos.ORIGIN).getY() + 2 + height - 0.1) hurtOnPillar[0]++;
                    if (verdict[0] == null) {
                        if (ground == Ground.LOW && upAt[0] < 0 && player.isOnGround() && PortalRunCampaign.outOfReach(player, hoglin[0])) upAt[0] = now;
                        if (ground == Ground.STEP && own.stream().anyMatch(cell -> world.getBlockState(cell).isAir())) verdict[0] = "a block of its pillar taken";
                        if (HURT_BY_HOGLIN.contains(name) && ground != Ground.HAND && ground != Ground.FREE) verdict[0] = "hurt by the hoglin";
                        if (!player.isAlive()) verdict[0] = "died";
                    }
                    boolean done = verdict[0] != null || switch (ground) {
                        case STEP -> now >= STEP_WINDOW;
                        case SWORD -> !hoglin[0].isAlive() || now >= 1500;
                        case LOW -> upAt[0] >= 0 || now >= 600;
                        case HAND -> !hoglin[0].isAlive() || now >= 2400;
                        case FREE -> !hoglin[0].isAlive() || now >= 2400;
                    };
                    context.assertTrue(done, "Not yet decided");
                })
                .createAndAdd(() -> {
                    long now = context.getWorld().getTime() - start[0];
                    String killed = KILLED.get(hoglin[0].getUuid());
                    boolean first = told[0]++ == 0;
                    if (verdict[0] == null) {
                        verdict[0] = switch (ground) {
                            case STEP -> "";
                            case SWORD -> hoglin[0].isAlive() ? "the hoglin alive after 1,500 ticks"
                                    : killed == null || !killed.endsWith(" with stone_sword") ? "not killed with the sword from above: " + killed : "";
                            case LOW -> upAt[0] < 0 ? "not up out of its reach within 600 ticks" : "";
                            case HAND, FREE -> "";
                        };
                    }
                    if (first) KindredMod.LOGGER.info("F-25c6p9 fixture {}: {} at {} ticks; the hoglin {} ({}); up at {}; hurt by a hoglin {} (on its pillar {} time(s)); its pillar {} of {} standing; health {}; {}",
                            ground, verdict[0].isEmpty() ? "PASS" : "FAIL " + verdict[0], now, hoglin[0].isAlive() ? "alive" : "dead", killed, upAt[0],
                            HURT_BY_HOGLIN.contains(name), hurtOnPillar[0], own.stream().filter(cell -> !context.getWorld().getBlockState(cell).isAir()).count(), own.size(),
                            f.player().getHealth(), spells(said));
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
