package net.shadowmage.ancientwarfare.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import net.shadowmage.ancientwarfare.core.menu.StructureScannerMenu;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.structure.PlayerStructureTemplateData;

public class StructureScannerBlock extends Block {
    public StructureScannerBlock(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            MenuProvider provider = new SimpleMenuProvider((id, inventory, ignored) -> new StructureScannerMenu(id, inventory, pos), getName());
            NetworkHooks.openScreen(serverPlayer, provider, buffer -> {
                buffer.writeBlockPos(pos);
                var scanner = serverPlayer.getMainHandItem().is(AWCoreItems.STRUCTURE_SCANNER.get()) ? serverPlayer.getMainHandItem() : serverPlayer.getOffhandItem();
                var tag = scanner.getTag();
                StructureScannerMenu.writeOptionalPos(buffer, tag != null && tag.contains("FirstPos") ? BlockPos.of(tag.getLong("FirstPos")) : null);
                StructureScannerMenu.writeOptionalPos(buffer, tag != null && tag.contains("SecondPos") ? BlockPos.of(tag.getLong("SecondPos")) : null);
                StructureScannerMenu.writeOptionalPos(buffer, tag != null && tag.contains("BuildOrigin") ? BlockPos.of(tag.getLong("BuildOrigin")) : null);
                var templates = PlayerStructureTemplateData.get(serverPlayer.serverLevel()).templates();
                buffer.writeVarInt(Math.min(512, templates.size()));
            });
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
