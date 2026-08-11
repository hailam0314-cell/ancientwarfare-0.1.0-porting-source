package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;
import net.shadowmage.ancientwarfare.core.block.GateProxyBlock;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlocks;
import net.shadowmage.ancientwarfare.core.tile.GateProxyBlockEntity;

public class GateEntity extends Entity {
    private static final EntityDataAccessor<BlockPos> MIN_POS = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<BlockPos> MAX_POS = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> FACING = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> OPEN_PROGRESS = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STATUS = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MATERIAL = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OPENING_STYLE = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.INT);
    private static final int CLOSED = 0;
    private static final int OPENING = 1;
    private static final int OPEN = 2;
    private static final int CLOSING = 3;
    private static final float MOVE_SPEED = 0.08F;
    private static final float DRAWBRIDGE_MOVE_SPEED = 2.0F;
    private static final int HURT_COOLDOWN_TICKS = 10;
    private boolean lastProxyOpen;
    private int hurtCooldown;
    private float previousOpenProgress;
    private boolean bridgeProxyActive;

    public GateEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void configure(BlockPos first, BlockPos second, Direction facing) {
        BlockPos min = new BlockPos(Math.min(first.getX(), second.getX()), Math.min(first.getY(), second.getY()), Math.min(first.getZ(), second.getZ()));
        BlockPos max = new BlockPos(Math.max(first.getX(), second.getX()), Math.max(first.getY(), second.getY()), Math.max(first.getZ(), second.getZ()));
        entityData.set(MIN_POS, min);
        entityData.set(MAX_POS, max);
        entityData.set(FACING, facing.get2DDataValue());
        setPos((min.getX() + max.getX() + 1) * 0.5D, min.getY(), (min.getZ() + max.getZ() + 1) * 0.5D);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(MIN_POS, BlockPos.ZERO);
        entityData.define(MAX_POS, BlockPos.ZERO);
        entityData.define(FACING, Direction.NORTH.get2DDataValue());
        entityData.define(OPEN_PROGRESS, 0.0F);
        entityData.define(STATUS, CLOSED);
        entityData.define(MATERIAL, Material.WOOD.ordinal());
        entityData.define(OPENING_STYLE, OpeningStyle.VERTICAL.ordinal());
    }

    @Override
    public void tick() {
        super.tick();
        previousOpenProgress = openProgress();
        if (hurtCooldown > 0) {
            hurtCooldown--;
        }
        updateOpenProgress();
        if (!level().isClientSide) {
            boolean proxyOpen = status() == OPENING || status() == OPEN;
            if (proxyOpen != lastProxyOpen) {
                setProxyOpen(proxyOpen);
                lastProxyOpen = proxyOpen;
            }
            if (tickCount == 1) {
                ensureProxyBlocks();
            }
            updateDrawbridgeProxyBlocks();
        }
    }

    private void updateOpenProgress() {
        int status = status();
        float progress = openProgress();
        float maxProgress = maxOpenProgress();
        if (status == OPENING) {
            progress = Math.min(maxProgress, progress + moveSpeed());
            entityData.set(OPEN_PROGRESS, progress);
            if (!level().isClientSide && progress >= maxProgress) {
                entityData.set(STATUS, OPEN);
            }
        } else if (status == CLOSING) {
            progress = Math.max(0.0F, progress - moveSpeed());
            entityData.set(OPEN_PROGRESS, progress);
            if (!level().isClientSide && progress <= 0.0F) {
                entityData.set(STATUS, CLOSED);
            }
        }
    }

    private float moveSpeed() {
        return openingStyle() == OpeningStyle.DRAWBRIDGE ? DRAWBRIDGE_MOVE_SPEED : MOVE_SPEED;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (hurtCooldown > 0) {
            return false;
        }
        hurtCooldown = HURT_COOLDOWN_TICKS;
        return super.hurt(source, amount);
    }

    public void toggle() {
        int status = status();
        entityData.set(STATUS, status == CLOSED || status == CLOSING ? OPENING : CLOSING);
    }

    public void setMaterial(Material material) {
        entityData.set(MATERIAL, material.ordinal());
    }

    public void setOpeningStyle(OpeningStyle openingStyle) {
        entityData.set(OPENING_STYLE, openingStyle.ordinal());
    }

    public Material material() {
        int id = entityData.get(MATERIAL);
        Material[] values = Material.values();
        return id >= 0 && id < values.length ? values[id] : Material.WOOD;
    }

    public OpeningStyle openingStyle() {
        int id = entityData.get(OPENING_STYLE);
        OpeningStyle[] values = OpeningStyle.values();
        return id >= 0 && id < values.length ? values[id] : OpeningStyle.VERTICAL;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!level().isClientSide) {
            toggle();
            player.displayClientMessage(Component.translatable(status() == OPENING ? "message.ancientwarfare.gate.opening" : "message.ancientwarfare.gate.closing"), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    public float openProgress(float partialTick) {
        return previousOpenProgress + (openProgress() - previousOpenProgress) * partialTick;
    }

    public float openProgress() {
        return entityData.get(OPEN_PROGRESS);
    }

    public float maxOpenProgress() {
        if (openingStyle() == OpeningStyle.DOUBLE_SLIDING) {
            return widthBlocks() * 0.5F + 0.25F;
        }
        if (openingStyle() == OpeningStyle.SINGLE_SLIDING) {
            return widthBlocks() + 0.25F;
        }
        if (openingStyle() == OpeningStyle.DRAWBRIDGE) {
            return 90.0F;
        }
        return heightBlocks() + 0.25F;
    }

    public BlockPos minPos() {
        return entityData.get(MIN_POS);
    }

    public BlockPos maxPos() {
        return entityData.get(MAX_POS);
    }

    public Direction facing() {
        return Direction.from2DDataValue(entityData.get(FACING));
    }

    public int widthBlocks() {
        BlockPos min = minPos();
        BlockPos max = maxPos();
        return Math.max(max.getX() - min.getX() + 1, max.getZ() - min.getZ() + 1);
    }

    public int heightBlocks() {
        return maxPos().getY() - minPos().getY() + 1;
    }

    public boolean isXAxisGate() {
        return minPos().getZ() == maxPos().getZ();
    }

    private int status() {
        return entityData.get(STATUS);
    }

    public void ensureProxyBlocks() {
        if (!(level() instanceof ServerLevel)) {
            return;
        }
        BlockState proxy = AWCoreBlocks.GATE_PROXY.get().defaultBlockState().setValue(GateProxyBlock.OPEN, status() == OPENING || status() == OPEN);
        forEachGatePos(pos -> {
            BlockState existing = level().getBlockState(pos);
            if (existing.isAir() || existing.canBeReplaced() || existing.is(AWCoreBlocks.GATE_PROXY.get())) {
                level().setBlock(pos, proxy, 3);
                if (level().getBlockEntity(pos) instanceof GateProxyBlockEntity blockEntity) {
                    blockEntity.setGateUuid(getUUID());
                }
            }
        });
    }

    private void setProxyOpen(boolean open) {
        BlockState proxy = AWCoreBlocks.GATE_PROXY.get().defaultBlockState().setValue(GateProxyBlock.OPEN, open).setValue(GateProxyBlock.BRIDGE, false);
        forEachGatePos(pos -> {
            if (level().getBlockState(pos).is(AWCoreBlocks.GATE_PROXY.get())) {
                level().setBlock(pos, proxy, 3);
                if (level().getBlockEntity(pos) instanceof GateProxyBlockEntity blockEntity) {
                    blockEntity.setGateUuid(getUUID());
                }
            }
        });
    }

    private void updateDrawbridgeProxyBlocks() {
        if (openingStyle() != OpeningStyle.DRAWBRIDGE) {
            if (bridgeProxyActive) {
                removeOpenBridgeProxyBlocks();
                bridgeProxyActive = false;
            }
            return;
        }
        if (status() == OPEN) {
            ensureOpenBridgeProxyBlocks();
            bridgeProxyActive = true;
        } else {
            removeOpenBridgeProxyBlocks();
            bridgeProxyActive = false;
        }
    }

    private void ensureOpenBridgeProxyBlocks() {
        BlockState proxy = AWCoreBlocks.GATE_PROXY.get().defaultBlockState().setValue(GateProxyBlock.OPEN, false).setValue(GateProxyBlock.BRIDGE, true);
        forEachOpenBridgePos(pos -> {
            BlockState existing = level().getBlockState(pos);
            if (existing.isAir() || existing.canBeReplaced() || isOwnedProxy(pos)) {
                level().setBlock(pos, proxy, 3);
                if (level().getBlockEntity(pos) instanceof GateProxyBlockEntity blockEntity) {
                    blockEntity.setGateUuid(getUUID());
                }
            }
        });
    }

    private void removeOpenBridgeProxyBlocks() {
        forEachOpenBridgePos(pos -> {
            if (isOwnedProxy(pos)) {
                level().removeBlock(pos, false);
            }
        });
    }

    private boolean isOwnedProxy(BlockPos pos) {
        return level().getBlockState(pos).is(AWCoreBlocks.GATE_PROXY.get())
                && level().getBlockEntity(pos) instanceof GateProxyBlockEntity blockEntity
                && blockEntity.isGate(getUUID());
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            removeOpenBridgeProxyBlocks();
            forEachGatePos(pos -> {
                if (level().getBlockState(pos).is(AWCoreBlocks.GATE_PROXY.get())) {
                    level().removeBlock(pos, false);
                }
            });
        }
        super.remove(reason);
    }

    private void forEachGatePos(java.util.function.Consumer<BlockPos> consumer) {
        BlockPos min = minPos();
        BlockPos max = maxPos();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int y = min.getY(); y <= max.getY(); y++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    consumer.accept(new BlockPos(x, y, z));
                }
            }
        }
    }

    public boolean ownsProxyPosition(BlockPos pos) {
        return isInsideGatePlane(pos) || (openingStyle() == OpeningStyle.DRAWBRIDGE && isInsideOpenBridge(pos));
    }

    private boolean isInsideGatePlane(BlockPos pos) {
        BlockPos min = minPos();
        BlockPos max = maxPos();
        return pos.getX() >= min.getX() && pos.getX() <= max.getX()
                && pos.getY() >= min.getY() && pos.getY() <= max.getY()
                && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
    }

    private boolean isInsideOpenBridge(BlockPos pos) {
        BlockPos min = minPos();
        BlockPos max = maxPos();
        Direction bridgeDirection = facing().getOpposite();
        int distance = isXAxisGate()
                ? (pos.getZ() - min.getZ()) * bridgeDirection.getStepZ()
                : (pos.getX() - min.getX()) * bridgeDirection.getStepX();
        if (distance < 1 || distance > heightBlocks() || pos.getY() != min.getY()) {
            return false;
        }
        if (isXAxisGate()) {
            return pos.getX() >= min.getX() && pos.getX() <= max.getX();
        }
        return pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
    }

    private void forEachOpenBridgePos(java.util.function.Consumer<BlockPos> consumer) {
        if (openingStyle() != OpeningStyle.DRAWBRIDGE) {
            return;
        }
        BlockPos min = minPos();
        BlockPos max = maxPos();
        Direction bridgeDirection = facing().getOpposite();
        int y = min.getY();
        for (int distance = 1; distance <= heightBlocks(); distance++) {
            int xOffset = bridgeDirection.getStepX() * distance;
            int zOffset = bridgeDirection.getStepZ() * distance;
            if (isXAxisGate()) {
                int z = min.getZ() + zOffset;
                for (int x = min.getX(); x <= max.getX(); x++) {
                    consumer.accept(new BlockPos(x, y, z));
                }
            } else {
                int x = min.getX() + xOffset;
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    consumer.accept(new BlockPos(x, y, z));
                }
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("Min", NbtUtils.writeBlockPos(minPos()));
        tag.put("Max", NbtUtils.writeBlockPos(maxPos()));
        tag.putInt("Facing", entityData.get(FACING));
        tag.putFloat("OpenProgress", openProgress());
        tag.putInt("Status", status());
        tag.putInt("Material", material().ordinal());
        tag.putInt("OpeningStyle", openingStyle().ordinal());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(MIN_POS, NbtUtils.readBlockPos(tag.getCompound("Min")));
        entityData.set(MAX_POS, NbtUtils.readBlockPos(tag.getCompound("Max")));
        entityData.set(FACING, tag.getInt("Facing"));
        entityData.set(OPEN_PROGRESS, tag.getFloat("OpenProgress"));
        entityData.set(STATUS, tag.getInt("Status"));
        entityData.set(MATERIAL, tag.contains("Material") ? tag.getInt("Material") : Material.WOOD.ordinal());
        entityData.set(OPENING_STYLE, tag.contains("OpeningStyle") ? tag.getInt("OpeningStyle") : OpeningStyle.VERTICAL.ordinal());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0D;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        BlockPos min = minPos();
        BlockPos max = maxPos();
        return new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1.0D, max.getY() + heightBlocks() + 2.0D, max.getZ() + 1.0D);
    }

    public enum Material {
        WOOD,
        IRON
    }

    public enum OpeningStyle {
        VERTICAL,
        SINGLE_SLIDING,
        DOUBLE_SLIDING,
        DRAWBRIDGE
    }
}
