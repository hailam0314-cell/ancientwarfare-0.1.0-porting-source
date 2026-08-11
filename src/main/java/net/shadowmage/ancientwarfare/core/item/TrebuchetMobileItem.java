package net.shadowmage.ancientwarfare.core.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.entity.ChestPushcartEntity;
import net.shadowmage.ancientwarfare.core.entity.TrebuchetMobileEntity;
import net.shadowmage.ancientwarfare.core.init.AWCoreEntityTypes;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;

public class TrebuchetMobileItem extends Item {
    public static final String CART_DATA_TAG = "TrebuchetMobileData";
    private final int materialLevel;

    public TrebuchetMobileItem(int materialLevel) {
        super(new Item.Properties().stacksTo(1));
        this.materialLevel = materialLevel;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        if (!level.isClientSide) {
            BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
            TrebuchetMobileEntity trebuchet = AWCoreEntityTypes.TREBUCHET_MOBILE.get().create(level);
            if (trebuchet != null) {
                trebuchet.setMaterialLevel(materialLevel);
                trebuchet.setFixedTurret(true);
                if (stack.hasTag() && stack.getTag().contains(CART_DATA_TAG)) {
                    trebuchet.loadCartData(stack.getTag().getCompound(CART_DATA_TAG));
                } else {
                    trebuchet.setHealth(trebuchet.getMaxHealth());
                }
                trebuchet.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, context.getRotation(), 0.0F);
                level.addFreshEntity(trebuchet);
                if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static Item itemForMaterialLevel(int level) {
        return switch (Math.max(0, Math.min(ChestPushcartEntity.VARIANT_COUNT - 1, level))) {
            case 1 -> AWCoreItems.TREBUCHET_MOBILE_IRON_BAND_1.get();
            case 2 -> AWCoreItems.TREBUCHET_MOBILE_IRON_BAND_2.get();
            case 3 -> AWCoreItems.TREBUCHET_MOBILE_IRON.get();
            case 4 -> AWCoreItems.TREBUCHET_MOBILE_STEEL.get();
            default -> AWCoreItems.TREBUCHET_MOBILE.get();
        };
    }
}
