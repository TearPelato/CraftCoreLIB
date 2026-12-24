package net.tearpelato.craftcorelib.api.world.level.client.util.fluid;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.tearpelato.craftcorelib.platform.services.FluidItemHelper;

public class FluidInteractionUtil {
    public static Fluid getFluidFromItemStack(ItemStack stack) {
        if (stack.isEmpty()) return Fluids.EMPTY;
        return FluidItemHelper.get().getFluidFromItemStack(stack);
    }
}