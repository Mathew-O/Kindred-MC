package dev.kindred.core.survival;

import dev.kindred.core.guide.Need;
import dev.kindred.core.guide.NeedsAssessment;
import dev.kindred.core.guide.Objective;
import dev.kindred.core.guide.TaskQueue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * In plain terms: the plan a player follows from a lit Nether portal to the End portal: stock up, go to the
 * Nether for blaze rods and ender pearls, make eyes of ender, throw them to find the stronghold, dig down and
 * find the portal room. It names only the next steps from what the player carries and has seen, and gathers
 * what the next leg needs before setting out.
 *
 * Technical: Local, deterministic plan from a lit Nether portal to the End portal, the way players do it:
 * stock up, go through, find a fortress and take blaze rods from its blazes, take ender pearls from endermen,
 * come back, make eyes of ender, throw one, walk a way across its flight and throw another, follow the
 * crossing to the stronghold, dig down into it and find the portal room. Like {@link PortalRunPlanner} it
 * reads only the player's own items and sightings and names the next steps; the adapter turns each into one
 * bounded, admitted skill and skips what it cannot act on yet.
 *
 * <p>Twelve eyes can fill any portal frame; six are enough to find the stronghold and its portal room with a throw or
 * two to spare, so a pearl hunt that has stalled with six in hand moves on and takes more pearls from endermen met on
 * the way. Nothing here enters the End.
 *
 * <p>What each task ahead needs comes from the follow-up queue ({@link Provisions}): the Nether trip's food and blocks,
 * the End fight's bow and arrows, blocks, water bucket and food, and whatever the strategist added for any of them.
 * Chunks the player can get at now are done along the way (a chicken in sight while feathers are wanted, string and
 * sticks in hand for the bow); what a task still lacks is gathered at its gate, before it begins: the Nether trip's
 * before going through, the End fight's before going down to the stronghold, unless that has stalled.
 */
public final class StrongholdRunPlanner {
    /** Rods for twelve eyes: each rod makes two blaze powder. */
    public static final int RODS_TARGET = 6;
    /** Pearls for twelve eyes, enough to fill any End portal frame. */
    public static final int PEARLS_TARGET = 12;
    /** Eyes enough to find the stronghold and its portal room: two throws to cross, the rest for breaks and the room. */
    public static final int EYES_MIN = 6;
    /** Food carried through the portal: the Nether has little to eat (the Nether trip's requirement in the guide). */
    public static final int PREP_FOOD = 12;
    /** Blocks carried for bridging lava, pillaring and walling off (the same). */
    public static final int PREP_BLOCKS = 48;
    /** Planks in a boat. */
    public static final int BOAT_PLANKS = 5;

    public enum Stage { PREPARE, NETHER, FORTRESS, BLAZE_RODS, PEARLS, RETURN, EYES, LOCATE, TRAVEL, PROVISION, DESCEND, PORTAL_ROOM, DONE }

    public enum Action {
        DONE,
        /** Hunt an animal in sight, and look for animals when none is in sight. */
        HUNT, SEEK_FOOD,
        /** Dig plain stone for blocks. */
        GATHER_STONE,
        /** Craft {@link Step#item()} from what is carried (at a table where the recipe needs one). */
        CRAFT,
        /** Walk into the known portal and wait in it to cross. */
        ENTER_PORTAL,
        /** Explore the Nether for a fortress, or go into the one seen. */
        FIND_FORTRESS,
        /** Fight a blaze in sight; look for blazes about the fortress. */
        FIGHT_BLAZE, SEEK_BLAZE,
        /** Fight an enderman in sight; look for endermen. */
        FIGHT_ENDERMAN, SEEK_ENDERMAN,
        /** Throw an eye of ender and watch where it flies; the second throw from well to the side of the first. */
        THROW_EYE,
        /** Head for where the flights cross. */
        TRAVEL_TO_STRONGHOLD,
        /** Dig down there until the stronghold's stone bricks show. */
        DIG_TO_STRONGHOLD,
        /** Explore the stronghold for the portal room, throwing an eye when the way is unclear. */
        FIND_PORTAL_ROOM,
        /** One chunk of the follow-up queue: gather or craft {@link Step#count()} of the need named by {@link Step#item()}. */
        FOLLOW_UP,
        /** Take what it put in its own chest out again (F-25c6i10). */
        TAKE_RODS
    }

