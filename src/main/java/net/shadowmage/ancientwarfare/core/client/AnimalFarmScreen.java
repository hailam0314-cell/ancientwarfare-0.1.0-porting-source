package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.AnimalFarmMenu;

public class AnimalFarmScreen extends AbstractContainerScreen<AnimalFarmMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT_COLOR = 0xFFFFFF;

    public AnimalFarmScreen(AnimalFarmMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 240;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 128;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("guistrings.automation.sides"), button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AnimalFarmMenu.SIDES_BUTTON))
                .bounds(leftPos + 8, topPos + 218, 52, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("guistrings.automation.bounds"), button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AnimalFarmMenu.BOUNDS_BUTTON))
                .bounds(leftPos + 66, topPos + 218, 60, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("guistrings.automation.control"), button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AnimalFarmMenu.CONTROL_BUTTON))
                .bounds(leftPos + 132, topPos + 218, 38, 20)
                .build());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFC6C6C6);
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, Math.min(imageHeight, 256));
        drawSlotGrid(graphics, 8, 18, 9, 3);
        drawSlotGrid(graphics, 8, 84, 3, 1);
        drawSlotGrid(graphics, 8, 114, 3, 1);
        drawSlotGrid(graphics, 80, 84, 5, 1);
        drawSlotGrid(graphics, 8, 140, 9, 3);
        drawSlotGrid(graphics, 8, 198, 9, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, Component.translatable("guistrings.automation.top"), 8, 8, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.automation.resources"), 8, 72, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.automation.tools"), 8, 102, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.automation.upgrades"), 80, 72, TEXT_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, 8, 128, TEXT_COLOR, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void drawSlotGrid(GuiGraphics graphics, int x, int y, int columns, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                graphics.blit(WIDGETS, leftPos + x + col * 18 - 1, topPos + y + row * 18 - 1, 152, 120, 18, 18);
            }
        }
    }
}
