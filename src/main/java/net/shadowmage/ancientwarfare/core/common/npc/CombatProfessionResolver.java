package net.shadowmage.ancientwarfare.core.common.npc;

import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.shadowmage.ancientwarfare.core.item.CommandBatonItem;
import net.shadowmage.ancientwarfare.core.item.HammerItem;

public final class CombatProfessionResolver {
    private CombatProfessionResolver() {}

    public static String subtypeFor(ItemStack mainHand, ItemStack offHand) {
        return professionFor(mainHand, offHand).subtype();
    }

    public static Profession professionFor(ItemStack mainHand, ItemStack offHand) {
        if (isRangedWeapon(mainHand)) {
            return Profession.ARCHER;
        }
        if (isCommandBaton(mainHand)) {
            return Profession.COMMANDER;
        }
        if (isMedicTool(mainHand)) {
            return Profession.MEDIC;
        }
        if (isEngineerTool(mainHand)) {
            return Profession.ENGINEER;
        }
        return Profession.SOLDIER;
    }

    private static boolean isRangedWeapon(ItemStack stack) {
        return stack != null && (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem);
    }

    private static boolean isCommandBaton(ItemStack stack) {
        return stack != null && stack.getItem() instanceof CommandBatonItem;
    }

    private static boolean isMedicTool(ItemStack stack) {
        return stack != null && stack.is(Items.GLASS_BOTTLE);
    }

    private static boolean isEngineerTool(ItemStack stack) {
        return stack != null && stack.getItem() instanceof HammerItem;
    }

    public enum Profession {
        SOLDIER(NpcDefinitionRegistry.SOLDIER),
        ARCHER(NpcDefinitionRegistry.ARCHER),
        COMMANDER(NpcDefinitionRegistry.COMMANDER),
        MEDIC(NpcDefinitionRegistry.MEDIC),
        ENGINEER(NpcDefinitionRegistry.ENGINEER);

        private final String subtype;

        Profession(String subtype) {
            this.subtype = subtype;
        }

        public String subtype() {
            return subtype;
        }
    }
}
