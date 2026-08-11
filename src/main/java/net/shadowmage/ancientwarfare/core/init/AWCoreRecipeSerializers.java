package net.shadowmage.ancientwarfare.core.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.crafting.OrderCopyingRecipe;

public final class AWCoreRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> REGISTER = DeferredRegister.create(Registries.RECIPE_SERIALIZER, AncientWarfareCore.MOD_ID);

    public static final RegistryObject<RecipeSerializer<OrderCopyingRecipe>> ORDER_COPYING = REGISTER.register(
            "order_copying",
            () -> new SimpleCraftingRecipeSerializer<>(OrderCopyingRecipe::new));

    private AWCoreRecipeSerializers() {}
}
