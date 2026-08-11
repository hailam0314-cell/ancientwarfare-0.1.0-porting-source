package net.shadowmage.ancientwarfare.core.menu;

import java.util.List;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.common.npc.RoutingOrderData;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;

public class RoutingOrderMenu extends AbstractContainerMenu {
    public static final int BUTTON_SIDE_BASE = 100;
    public static final int BUTTON_TYPE_BASE = 200;
    public static final int BUTTON_REMOVE_BASE = 300;
    public static final int BUTTON_MOVE_UP_BASE = 400;
    public static final int BUTTON_MOVE_DOWN_BASE = 500;
    public static final int BUTTON_IGNORE_DAMAGE_BASE = 600;
    public static final int BUTTON_IGNORE_TAG_BASE = 700;
    public static final int BUTTON_FILTER_SLOT_BASE = 1000;
    private final Inventory playerInventory;
    private final InteractionHand hand;

    public RoutingOrderMenu(int containerId, Inventory playerInventory, InteractionHand hand) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.ROUTING_ORDER_MENU), containerId);
        this.playerInventory = playerInventory;
        this.hand = hand;
        addPlayerInventorySlots(playerInventory, 47, 156);
    }

    public ItemStack getRoutingOrderStack() {
        return playerInventory.player.getItemInHand(hand);
    }

    public List<RoutingOrderData.RouteEntry> getEntries() {
        return RoutingOrderData.getEntries(getRoutingOrderStack());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        ItemStack stack = getRoutingOrderStack();
        if (!AWCoreRegistryAccess.is(stack, AWCoreIds.ROUTING_ORDER)) {
            return false;
        }
        if (id >= BUTTON_FILTER_SLOT_BASE) {
            int encoded = id - BUTTON_FILTER_SLOT_BASE;
            return RoutingOrderData.setFilter(stack, encoded / RoutingOrderData.FILTER_SLOTS, encoded % RoutingOrderData.FILTER_SLOTS, getCarried());
        }
        if (id >= BUTTON_IGNORE_TAG_BASE) {
            RoutingOrderData.toggleIgnoreTag(stack, id - BUTTON_IGNORE_TAG_BASE);
            return true;
        }
        if (id >= BUTTON_IGNORE_DAMAGE_BASE) {
            RoutingOrderData.toggleIgnoreDamage(stack, id - BUTTON_IGNORE_DAMAGE_BASE);
            return true;
        }
        if (id >= BUTTON_MOVE_DOWN_BASE) {
            return RoutingOrderData.moveEntryDown(stack, id - BUTTON_MOVE_DOWN_BASE);
        }
        if (id >= BUTTON_MOVE_UP_BASE) {
            return RoutingOrderData.moveEntryUp(stack, id - BUTTON_MOVE_UP_BASE);
        }
        if (id >= BUTTON_SIDE_BASE && id < BUTTON_TYPE_BASE) {
            RoutingOrderData.cycleSide(stack, id - BUTTON_SIDE_BASE);
            return true;
        }
        if (id >= BUTTON_TYPE_BASE && id < BUTTON_REMOVE_BASE) {
            RoutingOrderData.cycleRouteType(stack, id - BUTTON_TYPE_BASE);
            return true;
        }
        if (id >= BUTTON_REMOVE_BASE) {
            return RoutingOrderData.removeEntry(stack, id - BUTTON_REMOVE_BASE);
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getItemInHand(hand) == getRoutingOrderStack()
                && AWCoreRegistryAccess.is(getRoutingOrderStack(), AWCoreIds.ROUTING_ORDER);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public static int sideButton(int index) {
        return BUTTON_SIDE_BASE + index;
    }

    public static int typeButton(int index) {
        return BUTTON_TYPE_BASE + index;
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

    public static int ignoreDamageButton(int index) {
        return BUTTON_IGNORE_DAMAGE_BASE + index;
    }

    public static int ignoreTagButton(int index) {
        return BUTTON_IGNORE_TAG_BASE + index;
    }

    public static int filterSlotButton(int entryIndex, int slot) {
        return BUTTON_FILTER_SLOT_BASE + entryIndex * RoutingOrderData.FILTER_SLOTS + slot;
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
