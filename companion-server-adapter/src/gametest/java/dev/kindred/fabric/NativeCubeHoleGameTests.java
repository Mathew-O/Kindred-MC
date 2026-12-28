package dev.kindred.fabric;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Comparator;
import java.util.Locale;
import java.util.UUID;

/**
 * In plain terms: an AI player stands in a hole one block wide and two deep, and a big magma cube comes for it. Can the
 * cube, or the ones it splits into, hurt it in there, and can it kill them from below?
 *
 * <p>Technical: F-25c6w's one question, run by hand and never by the build, on the lead's terms (28 December). Twenty
 * plays, ten with a stone sword and ten with an iron one, each to the last cube's death, the player's, or {@value #TICKS}
 * ticks. The marks, before any play:
 * <ol>
 *   <li>struck by a big or a medium cube while it stands in the hole in more than 1 of 20: the cubes rest for good;</li>
 *   <li>not so struck, and all of them dead with the player alive in 15 or more: an outline;</li>
 *   <li>not so struck, but fewer than 15 end so: to the lead, with how the others ended;</li>
 *   <li>the player leaves the hole by itself in 5 or more: to the lead, before anything else.</li>
 * </ol>
 * STAGED, all of it: a flat floor of netherrack in the Nether, 33 across with a wall round it, the hole in its middle and
 * the player in it from the start; EASY, put back after; armour 6, 20 health, food 18, 303 Echo's bag with one sword; one
 * whole big cube 6 off, on another side each play, set on the player every 20 ticks until the first blow of either.
 * Nothing is held for the player but its start: what it does is its own fight, as on main. It has left the hole once its
 * feet are at the floor's height or over it and beyond the hole's own cell, or on the ground there. Each blow is told with
 * how high the player's own feet were over the hole's floor: one it jumped up into is told apart from one that reached it.
 */
public final class NativeCubeHoleGameTests implements FabricGameTest {
    static final int TICKS = 3600;
    /** The player in the hole being watched, and what is told of each blow it takes. */
    private static final java.util.Map<UUID, java.util.function.BiConsumer<net.minecraft.entity.damage.DamageSource, Float>> BLOWS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.atomic.AtomicBoolean WATCHING = new java.util.concurrent.atomic.AtomicBoolean();

    @GameTest(templateName = "kindred_gametest:f25c6w3/hole", batchId = "cubeHoleStone", tickLimit = TICKS + 1200)
    public void stone(TestContext context) { play(context, "STONE", "hole-stone"); }

    @GameTest(templateName = "kindred_gametest:f25c6w3/hole", batchId = "cubeHoleIron", tickLimit = TICKS + 1200)
    public void iron(TestContext context) { play(context, "IRON", "hole-iron"); }

