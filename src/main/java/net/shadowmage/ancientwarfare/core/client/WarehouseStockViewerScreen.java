package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.forge.AWCoreNetwork;
import net.shadowmage.ancientwarfare.core.menu.WarehouseStockViewerMenu;

public class WarehouseStockViewerScreen extends AbstractContainerScreen<WarehouseStockViewerMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT_COLOR = 0xFFFFFF;

    public WarehouseStockViewerScreen(WarehouseStockViewerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 172;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 78;
    }

    @Override
    protected void init() {
        super.init();
        if (menu.isLinker()) {
            for (int row = 0; row < WarehouseStockViewerMenu.FILTER_COUNT; row++) {
                int filterIndex = row;
                int y = topPos + 20 + row * 14;
                addRenderableWidget(Button.builder(Component.literal(menu.getEquality(filterIndex)), button -> clickButton(WarehouseStockViewerMenu.EQUALITY_BUTTON_BASE + filterIndex))
                        .bounds(leftPos + 88, y, 28, 12)
                        .build());
                addRenderableWidget(Button.builder(Component.literal("-"), button -> clickButton(WarehouseStockViewerMenu.TARGET_BUTTON_BASE + filterIndex * 2))
                        .bounds(leftPos + 120, y, 16, 12)
                        .build());
                addRenderableWidget(Button.builder(Component.literal("+"), button -> clickButton(WarehouseStockViewerMenu.TARGET_BUTTON_BASE + filterIndex * 2 + 1))
                        .bounds(leftPos + 154, y, 16, 12)
                        .build());
            }
        }
    }

    private void clickButton(int id) {
        menu.previewButton(id);
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        rebuildWidgets();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = getFilterIndex(mouseX, mouseY);
        if (index >= 0) {
            ItemStack carried = menu.getCarried();
            ItemStack filter = button == 1 ? ItemStack.EMPTY : carried.copy();
            if (!filter.isEmpty()) {
                filter.setCount(1);
            }
            menu.previewFilterItem(index, filter);
            AWCoreNetwork.sendSetWarehouseStockFilter(menu.getPos(), index, filter);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int getFilterIndex(double mouseX, double mouseY) {
        int localX = (int) mouseX - leftPos;
        int localY = (int) mouseY - topPos;
        for (int row = 0; row < WarehouseStockViewerMenu.FILTER_COUNT; row++) {
            int y = 20 + row * 14;
            if (localX >= 8 && localX < 26 && localY >= y && localY < y + 18) {
                return row;
            }
        }
        return -1;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        for (int row = 0; row < WarehouseStockViewerMenu.FILTER_COUNT; row++) {
            graphics.blit(WIDGETS, leftPos + 7, topPos + 20 + row * 14 - 1, 152, 120, 18, 18);
            ItemStack stack = menu.getFilterItem(row);
            if (!stack.isEmpty()) {
                graphics.renderItem(stack, leftPos + 8, topPos + 20 + row * 14);
            }
        }
        drawSlotGrid(graphics, 8, 88, 9, 3);
        drawSlotGrid(graphics, 8, 146, 9, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT_COLOR, false);
        for (int row = 0; row < WarehouseStockViewerMenu.FILTER_COUNT; row++) {
            graphics.drawString(font, Integer.toString(menu.getQuantity(row)), 34, 24 + row * 14, TEXT_COLOR, false);
            if (menu.isLinker()) {
                String target = Integer.toString(menu.getTarget(row));
                graphics.drawString(font, target, 145 - font.width(target) / 2, 24 + row * 14, TEXT_COLOR, false);
            }
        }
        graphics.drawString(font, playerInventoryTitle, 8, 78, TEXT_COLOR, false);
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
