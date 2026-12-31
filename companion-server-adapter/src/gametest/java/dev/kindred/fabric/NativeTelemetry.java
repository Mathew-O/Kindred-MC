package dev.kindred.fabric;

import com.google.gson.JsonObject;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Opt-in per-tick native telemetry for corpus/replay differential debugging.
 *
 * Off unless {@code KINDRED_NATIVE_TELEMETRY} or {@code -Dkindred.native.telemetry} names an output
 * directory. Disabled, {@link #begin} returns a shared no-op session and no files are written.
 * Enabled, samples stay in memory and are flushed once at scene end so the server tick is not
 * blocked on per-tick IO. End {@code alive} is body survival, not the replay pass/fail verdict.
 * This records newly observed native replay evidence; it does not invent historical traces for
 * older captures.
 *
 * Schema {@code kindred.native.telemetry} version 1, JSON Lines.
 */
final class NativeTelemetry {
    static final String SCHEMA = "kindred.native.telemetry";
    static final int VERSION = 1;
    static final Session DISABLED = new Session(null, null, 0, null, BlockPos.ORIGIN);

    private NativeTelemetry() {}

    static Path outputDir() {
        String env = System.getenv("KINDRED_NATIVE_TELEMETRY");
        if (env != null && !env.isBlank()) return Path.of(env);
        String prop = System.getProperty("kindred.native.telemetry");
        if (prop != null && !prop.isBlank()) return Path.of(prop);
        return null;
    }

    static boolean enabled() {
        return outputDir() != null;
    }

    /** Body survival, independent of the replay pass/fail verdict. */
    static boolean bodyAlive(ServerPlayerEntity body) {
        return body != null && body.isAlive() && !body.isDead() && body.getHealth() > 0;
    }

    static Session begin(String scene, int run, JsonObject state) {
        return begin(scene, run, state, BlockPos.ORIGIN);
    }

    static Session begin(String scene, int run, JsonObject state, BlockPos origin) {
        Path dir = outputDir();
        if (dir == null) return DISABLED;
        String id = scene == null || scene.isBlank() ? "staged" : scene;
        return new Session(dir, id, run, state, origin == null ? BlockPos.ORIGIN : origin);
    }

    static final class Session {
        private final Path dir;
        private final String scene;
        private final int run;
        private final StringBuilder buf;
        private final BlockPos origin;
        private boolean ended;
        private boolean lastAlive = true;
        private float lastHealth = Float.NaN;
        private long lastT = Long.MIN_VALUE;

        private Session(Path dir, String scene, int run, JsonObject state, BlockPos origin) {
            this.dir = dir;
            this.scene = scene;
            this.run = run;
            this.origin = origin;
            if (dir == null) {
                this.buf = null;
                return;
            }
            this.buf = new StringBuilder(8192);
            JsonObject header = new JsonObject();
            header.addProperty("schema", SCHEMA);
            header.addProperty("version", VERSION);
            header.addProperty("scene", scene);
            header.addProperty("run", run);
            header.addProperty("observed", true);
            header.addProperty("source", "corpus-replay");
            header.addProperty("minecraft", "1.21.1");
            header.addProperty("coords", "scene-local");
            if (state != null) {
                if (state.has("kind")) header.addProperty("kind", state.get("kind").getAsString());
                if (state.has("difficulty")) header.addProperty("difficulty", state.get("difficulty").getAsString());
                if (state.has("cause")) header.addProperty("captureCause", state.get("cause").getAsString());
            }
            buf.append(header).append('\n');
        }

        boolean active() {
            return buf != null;
        }

        void tick(ServerPlayerEntity body, long played) {
            if (buf == null || ended || body == null) return;
            if (played == lastT) return;
            lastT = played;
            var hunger = body.getHungerManager();
            float health = body.getHealth();
            JsonObject row = new JsonObject();
            row.addProperty("t", played);
            row.addProperty("health", health);
            row.addProperty("food", hunger.getFoodLevel());
            row.addProperty("saturation", hunger.getSaturationLevel());
            row.addProperty("air", body.getAir());
            row.addProperty("fire", body.getFireTicks());
            row.addProperty("x", body.getX() - origin.getX());
            row.addProperty("y", body.getY() - origin.getY());
            row.addProperty("z", body.getZ() - origin.getZ());
            row.addProperty("yaw", body.getYaw());
            row.addProperty("pitch", body.getPitch());
            row.addProperty("onGround", body.isOnGround());
            row.addProperty("inWater", body.isTouchingWater());
            row.addProperty("submerged", body.isSubmergedInWater());
            boolean dead = !bodyAlive(body);
            lastAlive = !dead;
            row.addProperty("dead", dead);
            row.addProperty("hurtTime", body.hurtTime);
            buf.append(row).append('\n');
            if (!Float.isNaN(lastHealth) && health < lastHealth - 0.001f) {
                JsonObject hurt = new JsonObject();
                hurt.addProperty("t", played);
                hurt.addProperty("event", "hurt");
                hurt.addProperty("health", health);
                hurt.addProperty("delta", lastHealth - health);
                buf.append(hurt).append('\n');
            }
            lastHealth = health;
        }

        void markDead() {
            lastAlive = false;
        }

        void end(String verdict, String cause, boolean alive) {
            if (buf == null || ended) return;
            ended = true;
            // runtime.stop() can despawn the body before this write, so survival comes from the
            // last tick sample. Death paths call markDead() first.
            if (!alive) lastAlive = false;
            JsonObject end = new JsonObject();
            end.addProperty("end", true);
            end.addProperty("verdict", verdict);
            end.addProperty("alive", lastAlive);
            if (cause != null && !cause.isBlank()) end.addProperty("cause", cause);
            buf.append(end).append('\n');
            try {
                Path sceneDir = dir.resolve(scene);
                Files.createDirectories(sceneDir);
                Path file = sceneDir.resolve(String.format(Locale.ROOT, "run-%d.jsonl", run));
                try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                    writer.write(buf.toString());
                }
            } catch (IOException error) {
                KindredMod.LOGGER.warn("Native telemetry write failed for {} run {}: {}", scene, run, error.toString());
            }
        }
    }
}
