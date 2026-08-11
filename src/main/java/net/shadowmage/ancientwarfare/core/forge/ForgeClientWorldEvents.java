package net.shadowmage.ancientwarfare.core.forge;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import org.lwjgl.glfw.GLFW;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.client.BardMusicPlaybackManager;
import net.shadowmage.ancientwarfare.core.entity.BallistaMobileEntity;
import net.shadowmage.ancientwarfare.core.entity.BatteringRamEntity;
import net.shadowmage.ancientwarfare.core.entity.BallistaTurretStandEntity;
import net.shadowmage.ancientwarfare.core.entity.ChestPushcartEntity;
import net.shadowmage.ancientwarfare.core.entity.CatapultMobileEntity;
import net.shadowmage.ancientwarfare.core.entity.CatapultTurretStandEntity;
import net.shadowmage.ancientwarfare.core.entity.CannonMobileEntity;
import net.shadowmage.ancientwarfare.core.entity.CannonTurretStandEntity;
import net.shadowmage.ancientwarfare.core.entity.HwachaEntity;
import net.shadowmage.ancientwarfare.core.entity.PlayerOwnedNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.TrebuchetFixedEntity;
import net.shadowmage.ancientwarfare.core.entity.TrebuchetTurretEntity;
import net.shadowmage.ancientwarfare.core.common.worksite.BoundedArea;
import net.shadowmage.ancientwarfare.core.item.CommandBatonItem;
import net.shadowmage.ancientwarfare.core.tile.AnimalFarmBlockEntity;

