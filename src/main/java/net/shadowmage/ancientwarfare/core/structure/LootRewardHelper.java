package net.shadowmage.ancientwarfare.core.structure;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.shadowmage.ancientwarfare.core.item.ResearchNoteItem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class LootRewardHelper {
    private static final int RESEARCH_REROLL_ATTEMPTS = 32;
    private static final long REROLL_SEED_STEP = 0x9E3779B97F4A7C15L;

    private LootRewardHelper() {}

    public static List<ItemStack> getLootWithoutDuplicateResearch(
            LootTable table, LootParams params, long seed, Set<String> seenResearch) {
        List<ItemStack> lastResult = List.of();
        for (int attempt = 0; attempt < RESEARCH_REROLL_ATTEMPTS; attempt++) {
            List<ItemStack> candidate = table.getRandomItems(params, seed + REROLL_SEED_STEP * attempt);
            Set<String> candidateResearch = collectResearchIds(candidate);
            if (!containsDuplicateResearch(candidate, candidateResearch)
                    && candidateResearch.stream().noneMatch(seenResearch::contains)) {
                seenResearch.addAll(candidateResearch);
                return candidate;
            }
            lastResult = candidate;
        }

        List<ItemStack> filtered = new ArrayList<>();
        for (ItemStack stack : lastResult) {
            String researchId = researchId(stack);
            if (researchId == null || seenResearch.add(researchId)) {
                filtered.add(stack);
            }
        }
        return filtered;
    }

    private static Set<String> collectResearchIds(List<ItemStack> stacks) {
        Set<String> ids = new HashSet<>();
        for (ItemStack stack : stacks) {
            String researchId = researchId(stack);
            if (researchId != null) {
                ids.add(researchId);
            }
        }
        return ids;
    }

    private static boolean containsDuplicateResearch(List<ItemStack> stacks, Set<String> uniqueIds) {
        int researchCount = 0;
        for (ItemStack stack : stacks) {
            if (researchId(stack) != null) {
                researchCount++;
            }
        }
        return researchCount != uniqueIds.size();
    }

    private static String researchId(ItemStack stack) {
        if (!(stack.getItem() instanceof ResearchNoteItem)) {
            return null;
        }
        String researchId = ResearchNoteItem.getResearchId(stack);
        if (researchId != null) {
            return researchId;
        }
        return stack.hasTag() && stack.getTag().contains(ResearchNoteItem.RESEARCH_NAME_TAG)
                ? stack.getTag().getString(ResearchNoteItem.RESEARCH_NAME_TAG)
                : null;
    }
}
