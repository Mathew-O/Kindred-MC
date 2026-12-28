package dev.kindred.core.survival;

/**
 * In plain terms: what a player carries and has seen that matters on the way from a lit Nether portal to the
 * End portal: food, tools and armour, blaze rods, pearls and eyes of ender, and sightings such as a fortress,
 * blazes or the stronghold itself.
 *
 * Technical: What one AI player owns and has seen that matters on the way from a lit Nether portal to the End
 * portal. Counts are physical items in its own inventory; the sightings are things it has seen itself (blocks
 * in its line of sight, mobs in view, the flight of an eye of ender it threw). Nothing here is a world query.
 *
 * @param dimension         where the player is
 * @param portalKnown       the way between the dimensions it came by: in the Overworld its own lit portal, in the
 *                          Nether the portal it arrived through
 * @param edibleFood        food items safe to eat
 * @param foodLevel         hunger points 0..20
 * @param swordTier         best sword: 0 none, 1 wood/gold, 2 stone, 3 iron, 4 diamond
 * @param pickaxeTier       best pickaxe on the same scale
 * @param pickaxes          pickaxes carried that can mine stone
 * @param armorPieces       iron (or better) armor pieces worn or carried
 * @param shields           shields held or carried
 * @param blocks            plain blocks carried for bridging, pillaring and walling off (cobblestone, netherrack)
 * @param ironIngots        iron ingots carried
 * @param blazeRods         blaze rods
 * @param blazePowder       blaze powder
 * @param enderPearls       ender pearls
 * @param eyes              eyes of ender
 * @param fortressSeen      Nether bricks of a fortress seen
 * @param blazeSeen         a blaze (or its spawner) seen within reach of a walk
 * @param endermanSeen      an enderman seen within reach of a walk
 * @param pearlHuntStalled  the hunt for pearls has gone on a long time without one; with enough for the search it
 *                          moves on and takes pearls from endermen it meets on the way
 * @param throwsRecorded    eye-of-ender flights it has watched and recorded (each from a different place)
 * @param strongholdEstimate the flights of two throws cross: where the stronghold should be is known
 * @param nearEstimate      it stands within a few chunks of that place
 * @param strongholdSeen    stone bricks of the stronghold seen
 * @param portalRoomSeen    an End portal frame seen
 * @param framesFilled      End portal frame blocks seen holding an eye
 * @param boats             boats carried, for crossing water
 * @param planks            planks carried
 * @param logs              logs carried (four planks each)
 * @param hurt              in a hurt spell: begun badly hurt (the line below which a fight is broken off), ended at
 *                          sixteen health (F-25c6i3)
 * @param pickaxeStone      stone a stone pickaxe is made of, carried: cobblestone, cobbled deepslate and blackstone, not
 *                          the other building blocks {@code blocks} counts (F-25c6j5)
 * @param weaponTier        its best melee weapon on the sword tier scale: a sword or an axe (2 stone, 3 iron), never a
 *                          pickaxe (F-25c6j6)
 * @param sticks            sticks carried (F-25c6j5)
 * @param foodPoints        the points the food gives, as it is (F-25c4ej)
 * @param rodsHome          in the Nether with a rod in its bag, it has been badly hurt, or under sixteen health with nothing
 *                          to eat, since it came: home with what it has (F-25c6i8)
 * @param huntsPearls       well enough to begin an enderman fight for its pearl, or in one already ({@link PearlHunt#may},
 *                          F-25c6i17)
 * @param kept              what lies in chests of its own that it can get to (F-25c6i10); the counts above are its bag's alone
 * @param chestWood         the planks' worth of wood from which it makes a chest for its rods (F-25c6i10): with a table to make
 *                          first, or without; 0 while it wants none
 */
