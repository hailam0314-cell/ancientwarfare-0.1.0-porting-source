package net.shadowmage.ancientwarfare.core.forge;

import net.minecraftforge.eventbus.api.IEventBus;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlocks;
import net.shadowmage.ancientwarfare.core.init.AWCoreCreativeTabs;
import net.shadowmage.ancientwarfare.core.init.AWCoreEntityTypes;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.init.AWCoreMenuTypes;
import net.shadowmage.ancientwarfare.core.init.AWCoreRecipeSerializers;

public final class ForgeCoreRegistries {
    private ForgeCoreRegistries() {}

    public static void register(IEventBus modBus) {
        AWCoreItems.REGISTER.register(modBus);
        AWCoreBlocks.REGISTER.register(modBus);
        AWCoreBlockEntities.REGISTER.register(modBus);
        AWCoreEntityTypes.REGISTER.register(modBus);
        AWCoreCreativeTabs.REGISTER.register(modBus);
        AWCoreMenuTypes.REGISTER.register(modBus);
        AWCoreRecipeSerializers.REGISTER.register(modBus);
    }
}
