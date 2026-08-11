package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.forge.AWCoreNetwork;
import net.shadowmage.ancientwarfare.core.menu.WarehouseControlMenu;

public class WarehouseControlScreen extends AbstractContainerScreen<WarehouseControlMenu> {
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int DISPLAY_X = 8;
    private static final int DISPLAY_Y = 50;
    private static final int DISPLAY_WIDTH = WarehouseControlMenu.DISPLAY_COLUMNS * 18;
    private static final int DISPLAY_HEIGHT = WarehouseControlMenu.DISPLAY_ROWS * 18;
    private static final int SCROLLBAR_X = 158;
    private static final int SCROLLBAR_Y = DISPLAY_Y;
    private static final int SCROLLBAR_WIDTH = 8;
    private static final int SCROLLBAR_HEIGHT = DISPLAY_HEIGHT;
    private EditBox searchBox;
    private boolean draggingScrollbar;

    public WarehouseControlScreen(WarehouseControlMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 240;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 132;
    }

    @Override
    protected void init() {
        super.init();
        searchBox = new EditBox(font, leftPos + 8, topPos + 31, 160, 16, Component.translatable("guistrings.automation.search"));
        searchBox.setResponder(value -> {
            menu.setSearch(value);
            AWCoreNetwork.sendSetWarehouseSearch(value);
        });
        addRenderableWidget(searchBox);
    }

    private void clickButton(int id) {
        menu.clickMenuButton(null, id);
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private Component sortMessage() {
        return Component.translatable("guistrings.automation.sort_type", Component.translatable("guistrings.automation.sort." + menu.getSortType().name().toLowerCase(java.util.Locale.ROOT)));
    }

    private Component orderMessage() {
        return Component.translatable(menu.isDescending() ? "guistrings.automation.descending_short" : "guistrings.automation.ascending_short");
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        LegacyGuiStyle.background(graphics, leftPos, topPos, imageWidth, imageHeight);
        LegacyGuiStyle.buttonWithText(graphics, font, leftPos, topPos, 8, 8, 106, 20, sortMessage(), mouseX, mouseY);
        LegacyGuiStyle.buttonWithText(graphics, font, leftPos, topPos, 120, 8, 48, 20, orderMessage(), mouseX, mouseY);
        LegacyGuiStyle.buttonWithText(graphics, font, leftPos, topPos, 8, 218, 58, 18, Component.translatable("guistrings.automation.bounds"), mouseX, mouseY);
        graphics.hLine(leftPos + 4, leftPos + imageWidth - 5, topPos + 48, 0xFF404040);
        LegacyGuiStyle.slots(graphics, leftPos, topPos, DISPLAY_X, DISPLAY_Y, WarehouseControlMenu.DISPLAY_COLUMNS, WarehouseControlMenu.DISPLAY_ROWS);
        drawScrollbar(graphics);
        LegacyGuiStyle.slots(graphics, leftPos, topPos, 8, 144, 9, 3);
        LegacyGuiStyle.slots(graphics, leftPos, topPos, 8, 202, 9, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, playerInventoryTitle, 8, 132, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.warehouse.storage", menu.getCurrentStored(), menu.getMaxStorage()), 72, 222, 0xFF3333, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int[] displayCounts = hideDisplayCounts();
        super.render(graphics, mouseX, mouseY, partialTick);
        restoreDisplayCounts(displayCounts);
        renderScaledDisplayCounts(graphics);
        renderTooltip(graphics, mouseX, mouseY);
    }

    /** Suppress vanilla's fixed-size count text for the warehouse display slots for this frame. */
    private int[] hideDisplayCounts() {
        int[] counts = new int[WarehouseControlMenu.DISPLAY_SLOT_COUNT];
        for (int index = 0; index < counts.length; index++) {
            ItemStack stack = menu.getSlot(index).getItem();
            counts[index] = stack.isEmpty() ? 0 : stack.getCount();
            if (!stack.isEmpty() && counts[index] > 1) {
                stack.setCount(1);
            }
        }
        return counts;
    }

    private void restoreDisplayCounts(int[] counts) {
        for (int index = 0; index < counts.length; index++) {
            ItemStack stack = menu.getSlot(index).getItem();
            if (!stack.isEmpty() && counts[index] > 0) {
                stack.setCount(counts[index]);
            }
        }
    }

    private void renderScaledDisplayCounts(GuiGraphics graphics) {
        for (int index = 0; index < WarehouseControlMenu.DISPLAY_SLOT_COUNT; index++) {
            ItemStack stack = menu.getSlot(index).getItem();
            if (stack.isEmpty() || stack.getCount() <= 1) {
                continue;
            }
            int column = index % WarehouseControlMenu.DISPLAY_COLUMNS;
            int row = index / WarehouseControlMenu.DISPLAY_COLUMNS;
            drawScaledCount(graphics, stack, leftPos + 8 + column * 18, topPos + 50 + row * 18);
        }
    }

    private void drawScaledCount(GuiGraphics graphics, ItemStack stack, int x, int y) {
        String count = Integer.toString(stack.getCount());
        int textWidth = font.width(count);
        float scale = Math.min(1.0F, 16.0F / Math.max(1, textWidth));

        graphics.pose().pushPose();
        graphics.pose().translate(x + 16.0F, y + 16.0F, 400.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, count, -textWidth, -font.lineHeight + 1, 0xFFFFFFFF, true);
        graphics.pose().popPose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= leftPos + DISPLAY_X && mouseX < leftPos + SCROLLBAR_X + SCROLLBAR_WIDTH && mouseY >= topPos + DISPLAY_Y && mouseY < topPos + DISPLAY_Y + DISPLAY_HEIGHT) {
            clickButton(delta > 0 ? WarehouseControlMenu.SCROLL_UP_BUTTON : WarehouseControlMenu.SCROLL_DOWN_BUTTON);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (inBounds(mouseX, mouseY, leftPos + 8, topPos + 8, 106, 20)) { clickButton(WarehouseControlMenu.SORT_BUTTON); return true; }
            if (inBounds(mouseX, mouseY, leftPos + 120, topPos + 8, 48, 20)) { clickButton(WarehouseControlMenu.ORDER_BUTTON); return true; }
            if (inBounds(mouseX, mouseY, leftPos + 8, topPos + 218, 58, 18)) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WarehouseControlMenu.BOUNDS_BUTTON); return true; }
        }
        if (button == 0 && inBounds(mouseX, mouseY, leftPos + SCROLLBAR_X, topPos + SCROLLBAR_Y, SCROLLBAR_WIDTH, SCROLLBAR_HEIGHT)) {
            draggingScrollbar = true;
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar) {
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox != null && searchBox.isFocused() && keyCode != 256) {
            return searchBox.keyPressed(keyCode, scanCode, modifiers) || searchBox.canConsumeInput();
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (searchBox != null && searchBox.isFocused()) {
            return searchBox.charTyped(codePoint, modifiers);
        }
        return super.charTyped(codePoint, modifiers);
    }

