package net.shadowmage.ancientwarfare.core.item;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.shadowmage.ancientwarfare.core.entity.PlayerOwnedNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.CombatNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.SiegeEngineerNpcEntity;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

public class CommandBatonItem extends Item {
    private static final String SELECTED_NPCS_TAG = "SelectedNpcs";
    private static final String COMBAT_GROUP_NPCS_TAG = "CombatGroupNpcs";
    private static final String MODE_TAG = "Mode";
    private static final int MAX_SELECTED = 16;
    private final Tier tier;
    private final Multimap<Attribute, AttributeModifier> defaultModifiers;

    public CommandBatonItem(Tier tier) {
        super(new Item.Properties().stacksTo(1).durability(tier.getUses()));
        this.tier = tier;
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 4.0D + tier.getAttackDamageBonus(), AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -2.3D, AttributeModifier.Operation.ADDITION));
        this.defaultModifiers = builder.build();
    }

    @Override
    public int getEnchantmentValue() {
        return tier.getEnchantmentValue();
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return tier.getRepairIngredient().test(repairCandidate) || super.isValidRepairItem(stack, repairCandidate);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? defaultModifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, net.minecraft.world.InteractionHand hand) {
        if (player.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BatonMode mode = getMode(stack);
        if (!(target instanceof PlayerOwnedNpcEntity npc) || !npc.hasCommandPermission(player)) {
            if (mode == BatonMode.ATTACK && target != player) {
                int commanded = issueAttackCommand((ServerLevel) player.level(), player, stack, target);
                player.displayClientMessage(Component.translatable("guistrings.npc.baton.attack_command", commanded), true);
                return InteractionResult.SUCCESS;
            }
            if (mode == BatonMode.MOUNT && target != player) {
                int commanded = issueMountCommand((ServerLevel) player.level(), player, stack, target);
                player.displayClientMessage(Component.translatable("guistrings.npc.baton.mount_command", commanded), true);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        toggleNpcSelection(stack, player, npc);
        return InteractionResult.SUCCESS;
    }

    public static void toggleNpcSelection(ItemStack stack, Player player, PlayerOwnedNpcEntity npc) {
        if (getMode(stack) == BatonMode.COMBAT_GROUP) {
            toggleCombatGroupSelection(stack, player, npc);
            return;
        }
        UUID npcId = npc.getUUID();
        List<UUID> selected = getSelectedNpcs(stack);
        if (selected.remove(npcId)) {
            player.displayClientMessage(Component.translatable("guistrings.npc.baton.deselected", npc.getDisplayName()), true);
        } else if (selected.size() < MAX_SELECTED) {
            selected.add(npcId);
            player.displayClientMessage(Component.translatable("guistrings.npc.baton.selected", npc.getDisplayName()), true);
        } else {
            player.displayClientMessage(Component.translatable("guistrings.npc.baton.selection_full"), true);
        }
        setSelectedNpcs(stack, selected);
    }

    private static void toggleCombatGroupSelection(ItemStack stack, Player player, PlayerOwnedNpcEntity npc) {
        if (!(npc instanceof CombatNpcEntity) && !(npc instanceof SiegeEngineerNpcEntity)) {
            player.displayClientMessage(Component.translatable("guistrings.npc.baton.combat_group_invalid"), true);
            return;
        }
        UUID npcId = npc.getUUID();
        List<UUID> selected = getCombatGroupNpcs(stack);
        if (selected.remove(npcId)) {
            player.displayClientMessage(Component.translatable("guistrings.npc.baton.combat_group_removed", npc.getDisplayName()), true);
        } else if (selected.size() < MAX_SELECTED) {
            selected.add(npcId);
            player.displayClientMessage(Component.translatable("guistrings.npc.baton.combat_group_added", npc.getDisplayName()), true);
        } else {
            player.displayClientMessage(Component.translatable("guistrings.npc.baton.selection_full"), true);
        }
        setUuidList(stack, COMBAT_GROUP_NPCS_TAG, selected);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (level.isClientSide || player == null) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        if (player.isShiftKeyDown()) {
            changeMode(stack, player, getMode(stack).next());
            return InteractionResult.SUCCESS;
        }

        BlockPos target = context.getClickedPos().relative(context.getClickedFace());
        int commanded = executeBlockCommand((ServerLevel) level, player, context.getItemInHand(), target);
        player.displayClientMessage(commandMessage(getMode(context.getItemInHand()), commanded), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ancientwarfare.command_baton.select").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.ancientwarfare.command_baton.mode", Component.translatable(getMode(stack).translationKey)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.ancientwarfare.command_baton.execute").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.ancientwarfare.command_baton.cycle").withStyle(ChatFormatting.DARK_GRAY));
        int selectedCount = getMode(stack) == BatonMode.COMBAT_GROUP
                ? getCombatGroupNpcs(stack).size() : getSelectedNpcs(stack).size();
        tooltip.add(Component.translatable("tooltip.ancientwarfare.command_baton.selected", selectedCount).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (player.isShiftKeyDown()) {
            changeMode(stack, player, getMode(stack).next());
            return InteractionResultHolder.success(stack);
        }
        if (getMode(stack) == BatonMode.CLEAR_COMMAND) {
            int commanded = issueClearCommand((ServerLevel) level, player, stack);
            player.displayClientMessage(Component.translatable("guistrings.npc.baton.clear_command", commanded), true);
            return InteractionResultHolder.success(stack);
        }
        if (getMode(stack) == BatonMode.COMBAT_GROUP) {
            player.displayClientMessage(Component.translatable("guistrings.npc.baton.combat_group_ready", getCombatGroupNpcs(stack).size()), true);
            return InteractionResultHolder.success(stack);
        }
        EntityHitResult hit = getLookedAtEntity(level, player, 120.0D);
        if (hit != null && hit.getEntity() instanceof LivingEntity target) {
            if (getMode(stack) == BatonMode.ATTACK) {
                int commanded = issueAttackCommand((ServerLevel) level, player, stack, target);
                player.displayClientMessage(Component.translatable("guistrings.npc.baton.attack_command", commanded), true);
                return InteractionResultHolder.success(stack);
            }
            if (getMode(stack) == BatonMode.MOUNT) {
                int commanded = issueMountCommand((ServerLevel) level, player, stack, target);
                player.displayClientMessage(Component.translatable("guistrings.npc.baton.mount_command", commanded), true);
                return InteractionResultHolder.success(stack);
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    private static int executeBlockCommand(ServerLevel level, Player player, ItemStack stack, BlockPos target) {
        return switch (getMode(stack)) {
            case CLEAR_COMMAND -> issueClearCommand(level, player, stack);
            case MOVE -> issueMoveCommand(level, player, stack, target);
            case SET_HOME -> issueSetHomeCommand(level, player, stack, target);
            case CLEAR_HOME -> issueClearHomeCommand(level, player, stack);
            case ATTACK -> issueMoveCommand(level, player, stack, target);
            case MOUNT -> 0;
            case COMBAT_GROUP -> getCombatGroupNpcs(stack).size();
        };
    }

    private static int issueMoveCommand(ServerLevel level, Player player, ItemStack stack, BlockPos target) {
        List<UUID> selected = getSelectedNpcs(stack);
        List<UUID> stillValid = new ArrayList<>();
        int commanded = 0;
        for (UUID uuid : selected) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof PlayerOwnedNpcEntity npc && npc.hasCommandPermission(player)) {
                npc.setMoveCommand(target);
                stillValid.add(uuid);
                commanded++;
            }
        }
        setSelectedNpcs(stack, stillValid);
        return commanded;
    }

    private static int issueAttackCommand(ServerLevel level, Player player, ItemStack stack, LivingEntity target) {
        List<UUID> selected = getSelectedNpcs(stack);
        List<UUID> stillValid = new ArrayList<>();
        int commanded = 0;
        for (UUID uuid : selected) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof PlayerOwnedNpcEntity npc && npc.hasCommandPermission(player)) {
                npc.setAttackCommand(target);
                stillValid.add(uuid);
                commanded++;
            }
        }
        setSelectedNpcs(stack, stillValid);
        return commanded;
    }

    private static int issueMountCommand(ServerLevel level, Player player, ItemStack stack, LivingEntity mount) {
        if (mount instanceof PlayerOwnedNpcEntity || !mount.isAlive() || !mount.getPassengers().isEmpty()) {
            return 0;
        }
        List<UUID> selected = getSelectedNpcs(stack);
        List<UUID> stillValid = new ArrayList<>();
        int commanded = 0;
        for (UUID uuid : selected) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof PlayerOwnedNpcEntity npc && npc.hasCommandPermission(player)) {
                stillValid.add(uuid);
                if (commanded == 0 && npc.isAlive() && !npc.isPassenger() && npc.distanceToSqr(mount) <= 16.0D * 16.0D) {
                    prepareMount(mount);
                    if (npc.startRiding(mount, true)) {
                        npc.clearCommand();
                        commanded++;
                    }
                }
            }
        }
        setSelectedNpcs(stack, stillValid);
        return commanded;
    }

    private static void prepareMount(LivingEntity mount) {
        if (mount instanceof AbstractHorse horse) {
            horse.setTamed(true);
            horse.setTemper(100);
            horse.equipSaddle(SoundSource.NEUTRAL);
            var speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(Math.max(speed.getBaseValue(), 0.32D));
            }
        }
    }

    private static int issueClearCommand(ServerLevel level, Player player, ItemStack stack) {
        List<UUID> selected = getSelectedNpcs(stack);
        List<UUID> stillValid = new ArrayList<>();
        int commanded = 0;
        for (UUID uuid : selected) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof PlayerOwnedNpcEntity npc && npc.hasCommandPermission(player)) {
                npc.clearCommand();
                stillValid.add(uuid);
                commanded++;
            }
        }
        setSelectedNpcs(stack, stillValid);
        return commanded;
    }

    private static int issueSetHomeCommand(ServerLevel level, Player player, ItemStack stack, BlockPos target) {
        List<UUID> selected = getSelectedNpcs(stack);
        List<UUID> stillValid = new ArrayList<>();
        int commanded = 0;
        for (UUID uuid : selected) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof PlayerOwnedNpcEntity npc && npc.hasCommandPermission(player)) {
                npc.setHome(target);
                stillValid.add(uuid);
                commanded++;
            }
        }
        setSelectedNpcs(stack, stillValid);
        return commanded;
    }

    private static int issueClearHomeCommand(ServerLevel level, Player player, ItemStack stack) {
        List<UUID> selected = getSelectedNpcs(stack);
        List<UUID> stillValid = new ArrayList<>();
        int commanded = 0;
        for (UUID uuid : selected) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof PlayerOwnedNpcEntity npc && npc.hasCommandPermission(player)) {
                npc.clearHome();
                stillValid.add(uuid);
                commanded++;
            }
        }
        setSelectedNpcs(stack, stillValid);
        return commanded;
    }

    private static Component commandMessage(BatonMode mode, int commanded) {
        return switch (mode) {
            case CLEAR_COMMAND -> Component.translatable("guistrings.npc.baton.clear_command", commanded);
            case ATTACK -> Component.translatable("guistrings.npc.baton.move_attack_command", commanded);
            case MOVE -> Component.translatable("guistrings.npc.baton.move_command", commanded);
            case MOUNT -> Component.translatable("guistrings.npc.baton.mount_command", commanded);
            case SET_HOME -> Component.translatable("guistrings.npc.baton.set_home_command", commanded);
            case CLEAR_HOME -> Component.translatable("guistrings.npc.baton.clear_home_command", commanded);
            case COMBAT_GROUP -> Component.translatable("guistrings.npc.baton.combat_group_ready", commanded);
        };
    }

    private static EntityHitResult getLookedAtEntity(Level level, Player player, double range) {
        var start = player.getEyePosition();
        var end = start.add(player.getLookAngle().scale(range));
        var box = player.getBoundingBox().expandTowards(player.getLookAngle().scale(range)).inflate(1.0D);
        return net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(level, player, start, end, box,
                entity -> entity instanceof LivingEntity && entity.isPickable() && entity != player);
    }

    private static List<UUID> getSelectedNpcs(ItemStack stack) {
        return getUuidList(stack, SELECTED_NPCS_TAG);
    }

    public static List<UUID> getCombatGroupNpcs(ItemStack stack) {
        return getUuidList(stack, COMBAT_GROUP_NPCS_TAG);
    }

    public static boolean isCombatGroupMode(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && stack.getItem() instanceof CommandBatonItem
                && getMode(stack) == BatonMode.COMBAT_GROUP;
    }

    public static boolean containsCombatGroupNpc(ItemStack stack, UUID npcId) {
        return npcId != null && isCombatGroupMode(stack) && getCombatGroupNpcs(stack).contains(npcId);
    }

    /** Returns whether this baton currently selects the NPC in either normal or combat-group mode. */
    public static boolean selectsNpc(ItemStack stack, UUID npcId) {
        if (stack == null || stack.isEmpty() || npcId == null) {
            return false;
        }
        return getSelectedNpcs(stack).contains(npcId) || getCombatGroupNpcs(stack).contains(npcId);
    }

    private static List<UUID> getUuidList(ItemStack stack, String tagName) {
        List<UUID> selected = new ArrayList<>();
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(tagName, Tag.TAG_LIST)) {
            return selected;
        }
        ListTag list = tag.getList(tagName, Tag.TAG_INT_ARRAY);
        for (int i = 0; i < list.size(); i++) {
            selected.add(NbtUtils.loadUUID(list.get(i)));
        }
        return selected;
    }

    private static void setSelectedNpcs(ItemStack stack, List<UUID> selected) {
        setUuidList(stack, SELECTED_NPCS_TAG, selected);
    }

    private static void setUuidList(ItemStack stack, String tagName, List<UUID> selected) {
        ListTag list = new ListTag();
        selected.forEach(uuid -> list.add(NbtUtils.createUUID(uuid)));
        stack.getOrCreateTag().put(tagName, list);
    }

    private static BatonMode getMode(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(MODE_TAG) ? BatonMode.MOVE : BatonMode.byName(tag.getString(MODE_TAG));
    }

    private static void changeMode(ItemStack stack, Player player, BatonMode mode) {
        stack.getOrCreateTag().putString(MODE_TAG, mode.name);
        player.displayClientMessage(Component.translatable("guistrings.npc.baton.mode_changed", Component.translatable(mode.translationKey)), true);
    }

    private enum BatonMode {
        CLEAR_COMMAND("clear", "guistrings.npc.baton.clear"),
        ATTACK("attack", "guistrings.npc.baton.attack"),
        MOVE("move", "guistrings.npc.baton.move"),
        MOUNT("mount", "guistrings.npc.baton.mount"),
        COMBAT_GROUP("combatGroup", "guistrings.npc.baton.combat_group"),
        SET_HOME("setHome", "guistrings.npc.baton.set_home"),
        CLEAR_HOME("clearHome", "guistrings.npc.baton.clear_home");

        private final String name;
        private final String translationKey;

        BatonMode(String name, String translationKey) {
            this.name = name;
            this.translationKey = translationKey;
        }

        private BatonMode next() {
            BatonMode[] modes = values();
            return modes[(ordinal() + 1) % modes.length];
        }

        private static BatonMode byName(String name) {
            for (BatonMode mode : values()) {
                if (mode.name.equals(name)) {
                    return mode;
                }
            }
            return MOVE;
        }
    }
}
