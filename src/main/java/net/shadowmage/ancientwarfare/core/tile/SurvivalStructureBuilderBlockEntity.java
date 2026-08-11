package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;
import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkSite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkerAccess;
import net.shadowmage.ancientwarfare.core.structure.AwsTemplatePlacer;
import net.shadowmage.ancientwarfare.core.structure.PlayerStructureTemplateData;

import java.util.HashSet;
import java.util.Set;

public class SurvivalStructureBuilderBlockEntity extends BlockEntity implements WorkSite {
    private static final int BLOCKS_PER_TICK = 64;
    private String templateName = "";
    private int phase;
    private int cursor;
    private BlockPos origin;

    public SurvivalStructureBuilderBlockEntity(BlockPos pos, BlockState state) { super(AWCoreBlockEntities.STRUCTURE_BUILDER_TICKED.get(), pos, state); origin = pos; }
    public void configure(String name) { templateName = name == null ? "" : name; origin = worldPosition; phase = 0; cursor = 0; setChanged(); }

    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, SurvivalStructureBuilderBlockEntity builder) {
        if (level instanceof ServerLevel serverLevel) builder.tickBuild(serverLevel);
    }

    private void tickBuild(ServerLevel level) {
        if (templateName.startsWith("aws:")) {
            String path = templateName.substring(4);
            if (AwsTemplatePlacer.place(level, worldPosition, path, net.minecraft.core.Direction.NORTH)) {
                level.removeBlock(worldPosition, false);
            } else {
                level.removeBlock(worldPosition, false);
            }
            return;
        }
        var template = PlayerStructureTemplateData.get(level).template(templateName).orElse(null);
        if (template == null || template.blocks().isEmpty()) return;
        int budget = BLOCKS_PER_TICK;
        while (budget-- > 0 && cursor < template.blocks().size()) {
            var entry = template.blocks().get(cursor++);
            BlockPos target = origin.offset(entry.relativePos());
            if (phase == 0) {
                if (!target.equals(worldPosition)) level.setBlock(target, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            } else if (!target.equals(worldPosition) && !entry.state().isAir() && entry.state().getBlock() != Blocks.STRUCTURE_VOID) {
                level.setBlock(target, entry.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                BlockEntity placed = level.getBlockEntity(target);
                if (entry.blockEntityTag() != null && placed != null) {
                    CompoundTag tag = entry.blockEntityTag().copy(); tag.putInt("x", target.getX()); tag.putInt("y", target.getY()); tag.putInt("z", target.getZ()); placed.load(tag); placed.setChanged();
                }
            }
        }
        if (cursor >= template.blocks().size()) {
            cursor = 0;
            phase++;
            if (phase > 1) {
                Set<Long> positions = new HashSet<>();
                template.blocks().forEach(entry -> positions.add(origin.offset(entry.relativePos()).asLong()));
                AwsTemplatePlacer.refreshHorizontalConnections(level, positions);
                level.removeBlock(worldPosition, false);
            }
            setChanged();
        }
    }

    /**
     * Structure builders are crafting work sites in the old AW work system.
     * A hammer-equipped worker can therefore be assigned to the finished
     * builder and will advance the same build routine used by the block ticker.
     */
    @Override
    public boolean hasWork() {
        if (level == null || level.isClientSide || templateName.isBlank()) {
            return false;
        }
        if (templateName.startsWith("aws:")) {
            return level.getBlockEntity(worldPosition) == this;
        }
        var template = PlayerStructureTemplateData.get((ServerLevel) level).template(templateName).orElse(null);
        return template != null && !template.blocks().isEmpty() && phase <= 1 && level.getBlockEntity(worldPosition) == this;
    }

    @Override
    public void addEnergyFromWorker(WorkerAccess worker) {
        if (!(level instanceof ServerLevel serverLevel)
                || !worker.canWorkAt(getWorkType())
                || !hasWork()) {
            return;
        }
        // One worker visit is one old-style work unit. The normal server tick
        // remains active for compatibility with builders placed by players.
        tickBuild(serverLevel);
        setChanged();
    }

    @Override
    public NpcWorkType getWorkType() {
        return NpcWorkType.CRAFTING;
    }

    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); tag.putString("TemplateName", templateName); tag.putInt("Phase", phase); tag.putInt("Cursor", cursor); tag.putLong("Origin", origin.asLong()); }
    @Override public void load(CompoundTag tag) { super.load(tag); templateName = tag.getString("TemplateName"); phase = tag.getInt("Phase"); cursor = tag.getInt("Cursor"); origin = tag.contains("Origin") ? BlockPos.of(tag.getLong("Origin")) : worldPosition; }
}
