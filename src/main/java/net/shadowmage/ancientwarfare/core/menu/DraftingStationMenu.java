package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.structure.PlayerStructureTemplateData;
import net.shadowmage.ancientwarfare.core.tile.DraftingStationBlockEntity;
import net.shadowmage.ancientwarfare.core.structure.AwsTemplatePlacer;

import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public class DraftingStationMenu extends AbstractContainerMenu {
    private static volatile List<TemplateSummary> CACHED_TEMPLATES;
    private final BlockPos pos;
    private final DraftingStationBlockEntity station;
    private final List<TemplateSummary> templateSummaries;
    public DraftingStationMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, pos, inventory.player.level() instanceof ServerLevel level
                ? serverTemplateSummaries(level) : List.of());
    }
    public DraftingStationMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos(), readNames(buffer));
    }
    private DraftingStationMenu(int id, Inventory inventory, BlockPos pos, List<TemplateSummary> templateSummaries) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.DRAFTING_STATION), id); this.pos = pos;
        this.templateSummaries = templateSummaries;
        station = inventory.player.level().getBlockEntity(pos) instanceof DraftingStationBlockEntity found ? found : null;
        Container container = station == null ? new SimpleContainer(28) : station;
        for (int row=0;row<3;row++) for(int col=0;col<9;col++) addSlot(new Slot(container,col+row*9,8+col*18,94+row*18));
        addSlot(new Slot(container,27,80,60){ @Override public boolean mayPlace(ItemStack stack){ return false; }});
        for (int row=0;row<3;row++) for(int col=0;col<9;col++) addSlot(new Slot(inventory,col+row*9+9,8+col*18,156+row*18));
        for(int col=0;col<9;col++) addSlot(new Slot(inventory,col,8+col*18,214));
    }
    public BlockPos pos(){ return pos; }
    public String selectedTemplate(){ return station == null ? "" : station.selectedTemplate(); }
    public List<String> templateNames(){ return templateSummaries.stream().map(TemplateSummary::label).toList(); }
    public int templateCount(){ return templateSummaries.size(); }
    public List<MaterialSummary> materials(int index){ return index >= 0 && index < templateSummaries.size() ? templateSummaries.get(index).materials() : List.of(); }
    @Override public boolean clickMenuButton(Player player,int id){ if(station==null)return false; if(id==1000){station.start();return true;} if(id>=0&&id<templateSummaries.size()){station.selectTemplate(templateSummaries.get(id).id());return true;} return false; }
    @Override public boolean stillValid(Player player){ return stillValid(ContainerLevelAccess.create(player.level(),pos),player,AWCoreRegistryAccess.block(AWCoreIds.DRAFTING_STATION)); }
    @Override public ItemStack quickMoveStack(Player player,int index){
        Slot slot = index >= 0 && index < slots.size() ? slots.get(index) : null;
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(); ItemStack copy = stack.copy();
        if (index < 28) {
            if (!moveItemStackTo(stack, 28, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 27, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
    public static List<TemplateSummary> serverTemplateSummaries(ServerLevel level) {
        List<TemplateSummary> cached = CACHED_TEMPLATES;
        if (cached != null) {
            return cached;
        }
        java.util.ArrayList<TemplateSummary> result = new java.util.ArrayList<>();
        for (var template : PlayerStructureTemplateData.get(level).templates()) {
            result.add(new TemplateSummary(template.name(), template.name(), template.resources().stream().map(r -> new MaterialSummary(r.itemId(), r.count())).toList()));
        }
        for (var template : AwsTemplatePlacer.survivalTemplates()) {
            result.add(new TemplateSummary("aws:" + template.path(), template.name(), template.resources().stream().map(r -> new MaterialSummary(r.itemId(), r.count())).toList()));
        }
        result.sort(java.util.Comparator.comparing(TemplateSummary::label, String.CASE_INSENSITIVE_ORDER));
        List<TemplateSummary> immutable = List.copyOf(result);
        CACHED_TEMPLATES = immutable;
        return immutable;
    }
    private static List<TemplateSummary> readNames(FriendlyByteBuf buffer) { int count=Math.min(1024,buffer.readVarInt()); java.util.ArrayList<TemplateSummary> templates=new java.util.ArrayList<>(count); for(int i=0;i<count;i++){String id=buffer.readUtf(256);String label=buffer.readUtf(128);int materialCount=Math.min(4096,buffer.readVarInt());java.util.ArrayList<MaterialSummary> materials=new java.util.ArrayList<>(materialCount);for(int j=0;j<materialCount;j++){var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(buffer.readVarInt());materials.add(new MaterialSummary(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item),buffer.readVarInt()));}templates.add(new TemplateSummary(id,label,materials));} return templates; }
    public record TemplateSummary(String id,String label,List<MaterialSummary> materials) {}
    public record MaterialSummary(ResourceLocation itemId,int count) { public ItemStack stack(){var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId);return item==net.minecraft.world.item.Items.AIR?ItemStack.EMPTY:new ItemStack(item);}}
}
