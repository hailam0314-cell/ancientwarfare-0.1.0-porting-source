package net.shadowmage.ancientwarfare.core.common.worksite;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class WorkSites {
    private static final int BOUNDED_SEARCH_RADIUS = 16;

    private WorkSites() {}

    public static Optional<WorkSite> get(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return Optional.empty();
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof WorkSite workSite) {
            return Optional.of(workSite);
        }
        return findBoundedWorkSite(level, pos);
    }

    private static Optional<WorkSite> findBoundedWorkSite(Level level, BlockPos target) {
        BlockPos min = target.offset(-BOUNDED_SEARCH_RADIUS, -2, -BOUNDED_SEARCH_RADIUS);
        BlockPos max = target.offset(BOUNDED_SEARCH_RADIUS, 2, BOUNDED_SEARCH_RADIUS);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockEntity nearby = level.getBlockEntity(pos);
            if (nearby instanceof BoundedWorkSite boundedWorkSite && boundedWorkSite.containsWorkTarget(target)) {
                return Optional.of(boundedWorkSite);
            }
        }
        return Optional.empty();
    }
}
