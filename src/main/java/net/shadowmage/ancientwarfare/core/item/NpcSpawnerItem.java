package net.shadowmage.ancientwarfare.core.item;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.npc.NpcDefinitionRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcDefaultsRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.entity.BardNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.CombatNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.CourierNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionArcherEliteNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionArcherNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionBardNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionCavalryNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionCivilianFemaleNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionCivilianMaleNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionLeaderEliteNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionLeaderNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionMountedArcherNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionPriestNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionSiegeEngineerNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionSpellcasterNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionSoldierEliteNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionSoldierNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionTraderNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.PlayerOwnedNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.PriestNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.SiegeEngineerNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.TraderNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.WorkerNpcEntity;

public class NpcSpawnerItem extends Item {
    private static final String NPC_TYPE_TAG = "npcType";
    private static final String NPC_DATA_TAG = "npcData";
    private static final String FACTION_TAG = "faction";
    private static final String FACTION_ROLE_TAG = "factionRole";
    private static final String MOUNT_DATA_TAG = "mountData";
    private static final String MOUNT_TYPE_TAG = "mountType";
    public static final String FACTION_TYPE = "faction";

    public NpcSpawnerItem() {
        super(new Item.Properties().stacksTo(16));
    }

    public static ItemStack create(String npcType, String ignoredNpcSubtype) {
        ItemStack stack = AWCoreRegistryAccess.stack(AWCoreIds.NPC_SPAWNER);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(NPC_TYPE_TAG, npcType);
        return stack;
    }

    public static ItemStack createWorker() {
        ItemStack stack = AWCoreRegistryAccess.stack(AWCoreIds.NPC_SPAWNER);
        stack.getOrCreateTag().putString(NPC_TYPE_TAG, NpcDefinitionRegistry.WORKER);
        return stack;
    }

    public static ItemStack createCombat() {
        ItemStack stack = AWCoreRegistryAccess.stack(AWCoreIds.NPC_SPAWNER);
        stack.getOrCreateTag().putString(NPC_TYPE_TAG, NpcDefinitionRegistry.COMBAT);
        return stack;
    }

    public static ItemStack createCourier() {
        ItemStack stack = AWCoreRegistryAccess.stack(AWCoreIds.NPC_SPAWNER);
        stack.getOrCreateTag().putString(NPC_TYPE_TAG, NpcDefinitionRegistry.COURIER);
        return stack;
    }

    public static ItemStack createTrader() {
        ItemStack stack = AWCoreRegistryAccess.stack(AWCoreIds.NPC_SPAWNER);
        stack.getOrCreateTag().putString(NPC_TYPE_TAG, NpcDefinitionRegistry.TRADER);
        return stack;
    }

    public static ItemStack createBard() {
        ItemStack stack = AWCoreRegistryAccess.stack(AWCoreIds.NPC_SPAWNER);
        stack.getOrCreateTag().putString(NPC_TYPE_TAG, NpcDefinitionRegistry.BARD);
        return stack;
    }

    public static ItemStack createPriest() {
        ItemStack stack = AWCoreRegistryAccess.stack(AWCoreIds.NPC_SPAWNER);
        stack.getOrCreateTag().putString(NPC_TYPE_TAG, NpcDefinitionRegistry.PRIEST);
        return stack;
    }

    public static ItemStack createSiegeEngineer() {
        ItemStack stack = AWCoreRegistryAccess.stack(AWCoreIds.NPC_SPAWNER);
        stack.getOrCreateTag().putString(NPC_TYPE_TAG, NpcDefinitionRegistry.SIEGE_ENGINEER);
        return stack;
    }

    public static ItemStack createFaction(String faction, FactionNpcRole role) {
        ItemStack stack = AWCoreRegistryAccess.stack(AWCoreIds.NPC_SPAWNER);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(NPC_TYPE_TAG, FACTION_TYPE);
        tag.putString(FACTION_TAG, faction);
        tag.putString(FACTION_ROLE_TAG, role.id());
        return stack;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        ItemStack stack = context.getItemInHand();
        String npcType = getNpcType(stack);
        net.minecraft.world.entity.Mob npc = createNpcFromStack(level, stack);
        if (npc == null) {
            return InteractionResult.FAIL;
        }

        BlockPos clickedPos = context.getClickedPos();
        BlockPos spawnPos = clickedPos.relative(context.getClickedFace());
        Player player = context.getPlayer();
        npc.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, context.getRotation(), 0.0F);
        if (npc instanceof PlayerOwnedNpcEntity ownedNpc) {
            ownedNpc.setNpcType(npcType);
            if (player != null && !hasStoredNpcData(stack)) {
                ownedNpc.setOwner(player.getUUID());
            }
        }
        level.addFreshEntity(npc);