    /**
     * What the objectives ahead still need, from the follow-up queue: the chunks of work left for all of them, those the
     * player can get at now ({@code atHand}: a chicken in sight while feathers are wanted, planks for sticks), what it
     * holds of each need, and for each task whose gate it stands at, what that task alone still lacks and is due now
     * ({@code gated}: empty once the gathering there has stalled or the task has begun).
     */
    public record Provisions(List<NeedsAssessment.Chunk> chunks, Map<Objective, List<NeedsAssessment.Chunk>> gated,
                             Set<Need> atHand, Map<Need, Integer> held, boolean spareGivenUp, List<String> kit, boolean weaponGivenUp) {
        public static final Provisions NONE = new Provisions(List.of(), Map.of(), Set.of(), Map.of());

        /** With its weapon still wanted (F-25c6j6). */
        public Provisions(List<NeedsAssessment.Chunk> chunks, Map<Objective, List<NeedsAssessment.Chunk>> gated,
                          Set<Need> atHand, Map<Need, Integer> held, boolean spareGivenUp, List<String> kit) {
            this(chunks, gated, atHand, held, spareGivenUp, kit, false);
        }

        /** As before F-25c6k7: no kit re-armed after a death. */
        public Provisions(List<NeedsAssessment.Chunk> chunks, Map<Objective, List<NeedsAssessment.Chunk>> gated,
                          Set<Need> atHand, Map<Need, Integer> held, boolean spareGivenUp) {
            this(chunks, gated, atHand, held, spareGivenUp, List.of());
        }

        /** With the spare pickaxe still wanted (F-25c6j5). */
        public Provisions(List<NeedsAssessment.Chunk> chunks, Map<Objective, List<NeedsAssessment.Chunk>> gated,
                          Set<Need> atHand, Map<Need, Integer> held) {
            this(chunks, gated, atHand, held, false);
        }

        public Provisions {
            chunks = List.copyOf(chunks);
            gated = Map.copyOf(gated);
            atHand = Set.copyOf(atHand);
            held = Map.copyOf(held);
            kit = List.copyOf(kit);
        }

        /**
         * The same with the spare pickaxe given up and nothing else changed (F-25c6k6). A part added to the record is to be
         * carried here too: {@code StrongholdRunPlannerTest} fails until it is, over every part.
         */
        public Provisions withSpareGivenUp() {
            return new Provisions(chunks, gated, atHand, held, true, kit, weaponGivenUp);
        }

        /**
         * What the snapshot alone shows: the Nether trip's food and blocks against what it carries, due, and nothing else
         * queued. The plan without a queue, as it was before the queue.
         */
        public static Provisions of(StrongholdRunSnapshot s) {
            var held = Map.of(Need.FOOD, s.edibleFood(), Need.BLOCKS, s.blocks(), Need.SHIELD, s.shields());
            var trip = TaskQueue.EMPTY.chunks(Set.of(Objective.NETHER_TRIP), held);
            return new Provisions(List.of(), trip.isEmpty() ? Map.of() : Map.of(Objective.NETHER_TRIP, trip), Set.of(), held);
        }

        /** The task still lacks something it is due to have before it begins. */
        public boolean due(Objective objective) {
            return !gated.getOrDefault(objective, List.of()).isEmpty();
        }

        /** A chunk the player can do now, on the way: one it can get at, or a craft whose inputs it holds. */
        public boolean now(NeedsAssessment.Chunk chunk) {
            return atHand.contains(chunk.need()) || NeedsAssessment.ready(chunk, held);
        }
    }

    /**
     * @param item  recipe result for CRAFT, otherwise empty
     * @param count how many of the step's material are still wanted
     */
    public record Step(Action action, String item, int count, Stage stage, String why) {
        public Step {
            Objects.requireNonNull(action);
            Objects.requireNonNull(item);
            Objects.requireNonNull(stage);
            Objects.requireNonNull(why);
        }

        static Step of(Action action, Stage stage, String why) { return new Step(action, "", 0, stage, why); }
        static Step craft(String item, int count, Stage stage, String why) { return new Step(Action.CRAFT, item, count, stage, why); }

        /** A step for one piece of follow-up work: gather or craft so many of something for a task ahead. */
        static Step followUp(NeedsAssessment.Chunk chunk, Stage stage) {
            String verb = chunk.kind() == NeedsAssessment.Kind.GATHER ? "Gather " : "Craft ";
            return new Step(Action.FOLLOW_UP, chunk.need().name(), chunk.count(), stage,
                    verb + chunk.count() + " " + chunk.need().words(chunk.count()) + " for " + chunk.objective().words());
        }
    }

    private StrongholdRunPlanner() { }

    /** The stage, with the Nether trip's needs from the snapshot alone ({@link Provisions#of}). */
    public static Stage stage(StrongholdRunSnapshot s) {
        return stage(s, Provisions.of(s));
    }

