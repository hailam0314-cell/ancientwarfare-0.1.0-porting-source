package net.shadowmage.ancientwarfare.core.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.common.npc.FactionTradeListRegistry;
import net.shadowmage.ancientwarfare.core.menu.FactionTradeMenu;

import java.util.List;

public class FactionTradeScreen extends AbstractContainerScreen<FactionTradeMenu> {
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int VIEW_TOP = 24;
    private static final int VIEW_BOTTOM = 154;
    private static final int VIEW_HEIGHT = VIEW_BOTTOM - VIEW_TOP;
    private static final int ENTRY_HEIGHT = 38;
    private static final int SLOT = 18;
    private static final int SCROLLBAR_X = 247;
    private static final int PLAYER_INV_X = 47;
    private static final int PLAYER_INV_Y = 156;
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation BUTTONS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private int scrollPixels;
    private int pressedButton = -1;
    private boolean draggingScrollbar;

    public FactionTradeScreen(FactionTradeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 256;
        imageHeight = 240;
        inventoryLabelY = 999;
        titleLabelY = 999;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        graphics.drawString(font, title, leftPos + 8, topPos + 9, TEXT_COLOR, false);
        drawTrades(graphics);
        drawPlayerInventorySlots(graphics);
        drawScrollbar(graphics);
        graphics.hLine(leftPos + 2, leftPos + imageWidth - 13, topPos + VIEW_BOTTOM, 0xFF000000);
    }