    private void drawScrollbar(GuiGraphics graphics) {
        drawQuarteredTexture(graphics, SCROLLBAR_X, SCROLLBAR_Y, SCROLLBAR_WIDTH, SCROLLBAR_HEIGHT, 80, 120, 40, 128);
        int thumbHeight = thumbHeight();
        int thumbY = topPos + SCROLLBAR_Y;
        int max = menu.getMaxScrollOffset();
        if (max > 0) {
            thumbY += (int) (((double) (SCROLLBAR_HEIGHT - thumbHeight) * menu.getScrollOffset()) / max);
        }
        drawQuarteredTexture(graphics, SCROLLBAR_X + 1, thumbY - topPos, 6, thumbHeight, 120, 120, 32, 128);
    }

    private int thumbHeight() {
        int totalRows = Math.max(WarehouseControlMenu.DISPLAY_ROWS, (menu.getMatchedItemCount() + WarehouseControlMenu.DISPLAY_COLUMNS - 1) / WarehouseControlMenu.DISPLAY_COLUMNS);
        return Math.max(10, (SCROLLBAR_HEIGHT - 2) * WarehouseControlMenu.DISPLAY_ROWS / totalRows);
    }

    private void scrollToMouse(double mouseY) {
        int max = menu.getMaxScrollOffset();
        if (max <= 0) {
            clickButton(WarehouseControlMenu.SCROLL_TO_ROW_BASE);
            return;
        }
        int thumbHeight = thumbHeight();
        double trackY = mouseY - (topPos + SCROLLBAR_Y) - thumbHeight / 2.0D;
        double trackHeight = SCROLLBAR_HEIGHT - thumbHeight;
        int rows = (int) Math.round((trackY / trackHeight) * (max / (double) WarehouseControlMenu.DISPLAY_COLUMNS));
        clickButton(WarehouseControlMenu.SCROLL_TO_ROW_BASE + Math.max(0, rows));
    }

    private void drawQuarteredTexture(GuiGraphics graphics, int x, int y, int width, int height, int u, int v, int texWidth, int texHeight) {
        int leftWidth = width / 2;
        int rightWidth = width - leftWidth;
        int topHeight = height / 2;
        int bottomHeight = height - topHeight;
        int texLeftWidth = texWidth / 2;
        int texRightWidth = texWidth - texLeftWidth;
        int texTopHeight = texHeight / 2;
        int texBottomHeight = texHeight - texTopHeight;
        graphics.blit(LegacyGuiStyle.WIDGETS, leftPos + x, topPos + y, leftWidth, topHeight, u, v, texLeftWidth, texTopHeight, 256, 256);
        graphics.blit(LegacyGuiStyle.WIDGETS, leftPos + x + leftWidth, topPos + y, rightWidth, topHeight, u + texWidth - texRightWidth, v, texRightWidth, texTopHeight, 256, 256);
        graphics.blit(LegacyGuiStyle.WIDGETS, leftPos + x, topPos + y + topHeight, leftWidth, bottomHeight, u, v + texHeight - texBottomHeight, texLeftWidth, texBottomHeight, 256, 256);
        graphics.blit(LegacyGuiStyle.WIDGETS, leftPos + x + leftWidth, topPos + y + topHeight, rightWidth, bottomHeight, u + texWidth - texRightWidth, v + texHeight - texBottomHeight, texRightWidth, texBottomHeight, 256, 256);
    }

    private static boolean inBounds(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
