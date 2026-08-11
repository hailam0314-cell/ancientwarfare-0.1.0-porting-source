package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.shadowmage.ancientwarfare.core.common.backpack.BackpackInventoryAccess;
import net.shadowmage.ancientwarfare.core.common.npc.NpcCommandType;
import net.shadowmage.ancientwarfare.core.common.npc.NpcDefinitionRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.RoutingOrderData;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.item.CommandBatonItem;
import net.shadowmage.ancientwarfare.core.menu.NpcInventoryMenu;
import net.shadowmage.ancientwarfare.core.tile.BasicWorksiteBlockEntity;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteInventoryAccess;

import java.util.EnumSet;

public class CourierNpcEntity extends PlayerOwnedNpcEntity {
    private static final String TAG_ROUTE_INDEX = "RouteIndex";
    private static final String TAG_WORK_TICKS = "CourierWorkTicks";
    private int routeIndex;
    private int workTicks;

    public CourierNpcEntity(EntityType<? extends CourierNpcEntity> entityType, Level level) {
        super(entityType, level);
        setNpcType(NpcDefinitionRegistry.COURIER);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MoveToCommandGoal(this, 1.0D, 2.0D));
        this.goalSelector.addGoal(4, new CourierRouteGoal(this, 1.0D, 2.0D));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_ROUTE_INDEX, routeIndex);
        tag.putInt(TAG_WORK_TICKS, workTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        routeIndex = tag.getInt(TAG_ROUTE_INDEX);
        workTicks = tag.getInt(TAG_WORK_TICKS);
    }

    @Override
    public void setOrdersStack(ItemStack stack) {
        super.setOrdersStack(stack);
        routeIndex = 0;
        workTicks = 0;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (tryAcceptFood(player, hand)) {
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (player.getItemInHand(hand).getItem() instanceof CommandBatonItem) {
            if (!this.level().isClientSide && hasCommandPermission(player)) {
                CommandBatonItem.toggleNpcSelection(player.getItemInHand(hand), player, this);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (!this.level().isClientSide && hasCommandPermission(player)) {
            AWCorePlatform.openMenu(player, new SimpleMenuProvider(
                    (containerId, inventory, openedPlayer) -> new NpcInventoryMenu(containerId, inventory, this),
                    getDisplayName()),
                    buffer -> buffer.writeInt(getId()));
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public String getNpcType() {
        return NpcDefinitionRegistry.COURIER;
    }

    @Override
    public String getNpcSubtype() {
        return "";
    }

    @Override
    public Component getTypeName() {
        return Component.translatable("entity.ancientwarfare.courier");
    }

    private static class CourierRouteGoal extends Goal {
        private static final int WORK_DELAY_TICKS = 10;
        private final CourierNpcEntity courier;
        private final double speedModifier;
        private final double stopDistanceSq;
        private BlockPos target;

        private CourierRouteGoal(CourierNpcEntity courier, double speedModifier, double stopDistance) {
            this.courier = courier;
            this.speedModifier = speedModifier;
            this.stopDistanceSq = stopDistance * stopDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (courier.getCurrentCommand() != NpcCommandType.NONE
                    || !AWCoreRegistryAccess.is(courier.getOrdersStack(), AWCoreIds.ROUTING_ORDER)
                    || !AWCoreRegistryAccess.is(courier.getMainHandItem(), AWCoreIds.BACKPACK)) {
                return false;
            }
            var entries = RoutingOrderData.getEntries(courier.getOrdersStack());
            if (entries.isEmpty()) {
                return false;
            }
            if (courier.routeIndex < 0 || courier.routeIndex >= entries.size()) {
                courier.routeIndex = 0;
            }
            target = entries.get(courier.routeIndex).pos();
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return courier.getCurrentCommand() == NpcCommandType.NONE
                    && AWCoreRegistryAccess.is(courier.getOrdersStack(), AWCoreIds.ROUTING_ORDER)
                    && AWCoreRegistryAccess.is(courier.getMainHandItem(), AWCoreIds.BACKPACK)
                    && !RoutingOrderData.getEntries(courier.getOrdersStack()).isEmpty();
        }

        @Override
        public void tick() {
            if (target == null) {
                advanceRoute();
                return;
            }
            if (courier.distanceToSqr(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D) > stopDistanceSq) {
                courier.workTicks = 0;
                courier.getLookControl().setLookAt(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
                courier.getNavigation().moveTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, courier.playerWalkNavigationSpeed());
                return;
            }
            courier.getNavigation().stop();
            if (++courier.workTicks >= WORK_DELAY_TICKS) {
                courier.swing(InteractionHand.MAIN_HAND);
                transferAtRoutePoint();
                advanceRoute();
            }
        }

        @Override
        public void stop() {
            target = null;
            courier.workTicks = 0;
            courier.getNavigation().stop();
        }

        private void transferAtRoutePoint() {
            var entries = RoutingOrderData.getEntries(courier.getOrdersStack());
            if (entries.isEmpty() || courier.routeIndex < 0 || courier.routeIndex >= entries.size()) {
                return;
            }
            RoutingOrderData.RouteEntry entry = entries.get(courier.routeIndex);
            BlockEntity blockEntity = courier.level().getBlockEntity(entry.pos());
            if (blockEntity == null) {
                return;
            }
            if (blockEntity instanceof BasicWorksiteBlockEntity worksite) {
                transferWithWorksite(entry, worksite);
                return;
            }
            blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, entry.side()).ifPresent(targetInventory ->
                    transferWithHandler(entry, targetInventory));
        }

        private void transferWithHandler(RoutingOrderData.RouteEntry entry, IItemHandler targetInventory) {
                var backpackInventory = BackpackInventoryAccess.load(courier.getMainHandItem());
                switch (entry.routeType()) {
                    case FILL_TARGET_TO -> fillTo(backpackInventory, targetInventory, entry);
                    case FILL_COURIER_TO -> fillTo(targetInventory, backpackInventory, entry);
                    case DEPOSIT_ALL_OF -> transferMatching(backpackInventory, targetInventory, entry, false);
                    case WITHDRAW_ALL_OF -> transferMatching(targetInventory, backpackInventory, entry, false);
                    case DEPOSIT_ALL_EXCEPT -> transferMatching(backpackInventory, targetInventory, entry, true);
                    case WITHDRAW_ALL_EXCEPT -> transferMatching(targetInventory, backpackInventory, entry, true);
                    case DEPOSIT_RATIO -> transferRatio(backpackInventory, targetInventory, entry);
                    case WITHDRAW_RATIO -> transferRatio(targetInventory, backpackInventory, entry);
                    case DEPOSIT_EXACT -> depositExact(backpackInventory, targetInventory, entry);
                    case WITHDRAW_EXACT -> withdrawExact(targetInventory, backpackInventory, entry);
                    case FILL_MINIMUM -> fillTargetMinimum(backpackInventory, targetInventory, entry);
                    case TAKE_MINIMUM -> fillCourierMinimum(targetInventory, backpackInventory, entry);
                }
                BackpackInventoryAccess.save(courier.getMainHandItem(), backpackInventory);
        }

        private void transferWithWorksite(RoutingOrderData.RouteEntry entry, BasicWorksiteBlockEntity worksite) {
            boolean extracting = switch (entry.routeType()) {
                case FILL_COURIER_TO, WITHDRAW_ALL_OF, WITHDRAW_ALL_EXCEPT, WITHDRAW_RATIO,
                     WITHDRAW_EXACT, TAKE_MINIMUM -> true;
                default -> false;
            };
            IItemHandler requested = worksite.getItemHandler(entry.side());
            WorksiteInventoryAccess required = extracting
                    ? WorksiteInventoryAccess.OUTPUT : WorksiteInventoryAccess.INPUT;
            if (worksite.getSideAccess(worksite.getRelativeSide(entry.side())) == required) {
                transferWithHandler(entry, requested);
                return;
            }
            // Route points store a world direction. Worksite side settings are
            // relative to the machine and can change after hammer rotation.
            // Keep the recorded side as the fast path, then recover by looking
            // for another explicitly configured side of the same access type.
            for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
                if (direction == entry.side()) {
                    continue;
                }
                if (worksite.getSideAccess(worksite.getRelativeSide(direction)) != required) {
                    continue;
                }
                IItemHandler fallback = worksite.getItemHandler(direction);
                transferWithHandler(entry, fallback);
                return;
            }
        }

        private void advanceRoute() {
            var entries = RoutingOrderData.getEntries(courier.getOrdersStack());
            courier.workTicks = 0;
            if (entries.isEmpty()) {
                target = null;
                courier.routeIndex = 0;
                return;
            }
            courier.routeIndex = (courier.routeIndex + 1) % entries.size();
            target = entries.get(courier.routeIndex).pos();
        }

        private static void moveContainerToHandler(net.minecraft.world.Container from, IItemHandler to) {
            for (int slot = 0; slot < from.getContainerSize(); slot++) {
                ItemStack stack = from.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack remaining = insertIntoHandler(to, stack);
                from.setItem(slot, remaining);
                if (remaining.getCount() != stack.getCount()) {
                    return;
                }
            }
        }

        private static void moveHandlerToContainer(IItemHandler from, net.minecraft.world.Container to) {
            for (int slot = 0; slot < from.getSlots(); slot++) {
                ItemStack simulated = from.extractItem(slot, 64, true);
                if (simulated.isEmpty()) {
                    continue;
                }
                ItemStack remaining = insertIntoContainer(to, simulated);
                int moved = simulated.getCount() - remaining.getCount();
                if (moved > 0) {
                    from.extractItem(slot, moved, false);
                    return;
                }
            }
        }

        private static ItemStack insertIntoHandler(IItemHandler handler, ItemStack stack) {
            ItemStack remaining = stack.copy();
            for (int slot = 0; slot < handler.getSlots() && !remaining.isEmpty(); slot++) {
                remaining = handler.insertItem(slot, remaining, false);
            }
            return remaining;
        }

        /** Moves only the amount needed to reach each filter's configured count. */
        private static void fillTo(net.minecraft.world.Container from, IItemHandler to,
                                   RoutingOrderData.RouteEntry entry) {
            for (ItemStack filter : entry.filters()) {
                if (filter.isEmpty()) {
                    continue;
                }
                int missing = filter.getCount() - countMatching(to, filter, entry);
                if (missing > 0) {
                    moveMatchingContainerToHandler(from, to, filter, missing, entry);
                }
            }
        }

        private static void fillTo(IItemHandler from, net.minecraft.world.Container to,
                                   RoutingOrderData.RouteEntry entry) {
            for (ItemStack filter : entry.filters()) {
                if (filter.isEmpty()) {
                    continue;
                }
                int missing = filter.getCount() - countMatching(to, filter, entry);
                if (missing > 0) {
                    moveMatchingHandlerToContainer(from, to, filter, missing, entry);
                }
            }
        }

        /** Moves all matching, or all non-matching, stacks from one side to the other. */
        private static void transferMatching(net.minecraft.world.Container from, IItemHandler to,
                                             RoutingOrderData.RouteEntry entry, boolean except) {
            for (int slot = 0; slot < from.getContainerSize(); slot++) {
                ItemStack source = from.getItem(slot);
                if (source.isEmpty() || (!except && !matchesAny(source, entry)) || (except && matchesAny(source, entry))) {
                    continue;
                }
                ItemStack remaining = insertIntoHandler(to, source.copy());
                int moved = source.getCount() - remaining.getCount();
                if (moved > 0) {
                    source.shrink(moved);
                    from.setItem(slot, source);
                }
            }
            from.setChanged();
        }

        private static void transferMatching(IItemHandler from, net.minecraft.world.Container to,
                                             RoutingOrderData.RouteEntry entry, boolean except) {
            for (int slot = 0; slot < from.getSlots(); slot++) {
                ItemStack source = from.getStackInSlot(slot);
                if (source.isEmpty() || (!except && !matchesAny(source, entry)) || (except && matchesAny(source, entry))) {
                    continue;
                }
                ItemStack extracted = from.extractItem(slot, source.getCount(), true);
                ItemStack remaining = insertIntoContainer(to, extracted);
                int moved = extracted.getCount() - remaining.getCount();
                if (moved > 0) {
                    from.extractItem(slot, moved, false);
                }
            }
        }

        private static void transferRatio(net.minecraft.world.Container from, IItemHandler to,
                                          RoutingOrderData.RouteEntry entry) {
            for (ItemStack filter : entry.filters()) {
                if (filter.isEmpty() || filter.getCount() <= 0) {
                    continue;
                }
                int available = countMatching(from, filter, entry);
                int amount = available / filter.getCount();
                if (amount > 0) {
                    moveMatchingContainerToHandler(from, to, filter, amount, entry);
                }
            }
        }

        private static void transferRatio(IItemHandler from, net.minecraft.world.Container to,
                                          RoutingOrderData.RouteEntry entry) {
            for (ItemStack filter : entry.filters()) {
                if (filter.isEmpty() || filter.getCount() <= 0) {
                    continue;
                }
                int available = countMatching(from, filter, entry);
                int amount = available / filter.getCount();
                if (amount > 0) {
                    moveMatchingHandlerToContainer(from, to, filter, amount, entry);
                }
            }
        }

        private static boolean matchesAny(ItemStack stack, RoutingOrderData.RouteEntry entry) {
            return entry.filters().stream().anyMatch(filter -> matchesFilter(stack, filter, entry));
        }

        private static void moveMatchingContainerToHandler(net.minecraft.world.Container from, IItemHandler to,
                                                           ItemStack filter, int amount,
                                                           RoutingOrderData.RouteEntry entry) {
            int remaining = amount;
            for (int slot = 0; slot < from.getContainerSize() && remaining > 0; slot++) {
                ItemStack source = from.getItem(slot);
                if (!matchesFilter(source, filter, entry)) {
                    continue;
                }
                ItemStack moving = source.copyWithCount(Math.min(remaining, source.getCount()));
                ItemStack rejected = insertIntoHandler(to, moving);
                int moved = moving.getCount() - rejected.getCount();
                if (moved > 0) {
                    source.shrink(moved);
                    from.setItem(slot, source);
                    remaining -= moved;
                }
            }
            from.setChanged();
        }

        private static void moveMatchingHandlerToContainer(IItemHandler from, net.minecraft.world.Container to,
                                                           ItemStack filter, int amount,
                                                           RoutingOrderData.RouteEntry entry) {
            int remaining = amount;
            for (int slot = 0; slot < from.getSlots() && remaining > 0; slot++) {
                ItemStack source = from.getStackInSlot(slot);
                if (!matchesFilter(source, filter, entry)) {
                    continue;
                }
                ItemStack extracted = from.extractItem(slot, Math.min(remaining, source.getCount()), true);
                ItemStack rejected = insertIntoContainer(to, extracted);
                int moved = extracted.getCount() - rejected.getCount();
                if (moved > 0) {
                    from.extractItem(slot, moved, false);
                    remaining -= moved;
                }
            }
        }

        private static ItemStack insertIntoContainer(net.minecraft.world.Container container, ItemStack stack) {
            ItemStack remaining = stack.copy();
            for (int slot = 0; slot < container.getContainerSize() && !remaining.isEmpty(); slot++) {
                ItemStack current = container.getItem(slot);
                if (current.isEmpty()) {
                    int moved = Math.min(remaining.getCount(), remaining.getMaxStackSize());
                    ItemStack placed = remaining.copy();
                    placed.setCount(moved);
                    container.setItem(slot, placed);
                    remaining.shrink(moved);
                } else if (ItemStack.isSameItemSameTags(current, remaining) && current.getCount() < current.getMaxStackSize()) {
                    int moved = Math.min(remaining.getCount(), current.getMaxStackSize() - current.getCount());
                    current.grow(moved);
                    remaining.shrink(moved);
                    container.setItem(slot, current);
                }
            }
            container.setChanged();
            return remaining;
        }

        private static void depositExact(net.minecraft.world.Container from, IItemHandler to,
                                         RoutingOrderData.RouteEntry entry) {
            for (ItemStack filter : entry.filters()) {
                int amount = filter.getCount();
                if (filter.isEmpty() || amount <= 0) {
                    continue;
                }
                ItemStack candidate = findContainerCandidate(from, filter, amount, entry);
                if (!candidate.isEmpty() && handlerInsertCapacity(to, candidate) >= amount) {
                    moveExactContainerToHandler(from, to, candidate, amount);
                }
            }
        }

        private static void withdrawExact(IItemHandler from, net.minecraft.world.Container to,
                                          RoutingOrderData.RouteEntry entry) {
            for (ItemStack filter : entry.filters()) {
                int amount = filter.getCount();
                if (filter.isEmpty() || amount <= 0) {
                    continue;
                }
                ItemStack candidate = findHandlerCandidate(from, filter, amount, entry);
                if (!candidate.isEmpty() && containerInsertCapacity(to, candidate) >= amount) {
                    moveExactHandlerToContainer(from, to, candidate, amount);
                }
            }
        }

        private static void fillTargetMinimum(net.minecraft.world.Container from, IItemHandler to,
                                              RoutingOrderData.RouteEntry entry) {
            for (ItemStack filter : entry.filters()) {
                if (filter.isEmpty()) {
                    continue;
                }
                int missing = filter.getCount() - countMatching(to, filter, entry);
                if (missing <= 0) {
                    continue;
                }
                ItemStack candidate = findContainerCandidate(from, filter, missing, entry);
                if (!candidate.isEmpty() && handlerInsertCapacity(to, candidate) >= missing) {
                    moveExactContainerToHandler(from, to, candidate, missing);
                }
            }
        }

        private static void fillCourierMinimum(IItemHandler from, net.minecraft.world.Container to,
                                               RoutingOrderData.RouteEntry entry) {
            for (ItemStack filter : entry.filters()) {
                if (filter.isEmpty()) {
                    continue;
                }
                int missing = filter.getCount() - countMatching(to, filter, entry);
                if (missing <= 0) {
                    continue;
                }
                ItemStack candidate = findHandlerCandidate(from, filter, missing, entry);
                if (!candidate.isEmpty() && containerInsertCapacity(to, candidate) >= missing) {
                    moveExactHandlerToContainer(from, to, candidate, missing);
                }
            }
        }

        private static ItemStack findContainerCandidate(net.minecraft.world.Container container, ItemStack filter,
                                                        int amount, RoutingOrderData.RouteEntry entry) {
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack candidate = container.getItem(slot);
                if (matchesFilter(candidate, filter, entry)
                        && countExact(container, candidate) >= amount) {
                    return candidate.copyWithCount(amount);
                }
            }
            return ItemStack.EMPTY;
        }

        private static ItemStack findHandlerCandidate(IItemHandler handler, ItemStack filter, int amount,
                                                      RoutingOrderData.RouteEntry entry) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack candidate = handler.getStackInSlot(slot);
                if (matchesFilter(candidate, filter, entry)
                        && countExtractableExact(handler, candidate, amount) >= amount) {
                    return candidate.copyWithCount(amount);
                }
            }
            return ItemStack.EMPTY;
        }

        private static int countMatching(IItemHandler handler, ItemStack filter,
                                         RoutingOrderData.RouteEntry entry) {
            int count = 0;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (matchesFilter(stack, filter, entry)) {
                    count += stack.getCount();
                }
            }
            return count;
        }

        private static int countMatching(net.minecraft.world.Container container, ItemStack filter,
                                         RoutingOrderData.RouteEntry entry) {
            int count = 0;
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (matchesFilter(stack, filter, entry)) {
                    count += stack.getCount();
                }
            }
            return count;
        }

        private static int countExact(net.minecraft.world.Container container, ItemStack filter) {
            int count = 0;
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (ItemStack.isSameItemSameTags(stack, filter)) {
                    count += stack.getCount();
                }
            }
            return count;
        }

        private static int countExtractableExact(IItemHandler handler, ItemStack filter, int limit) {
            int count = 0;
            for (int slot = 0; slot < handler.getSlots() && count < limit; slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (!ItemStack.isSameItemSameTags(stack, filter)) {
                    continue;
                }
                count += handler.extractItem(slot, limit - count, true).getCount();
            }
            return count;
        }

        private static int handlerInsertCapacity(IItemHandler handler, ItemStack stack) {
            ItemStack remaining = stack.copy();
            for (int slot = 0; slot < handler.getSlots() && !remaining.isEmpty(); slot++) {
                remaining = handler.insertItem(slot, remaining, true);
            }
            return stack.getCount() - remaining.getCount();
        }

        private static int containerInsertCapacity(net.minecraft.world.Container container, ItemStack stack) {
            int capacity = 0;
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack current = container.getItem(slot);
                if (current.isEmpty()) {
                    capacity += Math.min(stack.getMaxStackSize(), container.getMaxStackSize());
                } else if (ItemStack.isSameItemSameTags(current, stack)) {
                    capacity += Math.max(0, Math.min(current.getMaxStackSize(), container.getMaxStackSize()) - current.getCount());
                }
                if (capacity >= stack.getCount()) {
                    return capacity;
                }
            }
            return capacity;
        }

        private static void moveExactContainerToHandler(net.minecraft.world.Container from, IItemHandler to,
                                                        ItemStack filter, int amount) {
            int remaining = amount;
            for (int slot = 0; slot < from.getContainerSize() && remaining > 0; slot++) {
                ItemStack source = from.getItem(slot);
                if (!ItemStack.isSameItemSameTags(source, filter)) {
                    continue;
                }
                int requested = Math.min(remaining, source.getCount());
                ItemStack moving = source.copyWithCount(requested);
                ItemStack rejected = insertIntoHandler(to, moving);
                int moved = requested - rejected.getCount();
                if (moved > 0) {
                    source.shrink(moved);
                    from.setItem(slot, source);
                    remaining -= moved;
                }
            }
            from.setChanged();
        }

        private static void moveExactHandlerToContainer(IItemHandler from, net.minecraft.world.Container to,
                                                        ItemStack filter, int amount) {
            int remaining = amount;
            for (int slot = 0; slot < from.getSlots() && remaining > 0; slot++) {
                ItemStack source = from.getStackInSlot(slot);
                if (!ItemStack.isSameItemSameTags(source, filter)) {
                    continue;
                }
                ItemStack extracted = from.extractItem(slot, remaining, false);
                if (extracted.isEmpty()) {
                    continue;
                }
                ItemStack rejected = insertIntoContainer(to, extracted);
                int moved = extracted.getCount() - rejected.getCount();
                remaining -= moved;
                if (!rejected.isEmpty()) {
                    for (int restoreSlot = 0; restoreSlot < from.getSlots() && !rejected.isEmpty(); restoreSlot++) {
                        rejected = from.insertItem(restoreSlot, rejected, false);
                    }
                }
            }
        }

        private static boolean matchesFilter(ItemStack stack, ItemStack filter,
                                             RoutingOrderData.RouteEntry entry) {
            if (stack.isEmpty() || filter.isEmpty() || stack.getItem() != filter.getItem()) {
                return false;
            }
            if (!entry.ignoreDamage() && stack.getDamageValue() != filter.getDamageValue()) {
                return false;
            }
            if (entry.ignoreTag()) {
                return true;
            }
            CompoundTag stackTag = comparableTag(stack, entry.ignoreDamage());
            CompoundTag filterTag = comparableTag(filter, entry.ignoreDamage());
            return stackTag == null ? filterTag == null : stackTag.equals(filterTag);
        }

        private static CompoundTag comparableTag(ItemStack stack, boolean ignoreDamage) {
            CompoundTag tag = stack.getTag();
            if (tag == null) {
                return null;
            }
            CompoundTag copy = tag.copy();
            if (ignoreDamage) {
                copy.remove("Damage");
            }
            return copy.isEmpty() ? null : copy;
        }
    }

    private static class MoveToCommandGoal extends Goal {
        private final CourierNpcEntity courier;
        private final double speedModifier;
        private final double stopDistanceSq;
        private BlockPos target;

        private MoveToCommandGoal(CourierNpcEntity courier, double speedModifier, double stopDistance) {
            this.courier = courier;
            this.speedModifier = speedModifier;
            this.stopDistanceSq = stopDistance * stopDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.courier.getCurrentCommand() != NpcCommandType.MOVE) {
                return false;
            }
            this.target = this.courier.getCommandTarget();
            return !BlockPos.ZERO.equals(this.target) && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public boolean canContinueToUse() {
            return this.courier.getCurrentCommand() == NpcCommandType.MOVE
                    && this.target != null
                    && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public void tick() {
            this.courier.getLookControl().setLookAt(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
            this.courier.getNavigation().moveTo(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D, this.courier.playerWalkNavigationSpeed());
        }

        @Override
        public void stop() {
            if (this.courier.getCurrentCommand() == NpcCommandType.MOVE && this.target != null && distanceToTargetSq() <= this.stopDistanceSq) {
                this.courier.clearCommand();
            }
            this.target = null;
            this.courier.getNavigation().stop();
        }

        private double distanceToTargetSq() {
            return this.courier.distanceToSqr(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
        }
    }
}
