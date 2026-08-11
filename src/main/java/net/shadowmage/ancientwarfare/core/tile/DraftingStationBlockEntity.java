package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlocks;
import net.shadowmage.ancientwarfare.core.menu.DraftingStationMenu;
import net.shadowmage.ancientwarfare.core.structure.PlayerStructureTemplateData;
import net.shadowmage.ancientwarfare.core.structure.AwsTemplatePlacer;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DraftingStationBlockEntity extends BlockEntity implements Container, MenuProvider {
    private final NonNullList<ItemStack> items = NonNullList.withSize(28, ItemStack.EMPTY);
    private String selectedTemplate = "";
    private boolean started;

    public DraftingStationBlockEntity(BlockPos pos, BlockState state) { super(AWCoreBlockEntities.DRAFTING_STATION.get(), pos, state); }
    public static void serverTick(Level level, BlockPos pos, BlockState state, DraftingStationBlockEntity station) { if (station.started) station.consumeAndCraft(); }

    public void selectTemplate(String name) { selectedTemplate = name == null ? "" : name; started = false; setChanged(); }
    public String selectedTemplate() { return selectedTemplate; }
    public void start() { if (!selectedTemplate.isBlank()) { started = true; setChanged(); } }

    private void consumeAndCraft() {
        if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel) || !items.get(27).isEmpty()) return;
        var template = PlayerStructureTemplateData.get(serverLevel).template(selectedTemplate).orElse(null);
        List<ResourceEntry> resources;
        if (template != null) {
            resources = template.resources().stream().map(r -> new ResourceEntry(r.itemId(), r.count())).toList();
        } else if (selectedTemplate.startsWith("aws:")) {
            String path = selectedTemplate.substring(4);
            resources = AwsTemplatePlacer.survivalTemplates().stream().filter(r -> r.path().equals(path)).findFirst()
                    .map(r -> r.resources().stream().map(s -> new ResourceEntry(s.itemId(), s.count())).toList()).orElse(List.of());
        } else {
            resources = List.of();
        }
        if (resources.isEmpty()) { started = false; return; }
        Map<net.minecraft.world.item.Item, Integer> available = new LinkedHashMap<>();
        for (int i = 0; i < 27; i++) if (!items.get(i).isEmpty()) available.merge(items.get(i).getItem(), items.get(i).getCount(), Integer::sum);
        for (var resource : resources) {
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(resource.itemId());
            if (available.getOrDefault(item, 0) < resource.count()) return;
        }
        for (var resource : resources) {
            int remaining = resource.count();
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(resource.itemId());
            for (int i = 0; i < 27 && remaining > 0; i++) if (items.get(i).is(item)) {
                int take = Math.min(remaining, items.get(i).getCount()); items.get(i).shrink(take); remaining -= take;
            }
        }
        ItemStack output = new ItemStack(AWCoreBlocks.STRUCTURE_BUILDER_TICKED.get());
        output.getOrCreateTag().putString("TemplateName", selectedTemplate);
        items.set(27, output); started = false; setChanged();
    }

    private record ResourceEntry(net.minecraft.resources.ResourceLocation itemId, int count) {}

    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); ContainerHelper.saveAllItems(tag, items); tag.putString("TemplateName", selectedTemplate); tag.putBoolean("Started", started); }
    @Override public void load(CompoundTag tag) { super.load(tag); ContainerHelper.loadAllItems(tag, items); selectedTemplate = tag.getString("TemplateName"); started = tag.getBoolean("Started"); }
    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public boolean stillValid(Player player) { return level != null && level.getBlockEntity(worldPosition) == this && player.distanceToSqr(worldPosition.getCenter()) <= 64.0D; }
    @Override public void clearContent() { items.clear(); setChanged(); }
    @Override public Component getDisplayName() { return Component.translatable("block.ancientwarfare.drafting_station"); }
    @Nullable @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new DraftingStationMenu(id, inventory, worldPosition); }
}
