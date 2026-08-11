package net.shadowmage.ancientwarfare.core.crafting;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.init.AWCoreRecipeSerializers;
import net.shadowmage.ancientwarfare.core.item.CombatOrderItem;
import net.shadowmage.ancientwarfare.core.item.RoutingOrderItem;
import net.shadowmage.ancientwarfare.core.item.TradeOrderItem;
import net.shadowmage.ancientwarfare.core.item.UpkeepOrderItem;
import net.shadowmage.ancientwarfare.core.item.WorkOrderItem;

public class OrderCopyingRecipe extends CustomRecipe {
    public OrderCopyingRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return getOrderPair(container) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        OrderPair pair = getOrderPair(container);
        if (pair == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = pair.blank().copy();
        result.setCount(2);
        result.setTag(pair.template().getTag() == null ? null : pair.template().getTag().copy());
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AWCoreRecipeSerializers.ORDER_COPYING.get();
    }

    private static OrderPair getOrderPair(CraftingContainer container) {
        ItemStack first = ItemStack.EMPTY;
        ItemStack second = ItemStack.EMPTY;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (first.isEmpty()) {
                first = stack;
            } else if (second.isEmpty()) {
                second = stack;
            } else {
                return null;
            }
        }
        if (first.isEmpty() || second.isEmpty() || first.getItem() != second.getItem() || !isCopyableOrder(first.getItem())) {
            return null;
        }
        if (first.hasTag() == second.hasTag()) {
            return null;
        }
        return first.hasTag() ? new OrderPair(first, second) : new OrderPair(second, first);
    }

    private static boolean isCopyableOrder(Item item) {
        return item instanceof WorkOrderItem
                || item instanceof RoutingOrderItem
                || item instanceof UpkeepOrderItem
                || item instanceof TradeOrderItem
                || item instanceof CombatOrderItem;
    }

    private record OrderPair(ItemStack template, ItemStack blank) {}
}