public record StrongholdRunSnapshot(
        Dimension dimension, boolean portalKnown, int edibleFood, int foodLevel,
        int swordTier, int pickaxeTier, int pickaxes, int armorPieces, int shields, int blocks, int ironIngots,
        int blazeRods, int blazePowder, int enderPearls, int eyes,
        boolean fortressSeen, boolean blazeSeen, boolean endermanSeen, boolean pearlHuntStalled,
        int throwsRecorded, boolean strongholdEstimate, boolean nearEstimate, boolean strongholdSeen,
        boolean portalRoomSeen, int framesFilled, int boats, int planks, int logs, boolean hurt, int pickaxeStone, int sticks, int weaponTier,
        int foodPoints, boolean rodsHome, boolean huntsPearls, int armorSlots, Kept kept, int chestWood) {

    /** What lies in chests of its own that it can get to (F-25c6i10): rods, powder, pearls and eyes it put there. */
    public record Kept(int rods, int powder, int pearls, int eyes) {
        public static final Kept NONE = new Kept(0, 0, 0, 0);

        public boolean any() { return rods + powder + pearls + eyes > 0; }

        /** "1 rod(s), 0 powder, 0 pearl(s), 0 eye(s)". */
        public String text() { return rods + " rod(s), " + powder + " powder, " + pearls + " pearl(s), " + eyes + " eye(s)"; }
    }

    public StrongholdRunSnapshot {
        java.util.Objects.requireNonNull(kept);
    }

    /** As before F-25c6i10: nothing in a chest of its own, and no chest wanted. */
    public StrongholdRunSnapshot(Dimension dimension, boolean portalKnown, int edibleFood, int foodLevel,
                                 int swordTier, int pickaxeTier, int pickaxes, int armorPieces, int shields, int blocks, int ironIngots,
                                 int blazeRods, int blazePowder, int enderPearls, int eyes,
                                 boolean fortressSeen, boolean blazeSeen, boolean endermanSeen, boolean pearlHuntStalled,
                                 int throwsRecorded, boolean strongholdEstimate, boolean nearEstimate, boolean strongholdSeen,
                                 boolean portalRoomSeen, int framesFilled, int boats, int planks, int logs, boolean hurt, int pickaxeStone, int sticks,
                                 int weaponTier, int foodPoints, boolean rodsHome, boolean huntsPearls, int armorSlots) {
        this(dimension, portalKnown, edibleFood, foodLevel, swordTier, pickaxeTier, pickaxes, armorPieces, shields, blocks, ironIngots,
                blazeRods, blazePowder, enderPearls, eyes, fortressSeen, blazeSeen, endermanSeen, pearlHuntStalled, throwsRecorded,
                strongholdEstimate, nearEstimate, strongholdSeen, portalRoomSeen, framesFilled, boats, planks, logs, hurt, pickaxeStone, sticks,
                weaponTier, foodPoints, rodsHome, huntsPearls, armorSlots, Kept.NONE, 0);
    }

    /** {@link #armorSlots}: its head, chest, legs and feet each held by an iron (or better) piece, worn or carried (F-25c4he); or none known. */
    public static final int HEAD = 1, CHEST = 2, LEGS = 4, FEET = 8, SLOTS_UNKNOWN = -1;

    /** As before F-25c4he: the places its armour fills not known, so a piece is asked for by their count, as then. */
    public StrongholdRunSnapshot(Dimension dimension, boolean portalKnown, int edibleFood, int foodLevel,
                                 int swordTier, int pickaxeTier, int pickaxes, int armorPieces, int shields, int blocks, int ironIngots,
                                 int blazeRods, int blazePowder, int enderPearls, int eyes,
                                 boolean fortressSeen, boolean blazeSeen, boolean endermanSeen, boolean pearlHuntStalled,
                                 int throwsRecorded, boolean strongholdEstimate, boolean nearEstimate, boolean strongholdSeen,
                                 boolean portalRoomSeen, int framesFilled, int boats, int planks, int logs, boolean hurt, int pickaxeStone, int sticks,
                                 int weaponTier, int foodPoints, boolean rodsHome, boolean huntsPearls) {
        this(dimension, portalKnown, edibleFood, foodLevel, swordTier, pickaxeTier, pickaxes, armorPieces, shields, blocks, ironIngots,
                blazeRods, blazePowder, enderPearls, eyes, fortressSeen, blazeSeen, endermanSeen, pearlHuntStalled, throwsRecorded,
                strongholdEstimate, nearEstimate, strongholdSeen, portalRoomSeen, framesFilled, boats, planks, logs, hurt, pickaxeStone, sticks,
                weaponTier, foodPoints, rodsHome, huntsPearls, SLOTS_UNKNOWN);
    }

    /**
     * Whether a place may take a piece of its own (F-25c4he): none there as good as iron, worn or carried. With the places not known,
     * by the count as before: a helmet while fewer than two pieces are held, boots while fewer than three.
     */
    public boolean freeFor(int slot) {
        if (armorSlots >= 0) return (armorSlots & slot) == 0;
        return slot == HEAD ? armorPieces < 2 : slot == FEET ? armorPieces < 3 : armorPieces == 0;
    }

    /** As before F-25c6i17: well enough for the enderman fight. */
    public StrongholdRunSnapshot(Dimension dimension, boolean portalKnown, int edibleFood, int foodLevel,
                                 int swordTier, int pickaxeTier, int pickaxes, int armorPieces, int shields, int blocks, int ironIngots,
                                 int blazeRods, int blazePowder, int enderPearls, int eyes,
                                 boolean fortressSeen, boolean blazeSeen, boolean endermanSeen, boolean pearlHuntStalled,
                                 int throwsRecorded, boolean strongholdEstimate, boolean nearEstimate, boolean strongholdSeen,
                                 boolean portalRoomSeen, int framesFilled, int boats, int planks, int logs, boolean hurt, int pickaxeStone, int sticks,
                                 int weaponTier, int foodPoints, boolean rodsHome) {
        this(dimension, portalKnown, edibleFood, foodLevel, swordTier, pickaxeTier, pickaxes, armorPieces, shields, blocks, ironIngots,
                blazeRods, blazePowder, enderPearls, eyes, fortressSeen, blazeSeen, endermanSeen, pearlHuntStalled, throwsRecorded,
                strongholdEstimate, nearEstimate, strongholdSeen, portalRoomSeen, framesFilled, boats, planks, logs, hurt, pickaxeStone, sticks,
                weaponTier, foodPoints, rodsHome, true);
    }

    /** As before F-25c6j6 and F-25c4ej: its weapon is its sword, its food counted by items only, and nothing sending its rods home. */
    public StrongholdRunSnapshot(Dimension dimension, boolean portalKnown, int edibleFood, int foodLevel,
                                 int swordTier, int pickaxeTier, int pickaxes, int armorPieces, int shields, int blocks, int ironIngots,
                                 int blazeRods, int blazePowder, int enderPearls, int eyes,
                                 boolean fortressSeen, boolean blazeSeen, boolean endermanSeen, boolean pearlHuntStalled,
                                 int throwsRecorded, boolean strongholdEstimate, boolean nearEstimate, boolean strongholdSeen,
                                 boolean portalRoomSeen, int framesFilled, int boats, int planks, int logs, boolean hurt, int pickaxeStone, int sticks) {
        this(dimension, portalKnown, edibleFood, foodLevel, swordTier, pickaxeTier, pickaxes, armorPieces, shields, blocks, ironIngots,
                blazeRods, blazePowder, enderPearls, eyes, fortressSeen, blazeSeen, endermanSeen, pearlHuntStalled, throwsRecorded,
                strongholdEstimate, nearEstimate, strongholdSeen, portalRoomSeen, framesFilled, boats, planks, logs, hurt, pickaxeStone, sticks,
                swordTier, edibleFood * PortalRunSnapshot.POINTS_AN_ITEM, false);
    }

    public enum Dimension { OVERWORLD, NETHER, END }

    /**
     * Whether it goes home with its rods (F-25c6i8): sent home, and with a portal here to go to. With none known the way
     * home has no step to give, and it does as it would without.
     */
    public boolean goesHomeWithRods() {
        return rodsHome && portalKnown && dimension == Dimension.NETHER;
    }

    /** Whether it carries a blaze rod's worth: a rod, or the two powder of one (F-25c6i8). */
    public boolean carriesRod() {
        return blazeRods > 0 || blazePowder >= 2;
    }

    /** Eyes it has or can make now, from what it carries and what lies in its own chests: one per pearl, two per rod or powder. */
    public int eyesPossible() {
        return eyes + kept.eyes() + Math.min(enderPearls + kept.pearls(), powderWorth());
    }

    /** The powder it has or can make, in its bag and its own chests. */
    public int powderWorth() { return blazePowder + kept.powder() + 2 * (blazeRods + kept.rods()); }

    /** The pearls and eyes it has, in its bag and its own chests. */
    public int pearlsHeld() { return enderPearls + eyes + kept.pearls() + kept.eyes(); }
}
