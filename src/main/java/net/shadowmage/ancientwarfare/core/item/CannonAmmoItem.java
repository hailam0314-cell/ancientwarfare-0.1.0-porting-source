package net.shadowmage.ancientwarfare.core.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

import javax.annotation.Nullable;

public class CannonAmmoItem extends Item {
    private final CannonAmmoType ammoType;

    public CannonAmmoItem(CannonAmmoType ammoType) {
        super(new Item.Properties().stacksTo(16));
        this.ammoType = ammoType;
    }

    public CannonAmmoType ammoType() {
        return ammoType;
    }

    public static CannonAmmoType ammoType(ItemStack stack) {
        return stack.getItem() instanceof CannonAmmoItem ammo ? ammo.ammoType() : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ancientwarfare.cannon_ammo.weight", ammoType.weight()).withStyle(ChatFormatting.GRAY));
        if (ammoType.damage() > 0.0F) {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.cannon_ammo.damage", formatNumber(ammoType.damage())).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable(ammoType.effectTranslationKey(), ammoType.pelletCount()).withStyle(ChatFormatting.DARK_GRAY));
    }

    private static String formatNumber(float value) {
        return value == (int) value ? Integer.toString((int) value) : String.format("%.1f", value);
    }
}