    /**
     * The stage: ready to go through once the Nether trip has what it is due (and a spare pickaxe, a sword and the way
     * there), and at the stronghold, the End fight's needs gathered before going down while they are due.
     */
    public static Stage stage(StrongholdRunSnapshot s, Provisions provisions) {
        Objects.requireNonNull(s);
        Objects.requireNonNull(provisions);
        if (s.portalRoomSeen()) return Stage.DONE;
        if (s.dimension() == StrongholdRunSnapshot.Dimension.NETHER) {
            // Badly hurt, or low with nothing to eat, with a rod in its bag (F-25c6i8): home with what it has. The first rods won
            // in twenty worlds were lost with players who stayed by the spawner (e40c13's 303, Echo with one and Sol with three).
            if (s.goesHomeWithRods()) return Stage.RETURN;
            if (rodsShort(s)) return s.fortressSeen() ? Stage.BLAZE_RODS : Stage.FORTRESS;
            if (!netherDone(s)) return Stage.PEARLS;
            return Stage.RETURN;
        }
        // Before the search, enough for the whole of it; once begun, only for the throws still to make, so an eye
        // that breaks in flight never sends it back to the Nether while it can still find the place.
        boolean searching = s.throwsRecorded() > 0 || s.strongholdEstimate() || s.strongholdSeen();
        int needed = !searching ? EYES_MIN : s.strongholdEstimate() || s.strongholdSeen() ? 0 : Math.max(1, 2 - s.throwsRecorded());
        if (s.eyesPossible() < needed) {
            // The rods in hand and short of pearls (F-25c6e): the endermen it meets here, never the Nether again for
            // them, which sent a player home with rods and no pearl straight back.
            if (!rodsShort(s)) return Stage.PEARLS;
            return prepared(s, provisions) ? Stage.NETHER : Stage.PREPARE;
        }
        if (s.eyes() < s.eyesPossible()) return Stage.EYES;
        if (!s.strongholdEstimate()) return Stage.LOCATE;
        if (!s.nearEstimate() && !s.strongholdSeen()) return Stage.TRAVEL;
        if (!s.strongholdSeen()) return provisions.due(Objective.END_FIGHT) ? Stage.PROVISION : Stage.DESCEND;
        return Stage.PORTAL_ROOM;
    }

    /** {@link #plan(StrongholdRunSnapshot, Provisions)} with nothing queued but what the snapshot shows. */
    public static List<Step> plan(StrongholdRunSnapshot s) {
        return plan(s, Provisions.of(s));
    }

    /**
     * Steps in priority order: food when out of it, an enderman in sight while pearls are short, a blaze in sight in
     * the Nether while rods are short, follow-ups the player can do now on the way, then the stage's own steps.
     */
    public static List<Step> plan(StrongholdRunSnapshot s, Provisions provisions) {
        return plan(s, provisions, false);
    }

