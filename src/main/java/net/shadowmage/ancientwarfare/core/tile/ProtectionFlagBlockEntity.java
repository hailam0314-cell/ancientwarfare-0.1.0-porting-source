package net.shadowmage.ancientwarfare.core.tile;

import java.util.Optional;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.entity.FactionNpcEntity;
import net.shadowmage.ancientwarfare.core.structure.TerritoryProtectionData;

public class ProtectionFlagBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity {
    private static final String FLAG_NAME_TAG = "FlagName";
    private static final String LEGACY_NAME_TAG = "name";
    private static final String OWNER_TAG = "Owner";
    private static final String OWNER_NAME_TAG = "OwnerName";
    private static final String TOP_COLOR_TAG = "TopColor";
    private static final String BOTTOM_COLOR_TAG = "BottomColor";
    private static final String LEGACY_TOP_COLOR_TAG = "topColor";
    private static final String LEGACY_BOTTOM_COLOR_TAG = "bottomColor";
    private static final String CLAIMED_TAG = "Claimed";
    private static final String TERRITORY_MIN_TAG = "TerritoryMin";
    private static final String TERRITORY_MAX_TAG = "TerritoryMax";

    private String flagName = "generic";
    private UUID owner;
    private String ownerName = "";
    private int topColor = -1;
    private int bottomColor = -1;
    private boolean claimed;
    private BlockPos territoryMin;
    private BlockPos territoryMax;

    public ProtectionFlagBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.PROTECTION_FLAG), pos, state);
    }

    public Optional<UUID> owner() {
        return Optional.ofNullable(owner);
    }

    public String ownerName() {
        return ownerName.isBlank() ? "unknown" : ownerName;
    }

    public String flagName() {
        return flagName.isBlank() ? "generic" : flagName;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition, worldPosition.offset(1, 3, 1));
    }

    public boolean claim(Player player) {
        if (owner != null || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        if (hasTerritory()) {
            java.util.List<FactionNpcEntity> enemies = serverLevel.getEntitiesOfClass(FactionNpcEntity.class,
                    territoryBounds(), npc -> npc.isAlive() && npc.isHostileTowards(player));
            if (!enemies.isEmpty()) {
                for (LivingEntity enemy : enemies) {
                    enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 120, 0, false, false, true));
                }
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "message.ancientwarfare.protection_flag.enemies", enemies.size()), true);
                return false;
            }
        }
        setOwner(player);
        claimed = true;
        if (hasTerritory()) {
            TerritoryProtectionData.get(serverLevel).claim(worldPosition, owner, ownerName);
        }
        syncChanged();
        return true;
    }

    public void configureTerritory(BlockPos min, BlockPos max) {
        territoryMin = min.immutable();
        territoryMax = max.immutable();
        claimed = false;
        owner = null;
        ownerName = "";
        if (level instanceof ServerLevel serverLevel) {
            TerritoryProtectionData.get(serverLevel).register(worldPosition, territoryMin, territoryMax);
        }
        syncChanged();
    }

    public boolean hasTerritory() {
        return territoryMin != null && territoryMax != null;
    }

    public boolean isClaimed() {
        return claimed;
    }

    public Optional<GameProfile> ownerProfile() {
        return owner == null ? Optional.empty() : Optional.of(new GameProfile(owner, ownerName));
    }

    private AABB territoryBounds() {
        return new AABB(territoryMin, territoryMax.offset(1, 1, 1));
    }

    public void setOwner(Player player) {
        owner = player.getUUID();
        ownerName = player.getGameProfile().getName();
        syncChanged();
    }

    public boolean shouldProtectAgainst(Player player) {
        return owner != null && !owner.equals(player.getUUID());
    }

    public void loadFromItem(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            readFlagData(tag);
            syncChanged();
        }
    }

    public void loadFromOldTemplateData(String data) {
        String teData = extract(data, "teData:{", "}");
        if (teData.isBlank()) {
            return;
        }
        String name = extractString(teData, "name");
        if (!name.isBlank()) {
            flagName = name;
        }
        topColor = extractInt(teData, LEGACY_TOP_COLOR_TAG, topColor);
        bottomColor = extractInt(teData, LEGACY_BOTTOM_COLOR_TAG, bottomColor);
        syncChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeFlagData(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readFlagData(tag);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        writeFlagData(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        super.handleUpdateTag(tag);
        readFlagData(tag);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void writeFlagData(CompoundTag tag) {
        tag.putString(FLAG_NAME_TAG, flagName());
        tag.putInt(TOP_COLOR_TAG, topColor);
        tag.putInt(BOTTOM_COLOR_TAG, bottomColor);
        tag.putBoolean(CLAIMED_TAG, claimed);
        if (hasTerritory()) {
            tag.putLong(TERRITORY_MIN_TAG, territoryMin.asLong());
            tag.putLong(TERRITORY_MAX_TAG, territoryMax.asLong());
        }
        if (owner != null) {
            tag.putUUID(OWNER_TAG, owner);
            tag.putString(OWNER_NAME_TAG, ownerName);
        }
    }

    private void readFlagData(CompoundTag tag) {
        if (tag.contains(FLAG_NAME_TAG)) {
            flagName = tag.getString(FLAG_NAME_TAG);
        } else if (tag.contains(LEGACY_NAME_TAG)) {
            flagName = tag.getString(LEGACY_NAME_TAG);
        }
        if (tag.contains(TOP_COLOR_TAG)) {
            topColor = tag.getInt(TOP_COLOR_TAG);
        } else if (tag.contains(LEGACY_TOP_COLOR_TAG)) {
            topColor = tag.getInt(LEGACY_TOP_COLOR_TAG);
        }
        if (tag.contains(BOTTOM_COLOR_TAG)) {
            bottomColor = tag.getInt(BOTTOM_COLOR_TAG);
        } else if (tag.contains(LEGACY_BOTTOM_COLOR_TAG)) {
            bottomColor = tag.getInt(LEGACY_BOTTOM_COLOR_TAG);
        }
        claimed = tag.getBoolean(CLAIMED_TAG);
        territoryMin = tag.contains(TERRITORY_MIN_TAG) ? BlockPos.of(tag.getLong(TERRITORY_MIN_TAG)) : null;
        territoryMax = tag.contains(TERRITORY_MAX_TAG) ? BlockPos.of(tag.getLong(TERRITORY_MAX_TAG)) : null;
        if (tag.hasUUID(OWNER_TAG)) {
            owner = tag.getUUID(OWNER_TAG);
            ownerName = tag.getString(OWNER_NAME_TAG);
        }
    }

    private void syncChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private static String extractString(String text, String key) {
        return extract(text, key + ":\"", "\"");
    }

    private static int extractInt(String text, String key, int fallback) {
        String value = extract(text, key + ":", ",");
        if (value.isBlank()) {
            value = extract(text, key + ":", "}");
        }
        if (value.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static String extract(String text, String start, String end) {
        int startIndex = text.indexOf(start);
        if (startIndex < 0) {
            return "";
        }
        startIndex += start.length();
        int endIndex = text.indexOf(end, startIndex);
        if (endIndex < 0) {
            return text.substring(startIndex);
        }
        return text.substring(startIndex, endIndex);
    }
}
