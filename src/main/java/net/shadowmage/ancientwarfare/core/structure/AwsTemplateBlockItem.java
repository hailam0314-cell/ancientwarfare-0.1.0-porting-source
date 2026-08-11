package net.shadowmage.ancientwarfare.core.structure;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AwsTemplateBlockItem extends BlockItem {
    public static final String TEMPLATE_TAG = "aw_template";

    public AwsTemplateBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static ItemStack create(Block block, String template) {
        ItemStack stack = new ItemStack(block);
        stack.getOrCreateTag().putString(TEMPLATE_TAG, template);
        return stack;
    }

    public static String template(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TEMPLATE_TAG)) {
            return tag.getString(TEMPLATE_TAG);
        }
        return AwsTemplateIndex.defaultTemplate();
    }

    @Override
    public Component getName(ItemStack stack) {
        String template = template(stack);
        if (template.isBlank()) {
            return Component.translatable(getDescriptionId(stack));
        }
        int slash = template.lastIndexOf('/');
        String fileName = slash >= 0 ? template.substring(slash + 1) : template;
        return Component.literal(fileName.endsWith(".aws") ? fileName.substring(0, fileName.length() - 4) : fileName);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String template = template(stack);
        if (!template.isBlank()) {
            tooltip.add(Component.literal(template).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
