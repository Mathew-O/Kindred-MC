package dev.kindred.fabric.audit;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.kindred.fabric.FixtureReach;
import dev.kindred.fabric.KindredMod;
import net.minecraft.test.GameTestState;
import net.minecraft.test.TestStructurePlacer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/**
 * Each test placed with its recorded reach round its plot left free (F-22c151): the placer's row moves on by the test's
 * west reach before the plot and its east reach after it, the plot stands its north reach into its row, and the row is as
 * deep as the plot with its north and south reach. So no later plot is put where an earlier test keeps ground, and no
 * test keeps ground where an earlier plot stands, live or ended, in this batch or one before (the placer goes on in the
 * same rows from batch to batch and leaves ended plots standing). A test with Nether ground has its span there reserved,
 * scaled, where that is more (F-22c151a). A test with no reach recorded is placed as before.
 * Gametest source set only: this mixin's config is the gametest mod's, never the shipped jar's.
 */
@Mixin(TestStructurePlacer.class)
abstract class TestStructurePlacerMixin {
    @Shadow @Final private BlockPos.Mutable mutablePos;
    @org.spongepowered.asm.mixin.Unique private static boolean kindred$diagnosticPlaced;

    /** The reach of the test being placed, while its placing runs, for the plot box the placer steps by. */
    private static final ThreadLocal<int[]> PLACING = new ThreadLocal<>();

    @WrapMethod(method = "spawnStructure")
    private Optional<GameTestState> kindred$withItsReach(GameTestState state, Operation<Optional<GameTestState>> original) {
        if (!kindred$diagnosticPlaced) {
            mutablePos.set(160000, mutablePos.getY(), 160000);
            kindred$diagnosticPlaced = true;
        }
        int[] reach = FixtureReach.reservation(state.getTemplatePath());
        // Its west reach left free behind it in the row, and its plot stood its north reach into the row.
        mutablePos.move(reach[0], 0, reach[2]);
        PLACING.set(reach);
        try {
            var placed = original.call(state);
            placed.ifPresent(test -> {
                Box plot;
                try {
                    plot = test.getBoundingBox();
                } catch (RuntimeException unplaced) {
                    return;
                }
                var clashes = FixtureReach.placed(test.getTemplatePath(), plot);
                if (!clashes.isEmpty()) {
                    KindredMod.LOGGER.warn("Fixture reach overlap (F-22c151): {} placed on the plot or reserved ground of {}", test.getTemplatePath(), clashes);
                }
            });
            return placed;
        } finally {
            PLACING.remove();
            // The row's own z back: the north reach was this plot's alone (a new row, if the placer began one, is already
            // past the deepest reserved box of the row before).
            mutablePos.move(0, 0, -reach[2]);
        }
    }

    /** The plot box the placer unions into its row and steps along by: with the test's reach east, north and south. */
    @ModifyExpressionValue(method = "spawnStructure", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/test/StructureTestUtil;getStructureBoundingBox(Lnet/minecraft/block/entity/StructureBlockBlockEntity;)Lnet/minecraft/util/math/Box;"))
    private Box kindred$reservedBox(Box plot) {
        int[] reach = PLACING.get();
        if (reach == null) return plot;
        // West is left out here: it was left free by moving the row on before the plot, and the placer steps from the plot.
        return new Box(plot.minX, plot.minY, plot.minZ - reach[2], plot.maxX + reach[1], plot.maxY, plot.maxZ + reach[3]);
    }
}
