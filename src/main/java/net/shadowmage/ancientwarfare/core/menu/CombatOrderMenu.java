package net.shadowmage.ancientwarfare.core.menu;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.common.npc.CombatOrderData;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;

public class CombatOrderMenu extends AbstractContainerMenu {
    private static final int ENTRY_BUTTON_BASE = 10;

    private final Player player;
    private final InteractionHand hand;

    public CombatOrderMenu(int containerId, Inventory playerInventory, InteractionHand hand) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.COMBAT_ORDER_MENU), containerId);
        this.player = playerInventory.player;
        this.hand = hand;
    }

    public ItemStack getCombatOrderStack() {
        return player.getItemInHand(hand);
    }

    public List<BlockPos> getEntries() {
        return CombatOrderData.getEntries(getCombatOrderStack());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        ItemStack stack = getCombatOrderStack();
        if (!AWCoreRegistryAccess.is(stack, AWCoreIds.COMBAT_ORDER)) {
            return false;
        }
        if (id >= ENTRY_BUTTON_BASE) {
            return CombatOrderData.removeEntry(stack, id - ENTRY_BUTTON_BASE);
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return AWCoreRegistryAccess.is(player.getItemInHand(hand), AWCoreIds.COMBAT_ORDER);
    }

    public static int removeButton(int index) {
        return ENTRY_BUTTON_BASE + index;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
