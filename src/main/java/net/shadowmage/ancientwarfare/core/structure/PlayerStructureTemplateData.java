package net.shadowmage.ancientwarfare.core.structure;

import com.mojang.serialization.DataResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class PlayerStructureTemplateData extends SavedData {
    private static final String DATA_NAME = "ancientwarfare_player_structures";
    private static final int MAX_AXIS = 96;
    private static final int MAX_BLOCKS = 96 * 96 * 96;
    private final Map<String, PlayerTemplate> templates = new LinkedHashMap<>();

    public static PlayerStructureTemplateData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                PlayerStructureTemplateData::load, PlayerStructureTemplateData::new, DATA_NAME);
    }

    public static PlayerStructureTemplateData load(CompoundTag tag) {
        PlayerStructureTemplateData data = new PlayerStructureTemplateData();
        ListTag list = tag.getList("Templates", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            PlayerTemplate template = PlayerTemplate.load(list.getCompound(i));
            if (!template.name().isBlank()) {
                data.templates.put(template.name(), template);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        templates.values().forEach(template -> list.add(template.save()));
        tag.put("Templates", list);
        return tag;
    }

    public List<PlayerTemplate> templates() {
        return templates.values().stream().sorted(Comparator.comparing(PlayerTemplate::name)).toList();
    }

    public Optional<PlayerTemplate> template(String name) {
        return Optional.ofNullable(templates.get(name));
    }

    public CaptureResult capture(ServerLevel level, String requestedName, BlockPos first, BlockPos second, BlockPos origin) {
        String name = sanitizeName(requestedName);
        if (name.isBlank()) {
            return new CaptureResult(false, "message.ancientwarfare.structure_scan.invalid_name", 0);
        }
        BlockPos min = new BlockPos(Math.min(first.getX(), second.getX()), Math.min(first.getY(), second.getY()), Math.min(first.getZ(), second.getZ()));
        BlockPos max = new BlockPos(Math.max(first.getX(), second.getX()), Math.max(first.getY(), second.getY()), Math.max(first.getZ(), second.getZ()));
        int sizeX = max.getX() - min.getX() + 1;
        int sizeY = max.getY() - min.getY() + 1;
        int sizeZ = max.getZ() - min.getZ() + 1;
        long volume = (long) sizeX * sizeY * sizeZ;
        if (sizeX > MAX_AXIS || sizeY > MAX_AXIS || sizeZ > MAX_AXIS || volume > MAX_BLOCKS) {
            return new CaptureResult(false, "message.ancientwarfare.structure_scan.too_large", (int) Math.min(Integer.MAX_VALUE, volume));
        }
        List<TemplateBlock> blocks = new ArrayList<>((int) volume);
        Map<ResourceLocation, Integer> resources = new LinkedHashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState state = level.getBlockState(pos);
            CompoundTag blockEntityTag = null;
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity != null) {
                blockEntityTag = blockEntity.saveWithFullMetadata();
                blockEntityTag.remove("x");
                blockEntityTag.remove("y");
                blockEntityTag.remove("z");
            }
            blocks.add(new TemplateBlock(pos.subtract(origin), state, blockEntityTag));
            if (!state.isAir() && state.getBlock() != Blocks.STRUCTURE_VOID) {
                Item item = state.getBlock().asItem();
                if (item != net.minecraft.world.item.Items.AIR) {
                    resources.merge(BuiltInRegistries.ITEM.getKey(item), 1, Integer::sum);
                }
            }
        }
        boolean replaced = templates.containsKey(name);
        PlayerTemplate template = new PlayerTemplate(name, sizeX, sizeY, sizeZ, blocks,
                resources.entrySet().stream().map(entry -> new RequiredItem(entry.getKey(), entry.getValue())).toList());
        templates.put(name, template);
        setDirty();
        return new CaptureResult(true, replaced ? "message.ancientwarfare.structure_scan.replaced"
                : "message.ancientwarfare.structure_scan.saved", blocks.size());
    }

    public boolean remove(String requestedName) {
        String name = sanitizeName(requestedName);
        if (name.isBlank() || templates.remove(name) == null) {
            return false;
        }
        setDirty();
        return true;
    }

    private static String sanitizeName(String requestedName) {
        String value = requestedName == null ? "" : requestedName.trim();
        value = value.replaceAll("[^\\p{L}\\p{N}_ .-]", "_");
        return value.length() > 48 ? value.substring(0, 48) : value;
    }

    public record CaptureResult(boolean success, String messageKey, int blockCount) {}

    public record RequiredItem(ResourceLocation itemId, int count) {
        public ItemStack displayStack() {
            Item item = BuiltInRegistries.ITEM.get(itemId);
            return item == net.minecraft.world.item.Items.AIR ? ItemStack.EMPTY : new ItemStack(item, Math.min(count, item.getMaxStackSize()));
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Item", itemId.toString());
            tag.putInt("Count", count);
            return tag;
        }

        static RequiredItem load(CompoundTag tag) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("Item"));
            return new RequiredItem(id == null ? new ResourceLocation("minecraft", "air") : id, Math.max(0, tag.getInt("Count")));
        }
    }

    public record TemplateBlock(BlockPos relativePos, BlockState state, CompoundTag blockEntityTag) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("X", relativePos.getX());
            tag.putInt("Y", relativePos.getY());
            tag.putInt("Z", relativePos.getZ());
            BlockState.CODEC.encodeStart(NbtOps.INSTANCE, state).result().ifPresent(encoded -> tag.put("State", encoded));
            if (blockEntityTag != null) {
                tag.put("BlockEntity", blockEntityTag.copy());
            }
            return tag;
        }

        static TemplateBlock load(CompoundTag tag) {
            DataResult<BlockState> decoded = BlockState.CODEC.parse(NbtOps.INSTANCE, tag.get("State"));
            BlockState state = decoded.result().orElse(Blocks.AIR.defaultBlockState());
            CompoundTag blockEntity = tag.contains("BlockEntity", Tag.TAG_COMPOUND) ? tag.getCompound("BlockEntity") : null;
            return new TemplateBlock(new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z")), state, blockEntity);
        }
    }

    public record PlayerTemplate(String name, int sizeX, int sizeY, int sizeZ, List<TemplateBlock> blocks,
                                 List<RequiredItem> resources) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Name", name);
            tag.putInt("SizeX", sizeX);
            tag.putInt("SizeY", sizeY);
            tag.putInt("SizeZ", sizeZ);
            ListTag blockList = new ListTag();
            blocks.forEach(block -> blockList.add(block.save()));
            tag.put("Blocks", blockList);
            ListTag resourceList = new ListTag();
            resources.forEach(resource -> resourceList.add(resource.save()));
            tag.put("Resources", resourceList);
            return tag;
        }

        static PlayerTemplate load(CompoundTag tag) {
            List<TemplateBlock> blocks = new ArrayList<>();
            ListTag blockList = tag.getList("Blocks", Tag.TAG_COMPOUND);
            for (int i = 0; i < blockList.size(); i++) {
                blocks.add(TemplateBlock.load(blockList.getCompound(i)));
            }
            List<RequiredItem> resources = new ArrayList<>();
            ListTag resourceList = tag.getList("Resources", Tag.TAG_COMPOUND);
            for (int i = 0; i < resourceList.size(); i++) {
                resources.add(RequiredItem.load(resourceList.getCompound(i)));
            }
            return new PlayerTemplate(tag.getString("Name"), tag.getInt("SizeX"), tag.getInt("SizeY"), tag.getInt("SizeZ"), blocks, resources);
        }
    }
}
