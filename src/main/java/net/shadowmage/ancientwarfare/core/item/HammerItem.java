package net.shadowmage.ancientwarfare.core.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import org.jetbrains.annotations.Nullable;
import net.shadowmage.ancientwarfare.core.common.hammer.HammerModeData;
import net.shadowmage.ancientwarfare.core.block.TorqueTransportBlock;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTransportKind;

import java.util.List;

public class HammerItem extends Item {    private final Multimap<Attribute, AttributeModifier> defaultModifiers;

    public HammerItem(Tier tier) {
        super(new Item.Properties().durability(tier.getUses()));
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Tool modifier", 4.0D + tier.getAttackDamageBonus(), AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Tool modifier", -3.1D, AttributeModifier.Operation.ADDITION));
        this.defaultModifiers = builder.build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? defaultModifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                boolean workMode = HammerModeData.toggleWorkMode(stack);
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.3F, 0.6F);
                player.displayClientMessage(Component.translatable(workMode ? "tooltip.ancientwarfare.hammer.work_mode" : "tooltip.ancientwarfare.hammer.rotate_mode"), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();

        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof TorqueTransportBlock torqueTransport && torqueTransport.getKind() != TorqueTransportKind.SHAFT
                && context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            if (!level.isClientSide) {
                BlockState toggled = torqueTransport.toggleConnection(state, context.getClickedFace());
                level.setBlock(pos, toggled, 3);
                level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.2F, 0.6F + level.random.nextFloat() * 0.15F);
                if (context.getPlayer() != null) {
                    stack.hurtAndBreak(1, context.getPlayer(), player -> player.broadcastBreakEvent(context.getHand()));
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            return InteractionResult.PASS;
        }

        if (HammerModeData.isWorkMode(stack)) {
            if (!level.isClientSide) {
                level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.2F, 0.6F + level.random.nextFloat() * 0.15F);
                if (context.getPlayer() != null) {
                    stack.hurtAndBreak(1, context.getPlayer(), player -> player.broadcastBreakEvent(context.getHand()));
                    context.getPlayer().displayClientMessage(Component.translatable("tooltip.ancientwarfare.hammer.work_mode_pending"), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        BlockState rotated = rotateState(state);

        if (state.getBlock() instanceof TorqueTransportBlock torqueTransport
                && torqueTransport.getKind() != TorqueTransportKind.SHAFT) {
            rotated = torqueTransport.updateConnections(level, pos, rotated);
        }

        if (rotated == state) {
            playBlockFeedback(level, pos, state);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide) {
            level.setBlock(pos, rotated, 3);
            level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.2F, 0.6F + level.random.nextFloat() * 0.15F);
            if (context.getPlayer() != null) {
                stack.hurtAndBreak(1, context.getPlayer(), player -> player.broadcastBreakEvent(context.getHand()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }



    private void playBlockFeedback(Level level, BlockPos pos, BlockState state) {
        if (!level.isClientSide) {
            var sound = state.getSoundType(level, pos, null);
            level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, sound.getVolume() * 0.5F, sound.getPitch() * 0.8F);
        }
    }
    private BlockState rotateState(BlockState state) {
        if (state.getBlock() instanceof TorqueTransportBlock && state.hasProperty(TorqueTransportBlock.FACING)) {
            return state.setValue(TorqueTransportBlock.FACING, rotateTorqueTransportDirection(state.getValue(TorqueTransportBlock.FACING)));
        }
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
            return state.setValue(HorizontalDirectionalBlock.FACING, facing.getClockWise());
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            Direction facing = state.getValue(BlockStateProperties.FACING);
            return state.setValue(BlockStateProperties.FACING, rotateDirection(facing));
        }
        for (var property : state.getProperties()) {
            if (property instanceof DirectionProperty directionProperty && state.hasProperty(directionProperty)) {
                Direction facing = state.getValue(directionProperty);
                return state.setValue(directionProperty, rotateDirection(facing));
            }
        }
        return state.rotate(Rotation.CLOCKWISE_90);
    }

    private Direction rotateDirection(Direction direction) {
        return direction.getAxis().isHorizontal() ? direction.getClockWise() : direction;
    }

    private Direction rotateTorqueTransportDirection(Direction direction) {
        return switch (direction) {
            case NORTH -> Direction.EAST;
            case EAST -> Direction.SOUTH;
            case SOUTH -> Direction.WEST;
            case WEST -> Direction.UP;
            case UP -> Direction.DOWN;
            case DOWN -> Direction.NORTH;
        };
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0.0F) {
            stack.hurtAndBreak(2, entity, living -> living.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        return true;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ancientwarfare.hammer.toggle_mode"));
        tooltip.add(Component.translatable(HammerModeData.isWorkMode(stack) ? "tooltip.ancientwarfare.hammer.work_mode" : "tooltip.ancientwarfare.hammer.rotate_mode"));
    }
}
