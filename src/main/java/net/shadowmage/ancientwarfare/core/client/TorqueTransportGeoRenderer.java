package net.shadowmage.ancientwarfare.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.Direction;
import net.shadowmage.ancientwarfare.core.block.TorqueTransportBlock;
import net.shadowmage.ancientwarfare.core.tile.TorqueTransportBlockEntity;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class TorqueTransportGeoRenderer extends GeoBlockRenderer<TorqueTransportBlockEntity> {
    public TorqueTransportGeoRenderer() {
        super(new TorqueTransportGeoModel());
    }

    @Override
    protected Direction getFacing(TorqueTransportBlockEntity animatable) {
        if (animatable.getBlockState().getBlock() instanceof TorqueTransportBlock block
                && block.getKind() != net.shadowmage.ancientwarfare.core.common.torque.TorqueTransportKind.SHAFT) {
            // Router bones are authored in world directions. Their center-face
            // variant is selected by the model instead of rotating everything.
            return Direction.NORTH;
        }
        return animatable.getBlockState().hasProperty(TorqueTransportBlock.FACING)
                ? animatable.getBlockState().getValue(TorqueTransportBlock.FACING)
                : Direction.NORTH;
    }

    @Override
    protected void rotateBlock(Direction facing, PoseStack poseStack) {
        if (facing.getAxis() == Direction.Axis.Y) {
            // Gecko rotates vertical facings around the block's bottom center.
            // The shaft geometry is centered in the block, so move the pivot to
            // the true block center before applying the vertical rotation.
            poseStack.translate(0.0D, 0.5D, 0.0D);
            super.rotateBlock(facing, poseStack);
            poseStack.translate(0.0D, -0.5D, 0.0D);
            return;
        }
        super.rotateBlock(facing, poseStack);
    }
}