    private static void play(TestContext context, String label, String file) {
        if (WATCHING.compareAndSet(false, true))
            net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
                var told = BLOWS.get(entity.getUuid());
                if (told != null) told.accept(source, taken);
            });
        String given = System.getenv("KINDRED_PLAY");
        int n = given == null ? 1 : Integer.parseInt(given);
        JsonObject replay;
        try {
            var path = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c6w3/" + file + ".json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException(label + ": the stage could not be read", unreadable);
        }
        var at = replay.getAsJsonArray("at");
        double turn = n * Math.PI / 5, sx = 0.1 * Math.cos(turn), sz = 0.1 * Math.sin(turn);
        var moved = new JsonArray();
        moved.add(at.get(0).getAsDouble() + sx);
        moved.add(at.get(1).getAsDouble());
        moved.add(at.get(2).getAsDouble() + sz);
        replay.add("at", moved);
        replay.addProperty("yaw", n * 36f);
        MagmaCubeEntity[] cube = {null};
        net.minecraft.util.math.Vec3d[] hole = {null};
        long[] start = {0}, gone = {-1};
        boolean[] blow = {false}, left = {false};
        ReplayGameTests.play(context, replay, "f25c6w3-" + file, n, TICKS, body -> {
            var world = body.getServerWorld();
            hole[0] = new net.minecraft.util.math.Vec3d(Math.floor(body.getX()) + 0.5, body.getY(), Math.floor(body.getZ()) + 0.5);
            start[0] = world.getTime();
            BLOWS.put(body.getUuid(), (source, taken) -> {
                blow[0] |= source.getAttacker() instanceof MagmaCubeEntity;
                KindredMod.LOGGER.info("CUBEBLOW {} play {} at {}: {} by {}{}, {} left, {}, {} above its floor, {}", label, n, world.getTime() - start[0], String.format(Locale.ROOT, "%.1f", taken), source.getName(),
                        source.getAttacker() instanceof MagmaCubeEntity by ? " size " + by.getSize() + String.format(Locale.ROOT, ", its feet %.2f over the player's", by.getY() - body.getY()) : "",
                        String.format(Locale.ROOT, "%.1f", body.getHealth()), where(body, hole[0]),
                        String.format(Locale.ROOT, "%.2f", body.getY() - hole[0].y), body.isOnGround() ? "on its feet" : "in the air");
            });
            cube[0] = EntityType.MAGMA_CUBE.create(world);
            cube[0].setSize(4, true);
            cube[0].refreshPositionAndAngles(hole[0].x + 6 * Math.cos(turn), hole[0].y + 2, hole[0].z + 6 * Math.sin(turn), 0, 0);
            cube[0].setPersistent();
            world.spawnEntity(cube[0]);
            cube[0].setTarget(body);
            KindredMod.LOGGER.info("CUBETRIAL {} play {} is {}: at {}, health {}, room to stand {}; its cube {} off, health {}; food {}, {}, difficulty {}", label, n,
                    body.getName().getString(), body.getPos(), body.getHealth(), world.isSpaceEmpty(body), String.format(Locale.ROOT, "%.1f", body.distanceTo(cube[0])), cube[0].getHealth(),
                    body.getHungerManager().getFoodLevel(), where(body, hole[0]), world.getDifficulty());
        }, body -> {
            var world = body.getServerWorld();
            long now = world.getTime() - start[0];
            if (!blow[0] && cube[0].isAlive() && cube[0].getHealth() < cube[0].getMaxHealth()) blow[0] = true;
            if (!blow[0] && now % 20 == 0) cube[0].setTarget(body);
            if (!left[0] && where(body, hole[0]).equals("out")) {
                left[0] = true;
                KindredMod.LOGGER.info("CUBELEFT {} play {} out of the hole at {}, health {}", label, n, now, body.getHealth());
            }
            var cubes = world.getEntitiesByClass(MagmaCubeEntity.class, body.getBoundingBox().expand(40), MagmaCubeEntity::isAlive);
            if (now % 5 == 0) {
                cubes.sort(Comparator.comparingDouble(body::squaredDistanceTo));
                var near = cubes.isEmpty() ? null : cubes.getFirst();
                KindredMod.LOGGER.info("CUBEAT {} {} {} {} hp {} cubes {} near {} size {} seen {} {}", label, n, now,
                        String.format(Locale.ROOT, "%.1f %.1f %.1f", body.getX(), body.getY(), body.getZ()), String.format(Locale.ROOT, "%.1f", body.getHealth()), cubes.size(),
                        near == null ? "-" : String.format(Locale.ROOT, "%.1f", body.distanceTo(near)), near == null ? 0 : near.getSize(), near != null && body.canSee(near), where(body, hole[0]));
            }
            // A dead one splits as its body goes, a second after: all gone only once none has been for three.
            if (!cubes.isEmpty() || cube[0].isAlive()) gone[0] = -1;
            else if (gone[0] < 0) gone[0] = now;
            boolean won = gone[0] >= 0 && now - gone[0] >= 60;
            if (!won && now < TICKS - 1) return null;
            BLOWS.remove(body.getUuid());
            KindredMod.LOGGER.info("CUBEEND {} play {}: {} at {}, health {}, {} cube(s) left, {}", label, n, won ? "all dead" : "time", won ? gone[0] : now, body.getHealth(), cubes.size(), where(body, hole[0]));
            return "";
        });
    }

    /** "in" its hole, "over" its cell with its feet at the floor's height or more, or "out". */
    private static String where(ServerPlayerEntity body, net.minecraft.util.math.Vec3d hole) {
        if (body.getY() < hole.y + 1.95) return "in";
        boolean cell = Math.abs(body.getX() - hole.x) <= 0.5 && Math.abs(body.getZ() - hole.z) <= 0.5;
        return cell && !body.isOnGround() ? "over" : "out";
    }
}
