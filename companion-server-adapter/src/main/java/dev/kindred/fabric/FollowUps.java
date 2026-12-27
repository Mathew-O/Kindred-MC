package dev.kindred.fabric;

import dev.kindred.core.EditPolicy;
import dev.kindred.core.guide.MinecraftGuide;
import dev.kindred.core.guide.Need;
import dev.kindred.core.guide.NeedsAssessment;
import dev.kindred.core.guide.Objective;
import dev.kindred.core.guide.TaskQueue;
import dev.kindred.core.guide.Want;
import dev.kindred.core.survival.PlanPreferences;
import dev.kindred.core.survival.PortalRunPlanner;
import dev.kindred.core.survival.PortalRunSnapshot;
import dev.kindred.core.survival.StrongholdRunPlanner;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * In plain terms: keeps track of what an AI player still needs for the tasks ahead (food, string, feathers, a
 * bed and so on), counted from what it really carries, and fetches it in small errands: something close by on
 * the way, or a proper gathering before a big step such as the Nether trip or the dragon fight. Every errand
 * is an ordinary action; nothing is given to it.
 *
 * Technical: The follow-up queue in play, for every goal (F-25c7): what the tasks ahead need, assessed from
 * what the player holds on every pass, the chunks it can get at now, and for each task at its gate what it
 * alone still lacks. Both goals use it: the portal goal takes chunks on its way (a chicken in sight while
 * feathers are wanted for the End fight), and the End goal also gathers each task's needs at its gate, the
 * Nether trip's before going through and the End fight's before going down to the stronghold. A gate gives up
 * after half a day without progress, or half a minute with nothing to be had from where the player is. Every
 * chunk is an ordinary recorded skill; nothing is given.
 */
final class FollowUps {
    /** Half a day of game time without a gate's work getting smaller: a night for spiders to come out included. */
    static final long STALL_TICKS = 12_000;
    /** Nothing of a gate's work can be done from here at all for this long: none of the sources is in reach. */
    static final long IDLE_TICKS = 600;

    /** How the gathering at one task's gate is going. */
    private static final class Gate {
        long since = -1, idleSince = -1;
        int left;
        boolean over;
        /** Needs this gate went on without while the re-armed kit's firm tier held its food (F-25c6k7). */
        final Set<Need> waived = new HashSet<>();
    }

    /** The Nether trip's gate's own bounds, side by side: its weapon's (F-25c6j6), its kit's after a death (F-25c6k7). */
    private final GateClocks clocks = new GateClocks(IDLE_TICKS, STALL_TICKS);

    private final PortalRunCampaign campaign;
    private final Map<Objective, Gate> gates = new EnumMap<>(Objective.class);
    private StrongholdRunPlanner.Provisions provisions = StrongholdRunPlanner.Provisions.NONE;
    private Set<Objective> ahead = Set.of();

    /** Whether the Nether trip is among the tasks ahead, as last assessed (F-25c6p8: its only gold stays on till it is over). */
    boolean netherTripAhead() { return ahead.contains(Objective.NETHER_TRIP); }

    /** The follow-ups for the given goal. */
    FollowUps(PortalRunCampaign campaign) {
        this.campaign = campaign;
    }

    StrongholdRunPlanner.Provisions provisions() { return provisions; }

    /** For fixtures: what the run lacks, as an assessment would have left it. */
    void provisionsForTest(StrongholdRunPlanner.Provisions staged) { provisions = staged; }

