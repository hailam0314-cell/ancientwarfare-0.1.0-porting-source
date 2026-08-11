package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.common.npc.FactionTradeListRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.FactionRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.FactionStandingData;
import net.minecraft.server.level.ServerLevel;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.entity.FactionTraderNpcEntity;

import java.util.List;

public class FactionTradeMenu extends AbstractContainerMenu {
    public static final int BUTTON_TRADE_BASE = 1000;
    private final Inventory playerInventory;
    private final int traderEntityId;
    private final String faction;

    public FactionTradeMenu(int containerId, Inventory playerInventory, int traderEntityId, String faction) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.FACTION_TRADE_MENU), containerId);
        this.playerInventory = playerInventory;
        this.traderEntityId = traderEntityId;
        this.faction = faction;
        addPlayerInventorySlots(playerInventory, 47, 156);
    }

    public List<FactionTradeListRegistry.FactionTradeEntry> getTrades() {
        return FactionTradeListRegistry.tradesFor(faction);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < BUTTON_TRADE_BASE) {
            return false;
        }
        boolean traded = FactionTradeListRegistry.performTrade(faction, id - BUTTON_TRADE_BASE, player);
        if (traded && player.level() instanceof ServerLevel serverLevel) {
            FactionStandingData.get(serverLevel).adjustStanding(player.getUUID(), faction, FactionRegistry.get(faction).tradeStandingChange());
        }
        return traded;
    }

    @Override
    public boolean stillValid(Player player) {
        Entity entity = player.level().getEntity(traderEntityId);
        return entity instanceof FactionTraderNpcEntity && entity.isAlive() && player.distanceToSqr(entity) < 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public static int tradeButton(int index) {
        return BUTTON_TRADE_BASE + index;
    }

    private void addPlayerInventorySlots(Inventory inventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, x + col * 18, y + 58));
        }
    }
}
