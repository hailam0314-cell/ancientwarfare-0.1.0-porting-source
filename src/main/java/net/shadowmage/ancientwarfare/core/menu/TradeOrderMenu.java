package net.shadowmage.ancientwarfare.core.menu;

import java.util.List;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.common.npc.TradeOrderData;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;

public class TradeOrderMenu extends AbstractContainerMenu {
    public static final int BUTTON_ADD_TRADE = 1;
    public static final int BUTTON_MOVE_UP_BASE = 200;
    public static final int BUTTON_MOVE_DOWN_BASE = 300;
    public static final int BUTTON_REMOVE_BASE = 100;
    public static final int BUTTON_INPUT_SLOT_BASE = 1000;
    public static final int BUTTON_OUTPUT_SLOT_BASE = 2000;
    private final Inventory playerInventory;
    private final InteractionHand hand;

    public TradeOrderMenu(int containerId, Inventory playerInventory, InteractionHand hand) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.TRADE_ORDER_MENU), containerId);
        this.playerInventory = playerInventory;
        this.hand = hand;
        addPlayerInventorySlots(playerInventory, 47, 156);
    }

    public ItemStack getTradeOrderStack() {
        return playerInventory.player.getItemInHand(hand);
    }

    public List<TradeOrderData.TradeEntry> getTrades() {
        return TradeOrderData.getTrades(getTradeOrderStack());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        ItemStack stack = getTradeOrderStack();
        if (!AWCoreRegistryAccess.is(stack, AWCoreIds.TRADE_ORDER)) {
            return false;
        }
        if (id == BUTTON_ADD_TRADE) {
            return TradeOrderData.addTrade(stack);
        }
        if (id >= BUTTON_INPUT_SLOT_BASE && id < BUTTON_OUTPUT_SLOT_BASE) {
            int encoded = id - BUTTON_INPUT_SLOT_BASE;
            return TradeOrderData.setTradeSlot(stack, encoded / TradeOrderData.TRADE_GRID_SIZE, false, encoded % TradeOrderData.TRADE_GRID_SIZE, getCarried());
        }
        if (id >= BUTTON_OUTPUT_SLOT_BASE) {
            int encoded = id - BUTTON_OUTPUT_SLOT_BASE;
            return TradeOrderData.setTradeSlot(stack, encoded / TradeOrderData.TRADE_GRID_SIZE, true, encoded % TradeOrderData.TRADE_GRID_SIZE, getCarried());
        }
        if (id >= BUTTON_MOVE_DOWN_BASE) {
            return TradeOrderData.moveTradeDown(stack, id - BUTTON_MOVE_DOWN_BASE);
        }
        if (id >= BUTTON_MOVE_UP_BASE) {
            return TradeOrderData.moveTradeUp(stack, id - BUTTON_MOVE_UP_BASE);
        }
        if (id >= BUTTON_REMOVE_BASE) {
            return TradeOrderData.removeTrade(stack, id - BUTTON_REMOVE_BASE);
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getItemInHand(hand) == getTradeOrderStack()
                && AWCoreRegistryAccess.is(getTradeOrderStack(), AWCoreIds.TRADE_ORDER);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public static int removeButton(int index) {
        return BUTTON_REMOVE_BASE + index;
    }

    public static int moveUpButton(int index) {
        return BUTTON_MOVE_UP_BASE + index;
    }

    public static int moveDownButton(int index) {
        return BUTTON_MOVE_DOWN_BASE + index;
    }

    public static int inputSlotButton(int tradeIndex, int slot) {
        return BUTTON_INPUT_SLOT_BASE + tradeIndex * TradeOrderData.TRADE_GRID_SIZE + slot;
    }

    public static int outputSlotButton(int tradeIndex, int slot) {
        return BUTTON_OUTPUT_SLOT_BASE + tradeIndex * TradeOrderData.TRADE_GRID_SIZE + slot;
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
