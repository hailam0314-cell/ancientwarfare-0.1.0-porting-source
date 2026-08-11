package net.shadowmage.ancientwarfare.core.client;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.common.npc.TradeOrderData;
import net.shadowmage.ancientwarfare.core.menu.TradeOrderMenu;

/** Modern dark trade-order editor. */
public class TradeOrderScreen extends AbstractContainerScreen<TradeOrderMenu> {
    private static final int PANEL_WIDTH = 256;
    private static final int PANEL_HEIGHT = 240;
    private static final int LIST_X = 7;
    private static final int LIST_Y = 28;
    private static final int LIST_WIDTH = 242;
    private static final int LIST_HEIGHT = 120;
    private static final int CARD_HEIGHT = 60;
    private static final int CARD_GAP = 3;
    private static final int SLOT = 18;
    private static final int PLAYER_X = 47;
    private static final int PLAYER_Y = 156;
    private static final int TEXT = 0xFFF3F3F3;
    private static final int MUTED = 0xFFB8B8B8;
    private static final int GREEN = 0xFFB9E58A;
    private int pressedButton = -1;
    private int scrollPixels;
    private int mode;

    public TradeOrderScreen(TradeOrderMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = PANEL_WIDTH;
        imageHeight = PANEL_HEIGHT;
        titleLabelX = 10000;
        titleLabelY = 10000;
        inventoryLabelX = 10000;
        inventoryLabelY = 10000;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawPanel(graphics);
        drawTabs(graphics, mouseX, mouseY);
        if (mode == 0) {
            drawTrades(graphics, mouseX, mouseY);
        } else {
            graphics.drawCenteredString(font,
                    Component.literal(mode == 1 ? "Route data is not ported" : "Restock data is not ported"),
                    leftPos + PANEL_WIDTH / 2, topPos + LIST_Y + 52, MUTED);
        }
        drawPlayerInventory(graphics);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void drawPanel(GuiGraphics graphics) {
        graphics.fill(leftPos, topPos, leftPos + PANEL_WIDTH, topPos + PANEL_HEIGHT, 0xFF171717);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + PANEL_WIDTH - 1, topPos + PANEL_HEIGHT - 1, 0xFF474747);
        graphics.fill(leftPos + 3, topPos + 3, leftPos + PANEL_WIDTH - 3, topPos + PANEL_HEIGHT - 3, 0xFF292929);
        graphics.fill(leftPos + LIST_X, topPos + LIST_Y, leftPos + LIST_X + LIST_WIDTH, topPos + LIST_Y + LIST_HEIGHT, 0xFF121212);
        graphics.fill(leftPos + 5, topPos + 7, leftPos + PANEL_WIDTH - 5, topPos + 24, 0xFF202020);
        graphics.fill(leftPos + PLAYER_X - 5, topPos + PLAYER_Y - 5, leftPos + PLAYER_X + 167, topPos + PLAYER_Y + 77, 0xFF1A1A1A);
    }

    private void drawTabs(GuiGraphics graphics, int mouseX, int mouseY) {
        drawButton(graphics, 8, 9, 75, 13, Component.translatable("guistrings.npc.trade.trade"), mode == 0, mouseX, mouseY);
        drawButton(graphics, 90, 9, 75, 13, Component.literal("Route"), mode == 1, mouseX, mouseY);
        drawButton(graphics, 172, 9, 75, 13, Component.literal("Restock"), mode == 2, mouseX, mouseY);
    }

