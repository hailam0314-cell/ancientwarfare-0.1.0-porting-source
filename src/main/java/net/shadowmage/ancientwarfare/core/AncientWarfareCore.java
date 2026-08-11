package net.shadowmage.ancientwarfare.core;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.forge.AWCoreNetwork;
import net.shadowmage.ancientwarfare.core.forge.ForgeCoreRegistries;
import net.shadowmage.ancientwarfare.core.forge.ForgeChunkLoader;
import net.shadowmage.ancientwarfare.core.forge.ForgeMenuOpener;
import org.slf4j.Logger;

@Mod(AncientWarfareCore.MOD_ID)
public class AncientWarfareCore {
    public static final String MOD_ID = "ancientwarfare";
    public static final Logger LOG = LogUtils.getLogger();

    public AncientWarfareCore() {
        AWCorePlatform.setMenuOpener(new ForgeMenuOpener());
        AWCorePlatform.setChunkLoader(new ForgeChunkLoader());
        AWCoreNetwork.register();
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ForgeCoreRegistries.register(modBus);
        LOG.info("Ancient Warfare 2 1.20.1 port loaded");
    }
}