        if (hasStoredMountData(stack)) {
            restoreStoredMount(level, npc, stack);
        } else if (npc instanceof FactionNpcEntity factionNpc) {
            spawnMount(level, factionNpc);
        }

        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    private static PlayerOwnedNpcEntity createNpc(Level level, String npcType) {
        if (NpcDefinitionRegistry.WORKER.equals(npcType)) {
            return AWCoreRegistryAccess.<WorkerNpcEntity>entityType(AWCoreIds.WORKER_NPC).create(level);
        }
        if (NpcDefinitionRegistry.COMBAT.equals(npcType)) {
            return AWCoreRegistryAccess.<CombatNpcEntity>entityType(AWCoreIds.COMBAT_NPC).create(level);
        }
        if (NpcDefinitionRegistry.COURIER.equals(npcType)) {
            return AWCoreRegistryAccess.<CourierNpcEntity>entityType(AWCoreIds.COURIER_NPC).create(level);
        }
        if (NpcDefinitionRegistry.TRADER.equals(npcType)) {
            return AWCoreRegistryAccess.<TraderNpcEntity>entityType(AWCoreIds.TRADER_NPC).create(level);
        }
        if (NpcDefinitionRegistry.BARD.equals(npcType)) {
            return AWCoreRegistryAccess.<BardNpcEntity>entityType(AWCoreIds.BARD_NPC).create(level);
        }
        if (NpcDefinitionRegistry.PRIEST.equals(npcType)) {
            return AWCoreRegistryAccess.<PriestNpcEntity>entityType(AWCoreIds.PRIEST_NPC).create(level);
        }
        if (NpcDefinitionRegistry.SIEGE_ENGINEER.equals(npcType)) {
            return AWCoreRegistryAccess.<SiegeEngineerNpcEntity>entityType(AWCoreIds.SIEGE_ENGINEER_NPC).create(level);
        }
        return null;
    }

    private static FactionNpcEntity createFactionNpc(Level level, FactionNpcRole role) {
        return switch (role) {
            case SOLDIER -> AWCoreRegistryAccess.<FactionSoldierNpcEntity>entityType(AWCoreIds.FACTION_SOLDIER_NPC).create(level);
            case SOLDIER_ELITE -> AWCoreRegistryAccess.<FactionSoldierEliteNpcEntity>entityType(AWCoreIds.FACTION_SOLDIER_ELITE_NPC).create(level);
            case ARCHER -> AWCoreRegistryAccess.<FactionArcherNpcEntity>entityType(AWCoreIds.FACTION_ARCHER_NPC).create(level);
            case ARCHER_ELITE -> AWCoreRegistryAccess.<FactionArcherEliteNpcEntity>entityType(AWCoreIds.FACTION_ARCHER_ELITE_NPC).create(level);
            case CAVALRY -> AWCoreRegistryAccess.<FactionCavalryNpcEntity>entityType(AWCoreIds.FACTION_CAVALRY_NPC).create(level);
            case MOUNTED_ARCHER -> AWCoreRegistryAccess.<FactionMountedArcherNpcEntity>entityType(AWCoreIds.FACTION_MOUNTED_ARCHER_NPC).create(level);
            case LEADER -> AWCoreRegistryAccess.<FactionLeaderNpcEntity>entityType(AWCoreIds.FACTION_LEADER_NPC).create(level);
            case LEADER_ELITE -> AWCoreRegistryAccess.<FactionLeaderEliteNpcEntity>entityType(AWCoreIds.FACTION_LEADER_ELITE_NPC).create(level);
            case SIEGE_ENGINEER -> AWCoreRegistryAccess.<FactionSiegeEngineerNpcEntity>entityType(AWCoreIds.FACTION_SIEGE_ENGINEER_NPC).create(level);
            case CIVILIAN_MALE -> AWCoreRegistryAccess.<FactionCivilianMaleNpcEntity>entityType(AWCoreIds.FACTION_CIVILIAN_MALE_NPC).create(level);
            case CIVILIAN_FEMALE -> AWCoreRegistryAccess.<FactionCivilianFemaleNpcEntity>entityType(AWCoreIds.FACTION_CIVILIAN_FEMALE_NPC).create(level);
            case PRIEST -> AWCoreRegistryAccess.<FactionPriestNpcEntity>entityType(AWCoreIds.FACTION_PRIEST_NPC).create(level);
            case SPELLCASTER -> AWCoreRegistryAccess.<FactionSpellcasterNpcEntity>entityType(AWCoreIds.FACTION_SPELLCASTER_NPC).create(level);
            case BARD -> AWCoreRegistryAccess.<FactionBardNpcEntity>entityType(AWCoreIds.FACTION_BARD_NPC).create(level);
            case TRADER -> AWCoreRegistryAccess.<FactionTraderNpcEntity>entityType(AWCoreIds.FACTION_TRADER_NPC).create(level);
        };
    }