    private void drawTrades(GuiGraphics graphics, int mouseX, int mouseY) {
        List<TradeOrderData.TradeEntry> trades = menu.getTrades();
        int max = maxScroll(trades.size());
        scrollPixels = Math.min(scrollPixels, max);
        graphics.enableScissor(leftPos + LIST_X, topPos + LIST_Y, leftPos + LIST_X + LIST_WIDTH, topPos + LIST_Y + LIST_HEIGHT);
        for (int index = 0; index < trades.size(); index++) {
            int y = LIST_Y + index * (CARD_HEIGHT + CARD_GAP) - scrollPixels;
            if (y + CARD_HEIGHT < LIST_Y || y > LIST_Y + LIST_HEIGHT) continue;
            drawTrade(graphics, trades.get(index), index, y, mouseX, mouseY);
        }
        int addY = LIST_Y + trades.size() * (CARD_HEIGHT + CARD_GAP);
        if (addY < LIST_Y + LIST_HEIGHT && addY + 13 > LIST_Y) {
            drawButton(graphics, LIST_X + 4, addY, 118, 13,
                    Component.translatable("guistrings.npc.trade.add"), pressedButton == TradeOrderMenu.BUTTON_ADD_TRADE, mouseX, mouseY);
        }
        graphics.disableScissor();
    }

    private void drawTrade(GuiGraphics graphics, TradeOrderData.TradeEntry trade, int index, int y, int mouseX, int mouseY) {
        int cardX = LIST_X + 2;
        int cardW = LIST_WIDTH - 6;
        graphics.fill(leftPos + cardX, topPos + y, leftPos + cardX + cardW, topPos + y + CARD_HEIGHT, 0xFF303030);
        graphics.fill(leftPos + cardX, topPos + y, leftPos + cardX + 3, topPos + y + CARD_HEIGHT, 0xFF6F8B54);
        drawGrid(graphics, cardX + 7, y + 3, trade.inputs());
        drawCenteredFitted(graphics, Component.literal("->"), cardX + 61, y + 24, 10, 14, GREEN);
        drawGrid(graphics, cardX + 76, y + 3, trade.outputs());
        drawButton(graphics, cardX + 143, y + 4, 73, 13, Component.translatable("guistrings.npc.trade_order.move_up"), pressedButton == TradeOrderMenu.moveUpButton(index), mouseX, mouseY);
        drawButton(graphics, cardX + 143, y + 23, 73, 13, Component.translatable("guistrings.npc.trade_order.remove"), pressedButton == TradeOrderMenu.removeButton(index), mouseX, mouseY);
        drawButton(graphics, cardX + 143, y + 42, 73, 13, Component.translatable("guistrings.npc.trade_order.move_down"), pressedButton == TradeOrderMenu.moveDownButton(index), mouseX, mouseY);
    }

    private void drawGrid(GuiGraphics graphics, int x, int y, List<ItemStack> stacks) {
        for (int slot = 0; slot < TradeOrderData.TRADE_GRID_SIZE; slot++) {
            int sx = x + (slot % 3) * SLOT;
            int sy = y + (slot / 3) * SLOT;
            drawSlot(graphics, sx, sy);
            ItemStack stack = stacks.get(slot);
            if (!stack.isEmpty()) {
                graphics.renderFakeItem(stack, leftPos + sx + 1, topPos + sy + 1);
                graphics.renderItemDecorations(font, stack, leftPos + sx + 1, topPos + sy + 1);
            }
        }
    }