    private void drawTrades(GuiGraphics graphics) {
        List<FactionTradeListRegistry.FactionTradeEntry> trades = menu.getTrades();
        scrollPixels = Math.min(scrollPixels, maxScrollPixels(trades.size()));
        graphics.enableScissor(leftPos + 2, topPos + VIEW_TOP, leftPos + SCROLLBAR_X - 1, topPos + VIEW_BOTTOM);
        for (int index = 0; index < trades.size(); index++) {
            int y = VIEW_TOP + 6 + index * ENTRY_HEIGHT - scrollPixels;
            if (y >= VIEW_BOTTOM) {
                break;
            }
            if (y + ENTRY_HEIGHT <= VIEW_TOP) {
                continue;
            }
            drawTrade(graphics, trades.get(index), index, y);
        }
        if (trades.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("guistrings.npc.trade.no_trades"), leftPos + 122, topPos + 74, TEXT_COLOR);
        }
        graphics.disableScissor();
    }

    private void drawTrade(GuiGraphics graphics, FactionTradeListRegistry.FactionTradeEntry trade, int index, int y) {
        drawStackRow(graphics, 8, y, trade.inputs());
        graphics.drawString(font, ">", leftPos + 73, topPos + y + 12, TEXT_COLOR, false);
        drawStackRow(graphics, 88, y, trade.outputs());
        drawButton(graphics, 180, y + 7, 56, 14, Component.translatable("guistrings.npc.trade.trade"), pressedButton == FactionTradeMenu.tradeButton(index));
        graphics.hLine(leftPos + 2, leftPos + imageWidth - 13, topPos + y + 34, 0xFF000000);
    }

    private void drawStackRow(GuiGraphics graphics, int x, int y, List<ItemStack> stacks) {
        for (int slot = 0; slot < Math.min(3, stacks.size()); slot++) {
            drawGhostSlot(graphics, x + slot * SLOT, y + 7, stacks.get(slot));
        }
    }

    private void drawGhostSlot(GuiGraphics graphics, int x, int y, ItemStack stack) {
        drawSlot(graphics, x, y);
        if (!stack.isEmpty()) {
            graphics.renderFakeItem(stack, leftPos + x + 1, topPos + y + 1);
            graphics.renderItemDecorations(font, stack, leftPos + x + 1, topPos + y + 1);
        }
    }

    private void drawPlayerInventorySlots(GuiGraphics graphics) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(graphics, PLAYER_INV_X + col * SLOT, PLAYER_INV_Y + row * SLOT);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(graphics, PLAYER_INV_X + col * SLOT, PLAYER_INV_Y + 58);
        }
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.blit(BUTTONS, leftPos + x - 1, topPos + y - 1, 152, 120, 18, 18, 256, 256);
    }

    private void drawScrollbar(GuiGraphics graphics) {
        drawQuarteredTexture(graphics, SCROLLBAR_X, VIEW_TOP, 8, VIEW_HEIGHT, 80, 120, 40, 128);
        int max = maxScrollPixels(menu.getTrades().size());
        int thumbHeight = thumbHeight(menu.getTrades().size());
        int thumbY = VIEW_TOP;
        if (max > 0) {
            thumbY += (int) (((double) (VIEW_HEIGHT - thumbHeight) * scrollPixels) / max);
        }
        drawQuarteredTexture(graphics, SCROLLBAR_X + 1, thumbY, 6, thumbHeight, 120, 120, 32, 128);
    }

    private void drawQuarteredTexture(GuiGraphics graphics, int x, int y, int width, int height, int u, int v, int texWidth, int texHeight) {
        graphics.blit(BUTTONS, leftPos + x, topPos + y, u, v, width, height, 256, 256);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int width, int height, Component label, boolean pressed) {
        graphics.blit(BUTTONS, leftPos + x, topPos + y, 0, pressed ? 0 : 40, Math.min(width, 256), Math.min(height, 20), 256, 256);
        graphics.fill(leftPos + x, topPos + y, leftPos + x + width, topPos + y + 1, 0xFF000000);
        graphics.fill(leftPos + x, topPos + y + height - 1, leftPos + x + width, topPos + y + height, 0xFF000000);
        graphics.fill(leftPos + x, topPos + y, leftPos + x + 1, topPos + y + height, 0xFF000000);
        graphics.fill(leftPos + x + width - 1, topPos + y, leftPos + x + width, topPos + y + height, 0xFF000000);
        graphics.drawCenteredString(font, label, leftPos + x + width / 2, topPos + y + 4, TEXT_COLOR);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && inBounds(mouseX, mouseY, leftPos + SCROLLBAR_X, topPos + VIEW_TOP, 8, VIEW_HEIGHT)) {
            draggingScrollbar = true;
            updateScrollFromMouse(mouseY);
            return true;
        }
        pressedButton = getButtonAt(mouseX, mouseY);
        if (pressedButton >= 0) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, pressedButton);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (inBounds(mouseX, mouseY, leftPos, topPos + VIEW_TOP, imageWidth, VIEW_HEIGHT)) {
            scrollPixels = Math.max(0, Math.min(maxScrollPixels(menu.getTrades().size()), scrollPixels - (int) Math.signum(delta) * 18));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar) {
            updateScrollFromMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        pressedButton = -1;
        draggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private int getButtonAt(double mouseX, double mouseY) {
        List<FactionTradeListRegistry.FactionTradeEntry> trades = menu.getTrades();
        for (int index = 0; index < trades.size(); index++) {
            int y = VIEW_TOP + 6 + index * ENTRY_HEIGHT - scrollPixels;
            if (y >= VIEW_BOTTOM) {
                break;
            }
            if (y + ENTRY_HEIGHT <= VIEW_TOP) {
                continue;
            }
            if (inBounds(mouseX, mouseY, leftPos + 180, topPos + y + 7, 56, 14)) {
                return FactionTradeMenu.tradeButton(index);
            }
        }
        return -1;
    }

    private void updateScrollFromMouse(double mouseY) {
        int max = maxScrollPixels(menu.getTrades().size());
        int thumbHeight = thumbHeight(menu.getTrades().size());
        if (max <= 0) {
            scrollPixels = 0;
            return;
        }
        double local = Math.max(0.0D, Math.min(VIEW_HEIGHT - thumbHeight, mouseY - (topPos + VIEW_TOP) - thumbHeight / 2.0D));
        scrollPixels = (int) Math.round((local / (VIEW_HEIGHT - thumbHeight)) * max);
    }

    private int maxScrollPixels(int tradeCount) {
        return Math.max(0, 12 + tradeCount * ENTRY_HEIGHT - VIEW_HEIGHT);
    }

    private int thumbHeight(int tradeCount) {
        int max = maxScrollPixels(tradeCount);
        if (max <= 0) {
            return VIEW_HEIGHT;
        }
        return Math.max(16, (int) ((double) VIEW_HEIGHT * VIEW_HEIGHT / (VIEW_HEIGHT + max)));
    }

    private boolean inBounds(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }
}
