package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.BallistaTurretStandItem;

public class BallistaTurretStandEntity extends BallistaMobileEntity {
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.ballista_turret_stand");
    private static final float MIN_PITCH = -12.0F;
    private static final float MAX_PITCH = 27.0F;
    private float inputPitch;
    private float inputYaw;

    public BallistaTurretStandEntity(EntityType<? extends BallistaTurretStandEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    public void setVehicleInput(float forward, float turn) {
        inputPitch = Math.max(-1.0F, Math.min(1.0F, forward));
        inputYaw = Math.max(-1.0F, Math.min(1.0F, turn));
    }

    @Override
    public void tick() {
        setNoGravity(true);
        double fixedX = getX();
        double fixedY = getY();
        double fixedZ = getZ();
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        if (!level().isClientSide && (Math.abs(inputPitch) > 1.0E-4F || Math.abs(inputYaw) > 1.0E-4F)) {
            adjustTurret(inputPitch, inputYaw * 2.0F);
        }
        setDeltaMovement(Vec3.ZERO);
        moveTo(fixedX, fixedY, fixedZ, getYRot(), getXRot());
    }

    @Override
    public void adjustTurret(float pitchDelta, float yawDelta) {
        setTurretPitch(clamp(getTurretPitch() + pitchDelta, MIN_PITCH, MAX_PITCH));
        setTurretYaw(wrapDegrees(getTurretYaw() + yawDelta));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float wrapDegrees(float yaw) {
        float wrapped = yaw % 360.0F;
        return wrapped < 0.0F ? wrapped + 360.0F : wrapped;
    }

    @Override
    protected Component getMenuTitle() {
        return MENU_TITLE;
    }

    @Override
    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 0.85D, -1.15D);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (hasPassenger(passenger)) {
            Vec3 offset = getPassengerOffset().yRot(-(getYRot() + getTurretYaw()) * ((float) Math.PI / 180F));
            moveFunction.accept(passenger, getX() + offset.x, getY() + offset.y, getZ() + offset.z);
        }
    }

    @Override
    protected ItemStack createPackedItem() {
        ItemStack stack = new ItemStack(BallistaTurretStandItem.itemForMaterialLevel(getMaterialLevel()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(BallistaTurretStandItem.CART_DATA_TAG, tag);
        return stack;
    }
}
