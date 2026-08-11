package net.shadowmage.ancientwarfare.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;
import net.shadowmage.ancientwarfare.core.tile.DraftingStationBlockEntity;
import org.jetbrains.annotations.Nullable;
import net.minecraftforge.network.NetworkHooks;
import net.shadowmage.ancientwarfare.core.structure.PlayerStructureTemplateData;
import net.shadowmage.ancientwarfare.core.structure.AwsTemplatePlacer;

public class DraftingStationBlock extends BaseEntityBlock {
    public DraftingStationBlock(Properties properties) { super(properties); }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new DraftingStationBlockEntity(pos, state); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, AWCoreBlockEntities.DRAFTING_STATION.get(), DraftingStationBlockEntity::serverTick);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof DraftingStationBlockEntity station) {
            var templates = net.shadowmage.ancientwarfare.core.menu.DraftingStationMenu.serverTemplateSummaries(serverPlayer.serverLevel());
            NetworkHooks.openScreen(serverPlayer, station, buffer -> {
                buffer.writeBlockPos(pos);
                buffer.writeVarInt(templates.size());
                templates.forEach(template -> {
                    buffer.writeUtf(template.id(), 256);
                    buffer.writeUtf(template.label(), 128);
                    buffer.writeVarInt(template.materials().size());
                    template.materials().forEach(resource -> {
                        buffer.writeVarInt(net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(
                                net.minecraft.core.registries.BuiltInRegistries.ITEM.get(resource.itemId())));
                        buffer.writeVarInt(resource.count());
                    });
                });
            });
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean piston) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof DraftingStationBlockEntity station) Containers.dropContents(level, pos, station);
        super.onRemove(state, level, pos, next, piston);
    }
}
