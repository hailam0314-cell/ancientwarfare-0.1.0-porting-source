package net.shadowmage.ancientwarfare.core.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

import javax.annotation.Nullable;

public class CatapultAmmoItem extends Item {
    private final CatapultAmmoType ammoType;

    public CatapultAmmoItem(CatapultAmmoType ammoType) {
        super(new Item.Properties().stacksTo(16));
        this.ammoType = ammoType;
    }

    public CatapultAmmoType ammoType() {
        return ammoType;
    }

    public static CatapultAmmoType ammoType(ItemStack stack) {
        return stack.getItem() instanceof CatapultAmmoItem ammo ? ammo.ammoType() : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ancientwarfare.catapult_ammo.weight", ammoType.weight()).withStyle(ChatFormatting.GRAY));
        if (ammoType.damage() > 0.0F) {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.catapult_ammo.damage", formatNumber(ammoType.damage())).withStyle(ChatFormatting.GRAY));
        }
        if (ammoType.explosionPower() > 0.0F) {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.catapult_ammo.explosion_power", formatNumber(ammoType.explosionPower())).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable(ammoType.effectTranslationKey(), ammoType.submunitionCount(), ammoType.areaTier()).withStyle(ChatFormatting.DARK_GRAY));
    }

    private static String formatNumber(float value) {
        return value == (int) value ? Integer.toString((int) value) : String.format("%.1f", value);
    }
}
