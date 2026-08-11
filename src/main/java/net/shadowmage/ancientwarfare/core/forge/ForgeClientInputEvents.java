package net.shadowmage.ancientwarfare.core.forge;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;

@Mod.EventBusSubscriber(modid = AncientWarfareCore.MOD_ID, value = Dist.CLIENT)
public final class ForgeClientInputEvents {
    public static final KeyMapping BALLISTA_LEFT = new KeyMapping("key.ancientwarfare.ballista_left", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.ancientwarfare");
    public static final KeyMapping BALLISTA_RIGHT = new KeyMapping("key.ancientwarfare.ballista_right", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.ancientwarfare");
    public static final KeyMapping BALLISTA_UP = new KeyMapping("key.ancientwarfare.ballista_up", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.ancientwarfare");
    public static final KeyMapping BALLISTA_DOWN = new KeyMapping("key.ancientwarfare.ballista_down", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F, "key.categories.ancientwarfare");

    private static final KeyMapping ADD_WORK_ORDER_POINT = new KeyMapping(
            "key.ancientwarfare.add_work_order_point",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            "key.categories.ancientwarfare");

    private ForgeClientInputEvents() {}

    @Mod.EventBusSubscriber(modid = AncientWarfareCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        private ModBus() {}

        @SubscribeEvent
        public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(ADD_WORK_ORDER_POINT);
            event.register(BALLISTA_LEFT);
            event.register(BALLISTA_RIGHT);
            event.register(BALLISTA_UP);
            event.register(BALLISTA_DOWN);
        }
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) {
            return;
        }
        while (ADD_WORK_ORDER_POINT.consumeClick()) {
            if (!isHoldingOrder(minecraft.player.getMainHandItem()) && !isHoldingOrder(minecraft.player.getOffhandItem())) {
                continue;
            }
            if (minecraft.hitResult instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK) {
                AWCoreNetwork.sendAddWorkOrderPoint(blockHit.getBlockPos(), blockHit.getDirection());
            }
        }
    }

    private static boolean isHoldingOrder(ItemStack stack) {
        return AWCoreRegistryAccess.is(stack, AWCoreIds.WORK_ORDER)
                || AWCoreRegistryAccess.is(stack, AWCoreIds.ROUTING_ORDER)
                || AWCoreRegistryAccess.is(stack, AWCoreIds.UPKEEP_ORDER)
                || AWCoreRegistryAccess.is(stack, AWCoreIds.COMBAT_ORDER);
    }
}
