package dev.kindred.fabric;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * TRIAL ONLY (F-25c6p25, never merged): the treed stays of e40c21 505 Sol (73,000 and 106,660) and e40c16 B 505 Sol (274,940), each kept moment played 7,200 ticks, on main and on main
 * with the change. Passes alive at the end with the hoglin dead, gone, or 8 or more across from the pillar it stood on;
 * fails with a death at once, or with the hoglin still by the pillar at the end. A kept moment does not carry a mob's
 * target: where the hoglin is not after the player as it is let go, its attack target is set to the player and said so.
 */
public final class NativeLeftBeTrialGameTests implements FabricGameTest {
    static final int TICKS = 7200;

    private static void play(TestContext context, String name) {
        String path = "data/kindred_gametest/gametest/f25c6p25/" + name + ".json";
        JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath(path)).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The stay's kept moment could not be read", unreadable);
        }
        java.util.UUID[] hog = {null};
        double[] pillar = {Double.NaN, Double.NaN};
        int[] n = {0};
        double[] nearest = {Double.MAX_VALUE};
        ReplayGameTests.play(context, replay, "f25c6p25-" + name, 1, TICKS, body -> {
            pillar[0] = body.getX();
            pillar[1] = body.getZ();
            HoglinEntity h = body.getServerWorld().getEntitiesByClass(HoglinEntity.class, body.getBoundingBox().expand(16, 8, 16), HoglinEntity::isAlive)
                    .stream().min(java.util.Comparator.comparingDouble(body::squaredDistanceTo)).orElse(null);
            if (h == null) {
                KindredMod.LOGGER.info("F-25c6p25 trial {}: no hoglin within 16 as it is let go", name);
                return;
            }
            hog[0] = h.getUuid();
            boolean after = h.getBrain().getOptionalRegisteredMemory(MemoryModuleType.ATTACK_TARGET).filter(t -> t == body).isPresent();
            if (!after) h.getBrain().remember(MemoryModuleType.ATTACK_TARGET, body);
            KindredMod.LOGGER.info("F-25c6p25 trial {}: hoglin {} {} below, {} across; after the player as let go {}{}", name,
                    h.getUuidAsString().substring(0, 8), String.format(java.util.Locale.ROOT, "%.1f", body.getY() - h.getY()),
                    String.format(java.util.Locale.ROOT, "%.1f", Math.hypot(h.getX() - body.getX(), h.getZ() - body.getZ())), after,
                    after ? "" : ": its target set to the player (staged)");
        }, body -> {
            n[0]++;
            if (body.isDead() || body.getHealth() <= 0) return "Died: " + (body.getRecentDamageSource() == null ? "?" : body.getRecentDamageSource().getName());
            var e = hog[0] == null ? null : body.getServerWorld().getEntity(hog[0]);
            boolean dead = e == null || !e.isAlive();
            double across = dead ? Double.NaN : Math.hypot(e.getX() - pillar[0], e.getZ() - pillar[1]);
            if (!dead) nearest[0] = Math.min(nearest[0], body.distanceTo(e));
            if (n[0] < TICKS - 20) return null;
            String line = String.format(java.util.Locale.ROOT, "F-25c6p25 trial %s: at %d ticks alive, health %.1f, the hoglin %s; the player %.1f across from its pillar, Y %.1f; nearest the hoglin came %.1f",
                    name, n[0], body.getHealth(), dead ? (e == null ? "gone or dead" : "dead") : String.format(java.util.Locale.ROOT, "alive, %.1f across from the pillar", across),
                    Math.hypot(body.getX() - pillar[0], body.getZ() - pillar[1]), body.getY(), nearest[0]);
            KindredMod.LOGGER.info(line);
            return dead || across >= 8 ? "" : "The hoglin still by the pillar: " + line;
        });
    }

    @GameTest(templateName = "kindred_gametest:f25c6p25/e21-505-sol-73000", batchId = "leftBeTrialSol73000", tickLimit = TICKS + 900)
    public void playSol73000(TestContext context) {
        play(context, "e21-505-sol-73000");
    }

    @GameTest(templateName = "kindred_gametest:f25c6p25/e21-505-sol-106660", batchId = "leftBeTrialSol106660", tickLimit = TICKS + 900)
    public void playSol106660(TestContext context) {
        play(context, "e21-505-sol-106660");
    }

    @GameTest(templateName = "kindred_gametest:f25c6p25/e16b-505-sol-274940", batchId = "leftBeTrialE16bSol274940", tickLimit = TICKS + 900)
    public void playE16bSol274940(TestContext context) {
        play(context, "e16b-505-sol-274940");
    }
}
