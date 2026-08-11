package net.shadowmage.ancientwarfare.core.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.entity.CatapultMobileEntity;
import net.shadowmage.ancientwarfare.core.entity.ChestPushcartEntity;
import net.shadowmage.ancientwarfare.core.init.AWCoreEntityTypes;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;

public class CatapultMobileItem extends Item {
    public static final String CART_DATA_TAG = "CatapultMobileData";
    private final int materialLevel;
    private final boolean fixedTurret;

    public CatapultMobileItem(int materialLevel) {
        this(materialLevel, false);
    }

    public CatapultMobileItem(int materialLevel, boolean fixedTurret) {
        super(new Item.Properties().stacksTo(1));
        this.materialLevel = materialLevel;
        this.fixedTurret = fixedTurret;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        if (!level.isClientSide) {
            BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
            CatapultMobileEntity catapult = AWCoreEntityTypes.CATAPULT_MOBILE.get().create(level);
            if (catapult != null) {
                catapult.setMaterialLevel(materialLevel);
                catapult.setFixedTurret(fixedTurret);
                if (stack.hasTag() && stack.getTag().contains(CART_DATA_TAG)) {
                    catapult.loadCartData(stack.getTag().getCompound(CART_DATA_TAG));
                } else {
                    catapult.setHealth(catapult.getMaxHealth());
                }
                catapult.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, context.getRotation(), 0.0F);
                level.addFreshEntity(catapult);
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

    public static Item itemForMaterialLevel(int level, boolean fixedTurret) {
        if (fixedTurret) {
            return switch (Math.max(0, Math.min(ChestPushcartEntity.VARIANT_COUNT - 1, level))) {
                case 1 -> AWCoreItems.CATAPULT_MOBILE_FIXED_IRON_BAND_1.get();
                case 2 -> AWCoreItems.CATAPULT_MOBILE_FIXED_IRON_BAND_2.get();
                case 3 -> AWCoreItems.CATAPULT_MOBILE_FIXED_IRON.get();
                case 4 -> AWCoreItems.CATAPULT_MOBILE_FIXED_STEEL.get();
                default -> AWCoreItems.CATAPULT_MOBILE_FIXED.get();
            };
        }
        return switch (Math.max(0, Math.min(ChestPushcartEntity.VARIANT_COUNT - 1, level))) {
            case 1 -> AWCoreItems.CATAPULT_MOBILE_IRON_BAND_1.get();
            case 2 -> AWCoreItems.CATAPULT_MOBILE_IRON_BAND_2.get();
            case 3 -> AWCoreItems.CATAPULT_MOBILE_IRON.get();
            case 4 -> AWCoreItems.CATAPULT_MOBILE_STEEL.get();
            default -> AWCoreItems.CATAPULT_MOBILE.get();
        };
    }
}
