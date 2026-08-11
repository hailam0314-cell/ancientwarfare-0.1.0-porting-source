package net.shadowmage.ancientwarfare.core.common.npc;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.shadowmage.ancientwarfare.core.item.HammerItem;
import net.shadowmage.ancientwarfare.core.item.QuillItem;

public final class WorkerProfessionResolver {
    private WorkerProfessionResolver() {}

    public static NpcWorkType workTypeFor(ItemStack stack) {
        return professionFor(stack).workType();
    }

    public static String subtypeFor(ItemStack stack) {
        return professionFor(stack).subtype();
    }

    public static Profession professionFor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Profession.NONE;
        }
        if (stack.getItem() instanceof PickaxeItem) {
            return Profession.MINER;
        }
        if (stack.getItem() instanceof HoeItem) {
            return Profession.FARMER;
        }
        if (stack.getItem() instanceof AxeItem) {
            return Profession.LUMBERJACK;
        }
        if (stack.getItem() instanceof QuillItem) {
            return Profession.RESEARCHER;
        }
        if (stack.getItem() instanceof HammerItem) {
            return Profession.CRAFTSMAN;
        }
        return Profession.NONE;
    }

    public enum Profession {
        NONE("worker", NpcWorkType.NONE),
        MINER(NpcDefinitionRegistry.MINER, NpcWorkType.MINING),
        FARMER(NpcDefinitionRegistry.FARMER, NpcWorkType.FARMING),
        LUMBERJACK(NpcDefinitionRegistry.LUMBERJACK, NpcWorkType.FORESTRY),
        RESEARCHER(NpcDefinitionRegistry.RESEARCHER, NpcWorkType.RESEARCH),
        CRAFTSMAN(NpcDefinitionRegistry.CRAFTSMAN, NpcWorkType.CRAFTING);

        private final String subtype;
        private final NpcWorkType workType;

        Profession(String subtype, NpcWorkType workType) {
            this.subtype = subtype;
            this.workType = workType;
        }

        public String subtype() {
            return subtype;
        }

        public NpcWorkType workType() {
            return workType;
        }
    }
}
