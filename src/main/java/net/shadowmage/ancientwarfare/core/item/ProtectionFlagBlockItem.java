package net.shadowmage.ancientwarfare.core.item;

import java.util.Locale;
import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.shadowmage.ancientwarfare.core.block.ProtectionFlagBlock;
import net.shadowmage.ancientwarfare.core.tile.ProtectionFlagBlockEntity;

public class ProtectionFlagBlockItem extends BlockItem {
    public ProtectionFlagBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static ItemStack create(Block block, String factionName) {
        ItemStack stack = new ItemStack(block);
        String faction = normalize(factionName);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("FlagName", faction);
        tag.putString("name", faction);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        String faction = factionName(stack);
        if (faction.isBlank() || "generic".equals(faction)) {
            return super.getName(stack);
        }
        return Component.literal(displayFactionName(faction) + " ")
                .append(Component.translatable("block.ancientwarfare.protection_flag"));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private final BlockEntityWithoutLevelRenderer renderer = new BlockEntityWithoutLevelRenderer(
                    Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                    Minecraft.getInstance().getEntityModels()) {
                @Override
                public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                                         MultiBufferSource buffers, int packedLight, int packedOverlay) {
                    ProtectionFlagBlockEntity flag = new ProtectionFlagBlockEntity(BlockPos.ZERO,
                            ProtectionFlagBlockItem.this.getBlock().defaultBlockState()
                                    .setValue(ProtectionFlagBlock.ROTATION, 0));
                    flag.loadFromItem(stack);
                    poseStack.pushPose();
                    poseStack.translate(0.0D, -0.15D, 0.0D);
                    poseStack.scale(0.75F, 0.75F, 0.75F);
                    Minecraft.getInstance().getBlockEntityRenderDispatcher()
                            .renderItem(flag, poseStack, buffers, packedLight, packedOverlay);
                    poseStack.popPose();
                }
            };

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return renderer;
            }
        });
    }

    private static String factionName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return "generic";
        }
        return normalize(tag.contains("FlagName") ? tag.getString("FlagName") : tag.getString("name"));
    }

    private static String displayFactionName(String faction) {
        StringBuilder result = new StringBuilder(faction.length());
        boolean upper = true;
        for (int i = 0; i < faction.length(); i++) {
            char character = faction.charAt(i);
            if (character == '_' || character == '-' || character == '.') {
                result.append(' ');
                upper = true;
            } else {
                result.append(upper ? Character.toUpperCase(character) : character);
                upper = false;
            }
        }
        return result.toString();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
