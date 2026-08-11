package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.shadowmage.ancientwarfare.core.common.npc.NpcCommandType;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.entity.BardNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.CombatNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.PlayerOwnedNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.WorkerNpcEntity;
import net.shadowmage.ancientwarfare.core.item.NpcSpawnerItem;
import net.minecraft.world.SimpleMenuProvider;

public class NpcInventoryMenu extends AbstractContainerMenu {
    public static final int BUTTON_TOGGLE_FOLLOW = 0;
    public static final int BUTTON_SET_HOME = 1;
    public static final int BUTTON_CLEAR_HOME = 2;
    public static final int BUTTON_REPACK = 3;
    public static final int BUTTON_CREATIVE_GUI = 4;
    public static final int BUTTON_ADVANCED_GUI = 5;

    private static final int EQUIPMENT_SLOTS = 6;
    private static final int ORDER_SLOTS = 3;
    private static final int NPC_SLOTS = EQUIPMENT_SLOTS + ORDER_SLOTS;
    // Matches the 1.12 ContainerNpcInventory layout.
    private static final int PLAYER_INV_TOP = 124;

    private final PlayerOwnedNpcEntity npc;
    private boolean guiLockHeld;

    public NpcInventoryMenu(int containerId, Inventory playerInventory, int entityId) {
        this(containerId, playerInventory, findNpc(playerInventory.player, entityId));
    }