    /** What the player holds of each need, counted from its own inventory. */
    static Map<Need, Integer> held(ServerPlayerEntity player, PortalRunSnapshot p) {
        var held = new java.util.TreeMap<Need, Integer>(Need::compare);
        var inventory = player.getInventory();
        // A bed takes three wool of one colour: wool counts by its commonest colour, so mixed wool does not pass for a bed's.
        var wool = new HashMap<Item, Integer>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            if (stack.isIn(net.minecraft.registry.tag.ItemTags.WOOL)) {
                wool.merge(stack.getItem(), stack.getCount(), Integer::sum);
                continue;
            }
            Need need = stack.isOf(Items.BOW) ? Need.BOW
                    : stack.isOf(Items.ARROW) || stack.isOf(Items.SPECTRAL_ARROW) || stack.isOf(Items.TIPPED_ARROW) ? Need.ARROWS
                    : stack.isOf(Items.WATER_BUCKET) ? Need.WATER_BUCKET
                    : stack.isOf(Items.STRING) ? Need.STRING
                    : stack.isOf(Items.FEATHER) ? Need.FEATHERS
                    : stack.isOf(Items.FLINT) ? Need.FLINT
                    : stack.isOf(Items.STICK) ? Need.STICKS
                    : stack.isOf(Items.COBBLESTONE) || stack.isOf(Items.COBBLED_DEEPSLATE) || stack.isOf(Items.NETHERRACK) ? Need.BLOCKS
                    : stack.isIn(net.minecraft.registry.tag.ItemTags.BEDS) ? Need.BED : null;
            if (need != null) held.merge(need, stack.getCount(), Integer::sum);
        }
        wool.values().stream().max(Integer::compare).ifPresent(most -> held.put(Need.WOOL, most));
        // Gold: ingots, and nuggets nine to an ingot; a piece of gold armour, worn or carried.
        int nuggets = inventory.count(Items.GOLD_NUGGET);
        held.put(Need.GOLD, inventory.count(Items.GOLD_INGOT) + nuggets / 9);
        int gold = 0;
        for (int slot = 0; slot < inventory.size(); slot++) if (golden(inventory.getStack(slot))) gold++;
        held.put(Need.GOLD_ARMOR, gold);
        held.put(Need.SHIELD, p.shields());
        held.put(Need.FOOD, p.edibleFood());
        int swords = 0;
        for (int slot = 0; slot < inventory.size(); slot++) if (ironOrBetter(inventory.getStack(slot))) swords++;
        held.put(Need.IRON_SWORD, swords);
        return held;
    }

    /**
     * Every want for the tasks ahead: their requirements, what the strategist queued, and what a habit kept in this
     * world adds (more food for the Nether trip when the player has learned it needs more).
     */
    private List<Want> wants(TaskQueue queue, Set<Objective> ahead) {
        var wants = new ArrayList<>(queue.wants(ahead));
        // A piece of gold for the Nether, so piglins leave the player alone (E-07e): taken as the chance comes, not
        // gathered before going through (a staying-alive want has no gate), gold from the Nether's own ore.
        if (ahead.contains(Objective.NETHER_TRIP)) {
            wants.add(new Want(Need.GOLD_ARMOR, 1, Objective.SURVIVAL, "a piece of gold worn keeps piglins from attacking"));
        }
        // A manhunt's hunter makes its kit first (M-02a): an iron sword and a shield, then the hunt.
        if (campaign.huntersKit()) {
            wants.add(new Want(Need.IRON_SWORD, 1, Objective.SURVIVAL, "a hunter's kit: an iron sword"));
            wants.add(new Want(Need.SHIELD, 1, Objective.SURVIVAL, "a hunter's kit: a shield"));
        }
        // A bed of its own for the nights away from home (E-70a): a standing want, taken as the chance comes; wanted first
        // thing after a night spent holed up for want of one.
        if (campaign.bedWanted()) {
            wants.add(new Want(Need.BED, 1, Objective.SURVIVAL, campaign.bedUrgent()
                    ? "a bed wanted first thing: last night was spent holed up for want of one" : "a bed of its own for the nights away from home"));
        }
        if (ahead.contains(Objective.NETHER_TRIP) && campaign.preferences().has(PlanPreferences.Habit.MORE_FOOD)) {
            wants.add(new Want(Need.FOOD, StrongholdRunPlanner.PREP_FOOD + PlanPreferences.EXTRA_FOOD, Objective.NETHER_TRIP,
                    "a habit kept in this world: more food"));
        }
        return wants;
    }

    /**
     * The queue for this pass: the strategist's wants settled against what the player holds, the tasks {@code ahead}
     * broken into chunks, those it can get at now, and for each task whose gate it stands at ({@code atGate}), what
     * that task alone still lacks, while its gathering has neither stalled nor ended. {@code onTheWay} keeps the
     * chunks at hand to those that spend nothing another task is short of (the portal's route plans its own iron and
     * wood). {@code armed}: a sword or an axe of stone or better held, for the Nether trip's gate (F-25c6j6).
     */
    StrongholdRunPlanner.Provisions assess(ServerPlayerEntity player, PortalRunSnapshot p, Set<Objective> ahead, Set<Objective> atGate,
                                           int swordTier, boolean onTheWay, boolean armed) {
        this.ahead = Set.copyOf(ahead);
        var held = heldNow(player, p);
        TaskQueue queue = campaign.queue().settle(held, ahead);
        campaign.queue(queue);
        var all = wants(queue, ahead);
        var chunks = NeedsAssessment.chunks(all, held);
        campaign.wanted(items(chunks));
        long now = campaign.lastTick();
        var gated = new EnumMap<Objective, List<NeedsAssessment.Chunk>>(Objective.class);
        for (Objective objective : atGate) {
            Gate gate = gates.computeIfAbsent(objective, key -> new Gate());
            if (gate.over) continue;
            var own = NeedsAssessment.chunks(all.stream().filter(w -> w.objective() == objective && !gate.waived.contains(w.need())).toList(), held);
            int left = own.stream().mapToInt(NeedsAssessment.Chunk::count).sum();
            if (gate.since < 0 || left < gate.left) {
                gate.since = now;
                gate.left = left;
            } else if (!own.isEmpty() && now - gate.since > STALL_TICKS) {
                if (firmHolds(objective)) {
                    own = waiveButFood(gate, own, player, "gathering for " + objective.words() + " has stalled");
                    gate.since = now;
                    gate.left = own.stream().mapToInt(NeedsAssessment.Chunk::count).sum();
                } else {
                    end(objective, player, "gathering for " + objective.words() + " has stalled");
                    continue;
                }
            }
            if (!own.isEmpty()) gated.put(objective, own);
        }
        // After a death, the kit the first crossing had (F-25c6k7): its tiers' clocks decide what is still wanted.
        List<String> kitWanted = List.of();
        if (atGate.contains(Objective.NETHER_TRIP)) {
            var pass = clocks.pass(now, campaign.deaths(), armed, p.shields() == 0, p.chestArmorTier() < 3, p.ironIngots(), p.rawIron());
            weaponLine(pass.weapon(), player);
            var verdict = pass.kit();
            kitWanted = verdict.wanted();
            if (verdict.kept()) {
                KindredMod.LOGGER.info("F-25c6k7c: {} keeps on for an iron chestplate where it was given up before: {} since its death, a shield {}, iron {} and {} raw (tick {})",
                        player.getName().getString(), campaign.lastDeath().filter(d -> d.facts() != null).map(d -> (player.getServerWorld().getTime() - d.facts().time()) / 1200 + " minutes").orElse("some time"),
                        p.shields() == 0 ? "still to make" : "had", p.ironIngots(), p.rawIron(), now);
            }
            // TRIAL ONLY (F-25c4gt): once a life each, where main would have gone on without its kit, and when it has both.
            if (verdict.wouldHaveCrossed() != null) {
                long since = clocks.kit.sinceOpened(now);
                KindredMod.LOGGER.info("F-25c4gt: {} would have crossed by main's {}, lacking {}: holds for them ({} ticks since its gate opened after its death, tick {})",
                        player.getName().getString(), since > KitHold.FIRM_TICKS ? "firm deadline" : "chestplate's stall clock",
                        String.join(" and ", verdict.wouldHaveCrossed().stream().map(KitHold::words).toList()), since, now);
            }
            if (verdict.hasBoth()) {
                KindredMod.LOGGER.info("F-25c4gt: {} has both a shield and an iron chestplate, {} ticks since its gate opened after its death ({} since its death; tick {})",
                        player.getName().getString(), clocks.kit.sinceOpened(now),
                        campaign.lastDeath().filter(d -> d.facts() != null).map(d -> (player.getServerWorld().getTime() - d.facts().time()) + " ticks").orElse("some time"), now);
            }
            if (verdict.deadline()) {
                // Everything still missing is waived together, the trip's food with the kit, in one line.
                var left = new ArrayList<String>();
                for (String item : verdict.waived()) left.add(KitHold.words(item));
                for (var chunk : gated.getOrDefault(Objective.NETHER_TRIP, List.of())) left.add(chunk.count() + " " + chunk.need().words(chunk.count()));
                Gate gate = gates.computeIfAbsent(Objective.NETHER_TRIP, key -> new Gate());
                gate.over = true;
                gated.remove(Objective.NETHER_TRIP);
                if (!left.isEmpty()) {
                    KindredMod.LOGGER.info("{}: {}; goes on without, for the Nether trip: {} (F-25c6k7)", player.getName().getString(), verdict.why(),
                            String.join(", ", left));
                }
            } else if (!verdict.waived().isEmpty()) {
                KindredMod.LOGGER.info("{}: {}; goes on without, for the Nether trip: {} (F-25c6k7)", player.getName().getString(), verdict.why(),
                        String.join(", ", verdict.waived().stream().map(KitHold::words).toList()));
            }
        }
        provisions = new StrongholdRunPlanner.Provisions(chunks, gated, atHand(player, p, swordTier, chunks, onTheWay), held, spareOver, kitWanted,
                clocks.weapon.over());
        return provisions;
    }

    /** Its shield waits for day, its chestplate having the turn (F-25c4gg): the shield's own clock stands meanwhile. */
    void shieldPassedOver() { clocks.kit.passOver(); }

    /** The task at this gate has begun, or its gathering is given up: what it still lacks goes unmet. */
    void end(Objective objective, ServerPlayerEntity player, String why) {
        Gate gate = gates.computeIfAbsent(objective, key -> new Gate());
        if (gate.over) return;
        gate.over = true;
        var left = provisions.gated().getOrDefault(objective, List.of());
        if (!left.isEmpty()) {
            KindredMod.LOGGER.info("{}: {}; goes on without, for {}: {}", player.getName().getString(), why, objective.words(),
                    String.join(", ", left.stream().map(c -> c.count() + " " + c.need().words(c.count())).toList()));
        }
    }

    /** The re-armed kit's firm tier holds the Nether trip's food from the gate's own clocks (F-25c6k7). */
    private boolean firmHolds(Objective objective) {
        return objective == Objective.NETHER_TRIP && clocks.kit.firm();
    }

    /**
     * The gate's stall or idle clock while the firm tier holds (F-25c6k7): all but the trip's food is gone on without, in
     * the gate's own line; the food stays wanted, until the firm deadline.
     */
    private List<NeedsAssessment.Chunk> waiveButFood(Gate gate, List<NeedsAssessment.Chunk> own, ServerPlayerEntity player, String why) {
        var kept = new ArrayList<NeedsAssessment.Chunk>();
        var gone = new ArrayList<String>();
        for (var chunk : own) {
            if (chunk.need() == Need.FOOD) {
                kept.add(chunk);
            } else {
                gate.waived.add(chunk.need());
                gone.add(chunk.count() + " " + chunk.need().words(chunk.count()));
            }
        }
        if (!gone.isEmpty()) {
            KindredMod.LOGGER.info("{}: {}; goes on without, for the Nether trip: {}", player.getName().getString(), why, String.join(", ", gone));
        }
        return kept;
    }

    /** A new gate for this task: its gathering is due again (the Nether trip, back for more eyes). */
    void reopen(Objective objective) {
        gates.remove(objective);
        if (objective == Objective.NETHER_TRIP) {
            clocks.reset();
            spareOver = false;
            spareSince = -1;
            spareIdleSince = -1;
        }
    }

    /** The weapon's clock started, or its weapon given up (F-25c6j6): a line for each, once. */
    private void weaponLine(WeaponHold.Verdict verdict, ServerPlayerEntity player) {
        String name = player.getName().getString();
        if (verdict == WeaponHold.Verdict.START) {
            KindredMod.LOGGER.info("{}: no weapon as Prepare's gate opens; {} ticks to have one before it goes on without (F-25c6j6)", name,
                    WeaponHold.BOUND_TICKS);
        } else if (verdict == WeaponHold.Verdict.THROUGH) {
            KindredMod.LOGGER.info("{}: none had in {} ticks since Prepare's gate opened; goes on without, for the Nether trip: a weapon (F-25c6j6)",
                    name, WeaponHold.BOUND_TICKS);
        }
    }

    /**
     * A pass that came to Prepare's sword step (F-25c6j6): {@code nothingToDo}, neither it nor any step after it gave a task.
     * Idle so for {@link #IDLE_TICKS} in all, a move elsewhere for a weapon's makings, inside the weapon's own bound.
     */
    void weapon(ServerPlayerEntity player, boolean nothingToDo) {
        if (!clocks.weapon.move(campaign.lastTick(), nothingToDo)) return;
        KindredMod.LOGGER.info("{}: nothing toward a weapon to be had here; a move elsewhere for its makings ({} of {}) (F-25c6j6)",
                player.getName().getString(), clocks.weapon.moves(), WeaponHold.MOVES);
        campaign.moveForWeapon(player, clocks.weapon.moves());
    }

    /** The spare pickaxe's gathering given up for this trip (F-25c6j5). */
    private boolean spareOver;
    private long spareSince = -1, spareIdleSince = -1;
    private int spareLeft = Integer.MAX_VALUE;

    /**
     * A pass that came to the spare pickaxe's steps (F-25c6j5), on the gates' own clocks: given up after
     * {@link #STALL_TICKS} without its work getting smaller (stone toward three, then the pickaxe), or {@link #IDLE_TICKS}
     * with no step of it to take from here; never while a step of it is taken and its work shrinks. On earned e40c9 Echo,
     * Kindred and Sol waited in Prepare for its spare pickaxe to the run's end, 53, 21 and 53 minutes.
     */
    void spare(ServerPlayerEntity player, int pickaxes, int stone, boolean worked) {
        if (spareOver || pickaxes >= 2) return;
        long now = campaign.lastTick();
        int left = 1 + Math.max(0, 3 - stone);
        if (spareSince < 0 || left < spareLeft) {
            spareSince = now;
            spareLeft = left;
        }
        if (worked) spareIdleSince = -1;
        else if (spareIdleSince < 0) spareIdleSince = now;
        String why = now - spareSince > STALL_TICKS ? "gathering for a spare pickaxe has stalled"
                : spareIdleSince >= 0 && now - spareIdleSince > IDLE_TICKS ? "nothing more for a spare pickaxe to be had here" : null;
        if (why == null) return;
        spareOver = true;
        KindredMod.LOGGER.info("{}: {}; goes on without, for the Nether trip: a spare pickaxe (F-25c6j5)", player.getName().getString(), why);
    }

    /** For fixtures: the spare pickaxe given up already, as {@link #spare} gives it up. */
    void spareGivenUpForTest() { spareOver = true; }

    /** A pass at {@code objective}'s gate that found nothing of its work to do from here; a pass that did, {@code worked}. */
    void idle(Objective objective, ServerPlayerEntity player, boolean worked) {
        Gate gate = gates.computeIfAbsent(objective, key -> new Gate());
        long now = campaign.lastTick();
        if (worked) gate.idleSince = -1;
        else if (gate.idleSince < 0) gate.idleSince = now;
        else if (now - gate.idleSince > IDLE_TICKS) {
            String why = "nothing more for " + objective.words() + " to be had here";
            if (firmHolds(objective)) {
                // The firm tier holds the food (F-25c6k7): the rest is gone on without, the food waits for its deadline.
                var own = provisions.gated().getOrDefault(objective, List.of());
                waiveButFood(gate, own, player, why);
                gate.idleSince = now;
            } else {
                end(objective, player, why);
            }
        }
    }

    /** The items the chunks gather, kept rather than dropped and walked back for. */
    private static Set<Item> items(List<NeedsAssessment.Chunk> chunks) {
        var items = new HashSet<Item>();
        for (var chunk : chunks) {
            switch (chunk.need().name()) {
                case "STRING" -> items.add(Items.STRING);
                case "FEATHERS" -> items.add(Items.FEATHER);
                case "FLINT" -> items.add(Items.FLINT);
                case "ARROWS" -> items.add(Items.ARROW);
                case "BOW" -> items.add(Items.BOW);
                case "WOOL" -> Registries.ITEM.iterateEntries(net.minecraft.registry.tag.ItemTags.WOOL).forEach(e -> items.add(e.value()));
                case "BED" -> Registries.ITEM.iterateEntries(net.minecraft.registry.tag.ItemTags.BEDS).forEach(e -> items.add(e.value()));
                case "GOLD" -> { items.add(Items.GOLD_INGOT); items.add(Items.GOLD_NUGGET); }
                case "GOLD_ARMOR" -> items.addAll(GOLDEN);
                default -> { }
            }
        }
        return items;
    }

    /** The four pieces of gold armour. */
    /**
     * How far it goes for gold ore: as for any need, what is at hand unless it is due; but in the Nether with no gold on,
     * where piglins turn on it, the gold is wanted now.
     */
    private static int goldRadius(ServerPlayerEntity player, boolean due) {
        boolean bare = true;
        for (var piece : player.getArmorItems()) bare &= !golden(piece);
        return due || bare && player.getServerWorld().getRegistryKey() == World.NETHER ? 48 : 12;
    }

    static final Set<Item> GOLDEN = Set.of(Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS);

    /** A sword of iron or better: what a hunter's kit asks for. */
    static boolean ironOrBetter(ItemStack stack) {
        return stack.isOf(Items.IRON_SWORD) || stack.isOf(Items.DIAMOND_SWORD) || stack.isOf(Items.NETHERITE_SWORD);
    }

    /** A piece of golden armour, as worn to keep piglins calm. */
    static boolean golden(ItemStack stack) {
        return GOLDEN.contains(stack.getItem());
    }

    private static boolean ashore(ServerPlayerEntity player) {
        return player.getWorld().getRegistryKey() == World.OVERWORLD && !(player.getVehicle() instanceof net.minecraft.entity.vehicle.BoatEntity);
    }

    private static int wood(ServerPlayerEntity player) {
        int planks = 0, logs = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isIn(net.minecraft.registry.tag.ItemTags.PLANKS)) planks += stack.getCount();
            else if (stack.isIn(net.minecraft.registry.tag.ItemTags.LOGS)) logs += stack.getCount();
        }
        return planks + 4 * logs;
    }

    private static int boats(ServerPlayerEntity player) {
        int boats = player.getVehicle() instanceof net.minecraft.entity.vehicle.BoatEntity ? 1 : 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) if (inventory.getStack(slot).getItem() instanceof net.minecraft.item.BoatItem) boats++;
        return boats;
    }

    /**
     * The chunks the player can get at now: a chicken in sight while feathers are wanted, a spider it can take on or a
     * cobweb seen while string is, gravel close by while flint is, a craft whose inputs are all needs it holds; and,
     * except on the portal goal's way ({@code onTheWay}), wood for sticks beyond a boat's, iron and wood for a shield,
     * an empty bucket by water. Nothing from a boat or outside the Overworld but crafting.
     */
    private Set<Need> atHand(ServerPlayerEntity player, PortalRunSnapshot p, int swordTier, List<NeedsAssessment.Chunk> chunks, boolean onTheWay) {
        var at = new java.util.TreeSet<Need>(Need::compare);
        boolean ashore = ashore(player);
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        // Nothing that digs, or leads below ground or into water, before it has a pickaxe (F-25c6k15a): on e40c12's 303
        // Kindred went for gravel for flint in its first minute, dug it from under itself and never got out of the pit.
        boolean pickaxe = player.getInventory().containsAny(stack -> stack.isIn(net.minecraft.registry.tag.ItemTags.PICKAXES));
        heldBack.clear();
        for (var chunk : chunks) {
            switch (chunk.need().name()) {
                case "FEATHERS" -> {
                    if (ashore && !world.getEntitiesByClass(ChickenEntity.class, player.getBoundingBox().expand(16, 6, 16),
                            chicken -> chicken.isAlive() && !chicken.isBaby() && player.canSee(chicken)).isEmpty()) at.add(Need.FEATHERS);
                }
                case "WOOL" -> {
                    // A bed wanted first thing (E-70a): a sheep farther off is worth the walk.
                    int reach = campaign.bedUrgent() ? 40 : 16;
                    if (ashore && !world.getEntitiesByClass(net.minecraft.entity.passive.SheepEntity.class, player.getBoundingBox().expand(reach, 6, reach),
                            sheep -> sheep.isAlive() && !sheep.isBaby() && player.canSee(sheep)).isEmpty()) at.add(Need.WOOL);
                }
                case "STRING" -> {
                    boolean spider = swordTier >= 2 && player.getHealth() >= 14 && !world.getEntitiesByClass(SpiderEntity.class,
                            player.getBoundingBox().expand(16, 8, 16), mob -> mob.isAlive() && player.canSee(mob)).isEmpty();
                    boolean web = swordTier >= 1 && campaign.knowledge().nearest(world, WorldKnowledge.Kind.COBWEB, feet,
                            b -> b.getSquaredDistance(feet) <= 16 * 16 && world.getBlockState(b).isOf(Blocks.COBWEB)).isPresent();
                    if (ashore && (spider || web && pickaxe)) at.add(Need.STRING);
                    else if (ashore && web) heldBack.add(Need.STRING);
                }
                case "FLINT" -> {
                    boolean gravel = campaign.knowledge().nearest(world, WorldKnowledge.Kind.GRAVEL, feet,
                            b -> b.getSquaredDistance(feet) <= 12 * 12 && gravelAtHand(player, world, b)).isPresent();
                    if (ashore && (gravel || player.getInventory().count(Items.GRAVEL) > 0)) {
                        if (pickaxe) at.add(Need.FLINT);
                        else {
                            heldBack.add(Need.FLINT);
                            if (campaign.lastTick() - flintHeldSaidAt >= 1200) {
                                flintHeldSaidAt = campaign.lastTick();
                                KindredMod.LOGGER.info("{} leaves the gravel at hand for later: no pickaxe yet (F-25c6k15a)", player.getName().getString());
                            }
                        }
                    }
                }
                case "STICKS" -> {
                    // Not from the wood a boat still wants: the water on the way comes first.
                    int keep = boats(player) == 0 ? StrongholdRunPlanner.BOAT_PLANKS : 0;
                    if (!onTheWay && wood(player) >= keep + 2) at.add(Need.STICKS);
                }
                case "SHIELD" -> { if (!onTheWay && p.ironIngots() >= 1 && wood(player) >= 6) at.add(Need.SHIELD); }
                case "IRON_SWORD" -> { if (!onTheWay && p.ironIngots() >= 2 && player.getInventory().count(Items.STICK) >= 1) at.add(Need.IRON_SWORD); }
                // Nether gold ore close by with a pickaxe to mine it, or nuggets enough for an ingot: in any dimension.
                // Not ore with a piglin about, which mining gold would turn on the player.
                case "GOLD" -> {
                    // In the Overworld (F-25c6p8): gold ore seen on its way, raw gold to smelt, or the furnace's gold; never
                    // hunted for, and never the crossing held: the portal's own step follows as soon as none is at hand.
                    if (player.getWorld().getRegistryKey() == World.OVERWORLD) {
                        if (player.getInventory().count(Items.GOLD_NUGGET) >= 9 || overworldGold(body(player), world, feet) != null) at.add(Need.GOLD);
                        else goldDetourEnded(player);
                        continue;
                    }
                    int near = goldRadius(player, false);
                    boolean ore = goldFirst(player)
                            && player.getInventory().containsAny(stack -> stack.isIn(net.minecraft.registry.tag.ItemTags.PICKAXES))
                            && campaign.knowledge().nearest(world, WorldKnowledge.Kind.NETHER_GOLD_ORE, feet,
                            b -> b.getSquaredDistance(feet) <= near * near && world.getBlockState(b).isOf(Blocks.NETHER_GOLD_ORE)
                                    && RoamingEdits.clearOfPiglins(world, b)).isPresent();
                    if (ore || player.getInventory().count(Items.GOLD_NUGGET) >= 9) at.add(Need.GOLD);
                    else goldNotOffered(player, world, feet, near);
                }
                case "WATER_BUCKET" -> {
                    // Not water its fetch leaves for daylight (F-25c4fe): a lake over its tunnel at night came ahead of a pickaxe
                    // it had all it needed for, and could not be filled from.
                    if (!onTheWay && ashore && player.getInventory().count(Items.BUCKET) > 0) {
                        var later = campaign.waterLeftForDaylight(player);
                        if (campaign.knowledge().nearest(world, WorldKnowledge.Kind.WATER, feet,
                                b -> b.getSquaredDistance(feet) <= 16 * 16 && !later.test(b)).isPresent()) at.add(Need.WATER_BUCKET);
                        else campaign.knowledge().nearest(world, WorldKnowledge.Kind.WATER, feet, b -> b.getSquaredDistance(feet) <= 16 * 16)
                                .ifPresent(left -> waterLeft(player, left));
                    }
                }
                default -> { }
            }
        }
        return at;
    }

    /** Within this of where it stands, a seen gold ore is on its way (F-25c6p8): never further, never looked for. */
    static final int GOLD_ON_THE_WAY = 16;
    /** Ingots' worth of gold for golden boots (F-25c6p4's recipe). */
    static final int BOOTS_GOLD = 4;

    /** What the Overworld's gold step would do now (F-25c6p8), and why, or null for nothing. */
    private record OverworldGold(String what, BlockPos ore) { }

    /** The body this follow-up runs for, as the campaign has it. */
    private NativePlayerBody body(ServerPlayerEntity player) {
        return campaign.bodyFor(player);
    }

    /** Ingots' worth of gold held, raw gold and nuggets counted: raw as an ingot each, nine nuggets an ingot. */
    static int goldWorth(ServerPlayerEntity player) {
        var inventory = player.getInventory();
        return inventory.count(Items.GOLD_INGOT) + inventory.count(Items.RAW_GOLD) + inventory.count(Items.GOLD_NUGGET) / 9;
    }

    /** Whether it holds or wears any piece of gold armour. */
    static boolean goldPiece(ServerPlayerEntity player) {
        var inventory = player.getInventory();
        // The whole inventory, its armour slots in it.
        for (int slot = 0; slot < inventory.size(); slot++) if (golden(inventory.getStack(slot))) return true;
        return false;
    }

    private static boolean ironPickaxe(ServerPlayerEntity player) {
        return player.getInventory().containsAny(stack -> stack.isOf(Items.IRON_PICKAXE) || stack.isOf(Items.DIAMOND_PICKAXE) || stack.isOf(Items.NETHERITE_PICKAXE));
    }

    /**
     * The Overworld's gold step now (F-25c6p8), with no golden piece held: the furnace's gold ingots taken out, raw gold
     * smelting waited for, raw gold smelted (beside raw iron it smelts anyway, or with all four), else, with an iron
     * pickaxe and under four ingots' worth, a seen gold ore within {@link #GOLD_ON_THE_WAY} mined. Null for none.
     */
    private OverworldGold overworldGold(NativePlayerBody body, net.minecraft.server.world.ServerWorld world, BlockPos feet) {
        if (body == null) return null;
        var player = body.entity();
        if (goldPiece(player)) return null;
        var inventory = player.getInventory();
        if (campaign.takeSmelted(body, Items.GOLD_INGOT).isPresent()) return new OverworldGold("take", null);
        // Waited for only while it burns, and at most GOLD_WAIT a spell: a cold furnace, or one held up by what is in it,
        // never holds the crossing (the lead's review). Past either, said once, and on to the next step.
        if (campaign.smelting(body, Items.RAW_GOLD) && !goldWaitOver) {
            long now = campaign.lastTick();
            if (goldWaitSince < 0) goldWaitSince = now;
            boolean lit = campaign.smeltingLit(body, Items.RAW_GOLD);
            if (lit && now - goldWaitSince <= GOLD_WAIT) return new OverworldGold("wait", null);
            goldWaitOver = true;
            KindredMod.LOGGER.info("{} F-25c6p8: no more waiting at its furnace for its gold: {}; on", player.getName().getString(),
                    lit ? "waited " + GOLD_WAIT + " ticks" : "the furnace has gone cold");
        }
        int raw = inventory.count(Items.RAW_GOLD);
        if (raw > 0 && (goldWorth(player) >= BOOTS_GOLD || inventory.count(Items.RAW_IRON) > 0)) return new OverworldGold("smelt", null);
        if (!ironPickaxe(player) || goldWorth(player) >= BOOTS_GOLD) return null;
        var ore = campaign.knowledge().nearest(world, WorldKnowledge.Kind.GOLD_ORE, feet,
                b -> b.getSquaredDistance(feet) <= GOLD_ON_THE_WAY * GOLD_ON_THE_WAY && isGoldOre(world, b));
        return ore.map(b -> new OverworldGold("mine", b)).orElse(null);
    }

    private static boolean isGoldOre(net.minecraft.server.world.ServerWorld world, BlockPos b) {
        var state = world.getBlockState(b);
        return state.isOf(Blocks.GOLD_ORE) || state.isOf(Blocks.DEEPSLATE_GOLD_ORE);
    }

    /** When this spell of the Overworld's gold step began (F-25c6p8), or -1; its first line said. */
    private long goldDetourSince = -1;
    /** The most it waits at its furnace for its gold, in ticks, a spell. */
    static final long GOLD_WAIT = 1000;
    /** When its wait at the furnace began, or -1; and whether this spell's wait is over. */
    private long goldWaitSince = -1;
    private boolean goldWaitOver;

    private Optional<PortalRunCampaign.Task> overworldGoldStep(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        var step = overworldGold(body, world, player.getBlockPos());
        if (step == null) return Optional.empty();
        Optional<PortalRunCampaign.Task> task = switch (step.what()) {
            case "take" -> campaign.takeSmelted(body, Items.GOLD_INGOT);
            case "wait" -> Optional.of(new PortalRunCampaign.Task("native_wait", java.util.Map.of("seconds", "1"), "Wait by the furnace for its gold"));
            case "smelt" -> campaign.smeltItem(body, Items.RAW_GOLD, player.getInventory().count(Items.RAW_GOLD), "Smelt raw gold");
            default -> campaign.gather(body, WorldKnowledge.Kind.GOLD_ORE, GOLD_ON_THE_WAY, "gold ore on its way", b -> isGoldOre(world, b));
        };
        // Its lines only for an act given (the lead's review): gather skips ore it set aside, cannot reach or finds dangerous.
        if (task.isEmpty()) return task;
        if (goldDetourSince < 0) {
            goldDetourSince = campaign.lastTick();
            int seen = (int) campaign.knowledge().count(WorldKnowledge.Kind.GOLD_ORE);
            KindredMod.LOGGER.info("{} F-25c6p8: gold on its way: {} ({} gold ore seen, {} ingots' worth held)", player.getName().getString(),
                    step.what().equals("mine") ? "gold ore " + String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(step.ore().getSquaredDistance(player.getBlockPos()))) + " off taken"
                            : step.what().equals("smelt") ? "raw gold smelted at its furnace" : "its furnace's gold", seen, goldWorth(player));
        }
        // The crossing's own act, by name for a gate to count: once for each ore it goes for.
        if (step.what().equals("mine") && !step.ore().equals(goldOreSaid)) {
            goldOreSaid = step.ore();
            KindredMod.LOGGER.info("{} F-25c6p8: mines the gold on its way, {} off, for the boots ({} ingots' worth held)", player.getName().getString(),
                    String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(step.ore().getSquaredDistance(player.getBlockPos()))), goldWorth(player));
        }
        return task;
    }

    /** The last ore F-25c6p8's mining line was said for. */
    private BlockPos goldOreSaid;
    /** Whether this Overworld spell's crossing line was said (F-25c6p8). */
    private boolean crossingSaid;

    /**
     * Going through to the Nether (F-25c6p8), said once a crossing: with gold on, or without and why: no iron pickaxe, no
     * gold ore seen, or short of four ingots' worth (it crosses for gold with fewer, the crossing never held).
     */
    void crossing(ServerPlayerEntity player) {
        if (player.getWorld().getRegistryKey() != World.OVERWORLD) {
            // Out of the Overworld: the next spell's clock and wait start afresh, not counting the trip.
            crossingSaid = false;
            goldDetourSince = -1;
            goldWaitSince = -1;
            goldWaitOver = false;
            return;
        }
        if (crossingSaid) return;
        crossingSaid = true;
        String worn = null;
        for (var slot : java.util.List.of(net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST,
                net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET)) {
            if (golden(player.getEquippedStack(slot))) worn = Registries.ITEM.getId(player.getEquippedStack(slot).getItem()).getPath();
        }
        if (worn != null) {
            KindredMod.LOGGER.info("{} F-25c6p8: crosses with gold on ({})", player.getName().getString(), worn);
            return;
        }
        int seen = (int) campaign.knowledge().count(WorldKnowledge.Kind.GOLD_ORE);
        var inventory = player.getInventory();
        String why = goldPiece(player) ? "a golden piece carried, not worn" : goldWorth(player) >= BOOTS_GOLD ? "four ingots' worth not made into boots"
                : !ironPickaxe(player) ? "no iron pickaxe" : seen == 0 && inventory.count(Items.RAW_GOLD) + inventory.count(Items.GOLD_INGOT) == 0
                ? "no gold ore seen" : "short of four ingots' worth";
        KindredMod.LOGGER.info("{} F-25c6p8: crosses for gold with fewer than four ingots: {} ingots' worth, {} gold ore seen; {}",
                player.getName().getString(), goldWorth(player), seen, why);
    }

    /** The gold step's spell over (F-25c6p8): how many ticks it took, and what it holds. */
    private void goldDetourEnded(ServerPlayerEntity player) {
        if (goldDetourSince < 0) return;
        KindredMod.LOGGER.info("{} F-25c6p8: gold on its way done after {} ticks: {} ingots' worth held, {}", player.getName().getString(),
                campaign.lastTick() - goldDetourSince, goldWorth(player), goldPiece(player) ? "a golden piece made" : "no golden piece");
        goldDetourSince = -1;
        goldWaitSince = -1;
    }

    /** When its bucket was last kept from being put at hand by water left for daylight (F-25c4fe); a gap this long ends the spell. */
    private long waterLeftAt = Long.MIN_VALUE / 2;
    private static final int WATER_LEFT_GAP = 600;

    /** One line a spell: all the water it knows close by waits for daylight, so its bucket is not at hand (F-25c4fe). Log only. */
    private void waterLeft(ServerPlayerEntity player, BlockPos nearest) {
        long now = campaign.lastTick();
        if (now - waterLeftAt > WATER_LEFT_GAP) {
            KindredMod.LOGGER.info("F-25c4fe: {} at {} leaves its bucket for daylight: the water it knows close by, nearest {}, is under the open sky and it is below ground at night (tick {})",
                    player.getName().getString(), player.getBlockPos().toShortString(), nearest.toShortString(), now);
        }
        waterLeftAt = now;
    }

    /**
     * Whether it may go for gold ore now: no piglin about it, as before; or, a piglin seen and no gold worn (F-25c6p), to
     * ore clear of every piglin, which the gold step's own search keeps to ({@code clearOfPiglins}). The break itself is
     * still refused with a piglin about it then ({@code RoamingEdits.breakDenial}): held from the fortress within the
     * piglins' notice, it never went for the ore clear of them, and never wore gold.
     */
    /**
     * Gravel it remembers at {@code cell}, as the flint step's "at hand" takes it (F-22c135j2): in its sight (a sight line from
     * its eyes reaches the cell), what it sees there; out of its sight, the memory stands, and the walk to it finds out, j1's
     * arrival letting it go if it is gone. Before, the block was read from the world wherever the player was: in the corpus
     * gates on 406749ef, 5 reads in 6 runs found a remembered gravel cell changed out of its sight.
     */
    private boolean gravelAtHand(ServerPlayerEntity player, net.minecraft.server.world.ServerWorld world, net.minecraft.util.math.BlockPos cell) {
        boolean inSight = WorldKnowledge.looks(player, 1).firstSeen(java.util.List.of(cell), p -> true).isPresent();
        if (!inSight && player.getServer().getTicks() - gravelRememberedSaid >= 20) {
            gravelRememberedSaid = player.getServer().getTicks();
            KindredMod.LOGGER.info("F-22c135j2: {} gravel at {} out of its sight: remembered, not read", player.getName().getString(), cell.toShortString());
        }
        return MemoryReads.rememberedOrSeen(inSight, () -> world.getBlockState(cell).isOf(Blocks.GRAVEL));
    }

    /** When it last said it leaves gravel for want of a pickaxe, in its campaign's ticks (F-25c6k15a, log only). */
    private long flintHeldSaidAt = Long.MIN_VALUE / 2;

    /** When F-22c135j2's line was last said, in server ticks: at most once a second. */
    private long gravelRememberedSaid = Long.MIN_VALUE / 2;

    private boolean goldFirst(ServerPlayerEntity player) {
        if (!RoamingEdits.piglinsAbout(player)) return true;
        var piglin = StrongholdLeg.piglinSeenNoGold(player);
        if (piglin == null) return false;
        long now = player.getServerWorld().getTime();
        if (now - goldFirstSaid >= 20) {
            goldFirstSaid = now;
            KindredMod.LOGGER.info("{} gold first: a piglin seen {} off, no gold worn; only ore clear of them (F-25c6p)", player.getName().getString(),
                    String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(piglin.squaredDistanceTo(player))));
        }
        return true;
    }

    /**
     * Log only (F-25c6p4, the lead's word): with gold in hand in the Nether, none worn, and the gold step not offered,
     * which gate held it, at most once every 20 s: a piglin within 16 and none seen; no pickaxe; no gold ore it knows
     * within reach; or every one it knows has a piglin within 21. It decides nothing.
     */
    private void goldNotOffered(ServerPlayerEntity player, net.minecraft.server.world.ServerWorld world, net.minecraft.util.math.BlockPos feet, int near) {
        if (world.getRegistryKey() != World.NETHER || StrongholdLeg.wearsGold(player)) return;
        int nuggets = player.getInventory().count(Items.GOLD_INGOT) * 9 + player.getInventory().count(Items.GOLD_NUGGET);
        if (nuggets == 0) return;
        long now = world.getTime();
        if (now - goldNotOfferedSaid < 400) return;
        goldNotOfferedSaid = now;
        String why;
        if (RoamingEdits.piglinsAbout(player) && StrongholdLeg.piglinSeenNoGold(player) == null) why = "a piglin within 16, none seen";
        else if (!player.getInventory().containsAny(stack -> stack.isIn(net.minecraft.registry.tag.ItemTags.PICKAXES))) why = "no pickaxe";
        else if (campaign.knowledge().nearest(world, WorldKnowledge.Kind.NETHER_GOLD_ORE, feet,
                b -> b.getSquaredDistance(feet) <= near * near && world.getBlockState(b).isOf(Blocks.NETHER_GOLD_ORE)).isEmpty()) {
            why = "no gold ore known within " + near;
        } else why = "every gold ore it knows within " + near + " has a piglin within 21";
        KindredMod.LOGGER.info("{} F-25c6p4: gold step not offered, {} nuggets' worth in hand: {}", player.getName().getString(), nuggets, why);
    }

    /** When the gold step's not-offered line was last said (F-25c6p4). */
    private long goldNotOfferedSaid = Long.MIN_VALUE / 2;

    /** When its line for gold first with a piglin seen was last said: at most once a second (F-25c6p). */
    private long goldFirstSaid = Long.MIN_VALUE / 2;

    /** One craft of {@code need} can be made from the needs held now. */
    private boolean craftable(Need need, ServerPlayerEntity player) {
        var recipe = MinecraftGuide.recipe(need).orElseThrow();
        for (var input : recipe.inputs().entrySet()) if (provisions.held().getOrDefault(input.getKey(), 0) < input.getValue()) return false;
        // And what is no need, from what it carries (F-25c7a): the bed's three planks, a log counted as the four it makes.
        for (var other : recipe.others().entrySet()) if (carried(player, other.getKey()) < other.getValue()) return false;
        return true;
    }

    /** How many of an item id or a tag ({@code #...}) it carries; planks count the four each log it carries makes. */
    static int carried(ServerPlayerEntity player, String key) {
        var inventory = player.getInventory();
        int count = 0;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            if (key.equals(MinecraftGuide.PLANKS) && stack.isIn(net.minecraft.registry.tag.ItemTags.LOGS)) count += 4 * stack.getCount();
            else if (key.startsWith("#") ? stack.isIn(net.minecraft.registry.tag.TagKey.of(net.minecraft.registry.RegistryKeys.ITEM, net.minecraft.util.Identifier.of(key.substring(1))))
                    : Registries.ITEM.getId(stack.getItem()).toString().equals(key)) count += stack.getCount();
        }
        return count;
    }

    /**
     * A chunk of {@code count} of {@code need} as an ordinary recorded skill: searching for its source only when it is
     * {@code due} at its gate, otherwise only what is at hand.
     */
    Optional<PortalRunCampaign.Task> realize(Need need, int count, boolean due, String why, PortalRunSnapshot p,
                                             NativePlayerBody body, EditPolicy.ServerPolicy policy, int swordTier) {
        var player = body.entity();
        boolean ashore = ashore(player);
        int wood = wood(player);
        return switch (need.name()) {
            // A table is set down or made only for a craft whose inputs are in hand.
            case "BOW", "ARROWS" -> !craftable(need, player) ? Optional.empty() : craftAtTable(body, need == Need.BOW ? "bow" : "arrow");
            case "SHIELD" -> p.ironIngots() >= 1 && wood >= 6 ? craftAtTable(body, "shield") : Optional.empty();
            case "IRON_SWORD" -> p.ironIngots() >= 2 && player.getInventory().count(Items.STICK) >= 1 ? craftAtTable(body, "iron_sword") : Optional.empty();
            case "STICKS" -> p.planks() >= 2 ? campaign.craft(body, "stick") : p.logs() > 0 ? campaign.craft(body, "planks") : Optional.empty();
            case "FEATHERS" -> !ashore ? Optional.empty() : campaign.huntFor(player, ChickenEntity.class, "chicken for feathers")
                    .or(() -> due ? shared(PortalRunPlanner.Action.SEEK_FOOD, count, why, p, body, policy) : Optional.empty());
            case "STRING" -> !ashore ? Optional.empty()
                    : (swordTier >= 2 && player.getHealth() >= 14 ? fightSpider(player) : Optional.<PortalRunCampaign.Task>empty())
                    .or(() -> swordTier >= 1 ? campaign.gather(body, WorldKnowledge.Kind.COBWEB, due ? 48 : 16, "cobweb") : Optional.empty());
            // Searched for only when due at its gate; on the way, only the gravel at hand (F-25c4di).
            case "FLINT" -> !ashore ? Optional.empty() : due ? campaign.flint(body) : campaign.flintAtHand(body);
            // A bed of the colour it holds three wool of, and the planks it takes, at a table.
            case "BED" -> !craftable(need, player) ? Optional.empty() : bedColour(player).flatMap(colour -> craftAtTable(body, colour + "_bed"));
            case "WOOL" -> !ashore ? Optional.empty() : campaign.huntFor(player, net.minecraft.entity.passive.SheepEntity.class, "sheep for wool",
                            campaign.bedUrgent() ? 40 : 24)
                    .or(() -> due ? shared(PortalRunPlanner.Action.SEEK_FOOD, count, why, p, body, policy) : Optional.empty());
            case "BLOCKS" -> ashore ? shared(PortalRunPlanner.Action.GATHER_STONE, count, why, p, body, policy) : Optional.empty();
            case "FOOD" -> ashore ? shared(PortalRunPlanner.Action.HUNT, count, why, p, body, policy)
                    .or(() -> shared(PortalRunPlanner.Action.SEEK_FOOD, count, why, p, body, policy)) : Optional.empty();
            // Nuggets made up into ingots first, then the ore: any pickaxe mines it, two to six nuggets a block.
            case "GOLD" -> player.getInventory().count(Items.GOLD_NUGGET) >= 9 ? craftAtTable(body, "gold_ingot_from_nuggets")
                    : player.getWorld().getRegistryKey() == World.OVERWORLD ? overworldGoldStep(body)
                    : !goldFirst(player) ? Optional.empty()
                    : campaign.gather(body, WorldKnowledge.Kind.NETHER_GOLD_ORE, goldRadius(player, due), "nether gold ore",
                            ore -> RoamingEdits.clearOfPiglins(player.getServerWorld(), ore));
            // A golden helmet with five ingots: as good as iron's, so worn in the Nether it costs no protection. With four,
            // golden boots (F-25c6p4): any golden piece worn keeps piglins off, and in e40c12r two players died at four
            // ingots, the step still after the fifth. Nuggets made up into an ingot first, toward the helmet's fifth.
            case "GOLD_ARMOR" -> player.getInventory().count(Items.GOLD_INGOT) >= 5 ? craftAtTable(body, "golden_helmet")
                    : player.getInventory().count(Items.GOLD_NUGGET) >= 9 ? craftAtTable(body, "gold_ingot_from_nuggets")
                    : player.getInventory().count(Items.GOLD_INGOT) >= 4 ? craftAtTable(body, "golden_boots") : Optional.empty();
            case "WATER_BUCKET" -> !ashore ? Optional.empty() : player.getInventory().count(Items.BUCKET) > 0
                    ? shared(PortalRunPlanner.Action.FILL_WATER, count, why, p, body, policy)
                    : p.ironIngots() >= 3 ? craftAtTable(body, "bucket") : Optional.empty();
            // A need the vanilla set does not hold has no follow-up of its own (F-38).
            default -> Optional.empty();
        };
    }

    /**
     * On the portal goal's way: the first chunk at hand, as a short detour before the route's next step. The tasks
     * ahead have no gate here; the End goal gathers at them.
     */
    Optional<PortalRunCampaign.Task> onTheWay(NativePlayerBody body, PortalRunSnapshot p, EditPolicy.ServerPolicy policy, Set<Objective> ahead) {
        var player = body.entity();
        // A hunter's kit comes before the portal route's own iron and wood: it is what the hunter is gearing up for.
        assess(player, p, ahead, Set.of(), p.swordTier(), !campaign.huntersKit(), false);
        for (var chunk : provisions.chunks()) {
            if (!provisions.now(chunk)) continue;
            Optional<PortalRunCampaign.Task> task = realize(chunk.need(), chunk.count(), false, "", p, body, policy, p.swordTier());
            if (task.isPresent()) return task;
        }
        return Optional.empty();
    }

    /** What the last look at hand left for want of a pickaxe (F-25c6k15a): flint, the cobweb's string. */
    private final Set<Need> heldBack = new HashSet<>();

    /**
     * An errand left for want of a pickaxe, for a pass that found nothing else to do (F-25c6k15a, the lead's rule): the
     * tools come first only where there is a step toward them. With its climb out refused and the gravel left, a player
     * stood "waiting for a feasible step" until a skeleton came (the corpus's 303-kindred-234510).
     */
    Optional<PortalRunCampaign.Task> ratherThanWait(NativePlayerBody body, PortalRunSnapshot p, EditPolicy.ServerPolicy policy) {
        if (heldBack.isEmpty()) return Optional.empty();
        for (var chunk : provisions.chunks()) {
            if (!heldBack.contains(chunk.need())) continue;
            boolean due = provisions.gated().values().stream().flatMap(List::stream).anyMatch(c -> c.need() == chunk.need());
            Optional<PortalRunCampaign.Task> task = realize(chunk.need(), chunk.count(), due, "", p, body, policy, p.swordTier());
            if (task.isPresent()) return task;
        }
        return Optional.empty();
    }

    /** The colour of wool it holds three of, for a bed; empty when no colour has three. */
    private static Optional<String> bedColour(ServerPlayerEntity player) {
        var counts = new HashMap<String, Integer>();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (!stack.isIn(net.minecraft.registry.tag.ItemTags.WOOL)) continue;
            String path = Registries.ITEM.getId(stack.getItem()).getPath();
            counts.merge(path.substring(0, path.length() - "_wool".length()), stack.getCount(), Integer::sum);
        }
        return counts.entrySet().stream().filter(e -> e.getValue() >= 3).max(Map.Entry.comparingByValue()).map(Map.Entry::getKey);
    }

    private Optional<PortalRunCampaign.Task> fightSpider(ServerPlayerEntity player) {
        var spider = player.getServerWorld().getEntitiesByClass(SpiderEntity.class, player.getBoundingBox().expand(16, 8, 16),
                        mob -> mob.isAlive() && player.canSee(mob)).stream()
                .min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
        if (spider == null) return Optional.empty();
        var strike = PortalRunCampaign.strike(player, spider, "Fight spider for string");
        return Optional.of(new PortalRunCampaign.Task("native_fight", strike.args(), strike.label()));
    }

    private Optional<PortalRunCampaign.Task> shared(PortalRunPlanner.Action action, int count, String why, PortalRunSnapshot p,
                                                    NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        return campaign.realize(new PortalRunPlanner.Step(action, "", Math.max(1, count), PortalRunPlanner.Stage.DONE, why), p, body, policy);
    }

    private Optional<PortalRunCampaign.Task> craftAtTable(NativePlayerBody body, String item) {
        return campaign.craftAtTable(body, item);
    }

    /** The queue in words for the strategist, as it stood on the last pass. */
    String describe(ServerPlayerEntity player) {
        PortalRunSnapshot p = campaign.lastSnapshot();
        if (p == null || ahead.isEmpty()) return "not assessed yet.";
        return campaign.queue().describe(ahead, heldNow(player, p));
    }

    /** {@link #held}, with the bed already set down and used by the End portal counted as the one the End fight wants. */
    private Map<Need, Integer> heldNow(ServerPlayerEntity player, PortalRunSnapshot p) {
        var held = held(player, p);
        if (campaign.stronghold().spawnByPortal(player)) held.merge(Need.BED, 1, Integer::sum);
        return held;
    }
}
