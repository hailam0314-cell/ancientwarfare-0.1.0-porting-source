package net.shadowmage.ancientwarfare.core.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.CoinMetal;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CoinItem extends Item {
    private static final String METAL_TAG = "metal";

    public CoinItem() {
        super(new Item.Properties());
    }

    public static ItemStack create(CoinMetal metal) {
        ItemStack stack = new ItemStack(net.shadowmage.ancientwarfare.core.init.AWCoreItems.COIN.get());
        setMetal(stack, metal);
        return stack;
    }

    public static CoinMetal getMetal(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? CoinMetal.COPPER : CoinMetal.byId(tag.getString(METAL_TAG));
    }

    public static void setMetal(ItemStack stack, CoinMetal metal) {
        stack.getOrCreateTag().putString(METAL_TAG, metal.id());
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.ancientwarfare.coin." + getMetal(stack).id());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (getMetal(stack) == CoinMetal.ANCIENT) {
            tooltip.add(Component.translatable("item.ancientwarfare.coin.ancient.tooltip").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
        }
    }
}
