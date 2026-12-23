package dev.kindred.core.survival;

import java.util.Set;

/**
 * In plain terms: everything that matters for earning a Nether portal, counted from the player's own items
 * and what it can see: wood, stone, coal, iron, diamonds, flint, obsidian, buckets, tools, food, nearby
 * workstations and whether a frame is built or lit.
 *
 * Technical: What one AI player currently owns and can observe that matters for earning a Nether portal.
 * Counts are physical items in its own inventory (and in a furnace it is using); nothing here is a world
 * query.
 *
 * @param logs            any log or wood item that crafts planks
 * @param planks          any planks
 * @param sticks          sticks
 * @param cobble          cobblestone-like blocks carried, usable for stone tools and furnaces
 * @param coal            coal or charcoal
 * @param rawIron         raw iron (including any in the furnace being used)
 * @param ironIngots      iron ingots (including smelted output waiting in that furnace)
 * @param diamonds        diamonds
 * @param flint           flint
 * @param gravel          gravel blocks carried (for re-rolling flint)
 * @param obsidian        obsidian blocks carried
 * @param emptyBuckets    empty buckets, and those holding lava (a lava bucket empties into whatever it is used for)
 * @param lavaBuckets     of those, the ones holding lava
 * @param waterBuckets    water buckets
 * @param flintAndSteel   flint and steel items
 * @param craftingTables  crafting table items carried
 * @param furnaces        furnace items carried
 * @param saplings        saplings of any tree
 * @param edibleFood      edible food items that are safe to eat
 * @param pickaxeTier     best pickaxe: 0 none, 1 wood/gold, 2 stone, 3 iron, 4 diamond, 5 netherite
 * @param pickaxes        pickaxes carried that can mine iron ore (stone or better), the best one included
 * @param swordTier       best sword on the same scale
 * @param chestArmorTier  best chest armor worn or carried on the same scale (0 none, 3 iron)
 * @param shields         shields held, worn in the off hand or carried
 * @param tableNearby     a crafting table is within reach
 * @param furnaceNearby   a furnace is within reach
 * @param furnaceSmelting the reachable furnace still has input to smelt
 * @param furnaceOutput   items waiting in the reachable furnace's output slot
 * @param foodLevel       hunger points 0..20
 * @param portalFramed    a complete obsidian frame is observed nearby
 * @param portalLit       a lit portal this player built is observed nearby
 * @param rawMeat         raw meat and fish carried that a furnace cooks
 * @param furnaceCooking  the reachable furnace has raw meat or fish to cook
 * @param cornersPlaced   corner blocks already set in its own frame, which count with those carried toward the four
 *                        corners but make no tool (F-25c4ci)
 * @param freeSlots       empty slots of the main inventory (36), where a crafted result that stacks with nothing goes;
 *                        {@link #ROOM_UNKNOWN} where the caller does not count them (F-25c4dn)
 * @param roomyStacks     the recipe names ("planks" for any planks) of which a stack carried still has room for more, so a
 *                        result of that kind fits with no empty slot (F-25c4dn)
 * @param foodPoints      the points that food gives, as it is (F-25c4ej)
 */
