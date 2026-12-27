package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.EmptyBlockView;

/**
 * In plain terms: players see a lake as far out as they should, whichever water the server happened to look at first (F-22c226).
 *
 * Technical: the game keeps one shape for each state of a fluid for as long as it runs ({@code FlowableFluid.getShape}), made from the first of
 * it that anything asks about. Its check for the same fluid above asks for level 9, which no fluid has, so a first ask of still water under more
 * water has it keep a full block for all still water: a flat sight line then ends on the water before the one looked at, and from the shore a
 * player sees some five blocks of a lake and not seventeen. Two of fifty real servers ran so from their first minutes to their end. Asked here once,
 * with nothing above, before there is a world: the game keeps each state at its own height.
 *
 * Not the falling ones: a falling cell nearly always has its own fluid over it and is kept as a full block, rightly. At its own height there would
 * be a gap in every cell of a waterfall for a line to slip through.
 */
final class FluidShapes {
    private FluidShapes() { }

    /** Still water and lava, and each of their flowing levels that doesn't fall. */
    static List<FluidState> asked() {
        var states = new ArrayList<FluidState>();
        for (FlowableFluid fluid : new FlowableFluid[] {(FlowableFluid) Fluids.WATER, (FlowableFluid) Fluids.LAVA}) {
            states.add(fluid.getStill(false));
            for (int level = 1; level <= 7; level++) states.add(fluid.getFlowing(level, false));
        }
        return states;
    }

    /** Has the game make and keep the shape of each, at its own height; said once, with the heights it got. */
    static void keep() {
        KindredMod.LOGGER.info("F-22c226: the shapes of water and lava asked for before any world: {}", asked().stream()
                .map(state -> (!state.isStill() ? "level " + state.getLevel() : state.getFluid() == Fluids.LAVA ? "lava still" : "water still") + " " + String.format(Locale.ROOT, "%.3f", height(state)))
                .collect(Collectors.joining(", ")));
    }

    /** The top of the shape the game keeps for {@code state}, made now if it has none. */
    static double height(FluidState state) {
        return state.getShape(EmptyBlockView.INSTANCE, BlockPos.ORIGIN).getMax(Direction.Axis.Y);
    }
}
