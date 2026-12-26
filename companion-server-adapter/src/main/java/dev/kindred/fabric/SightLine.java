package dev.kindred.fabric;

/**
 * What one sight line sees of a fortress (F-25c6v): the first block the line meets that it cannot pass is all it sees,
 * and that block is a sighting only when it is a fortress's bricks within reach. The line passes air and blocks with no
 * collision shape (fire, roots, vines), as the far fan's cast always has ({@code RaycastContext.ShapeType.COLLIDER}); the
 * far fan's lines and the level coverage lines both go by this, the cast itself finding the first block. No world access.
 */
final class SightLine {
    /** What a line meets, cell by cell from the eye. */
    enum Met { AIR, PASSABLE, BRICK, OTHER }

    private SightLine() {}

    /** The index of the first cell in {@code along} the line stops at (neither air nor passable), or -1. */
    static int first(Met[] along) {
        for (int i = 0; i < along.length; i++) if (along[i] != Met.AIR && along[i] != Met.PASSABLE) return i;
        return -1;
    }

    /** Whether the block the line stopped at, {@code met} at {@code distance} from the eye, is a fortress sighting. */
    static boolean seesFortress(Met met, double distance, double reach) {
        return met == Met.BRICK && distance <= reach;
    }

    /** As the two together: the cells along the line at {@code spacing} blocks apart, the first at {@code spacing}. */
    static boolean seesFortress(Met[] along, double spacing, double reach) {
        int i = first(along);
        return i >= 0 && seesFortress(along[i], (i + 1) * spacing, reach);
    }
}