    public NpcInventoryMenu(int containerId, Inventory playerInventory, PlayerOwnedNpcEntity npc) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.NPC_INVENTORY), containerId);
        this.npc = npc;
        if (npc != null && !playerInventory.player.level().isClientSide) {
            npc.beginGuiInteraction(playerInventory.player);
            this.guiLockHeld = npc.isGuiInteractionPaused();
        }

        addSlot(new EquipmentItemSlot(npc, EquipmentSlot.MAINHAND, 8, 8));
        addSlot(new EquipmentItemSlot(npc, EquipmentSlot.OFFHAND, 8, 26));
        addSlot(new ArmorEquipmentSlot(npc, EquipmentSlot.FEET, 8, 98));
        addSlot(new ArmorEquipmentSlot(npc, EquipmentSlot.LEGS, 8, 80));
        addSlot(new ArmorEquipmentSlot(npc, EquipmentSlot.CHEST, 8, 62));
        addSlot(new ArmorEquipmentSlot(npc, EquipmentSlot.HEAD, 8, 44));
        // The legacy GUI places its two order slots at x=44, y=44/62.
        addSlot(new NpcStoredStackSlot(npc, StoredStackType.ORDERS, 44, 44));
        addSlot(new NpcStoredStackSlot(npc, StoredStackType.UPKEEP, 44, 62));
        addSlot(new NpcStoredStackSlot(npc, StoredStackType.FOOD, 44, 80));
        addPlayerInventory(playerInventory);
    }

    public Component getNpcDisplayName() {
        return npc == null ? Component.translatable("entity.ancientwarfare.worker_npc") : npc.getDisplayName();
    }

    public int getNpcEntityId() {
        return npc == null ? -1 : npc.getId();
    }

    public String getSkinName() {
        return npc == null ? "" : npc.getSkinName();
    }

    public Component getSkinButtonLabel() {
        String skinName = getSkinName();
        return skinName.isBlank()
                ? Component.translatable("guistrings.npc.default_skin")
                : Component.literal(skinName);
    }

    public boolean canRepack(Player player) {
        return player != null && player.isCreative();
    }

    public boolean canOpenCreativeGui(Player player) {
        return player != null && player.isCreative();
    }

    public boolean isAlexModel() {
        return npc != null && npc.isAlexModel();
    }

    public boolean isFollowing() {
        return npc != null && npc.getCurrentCommand() == NpcCommandType.FOLLOW;
    }

    public boolean hasHome() {
        return npc != null && npc.hasHome();
    }

    public String getWorkState() {
        return npc instanceof WorkerNpcEntity worker ? worker.getWorkState() : "";
    }

    public boolean isBard() {
        return npc instanceof BardNpcEntity;
    }

    public boolean isCombatNpc() {
        return npc instanceof CombatNpcEntity;
    }


    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (npc == null || !npc.isAlive() || !npc.hasCommandPermission(player)) {
            return false;
        }
        if (id == BUTTON_TOGGLE_FOLLOW && npc instanceof WorkerNpcEntity worker) {
            worker.toggleFollow(player);
            return true;
        }
        if (id == BUTTON_SET_HOME) {
            npc.setHome(npc.blockPosition());
            player.displayClientMessage(Component.translatable("guistrings.npc.home_set"), true);
            return true;
        }
        if (id == BUTTON_CLEAR_HOME) {
            npc.clearHome();
            player.displayClientMessage(Component.translatable("guistrings.npc.home_cleared"), true);
            return true;
        }
        if (id == BUTTON_REPACK) {
            Entity storedMount = npc.getVehicle();
            ItemStack repackedNpc = NpcSpawnerItem.createFromNpc(npc);
            if (!player.getInventory().add(repackedNpc)) {
                player.drop(repackedNpc, false);
            }
            player.closeContainer();
            npc.stopRiding();
            npc.discard();
            if (storedMount instanceof net.minecraft.world.entity.Mob && storedMount.isAlive()) {
                storedMount.discard();
            }
            player.displayClientMessage(Component.translatable("guistrings.npc.repacked"), true);
            return true;
        }
        if (id == BUTTON_CREATIVE_GUI) {
            player.displayClientMessage(Component.translatable("guistrings.npc.not_ported_yet"), true);
            return true;
        }
        if (id == BUTTON_ADVANCED_GUI && npc instanceof BardNpcEntity bard) {
            AWCorePlatform.openMenu(player, new SimpleMenuProvider(
                    (containerId, inventory, openedPlayer) -> new BardMusicMenu(containerId, inventory, bard),
                    Component.translatable("container.ancientwarfare.bard_music")),
                    buffer -> BardMusicMenu.writeTracks(buffer, bard.getId(), bard.getBardTracks()));
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return npc != null && npc.isAlive() && npc.distanceToSqr(player) < 64.0D;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (guiLockHeld && npc != null) {
            npc.endGuiInteraction(player);
            guiLockHeld = false;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < NPC_SLOTS) {
                if (!moveItemStackTo(stack, NPC_SLOTS, slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (isOrdersStack(stack)) {
                if (!moveItemStackTo(stack, 6, 7, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (isUpkeepOrderStack(stack)) {
                if (!moveItemStackTo(stack, 7, 8, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (isFoodStack(stack)) {
                if (!moveItemStackTo(stack, 8, 9, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackToEquipment(stack)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    private boolean moveItemStackToEquipment(ItemStack stack) {
        if (stack.getItem() instanceof ArmorItem armorItem) {
            EquipmentSlot slot = armorItem.getEquipmentSlot();
            int target = switch (slot) {
                case FEET -> 2;
                case LEGS -> 3;
                case CHEST -> 4;
                case HEAD -> 5;
                default -> -1;
            };
            if (target >= 0 && moveItemStackTo(stack, target, target + 1, false)) {
                return true;
            }
        }
        return moveItemStackTo(stack, 0, 2, false);
    }

    private static boolean isOrdersStack(ItemStack stack) {
        return AWCoreRegistryAccess.is(stack, AWCoreIds.WORK_ORDER)
                || AWCoreRegistryAccess.is(stack, AWCoreIds.ROUTING_ORDER)
                || AWCoreRegistryAccess.is(stack, AWCoreIds.TRADE_ORDER)
                || AWCoreRegistryAccess.is(stack, AWCoreIds.COMBAT_ORDER);
    }

    private static boolean isUpkeepOrderStack(ItemStack stack) {
        return AWCoreRegistryAccess.is(stack, AWCoreIds.UPKEEP_ORDER);
    }

    private static boolean isFoodStack(ItemStack stack) {
        return !stack.isEmpty() && PlayerOwnedNpcEntity.foodValue(stack) > 0;
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, PLAYER_INV_TOP + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, PLAYER_INV_TOP + 58));
        }
    }

    private static PlayerOwnedNpcEntity findNpc(Player player, int entityId) {
        Entity entity = player.level().getEntity(entityId);
        return entity instanceof PlayerOwnedNpcEntity npc ? npc : null;
    }

    private static class EquipmentItemSlot extends Slot {
        private static final Container EMPTY_CONTAINER = new SimpleContainer(0);
        private final PlayerOwnedNpcEntity npc;
        private final EquipmentSlot equipmentSlot;

        private EquipmentItemSlot(PlayerOwnedNpcEntity npc, EquipmentSlot equipmentSlot, int x, int y) {
            super(EMPTY_CONTAINER, 0, x, y);
            this.npc = npc;
            this.equipmentSlot = equipmentSlot;
        }

        @Override
        public ItemStack getItem() {
            return npc == null ? ItemStack.EMPTY : npc.getItemBySlot(equipmentSlot);
        }

        @Override
        public void set(ItemStack stack) {
            if (npc != null) {
                npc.setItemSlot(equipmentSlot, stack);
            }
            setChanged();
        }

        @Override
        public boolean hasItem() {
            return !getItem().isEmpty();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public ItemStack remove(int amount) {
            ItemStack current = getItem();
            if (current.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack removed = current.split(amount);
            if (current.isEmpty()) {
                set(ItemStack.EMPTY);
            } else {
                setChanged();
            }
            return removed;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !stack.isEmpty();
        }

        @Override
        public boolean mayPickup(Player player) {
            return true;
        }
    }

    private static class ArmorEquipmentSlot extends EquipmentItemSlot {
        private final EquipmentSlot armorSlot;

        private ArmorEquipmentSlot(PlayerOwnedNpcEntity npc, EquipmentSlot equipmentSlot, int x, int y) {
            super(npc, equipmentSlot, x, y);
            this.armorSlot = equipmentSlot;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() instanceof ArmorItem armorItem && armorItem.getEquipmentSlot() == armorSlot;
        }
    }

    private enum StoredStackType {
        ORDERS,
        UPKEEP,
        FOOD
    }

    private static class NpcStoredStackSlot extends Slot {
        private static final Container EMPTY_CONTAINER = new SimpleContainer(0);
        private final PlayerOwnedNpcEntity npc;
        private final StoredStackType type;

        private NpcStoredStackSlot(PlayerOwnedNpcEntity npc, StoredStackType type, int x, int y) {
            super(EMPTY_CONTAINER, 0, x, y);
            this.npc = npc;
            this.type = type;
        }

        @Override
        public ItemStack getItem() {
            if (npc == null) {
                return ItemStack.EMPTY;
            }
            return switch (type) {
                case ORDERS -> npc.getOrdersStack();
                case UPKEEP -> npc.getUpkeepStack();
                case FOOD -> npc.getFoodStack();
            };
        }

        @Override
        public void set(ItemStack stack) {
            if (npc != null) {
                switch (type) {
                    case ORDERS -> npc.setOrdersStack(stack);
                    case UPKEEP -> npc.setUpkeepStack(stack);
                    case FOOD -> npc.setFoodStack(stack);
                }
            }
            setChanged();
        }

        @Override
        public boolean hasItem() {
            return !getItem().isEmpty();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public ItemStack remove(int amount) {
            ItemStack current = getItem();
            if (current.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack removed = current.split(amount);
            if (current.isEmpty()) {
                set(ItemStack.EMPTY);
            } else {
                set(current);
            }
            return removed;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return switch (type) {
                case ORDERS -> isOrdersStack(stack);
                case UPKEEP -> isUpkeepOrderStack(stack);
                case FOOD -> PlayerOwnedNpcEntity.foodValue(stack) > 0;
            };
        }

        @Override
        public boolean mayPickup(Player player) {
            return true;
        }
    }

}
