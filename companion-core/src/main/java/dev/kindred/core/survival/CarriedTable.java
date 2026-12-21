package dev.kindred.core.survival;

/**
 * F-25c6q3: a crafting table carried and none placed. The End trip's CRAFT is realized only at a table in the world; with its
 * own table lost to its own dig and picked up, nothing put it down again, and the trip waited for a feasible step to the
 * limit. The portal's own steps put a carried table down (PortalRunPlanner's PLACE_TABLE); the End trip now does too, and
 * only then: a craft it can start, or a table of its own in reach, or none carried, and it does not.
 */
public final class CarriedTable {
    private CarriedTable() { }

    /**
     * Whether to put the carried table down for a craft.
     *
     * @param craftTask the craft has a task as things stand (at a table, or in its own grid)
     * @param tableInReach a table of its own known in range, or any table within reach
     * @param carried crafting tables in its inventory
     */
    public static boolean placeIt(boolean craftTask, boolean tableInReach, int carried) {
        return !craftTask && !tableInReach && carried > 0;
    }
}
