package net.shadowmage.ancientwarfare.core.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SurvivalStructureBuilderItem extends BlockItem {
    public SurvivalStructureBuilderItem(Block block, Properties properties) {
        super(block, properties.stacksTo(1));
    }

    public static String templateName(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getString("TemplateName") : "";
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String name = templateName(stack);
        if (!name.isBlank()) {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.structure_builder.template", name));
        }
    }
}
