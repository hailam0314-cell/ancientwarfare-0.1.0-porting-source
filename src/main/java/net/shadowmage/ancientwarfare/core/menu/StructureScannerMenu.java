package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import java.util.List;

public class StructureScannerMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final BlockPos firstPos;
    private final BlockPos secondPos;
    private final BlockPos buildOrigin;
    private final List<String> templateNames;
    public StructureScannerMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, pos, scannerState(inventory), List.of());
    }
    public StructureScannerMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos(), new ScannerState(readOptionalPos(buffer), readOptionalPos(buffer), readOptionalPos(buffer)), readNames(buffer));
    }
    private StructureScannerMenu(int id, Inventory inventory, BlockPos pos, ScannerState state, List<String> names) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.STRUCTURE_SCANNER), id); this.pos = pos;
        this.firstPos = state.first(); this.secondPos = state.second(); this.buildOrigin = state.origin(); this.templateNames = names;
    }
    private static ScannerState scannerState(Inventory inventory) {
        var scanner = inventory.player.getMainHandItem().is(AWCoreItems.STRUCTURE_SCANNER.get()) ? inventory.player.getMainHandItem() : inventory.player.getOffhandItem();
        CompoundTag tag = scanner.getTag();
        return new ScannerState(optionalPos(tag, "FirstPos"), optionalPos(tag, "SecondPos"), optionalPos(tag, "BuildOrigin"));
    }
    private static BlockPos optionalPos(CompoundTag tag, String key) { return tag != null && tag.contains(key) ? BlockPos.of(tag.getLong(key)) : null; }
    private static BlockPos readOptionalPos(FriendlyByteBuf buffer) { return buffer.readBoolean() ? buffer.readBlockPos() : null; }
    private static List<String> readNames(FriendlyByteBuf buffer) { int count = Math.min(512, buffer.readVarInt()); return java.util.Collections.nCopies(count, ""); }
    public record ScannerState(BlockPos first, BlockPos second, BlockPos origin) {}
    public static void writeOptionalPos(FriendlyByteBuf buffer, BlockPos pos) { buffer.writeBoolean(pos != null); if (pos != null) buffer.writeBlockPos(pos); }
    public BlockPos pos() { return pos; }
    public BlockPos firstPos() { return firstPos; }
    public BlockPos secondPos() { return secondPos; }
    public BlockPos buildOrigin() { return buildOrigin; }
    public List<String> templateNames() { return templateNames; }
    @Override public boolean stillValid(Player player) { return stillValid(ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.STRUCTURE_SCANNER_BLOCK)); }
    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
