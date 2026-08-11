package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.menu.WarehouseStorageMenu;

public class WarehouseStorageScreen extends AbstractContainerScreen<WarehouseStorageMenu> {
    private static final int TEXT_COLOR = 0xFFFFFF;

    public WarehouseStorageScreen(WarehouseStorageMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 128 + menu.getStorageRows() * 18;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 20 + menu.getStorageRows() * 18;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        LegacyGuiStyle.background(graphics, leftPos, topPos, imageWidth, imageHeight);
        LegacyGuiStyle.slots(graphics, leftPos, topPos, 8, 18, 9, menu.getStorageRows());
        LegacyGuiStyle.slots(graphics, leftPos, topPos, 8, 32 + menu.getStorageRows() * 18, 9, 3);
        LegacyGuiStyle.slots(graphics, leftPos, topPos, 8, 90 + menu.getStorageRows() * 18, 9, 1);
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

}
