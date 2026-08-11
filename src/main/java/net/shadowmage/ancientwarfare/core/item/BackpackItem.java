package net.shadowmage.ancientwarfare.core.item;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.menu.BackpackMenu;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.backpack.BackpackData;

public class BackpackItem extends Item {
    public static final String LEVEL_TAG = BackpackData.LEVEL_TAG;
    public static final String ITEMS_TAG = BackpackData.ITEMS_TAG;
    public static final int MAX_LEVEL = BackpackData.MAX_LEVEL;

    public BackpackItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public static int getLevel(ItemStack stack) {
        return BackpackData.getLevel(stack);
    }

    public static void setLevel(ItemStack stack, int level) {
        BackpackData.setLevel(stack, level);
    }

    public static ItemStack create(int level) {
        ItemStack stack = AWCoreRegistryAccess.stack(AWCoreIds.BACKPACK);
        setLevel(stack, level);
        return stack;
    }

    public static int getSlotCount(ItemStack stack) {
        return BackpackData.getSlotCount(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.ancientwarfare.backpack." + getLevel(stack));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            AWCorePlatform.openMenu(player, new SimpleMenuProvider(
                    (containerId, inventory, openedPlayer) -> new BackpackMenu(containerId, inventory, hand),
                    Component.translatable("container.ancientwarfare.backpack")),
                    buffer -> buffer.writeEnum(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Size: " + getSlotCount(stack)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Right-click to open").withStyle(ChatFormatting.DARK_GRAY));
    }
}