    /**
     * As {@link #plan(StrongholdRunSnapshot, Provisions)}; with {@code homeHungry}, in the Nether, home for food before anything else there at whatever
     * health (F-25c4ea1), its stage's own steps after it for when there is no way: with nothing to eat and too little food to heal it only runs down.
     */
    public static List<Step> plan(StrongholdRunSnapshot s, Provisions provisions, boolean homeHungry) {
        Objects.requireNonNull(s);
        Objects.requireNonNull(provisions);
        var steps = new ArrayList<Step>();
        Stage stage = stage(s, provisions);
        if (stage == Stage.DONE) {
            steps.add(Step.of(Action.DONE, Stage.DONE, "Found the End portal"));
            return steps;
        }
        boolean nether = s.dimension() == StrongholdRunSnapshot.Dimension.NETHER;
        // In a hurt spell with nothing to eat and too little food to heal by itself (natural healing wants 18), the spell
        // never ends where it is (F-25c6i3a): in the Overworld, food before anything; in the Nether, home for it below.
        boolean starving = s.hurt() && s.edibleFood() == 0 && s.foodLevel() < STARVING_BELOW;
        if (s.edibleFood() == 0 && (s.foodLevel() <= 14 || starving) && !nether) {
            steps.add(new Step(Action.HUNT, "", 1, stage, "Out of food; hunt an animal in sight"));
            // Not back through to the Nether hurt and unfed (F-25c6i3a): that was where it could not heal. With no animal in
            // sight, a look for them (F-25c6k3j), as the portal run has it: out to the surface by day, its guards its own. On
            // probe p11's 707 Echo, hurt and unfed at food 16, the hunt alone had no task and its spells latched.
            if (starving) {
                steps.add(new Step(Action.SEEK_FOOD, "", 1, stage, HURT_SEEK_FOOD));
                return steps;
            }
        }
        if (nether && homeHungry && !starving && !s.goesHomeWithRods()) steps.add(Step.of(Action.ENTER_PORTAL, stage, HOME_FOR_FOOD));
        // On its way home with its rods it picks no fight, enderman or blaze (F-25c6i8); what comes at it is still fought.
        // Pearls are the scarce part: an enderman met anywhere is worth the fight while they are short. Not in a hurt spell
        // (F-25c6k3i), as for the blaze: given there, ahead of the way home for food, the fight was broken off "Badly hurt" at
        // once and given again (e40c10 606 Echo, 7,247 times at food 15 with nothing to eat).
        // Nor begun, or begun again, under sixteen health (F-25c6i17, PearlHunt): the stage's own next step has the turn.
        if (wantsEnderman(s) && !s.hurt() && s.huntsPearls()) {
            steps.add(Step.of(Action.FIGHT_ENDERMAN, stage, "An enderman in sight: its pearl"));
        }
        // Not in a hurt spell (F-25c6i3): given there, the fight was broken off "Badly hurt" at once and given again, about
        // twenty times a second until a fireball killed it (e40c8 606 Echo, 108 times, no food left).
        if (nether && s.blazeSeen() && rodsShort(s) && armed(s) && !s.hurt() && !s.goesHomeWithRods()) {
            steps.add(Step.of(Action.FIGHT_BLAZE, stage, "A blaze in sight: its rod"));
        }
        // In the Nether, hurt and unfed (F-25c6i3a): back through its own portal for food, by the way it knows, before its
        // stage's steps; F-25c6i3 kept it behind a block for the rest of a spell that could not end (590 ticks, to the end).
        if (nether && starving) {
            steps.add(Step.of(Action.ENTER_PORTAL, stage, HOME_FOR_FOOD));
            return steps;
        }
        // Home with its rods (F-25c6i8): no detour on the way.
        if (s.goesHomeWithRods()) {
            steps.add(Step.of(Action.ENTER_PORTAL, stage, RODS_HOME));
            return steps;
        }
        // The queue's chunks the chance has come for: a detour of a few seconds, not a stop to the route.
        // Under the food floor in the Overworld, before its work below for the trip or the crossing itself (F-25c4ea): food in
        // sight first, then a look for some. Offered by the adapter only out of the ground, by day and not hurt.
        if (!nether && s.foodPoints() < FoodStock.LOW && (stage == Stage.PREPARE || stage == Stage.NETHER)) {
            steps.add(new Step(Action.HUNT, "", Math.max(1, PortalRunPlanner.FOOD_FLOOR - s.edibleFood()), stage, FLOOR_THROUGH_HUNT));
            steps.add(new Step(Action.SEEK_FOOD, "", Math.max(1, PortalRunPlanner.FOOD_FLOOR - s.edibleFood()), stage, FLOOR_THROUGH));
        }
        if (!nether && (stage == Stage.PREPARE || stage == Stage.NETHER)) chest(s, provisions, stage, steps);
        for (var chunk : provisions.chunks()) if (provisions.now(chunk)) steps.add(Step.followUp(chunk, stage));
        switch (stage) {
            case PREPARE -> {
                prepare(s, provisions, steps);
                gate(provisions, Objective.NETHER_TRIP, stage, steps);
            }
            case NETHER -> steps.add(Step.of(Action.ENTER_PORTAL, stage, "Through the portal to the Nether"));
            case FORTRESS -> steps.add(Step.of(Action.FIND_FORTRESS, stage, "Find a Nether fortress for blazes"));
            // Not in a hurt spell (F-25c6i3a), as the blaze fight is not: the search walked it straight back into the fire.
            case BLAZE_RODS -> {
                if (!s.hurt()) steps.add(new Step(Action.SEEK_BLAZE, "", RODS_TARGET - s.blazeRods() - s.kept().rods(), stage, "Look for blazes about the fortress"));
            }
            case PEARLS -> steps.add(new Step(Action.SEEK_ENDERMAN, "", PEARLS_TARGET - s.pearlsHeld(), stage, "Look for endermen for pearls"));
            case RETURN -> steps.add(Step.of(Action.ENTER_PORTAL, stage, "Back through the portal with rods and pearls"));
            case EYES -> {
                // What lies in its own chest first (F-25c6i10): the bag alone may not make them.
                if (s.kept().any()) steps.add(Step.of(Action.TAKE_RODS, stage, TAKE_OUT));
                if (s.blazePowder() == 0 && s.blazeRods() > 0) {
                    steps.add(Step.craft("blaze_powder", 1, stage, "Grind a blaze rod into powder"));
                }
                steps.add(Step.craft("ender_eye", s.eyesPossible() - s.eyes(), stage, "Make eyes of ender"));
            }
            case LOCATE -> steps.add(Step.of(Action.THROW_EYE, stage, s.throwsRecorded() == 0
                    ? "Throw an eye of ender and watch where it goes" : "Throw another from well to the side, to cross the first"));
            case TRAVEL -> steps.add(Step.of(Action.TRAVEL_TO_STRONGHOLD, stage, "Head for where the eyes' flights cross"));
            case PROVISION -> gate(provisions, Objective.END_FIGHT, stage, steps);
            case DESCEND -> steps.add(Step.of(Action.DIG_TO_STRONGHOLD, stage, "Dig down to the stronghold"));
            case PORTAL_ROOM -> steps.add(Step.of(Action.FIND_PORTAL_ROOM, stage, "Find the portal room"));
            default -> { }
        }
        return steps;
    }

