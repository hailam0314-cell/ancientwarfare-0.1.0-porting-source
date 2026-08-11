package net.shadowmage.ancientwarfare.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.structure.AwsTemplateBlockItem;
import net.shadowmage.ancientwarfare.core.structure.AwsTemplatePlacer;
import org.jetbrains.annotations.Nullable;

public class UndeadCemeterySkullMarkerBlock extends Block {
    public UndeadCemeterySkullMarkerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            String template = AwsTemplateBlockItem.template(stack);
            Direction facing = placer == null ? Direction.NORTH : placer.getDirection();
            if (!AwsTemplatePlacer.place(level, pos, template, facing)) {
                level.removeBlock(pos, false);
            }
        }
    }
}
