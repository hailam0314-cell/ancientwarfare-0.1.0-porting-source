package net.shadowmage.ancientwarfare.core.item;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.menu.ResearchBookMenu;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.research.ResearchBookData;
import net.shadowmage.ancientwarfare.core.research.ResearchGoal;
import net.shadowmage.ancientwarfare.core.research.ResearchRegistry;

public class ResearchBookItem extends Item {
    public static final String RESEARCHER_NAME_TAG = ResearchBookData.RESEARCHER_NAME_TAG;
    public static final String CURRENT_RESEARCH_TAG = ResearchBookData.CURRENT_RESEARCH_TAG;
    public static final String CURRENT_PROGRESS_TAG = ResearchBookData.CURRENT_PROGRESS_TAG;
    public static final String COMPLETED_RESEARCH_TAG = ResearchBookData.COMPLETED_RESEARCH_TAG;
    public static final String QUEUED_RESEARCH_TAG = ResearchBookData.QUEUED_RESEARCH_TAG;
    private static final int MAX_RESEARCHER_NAME_LENGTH = ResearchBookData.MAX_RESEARCHER_NAME_LENGTH;

    public ResearchBookItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Nullable
    public static String getResearcherName(ItemStack stack) {
        return ResearchBookData.getResearcherName(stack);
    }

    public static List<String> getQueuedResearch(ItemStack stack) {
        return ResearchBookData.getQueuedResearch(stack);
    }

    public static boolean queueResearch(ItemStack stack, String id) {
        return ResearchBookData.queueResearch(stack, id);
    }



    public static boolean removeQueuedResearch(ItemStack stack, String id) {
        return ResearchBookData.removeQueuedResearch(stack, id);
    }
    @Nullable
    public static String peekNextQueuedResearch(ItemStack stack) {
        List<String> queued = getQueuedResearch(stack);
        return queued.isEmpty() ? null : queued.get(0);
    }
    public static boolean startNextQueuedResearch(ItemStack stack) {
        return ResearchBookData.startNextQueuedResearch(stack);
    }

    private static void setQueuedResearch(ItemStack stack, List<String> queued) {
        ResearchBookData.setQueuedResearch(stack, queued);
    }

    public static boolean hasResearcherName(ItemStack stack) {
        return ResearchBookData.hasResearcherName(stack);
    }

    @Nullable
    public static String getCurrentResearch(ItemStack stack) {
        return ResearchBookData.getCurrentResearch(stack);
    }

    public static int getCurrentProgress(ItemStack stack) {
        return ResearchBookData.getCurrentProgress(stack);
    }

    public static Set<String> getCompletedResearch(ItemStack stack) {
        return ResearchBookData.getCompletedResearch(stack);
    }

    public static void setCurrentResearch(ItemStack stack, String id) {
        ResearchBookData.setCurrentResearch(stack, id);
    }

    public static void addProgress(ItemStack stack, int amount) {
        ResearchBookData.addProgress(stack, amount);
    }

    public static void completeResearch(ItemStack stack, String id) {
        ResearchBookData.completeResearch(stack, id);
    }

    @Nullable
    public static ResearchGoal findNextResearch(ItemStack stack) {
        return ResearchBookData.findNextResearch(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (!hasResearcherName(stack) || player.isShiftKeyDown()) {
                ResearchBookData.setResearcherName(stack, player.getName().getString());
                player.displayClientMessage(Component.literal("Researcher set for book"), true);
            } else {
                AWCorePlatform.openMenu(player, new SimpleMenuProvider(
                        (containerId, inventory, openedPlayer) -> new ResearchBookMenu(containerId, inventory),
                        Component.literal("Research Book")));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String researcherName = getResearcherName(stack);
        if (researcherName == null) {
            tooltip.add(Component.literal("Researcher Name: No Researcher").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("Right-click to assign").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.literal("Researcher Name: " + researcherName).withStyle(ChatFormatting.GRAY));
            String current = getCurrentResearch(stack);
            if (current != null && ResearchRegistry.get(current) != null) {
                ResearchGoal goal = ResearchRegistry.get(current);
                tooltip.add(Component.literal("Current Research: " + goal.displayName() + " (" + getCurrentProgress(stack) + "/" + goal.time() + ")").withStyle(ChatFormatting.GRAY));
            }
            tooltip.add(Component.literal("Queued Research: " + getQueuedResearch(stack).size()).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("Completed Research: " + getCompletedResearch(stack).size()).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("Right-click to view").withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.literal("Shift right-click to reassign").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Nullable
    private static String sanitizeResearcherName(String rawName) {
        return ResearchBookData.sanitizeResearcherName(rawName);
    }

}