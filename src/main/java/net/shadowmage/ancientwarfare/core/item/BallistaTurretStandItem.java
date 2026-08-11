package net.shadowmage.ancientwarfare.core.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.entity.BallistaStandFixedEntity;
import net.shadowmage.ancientwarfare.core.entity.BallistaTurretStandEntity;
import net.shadowmage.ancientwarfare.core.entity.ChestPushcartEntity;
import net.shadowmage.ancientwarfare.core.init.AWCoreEntityTypes;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;

public class BallistaTurretStandItem extends Item {
    public static final String CART_DATA_TAG = "BallistaTurretStandData";
    private final int materialLevel;
    private final boolean fixed;

    public BallistaTurretStandItem(int materialLevel) {
        this(materialLevel, false);
    }

    public BallistaTurretStandItem(int materialLevel, boolean fixed) {
        super(new Item.Properties().stacksTo(1));
        this.materialLevel = materialLevel;
        this.fixed = fixed;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        if (!level.isClientSide) {
            BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
            BallistaTurretStandEntity stand = fixed ? AWCoreEntityTypes.BALLISTA_STAND_FIXED.get().create(level) : AWCoreEntityTypes.BALLISTA_TURRET_STAND.get().create(level);
            if (stand != null) {
                stand.setMaterialLevel(materialLevel);
                if (stack.hasTag() && stack.getTag().contains(CART_DATA_TAG)) {
                    stand.loadCartData(stack.getTag().getCompound(CART_DATA_TAG));
                } else {
                    stand.setHealth(stand.getMaxHealth());
                }
                stand.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, context.getRotation(), 0.0F);
                level.addFreshEntity(stand);
                if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static Item itemForMaterialLevel(int level) {
        return itemForMaterialLevel(level, false);
    }

    public static Item itemForMaterialLevel(int level, boolean fixed) {
        if (fixed) {
            return switch (Math.max(0, Math.min(ChestPushcartEntity.VARIANT_COUNT - 1, level))) {
                case 1 -> AWCoreItems.BALLISTA_STAND_FIXED_IRON_BAND_1.get();
                case 2 -> AWCoreItems.BALLISTA_STAND_FIXED_IRON_BAND_2.get();
                case 3 -> AWCoreItems.BALLISTA_STAND_FIXED_IRON.get();
                case 4 -> AWCoreItems.BALLISTA_STAND_FIXED_STEEL.get();
                default -> AWCoreItems.BALLISTA_STAND_FIXED.get();
            };
        }
        return switch (Math.max(0, Math.min(ChestPushcartEntity.VARIANT_COUNT - 1, level))) {
            case 1 -> AWCoreItems.BALLISTA_TURRET_STAND_IRON_BAND_1.get();
            case 2 -> AWCoreItems.BALLISTA_TURRET_STAND_IRON_BAND_2.get();
            case 3 -> AWCoreItems.BALLISTA_TURRET_STAND_IRON.get();
            case 4 -> AWCoreItems.BALLISTA_TURRET_STAND_STEEL.get();
            default -> AWCoreItems.BALLISTA_TURRET_STAND.get();
        };
    }
}