@Mod.EventBusSubscriber(modid = AncientWarfareCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ForgeClientWorldEvents {
    private static final int CHUNK_RENDER_RADIUS = 4;
    private static boolean ballistaFireWasDown;

    private ForgeClientWorldEvents() {}

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            BardMusicPlaybackManager.clientTick();
            handleVehicleInput();
        }
    }
    private static void handleVehicleInput() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) {
            return;
        }
        Entity vehicle = minecraft.player.getVehicle();
        if (!(vehicle instanceof ChestPushcartEntity cart)) {
            return;
        }
        long window = minecraft.getWindow().getWindow();
        float forward = 0.0F;
        float turn = 0.0F;
        if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_W)) {
            forward += 1.0F;
        }
        if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_S)) {
            forward -= 1.0F;
        }
        if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_A)) {
            turn += 1.0F;
        }
        if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_D)) {
            turn -= 1.0F;
        }
        if (vehicle instanceof BallistaTurretStandEntity) {
            if (forward != 0.0F || turn != 0.0F) {
                AWCoreNetwork.sendAdjustBallistaTurret(forward, -turn * 2.0F);
            }
        } else if (vehicle instanceof CatapultTurretStandEntity catapultStand) {
            if (forward != 0.0F || turn != 0.0F) {
                AWCoreNetwork.sendVehicleInput(forward, -turn);
                if (forward != 0.0F && minecraft.player != null) {
                    int nextPercent = Math.max(0, Math.min(30, Math.round(catapultStand.getVelocityBonus() * 100.0F + forward)));
                    minecraft.player.displayClientMessage(Component.translatable("guistrings.vehicle.catapult_velocity_bonus", nextPercent), true);
                }
            }
        } else if (vehicle instanceof CannonMobileEntity cartCannon) {
            cartCannon.setVehicleInput(forward, turn);
            AWCoreNetwork.sendVehicleInput(forward, turn);
        } else if (vehicle instanceof CannonTurretStandEntity) {
            if (forward != 0.0F || turn != 0.0F) {
                AWCoreNetwork.sendVehicleInput(forward, -turn);
            }
        } else if (vehicle instanceof TrebuchetTurretEntity turretTrebuchet) {
            if (forward != 0.0F || turn != 0.0F) {
                AWCoreNetwork.sendVehicleInput(forward, turn);
                if (forward != 0.0F && minecraft.player != null) {
                    int nextPercent = Math.max(0, Math.min(30, Math.round(turretTrebuchet.getVelocityBonus() * 100.0F + forward)));
                    minecraft.player.displayClientMessage(Component.translatable("guistrings.vehicle.catapult_velocity_bonus", nextPercent), true);
                }
            }
        } else if (vehicle instanceof TrebuchetFixedEntity fixedTrebuchet) {
            if (forward != 0.0F) {
                AWCoreNetwork.sendVehicleInput(forward, 0.0F);
                if (minecraft.player != null) {
                    int nextPercent = Math.max(0, Math.min(30, Math.round(fixedTrebuchet.getVelocityBonus() * 100.0F + forward)));
                    minecraft.player.displayClientMessage(Component.translatable("guistrings.vehicle.catapult_velocity_bonus", nextPercent), true);
                }
            }
        } else {
            cart.setVehicleInput(forward, turn);
            AWCoreNetwork.sendVehicleInput(forward, turn);
        }

        if (vehicle instanceof CatapultMobileEntity && !(vehicle instanceof CatapultTurretStandEntity) && !(vehicle instanceof TrebuchetFixedEntity)) {
            float yawDelta = 0.0F;
            float velocityDelta = 0.0F;
            CatapultMobileEntity catapult = (CatapultMobileEntity) vehicle;
            if (!catapult.hasFixedTurret() && ForgeClientInputEvents.BALLISTA_LEFT.isDown()) {
                yawDelta -= 1.5F;
            }
            if (!catapult.hasFixedTurret() && ForgeClientInputEvents.BALLISTA_RIGHT.isDown()) {
                yawDelta += 1.5F;
            }
            if (ForgeClientInputEvents.BALLISTA_UP.isDown()) {
                velocityDelta += 1.0F;
            }
            if (ForgeClientInputEvents.BALLISTA_DOWN.isDown()) {
                velocityDelta -= 1.0F;
            }
            if (yawDelta != 0.0F || velocityDelta != 0.0F) {
                AWCoreNetwork.sendAdjustBallistaTurret(velocityDelta, yawDelta);
                if (velocityDelta != 0.0F && minecraft.player != null) {
                    int nextPercent = Math.max(0, Math.min(30, Math.round(catapult.getVelocityBonus() * 100.0F + velocityDelta)));
                    minecraft.player.displayClientMessage(Component.translatable("guistrings.vehicle.catapult_velocity_bonus", nextPercent), true);
                }
            }
            boolean fireDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_SPACE);
            if (fireDown && !ballistaFireWasDown) {
                AWCoreNetwork.sendFireBallista();
            }
            ballistaFireWasDown = fireDown;
        } else if (vehicle instanceof CatapultTurretStandEntity) {
            boolean fireDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_SPACE);
            if (fireDown && !ballistaFireWasDown) {
                AWCoreNetwork.sendFireBallista();
            }
            ballistaFireWasDown = fireDown;
        } else if (vehicle instanceof CannonTurretStandEntity) {
            boolean fireDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_SPACE);
            if (fireDown && !ballistaFireWasDown) {
                AWCoreNetwork.sendFireBallista();
            }
            ballistaFireWasDown = fireDown;
        } else if (vehicle instanceof TrebuchetFixedEntity) {
            boolean fireDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_SPACE);
            if (fireDown && !ballistaFireWasDown) {
                AWCoreNetwork.sendFireBallista();
            }
            ballistaFireWasDown = fireDown;
        } else if (vehicle instanceof HwachaEntity) {
            boolean fireDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_SPACE);
            if (fireDown) {
                AWCoreNetwork.sendFireBallista();
            }
            ballistaFireWasDown = fireDown;
        } else if (vehicle instanceof BatteringRamEntity) {
            boolean fireDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_SPACE);
            if (fireDown && !ballistaFireWasDown) {
                AWCoreNetwork.sendFireBallista();
            }
            ballistaFireWasDown = fireDown;
        }

        if (vehicle instanceof CannonMobileEntity) {
            float pitchDelta = 0.0F;
            if (ForgeClientInputEvents.BALLISTA_UP.isDown()) {
                pitchDelta += 1.0F;
            }
            if (ForgeClientInputEvents.BALLISTA_DOWN.isDown()) {
                pitchDelta -= 1.0F;
            }
            if (pitchDelta != 0.0F) {
                AWCoreNetwork.sendAdjustBallistaTurret(pitchDelta, 0.0F);
            }
        } else if (vehicle instanceof BallistaMobileEntity) {
            float pitchDelta = 0.0F;
            float yawDelta = 0.0F;
            if (!(vehicle instanceof BallistaTurretStandEntity) && ForgeClientInputEvents.BALLISTA_UP.isDown()) {
                pitchDelta += 1.0F;
            }
            if (!(vehicle instanceof BallistaTurretStandEntity) && ForgeClientInputEvents.BALLISTA_DOWN.isDown()) {
                pitchDelta -= 1.0F;
            }
            if (!(vehicle instanceof BallistaTurretStandEntity) && ForgeClientInputEvents.BALLISTA_LEFT.isDown()) {
                yawDelta -= 1.5F;
            }
            if (!(vehicle instanceof BallistaTurretStandEntity) && ForgeClientInputEvents.BALLISTA_RIGHT.isDown()) {
                yawDelta += 1.5F;
            }
            if (pitchDelta != 0.0F || yawDelta != 0.0F) {
                AWCoreNetwork.sendAdjustBallistaTurret(pitchDelta, yawDelta);
            }
            boolean fireDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_SPACE);
            if (fireDown && !ballistaFireWasDown) {
                AWCoreNetwork.sendFireBallista();
            }
            ballistaFireWasDown = fireDown;
        } else if (!(vehicle instanceof CatapultMobileEntity) && !(vehicle instanceof CannonTurretStandEntity)) {
            ballistaFireWasDown = false;
        }
    }

    @SubscribeEvent
    public static void renderWorkBounds(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.lines());

        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        int centerChunkX = minecraft.player.blockPosition().getX() >> 4;
        int centerChunkZ = minecraft.player.blockPosition().getZ() >> 4;
        for (int chunkX = centerChunkX - CHUNK_RENDER_RADIUS; chunkX <= centerChunkX + CHUNK_RENDER_RADIUS; chunkX++) {
            for (int chunkZ = centerChunkZ - CHUNK_RENDER_RADIUS; chunkZ <= centerChunkZ + CHUNK_RENDER_RADIUS; chunkZ++) {
                if (!minecraft.level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }
                LevelChunk chunk = minecraft.level.getChunk(chunkX, chunkZ);
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof BoundedArea area) {
                        renderBounds(poseStack, consumer, area);
                    }
                }
            }
        }
        renderSelectedNpcBoxes(poseStack, consumer, minecraft);
        poseStack.popPose();
        bufferSource.endBatch(RenderType.lines());
    }

    private static void renderSelectedNpcBoxes(PoseStack poseStack, VertexConsumer consumer, Minecraft minecraft) {
        if (!(minecraft.player.getMainHandItem().getItem() instanceof CommandBatonItem)
                && !(minecraft.player.getOffhandItem().getItem() instanceof CommandBatonItem)) {
            return;
        }
        var baton = minecraft.player.getMainHandItem().getItem() instanceof CommandBatonItem
                ? minecraft.player.getMainHandItem() : minecraft.player.getOffhandItem();
        AABB search = minecraft.player.getBoundingBox().inflate(128.0D);
        for (PlayerOwnedNpcEntity npc : minecraft.level.getEntitiesOfClass(PlayerOwnedNpcEntity.class, search,
                entity -> entity.isAlive() && entity.getOwner().map(owner -> owner.equals(minecraft.player.getUUID())).orElse(true)
                        && CommandBatonItem.selectsNpc(baton, entity.getUUID()))) {
            AABB box = npc.getBoundingBox().inflate(0.06D);
            LevelRenderer.renderLineBox(poseStack, consumer, box, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static void renderBounds(PoseStack poseStack, VertexConsumer consumer, BoundedArea area) {
        BlockPos min = area.getBoundsMin();
        BlockPos max = area.getBoundsMax();
        double maxY = max.getY() + (area instanceof AnimalFarmBlockEntity ? 3.0D : 1.0D);
        AABB bounds = new AABB(
                min.getX(), min.getY(), min.getZ(),
                max.getX() + 1.0D, maxY, max.getZ() + 1.0D);
        LevelRenderer.renderLineBox(poseStack, consumer, bounds, 1.0F, 1.0F, 1.0F, 0.9F);
    }
}


