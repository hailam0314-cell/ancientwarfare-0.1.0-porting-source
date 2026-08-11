package net.shadowmage.ancientwarfare.core.common.engineering;

import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public record EngineeringRecipeMatch(@Nullable EngineeringRecipe recipe) {
    public static final EngineeringRecipeMatch NONE = new EngineeringRecipeMatch(null);

    public static EngineeringRecipeMatch recipe(EngineeringRecipe recipe) {
        return new EngineeringRecipeMatch(recipe);
    }

    public boolean isPresent() {
        return recipe != null;
    }

    public ItemStack result() {
        return recipe == null ? ItemStack.EMPTY : recipe.assemble();
    }

    @Nullable
    public String requiredResearch() {
        return recipe == null ? null : recipe.requiredResearch();
    }
}
