package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.menu.WarehouseCraftingStationMenu;

public class WarehouseCraftingStationScreen extends AbstractContainerScreen<WarehouseCraftingStationMenu> {
    private static final int TEXT_COLOR = 0xFFFFFF;

    public WarehouseCraftingStationScreen(WarehouseCraftingStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 92;
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        LegacyGuiStyle.background(graphics, leftPos, topPos, imageWidth, imageHeight);
        LegacyGuiStyle.slot(graphics, leftPos, topPos, 8, 26);
        LegacyGuiStyle.slots(graphics, leftPos, topPos, 62, 8, 3, 3);
        LegacyGuiStyle.slot(graphics, leftPos, topPos, 134, 26);
        LegacyGuiStyle.slots(graphics, leftPos, topPos, 8, 66, 9, 1);
        LegacyGuiStyle.slots(graphics, leftPos, topPos, 8, 102, 9, 3);
        LegacyGuiStyle.slots(graphics, leftPos, topPos, 8, 160, 9, 1);
        LegacyGuiStyle.buttonWithText(graphics, font, leftPos, topPos, 124, 48, 44, 16,
                Component.translatable("guistrings.automation.sides"), mouseX, mouseY);
        graphics.hLine(leftPos + 119, leftPos + 130, topPos + 35, 0xFF404040);
        graphics.hLine(leftPos + 119, leftPos + 130, topPos + 36, 0xFFFFFFFF);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.automation.output"), 8, 56, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.automation.worksite_status",
                Component.literal("Crafting"), menu.getStoredEnergy(), menu.getMaxEnergy()), 28, 84, TEXT_COLOR, false);
        if (!menu.hasWarehouse()) {
            graphics.drawString(font, Component.translatable("guistrings.warehouse.missing_below"), 30, 62, 0xFF3333, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && inside(mouseX, mouseY, leftPos + 124, topPos + 48, 44, 16)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WarehouseCraftingStationMenu.SIDES_BUTTON);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

}
