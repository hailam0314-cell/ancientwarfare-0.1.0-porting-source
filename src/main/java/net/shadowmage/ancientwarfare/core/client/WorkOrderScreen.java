package net.shadowmage.ancientwarfare.core.client;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.shadowmage.ancientwarfare.core.common.npc.WorkOrderData;
import net.shadowmage.ancientwarfare.core.menu.WorkOrderMenu;

/** Modern compact work-order editor. */
public class WorkOrderScreen extends AbstractContainerScreen<WorkOrderMenu> {
    private static final int PANEL_WIDTH = 256;
    private static final int PANEL_HEIGHT = 240;
    private static final int LIST_X = 7;
    private static final int LIST_Y = 42;
    private static final int LIST_WIDTH = 242;
    private static final int LIST_HEIGHT = 108;
    private static final int CARD_HEIGHT = 34;
    private static final int CARD_GAP = 2;
    private static final int PLAYER_X = 47;
    private static final int PLAYER_Y = 156;
    private static final int TEXT = 0xFFF3F3F3;
    private static final int MUTED = 0xFFB8B8B8;
    private static final int GREEN = 0xFFB9E58A;
    private int pressedButton = -1;
    private int scrollPixels;

    public WorkOrderScreen(WorkOrderMenu menu, Inventory playerInventory, Component title) {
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
        drawSettings(graphics, mouseX, mouseY);
        drawEntries(graphics, mouseX, mouseY);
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
        graphics.fill(leftPos + 5, topPos + 7, leftPos + PANEL_WIDTH - 5, topPos + 37, 0xFF202020);
        graphics.fill(leftPos + PLAYER_X - 5, topPos + PLAYER_Y - 5, leftPos + PLAYER_X + 167, topPos + PLAYER_Y + 77, 0xFF1A1A1A);
    }

    private void drawSettings(GuiGraphics graphics, int mouseX, int mouseY) {
        drawButton(graphics, 9, 11, 116, 12, priorityLabel(), pressedButton == WorkOrderMenu.BUTTON_TOGGLE_PRIORITY, mouseX, mouseY);
        drawButton(graphics, 131, 11, 116, 12, shiftLabel(), pressedButton == WorkOrderMenu.BUTTON_TOGGLE_SHIFT, mouseX, mouseY);
    }

    private void drawEntries(GuiGraphics graphics, int mouseX, int mouseY) {
        List<WorkOrderData.WorkEntry> entries = menu.getEntries();
        int max = maxScroll(entries.size());
        scrollPixels = Math.min(scrollPixels, max);
        graphics.enableScissor(leftPos + LIST_X, topPos + LIST_Y, leftPos + LIST_X + LIST_WIDTH, topPos + LIST_Y + LIST_HEIGHT);
        if (entries.isEmpty()) {
            graphics.drawString(font, Component.translatable("guistrings.npc.work_order.empty"), leftPos + LIST_X + 10, topPos + LIST_Y + 12, MUTED, false);
        }
        for (int i = 0; i < entries.size(); i++) {
            int y = LIST_Y + i * (CARD_HEIGHT + CARD_GAP) - scrollPixels;
            if (y + CARD_HEIGHT < LIST_Y || y > LIST_Y + LIST_HEIGHT) continue;
            drawEntry(graphics, entries.get(i), i, y, mouseX, mouseY);
        }
        graphics.disableScissor();
    }

    private void drawEntry(GuiGraphics graphics, WorkOrderData.WorkEntry entry, int index, int y, int mouseX, int mouseY) {
        int cardX = LIST_X + 2;
        int cardW = LIST_WIDTH - 6;
        graphics.fill(leftPos + cardX, topPos + y, leftPos + cardX + cardW, topPos + y + CARD_HEIGHT, 0xFF303030);
        graphics.fill(leftPos + cardX, topPos + y, leftPos + cardX + 3, topPos + y + CARD_HEIGHT, 0xFF6F8B54);

        ItemStack blockStack = blockStack(entry.pos());
        graphics.renderFakeItem(blockStack, leftPos + cardX + 7, topPos + y + 1);
        graphics.renderItemDecorations(font, blockStack, leftPos + cardX + 7, topPos + y + 1);
        drawFitted(graphics, blockName(entry), cardX + 28, y + 2, 84, TEXT);
        drawFitted(graphics, Component.literal(formatPos(entry.pos())), cardX + 116, y + 2, 102, MUTED);
        drawButton(graphics, cardX + 7, y + 19, 18, 12, Component.literal("+"), pressedButton == WorkOrderMenu.incrementButton(index), mouseX, mouseY);
        drawButton(graphics, cardX + 27, y + 19, 18, 12, Component.literal("-"), pressedButton == WorkOrderMenu.decrementButton(index), mouseX, mouseY);
        drawButton(graphics, cardX + 47, y + 19, 64, 12, Component.translatable("guistrings.npc.remove_work_point"), pressedButton == WorkOrderMenu.removeButton(index), mouseX, mouseY);
        drawCenteredFitted(graphics, Component.translatable("guistrings.npc.work_length"), cardX + 117, y + 19, 52, 12, MUTED);
        graphics.fill(leftPos + cardX + 171, topPos + y + 19, leftPos + cardX + 221, topPos + y + 31, 0xFF111111);
        drawCenteredFitted(graphics, Component.literal(String.format(Locale.ROOT, "%.2f", entry.workLength() / 1200.0F)), cardX + 173, y + 19, 46, 12, GREEN);
    }

