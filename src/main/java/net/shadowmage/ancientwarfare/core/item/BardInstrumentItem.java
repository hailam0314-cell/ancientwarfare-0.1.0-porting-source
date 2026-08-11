package net.shadowmage.ancientwarfare.core.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.BardInstrumentType;

public class BardInstrumentItem extends Item {
    private static final String INSTRUMENT_TAG = "instrument";

    public BardInstrumentItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public static ItemStack create(BardInstrumentType type) {
        ItemStack stack = new ItemStack(net.shadowmage.ancientwarfare.core.init.AWCoreItems.BARD_INSTRUMENT.get());
        setType(stack, type);
        return stack;
    }

    public static BardInstrumentType getType(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? BardInstrumentType.LUTE : BardInstrumentType.byId(tag.getString(INSTRUMENT_TAG));
    }

    public static void setType(ItemStack stack, BardInstrumentType type) {
        stack.getOrCreateTag().putString(INSTRUMENT_TAG, type.id());
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.ancientwarfare.bard_instrument." + getType(stack).id());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            level.playSound(null, player.blockPosition(), soundFor(getType(stack)), SoundSource.PLAYERS, 2.0F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
        return true;
    }

    private SoundEvent soundFor(BardInstrumentType type) {
        return switch (type) {
            case LUTE -> SoundEvents.NOTE_BLOCK_BASS.value();
            case FLUTE -> SoundEvents.NOTE_BLOCK_FLUTE.value();
            case HARP -> SoundEvents.NOTE_BLOCK_HARP.value();
            case DRUM -> SoundEvents.NOTE_BLOCK_BASEDRUM.value();
        };
    }
}
