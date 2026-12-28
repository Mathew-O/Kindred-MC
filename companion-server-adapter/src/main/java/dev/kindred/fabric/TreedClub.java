package dev.kindred.fabric;

import java.util.List;

/**
 * What a treed player strikes a hoglin with from above when it has no sword or axe (F-25c6p9): the tool that hits hardest,
 * but not its last of a kind worn low. A blow with a tool costs it two uses, and a hoglin's 40 health takes a stone pickaxe
 * some 14 blows, so a tool is struck with only while another of its kind is held, or while it has {@value #USES_LEFT} uses
 * or more left; else the next tool, else the hand. Pure: no game objects.
 */
final class TreedClub {
    private TreedClub() {}

    /** Uses left at or above which a tool is struck with though it is the last of its kind. */
    static final int USES_LEFT = 60;

    /** A tool in the hotbar: its slot, the main hand's attack damage, its uses left, and whether another of its kind is held. */
    record Tool(int slot, double damage, int usesLeft, boolean another) {}

    /** The slot to strike with, or -1 for the hand (no tool to spare that beats it). */
    static int choose(List<Tool> hotbar) {
        int best = -1;
        double most = 1.0; // The hand.
        for (Tool tool : hotbar) {
            if (!tool.another() && tool.usesLeft() < USES_LEFT) continue;
            if (tool.damage() > most + 1e-6) {
                most = tool.damage();
                best = tool.slot();
            }
        }
        return best;
    }

    /**
     * The slot to hold for a blow with the hand, when {@link #choose} gives none (the lead's mend): with no slot given the
     * blow is struck with whatever is selected, after its climb most likely the tool just spared. An empty hotbar slot, else
     * one holding what does not wear (blocks, food); -1 when every slot holds a tool, so no blow is struck.
     * {@code empty[s]} and {@code wears[s]} for hotbar slots 0 to 8.
     */
    static int hand(boolean[] empty, boolean[] wears) {
        for (int s = 0; s < empty.length; s++) if (empty[s]) return s;
        for (int s = 0; s < wears.length; s++) if (!wears[s]) return s;
        return -1;
    }
}
