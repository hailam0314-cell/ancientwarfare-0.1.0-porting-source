package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.AnimalFarmBoundsMenu;

public class AnimalFarmBoundsScreen extends AbstractContainerScreen<AnimalFarmBoundsMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final int TEXT_COLOR = 0xFFFFFF;

    public AnimalFarmBoundsScreen(AnimalFarmBoundsMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos + 22;
        int y = topPos + 16;
        addButton(x, y, 38, "north", AnimalFarmBoundsMenu.NORTH);
        addButton(x + 40, y, 38, "south", AnimalFarmBoundsMenu.SOUTH);
        addButton(x + 80, y, 38, "west", AnimalFarmBoundsMenu.WEST);
        addButton(x + 120, y, 38, "east", AnimalFarmBoundsMenu.EAST);
        addButton(x, y + 20, 38, "xsize_minus", AnimalFarmBoundsMenu.X_SIZE_MINUS);
        addButton(x + 40, y + 20, 38, "xsize_plus", AnimalFarmBoundsMenu.X_SIZE_PLUS);
        addButton(x + 80, y + 20, 38, "zsize_minus", AnimalFarmBoundsMenu.Z_SIZE_MINUS);
        addButton(x + 120, y + 20, 38, "zsize_plus", AnimalFarmBoundsMenu.Z_SIZE_PLUS);
    }

    private void addButton(int x, int y, int width, String key, int id) {
        addRenderableWidget(Button.builder(Component.translatable("guistrings.automation." + key), button -> {
                    menu.previewButton(id);
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
                })
                .bounds(x, y, width, 20)
                .build());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int minX = menu.getBoundsMin().getX();
        int minZ = menu.getBoundsMin().getZ();
        int maxX = menu.getBoundsMax().getX();
        int maxZ = menu.getBoundsMax().getZ();
        int width = Math.max(1, maxX - minX + 1);
        int depth = Math.max(1, maxZ - minZ + 1);
        int minPreviewX = Math.min(minX, menu.getWorksitePos().getX());
        int minPreviewZ = Math.min(minZ, menu.getWorksitePos().getZ());
        int maxPreviewX = Math.max(maxX, menu.getWorksitePos().getX());
        int maxPreviewZ = Math.max(maxZ, menu.getWorksitePos().getZ());
        int previewWidth = maxPreviewX - minPreviewX + 1;
        int previewDepth = maxPreviewZ - minPreviewZ + 1;
        int scale = Math.max(4, Math.min(18, 100 / Math.max(previewWidth, previewDepth)));
        int mapX = leftPos + 88 - previewWidth * scale / 2;
        int mapY = topPos + 100 - previewDepth * scale / 2;
        graphics.fill(mapX - 1, mapY - 1, mapX + previewWidth * scale + 1, mapY + previewDepth * scale + 1, 0xFF333333);
        graphics.fill(mapX, mapY, mapX + previewWidth * scale, mapY + previewDepth * scale, 0xFFBFBFBF);
        int rangeX = mapX + (minX - minPreviewX) * scale;
        int rangeY = mapY + (minZ - minPreviewZ) * scale;
        graphics.fill(rangeX, rangeY, rangeX + width * scale, rangeY + depth * scale, 0xFFFF0000);
        int worksiteX = mapX + (menu.getWorksitePos().getX() - minPreviewX) * scale;
        int worksiteY = mapY + (menu.getWorksitePos().getZ() - minPreviewZ) * scale;
        graphics.fill(worksiteX, worksiteY, worksiteX + scale, worksiteY + scale, 0xFF0000FF);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, Component.translatable("guistrings.automation.bounds_size", menu.getBoundsMax().getX() - menu.getBoundsMin().getX() + 1,
                menu.getBoundsMax().getZ() - menu.getBoundsMin().getZ() + 1), 8, 146, TEXT_COLOR, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}

