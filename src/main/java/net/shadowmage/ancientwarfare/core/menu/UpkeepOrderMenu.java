package net.shadowmage.ancientwarfare.core.menu;

import java.util.Optional;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.common.npc.UpkeepOrderData;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.entity.PlayerOwnedNpcEntity;

public class UpkeepOrderMenu extends AbstractContainerMenu {
    public static final int BUTTON_CYCLE_SIDE = 0;
    public static final int BUTTON_AMOUNT_PLUS = 1;
    public static final int BUTTON_AMOUNT_MINUS = 2;
    public static final int BUTTON_CLEAR = 3;
    public static final int BUTTON_FOOD_PLUS = 4;
    public static final int BUTTON_FOOD_MINUS = 5;
    public static final int BUTTON_FOOD_SLOT = 6;

    private final Player player;
    private final InteractionHand hand;

    public UpkeepOrderMenu(int containerId, Inventory playerInventory, InteractionHand hand) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.UPKEEP_ORDER_MENU), containerId);
        this.player = playerInventory.player;
        this.hand = hand;
        addPlayerInventorySlots(playerInventory, 47, 156);
    }

    public ItemStack getUpkeepOrderStack() {
        return player.getItemInHand(hand);
    }

    public Optional<UpkeepOrderData.UpkeepEntry> getEntry() {
        return UpkeepOrderData.getEntry(getUpkeepOrderStack());
    }

    public ItemStack getFoodTarget() {
        return UpkeepOrderData.getFoodTarget(getUpkeepOrderStack());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        ItemStack stack = getUpkeepOrderStack();
        if (!AWCoreRegistryAccess.is(stack, AWCoreIds.UPKEEP_ORDER)) {
            return false;
        }
        if (id == BUTTON_CYCLE_SIDE) {
            UpkeepOrderData.cycleSide(stack);
            return true;
        }
        if (id == BUTTON_AMOUNT_PLUS) {
            UpkeepOrderData.incrementAmount(stack);
            return true;
        }
        if (id == BUTTON_AMOUNT_MINUS) {
            UpkeepOrderData.decrementAmount(stack);
            return true;
        }
        if (id == BUTTON_CLEAR) {
            UpkeepOrderData.clear(stack);
            return true;
        }
        if (id == BUTTON_FOOD_PLUS) {
            UpkeepOrderData.changeFoodCount(stack, 1);
            return true;
        }
        if (id == BUTTON_FOOD_MINUS) {
            UpkeepOrderData.changeFoodCount(stack, -1);
            return true;
        }
        if (id == BUTTON_FOOD_SLOT) {
            UpkeepOrderData.setFoodTarget(stack, getCarried());
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return AWCoreRegistryAccess.is(player.getItemInHand(hand), AWCoreIds.UPKEEP_ORDER);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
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