    /** Its own chest emptied for the eyes, by its why (F-25c6i10). */
    public static final String TAKE_OUT = "Take its rods and pearls out of its chest";
    /** The chest its rods are to lie in, by its why (F-25c6i10). */
    public static final String RODS_CHEST = "A chest for its rods";

    /**
     * A chest carried along for the rods it brings home (F-25c6i10), from wood it holds once its own tools are done: two pickaxes, a
     * weapon and its kit after a death, each made or given up. These are {@link #gate}'s own terms, so no player is let through its
     * portal while one of them still holds the chest back. Never a walk for wood, and nothing waits for it. Before the errands and
     * the boat, which take the same planks.
     */
    private static void chest(StrongholdRunSnapshot s, Provisions provisions, Stage stage, List<Step> steps) {
        if (s.chestWood() <= 0) return;
        if (!chestWaitsFor(s, provisions).isEmpty()) return;
        if (s.planks() < s.chestWood()) steps.add(Step.craft("planks", 1, stage, RODS_CHEST));
        else steps.add(Step.craft("chest", 1, stage, RODS_CHEST));
    }

    /** What a chest for its rods still waits for, in the words of its line (F-25c6i10): its tools first, then its wood; empty when it can be made. */
    public static String chestWaitsFor(StrongholdRunSnapshot s, Provisions provisions) {
        Gate gate = gate(s, provisions);
        var first = new ArrayList<String>();
        if (!gate.spare()) first.add(s.pickaxes() == 0 ? "a pickaxe" : "a second pickaxe");
        if (!gate.sword()) first.add("a weapon");
        for (String item : gate.kit()) first.add(item.replace('_', ' '));
        if (!first.isEmpty()) return "first " + String.join(", ", first);
        int held = s.planks() + 4 * s.logs();
        return held < s.chestWood() ? "wood, " + held + " planks' worth of " + s.chestWood() : "";
    }

    /** The way home from the Nether for food, by its why. */
    public static final String HOME_FOR_FOOD = "Back through the portal for food";
    /** A step taken while its crossing is held for food (F-25c4ea1), by its why's start. */
    public static final String HELD_WHY = "Held for food meanwhile: ";

    /**
     * What else there is to do while the crossing is held for food (F-25c4ea1), after the food itself: Prepare's own crafts from what it holds, what its queue
     * wants and it can get at, then a shield and an iron chestplate if it lacks them, with all they are made of: wood, stone, iron. Only the
     * crossing is barred, not the player.
     */
    public static List<Step> whileHeld(StrongholdRunSnapshot s, Provisions provisions) {
        var steps = new ArrayList<Step>();
        prepare(s, provisions, steps);
        for (var chunk : provisions.chunks()) if (chunk.need() != Need.FOOD && provisions.now(chunk)) steps.add(Step.followUp(chunk, Stage.NETHER));
        if (s.shields() == 0) steps.add(Step.craft("shield", 1, Stage.PREPARE, HELD_WHY + "a shield"));
        if (s.armorPieces() == 0) steps.add(Step.craft("iron_chestplate", 1, Stage.PREPARE, HELD_WHY + "an iron chestplate"));
        return steps;
    }
    /** The way home hurt with a rod in its bag (F-25c6i8). */
    public static final String RODS_HOME = "Back through the portal with its rods";
    /** The food level from which a player heals by itself (vanilla's natural healing); below it, unfed, a hurt spell lasts. */
    public static final int STARVING_BELOW = 18;
    /** The food floor's steps before the trip's work below or its crossing (F-25c4ea); the adapter knows them by these words. */
    /** The look for animals hurt and unfed in the Overworld, after the hunt (F-25c6k3j). */
    public static final String HURT_SEEK_FOOD = "Out of food and hurt; look for animals";
    public static final String FLOOR_THROUGH_HUNT = "Food before going through: hunt an animal in sight";
    public static final String FLOOR_THROUGH = "Food before going through: look for animals";

