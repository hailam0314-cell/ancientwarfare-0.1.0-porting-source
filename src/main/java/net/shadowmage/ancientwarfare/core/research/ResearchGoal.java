package net.shadowmage.ancientwarfare.core.research;

import java.util.List;
import java.util.Set;

import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.common.research.ResearchResource;

public record ResearchGoal(String id, String displayName, int time, Set<String> dependencies, List<ResearchResource> resourceRequirements) {
    public boolean canResearch(Set<String> completedResearch) {
        return completedResearch.containsAll(dependencies) && !completedResearch.contains(id);
    }

    public List<ItemStack> resources() {
        return resourceRequirements.stream()
                .map(ResearchResource::toStack)
                .filter(stack -> !stack.isEmpty())
                .toList();
    }
}