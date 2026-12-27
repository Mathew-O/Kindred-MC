package dev.kindred.fabric;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * F-25c6p22 TRIAL ONLY (never merged): held by a piglin it sees with no gold worn, what each arm does on three of e40c18's
 * own grounds. The arm is KINDRED_P22_ARM (main, A, B), read by {@link PortalRunCampaign#P22_ARM}.
 *
 * <p>STAGED, said so: the kept moment is the 33×17×33 box round the death spot, with the player's vitals and kit and the
 * scene's mobs as recorded; the player is put at its hold spot instead (from its own "waiting for a feasible step" line), and
 * its trail is its own goal lines from its crossing to the hold, those inside the box, put in by {@code wayInForTest}. The
 * piglins are where the record has them, their AI on; the distance to the nearest at the start is told. Nothing judged: each
 * play tells whether it died within {@value #WATCH} ticks, the health lost, the ticks until an onward step was given again,
 * and the blows taken from behind. It passes whatever happens; the trial is counted from its lines.
 */
public final class NativePiglinHoldTrialGameTests implements FabricGameTest {
    static final int WATCH = 1200;

    @GameTest(templateName = "kindred_gametest:f25c6p22/echo-277334", batchId = "p22Tunnel", tickLimit = WATCH + 3000)
    public void tunnel(TestContext context) { play(context, "P22Tunnel", "echo-277334"); }

    @GameTest(templateName = "kindred_gametest:f25c6p22/echo-75525", batchId = "p22Cut", tickLimit = WATCH + 3000)
    public void cut(TestContext context) { play(context, "P22Cut", "echo-75525"); }

    @GameTest(templateName = "kindred_gametest:f25c6p22/kindred-176632", batchId = "p22Ore", tickLimit = WATCH + 3000)
    public void ore(TestContext context) { play(context, "P22Ore", "kindred-176632"); }

    private static final java.util.Map<String, int[]> HURT = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.atomic.AtomicBoolean WATCHING = new java.util.concurrent.atomic.AtomicBoolean();

    /** Blows from piglins (and brutes): {all, from behind}, by player name. Behind: the attacker more than 90 degrees off its look. */
    private static void watch() {
        if (!WATCHING.compareAndSet(false, true)) return;
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (!(entity instanceof ServerPlayerEntity player) || !(source.getAttacker() instanceof net.minecraft.entity.mob.AbstractPiglinEntity piglin)) return;
            int[] n = HURT.computeIfAbsent(player.getName().getString(), k -> new int[4]);
            if (blocked || taken <= 0) { n[2]++; return; } // Its shield took it whole, or it could not be hurt: counted apart.
            n[0]++;
            n[3] += Math.round(taken * 10);
            Vec3d look = player.getRotationVector().multiply(1, 0, 1);
            Vec3d to = piglin.getPos().subtract(player.getPos()).multiply(1, 0, 1);
            if (look.lengthSquared() > 1e-6 && to.lengthSquared() > 1e-6 && look.normalize().dotProduct(to.normalize()) < 0) n[1]++;
        });
    }

    /**
     * STAGED, said so, the same in every arm (the lead's): the player as it was at its hold, by its own lines (health and
     * food; its kit and armour the kept moment's), and the piglins as many as came in that game, by its own lines, carrying
     * what struck it (a golden sword, or a crossbow where its lines name a piglin's arrow): the scene's own piglins are taken
     * away and these put in. The first at the hold line's distance toward where its console had one, the others behind it,
     * each moved on until out of the player's sight at the start. Where their place lies past the kept box (Tunnel), a
     * netherrack room is laid there on the level of the edge, closed over and at the sides, no lava.
     */
    private static void stage(ServerPlayerEntity body, String tag, BlockPos hold, JsonObject replay) {
        var world = body.getServerWorld();
        // From its own lines at the hold: Tunnel 20 health, food 14; Cut 20 and 20; Ore 17.7 and 13.
        float health = tag.equals("P22Ore") ? 17.7f : 20f;
        int food = tag.equals("P22Tunnel") ? 14 : tag.equals("P22Ore") ? 13 : 20;
        body.setHealth(health);
        body.getHungerManager().setFoodLevel(food);
        // Toward where its console had a piglin, the hold line's distance, how many came and with what.
        double[] dir; double first; int swords, bows;
        switch (tag) {
            case "P22Tunnel" -> { dir = new double[] {-3, 0, -7}; first = 11.2; swords = 3; bows = 1; } // seen at 53, 62, -36 from 56, 61, -29
            case "P22Cut" -> { dir = new double[] {0, 0, -1}; first = 7.2; swords = 2; bows = 2; }       // cutting north; slain at 28, 44, -21
            default -> { dir = new double[] {22, 0, 15}; first = 16.4; swords = 1; bows = 1; }            // seen at 2, 42, 87 from -20, 39, 72
        }
        double len = Math.hypot(dir[0], dir[2]);
        double ux = dir[0] / len, uz = dir[2] / len;
        if (tag.equals("P22Tunnel")) {
            // The room past the box's north edge: 11 wide, 4 high, from the hold's row 4 on to 20 on, floor at the hold's level.
            for (int along = 2; along <= 20; along++) for (int side = -6; side <= 6; side++) for (int up = -1; up <= 4; up++) {
                BlockPos at = BlockPos.ofFloored(hold.getX() + 0.5 + ux * along - uz * side, hold.getY() + up, hold.getZ() + 0.5 + uz * along + ux * side);
                boolean shell = up == -1 || up == 4 || Math.abs(side) == 6;
                // Near the hold, only its way out to the room is opened (3 wide, 2 high, as it saw the piglin from there in the
                // game: the kept box is the place of its death, and its edge here is not the ground it looked across).
                if (along < 6) {
                    if (!shell && Math.abs(side) <= 1 && up >= 0 && up <= 1) world.setBlockState(at, net.minecraft.block.Blocks.AIR.getDefaultState());
                    if (up == -1 && Math.abs(side) <= 1 && world.getBlockState(at).isAir()) world.setBlockState(at, net.minecraft.block.Blocks.NETHERRACK.getDefaultState());
                    continue;
                }
                world.setBlockState(at, shell ? net.minecraft.block.Blocks.NETHERRACK.getDefaultState() : net.minecraft.block.Blocks.AIR.getDefaultState());
            }
        }
        for (var old : world.getEntitiesByClass(net.minecraft.entity.mob.AbstractPiglinEntity.class, body.getBoundingBox().expand(40, 20, 40), e -> true)) old.discard();
        Vec3d eye = body.getEyePos();
        List<String> put = new ArrayList<>();
        for (int k = 0; k < swords + bows; k++) {
            var piglin = net.minecraft.entity.EntityType.PIGLIN.create(world);
            piglin.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new net.minecraft.item.ItemStack(k < bows ? net.minecraft.item.Items.CROSSBOW : net.minecraft.item.Items.GOLDEN_SWORD));
            piglin.setImmuneToZombification(true);
            piglin.setPersistent();
            Vec3d place = null;
            for (double d = first + (k == 0 ? 0 : 3); d <= first + 16 && place == null; d += 1) {
                for (int side : new int[] {0, 2, -2, 4, -4}) {
                    BlockPos cell = BlockPos.ofFloored(hold.getX() + 0.5 + ux * d - uz * side, hold.getY() + 0.01, hold.getZ() + 0.5 + uz * d + ux * side);
                    for (int dy = 0; dy <= 3 && place == null; dy = dy <= 0 ? 1 - dy : -dy) {
                        BlockPos c = cell.up(dy);
                        if (!world.getBlockState(c.down()).isSideSolidFullSquare(world, c.down(), net.minecraft.util.math.Direction.UP)
                                || !world.getBlockState(c).getCollisionShape(world, c).isEmpty() || !world.getBlockState(c.up()).getCollisionShape(world, c.up()).isEmpty()) continue;
                        Vec3d at = Vec3d.ofBottomCenter(c);
                        boolean visible = world.raycast(new net.minecraft.world.RaycastContext(eye, at.add(0, 1.6, 0), net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                                net.minecraft.world.RaycastContext.FluidHandling.NONE, body)).getType() == net.minecraft.util.hit.HitResult.Type.MISS;
                        if (k == 0 ? visible : !visible) place = at; // The first in its sight, as the hold line saw it; the rest out of it.
                    }
                    if (place != null) break;
                }
            }
            if (place == null) place = Vec3d.ofBottomCenter(hold).add(ux * (first + 3 * k), 0, uz * (first + 3 * k));
            piglin.refreshPositionAndAngles(place.x, place.y, place.z, 0, 0);
            world.spawnEntity(piglin);
            put.add(String.format(Locale.ROOT, "%s %.1f off%s", k < bows ? "crossbow" : "sword", place.distanceTo(body.getPos()),
                    body.canSee(piglin) ? " in sight" : " out of sight"));
        }
        KindredMod.LOGGER.info("F-25c6p22 trial {}: staged at its hold, health {}, food {}, difficulty {}; piglins put in: {}", tag, health, food,
                world.getServer().getSaveProperties().getDifficulty(), put);
    }

    private static void play(TestContext context, String tag, String scene) {
        watch();
        JsonObject replay;
        String path = "data/kindred_gametest/gametest/f25c6p22/" + scene + ".json";
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath(path)).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException(tag + ": the kept moment could not be read", unreadable);
        }
        JsonArray at = replay.getAsJsonArray("at");
        double[] recorded = {at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble()};
        JsonArray holdRel = replay.getAsJsonArray("p22hold");
        long[] start = {-1}, onward = {-1};
        float[] health0 = {0};
        BlockPos[] hold = {null};
        List<BlockPos> trail = new ArrayList<>();
        ServerPlayerEntity[] who = {null};
        String[] verdict = {null}, walkFrom = {null};
        List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        ReplayGameTests.ON_RESTORE.put(tag, (campaign, dropped) -> {
            if (who[0] != null && hold[0] != null) campaign.wayInForTest(who[0].getServerWorld(), hold[0], trail);
            KindredMod.LOGGER.info("F-25c6p22 trial {}: its trail of {} cells put in, ending at {}", tag, trail.size(), hold[0] == null ? "none" : hold[0].toShortString());
        });
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("p22" + tag, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (who[0] != null && line.startsWith(who[0].getName().getString() + " goal at ")) lines.add(line);
                if (who[0] != null && walkFrom[0] == null && line.startsWith(who[0].getName().getString() + " F-25c6p22 trial ")) {
                    var m = java.util.regex.Pattern.compile("the nearest ([0-9.]+) off").matcher(line);
                    walkFrom[0] = m.find() ? m.group(1) : "?";
                }
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); ReplayGameTests.ON_RESTORE.remove(tag); });
        ReplayGameTests.play(context, replay, "f25c6p22-" + scene, 1, WATCH + 200, body -> {
            who[0] = body;
            // STAGED: at its hold spot, from the recorded spot the body stands on now.
            double dx = body.getX() - recorded[0], dy = body.getY() - recorded[1], dz = body.getZ() - recorded[2];
            hold[0] = BlockPos.ofFloored(holdRel.get(0).getAsInt() + 0.5 + dx, holdRel.get(1).getAsInt() + dy + 0.01, holdRel.get(2).getAsInt() + 0.5 + dz);
            for (var cell : replay.getAsJsonArray("p22trail")) {
                var c = cell.getAsJsonArray();
                trail.add(BlockPos.ofFloored(c.get(0).getAsInt() + 0.5 + dx, c.get(1).getAsInt() + dy + 0.01, c.get(2).getAsInt() + 0.5 + dz));
            }
            trail.add(hold[0]);
            body.refreshPositionAndAngles(hold[0].getX() + 0.5, hold[0].getY(), hold[0].getZ() + 0.5, body.getYaw(), body.getPitch());
            body.setVelocity(Vec3d.ZERO);
            stage(body, tag, hold[0], replay);
            start[0] = body.getServerWorld().getTime();
            health0[0] = body.getHealth();
            HURT.remove(body.getName().getString());
            var piglins = body.getServerWorld().getEntitiesByClass(PiglinEntity.class, body.getBoundingBox().expand(32, 16, 32), PiglinEntity::isAlive);
            KindredMod.LOGGER.info("F-25c6p22 trial {} arm {}: at its hold {}, health {}, food {}; piglins {}, the nearest {} off, {} in sight",
                    tag, PortalRunCampaign.P22_ARM, hold[0].toShortString(), body.getHealth(), body.getHungerManager().getFoodLevel(), piglins.size(),
                    String.format(Locale.ROOT, "%.1f", piglins.stream().mapToDouble(body::distanceTo).min().orElse(-1)), piglins.stream().filter(body::canSee).count());
        }, body -> {
            if (verdict[0] != null) return verdict[0];
            long now = body.getServerWorld().getTime() - start[0];
            if (onward[0] < 0 && lines.stream().anyMatch(l -> l.contains("Find a Nether fortress") || l.contains("Look for blazes") || l.contains("Fight blaze")
                    || l.contains("for a fortress") || l.contains("about the fortress"))) onward[0] = now;
            boolean dead = !body.isAlive();
            if (!dead && now < WATCH) return null;
            int[] n = HURT.getOrDefault(body.getName().getString(), new int[4]);
            KindredMod.LOGGER.info("F-25c6p22 trial {} arm {}: {} at {} ticks; damage taken from piglins {}; health at the end {}; an onward step again at {}; piglin blows that hurt {}, from behind {}, blocked or unhurt {}; A began its walk with the nearest piglin {} off",
                    tag, PortalRunCampaign.P22_ARM, dead ? "DIED" : "ALIVE", now, String.format(Locale.ROOT, "%.1f", n[3] / 10.0), dead ? 0 : body.getHealth(),
                    onward[0], n[0], n[1], n[2], walkFrom[0]);
            return verdict[0] = "";
        });
    }
}