    /** An enderman in sight whose pearl it is short of, a weapon for it, and not on its way home with rods: what a hunt asks besides its health (F-25c6i17). */
    public static boolean wantsEnderman(StrongholdRunSnapshot s) {
        return s.endermanSeen() && s.pearlsHeld() < PEARLS_TARGET && armed(s) && !s.goesHomeWithRods();
    }

    /** Short of powder for the eyes wanted, counting rods (two powder each), powder and eyes already made. */
    public static boolean rodsShort(StrongholdRunSnapshot s) {
        return s.powderWorth() + s.eyes() + s.kept().eyes() < PEARLS_TARGET;
    }

    /** The Nether's part is done: rods and pearls for the eyes wanted, or enough for the search with the hunt stalled. */
    /**
     * Done in the Nether: the rods, and either the pearls too or a pearl hunt that has stalled (F-25c6e: whatever the
     * pearls then, the rest hunted in the Overworld; with none, a stalled hunt never ended the stage, and e40c4's
     * 31102026 Sol stayed in the Nether some 135 game minutes after its seven rods with no pearl and no return).
     */
    static boolean netherDone(StrongholdRunSnapshot s) {
        if (rodsShort(s)) return false;
        return s.pearlsHeld() >= PEARLS_TARGET || s.pearlHuntStalled();
    }

    /**
     * Ready to go through: the way there, a spare pickaxe (unless its gathering was given up, F-25c6j5), a stone sword or
     * axe or better (unless its weapon was given up, F-25c6j6), and nothing the trip is due.
     */
    static boolean prepared(StrongholdRunSnapshot s, Provisions provisions) {
        return gate(s, provisions).open();
    }

    /**
     * Armed for the trip (F-25c6j6): a sword or an axe of stone or better, never a pickaxe. One predicate for Prepare's gate,
     * its sword step and the blaze and enderman fights, so they agree on what a weapon is.
     */
    public static boolean armed(StrongholdRunSnapshot s) {
        return s.weaponTier() >= 2;
    }

    /**
     * {@link #prepared}'s terms, each as read (F-25c6k3j1): the one computation behind both the gate and its log, so the
     * line that says which term holds Prepare cannot disagree with the gate it describes.
     */
    public record Gate(boolean portal, boolean spare, int pickaxes, boolean spareGivenUp, boolean sword, int swordTier, boolean tripDue,
                       List<String> kit, boolean weaponGivenUp) {
        /** As before F-25c6k7: no kit re-armed. */
        public Gate(boolean portal, boolean spare, int pickaxes, boolean spareGivenUp, boolean sword, int swordTier, boolean tripDue) {
            this(portal, spare, pickaxes, spareGivenUp, sword, swordTier, tripDue, List.of(), false);
        }

        public Gate {
            kit = List.copyOf(kit);
        }

        /** Ready to go through: every term met, and after a death no kit still wanted (F-25c6k7). */
        public boolean open() {
            return portal && spare && sword && !tripDue && kit.isEmpty();
        }

        /**
         * "gate: portal t, spare f (pickaxes 1, given up f), sword t (tier 2), trip due f"; after a death with kit still
         * wanted, "; kit: shield, iron_chestplate" after it (F-25c6k7). With none, the line as before, byte for byte. The
         * sword's tier is its weapon's, and "(tier 0, given up t)" once its weapon is given up (F-25c6j6).
         */
        public String text() {
            return "gate: portal " + tf(portal) + ", spare " + tf(spare) + " (pickaxes " + pickaxes + ", given up " + tf(spareGivenUp)
                    + "), sword " + tf(sword) + " (tier " + swordTier + (weaponGivenUp ? ", given up t" : "") + "), trip due " + tf(tripDue)
                    + (kit.isEmpty() ? "" : ", kit: " + String.join(", ", kit));
        }

        private static String tf(boolean b) {
            return b ? "t" : "f";
        }
    }

