package dev.kindred.fabric;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * F-25c6p25: a hoglin given up on under a pillar, out of each other's reach, is left be by a player fit to meet it (14
 * health, armour 7, an iron sword or axe or better, no second hoglin), which comes down. Each case is a kept moment of
 * e40c21's seed 505 (run 52330729566). A kept moment does not carry a mob's target, and in the game the hoglin never let
 * go ("after it" at 59 of 59 give-ups): so here, BY HAND, its target is set to the player every 20 ticks until the first
 * blow either way (the player struck by it, or it struck by the player). STAGED, as every replay is.
 */
public final class NativeLeftBeGameTests implements FabricGameTest {
    /** The cases' own watch: four give-ups' time. */
    static final int WATCH = 7200;
    static final String SOL = "e21-505-sol-106660";

    private static JsonObject kept(String name) {
        String path = "data/kindred_gametest/gametest/f25c6p25/" + name + ".json";
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath(path)).orElseThrow();
            return com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The kept moment could not be read", unreadable);
        }
    }

    /** What a case keeps: the hoglin under the pillar, the pillar's column, its top, the hoglin's health at the start, and a blow yet. */
    private static final class Scene {
        java.util.UUID hoglin;
        double x, z, top;
        float hogHealth;
        boolean blow;
        int n;
        /** The hoglin's last attacker seen while it lived, for a pass by its death. */
        String lastAttacker = "none";
        /** Found as let go or after, and what the case stages once it is: the scene's mobs are taken as the first step runs, and
         * a hoglin not yet loaded then comes later (a timing of the stage, not of the player). */
        boolean found;
        String name;
        java.util.function.BiConsumer<ServerPlayerEntity, HoglinEntity> more;
        double nearest = Double.MAX_VALUE;

        HoglinEntity hoglin(ServerPlayerEntity body) {
            return hoglin != null && body.getServerWorld().getEntity(hoglin) instanceof HoglinEntity h && h.isAlive() ? h : null;
        }

        double across(ServerPlayerEntity body) {
            return Math.hypot(body.getX() - x, body.getZ() - z);
        }
    }

    /** How long a hoglin not yet there as it is let go is looked for, each tick. */
    static final int FIND = 200;

    /** Lets go: the hoglin nearest under it is the case's, its target set to the player (by hand), and what {@code more} stages. */
    private static java.util.function.Consumer<ServerPlayerEntity> staged(String name, Scene scene, java.util.function.BiConsumer<ServerPlayerEntity, HoglinEntity> more) {
        return body -> {
            scene.x = body.getX();
            scene.z = body.getZ();
            scene.top = body.getY();
            scene.name = name;
            scene.more = more;
            if (!find(body, scene)) KindredMod.LOGGER.info("F-25c6p25 fixture {}: no hoglin within 16 as it is let go; looked for each tick for {} ticks", name, FIND);
        };
    }

    /** The hoglin nearest under it, if there is one now: the case's from then on, its target set and what the case stages done. */
    private static boolean find(ServerPlayerEntity body, Scene scene) {
        HoglinEntity h = body.getServerWorld().getEntitiesByClass(HoglinEntity.class, body.getBoundingBox().expand(16, 8, 16), HoglinEntity::isAlive)
                .stream().min(java.util.Comparator.comparingDouble(body::squaredDistanceTo)).orElse(null);
        if (h == null) return false;
        scene.found = true;
        String name = scene.name;
        var more = scene.more;
        {
            scene.hoglin = h.getUuid();
            scene.hogHealth = h.getHealth();
            boolean after = h.getBrain().getOptionalRegisteredMemory(MemoryModuleType.ATTACK_TARGET).filter(t -> t == body).isPresent();
            h.getBrain().remember(MemoryModuleType.ATTACK_TARGET, body);
            KindredMod.LOGGER.info("F-25c6p25 fixture {}: hoglin {} below, {} across, found at {} ticks; after the player as found {}; its target set to the player (by hand), every 20 ticks until the first blow",
                    name, String.format(java.util.Locale.ROOT, "%.1f", body.getY() - h.getY()),
                    String.format(java.util.Locale.ROOT, "%.1f", Math.hypot(h.getX() - body.getX(), h.getZ() - body.getZ())), scene.n, after);
            if (more != null) more.accept(body, h);
        }
        return true;
    }

    /** Null while the case may go on; else why the stage failed: no hoglin found within {@value #FIND} ticks. */
    private static String unstaged(Scene scene) {
        return !scene.found && scene.n > FIND ? "Stage: no hoglin within 16 in " + FIND + " ticks" : null;
    }

    /** Each tick: the target held until the first blow; dead fails at once (the replay's own check). */
    private static void hold(ServerPlayerEntity body, Scene scene) {
        scene.n++;
        if (!scene.found) {
            if (scene.n <= FIND) find(body, scene);
            return;
        }
        HoglinEntity h = scene.hoglin(body);
        if (h == null) return;
        scene.nearest = Math.min(scene.nearest, body.distanceTo(h));
        if (h.getAttacker() != null) scene.lastAttacker = h.getAttacker() == body ? "the player" : net.minecraft.registry.Registries.ENTITY_TYPE.getId(h.getAttacker().getType()).getPath();
        // The first blow is the player's own, or the hoglin's on the player: not a piglin's on the hoglin.
        if (!scene.blow && (h.getAttacker() == body && h.getHealth() < scene.hogHealth - 0.01f || body.getAttacker() == h)) {
            scene.blow = true;
            KindredMod.LOGGER.info("F-25c6p25 fixture: the first blow at {} ticks, its target let be from now", scene.n);
        }
        if (!scene.blow && scene.n % 20 == 0) h.getBrain().remember(MemoryModuleType.ATTACK_TARGET, body);
    }

    private static String told(String name, ServerPlayerEntity body, Scene scene) {
        HoglinEntity h = scene.hoglin(body);
        return String.format(java.util.Locale.ROOT, "F-25c6p25 fixture %s: at %d ticks, health %.1f, the hoglin %s; the player %.1f across from its pillar, %.1f below its top; nearest the hoglin came %.1f; a blow %s",
                name, scene.n, body.getHealth(), h == null ? "dead or gone (its last attacker " + scene.lastAttacker + ")" : String.format(java.util.Locale.ROOT, "alive, %.1f across from the player", Math.hypot(h.getX() - body.getX(), h.getZ() - body.getZ())),
                scene.across(body), scene.top - body.getY(), scene.nearest, scene.blow);
    }

    /** Comes down and meets it: alive, the hoglin dead or 8 or more across from the player, within {@value #WATCH}. */
    private static void meets(TestContext context, String name, java.util.function.BiConsumer<ServerPlayerEntity, HoglinEntity> more) {
        Scene scene = new Scene();
        ReplayGameTests.play(context, kept(SOL), "f25c6p25-" + name, 1, WATCH, staged(name, scene, more), body -> {
            hold(body, scene);
            if (!scene.found) return unstaged(scene);
            HoglinEntity h = scene.hoglin(body);
            if (h == null || Math.hypot(h.getX() - body.getX(), h.getZ() - body.getZ()) >= 8) {
                KindredMod.LOGGER.info(told(name, body, scene));
                return "";
            }
            if (scene.n >= WATCH - 20) return "Still held by the hoglin: " + told(name, body, scene);
            return null;
        });
    }

    /**
     * UNDER: 505 Sol at -181, 38, 130 (`Sol-106660`), 3.0 above a hoglin 1.0 to 1.6 across, an iron sword, armour 9, 20 health. In the
     * game it gave that hoglin up 59 times in 91 treed minutes. Main red in 14 of 20 or more; the change 40 of 40.
     */
    @GameTest(templateName = "kindred_gametest:f25c6p25/" + SOL, batchId = "leftBeUnder", tickLimit = WATCH + 900)
    public void givenUpUnderItsPillarAFitPlayerComesDownAndMeetsIt(TestContext context) {
        meets(context, "under", null);
    }

    /** PIGLIN: the same, a piglin set 4 to 8 across from the hoglin where the player sees it, gold worn (its golden boots). 40 of 40; main told. */
    @GameTest(templateName = "kindred_gametest:f25c6p25/" + SOL, batchId = "leftBePiglin", tickLimit = WATCH + 900)
    public void givenUpWithACalmPiglinInSightItStillComesDown(TestContext context) {
        meets(context, "piglin", (body, hoglin) -> {
            boolean gold = false;
            for (var stack : body.getArmorItems()) gold |= stack.isOf(Items.GOLDEN_BOOTS) || stack.isOf(Items.GOLDEN_HELMET) || stack.isOf(Items.GOLDEN_CHESTPLATE) || stack.isOf(Items.GOLDEN_LEGGINGS);
            if (!gold) throw new IllegalStateException("No gold worn as the kept moment has it");
            ServerWorld world = body.getServerWorld();
            BlockPos at = null;
            for (int r = 4; r <= 8 && at == null; r++) {
                for (Direction d : Direction.Type.HORIZONTAL) {
                    BlockPos c = hoglin.getBlockPos().offset(d, r);
                    for (int dy = -2; dy <= 2 && at == null; dy++) {
                        BlockPos cell = c.up(dy);
                        if (world.getBlockState(cell.down()).isSideSolidFullSquare(world, cell.down(), Direction.UP) && world.getBlockState(cell).isAir()
                                && world.getBlockState(cell.up()).isAir()) at = cell;
                    }
                    if (at != null) break;
                }
            }
            if (at == null) throw new IllegalStateException("No ground for the piglin within 8 of the hoglin");
            PiglinEntity piglin = EntityType.PIGLIN.create(world);
            piglin.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            piglin.setPersistent();
            // It can't hunt (its own "CannotHunt", read from its data): made with create, never initialized, it would go for the
            // adult hoglin beside it, and its blow or death would end the hold with the player doing nothing.
            var data = new net.minecraft.nbt.NbtCompound();
            piglin.writeCustomDataToNbt(data);
            data.putBoolean("CannotHunt", true);
            piglin.readCustomDataFromNbt(data);
            piglin.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
            world.spawnEntity(piglin);
            if (!body.canSee(piglin)) throw new IllegalStateException("The piglin set at " + at.toShortString() + " is not in the player's sight");
            KindredMod.LOGGER.info("F-25c6p25 fixture piglin: set at {}, {} off the player, in its sight, it can't hunt; gold worn (its golden boots)", at.toShortString(),
                    String.format(java.util.Locale.ROOT, "%.1f", piglin.distanceTo(body)));
        });
    }
}