    private void drawPlayerInventory(GuiGraphics graphics) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) drawSlot(graphics, PLAYER_X + col * SLOT, PLAYER_Y + row * SLOT);
        for (int col = 0; col < 9; col++) drawSlot(graphics, PLAYER_X + col * SLOT, PLAYER_Y + 58);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(leftPos + x - 1, topPos + y - 1, leftPos + x + 18, topPos + y + 18, 0xFF101010);
        graphics.fill(leftPos + x, topPos + y, leftPos + x + 17, topPos + y + 17, 0xFF595959);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int width, int height, Component label, boolean pressed, int mouseX, int mouseY) {
        boolean hovered = inBounds(mouseX - leftPos, mouseY - topPos, x, y, width, height);
        int fill = pressed ? 0xFF66834D : hovered ? 0xFF526B42 : 0xFF474747;
        graphics.fill(leftPos + x, topPos + y, leftPos + x + width, topPos + y + height, 0xFF111111);
        graphics.fill(leftPos + x + 1, topPos + y + 1, leftPos + x + width - 1, topPos + y + height - 1, fill);
        drawCenteredFitted(graphics, label, x + 2, y + 1, width - 4, height - 2, TEXT);
    }

    private void drawCenteredFitted(GuiGraphics graphics, Component text, int x, int y, int width, int height, int color) {
        int textWidth = font.width(text);
        float scale = textWidth <= width ? 1.0F : (float) width / textWidth;
        int scaledWidth = Math.round(textWidth * scale);
        int scaledHeight = Math.round(font.lineHeight * scale);
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + x + (width - scaledWidth) / 2.0F, topPos + y + (height - scaledHeight) / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    private int maxScroll(int size) {
        return Math.max(0, size * (CARD_HEIGHT + CARD_GAP) - CARD_GAP - LIST_HEIGHT);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int clicked = getButtonAt(mouseX, mouseY);
            if (clicked <= -10) {
                mode = -clicked - 10;
                scrollPixels = 0;
                pressedButton = -1;
                return true;
            }
            if (clicked >= 0) {
                pressedButton = clicked;
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, clicked);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (inBounds(mouseX - leftPos, mouseY - topPos, LIST_X, LIST_Y, LIST_WIDTH, LIST_HEIGHT)) {
            scrollPixels = Math.max(0, Math.min(maxScroll(menu.getTrades().size()), scrollPixels - (int) Math.signum(delta) * 18));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        pressedButton = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private int getButtonAt(double mouseX, double mouseY) {
        int x = (int) mouseX - leftPos;
        int y = (int) mouseY - topPos;
        if (inBounds(x, y, 8, 9, 75, 13)) return -10;
        if (inBounds(x, y, 90, 9, 75, 13)) return -11;
        if (inBounds(x, y, 172, 9, 75, 13)) return -12;
        if (mode != 0 || !inBounds(x, y, LIST_X, LIST_Y, LIST_WIDTH, LIST_HEIGHT)) return -1;
        List<TradeOrderData.TradeEntry> trades = menu.getTrades();
        for (int index = 0; index < trades.size(); index++) {
            int entryY = LIST_Y + index * (CARD_HEIGHT + CARD_GAP) - scrollPixels;
            if (entryY + CARD_HEIGHT < LIST_Y || entryY > LIST_Y + LIST_HEIGHT) continue;
            int cardX = LIST_X + 2;
            int slot = slotAt(x, y, cardX + 7, entryY + 3);
            if (slot >= 0) return TradeOrderMenu.inputSlotButton(index, slot);
            slot = slotAt(x, y, cardX + 76, entryY + 3);
            if (slot >= 0) return TradeOrderMenu.outputSlotButton(index, slot);
            if (inBounds(x, y, cardX + 143, entryY + 4, 73, 13)) return TradeOrderMenu.moveUpButton(index);
            if (inBounds(x, y, cardX + 143, entryY + 23, 73, 13)) return TradeOrderMenu.removeButton(index);
            if (inBounds(x, y, cardX + 143, entryY + 42, 73, 13)) return TradeOrderMenu.moveDownButton(index);
        }
        int addY = LIST_Y + trades.size() * (CARD_HEIGHT + CARD_GAP) - scrollPixels;
        if (inBounds(x, y, LIST_X + 4, addY, 118, 13)) return TradeOrderMenu.BUTTON_ADD_TRADE;
        return -1;
    }

    private int slotAt(int x, int y, int slotX, int slotY) {
        for (int slot = 0; slot < TradeOrderData.TRADE_GRID_SIZE; slot++) {
            int sx = slotX + (slot % 3) * SLOT;
            int sy = slotY + (slot / 3) * SLOT;
            if (inBounds(x, y, sx, sy, 18, 18)) return slot;
        }
        return -1;
    }

    private static boolean inBounds(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }
}
