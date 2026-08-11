package net.shadowmage.ancientwarfare.core.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.entity.GateEntity;
import net.shadowmage.ancientwarfare.core.init.AWCoreEntityTypes;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlocks;

import javax.annotation.Nullable;
import java.util.List;

public class GateSpawnerItem extends Item {
    private static final String FIRST_POS = "FirstPos";
    private static final int MAX_WIDTH = 12;
    private static final int MAX_HEIGHT = 12;
    private final GateEntity.Material material;
    private final GateEntity.OpeningStyle openingStyle;

    public GateSpawnerItem() {
        this(GateEntity.Material.WOOD, GateEntity.OpeningStyle.VERTICAL);
    }

    public GateSpawnerItem(GateEntity.Material material) {
        this(material, GateEntity.OpeningStyle.VERTICAL);
    }

    public GateSpawnerItem(GateEntity.Material material, GateEntity.OpeningStyle openingStyle) {
        super(new Item.Properties().stacksTo(1));
        this.material = material;
        this.openingStyle = openingStyle;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();
        BlockPos clicked = context.getClickedPos().relative(context.getClickedFace());
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(FIRST_POS)) {
            if (!level.isClientSide && player != null) {
                tag.put(FIRST_POS, NbtUtils.writeBlockPos(clicked));
                player.displayClientMessage(Component.translatable("message.ancientwarfare.gate.first_pos", clicked.getX(), clicked.getY(), clicked.getZ()), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        BlockPos first = NbtUtils.readBlockPos(tag.getCompound(FIRST_POS));
        tag.remove(FIRST_POS);
        if (!level.isClientSide && player != null) {
            if (!isValidPlane(first, clicked)) {
                player.displayClientMessage(Component.translatable("message.ancientwarfare.gate.invalid_plane"), true);
                return InteractionResult.FAIL;
            }
            BlockPos min = new BlockPos(Math.min(first.getX(), clicked.getX()), Math.min(first.getY(), clicked.getY()), Math.min(first.getZ(), clicked.getZ()));
            BlockPos max = new BlockPos(Math.max(first.getX(), clicked.getX()), Math.max(first.getY(), clicked.getY()), Math.max(first.getZ(), clicked.getZ()));
            if (!isValidSize(min, max)) {
                player.displayClientMessage(Component.translatable("message.ancientwarfare.gate.invalid_size", MAX_WIDTH, MAX_HEIGHT), true);
                return InteractionResult.FAIL;
            }
            if (!canPlace(level, min, max)) {
                player.displayClientMessage(Component.translatable("message.ancientwarfare.gate.blocked"), true);
                return InteractionResult.FAIL;
            }
            GateEntity gate = AWCoreEntityTypes.DYNAMIC_GATE.get().create(level);
            if (gate != null) {
                gate.configure(first, clicked, context.getHorizontalDirection());
                gate.setMaterial(material);
                gate.setOpeningStyle(openingStyle);
                level.addFreshEntity(gate);
                gate.ensureProxyBlocks();
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                player.displayClientMessage(Component.translatable("message.ancientwarfare.gate.created"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean isValidPlane(BlockPos first, BlockPos second) {
        return first.getX() == second.getX() ^ first.getZ() == second.getZ();
    }

    private static boolean isValidSize(BlockPos min, BlockPos max) {
        int width = Math.max(max.getX() - min.getX() + 1, max.getZ() - min.getZ() + 1);
        int height = max.getY() - min.getY() + 1;
        return width >= 1 && height >= 1 && width <= MAX_WIDTH && height <= MAX_HEIGHT;
    }

    private static boolean canPlace(Level level, BlockPos min, BlockPos max) {
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int y = min.getY(); y <= max.getY(); y++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    BlockState state = level.getBlockState(new BlockPos(x, y, z));
                    if (!state.isAir() && !state.canBeReplaced() && !state.is(AWCoreBlocks.GATE_PROXY.get())) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(tooltipKey()).withStyle(ChatFormatting.GRAY));
        if (stack.hasTag() && stack.getTag().contains(FIRST_POS)) {
            BlockPos first = NbtUtils.readBlockPos(stack.getTag().getCompound(FIRST_POS));
            tooltip.add(Component.translatable("tooltip.ancientwarfare.gate_spawner.selected", first.getX(), first.getY(), first.getZ()).withStyle(ChatFormatting.YELLOW));
        }
    }

    private String tooltipKey() {
        String materialName = material == GateEntity.Material.IRON ? "iron" : "wood";
        return switch (openingStyle) {
            case SINGLE_SLIDING -> "tooltip.ancientwarfare.gate_spawner_single_" + materialName;
            case DOUBLE_SLIDING -> "tooltip.ancientwarfare.gate_spawner_double_" + materialName;
            case DRAWBRIDGE -> "tooltip.ancientwarfare.gate_spawner_drawbridge";
            default -> material == GateEntity.Material.IRON ? "tooltip.ancientwarfare.gate_spawner_iron" : "tooltip.ancientwarfare.gate_spawner";
        };
    }
}
