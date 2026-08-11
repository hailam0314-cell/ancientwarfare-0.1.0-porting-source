package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.EngineeringStationMenu;

public class EngineeringStationScreen extends AbstractContainerScreen<EngineeringStationMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT_COLOR = 0xFFFFFF;

    public EngineeringStationScreen(EngineeringStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 100;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        drawDecorativeSlot(graphics, 8, 26);
        drawDecorativeSlotGrid(graphics, 62, 8, 3, 3);
        drawDecorativeSlot(graphics, 134, 26);
        drawDecorativeSlotGrid(graphics, 8, 66, 9, 2);
        drawDecorativeSlotGrid(graphics, 8, 110, 9, 3);
        drawDecorativeSlotGrid(graphics, 8, 168, 9, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        String locked = menu.getLockedResearchName();
        if (!locked.isEmpty()) {
            graphics.drawString(font, Component.literal("Requires: " + locked), 8, 104, TEXT_COLOR, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void drawDecorativeSlotGrid(GuiGraphics graphics, int x, int y, int columns, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                drawDecorativeSlot(graphics, x + col * 18, y + row * 18);
            }
        }
    }

    private void drawDecorativeSlot(GuiGraphics graphics, int x, int y) {
        graphics.blit(WIDGETS, leftPos + x - 1, topPos + y - 1, 152, 120, 18, 18);
    }
}