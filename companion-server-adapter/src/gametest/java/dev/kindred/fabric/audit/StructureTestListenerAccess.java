package dev.kindred.fabric.audit;

import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Vanilla's failed-test book, made as a failure makes it, through {@code StructureTestListenerMixin}'s cut (F-22c154): for
 * {@code NativeFailurePageGameTests} to check that no failure's page can exceed what a page can be saved with.
 */
@Mixin(targets = "net.minecraft.test.StructureTestListener")
public interface StructureTestListenerAccess {
    @Invoker("createBookWithText")
    static ItemStack kindred$book(String templatePath, boolean required, String text) {
        throw new AssertionError("mixin");
    }
}