public record PortalRunSnapshot(
        int logs, int planks, int sticks, int cobble, int coal, int rawIron, int ironIngots, int diamonds,
        int flint, int gravel, int obsidian, int emptyBuckets, int lavaBuckets, int waterBuckets, int flintAndSteel,
        int craftingTables, int furnaces, int saplings, int edibleFood,
        int pickaxeTier, int pickaxes, int swordTier, int chestArmorTier, int shields,
        boolean tableNearby, boolean furnaceNearby, boolean furnaceSmelting, int furnaceOutput,
        int foodLevel, boolean portalFramed, boolean portalLit, int rawMeat, boolean furnaceCooking, int cornersPlaced,
        int freeSlots, Set<String> roomyStacks, int foodPoints) {

    /** What an item of food is taken to give where the caller counts items only (F-25c4ej): three are the food floor. */
    public static final int POINTS_AN_ITEM = 4;

    /**
     * Free slots where the caller does not count them: room assumed, as before the count was carried (F-25c4dn). The
     * whole main inventory, so any craft fits.
     */
    public static final int ROOM_UNKNOWN = 36;

    public PortalRunSnapshot {
        roomyStacks = Set.copyOf(roomyStacks);
    }

    /** As the canonical constructor, with the food counted by items only (F-25c4ej). */
    public PortalRunSnapshot(
            int logs, int planks, int sticks, int cobble, int coal, int rawIron, int ironIngots, int diamonds,
            int flint, int gravel, int obsidian, int emptyBuckets, int lavaBuckets, int waterBuckets, int flintAndSteel,
            int craftingTables, int furnaces, int saplings, int edibleFood,
            int pickaxeTier, int pickaxes, int swordTier, int chestArmorTier, int shields,
            boolean tableNearby, boolean furnaceNearby, boolean furnaceSmelting, int furnaceOutput,
            int foodLevel, boolean portalFramed, boolean portalLit, int rawMeat, boolean furnaceCooking, int cornersPlaced,
            int freeSlots, Set<String> roomyStacks) {
        this(logs, planks, sticks, cobble, coal, rawIron, ironIngots, diamonds, flint, gravel, obsidian, emptyBuckets, lavaBuckets,
                waterBuckets, flintAndSteel, craftingTables, furnaces, saplings, edibleFood, pickaxeTier, pickaxes, swordTier,
                chestArmorTier, shields, tableNearby, furnaceNearby, furnaceSmelting, furnaceOutput, foodLevel, portalFramed, portalLit,
                rawMeat, furnaceCooking, cornersPlaced, freeSlots, roomyStacks, edibleFood * POINTS_AN_ITEM);
    }

    /** As the canonical constructor, with the inventory's room not counted: room assumed (F-25c4dn). */
    public PortalRunSnapshot(
            int logs, int planks, int sticks, int cobble, int coal, int rawIron, int ironIngots, int diamonds,
            int flint, int gravel, int obsidian, int emptyBuckets, int lavaBuckets, int waterBuckets, int flintAndSteel,
            int craftingTables, int furnaces, int saplings, int edibleFood,
            int pickaxeTier, int pickaxes, int swordTier, int chestArmorTier, int shields,
            boolean tableNearby, boolean furnaceNearby, boolean furnaceSmelting, int furnaceOutput,
            int foodLevel, boolean portalFramed, boolean portalLit, int rawMeat, boolean furnaceCooking, int cornersPlaced) {
        this(logs, planks, sticks, cobble, coal, rawIron, ironIngots, diamonds, flint, gravel, obsidian, emptyBuckets, lavaBuckets,
                waterBuckets, flintAndSteel, craftingTables, furnaces, saplings, edibleFood, pickaxeTier, pickaxes, swordTier,
                chestArmorTier, shields, tableNearby, furnaceNearby, furnaceSmelting, furnaceOutput, foodLevel, portalFramed, portalLit,
                rawMeat, furnaceCooking, cornersPlaced, ROOM_UNKNOWN, Set.of());
    }

    /** As the canonical constructor, with no corner of a frame set. */
    public PortalRunSnapshot(
            int logs, int planks, int sticks, int cobble, int coal, int rawIron, int ironIngots, int diamonds,
            int flint, int gravel, int obsidian, int emptyBuckets, int lavaBuckets, int waterBuckets, int flintAndSteel,
            int craftingTables, int furnaces, int saplings, int edibleFood,
            int pickaxeTier, int pickaxes, int swordTier, int chestArmorTier, int shields,
            boolean tableNearby, boolean furnaceNearby, boolean furnaceSmelting, int furnaceOutput,
            int foodLevel, boolean portalFramed, boolean portalLit, int rawMeat, boolean furnaceCooking) {
        this(logs, planks, sticks, cobble, coal, rawIron, ironIngots, diamonds, flint, gravel, obsidian, emptyBuckets, lavaBuckets,
                waterBuckets, flintAndSteel, craftingTables, furnaces, saplings, edibleFood, pickaxeTier, pickaxes, swordTier,
                chestArmorTier, shields, tableNearby, furnaceNearby, furnaceSmelting, furnaceOutput, foodLevel, portalFramed, portalLit,
                rawMeat, furnaceCooking, 0);
    }

    /** As the canonical constructor, with no raw meat carried or cooking. */
    public PortalRunSnapshot(
            int logs, int planks, int sticks, int cobble, int coal, int rawIron, int ironIngots, int diamonds,
            int flint, int gravel, int obsidian, int emptyBuckets, int lavaBuckets, int waterBuckets, int flintAndSteel,
            int craftingTables, int furnaces, int saplings, int edibleFood,
            int pickaxeTier, int pickaxes, int swordTier, int chestArmorTier, int shields,
            boolean tableNearby, boolean furnaceNearby, boolean furnaceSmelting, int furnaceOutput,
            int foodLevel, boolean portalFramed, boolean portalLit) {
        this(logs, planks, sticks, cobble, coal, rawIron, ironIngots, diamonds, flint, gravel, obsidian, emptyBuckets, lavaBuckets,
                waterBuckets, flintAndSteel, craftingTables, furnaces, saplings, edibleFood, pickaxeTier, pickaxes, swordTier,
                chestArmorTier, shields, tableNearby, furnaceNearby, furnaceSmelting, furnaceOutput, foodLevel, portalFramed, portalLit, 0, false);
    }

    /** Blocks toward the frame's four corners: those carried and those already set in it. */
    public int cornerBlocks() { return cobble + cornersPlaced; }

    /**
     * Whether a crafted {@code item} (a recipe name, "planks" for any planks) has room in the pack: an empty slot, or a
     * stack of it with room for more (F-25c4dn). The craft's own check also counts a slot its ingredients empty, which this
     * does not: where only that would make room, room is made first, one drop more than needed.
     */
    public boolean roomFor(String item) { return freeSlots > 0 || roomyStacks.contains(item); }

    /** Plank-equivalents available from planks and uncrafted logs. */
    public int woodUnits() { return planks + logs * 4; }
}
