package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class NpcMovementSafety {
    private static final int MAX_SAFE_DROP = 1;

    private NpcMovementSafety() {}

    public static boolean canMoveSafely(Entity entity, Vec3 horizontalDirection) {
        Vec3 horizontal = new Vec3(horizontalDirection.x, 0.0D, horizontalDirection.z);
        if (horizontal.lengthSqr() < 1.0E-6D || !entity.onGround()
                || entity.isInWaterOrBubble() || entity.isInLava()) {
            return true;
        }

        Vec3 direction = horizontal.normalize();
        double lookAhead = Math.max(0.75D, entity.getBbWidth() * 0.6D + horizontal.length());
        Vec3 side = new Vec3(-direction.z, 0.0D, direction.x)
                .scale(Math.max(0.15D, entity.getBbWidth() * 0.32D));
        Vec3 front = entity.position().add(direction.scale(lookAhead));
        double footY = entity.getY();
        return hasSafeSupport(entity, front.x, footY, front.z)
                && hasSafeSupport(entity, front.x + side.x, footY, front.z + side.z)
                && hasSafeSupport(entity, front.x - side.x, footY, front.z - side.z);
    }

    private static boolean hasSafeSupport(Entity entity, double x, double footY, double z) {
        for (int drop = 0; drop <= MAX_SAFE_DROP; drop++) {
            BlockPos pos = BlockPos.containing(x, footY - 0.05D - drop, z);
            BlockState state = entity.level().getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(entity.level(), pos);
            if (shape.isEmpty()) {
                continue;
            }
            double supportTop = pos.getY() + shape.max(Direction.Axis.Y);
            double dropDistance = footY - supportTop;
            if (dropDistance >= -0.6D && dropDistance <= MAX_SAFE_DROP + 0.1D) {
                return true;
            }
        }
        return false;
    }
}
