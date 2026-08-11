package net.shadowmage.ancientwarfare.core.common.engineering;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nullable;

public record EngineeringRecipe(ResourceLocation id, Ingredient[] ingredients, ItemStack result, @Nullable String requiredResearch) {
    public boolean matches(ItemStack[] grid) {
        if (grid.length != ingredients.length) {
            return false;
        }
        for (int slot = 0; slot < ingredients.length; slot++) {
            Ingredient ingredient = ingredients[slot];
            ItemStack stack = grid[slot];
            if (ingredient == Ingredient.EMPTY) {
                if (!stack.isEmpty()) {
                    return false;
                }
            } else if (stack.isEmpty() || !ingredient.test(stack)) {
                return false;
            }
        }
        return true;
    }

    public ItemStack assemble() {
        return result.copy();
    }
}
