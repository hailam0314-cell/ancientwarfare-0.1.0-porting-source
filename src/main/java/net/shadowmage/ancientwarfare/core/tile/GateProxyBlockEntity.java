package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.entity.GateEntity;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlocks;

import java.util.UUID;

public class GateProxyBlockEntity extends BlockEntity {
    private UUID gateUuid;
    private int orphanTicks;

    public GateProxyBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreBlockEntities.GATE_PROXY.get(), pos, state);
    }

    public void setGateUuid(UUID gateUuid) {
        this.gateUuid = gateUuid;
        setChanged();
    }

    public Entity getGate(ServerLevel level) {
        return gateUuid == null ? null : level.getEntity(gateUuid);
    }

    public boolean isGate(UUID uuid) {
        return uuid != null && uuid.equals(gateUuid);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GateProxyBlockEntity proxy) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        Entity entity = proxy.getGate(serverLevel);
        if (entity instanceof GateEntity && entity.isAlive()) {
            proxy.orphanTicks = 0;
            return;
        }
        GateEntity nearbyGate = findOwningGate(serverLevel, pos);
        if (nearbyGate != null) {
            proxy.setGateUuid(nearbyGate.getUUID());
            proxy.orphanTicks = 0;
            return;
        }
        proxy.orphanTicks++;
        if (proxy.orphanTicks > 100 && level.getBlockState(pos).is(AWCoreBlocks.GATE_PROXY.get())) {
            level.removeBlock(pos, false);
        }
    }

    private static GateEntity findOwningGate(ServerLevel level, BlockPos pos) {
        AABB searchArea = new AABB(pos).inflate(32.0D);
        for (GateEntity gate : level.getEntitiesOfClass(GateEntity.class, searchArea, Entity::isAlive)) {
            if (isInsideGate(gate, pos)) {
                return gate;
            }
        }
        return null;
    }

    private static boolean isInsideGate(GateEntity gate, BlockPos pos) {
        return gate.ownsProxyPosition(pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (gateUuid != null) {
            tag.putUUID("Gate", gateUuid);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        gateUuid = tag.hasUUID("Gate") ? tag.getUUID("Gate") : null;
    }
}