    @Override
    public Component getName(ItemStack stack) {
        if (isFactionSpawner(stack)) {
            return Component.translatable("item.ancientwarfare.npc_spawner.faction", getFaction(stack), getFactionRole(stack));
        }
        return Component.translatable("item.ancientwarfare.npc_spawner." + getNpcType(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ancientwarfare.npc_spawner.type", getNpcType(stack)).withStyle(ChatFormatting.GRAY));
        if (isFactionSpawner(stack)) {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.npc_spawner.faction", getFaction(stack)).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.ancientwarfare.npc_spawner.role", getFactionRole(stack)).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.ancientwarfare.npc_spawner.place").withStyle(ChatFormatting.DARK_GRAY));
        if (NpcDefinitionRegistry.COMBAT.equals(getNpcType(stack))) {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.npc_spawner.combat_weapon").withStyle(ChatFormatting.DARK_GRAY));
        } else if (NpcDefinitionRegistry.COURIER.equals(getNpcType(stack))) {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.npc_spawner.courier_order").withStyle(ChatFormatting.DARK_GRAY));
        } else if (NpcDefinitionRegistry.TRADER.equals(getNpcType(stack))) {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.npc_spawner.trader_order").withStyle(ChatFormatting.DARK_GRAY));
        } else if (NpcDefinitionRegistry.BARD.equals(getNpcType(stack))) {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.npc_spawner.bard_instrument").withStyle(ChatFormatting.DARK_GRAY));
        } else if (NpcDefinitionRegistry.PRIEST.equals(getNpcType(stack))) {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.npc_spawner.priest").withStyle(ChatFormatting.DARK_GRAY));
        } else if (NpcDefinitionRegistry.SIEGE_ENGINEER.equals(getNpcType(stack))) {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.npc_spawner.siege_engineer").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.ancientwarfare.npc_spawner.worker_tool").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static String getNpcType(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(NPC_TYPE_TAG) ? NpcDefinitionRegistry.WORKER : tag.getString(NPC_TYPE_TAG);
    }

    public static boolean isFactionSpawner(ItemStack stack) {
        return FACTION_TYPE.equals(getNpcType(stack));
    }

    public static String getFaction(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(FACTION_TAG) ? FactionNpcRole.DEFAULT_FACTION : tag.getString(FACTION_TAG);
    }

    public static String getFactionRole(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(FACTION_ROLE_TAG) ? FactionNpcRole.SOLDIER.id() : tag.getString(FACTION_ROLE_TAG);
    }

    public static float getFactionRoleIconValue(ItemStack stack) {
        return FactionNpcRole.byId(getFactionRole(stack)).map(role -> switch (role) {
            case SOLDIER, SOLDIER_ELITE -> 0.6F;
            case ARCHER, ARCHER_ELITE -> 0.7F;
            case CAVALRY -> 0.6F;
            case MOUNTED_ARCHER -> 0.7F;
            case LEADER, LEADER_ELITE -> 0.8F;
            case SIEGE_ENGINEER -> 1.2F;
            case CIVILIAN_MALE, CIVILIAN_FEMALE -> 0.9F;
            case PRIEST, SPELLCASTER -> 1.0F;
            case BARD -> 1.1F;
            case TRADER -> 0.3F;
        }).orElse(0.6F);
    }

    public static ItemStack createFromNpc(PlayerOwnedNpcEntity npc) {
        ItemStack stack = create(npc.getNpcType(), npc.getNpcSubtype());
        CompoundTag npcData = new CompoundTag();
        npc.saveWithoutId(npcData);
        sanitizeStoredNpcData(npcData);
        stack.getOrCreateTag().put(NPC_DATA_TAG, npcData);
        if (npc.getVehicle() instanceof Mob mount) {
            CompoundTag mountData = new CompoundTag();
            mount.saveWithoutId(mountData);
            sanitizeStoredMountData(mountData);
            mountData.putString(MOUNT_TYPE_TAG, BuiltInRegistries.ENTITY_TYPE.getKey(mount.getType()).toString());
            stack.getOrCreateTag().put(MOUNT_DATA_TAG, mountData);
        }
        return stack;
    }

    public static net.minecraft.world.entity.Mob createNpcFromStack(Level level, ItemStack stack) {
        if (isFactionSpawner(stack)) {
            FactionNpcRole role = FactionNpcRole.byId(getFactionRole(stack)).orElse(FactionNpcRole.SOLDIER);
            FactionNpcEntity npc = createFactionNpc(level, role);
            if (npc == null) {
                return null;
            }
            npc.setNpcSubtype(role.id());
            npc.setFactionName(getFaction(stack));
            return npc;
        }
        PlayerOwnedNpcEntity npc = createNpc(level, getNpcType(stack));
        if (npc == null) {
            return null;
        }
        loadStoredNpcData(npc, stack);
        npc.setNpcType(getNpcType(stack));
        return npc;
    }

    public static List<ItemStack> createFactionCreativeStacks() {
        List<ItemStack> stacks = new java.util.ArrayList<>();
        for (String faction : FactionNpcDefaultsRegistry.factionNames()) {
            for (FactionNpcRole role : FactionNpcRole.CREATIVE_ROLES) {
                if (FactionNpcDefaultsRegistry.isEnabled(faction, role)) {
                    stacks.add(createFaction(faction, role));
                }
            }
        }
        return stacks;
    }

    private static void spawnMount(Level level, FactionNpcEntity npc) {
        FactionNpcRole role = FactionNpcRole.byId(npc.getNpcSubtype()).orElse(FactionNpcRole.SOLDIER);
        if (role != FactionNpcRole.CAVALRY && role != FactionNpcRole.MOUNTED_ARCHER) {
            return;
        }
        Mob mount = FactionNpcDefaultsRegistry.mountType(npc.getFactionName(), role).create(level);
        if (mount == null) {
            return;
        }
        if (mount instanceof AbstractHorse horse) {
            horse.setTamed(true);
            horse.setTemper(100);
            horse.equipSaddle(SoundSource.NEUTRAL);
            var speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(Math.max(speed.getBaseValue(), 0.32D));
            }
        }
        mount.moveTo(npc.getX(), npc.getY(), npc.getZ(), npc.getYRot(), 0.0F);
        level.addFreshEntity(mount);
        npc.startRiding(mount, true);
    }

    private static boolean hasStoredNpcData(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(NPC_DATA_TAG, CompoundTag.TAG_COMPOUND);
    }

    private static void loadStoredNpcData(PlayerOwnedNpcEntity npc, ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(NPC_DATA_TAG, CompoundTag.TAG_COMPOUND)) {
            CompoundTag npcData = tag.getCompound(NPC_DATA_TAG).copy();
            sanitizeStoredNpcData(npcData);
            npc.load(npcData);
        }
    }

    private static boolean hasStoredMountData(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(MOUNT_DATA_TAG, CompoundTag.TAG_COMPOUND);
    }

    private static void restoreStoredMount(Level level, Mob npc, ItemStack stack) {
        CompoundTag root = stack.getTag();
        if (root == null || !root.contains(MOUNT_DATA_TAG, CompoundTag.TAG_COMPOUND)) {
            return;
        }
        CompoundTag mountData = root.getCompound(MOUNT_DATA_TAG).copy();
        String typeId = mountData.getString(MOUNT_TYPE_TAG);
        if (typeId.isBlank()) {
            return;
        }
        Entity mount = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.tryParse(typeId))
                .map(type -> type.create(level))
                .orElse(null);
        if (!(mount instanceof Mob mobMount)) {
            return;
        }
        mountData.remove(MOUNT_TYPE_TAG);
        mobMount.load(mountData);
        mobMount.moveTo(npc.getX(), npc.getY(), npc.getZ(), npc.getYRot(), 0.0F);
        level.addFreshEntity(mobMount);
        npc.startRiding(mobMount, true);
    }

    private static void sanitizeStoredMountData(CompoundTag mountData) {
        mountData.remove("Pos");
        mountData.remove("Motion");
        mountData.remove("Rotation");
        mountData.remove("UUID");
        mountData.remove("Passengers");
        mountData.remove("Leash");
    }

    private static void sanitizeStoredNpcData(CompoundTag npcData) {
        npcData.remove("Pos");
        npcData.remove("Motion");
        npcData.remove("Rotation");
        npcData.remove("UUID");
        npcData.remove("Passengers");
        npcData.remove("Leash");
    }
}