    /** {@link #prepared}'s terms for {@code s} and {@code provisions} (F-25c6k3j1). */
    public static Gate gate(StrongholdRunSnapshot s, Provisions provisions) {
        Objects.requireNonNull(s);
        Objects.requireNonNull(provisions);
        return new Gate(s.portalKnown(), s.pickaxes() >= 2 || provisions.spareGivenUp(), s.pickaxes(), provisions.spareGivenUp(),
                armed(s) || provisions.weaponGivenUp(), s.weaponTier(), provisions.due(Objective.NETHER_TRIP), provisions.kit(), provisions.weaponGivenUp());
    }

    /** What the task at its gate still lacks, each chunk a step, after those already taken as the chance came. */
    private static void gate(Provisions provisions, Objective objective, Stage stage, List<Step> steps) {
        for (var chunk : provisions.gated().getOrDefault(objective, List.of())) {
            Step step = Step.followUp(chunk, stage);
            if (steps.stream().noneMatch(s -> s.action() == Action.FOLLOW_UP && s.item().equals(step.item()))) steps.add(step);
        }
    }

    /** Prepare's re-armed kit's steps, by their why's start (F-25c6k7): "The Nether trip's kit: shield". */
    public static final String KIT_WHY = "The Nether trip's kit: ";

    /** The step that gets the stone for a spare pickaxe, by its why (F-25c6j5). */
    public static final String SPARE_STONE = "Stone for a spare pickaxe";
    /** The step that makes a spare pickaxe, by its why. */
    public static final String SPARE_PICKAXE = "A spare pickaxe";

    /** The step that makes a sword, by its why (F-25c6j6). */
    public static final String SWORD = "A sword";

    /** The iron kept for the kit's chestplate after a death, and for its shield beside it (F-25c4he); none while no chestplate is wanted. */
    public static int ironKept(Provisions provisions) {
        if (!provisions.kit().contains("iron_chestplate")) return 0;
        return CHESTPLATE_INGOTS + (provisions.kit().contains("shield") ? 1 : 0);
    }

    /**
     * The iron held back for the chestplate at this pass (F-25c4he), for its line: what it holds up to {@link #ironKept}, when a sword, a
     * helmet or boots would have been asked for from it without; else 0.
     */
    public static int ironHeldBack(StrongholdRunSnapshot s, Provisions provisions) {
        return withheld(s, provisions).forChestplate().isEmpty() ? 0 : Math.min(s.ironIngots(), ironKept(provisions));
    }

    /**
     * What Prepare's iron would have gone into before F-25c4he and now does not, each for its reason, for the lines a gate and
     * RUNNER 2 read: held back for the chestplate, or a place it already has a piece for.
     */
    public record Withheld(List<String> forChestplate, List<String> placeHeld) { }

    /** As {@link Withheld}: the pieces main would have asked for at this pass and this rule does not. */
    public static Withheld withheld(StrongholdRunSnapshot s, Provisions provisions) {
        var now = ironPieces(s, provisions);
        var forChestplate = new ArrayList<String>();
        var placeHeld = new ArrayList<String>();
        for (String item : ironPiecesBefore(s)) {
            if (now.contains(item)) continue;
            int slot = item.equals("iron_helmet") ? StrongholdRunSnapshot.HEAD : item.equals("iron_boots") ? StrongholdRunSnapshot.FEET : 0;
            if (slot != 0 && !s.freeFor(slot)) placeHeld.add(item);
            else forChestplate.add(item);
        }
        return new Withheld(List.copyOf(forChestplate), List.copyOf(placeHeld));
    }

    /** Prepare's iron pieces as asked for before F-25c4he: by the count of pieces held, whatever their places, nothing kept. */
    static List<String> ironPiecesBefore(StrongholdRunSnapshot s) {
        var out = new ArrayList<String>();
        int iron = s.ironIngots();
        if (s.swordTier() < 3 && iron >= 2) { out.add("iron_sword"); iron -= 2; }
        if (s.shields() == 0 && iron >= 1) { out.add("shield"); iron -= 1; }
        if (s.armorPieces() < 2 && iron >= 5) { out.add("iron_helmet"); iron -= 5; }
        if (s.armorPieces() < 3 && iron >= 4) out.add("iron_boots");
        return out;
    }

