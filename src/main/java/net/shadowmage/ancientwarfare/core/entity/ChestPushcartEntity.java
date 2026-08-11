package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.item.ChestPushcartItem;
import net.shadowmage.ancientwarfare.core.item.VehicleArmorItem;
import net.shadowmage.ancientwarfare.core.menu.ChestPushcartMenu;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ChestPushcartEntity extends Entity implements GeoEntity, Container {
    public static final int VARIANT_COUNT = 5;
    public static final int STORAGE_SLOT_COUNT = 54 * 4;
    public static final int UPGRADE_SLOT_COUNT = 6;
    private static final EntityDataAccessor<Integer> MATERIAL_LEVEL = SynchedEntityData.defineId(ChestPushcartEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> VEHICLE_HEALTH = SynchedEntityData.defineId(ChestPushcartEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> HURT_FLASH_TICKS = SynchedEntityData.defineId(ChestPushcartEntity.class, EntityDataSerializers.INT);
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.chest_pushcart");
    private static final RawAnimation WHEEL_ROLL = RawAnimation.begin().thenLoop("animation.ancientwarfare.chest_pushcart.wheel_roll");
    private static final RawAnimation HITCH_RAISE = RawAnimation.begin().thenPlayAndHold("animation.ancientwarfare.chest_pushcart.hitch_raise");
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final NonNullList<ItemStack> storageItems = NonNullList.withSize(STORAGE_SLOT_COUNT, ItemStack.EMPTY);
    private final NonNullList<ItemStack> upgradeItems = NonNullList.withSize(UPGRADE_SLOT_COUNT, ItemStack.EMPTY);
    private boolean packing;
    protected float inputForward;
    protected float inputTurn;
    public float wheelRotation;
    public float wheelRotationPrev;

    public ChestPushcartEntity(EntityType<? extends ChestPushcartEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "wheel", 0, this::wheelAnimation));
        controllers.add(new AnimationController<>(this, "hitch", 0, this::hitchAnimation));
    }

    private PlayState wheelAnimation(AnimationState<ChestPushcartEntity> state) {
        if (getDeltaMovement().horizontalDistanceSqr() > 0.0004D) {
            state.setAnimation(WHEEL_ROLL);
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    private PlayState hitchAnimation(AnimationState<ChestPushcartEntity> state) {
        if (getDeltaMovement().horizontalDistanceSqr() <= 0.0004D) {
            state.setAnimation(HITCH_RAISE);
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(MATERIAL_LEVEL, 0);
        entityData.define(VEHICLE_HEALTH, maxHealthForLevel(0));
        entityData.define(HURT_FLASH_TICKS, 0);
    }

    public int getMaterialLevel() {
        return Math.max(0, Math.min(VARIANT_COUNT - 1, entityData.get(MATERIAL_LEVEL)));
    }

    public void setMaterialLevel(int level) {
        int oldLevel = getMaterialLevel();
        float oldMaxHealth = maxHealthForLevel(oldLevel);
        float oldHealth = getHealth();
        entityData.set(MATERIAL_LEVEL, Math.max(0, Math.min(VARIANT_COUNT - 1, level)));
        if (oldHealth >= oldMaxHealth) {
            setHealth(getMaxHealth());
        } else {
            setHealth(oldHealth);
        }
    }

    public float getHealth() {
        return entityData.get(VEHICLE_HEALTH);
    }

    public float getMaxHealth() {
        return maxHealthForLevel(getMaterialLevel());
    }

    public void setHealth(float health) {
        entityData.set(VEHICLE_HEALTH, Math.max(0.0F, Math.min(getMaxHealth(), health)));
    }

    public float getArmor() {
        return armorForLevel(getMaterialLevel());
    }

    public int getHurtFlashTicks() {
        return entityData.get(HURT_FLASH_TICKS);
    }

    protected void setHurtFlashTicks(int ticks) {
        entityData.set(HURT_FLASH_TICKS, Math.max(0, ticks));
    }

    @Override
    public void tick() {
        super.tick();
        if (getHurtFlashTicks() > 0) {
            setHurtFlashTicks(getHurtFlashTicks() - 1);
        }
        wheelRotationPrev = wheelRotation;
        updateVehicleMotion();
    }

    protected void updateVehicleMotion() {
        LivingEntity rider = getControllingPassenger();
        if (isVehicle() && rider != null) {
            float forward = inputForward;
            float turn = inputTurn;
            if (Math.abs(turn) > 1.0E-4F) {
                setYRot(getYRot() - turn * 4.0F);
                setYHeadRot(getYRot());
                setYBodyRot(getYRot());
            }
            yRotO = getYRot();
            if (Math.abs(forward) > 1.0E-4F) {
                double speed = forward > 0.0F ? 0.185D : 0.08D;
                double yaw = Math.toRadians(getYRot());
                double motion = forward * speed;
                setDeltaMovement(-Math.sin(yaw) * motion, getDeltaMovement().y, Math.cos(yaw) * motion);
                hasImpulse = true;
            } else {
                setDeltaMovement(getDeltaMovement().multiply(0.65D, 1.0D, 0.65D));
            }
        } else {
            setDeltaMovement(getDeltaMovement().multiply(0.85D, 1.0D, 0.85D));
        }
        if (!isNoGravity()) {
            setDeltaMovement(getDeltaMovement().add(0.0D, -0.08D, 0.0D));
        }
        move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(0.91D, onGround() ? 0.0D : 0.98D, 0.91D));
        double horizontal = Math.sqrt(getDeltaMovement().x * getDeltaMovement().x + getDeltaMovement().z * getDeltaMovement().z);
        wheelRotation += (float) (horizontal * 110.0D);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (hasPassenger(passenger)) {
            Vec3 offset = getPassengerOffset().yRot(-getYRot() * ((float) Math.PI / 180F));
            moveFunction.accept(passenger, getX() + offset.x, getY() + offset.y, getZ() + offset.z);
        }
    }
    public void setVehicleInput(float forward, float turn) {
        inputForward = Math.max(-1.0F, Math.min(1.0F, forward));
        inputTurn = Math.max(-1.0F, Math.min(1.0F, turn));
    }
    @Override
    public LivingEntity getControllingPassenger() {
        Entity passenger = getFirstPassenger();
        return passenger instanceof LivingEntity living ? living : null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || isRemoved() || packing) {
            return false;
        }
        if (level().isClientSide) {
            return true;
        }
        float adjustedDamage = source.is(DamageTypeTags.BYPASSES_ARMOR) ? amount : applyVehicleArmorReductions(source, getDamageAfterArmor(amount, getArmor(), 0.0F));
        setHealth(getHealth() - adjustedDamage);
        setHurtFlashTicks(8);
        markHurt();
        if (getHealth() <= 0.0F) {
            ejectPassengers();
            remove(RemovalReason.KILLED);
        }
        return true;
    }

    private float applyVehicleArmorReductions(DamageSource source, float damage) {
        float reduction = 0.0F;
        for (ItemStack stack : upgradeItems) {
            VehicleArmorItem.Type armor = VehicleArmorItem.fromStack(stack);
            if (armor == null) {
                continue;
            }
            float armorReduction = armor.generalReduction();
            if (source.is(DamageTypeTags.IS_FIRE)) {
                armorReduction = Math.max(armorReduction, armor.fireReduction());
            }
            if (source.is(DamageTypeTags.IS_EXPLOSION)) {
                armorReduction = Math.max(armorReduction, armor.explosiveReduction());
            }
            reduction += armorReduction;
        }
        return damage * (1.0F - Math.min(reduction, 80.0F) / 100.0F);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!level().isClientSide) {
            if (player.isShiftKeyDown()) {
                AWCorePlatform.openMenu(player, new SimpleMenuProvider(
                        (containerId, playerInventory, openingPlayer) -> new ChestPushcartMenu(containerId, playerInventory, this),
                        getMenuTitle()), buffer -> buffer.writeInt(getId()));
            } else {
                player.startRiding(this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    public Container upgrades() {
        return new ListBackedContainer(upgradeItems);
    }
    protected Component getMenuTitle() {
        return MENU_TITLE;
    }

    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 0.35D, 1.75D);
    }

    protected ItemStack createPackedItem() {
        ItemStack stack = new ItemStack(ChestPushcartItem.itemForMaterialLevel(getMaterialLevel()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(ChestPushcartItem.CART_DATA_TAG, tag);
        return stack;
    }

    public boolean packIntoItem(Player player) {
        if (level().isClientSide || !isAlive()) {
            return false;
        }
        ItemStack stack = createPackedItem();
        boolean accepted = player.addItem(stack);
        if (!accepted) {
            spawnAtLocation(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.containerMenu.broadcastChanges();
            serverPlayer.inventoryMenu.broadcastChanges();
            serverPlayer.closeContainer();
        }
        packing = true;
        discard();
        return true;
    }

    public void loadCartData(CompoundTag tag) {
        setMaterialLevel(tag.getInt("MaterialLevel"));
        setHealth(tag.contains("Health") ? tag.getFloat("Health") : getMaxHealth());
        storageItems.clear();
        upgradeItems.clear();
        if (tag.contains("Storage")) {
            ContainerHelper.loadAllItems(tag.getCompound("Storage"), storageItems);
        } else {
            ContainerHelper.loadAllItems(tag, storageItems);
        }
        if (tag.contains("Upgrades")) {
            ContainerHelper.loadAllItems(tag.getCompound("Upgrades"), upgradeItems);
        }
    }

    public void saveCartData(CompoundTag tag) {
        tag.putInt("MaterialLevel", getMaterialLevel());
        tag.putFloat("Health", getHealth());
        CompoundTag storageTag = new CompoundTag();
        ContainerHelper.saveAllItems(storageTag, storageItems);
        tag.put("Storage", storageTag);
        CompoundTag upgradeTag = new CompoundTag();
        ContainerHelper.saveAllItems(upgradeTag, upgradeItems);
        tag.put("Upgrades", upgradeTag);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        loadCartData(tag);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        saveCartData(tag);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!packing && !level().isClientSide && reason.shouldDestroy()) {
            Containers.dropContents(level(), this, this);
            Containers.dropContents(level(), this, upgrades());
        }
        super.remove(reason);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public int getContainerSize() {
        return storageItems.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : storageItems) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return isValidSlot(slot) ? storageItems.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = isValidSlot(slot) ? ContainerHelper.removeItem(storageItems, slot, amount) : ItemStack.EMPTY;
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return isValidSlot(slot) ? ContainerHelper.takeItem(storageItems, slot) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (isValidSlot(slot)) {
            storageItems.set(slot, stack);
            if (stack.getCount() > getMaxStackSize()) {
                stack.setCount(getMaxStackSize());
            }
            setChanged();
        }
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return isAlive() && player.distanceToSqr(this) < 64.0D;
    }

    @Override
    public void clearContent() {
        storageItems.clear();
        setChanged();
    }

    private boolean isValidSlot(int slot) {
        return slot >= 0 && slot < storageItems.size();
    }

    protected float maxHealthForLevel(int level) {
        return VehicleDurability.cargoHealth(level);
    }

    protected float armorForLevel(int level) {
        return VehicleDurability.cargoArmor(level);
    }

    private static float getDamageAfterArmor(float damage, float armor, float toughness) {
        float armorReduction = Math.min(20.0F, Math.max(armor / 5.0F, armor - damage / (2.0F + toughness / 4.0F)));
        return damage * (1.0F - armorReduction / 25.0F);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    private static final class ListBackedContainer implements Container {
        private final NonNullList<ItemStack> items;

        private ListBackedContainer(NonNullList<ItemStack> items) {
            this.items = items;
        }

        @Override
        public int getContainerSize() {
            return items.size();
        }

        @Override
        public boolean isEmpty() {
            for (ItemStack stack : items) {
                if (!stack.isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack removed = slot >= 0 && slot < items.size() ? ContainerHelper.removeItem(items, slot, amount) : ItemStack.EMPTY;
            return removed;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return slot >= 0 && slot < items.size() ? ContainerHelper.takeItem(items, slot) : ItemStack.EMPTY;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot >= 0 && slot < items.size()) {
                items.set(slot, stack);
                if (stack.getCount() > getMaxStackSize()) {
                    stack.setCount(getMaxStackSize());
                }
            }
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            items.clear();
        }
    }
}