    private void drawPlayerInventory(GuiGraphics graphics) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) drawInventorySlot(graphics, PLAYER_X + col * 18, PLAYER_Y + row * 18);
        for (int col = 0; col < 9; col++) drawInventorySlot(graphics, PLAYER_X + col * 18, PLAYER_Y + 58);
    }

    private void drawInventorySlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(leftPos + x - 1, topPos + y - 1, leftPos + x + 18, topPos + y + 18, 0xFF101010);
        graphics.fill(leftPos + x, topPos + y, leftPos + x + 17, topPos + y + 17, 0xFF595959);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int width, int height, Component label, boolean pressed, int mouseX, int mouseY) {
        boolean hovered = inside(mouseX - leftPos, mouseY - topPos, x, y, width, height);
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

    private void drawFitted(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
        drawCenteredFitted(graphics, text, x, y, maxWidth, font.lineHeight, color);
    }

    private int maxScroll(int size) {
        return Math.max(0, size * (CARD_HEIGHT + CARD_GAP) - CARD_GAP - LIST_HEIGHT);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int clicked = getButtonAt((int) mouseX - leftPos, (int) mouseY - topPos);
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
        if (inside((int) mouseX - leftPos, (int) mouseY - topPos, LIST_X, LIST_Y, LIST_WIDTH, LIST_HEIGHT)) {
            scrollPixels = Math.max(0, Math.min(maxScroll(menu.getEntries().size()), scrollPixels - (int) Math.signum(delta) * 18));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        pressedButton = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private int getButtonAt(int x, int y) {
        if (inside(x, y, 9, 11, 116, 12)) return WorkOrderMenu.BUTTON_TOGGLE_PRIORITY;
        if (inside(x, y, 131, 11, 116, 12)) return WorkOrderMenu.BUTTON_TOGGLE_SHIFT;
        List<WorkOrderData.WorkEntry> entries = menu.getEntries();
        for (int i = 0; i < entries.size(); i++) {
            int entryY = LIST_Y + i * (CARD_HEIGHT + CARD_GAP) - scrollPixels;
            int cardX = LIST_X + 2;
            if (entryY + CARD_HEIGHT < LIST_Y || entryY > LIST_Y + LIST_HEIGHT) continue;
            if (inside(x, y, cardX + 7, entryY + 19, 18, 12)) return WorkOrderMenu.incrementButton(i);
            if (inside(x, y, cardX + 27, entryY + 19, 18, 12)) return WorkOrderMenu.decrementButton(i);
            if (inside(x, y, cardX + 47, entryY + 19, 64, 12)) return WorkOrderMenu.removeButton(i);
        }
        return -1;
    }

    private Component priorityLabel() {
        return switch (menu.getPriorityType()) {
            case SITE_NEED -> Component.translatable("guistrings.npc.work_priority.site_need");
            case ROUTE -> Component.translatable("guistrings.npc.work_priority.route");
            case TIMED -> Component.translatable("guistrings.npc.work_priority.timed");
        };
    }

    private Component shiftLabel() {
        return menu.isNightShift() ? Component.translatable("guistrings.npc.work_shift.night") : Component.translatable("guistrings.npc.work_shift.day");
    }

    private ItemStack blockStack(BlockPos pos) {
        if (minecraft == null || minecraft.level == null) return new ItemStack(Blocks.GRASS_BLOCK);
        ItemStack stack = new ItemStack(minecraft.level.getBlockState(pos).getBlock());
        return stack.isEmpty() ? new ItemStack(Blocks.BARRIER) : stack;
    }

    private Component blockName(WorkOrderData.WorkEntry entry) {
        if (minecraft == null || minecraft.level == null || !minecraft.level.hasChunkAt(entry.pos())) return Component.literal("Unknown block");
        return minecraft.level.getBlockState(entry.pos()).getBlock().getName();
    }

    private String formatPos(BlockPos pos) {
        return "X: " + pos.getX() + "  Y: " + pos.getY() + "  Z: " + pos.getZ();
    }

    private boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }
}
