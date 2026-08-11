package net.shadowmage.ancientwarfare.core.common.platform;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.MenuProvider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;

public final class AWCorePlatform {
    private static PlatformMenuOpener menuOpener = new NoopMenuOpener();
    private static PlatformChunkLoader chunkLoader = new NoopChunkLoader();

    private AWCorePlatform() {}

    public static void setMenuOpener(PlatformMenuOpener opener) {
        menuOpener = opener == null ? new NoopMenuOpener() : opener;
    }


    public static void setChunkLoader(PlatformChunkLoader loader) {
        chunkLoader = loader == null ? new NoopChunkLoader() : loader;
    }
    public static void openMenu(Player player, MenuProvider provider) {
        openMenu(player, provider, buffer -> {});
    }

    public static void openMenu(Player player, MenuProvider provider, Consumer<FriendlyByteBuf> extraDataWriter) {
        menuOpener.openMenu(player, provider, extraDataWriter);
    }

    public static void openBlockMenu(Player player, MenuProvider provider, BlockPos pos) {
        menuOpener.openBlockMenu(player, provider, pos);
    }


    public static boolean setChunkForced(ServerLevel level, BlockPos owner, ChunkPos chunk, boolean forced, boolean ticking) {
        return chunkLoader.setForced(level, owner, chunk, forced, ticking);
    }
    private static final class NoopChunkLoader implements PlatformChunkLoader {
        @Override
        public boolean setForced(ServerLevel level, BlockPos owner, ChunkPos chunk, boolean forced, boolean ticking) {
            return false;
        }
    }

    private static final class NoopMenuOpener implements PlatformMenuOpener {
        @Override
        public void openMenu(Player player, MenuProvider provider, Consumer<FriendlyByteBuf> extraDataWriter) {}

        @Override
        public void openBlockMenu(Player player, MenuProvider provider, BlockPos pos) {}
    }
}


