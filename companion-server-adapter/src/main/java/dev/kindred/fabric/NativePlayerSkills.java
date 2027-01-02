package dev.kindred.fabric;

import dev.kindred.core.ActionLease;
import dev.kindred.core.AuthorizedMovementCadence;
import dev.kindred.core.Checkpoint;
import dev.kindred.core.Gaze;
import dev.kindred.core.MannerismState;
import dev.kindred.core.Personality;
import dev.kindred.core.SkillBody;
import dev.kindred.core.SkillDescriptor;
import dev.kindred.core.SprintStride;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/** Short, explicitly requested native tasks. No replay, inventory mirror or automatic renewal. */
final class NativePlayerSkills {
    /**
     * The player's own ways of moving and looking: its mannerisms and personality, and for a wait its gaze and who last
     * spoke to it (E-33a), when it has them; for a walk, the atlas's extra cost of a place at night (F-30), or none.
     */
    record NativeMovementHabits(MannerismState mannerisms, Personality personality, LongSupplier nowMillis, Gaze gaze, Supplier<UUID> speaker,
                                java.util.function.ToDoubleFunction<net.minecraft.util.math.BlockPos> shun) {
        NativeMovementHabits(MannerismState mannerisms, Personality personality, LongSupplier nowMillis) {
            this(mannerisms, personality, nowMillis, null, null, null);
        }

        NativeMovementHabits(MannerismState mannerisms, Personality personality, LongSupplier nowMillis, Gaze gaze, Supplier<UUID> speaker) {
            this(mannerisms, personality, nowMillis, gaze, speaker, null);
        }
    }
    static SkillDescriptor descriptor(String id) {
        return switch (id) {
            // The optional point is what it waits on, looked at as it waits (E-33a).
            case "native_wait" -> new SkillDescriptor(id, Set.of("seconds"), Set.of("x", "y", "z", "landed", "fallen", "tread"), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_eat" -> new SkillDescriptor(id, Set.of("slot"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_walk" -> new SkillDescriptor(id, Set.of("direction", "blocks"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(2), 0);
            case "native_traverse" -> new SkillDescriptor(id, Set.of("direction", "blocks"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(2), 0);
            case "native_retreat" -> new SkillDescriptor(id, Set.of("direction", "blocks"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(2), 0);
            // Rising through lava is slow, a block in a second and a half or so; a lake's depth and width take a while.
            case "native_lava_escape" -> new SkillDescriptor(id, Set.of("x", "y", "z"), Set.of("onto"), Set.of(), Set.of(),
                    Duration.ofSeconds(40), Duration.ofSeconds(4), 0);
            case "native_equip" -> new SkillDescriptor(id, Set.of("slot"), Set.of("swap"), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_mine" -> new SkillDescriptor(id, Set.of("x", "y", "z", "slot"), Set.of(), Set.of("break"), Set.of(dev.kindred.core.EditPolicy.Kind.BREAK),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_gather" -> new SkillDescriptor(id, Set.of("count", "slot"), Set.of(), Set.of("break", "pickup"),
                    Set.of(dev.kindred.core.EditPolicy.Kind.BREAK), Duration.ofMinutes(3), Duration.ofSeconds(15), 2);
            case "native_craft" -> new SkillDescriptor(id, Set.of("recipe"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_pillar" -> new SkillDescriptor(id, Set.of("x", "y", "z", "slot"), Set.of(), Set.of("place"), Set.of(dev.kindred.core.EditPolicy.Kind.PLACE),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // A flight of up to twelve steps, a second or so each (F-10h).
            case "native_stair" -> new SkillDescriptor(id, Set.of("x", "y", "z", "dirs", "slot"), Set.of(), Set.of("place"), Set.of(dev.kindred.core.EditPolicy.Kind.PLACE),
                    Duration.ofSeconds(20), Duration.ofSeconds(5), 0);
            // A run of up to sixteen bridge blocks, the crouch timed or held (E-71a): a held crouch is about a second a block.
            case "native_bridge" -> new SkillDescriptor(id, Set.of("x", "y", "z", "dir", "n", "slot"), Set.of("crouch"), Set.of("place"),
                    Set.of(dev.kindred.core.EditPolicy.Kind.PLACE), Duration.ofSeconds(30), Duration.ofSeconds(6), 0);
            case "native_throw_eye" -> new SkillDescriptor(id, Set.of("slot", "yaw"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(8), Duration.ofSeconds(6), 0);
            case "native_pearl" -> new SkillDescriptor(id, Set.of("slot", "yaw", "pitch"), Set.of("x", "y", "z"), Set.of(), Set.of(),
                    Duration.ofSeconds(12), Duration.ofSeconds(9), 0);
            case "native_step_in" -> new SkillDescriptor(id, Set.of("x", "y", "z"), Set.of("lean", "within"), Set.of("move"), Set.of(),
                    Duration.ofSeconds(6), Duration.ofSeconds(2), 0);
            case "native_dragon" -> new SkillDescriptor(id, Set.of("target"), Set.of("slot", "x", "y", "z"), Set.of(), Set.of(),
                    Duration.ofSeconds(25), Duration.ofSeconds(10), 0);
            case "native_shoot" -> new SkillDescriptor(id, Set.of("slot", "target"), Set.of("arc"), Set.of(), Set.of(),
                    Duration.ofSeconds(8), Duration.ofSeconds(6), 0);
            case "native_fill_frame" -> new SkillDescriptor(id, Set.of("slot", "x", "y", "z"), Set.of(), Set.of("place"),
                    Set.of(dev.kindred.core.EditPolicy.Kind.PLACE), Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_boat" -> new SkillDescriptor(id, Set.of("mode"), Set.of("slot", "x", "y", "z", "target", "hx", "hz", "empty"), Set.of(), Set.of(),
                    Duration.ofSeconds(12), Duration.ofSeconds(10), 0);
            case "native_row" -> new SkillDescriptor(id, Set.of("x", "z"), Set.of("range", "seconds", "land", "against"), Set.of("move"), Set.of(),
                    Duration.ofSeconds(125), Duration.ofSeconds(10), 0);
            // A minecart put on a rail, or broken to take it back (E-45e).
            case "native_cart" -> new SkillDescriptor(id, Set.of("mode"), Set.of("slot", "x", "y", "z", "target"), Set.of(), Set.of(),
                    Duration.ofSeconds(15), Duration.ofSeconds(10), 0);
            // A minecart pushed along its rails by walking into it (E-45e).
            case "native_push" -> new SkillDescriptor(id, Set.of("target"), Set.of("seconds", "x", "y", "z", "gentle"), Set.of("move"), Set.of(),
                    Duration.ofSeconds(35), Duration.ofSeconds(5), 0);
            case "native_bed" -> new SkillDescriptor(id, Set.of("x", "y", "z", "slot", "facing"), Set.of(),
                    Set.of("place"), Set.of(dev.kindred.core.EditPolicy.Kind.PLACE),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_place" -> new SkillDescriptor(id, Set.of("x", "y", "z", "slot"), Set.of("side", "yaw", "pitch", "hit"),
                    Set.of("place"), Set.of(dev.kindred.core.EditPolicy.Kind.PLACE),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_smelt" -> new SkillDescriptor(id, Set.of(), Set.of("x", "y", "z", "action", "fuel_slot", "input_slot", "count"),
                    Set.of("smelt"), Set.of(dev.kindred.core.EditPolicy.Kind.PLACE),
                    Duration.ofSeconds(10), Duration.ofSeconds(5), 0);
            case "native_swap" -> new SkillDescriptor(id, Set.of("source", "target"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_attack" -> new SkillDescriptor(id, Set.of("target"), Set.of("slot"), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(2), 0);
            case "native_block" -> new SkillDescriptor(id, Set.of(), Set.of("ticks"), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(2), 0);
            case "native_till" -> new SkillDescriptor(id, Set.of("x", "y", "z", "slot"), Set.of("roam"),
                    Set.of("till"), Set.of(dev.kindred.core.EditPolicy.Kind.PLACE),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_plant" -> new SkillDescriptor(id, Set.of("x", "y", "z", "slot"), Set.of("item", "roam"),
                    Set.of("plant"), Set.of(dev.kindred.core.EditPolicy.Kind.PLACE),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_harvest" -> new SkillDescriptor(id, Set.of("x", "y", "z"), Set.of("slot", "replant"),
                    Set.of("harvest", "pickup"), Set.of(dev.kindred.core.EditPolicy.Kind.BREAK),
                    Duration.ofSeconds(10), Duration.ofSeconds(6), 0);
            case "native_sleep" -> new SkillDescriptor(id, Set.of("x", "y", "z"), Set.of("anchor"),
                    Set.of("sleep"), Set.of(),
                    Duration.ofSeconds(10), Duration.ofSeconds(5), 0);
            case "native_ignite_portal" -> new SkillDescriptor(id, Set.of("x", "y", "z", "slot"), Set.of(),
                    Set.of("ignite_portal"), Set.of(dev.kindred.core.EditPolicy.Kind.PLACE),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_organize_chest" -> new SkillDescriptor(id, Set.of("x", "y", "z"), Set.of("max_moves"),
                    Set.of("container"), Set.of(dev.kindred.core.EditPolicy.Kind.CONTAINER),
                    Duration.ofSeconds(10), Duration.ofSeconds(5), 0);
            case "native_toss" -> new SkillDescriptor(id, Set.of("slot", "count", "target"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_faction" -> new SkillDescriptor(id, Set.of("kind"), Set.of("target", "amount"), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_goto" -> new SkillDescriptor(id, Set.of("x", "y", "z"), Set.of("range", "partial", "nodes", "sprint", "drop", "avoid", "engage", "centre",
                    "centre_within", "hold", "leg", "safe", "fall", "horse", "ride_slot", "enter", "off_hot_floor", "for_air", WaterOpening.ARGUMENT), Set.of("move"), Set.of(),
                    Duration.ofSeconds(60), Duration.ofSeconds(10), 0);
            case "native_break" -> new SkillDescriptor(id, Set.of("x", "y", "z"), Set.of("collect", "guarded", "underfoot", "over_lava", "carried_bed", "any_tool", "building"), Set.of("break", "pickup"),
                    Set.of(dev.kindred.core.EditPolicy.Kind.BREAK), Duration.ofSeconds(30), Duration.ofSeconds(30), 0);
            case "native_discard" -> new SkillDescriptor(id, Set.of("slot", "count"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_fight" -> new SkillDescriptor(id, Set.of("target"), Set.of("slot", "tactics", "style", "pearl", "roof", "draw", "push", "by", "waited"), Set.of("move"), Set.of(),
                    Duration.ofSeconds(25), Duration.ofSeconds(10), 0);
            case "native_bucket" -> new SkillDescriptor(id, Set.of("x", "y", "z", "mode"), Set.of(), Set.of("bucket"),
                    Set.of(dev.kindred.core.EditPolicy.Kind.PLACE), Duration.ofSeconds(8), Duration.ofSeconds(8), 0);
            // A fall broken with water (E-07d): poured on the landing block within reach, scooped back up after.
            case "native_clutch" -> new SkillDescriptor(id, Set.of("slot"), Set.of(), Set.of("bucket"),
                    Set.of(dev.kindred.core.EditPolicy.Kind.PLACE), Duration.ofSeconds(10), Duration.ofSeconds(10), 0);
            case "native_cast" -> new SkillDescriptor(id, Set.of("x", "y", "z"), Set.of(), Set.of("bucket"),
                    Set.of(dev.kindred.core.EditPolicy.Kind.PLACE), Duration.ofSeconds(8), Duration.ofSeconds(8), 0);
            // An animal fed what it breeds on (M-01a), and a fence gate opened or shut by hand.
            case "native_feed" -> new SkillDescriptor(id, Set.of("target", "slot"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // A wolf tamed with a bone of its own, or its pet named with a name tag (E-37, E-36).
            case "native_pet" -> new SkillDescriptor(id, Set.of("target", "slot", "mode"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // Fishing at water with its rod (E-05).
            case "native_fish" -> new SkillDescriptor(id, Set.of("x", "y", "z", "slot"), Set.of("seconds"), Set.of(), Set.of(),
                    Duration.ofSeconds(120), Duration.ofSeconds(120), 0);
            // A diamond piece upgraded to netherite at its smithing table (E-16c).
            case "native_smith" -> new SkillDescriptor(id, Set.of("x", "y", "z", "template", "slot", "material"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // A bottle filled, or its brewing stand loaded or unloaded (E-16b).
            case "native_brew" -> new SkillDescriptor(id, Set.of("mode", "x", "y", "z"), Set.of("bottles", "ingredient", "fuel", "slot"), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // A piece enchanted at its table (E-16a).
            case "native_enchant" -> new SkillDescriptor(id, Set.of("x", "y", "z", "slot", "lapis"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // A sheep sheared for its wool (E-45d).
            case "native_shear" -> new SkillDescriptor(id, Set.of("target", "slot"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            case "native_gate" -> new SkillDescriptor(id, Set.of("x", "y", "z", "open"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // A horse mounted, ridden toward a spot or got off (M-01a); and a tamed one saddled with a saddle it found.
            case "native_ride" -> new SkillDescriptor(id, Set.of("op"), Set.of("target", "slot", "x", "z", "range", "seconds"), Set.of("move"), Set.of(),
                    Duration.ofSeconds(120), Duration.ofSeconds(10), 0);
            case "native_saddle" -> new SkillDescriptor(id, Set.of("target", "slot"), Set.of(), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // Items taken out of the player's own assigned storage for a build (E-08c).
            case "native_take" -> new SkillDescriptor(id, Set.of("item", "count"), Set.of(), Set.of("container"),
                    Set.of(dev.kindred.core.EditPolicy.Kind.CONTAINER), Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // A structure's container nobody has opened, looted of what is worth taking (E-42): at x, y, z, or a cart; or an
            // opponent's storage in a match, raided (E-44): "raid" names whose.
            case "native_loot" -> new SkillDescriptor(id, Set.of(), Set.of("x", "y", "z", "cart", "raid"), Set.of("container"),
                    Set.of(dev.kindred.core.EditPolicy.Kind.CONTAINER), Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // What it keeps for later put away in a store of its own, all of each of "items"; or with "take" all, the store
            // emptied into its inventory; or with "look", the store only opened to see what is in it (E-43).
            case "native_store" -> new SkillDescriptor(id, Set.of("x", "y", "z"), Set.of("items", "take", "look"), Set.of("container"),
                    Set.of(dev.kindred.core.EditPolicy.Kind.CONTAINER), Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // A villager traded with at its screen, as planned by what its trades are worth (E-45b); with "look", only its
            // offers seen.
            case "native_trade" -> new SkillDescriptor(id, Set.of("target"), Set.of("look"), Set.of(), Set.of(),
                    Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            // A weapon or tool named at an anvil, a level or more of its own (E-16d).
            case "native_rename" -> new SkillDescriptor(id, Set.of("x", "y", "z", "slot", "name"), Set.of(), Set.of("anvil"),
                    Set.of(dev.kindred.core.EditPolicy.Kind.PLACE), Duration.ofSeconds(5), Duration.ofSeconds(5), 0);
            default -> throw new IllegalArgumentException("Unsupported native skill");
        };
    }

    static SkillBody body(String id, Map<String, String> arguments, NativePlayerBody body, Supplier<ActionLease> lease) {
        return body(id, arguments, body, lease, null);
    }

    static SkillBody body(String id, Map<String, String> arguments, NativePlayerBody body, Supplier<ActionLease> lease,
                          NativeMovementHabits habits) {
        if (id.equals("native_goto")) {
            BlockPos target = new BlockPos(Integer.parseInt(arguments.get("x")), Integer.parseInt(arguments.get("y")), Integer.parseInt(arguments.get("z")));
            var go = new NativeGoToSkill(body, lease, target, Double.parseDouble(arguments.getOrDefault("range", "1.5")),
                    Boolean.parseBoolean(arguments.getOrDefault("partial", "false")),
                    Integer.parseInt(arguments.getOrDefault("nodes", String.valueOf(NativeNavigator.DEFAULT_MAX_NODES))),
                    Boolean.parseBoolean(arguments.getOrDefault("sprint", "false")),
                    Integer.parseInt(arguments.getOrDefault("drop", String.valueOf(NativeNavigator.MAX_SAFE_DROP))),
                    Boolean.parseBoolean(arguments.getOrDefault("avoid", "false"))
                            ? new java.util.HashSet<>(java.util.Arrays.asList(arguments.getOrDefault("engage", "").split(","))) : null);
            if (arguments.containsKey("hold")) go.holding(Integer.parseInt(arguments.get("hold")));
            if (habits != null && habits.shun() != null) go.shunning(habits.shun());
            if (arguments.containsKey("leg")) go.leg(Integer.parseInt(arguments.get("leg")));
            if (arguments.containsKey("fall")) go.fallingAtMost(Integer.parseInt(arguments.get("fall")));
            if (Boolean.parseBoolean(arguments.getOrDefault("safe", "false"))) go.safely();
            if (Boolean.parseBoolean(arguments.getOrDefault("enter", "false"))) go.entering();
            if (Boolean.parseBoolean(arguments.getOrDefault("off_hot_floor", "false"))) go.offHotFloor();
            if (Boolean.parseBoolean(arguments.getOrDefault("for_air", "false"))) go.forAir();
            if (Boolean.parseBoolean(arguments.getOrDefault(WaterOpening.ARGUMENT, "false"))) go.shutsTheOpening();
            SkillBody walk = arguments.containsKey("centre_within") ? go.centredWithin(Double.parseDouble(arguments.get("centre_within")))
                    : Boolean.parseBoolean(arguments.getOrDefault("centre", "false")) ? go.centred() : go;
            // A far walk ridden on its own horse (M-01a), the walk itself kept for the last blocks and any fall-back.
            if (arguments.containsKey("horse")) {
                return new NativeTripSkill(body, lease, UUID.fromString(arguments.get("horse")), Integer.parseInt(arguments.getOrDefault("ride_slot", "-1")), target, walk);
            }
            return walk;
        }
        if (id.equals("native_step_in")) {
            return new NativeStepInSkill(body, lease,
                    new BlockPos(Integer.parseInt(arguments.get("x")), Integer.parseInt(arguments.get("y")), Integer.parseInt(arguments.get("z"))),
                    arguments.containsKey("lean") ? net.minecraft.util.math.Direction.byName(arguments.get("lean")) : null,
                    Boolean.parseBoolean(arguments.getOrDefault("within", "false")));
        }
        if (id.equals("native_push")) {
            return new NativePushSkill(body, lease, UUID.fromString(arguments.get("target")), Integer.parseInt(arguments.getOrDefault("seconds", "10")),
                    arguments.containsKey("x") ? new BlockPos(Integer.parseInt(arguments.get("x")), Integer.parseInt(arguments.get("y")),
                            Integer.parseInt(arguments.get("z"))) : null, "true".equals(arguments.get("gentle")));
        }
        if (id.equals("native_fish")) {
            return new NativeFishSkill(body, lease, Integer.parseInt(arguments.get("slot")), new BlockPos(Integer.parseInt(arguments.get("x")),
                    Integer.parseInt(arguments.get("y")), Integer.parseInt(arguments.get("z"))), Integer.parseInt(arguments.getOrDefault("seconds", "60")));
        }
        if (id.equals("native_row")) {
            var row = new NativeRowSkill(body, lease, Double.parseDouble(arguments.get("x")), Double.parseDouble(arguments.get("z")),
                    Double.parseDouble(arguments.getOrDefault("range", "3")), Integer.parseInt(arguments.getOrDefault("seconds", "30")),
                    Boolean.parseBoolean(arguments.getOrDefault("land", "false")));
            return "true".equals(arguments.get("against")) ? row.against() : row;
        }
        if (id.equals("native_ride")) {
            var op = NativeRideSkill.Op.valueOf(arguments.get("op").toUpperCase(java.util.Locale.ROOT));
            return new NativeRideSkill(body, lease, op, arguments.containsKey("target") ? UUID.fromString(arguments.get("target")) : null,
                    Integer.parseInt(arguments.getOrDefault("slot", "-1")), Double.parseDouble(arguments.getOrDefault("x", "0")),
                    Double.parseDouble(arguments.getOrDefault("z", "0")), Double.parseDouble(arguments.getOrDefault("range", "2")),
                    Integer.parseInt(arguments.getOrDefault("seconds", "30")));
        }
        if (id.equals("native_gate")) {
            return new Gate(body, lease, new BlockPos(Integer.parseInt(arguments.get("x")), Integer.parseInt(arguments.get("y")),
                    Integer.parseInt(arguments.get("z"))), Boolean.parseBoolean(arguments.get("open")));
        }
        if (id.equals("native_walk")) return new Walk(body, lease, arguments.get("direction"), Integer.parseInt(arguments.get("blocks")));
        if (id.equals("native_traverse")) {
            return new Traverse(body, lease, habits, arguments.get("direction"), Integer.parseInt(arguments.get("blocks")));
        }
        if (id.equals("native_retreat")) return new Retreat(body, lease, arguments.get("direction"), Integer.parseInt(arguments.get("blocks")));
        if (id.equals("native_lava_escape")) {
            return new LavaEscape(body, lease, new BlockPos(Integer.parseInt(arguments.get("x")), Integer.parseInt(arguments.get("y")),
                    Integer.parseInt(arguments.get("z"))), Boolean.parseBoolean(arguments.get("onto")));
        }
        if (id.equals("native_swap")) {
            int source = Integer.parseInt(arguments.get("source"));
            int target = Integer.parseInt(arguments.get("target"));
            if (source >= 0 && source < 36 && target >= 0 && target < 36) {
                return new Swap(body, lease, source, target);
            }
            throw new IllegalArgumentException("Native swap needs valid slots 0..35");
        }
        if (id.equals("native_attack")) {
            UUID targetId = UUID.fromString(arguments.get("target"));
            Integer slot = arguments.containsKey("slot") ? Integer.parseInt(arguments.get("slot")) : null;
            return new Attack(body, lease, targetId, slot);
        }
        if (id.equals("native_block")) {
            int ticks = Integer.parseInt(arguments.getOrDefault("ticks", "20"));
            if (ticks < 1 || ticks > 100) throw new IllegalArgumentException("Native block ticks must be 1..100");
            return new Block(body, lease, ticks);
        }
        int value = Integer.parseInt(arguments.get(id.equals("native_wait") ? "seconds" : "slot"));
        if (id.equals("native_wait") && value >= 1 && value <= 4) {
            // Until it lands, at most the seconds given (F-22c8).
            if (Boolean.parseBoolean(arguments.get("landed"))) return new MovementSkills.Landing(body, value);
            // Afloat, its head held out of the water as it waits (F-25c4eo).
            if (Boolean.parseBoolean(arguments.get("tread"))) return new Tread(body, lease, value);
            // Until nothing more comes down on the way to the cell, at most the seconds given (F-25c6k18).
            if (Boolean.parseBoolean(arguments.get("fallen"))) {
                return new MovementSkills.Fallen(body, value, new net.minecraft.util.math.BlockPos(Integer.parseInt(arguments.get("x")),
                        Integer.parseInt(arguments.get("y")), Integer.parseInt(arguments.get("z"))));
            }
            if (habits == null || habits.gaze() == null) return new MovementSkills.Wait(value);
            Gaze.Point work = arguments.containsKey("x") && arguments.containsKey("y") && arguments.containsKey("z")
                    ? new Gaze.Point(Integer.parseInt(arguments.get("x")) + 0.5, Integer.parseInt(arguments.get("y")) + 0.5,
                            Integer.parseInt(arguments.get("z")) + 0.5) : null;
            return new NativeWaitSkill(body, lease, value, habits.gaze(), habits.speaker(), work);
        }
        if (id.equals("native_eat") && value >= 0 && value <= 8) return new Eat(body, lease, value);
        if (id.equals("native_equip") && value >= 0 && value < 36) {
            return new Equip(body, lease, value, Boolean.parseBoolean(arguments.getOrDefault("swap", "false")));
        }
        throw new IllegalArgumentException("Native wait needs 1..4 seconds; eat needs hotbar slot 0..8");
    }

    static boolean permits(SkillBody task, NativePlayerBody.Intent intent) {
        return permits(task, intent, null);
    }
    static boolean permits(SkillBody task, NativePlayerBody.Intent intent, BlockPos target) {
        if (task instanceof NativeRecordedAction recorded) return recorded.permits(intent, target);
        // A trip permits what the step it is on permits (M-01a): walking, then getting on, riding and off, then walking.
        if (task instanceof NativeTripSkill trip) return trip.permits(intent, target);
        return (task instanceof Eat food && food.permits(intent))
                || (task instanceof Walk walk && intent == NativePlayerBody.Intent.MOVE && walk.safe())
                || (task instanceof Traverse trav && intent == NativePlayerBody.Intent.MOVE && trav.safe())
                || (task instanceof NativeGoToSkill go && (intent == NativePlayerBody.Intent.MOVE || intent == NativePlayerBody.Intent.DOOR
                    || intent == NativePlayerBody.Intent.SELECT_SLOT && go.holds()))
                || (task instanceof Gate && intent == NativePlayerBody.Intent.GATE)
                || (task instanceof NativeRideSkill ride && (ride.moves() ? intent == NativePlayerBody.Intent.MOVE : intent == NativePlayerBody.Intent.RIDE))
                || ((task instanceof NativeRowSkill || task instanceof NativePushSkill) && intent == NativePlayerBody.Intent.MOVE)
                || (task instanceof NativeStepInSkill && intent == NativePlayerBody.Intent.MOVE)
                || (task instanceof NativeFishSkill && intent == NativePlayerBody.Intent.FISH)
                || (task instanceof Retreat ret && intent == NativePlayerBody.Intent.MOVE && ret.safe())
                || (task instanceof LavaEscape escape && intent == NativePlayerBody.Intent.MOVE && escape.dryStand())
                || (task instanceof Equip equip && intent == NativePlayerBody.Intent.EQUIP && equip.permits())
                || (task instanceof Swap swap && intent == NativePlayerBody.Intent.SWAP)
                || (task instanceof Attack attack && (intent == NativePlayerBody.Intent.ATTACK || intent == NativePlayerBody.Intent.SELECT_SLOT))
                || (task instanceof Block block && intent == NativePlayerBody.Intent.BLOCK)
                || (task instanceof Tread && intent == NativePlayerBody.Intent.MOVE)
                || (task instanceof NativeWaitSkill && intent == NativePlayerBody.Intent.LOOK);
    }

    /**
     * A wait afloat (F-25c4eo): it treads water, its head out, over the middle of the cell it began in. Left to the current it went
     * wherever that ran: at the top of a fall one block wide, out of the water and 47 down. Carried off all the same, it ends blocked.
     */
    static final class Tread implements SkillBody {
        private final NativePlayerBody body;
        private final Supplier<ActionLease> lease;
        private final int seconds;
        private int ticks;
        private net.minecraft.util.math.BlockPos cell;

        Tread(NativePlayerBody body, Supplier<ActionLease> lease, int seconds) {
            this.body = body;
            this.lease = lease;
            this.seconds = seconds;
        }

        @Override public Step tick(Map<String, String> arguments, Optional<Checkpoint> resumeFrom, boolean freshStart) {
            var player = body.entity();
            if (cell == null) cell = itsWater(player);
            if (cell == null) {
                body.stopInputs();
                return Step.blocked("No water about it to tread", true);
            }
            if (Math.max(Math.abs(player.getX() - cell.getX() - 0.5), Math.abs(player.getZ() - cell.getZ() - 0.5)) > CARRIED) {
                body.stopInputs();
                return Step.blocked("The current carries it off " + cell.toShortString(), true);
            }
            if (++ticks >= seconds * 20) {
                body.stopInputs();
                return Step.completed(Map.of("trod", String.valueOf(ticks)));
            }
            body.holdOver(lease.get(), cell, player.isTouchingWater() && !player.isOnGround());
            return Step.running(Map.of("trod", String.valueOf(ticks)), true);
        }

        /** Off the middle of its cell by this, none of its body is in it any more. */
        private static final double CARRIED = 0.8;

        /**
         * The water it treads: its own column's, or the nearest its body touches. Its middle carried just past the side of a fall, its own
         * column is the air over the drop. Null with none.
         */
        private static net.minecraft.util.math.BlockPos itsWater(net.minecraft.server.network.ServerPlayerEntity player) {
            var feet = player.getBlockPos();
            for (int up : new int[] {0, -1, 1}) if (water(player, feet.up(up))) return feet.toImmutable();
            var box = player.getBoundingBox().contract(0.001);
            net.minecraft.util.math.BlockPos nearest = null;
            double least = Double.MAX_VALUE;
            for (var at : net.minecraft.util.math.BlockPos.iterate(net.minecraft.util.math.BlockPos.ofFloored(box.minX, box.minY, box.minZ),
                    net.minecraft.util.math.BlockPos.ofFloored(box.maxX, box.maxY, box.maxZ))) {
                double off = Math.hypot(at.getX() + 0.5 - player.getX(), at.getZ() + 0.5 - player.getZ());
                if (off >= least || !water(player, at)) continue;
                least = off;
                nearest = at.toImmutable();
            }
            return nearest;
        }

        private static boolean water(net.minecraft.server.network.ServerPlayerEntity player, net.minecraft.util.math.BlockPos at) {
            return player.getServerWorld().getFluidState(at).isIn(net.minecraft.registry.tag.FluidTags.WATER);
        }

        @Override public void halt() { body.stopInputs(); }

        @Override public boolean settled() { return true; }
    }

    static boolean uncertain(SkillBody task) {
        return (task instanceof Equip equip && equip.uncertain)
                || (task instanceof NativeRecordedAction recorded && recorded.uncertain());
    }

    private static final class Equip implements SkillBody {
        final NativePlayerBody body;
        final Supplier<ActionLease> lease;
        final int slot;
        final net.minecraft.entity.EquipmentSlot target;
        final ItemStack requested;
        /** Swapped with the piece worn there (the number-key swap), rather than put into an empty slot. */
        final boolean swap;
        final ItemStack worn;
        boolean attempted, uncertain;
        Equip(NativePlayerBody body, Supplier<ActionLease> lease, int slot, boolean swap) {
            this.body = body; this.lease = lease; this.slot = slot; this.swap = swap;
            target = (swap ? body.wearDestination(slot) : body.equipmentDestination(slot)).orElseThrow(() -> new IllegalArgumentException(swap
                    ? "A swap needs owned armour in the hotbar for a worn slot it may take off, and an empty cursor"
                    : "Owned armor/shield needs an eligible empty equipment slot and an empty cursor"));
            requested = body.entity().getInventory().getStack(slot).copy();
            worn = body.entity().getEquippedStack(target).copy();
        }
        boolean permits() {
            var source = body.entity().getInventory().getStack(slot);
            return !attempted && source.getCount() == requested.getCount() && ItemStack.areItemsAndComponentsEqual(source, requested)
                    && (swap ? body.wearDestination(slot) : body.equipmentDestination(slot)).filter(target::equals).isPresent();
        }
        @Override public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
            if (checkpoint.isPresent() || !permits()) return Step.blocked("Equipment source/destination changed; no transfer attempted", true);
            var inventory = body.entity().getInventory();
            ItemStack[] before = new ItemStack[inventory.size()];
            for (int i = 0; i < before.length; i++) before[i] = inventory.getStack(i).copy();
            boolean moved;
            try { moved = swap ? body.wearOwned(lease.get(), slot) : body.equipOwned(lease.get(), slot); }
            catch (RuntimeException failure) { attempted = uncertain = true; return Step.blocked("Native equipment outcome uncertain; reconcile", true); }
            attempted = true;
            if (!moved) return Step.blocked("Equipment authority denied; no transfer attempted", true);
            int destination = target == net.minecraft.entity.EquipmentSlot.OFFHAND ? 40 : 36 + target.getEntitySlotId();
            for (int i = 0; i < before.length; i++) {
                var expected = i == slot ? (swap ? worn : ItemStack.EMPTY) : i == destination ? requested : before[i];
                var actual = inventory.getStack(i);
                if (actual.getCount() != expected.getCount() || !ItemStack.areItemsAndComponentsEqual(expected, actual)) {
                    uncertain = true;
                    return Step.blocked("Native equipment conservation could not be verified; reconcile", true);
                }
            }
            return Step.completed(Map.of("equipped", target.getName(), "sourceSlot", String.valueOf(slot), "conserved", "true"));
        }
        @Override public void halt() { body.stopInputs(); }
        @Override public boolean settled() { return true; }
    }

    /** Deliberately short flat traversal; larger navigation is a separate qualification. */
    private static final class Walk implements SkillBody {
        final NativePlayerBody body;
        final Supplier<ActionLease> lease;
        final Vec3d start, goal;
        Walk(NativePlayerBody body, Supplier<ActionLease> lease, String direction, int blocks) {
            this.body = body; this.lease = lease;
            if (blocks < 1 || blocks > 3) throw new IllegalArgumentException("Native walk is limited to 1..3 blocks");
            Vec3d heading = switch (direction) {
                case "north" -> new Vec3d(0, 0, -1);
                case "south" -> new Vec3d(0, 0, 1);
                case "east" -> new Vec3d(1, 0, 0);
                case "west" -> new Vec3d(-1, 0, 0);
                default -> throw new IllegalArgumentException("Walk direction must be north, south, east or west");
            };
            start = body.entity().getPos();
            goal = start.add(heading.multiply(blocks));
            if (!safe()) throw new IllegalArgumentException("Walk needs a clear, supported, loaded flat corridor");
        }
        boolean safe() {
            var player = body.entity();
            var world = player.getServerWorld();
            Vec3d current = player.getPos();
            if (!player.isOnGround() || Math.abs(current.y - start.y) > 0.1
                    || current.squaredDistanceTo(start) > 16 || current.squaredDistanceTo(goal) > 16) return false;
            Vec3d delta = goal.subtract(current);
            int samples = Math.max(1, (int) Math.ceil(delta.length() * 5));
            if (samples > 20) return false;
            for (int i = 0; i <= samples; i++) {
                Vec3d point = current.add(delta.multiply((double) i / samples));
                // Check the whole body footprint before collision queries; never force a neighboring chunk.
                for (double dx : new double[]{-0.3, 0.3}) for (double dz : new double[]{-0.3, 0.3}) {
                    BlockPos feet = BlockPos.ofFloored(point.x + dx, point.y, point.z + dz);
                    BlockPos ground = BlockPos.ofFloored(point.x + dx, point.y - 0.05, point.z + dz);
                    if (!world.isChunkLoaded(feet) || !world.isInBuildLimit(feet.up()) || !world.getWorldBorder().contains(feet)) return false;
                    var support = world.getBlockState(ground);
                    if (!support.isSideSolidFullSquare(world, ground, Direction.UP)
                            || support.isOf(Blocks.MAGMA_BLOCK) || support.isOf(Blocks.CACTUS)
                            || !world.getFluidState(feet).isEmpty()) return false;
                }
                var box = player.getBoundingBox().offset(point.subtract(current));
                if (!world.isSpaceEmpty(player, box)) return false;
                var feet = world.getBlockState(BlockPos.ofFloored(point));
                if (feet.isOf(Blocks.FIRE) || feet.isOf(Blocks.SOUL_FIRE) || feet.isOf(Blocks.SWEET_BERRY_BUSH)
                        || feet.isOf(Blocks.POWDER_SNOW)) return false;
            }
            return true;
        }
        @Override public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
            if (checkpoint.isPresent()) return Step.blocked("Short walk cannot replay a saved route", true);
            if (!safe()) return Step.blocked("Walk corridor became obstructed, unsupported or unavailable", true);
            Vec3d delta = goal.subtract(body.entity().getPos());
            double distance = delta.horizontalLength();
            if (distance <= 0.12) {
                body.stopInputs();
                return Step.completed(Map.of("arrived", "true", "remainingMillimeters", String.valueOf(Math.round(distance * 1000))));
            }
            float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
            if (!body.move(lease.get(), distance < 0.75 ? 0.35f : 1f, 0, false, false, yaw)) return Step.blocked("Movement authority denied", true);
            return Step.running(Map.of("remainingMillimeters", String.valueOf(Math.round(distance * 1000))), true);
        }
        @Override public void halt() { body.stopInputs(); }
        @Override public boolean settled() { return true; }
    }

    /** Bounded 3D terrain traversal supporting 1-block step-up jump and 1..3 block safe step-down drop. */
    private static final class Traverse implements SkillBody {
        final NativePlayerBody body;
        final Supplier<ActionLease> lease;
        final NativeMovementHabits habits;
        final SprintStride stride = new SprintStride();
        final int hopPhase;
        final Vec3d start, heading, goal;
        final int blocks;
        final double[] stepSurfaces;

        Traverse(NativePlayerBody body, Supplier<ActionLease> lease, NativeMovementHabits habits, String direction, int blocks) {
            this.body = body;
            this.lease = lease;
            this.habits = habits;
            this.hopPhase = Math.floorMod(direction.hashCode() * 31 + blocks, 4);
            if (blocks < 1 || blocks > 3) throw new IllegalArgumentException("Native traverse is limited to 1..3 blocks");
            this.blocks = blocks;
            this.heading = switch (direction) {
                case "north" -> new Vec3d(0, 0, -1);
                case "south" -> new Vec3d(0, 0, 1);
                case "east" -> new Vec3d(1, 0, 0);
                case "west" -> new Vec3d(-1, 0, 0);
                default -> throw new IllegalArgumentException("Traverse direction must be north, south, east or west");
            };
            this.start = body.entity().getPos();
            this.stepSurfaces = new double[blocks];
            if (!planProfile()) throw new IllegalArgumentException("Traverse corridor is impassable, unsupported, hazardous or unloaded");
            this.goal = new Vec3d(start.x + heading.x * blocks, stepSurfaces[blocks - 1], start.z + heading.z * blocks);
            if (!safe()) throw new IllegalArgumentException("Traverse needs a clear, supported, loaded corridor");
        }

        private boolean planProfile() {
            var player = body.entity();
            var world = player.getServerWorld();
            BlockPos startGround = BlockPos.ofFloored(start.x, start.y - 0.05, start.z);
            if (!world.isChunkLoaded(startGround) || !world.isInBuildLimit(startGround) || !world.getWorldBorder().contains(startGround)) return false;
            var startSupport = world.getBlockState(startGround);
            boolean supportedStart = startSupport.isSideSolidFullSquare(world, startGround, Direction.UP)
                    && !startSupport.isOf(Blocks.MAGMA_BLOCK) && !startSupport.isOf(Blocks.CACTUS)
                    && world.getFluidState(startGround.up()).isEmpty();
            if (!supportedStart) return false;
            if (!player.isOnGround() && Math.abs(player.getVelocity().y) > 0.08) return false;

            double currentY = Math.round(start.y);

            double prevY = currentY;
            double fromX = start.x;
            double fromZ = start.z;
            for (int step = 1; step <= blocks; step++) {
                double targetX = start.x + heading.x * step;
                double targetZ = start.z + heading.z * step;
                int bx = (int) Math.floor(targetX);
                int bz = (int) Math.floor(targetZ);
                int fx = (int) Math.floor(fromX);
                int fz = (int) Math.floor(fromZ);

                Double validSurface = null;
                for (int deltaY : new int[]{1, 0, -1, -2, -3}) {
                    double candY = prevY + deltaY;
                    if (isStepPassable(world, fx, fz, bx, bz, prevY, candY, deltaY)) {
                        validSurface = candY;
                        break;
                    }
                }
                if (validSurface == null) return false;
                stepSurfaces[step - 1] = validSurface;
                prevY = validSurface;
                fromX = targetX;
                fromZ = targetZ;
            }
            return true;
        }

        private static boolean isStepPassable(ServerWorld world, int fromX, int fromZ, int bx, int bz, double fromY, double toY, int deltaY) {
            int minY = (int) Math.round(Math.min(fromY, toY)) - 1;
            int maxY = (int) Math.round(Math.max(fromY, toY)) + 2;
            for (int y = minY; y <= maxY; y++) {
                BlockPos p = new BlockPos(bx, y, bz);
                if (!world.isChunkLoaded(p) || !world.isInBuildLimit(p) || !world.getWorldBorder().contains(p)) return false;
            }

            // Target landing surface support check (block directly under feet at toY)
            BlockPos supportPos = new BlockPos(bx, (int) Math.round(toY) - 1, bz);
            var support = world.getBlockState(supportPos);
            if (!support.isSideSolidFullSquare(world, supportPos, Direction.UP)
                    || support.isOf(Blocks.MAGMA_BLOCK) || support.isOf(Blocks.CACTUS)
                    || !world.getFluidState(supportPos.up()).isEmpty()) {
                return false;
            }

            // Target landing clearance (feet and head)
            BlockPos feetPos = new BlockPos(bx, (int) Math.round(toY), bz);
            BlockPos headPos = new BlockPos(bx, (int) Math.round(toY) + 1, bz);
            if (isHazardOrSolid(world, feetPos) || isHazardOrSolid(world, headPos)) return false;

            if (deltaY == 1) {
                // Step up +1:
                // Check jump headroom above departure position (feet at fromY, so fromY + 2 must be clear to jump)
                BlockPos jumpHeadroom = new BlockPos(fromX, (int) Math.round(fromY) + 2, fromZ);
                if (isHazardOrSolid(world, jumpHeadroom)) return false;
            } else if (deltaY < 0) {
                // Step down 1..3 blocks:
                // Fall column from fromY down to toY at (bx, bz) must be clear
                for (int y = (int) Math.round(toY); y <= (int) Math.round(fromY) + 1; y++) {
                    BlockPos fallPos = new BlockPos(bx, y, bz);
                    if (isHazardOrSolid(world, fallPos)) return false;
                }
            }
            return true;
        }

        private static boolean isHazardOrSolid(ServerWorld world, BlockPos pos) {
            var state = world.getBlockState(pos);
            if (state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE) || state.isOf(Blocks.SWEET_BERRY_BUSH)
                    || state.isOf(Blocks.POWDER_SNOW) || state.isOf(Blocks.LAVA) || state.isOf(Blocks.MAGMA_BLOCK)
                    || state.isOf(Blocks.CACTUS)) return true;
            if (!world.getFluidState(pos).isEmpty()) return true;
            return !state.getCollisionShape(world, pos).isEmpty();
        }

        boolean safe() {
            var player = body.entity();
            var world = player.getServerWorld();
            Vec3d current = player.getPos();
            if (current.squaredDistanceTo(start) > 25 || current.squaredDistanceTo(goal) > 25) return false;

            BlockPos currentPos = player.getBlockPos();
            if (!world.isChunkLoaded(currentPos) || !world.isInBuildLimit(currentPos) || !world.getWorldBorder().contains(currentPos)) return false;

            // Re-verify that all planned step supports and clearance are intact
            for (int step = 1; step <= blocks; step++) {
                double targetX = start.x + heading.x * step;
                double targetZ = start.z + heading.z * step;
                int bx = (int) Math.floor(targetX);
                int bz = (int) Math.floor(targetZ);
                double stepY = stepSurfaces[step - 1];

                BlockPos support = new BlockPos(bx, (int) Math.round(stepY) - 1, bz);
                if (!world.isChunkLoaded(support) || !world.isInBuildLimit(support.up(2))) return false;
                if (!world.getBlockState(support).isSideSolidFullSquare(world, support, Direction.UP)) return false;
                if (isHazardOrSolid(world, support.up()) || isHazardOrSolid(world, support.up(2))) return false;
            }
            return true;
        }

        @Override
        public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
            if (checkpoint.isPresent()) return Step.blocked("Short traverse cannot replay a saved route", true);
            if (!safe()) return Step.blocked("Traverse corridor became obstructed, unsupported or unavailable", true);

            var player = body.entity();
            Vec3d current = player.getPos();
            double dx = goal.x - current.x;
            double dz = goal.z - current.z;
            double horizontalDist = Math.sqrt(dx * dx + dz * dz);
            double verticalDelta = goal.y - current.y;

            boolean descending = goal.y < start.y - 0.25;
            double horizontalTolerance = descending ? 0.45 : 0.20;
            double verticalTolerance = descending ? 0.55 : 0.35;

            if (horizontalDist <= horizontalTolerance && Math.abs(verticalDelta) <= verticalTolerance && player.isOnGround()) {
                body.stopInputs();
                return Step.completed(Map.of("arrived", "true", "remainingMillimeters", String.valueOf(Math.round(horizontalDist * 1000))));
            }

            // Correct toward the destination after a jump's momentum carries us past it.
            // A fixed corridor heading otherwise drives farther away forever.
            // On a drop, the full player footprint must leave the upper ledge
            // before braking; horizontal proximity alone can leave us standing on it.
            boolean leavingDrop = descending && verticalDelta < -verticalTolerance;
            float yaw = leavingDrop
                    ? (float) Math.toDegrees(Math.atan2(-heading.x, heading.z))
                    : (float) Math.toDegrees(Math.atan2(-dx, dz));

            // Determine which step in the corridor we are targeting
            double traveled = (current.x - start.x) * heading.x + (current.z - start.z) * heading.z;
            int nextStepIndex = Math.min(blocks - 1, Math.max(0, (int) Math.floor(traveled + 0.35)));
            double nextTargetY = stepSurfaces[nextStepIndex];

            // Check if jumping is needed for a step-up (planned profile is authoritative; probe is a fallback)
            boolean needJump = nextTargetY > current.y + 0.45;
            Vec3d probe = current.add(heading.multiply(0.6));
            BlockPos probeFeet = BlockPos.ofFloored(probe.x, current.y + 0.1, probe.z);
            var probeState = player.getServerWorld().getBlockState(probeFeet);
            boolean blockAhead = probeState.isSideSolidFullSquare(player.getServerWorld(), probeFeet, Direction.UP);

            if (!needJump && (blockAhead || player.horizontalCollision) && nextTargetY > current.y + 0.1) {
                needJump = true;
            }
            if (current.y >= nextTargetY - 0.05 && player.isOnGround()) {
                needJump = false;
            }

            float speed = horizontalDist < 0.75 ? 0.35f : 1.0f;
            // Arriving horizontally while airborne is not completion. Release forward
            // input and let native gravity land the player inside the arrival tolerance.
            if (horizontalDist <= horizontalTolerance && !leavingDrop) speed = 0;
            if (descending) speed = Math.min(speed, horizontalDist < 0.55 ? 0.30f : 0.55f);
            boolean striding = horizontalDist >= 0.35;
            boolean sprint = false;
            boolean jump = needJump;
            if (habits != null) {
                var context = traverseMovementContext(player, heading, true);
                MannerismState.Gait gait = traverseGait(habits.mannerisms(), habits.personality(),
                        habits.nowMillis().getAsLong(), context, striding);
                sprint = AuthorizedMovementCadence.sprint(gait, striding);
                jump = AuthorizedMovementCadence.requestJump(stride, gait, striding, player.isOnGround(), player.age + hopPhase, needJump);
            }
            // Habit hops overshoot a nearby destination and can bounce around it forever; arrive on foot.
            if (horizontalDist < 1.2) jump = needJump;
            if (!body.move(lease.get(), speed, 0, jump, sprint, yaw)) {
                return Step.blocked("Movement authority denied", true);
            }
            return Step.running(Map.of("remainingMillimeters", String.valueOf(Math.round(horizontalDist * 1000)),
                    "verticalMillimeters", String.valueOf(Math.round(Math.abs(verticalDelta) * 1000))), true);
        }

        @Override public void halt() { body.stopInputs(); }
        @Override public boolean settled() { return true; }
    }

    static MannerismState.MovementContext traverseMovementContext(ServerPlayerEntity player,
                                                                    Vec3d heading, boolean leased) {
        ServerWorld world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        Vec3d direction = heading.lengthSquared() > 1e-6 ? heading.normalize() : Vec3d.ZERO;
        BlockPos ahead = direction.equals(Vec3d.ZERO) ? feet : BlockPos.ofFloored(player.getPos().add(direction));
        boolean lowClearance = !traversePassable(world, feet.up(2)) || !traversePassable(world, ahead.up(2))
                || !traversePassable(world, ahead.up(1));
        boolean narrow = false;
        if (!direction.equals(Vec3d.ZERO)) {
            BlockPos left = BlockPos.ofFloored(player.getPos().add(-direction.z, 0, direction.x));
            BlockPos right = BlockPos.ofFloored(player.getPos().add(direction.z, 0, -direction.x));
            narrow = !traversePassable(world, left.up()) && !traversePassable(world, right.up());
        }
        Vec3d landing = player.getPos().add(direction.multiply(1.5));
        boolean hazardousLanding = !direction.equals(Vec3d.ZERO) && !traverseSafeLanding(world, landing);
        return new MannerismState.MovementContext(leased, player.isOnGround(), lowClearance, narrow, hazardousLanding, false);
    }

    static MannerismState.Gait traverseGait(MannerismState mannerisms, Personality personality, long now,
                                            MannerismState.MovementContext context, boolean striding) {
        if (!striding) return MannerismState.Gait.WALK;
        MannerismState.Gait gait = mannerisms.gait(personality, now, context);
        // Bounded paid traverse must stay walk-paced; habit sprint-jump hops only when terrain does not need a jump.
        return gait == MannerismState.Gait.SPRINT ? MannerismState.Gait.WALK : gait;
    }

    private static boolean traversePassable(ServerWorld world, BlockPos pos) {
        return world.isChunkLoaded(pos) && world.getBlockState(pos).getCollisionShape(world, pos).isEmpty();
    }

    private static boolean traverseSafeLanding(ServerWorld world, Vec3d near) {
        for (int dy : new int[]{0, -1, 1}) {
            BlockPos feet = BlockPos.ofFloored(near.x, near.y + dy, near.z);
            BlockPos ground = feet.down();
            if (!world.isChunkLoaded(feet) || !traversePassable(world, feet) || !traversePassable(world, feet.up())) continue;
            var support = world.getBlockState(ground);
            if (support.isSideSolidFullSquare(world, ground, Direction.UP)
                    && !support.isOf(Blocks.MAGMA_BLOCK) && !support.isOf(Blocks.CACTUS)
                    && world.getFluidState(feet).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static final class Eat implements SkillBody {
        final NativePlayerBody body;
        final Supplier<ActionLease> lease;
        final int slot;
        ItemStack before;
        long usesBefore;
        Eat(NativePlayerBody body, Supplier<ActionLease> lease, int slot) {
            this.body = body; this.lease = lease; this.slot = slot;
        }
        @Override public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
            var player = body.entity();
            var stack = player.getInventory().getStack(slot);
            if (before == null) {
                if (checkpoint.isPresent()) return Step.blocked("Food use cannot be replayed from a checkpoint", true);
                // Vanilla's own rule: a golden apple can be eaten full, as a person eats one hurt.
                var food = stack.get(DataComponentTypes.FOOD);
                if (food == null || stack.isOf(Items.CHORUS_FRUIT) || !player.canConsume(food.canAlwaysEat())) {
                    return Step.blocked("Selected owned slot is not eligible food, or hunger is full", true);
                }
                before = stack.copy(); // Comparison only; never inserted into an inventory.
                usesBefore = body.foodUses();
                if (!body.selectHotbar(lease.get(), slot) || !body.eat(lease.get()) || !player.isUsingItem()) {
                    return Step.blocked("Native food use was denied", true);
                }
            } else if (!player.isUsingItem()) {
                if (body.foodUses() == usesBefore + 1 && stack.getCount() == before.getCount() - 1
                        && (stack.isEmpty() || ItemStack.areItemsAndComponentsEqual(before, stack))) {
                    return Step.completed(Map.of("consumed", "1", "slot", String.valueOf(slot)));
                }
                return Step.blocked("Food outcome changed or was interrupted; no automatic retry", true);
            } else if (player.getInventory().selectedSlot != slot || stack.getCount() != before.getCount()
                    || !ItemStack.areItemsAndComponentsEqual(before, stack)) {
                return Step.blocked("Food changed during use; reconcile before another request", true);
            }
            return Step.running(Map.of("useTicks", String.valueOf(player.getItemUseTime())), false);
        }
        @Override public void halt() { body.stopInputs(); }
        @Override public boolean settled() { return !body.entity().isUsingItem(); }
        boolean permits(NativePlayerBody.Intent intent) {
            if (before == null || body.foodUses() != usesBefore) return false;
            var player = body.entity();
            var stack = player.getInventory().getStack(slot);
            return stack.getCount() == before.getCount() && ItemStack.areItemsAndComponentsEqual(before, stack)
                    && (intent == NativePlayerBody.Intent.SELECT_SLOT
                    || (intent == NativePlayerBody.Intent.EAT && player.getInventory().selectedSlot == slot));
        }
    }

    /**
     * Tactical retreat/evasion: moves rapidly away from hazards or threat vectors toward a safe destination.
     * Unlike ordinary walk, departure ground is allowed to be hazardous (which necessitates the retreat),
     * but the goal and landing surface must be safe, solid, loaded, non-hazardous support.
     */
    private static final class Retreat implements SkillBody {
        final NativePlayerBody body;
        final Supplier<ActionLease> lease;
        final Vec3d start, goal, heading;
        final int blocks;
        /** The nearest it has come to its goal, and the tick it last came nearer (F-25c4dh9). */
        double best = Double.MAX_VALUE;
        int sinceNearer;
        String direction;

        Retreat(NativePlayerBody body, Supplier<ActionLease> lease, String direction, int blocks) {
            this.body = body;
            this.lease = lease;
            this.blocks = blocks;
            this.direction = direction;
            if (blocks < 1 || blocks > 3) throw new IllegalArgumentException("Native retreat is limited to 1..3 blocks");
            heading = switch (direction) {
                case "north" -> new Vec3d(0, 0, -1);
                case "south" -> new Vec3d(0, 0, 1);
                case "east" -> new Vec3d(1, 0, 0);
                case "west" -> new Vec3d(-1, 0, 0);
                // A corner's cell (F-25c6d): standing on a block's corner over lava, the block holding it up is diagonal.
                case "northeast" -> new Vec3d(1, 0, -1);
                case "northwest" -> new Vec3d(-1, 0, -1);
                case "southeast" -> new Vec3d(1, 0, 1);
                case "southwest" -> new Vec3d(-1, 0, 1);
                default -> throw new IllegalArgumentException("Retreat direction must be north, south, east, west or a diagonal between them");
            };
            start = body.entity().getPos();
            // The middle of the cell that many blocks off from the one it stands in, the cell the runtime found safe: a
            // straight block on from where it stands, off the middle of its own cell, can overlap the wall beside that cell,
            // and the retreat was refused each time it was asked for (F-25c4am: in the live pair on c432fba Echo, at a lava
            // pool's edge, its block over the lava, was held there twenty-seven minutes, its goal's work stopped as a hazard).
            BlockPos from = body.entity().getBlockPos();
            cell = from.add((int) heading.x * blocks, 0, (int) heading.z * blocks);
            // The goal's height is its cell's own floor (F-25c4ia): it moves only the level band and the line.
            goal = new Vec3d(cell.getX() + 0.5, PlayerRuntime.retreatFloor(body.entity(), cell), cell.getZ() + 0.5);
            // One test for the cell, the one that chose it (F-25c4ia): e40c20's 404 Echo, on the carpet of the cell beside its own
            // over lava, was refused its free side every tick for 102 minutes, the old test reading the ground at its own height
            // less 0.05, on a carpet that side's own air. A corner's way past is asked once, here, from the feet it began at.
            int corner = PlayerRuntime.cornerIndex(direction);
            String refused = corner >= 0 && blocks == 1 ? PlayerRuntime.cornerRefusal(body.entity(), from, corner) : PlayerRuntime.retreatRefusal(body.entity(), cell);
            if (refused != null) throw new IllegalArgumentException("Retreat needs a clear, supported, loaded non-hazardous goal");
            if (!oldSafeGoal()) {
                var player = body.entity();
                KindredMod.LOGGER.info("{} F-25c4ia: retreat {} allowed on its floor at {} ({}), the old test read {} at {}; a step of {} {}",
                        player.getName().getString(), direction, cell.toShortString(), blockName(player.getServerWorld().getBlockState(cell.down())),
                        blockName(player.getServerWorld().getBlockState(BlockPos.ofFloored(goal.x, start.y - 0.05, goal.z))),
                        BlockPos.ofFloored(goal.x, start.y - 0.05, goal.z).toShortString(),
                        String.format(java.util.Locale.ROOT, "%.2f", Math.abs(goal.y - start.y)), goal.y > start.y ? "up" : "down");
            }
        }

        /** Its goal's cell (F-25c4ia). */
        final BlockPos cell;

        /** The tick's test (F-25c4ia): the goal cell alone, by the test that chose it. */
        boolean safeGoal() {
            return PlayerRuntime.retreatRefusal(body.entity(), cell) == null;
        }

        private static String blockName(net.minecraft.block.BlockState state) {
            return net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).getPath();
        }

        /** The test before F-25c4ia, kept only to say where it would have refused: the ground at the start's height less 0.05. */
        boolean oldSafeGoal() {
            var player = body.entity();
            Vec3d goal = new Vec3d(this.goal.x, start.y, this.goal.z);
            var world = player.getServerWorld();
            BlockPos goalFeet = BlockPos.ofFloored(goal.x, goal.y, goal.z);
            BlockPos goalGround = BlockPos.ofFloored(goal.x, goal.y - 0.05, goal.z);
            if (!world.isChunkLoaded(goalFeet) || !world.isInBuildLimit(goalFeet.up()) || !world.getWorldBorder().contains(goalFeet)) return false;
            var support = world.getBlockState(goalGround);
            if (!support.isSideSolidFullSquare(world, goalGround, Direction.UP)
                    || support.isOf(Blocks.MAGMA_BLOCK) || support.isOf(Blocks.CACTUS)
                    || !world.getFluidState(goalFeet).isEmpty()) {
                return false;
            }
            var feetState = world.getBlockState(goalFeet);
            if (feetState.isOf(Blocks.FIRE) || feetState.isOf(Blocks.SOUL_FIRE) || feetState.isOf(Blocks.SWEET_BERRY_BUSH)
                    || feetState.isOf(Blocks.POWDER_SNOW) || feetState.isOf(Blocks.LAVA)) {
                return false;
            }
            var box = player.getBoundingBox().offset(goal.subtract(player.getPos()));
            return world.isSpaceEmpty(player, box);
        }

        boolean safe() {
            var player = body.entity();
            Vec3d current = player.getPos();
            if (current.squaredDistanceTo(start) > 16 || current.squaredDistanceTo(goal) > 16) return false;
            return safeGoal();
        }

        /** Ticks without coming 0.1 nearer its goal after which a retreat has no headway and ends (F-25c4dh9). */
        static final int NO_HEADWAY_TICKS = 10;
        /**
         * Whether its body stands outside the band of levels its retreat runs through (F-25c4dh9): its feet block more than
         * one below the lower or one above the higher of where it began and where it is going. A jump, in the air, or a step
         * up onto a slab, is in the band; a drop down a shaft beside it is not.
         */
        boolean offLevel(ServerPlayerEntity player) {
            int feet = player.getBlockPos().getY();
            int low = (int) Math.floor(Math.min(start.y, goal.y)) - 1, high = (int) Math.floor(Math.max(start.y, goal.y)) + 1;
            return player.isOnGround() && (feet < low || feet > high);
        }

        @Override
        public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
            if (checkpoint.isPresent()) return Step.blocked("Retreat cannot replay a saved route", true);
            if (!safe()) return Step.blocked("Retreat destination became obstructed, unsupported or unavailable", true);
            var player = body.entity();
            Vec3d delta = goal.subtract(player.getPos());
            double distance = delta.horizontalLength();
            if (distance <= 0.15) {
                body.stopInputs();
                return Step.completed(Map.of("arrived", "true", "remainingMillimeters", String.valueOf(Math.round(distance * 1000))));
            }
            // Off its goal's level, or no nearer for a while, it is going nowhere (F-25c4dh9): e40a17-7bc5b42-505-sol-120198,
            // its retreat begun by its stair tunnel, went three down the shaft beside it and pushed into the shaft's wall at
            // speed 0 for 12 s, the goal 1.13 across and three up, claiming progress each tick, until the zombies killed it.
            // In a fluid it goes slowly and is carried: the headway is not judged there (a way out of lava is F-25c6a's).
            boolean fluid = player.isInLava() || player.isTouchingWater();
            String why = fluid ? null : offLevel(player) ? "left its level"
                    : distance < best - 0.1 ? null : ++sinceNearer >= NO_HEADWAY_TICKS ? "no headway" : null;
            if (distance < best - 0.1) {
                best = distance;
                sinceNearer = 0;
            }
            if (why != null) {
                body.stopInputs();
                KindredMod.LOGGER.info("{} retreat {} {}: {} ticks no nearer, {} off, {} below its goal (F-25c4dh9)", player.getName().getString(),
                        direction, why, sinceNearer, String.format(java.util.Locale.ROOT, "%.2f", distance),
                        String.format(java.util.Locale.ROOT, "%.1f", goal.y - player.getY()));
                return Step.blocked("Retreat " + why, true);
            }
            float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
            // In lava on soul sand it wades a block in 50 to 75 ticks, 20 health: it swims, the jump held (F-25c6n36).
            boolean swims = player.isInLava() && (player.getServerWorld().getBlockState(player.getBlockPos()).isOf(Blocks.SOUL_SAND)
                    || player.getServerWorld().getBlockState(player.getBlockPos().down()).isOf(Blocks.SOUL_SAND));
            // Move with sprint to clear hazard rapidly
            if (!body.move(lease.get(), distance < 0.5 && !swims ? 0.4f : 1.0f, 0, swims, true, yaw)) {
                return Step.blocked("Movement authority denied", true);
            }
            return Step.running(Map.of("remainingMillimeters", String.valueOf(Math.round(distance * 1000))), sinceNearer == 0);
        }

        @Override public void halt() { body.stopInputs(); }
        @Override public boolean settled() { return true; }
    }

    /**
     * Out of lava to the dry ground the runtime found (F-25c6a): swimming up and across toward it, the jump held so the
     * body rises and the fluid's edge lifts it out onto the bank. The navigator never routes into lava and the retreat
     * goes one to three blocks on the level, so a body sunk in a lake of it, with lava on every side, had no way out at
     * all: each task it began was cancelled as a hazard and nothing else began (E-40c3: seed 303 Kindred at the bottom of
     * the Nether's lava sea for some 105,000 ticks). Done once out of the lava and standing; given up if the bank stops
     * being dry, solid ground.
     */
    private static final class LavaEscape implements SkillBody {
        final NativePlayerBody body;
        final Supplier<ActionLease> lease;
        final BlockPos goalFeet;
        final Vec3d goal;
        /** Onto its goal's own block and no other, to its middle: one block with lava round it, off which the way it came carried it (F-25c6n36). */
        final boolean onto;
        double best = Double.MAX_VALUE;

        LavaEscape(NativePlayerBody body, Supplier<ActionLease> lease, BlockPos goalFeet, boolean onto) {
            this.onto = onto;
            this.body = body;
            this.lease = lease;
            this.goalFeet = goalFeet;
            goal = Vec3d.ofBottomCenter(goalFeet);
            if (goal.squaredDistanceTo(body.entity().getPos()) > 24 * 24) throw new IllegalArgumentException("Lava escape is limited to 24 blocks");
            if (!dryStand()) throw new IllegalArgumentException("Lava escape needs dry, solid, loaded ground to make for");
        }

        boolean dryStand() {
            var world = body.entity().getServerWorld();
            BlockPos ground = goalFeet.down();
            if (!world.isChunkLoaded(goalFeet) || !world.isInBuildLimit(goalFeet.up()) || !world.getWorldBorder().contains(goalFeet)) return false;
            var support = world.getBlockState(ground);
            if (!support.isSideSolidFullSquare(world, ground, Direction.UP) || support.isOf(Blocks.MAGMA_BLOCK) || support.isOf(Blocks.CACTUS)) return false;
            for (BlockPos cell : new BlockPos[]{goalFeet, goalFeet.up()}) {
                if (!world.getFluidState(cell).isEmpty()) return false;
                var state = world.getBlockState(cell);
                if (state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE) || !state.getCollisionShape(world, cell).isEmpty()) return false;
            }
            return true;
        }

        @Override
        public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
            if (checkpoint.isPresent()) return Step.blocked("Lava escape cannot replay a saved route", true);
            var player = body.entity();
            Vec3d delta = goal.subtract(player.getPos());
            boolean out = !player.isInLava() && player.isOnGround();
            if (out && (!onto || delta.horizontalLength() < 0.25)) {
                body.stopInputs();
                return Step.completed(Map.of("out", "true", "remainingMillimeters", String.valueOf(Math.round(delta.length() * 1000))));
            }
            if (!dryStand()) return Step.blocked("Lava escape: the bank it made for is no longer dry, solid ground", true);
            double distance = delta.length();
            boolean closer = distance < best - 0.05;
            if (closer) best = distance;
            float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
            // Across while rising: the jump swims it up, and at the bank's wall the fluid's own edge hop lifts it over.
            if (!body.move(lease.get(), delta.horizontalLength() < 0.2 ? 0 : out ? 0.4f : 1.0f, 0, !out, !out, yaw)) {
                return Step.blocked("Movement authority denied", true);
            }
            return Step.running(Map.of("remainingMillimeters", String.valueOf(Math.round(distance * 1000))), closer);
        }

        @Override public void halt() { body.stopInputs(); }
        @Override public boolean settled() { return true; }
    }

    static final class Swap implements SkillBody {
        private final NativePlayerBody body;
        private final Supplier<ActionLease> lease;
        private final int source, target;

        Swap(NativePlayerBody body, Supplier<ActionLease> lease, int source, int target) {
            this.body = body;
            this.lease = lease;
            this.source = source;
            this.target = target;
        }

        @Override
        public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
            if (checkpoint.isPresent()) return Step.blocked("Native inventory swap cannot replay a saved step", true);
            if (source == target) return Step.blocked("Self-swap is a no-effect request", true);
            if (body.swapSlots(lease.get(), source, target)) {
                return Step.completed(Map.of("swapped", source + "<->" + target));
            }
            return Step.blocked("Native inventory swap denied", true);
        }

        @Override public void halt() { body.stopInputs(); }
        @Override public boolean settled() { return true; }
    }

    static final class Attack implements SkillBody {
        private final NativePlayerBody body;
        private final Supplier<ActionLease> lease;
        private final UUID targetId;
        private final Integer slot;

        Attack(NativePlayerBody body, Supplier<ActionLease> lease, UUID targetId, Integer slot) {
            this.body = body;
            this.lease = lease;
            this.targetId = targetId;
            this.slot = slot;
        }

        @Override
        public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
            if (checkpoint.isPresent()) return Step.blocked("Attack cannot replay a saved state", true);
            var player = body.entity();
            var target = player.getServerWorld().getEntity(targetId);
            if (!(target instanceof LivingEntity living) || !living.isAlive() || living.isRemoved()) {
                return Step.blocked("Target entity not found or dead", true);
            }
            if (!player.canInteractWithEntity(living, 0)) {
                return Step.blocked("Target entity out of reach (more than 3 blocks from the eyes to its hitbox)", true);
            }
            if (!player.canSee(living)) {
                return Step.blocked("Target entity not in line of sight", true);
            }
            float cooldown = player.getAttackCooldownProgress(0.5f);
            if (cooldown < 0.9f) {
                return Step.running(Map.of("cooldown", String.valueOf(cooldown)), false);
            }
            float targetHealthBefore = living.getHealth();
            if (body.attack(lease.get(), targetId, slot != null ? slot : -1)) {
                float damageDealt = targetHealthBefore - living.getHealth();
                return Step.completed(Map.of(
                        "hit", "true",
                        "target", targetId.toString(),
                        "damageDealt", String.valueOf(damageDealt)));
            }
            return Step.blocked("Attack execution denied by body authority", true);
        }

        @Override public void halt() { body.stopInputs(); }
        @Override public boolean settled() { return true; }
    }

    /**
     * Opens or shuts a fence gate within reach (M-01a), a use click on its near side; done once the gate stands as asked,
     * and nothing is clicked when it already does.
     */
    static final class Gate implements SkillBody {
        private final NativePlayerBody body;
        private final Supplier<ActionLease> lease;
        private final BlockPos gate;
        private final boolean open;
        private int clicked = -1, ticks;

        Gate(NativePlayerBody body, Supplier<ActionLease> lease, BlockPos gate, boolean open) {
            this.body = body;
            this.lease = lease;
            this.gate = gate.toImmutable();
            this.open = open;
        }

        @Override
        public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
            if (checkpoint.isPresent()) return Step.blocked("A gate cannot replay a saved step", true);
            ticks++;
            BlockState state = body.entity().getServerWorld().getBlockState(gate);
            if (!(state.getBlock() instanceof net.minecraft.block.FenceGateBlock)) return Step.blocked("No fence gate at " + gate.toShortString(), true);
            if (state.get(net.minecraft.block.FenceGateBlock.OPEN) == open) {
                return Step.completed(Map.of("gate", gate.toShortString(), "open", String.valueOf(open)));
            }
            if (clicked >= 0) {
                // Vanilla turns the gate on the click itself; one that has not turned a tick later did not take it.
                return ticks - clicked < 2 ? Step.running(Map.of("gate", "turning"), false)
                        : Step.blocked("The gate at " + gate.toShortString() + " did not " + (open ? "open" : "shut"), true);
            }
            if (!body.useGate(lease.get(), gate)) return Step.blocked("The gate is out of reach or the click was refused", true);
            clicked = ticks;
            return Step.running(Map.of("gate", "clicked"), false);
        }

        @Override
        public void halt() { }

        @Override
        public boolean settled() { return true; }
    }

    static final class Block implements SkillBody {
        private final NativePlayerBody body;
        private final Supplier<ActionLease> lease;
        private final int durationTicks;
        private int elapsedTicks = 0;
        private boolean started = false;

        Block(NativePlayerBody body, Supplier<ActionLease> lease, int durationTicks) {
            this.body = body;
            this.lease = lease;
            this.durationTicks = durationTicks;
        }

        @Override
        public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
            if (checkpoint.isPresent()) return Step.blocked("Shield block cannot replay a saved step", true);
            if (!started) {
                if (!body.block(lease.get(), true)) {
                    return Step.blocked("Shield block cannot be raised (no shield equipped or busy)", true);
                }
                started = true;
            }
            elapsedTicks++;
            if (elapsedTicks < durationTicks) {
                return Step.running(Map.of("blocking", "true", "remainingTicks", String.valueOf(durationTicks - elapsedTicks)), true);
            }
            body.block(lease.get(), false);
            return Step.completed(Map.of("blockedTicks", String.valueOf(elapsedTicks)));
        }

        @Override
        public void halt() {
            body.block(lease.get(), false);
            body.stopInputs();
        }

        @Override
        public boolean settled() {
            return !body.entity().isUsingItem();
        }
    }
}