    /**
     * Prepare's iron pieces (F-25c4he): a sword, a shield, a helmet and boots, in that order. While the kit wants its chestplate,
     * the sword, helmet and boots only from iron beyond the chestplate's eight (nine with a shield wanted, whose ingot is among
     * them); otherwise the shield's ingot comes off what is left for helmet and boots, as before. Never a piece for a place it
     * already has one as good for.
     */
    static List<String> ironPieces(StrongholdRunSnapshot s, Provisions provisions) {
        var out = new ArrayList<String>();
        int kept = ironKept(provisions), iron = s.ironIngots(), spare = iron - kept;
        boolean shieldKept = kept > 0 && provisions.kit().contains("shield");
        if (s.swordTier() < 3 && spare >= 2) {
            out.add("iron_sword");
            iron -= 2;
            spare -= 2;
        }
        if (s.shields() == 0 && iron >= 1) {
            out.add("shield");
            iron -= 1;
            if (!shieldKept) spare -= 1;
        }
        if (s.freeFor(StrongholdRunSnapshot.HEAD) && spare >= 5) {
            out.add("iron_helmet");
            spare -= 5;
        }
        if (s.freeFor(StrongholdRunSnapshot.FEET) && spare >= 4) out.add("iron_boots");
        return out;
    }

    /** The iron ingots in a chestplate (F-25c4he's reserve). */
    static final int CHESTPLATE_INGOTS = 8;

    /** The spare pickaxe's handle is at hand (F-25c6j5): two sticks held, or planks or a log to make them of. */
    static boolean spareHandle(StrongholdRunSnapshot s) {
        return s.sticks() >= 2 || s.planks() >= 2 || s.logs() >= 1;
    }

    private static void prepare(StrongholdRunSnapshot s, Provisions provisions, List<Step> steps) {
        Stage stage = Stage.PREPARE;
        // Iron in hand goes into what keeps it alive over there first: a sword, a shield, then a helmet and boots. While the kit after a
        // death still wants its chestplate (F-25c4he), the sword, helmet and boots only from iron beyond the chestplate's eight, and one
        // more while a shield is wanted: in arm B 20 later lives put 191 iron into them first, and 22 of 39 that asked for one made none.
        // Never a piece for a place it already has one as good for, worn or carried (F-25c4he): asked for while fewer than three pieces
        // were held, whatever their places, boots were made three times over. The rule is ironPieces's.
        for (String item : ironPieces(s, provisions)) {
            switch (item) {
                case "iron_sword" -> steps.add(Step.craft("iron_sword", 1, stage, "An iron sword for blazes and endermen"));
                case "shield" -> steps.add(Step.craft("shield", 1, stage, "A shield against fireballs"));
                case "iron_helmet" -> steps.add(Step.craft("iron_helmet", 1, stage, "An iron helmet"));
                default -> steps.add(Step.craft("iron_boots", 1, stage, "Iron boots"));
            }
        }
        // Food and blocks for the trip are the Nether trip's own needs in the queue, gathered at this gate.
        // The spare's stone first when it carries too little (F-25c6j5): the craft alone had no task with none held, and on
        // earned e40c9 Prepare waited to the run's end. Not once the spare is given up. Not without the handle either:
        // with no sticks, planks or logs no stone makes the pickaxe, and the gather only dug the ground from under the
        // way to the portal. The craft then has no task, and the spare's idle clock gives it up.
        if (s.pickaxes() < 2 && !provisions.spareGivenUp()) {
            // Nor with no pickaxe at all (F-25c6k3j): no "spare" then, and its stone cannot be mined. The craft comes first, and
            // Prepare's makings (F-25c6k3j) make the wooden pickaxe its stone is mined with. On #747 merged with #733 the stone's
            // search with none held took Stripped's every pass after its first log, 20 runs of 20.
            if (s.pickaxeStone() < 3 && spareHandle(s) && s.pickaxeTier() >= 1) steps.add(Step.of(Action.GATHER_STONE, stage, SPARE_STONE));
            steps.add(Step.craft("stone_pickaxe", 1, stage, SPARE_PICKAXE));
        }
        // While it is unarmed (F-25c6j6: an axe of stone or better is a weapon), and not once its weapon is given up.
        if (!armed(s) && !provisions.weaponGivenUp()) steps.add(Step.craft("stone_sword", 1, stage, SWORD));
        // After a death, the kit the first crossing had from the Iron stage (F-25c6k7): a shield, then an iron chestplate,
        // each until it is made or its tier's clock gives it up (the adapter's own).
        for (String item : provisions.kit()) steps.add(Step.craft(item, 1, stage, KIT_WHY + item.replace('_', ' ')));
        // A boat, from wood it carries, for the water on the way to the stronghold: swimming an ocean is slow, and its
        // drowned are deadly (the staged End runs drowned twice mid-ocean). Not a reason to stay: going through does
        // not wait for it.
        if (s.boats() == 0) {
            if (s.planks() >= BOAT_PLANKS) steps.add(Step.craft("boat", 1, stage, "A boat for crossing water"));
            else if (s.planks() + 4 * s.logs() >= BOAT_PLANKS) steps.add(Step.craft("planks", 1, stage, "Planks for a boat"));
        }
    }
}
