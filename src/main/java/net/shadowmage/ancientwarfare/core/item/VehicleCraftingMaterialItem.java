package net.shadowmage.ancientwarfare.core.item;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class VehicleCraftingMaterialItem extends Item {
    public enum MaterialType {
        AMMO_MATERIAL("item.ancientwarfare.ammo_material.tooltip"),
        VEHICLE_COMPONENT("item.ancientwarfare.vehicle_component.tooltip");

        private final String tooltipKey;

        MaterialType(String tooltipKey) {
            this.tooltipKey = tooltipKey;
        }
    }

    private final MaterialType materialType;

    public VehicleCraftingMaterialItem(MaterialType materialType) {
        super(new Item.Properties());
        this.materialType = materialType;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(materialType.tooltipKey).withStyle(ChatFormatting.GRAY));
    }
}
