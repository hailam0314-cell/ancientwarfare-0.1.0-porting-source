package net.shadowmage.ancientwarfare.core.common.engineering;

import net.minecraft.world.item.ItemStack;

public final class EngineeringRecipeLogic {
    private EngineeringRecipeLogic() {}

    public static EngineeringRecipeMatch match(ItemStack[] grid) {
        return EngineeringRecipeRegistry.match(grid);
    }

    public static boolean hasCompletedResearch(java.util.Set<String> completed, String required) {
        if (completed.contains(required) || completed.contains("ancientwarfare:" + required)) {
            return true;
        }
        for (String id : completed) {
            if (id.equals(required) || id.endsWith(":" + required)) {
                return true;
            }
        }
        return false;
    }

}
