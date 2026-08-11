package net.shadowmage.ancientwarfare.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.shadowmage.ancientwarfare.core.block.TorqueTransportBlock;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTransportKind;
import net.shadowmage.ancientwarfare.core.tile.TorqueTransportBlockEntity;

public final class TorqueTransportMixedRenderer implements BlockEntityRenderer<TorqueTransportBlockEntity> {
    private final TorqueTransportRenderer legacy;
    private final TorqueTransportGeoRenderer geo;

    public TorqueTransportMixedRenderer(BlockEntityRendererProvider.Context context) {
        legacy = new TorqueTransportRenderer(context);
        geo = new TorqueTransportGeoRenderer();
    }

    @Override
    public void render(TorqueTransportBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (blockEntity.getBlockState().getBlock() instanceof TorqueTransportBlock block
                && block.getKind() == TorqueTransportKind.SHAFT) {
            geo.render(blockEntity, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
        } else if (blockEntity.getBlockState().getBlock() instanceof TorqueTransportBlock block
                && (block.getKind() == TorqueTransportKind.JUNCTION || block.getKind() == TorqueTransportKind.DISTRIBUTOR)) {
            geo.render(blockEntity, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
        } else {
            legacy.render(blockEntity, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
        }
    }

    @Override
    public int getViewDistance() {
        return Math.max(legacy.getViewDistance(), geo.getViewDistance());
    }
}
