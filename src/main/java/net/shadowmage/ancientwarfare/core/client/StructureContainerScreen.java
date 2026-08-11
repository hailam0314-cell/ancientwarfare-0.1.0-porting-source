package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.StructureContainerMenu;

public class StructureContainerScreen extends AbstractContainerScreen<StructureContainerMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT_COLOR = 0xFFFFFF;

    public StructureContainerScreen(StructureContainerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 128 + menu.getContainerRows() * 18;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 20 + menu.getContainerRows() * 18;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFC6C6C6);
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, Math.min(imageHeight, 256));
        drawSlotGrid(graphics, 8, 18, 9, menu.getContainerRows());
        drawSlotGrid(graphics, 8, 32 + menu.getContainerRows() * 18, 9, 3);
        drawSlotGrid(graphics, 8, 90 + menu.getContainerRows() * 18, 9, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 8, TEXT_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, TEXT_COLOR, false);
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
