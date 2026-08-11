package net.shadowmage.ancientwarfare.core.item;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.shadowmage.ancientwarfare.core.entity.ChestPushcartEntity;
import net.shadowmage.ancientwarfare.core.entity.TransportBoatEntity;
import net.shadowmage.ancientwarfare.core.init.AWCoreEntityTypes;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;

public class TransportBoatItem extends Item {
    public static final String CART_DATA_TAG = "TransportBoatData";
    private final int materialLevel;

    public TransportBoatItem(int materialLevel) {
        super(new Item.Properties().stacksTo(1));
        this.materialLevel = materialLevel;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        if (!level.getFluidState(clickedPos).is(FluidTags.WATER)) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            spawnBoat(level, clickedPos, context.getItemInHand(), context.getPlayer(), context.getRotation());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            spawnBoat(level, hit.getBlockPos(), stack, player, player.getYRot());
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void spawnBoat(Level level, BlockPos waterPos, ItemStack stack, Player player, float rotation) {
        TransportBoatEntity boat = AWCoreEntityTypes.TRANSPORT_BOAT.get().create(level);
        if (boat == null) {
            return;
        }
        boat.setMaterialLevel(materialLevel);
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(CART_DATA_TAG)) {
            boat.loadCartData(tag.getCompound(CART_DATA_TAG));
        } else {
            boat.setHealth(boat.getMaxHealth());
        }
        boat.moveTo(waterPos.getX() + 0.5D, waterPos.getY() + 0.05D, waterPos.getZ() + 0.5D, rotation, 0.0F);
        level.addFreshEntity(boat);
        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }

    public static Item itemForMaterialLevel(int level) {
        return switch (Math.max(0, Math.min(ChestPushcartEntity.VARIANT_COUNT - 1, level))) {
            case 1 -> AWCoreItems.TRANSPORT_BOAT_IRON_BAND_1.get();
            case 2 -> AWCoreItems.TRANSPORT_BOAT_IRON_BAND_2.get();
            case 3 -> AWCoreItems.TRANSPORT_BOAT_IRON.get();
            case 4 -> AWCoreItems.TRANSPORT_BOAT_STEEL.get();
            default -> AWCoreItems.TRANSPORT_BOAT.get();
        };
    }
}
