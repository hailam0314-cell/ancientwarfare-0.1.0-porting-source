package net.shadowmage.ancientwarfare.core.common.platform;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;

public interface PlatformMenuOpener {
    void openMenu(Player player, MenuProvider provider, Consumer<FriendlyByteBuf> extraDataWriter);

    void openBlockMenu(Player player, MenuProvider provider, BlockPos pos);
}