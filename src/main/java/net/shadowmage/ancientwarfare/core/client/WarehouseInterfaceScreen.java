package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.forge.AWCoreNetwork;
import net.shadowmage.ancientwarfare.core.menu.WarehouseInterfaceMenu;

public class WarehouseInterfaceScreen extends AbstractContainerScreen<WarehouseInterfaceMenu> {
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int FILTER_X = 8;
    private static final int FILTER_Y = 18;
    private static final int FILTERS_PER_PAGE = 3;
    private int page;

    public WarehouseInterfaceScreen(WarehouseInterfaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 238;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 150;
    }

    @Override
    protected void init() {
        super.init();
    }

    private void clickQuantity(int id) {
        int visibleOffset = id - WarehouseInterfaceMenu.QUANTITY_BUTTON_BASE;
        int row = visibleOffset / 2;
        int action = visibleOffset % 2;
        int actualId = WarehouseInterfaceMenu.QUANTITY_BUTTON_BASE + (page * FILTERS_PER_PAGE + row) * 2 + action;
        menu.previewQuantityButton(actualId);
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, actualId);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int localX = (int) mouseX - leftPos;
        int localY = (int) mouseY - topPos;
        if (button == 0 || button == 1) {
            for (int row = 0; row < FILTERS_PER_PAGE; row++) {
                int y = FILTER_Y + row * 18 + 1;
                int base = WarehouseInterfaceMenu.QUANTITY_BUTTON_BASE + (page * FILTERS_PER_PAGE + row) * 2;
                if (inside(localX, localY, 72, y, 18, 14)) { clickQuantity(base); return true; }
                if (inside(localX, localY, 136, y, 18, 14)) { clickQuantity(base + 1); return true; }
            }
            if (button == 0 && inside(localX, localY, 112, 76, 24, 16)) { page = Math.max(0, page - 1); return true; }
            if (button == 0 && inside(localX, localY, 140, 76, 24, 16)) { page = Math.min(getPageCount() - 1, page + 1); return true; }
        }
        int index = getFilterIndex(mouseX, mouseY);
        if (index >= 0) {
            ItemStack carried = menu.getCarried();
            ItemStack filter = button == 1 ? ItemStack.EMPTY : carried.copy();
            if (!filter.isEmpty()) {
                filter.setCount(1);
            }
            menu.previewFilterItem(index, filter);
            AWCoreNetwork.sendSetWarehouseInterfaceFilter(menu.getPos(), index, filter);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int getFilterIndex(double mouseX, double mouseY) {
        int localX = (int) mouseX - leftPos;
        int localY = (int) mouseY - topPos;
        for (int row = 0; row < FILTERS_PER_PAGE; row++) {
            int y = FILTER_Y + row * 18;
            if (localX >= FILTER_X && localX < FILTER_X + 18 && localY >= y && localY < y + 18) {
                int index = page * FILTERS_PER_PAGE + row;
                return index < WarehouseInterfaceMenu.FILTER_COUNT ? index : -1;
            }
        }
        return -1;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        LegacyGuiStyle.background(graphics, leftPos, topPos, imageWidth, imageHeight);
        drawSlotGrid(graphics, FILTER_X, FILTER_Y, 1, FILTERS_PER_PAGE, 0, 18);
        for (int row = 0; row < FILTERS_PER_PAGE; row++) {
            int y = FILTER_Y + row * 18 + 1;
            LegacyGuiStyle.buttonWithText(graphics, font, leftPos, topPos, 72, y, 18, 14, Component.literal("-"), mouseX, mouseY);
            LegacyGuiStyle.buttonWithText(graphics, font, leftPos, topPos, 136, y, 18, 14, Component.literal("+"), mouseX, mouseY);
        }
        LegacyGuiStyle.buttonWithText(graphics, font, leftPos, topPos, 112, 76, 24, 16, Component.literal("<"), mouseX, mouseY);
        LegacyGuiStyle.buttonWithText(graphics, font, leftPos, topPos, 140, 76, 24, 16, Component.literal(">"), mouseX, mouseY);
        graphics.hLine(leftPos + 4, leftPos + imageWidth - 5, topPos + 96, 0xFF404040);
        drawSlotGrid(graphics, 106, 102, 3, 3, 18, 18);
        drawSlotGrid(graphics, 8, 162, 9, 3, 18, 18);
        drawSlotGrid(graphics, 8, 220, 9, 1, 18, 18);
        for (int row = 0; row < FILTERS_PER_PAGE; row++) {
            int index = page * FILTERS_PER_PAGE + row;
            if (index >= WarehouseInterfaceMenu.FILTER_COUNT) {
                continue;
            }
            ItemStack stack = menu.getFilterItem(index);
            if (!stack.isEmpty()) {
                graphics.renderItem(stack, leftPos + FILTER_X + 1, topPos + FILTER_Y + row * 18 + 1);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, Component.translatable("guistrings.automation.filters"), 8, 8, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.automation.input_output"), 8, 122, TEXT_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, 8, 150, TEXT_COLOR, false);
        for (int row = 0; row < FILTERS_PER_PAGE; row++) {
            int index = page * FILTERS_PER_PAGE + row;
            if (index >= WarehouseInterfaceMenu.FILTER_COUNT) {
                continue;
            }
            String quantity = Integer.toString(menu.getFilterQuantity(index));
            graphics.drawString(font, quantity, 113 - font.width(quantity) / 2, FILTER_Y + row * 18 + 4, TEXT_COLOR, false);
        }
        graphics.drawString(font, Component.literal((page + 1) + "/" + getPageCount()), 94, 80, TEXT_COLOR, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void drawSlotGrid(GuiGraphics graphics, int x, int y, int columns, int rows, int xStep, int yStep) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                LegacyGuiStyle.slot(graphics, leftPos, topPos, x + col * xStep, y + row * yStep);
            }
        }
    }

    private static boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private int getPageCount() {
        return Math.max(1, (WarehouseInterfaceMenu.FILTER_COUNT + FILTERS_PER_PAGE - 1) / FILTERS_PER_PAGE);
    }
}
