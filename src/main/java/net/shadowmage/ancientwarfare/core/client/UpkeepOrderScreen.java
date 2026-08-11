package net.shadowmage.ancientwarfare.core.client;

import java.util.Locale;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.shadowmage.ancientwarfare.core.common.npc.UpkeepOrderData;
import net.shadowmage.ancientwarfare.core.menu.UpkeepOrderMenu;

/** Modern dark food-order editor. */
public class UpkeepOrderScreen extends AbstractContainerScreen<UpkeepOrderMenu> {
    private static final int PANEL_WIDTH = 256;
    private static final int PANEL_HEIGHT = 240;
    private static final int TEXT = 0xFFF3F3F3;
    private static final int MUTED = 0xFFB8B8B8;
    private static final int GREEN = 0xFFB9E58A;
    private static final int PLAYER_X = 47;
    private static final int PLAYER_Y = 156;
    private int pressedButton = -1;

    public UpkeepOrderScreen(UpkeepOrderMenu menu, Inventory playerInventory, Component title) {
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
        UpkeepOrderData.UpkeepEntry entry = menu.getEntry().orElse(null);
        if (entry == null) {
            graphics.drawString(font, Component.translatable("guistrings.npc.upkeep_order.empty"), leftPos + 14, topPos + 22, MUTED, false);
        } else {
            drawTarget(graphics, entry, mouseX, mouseY);
            drawFoodTarget(graphics, mouseX, mouseY);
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
        graphics.fill(leftPos + 8, topPos + 8, leftPos + PANEL_WIDTH - 8, topPos + 74, 0xFF121212);
        graphics.fill(leftPos + PLAYER_X - 5, topPos + PLAYER_Y - 5, leftPos + PLAYER_X + 167, topPos + PLAYER_Y + 77, 0xFF1A1A1A);
    }

    private void drawTarget(GuiGraphics graphics, UpkeepOrderData.UpkeepEntry entry, int mouseX, int mouseY) {
        ItemStack block = blockStack(entry.pos());
        drawSlot(graphics, 14, 16);
        graphics.renderFakeItem(block, leftPos + 15, topPos + 17);
        graphics.renderItemDecorations(font, block, leftPos + 15, topPos + 17);
        drawFitted(graphics, Component.literal(formatPos(entry.pos())), 38, 18, 112, TEXT);
        drawButton(graphics, 156, 15, 78, 14,
                Component.translatable("guistrings.inventory.direction." + entry.side().getName()),
                pressedButton == UpkeepOrderMenu.BUTTON_CYCLE_SIDE, mouseX, mouseY);
        drawButton(graphics, 14, 49, 66, 14, Component.translatable("guistrings.npc.upkeep_order.clear"),
                pressedButton == UpkeepOrderMenu.BUTTON_CLEAR, mouseX, mouseY);
        drawCenteredFitted(graphics, Component.translatable("guistrings.npc.upkeep_order.amount"), 84, 49, 68, 14, MUTED);
        drawButton(graphics, 156, 49, 25, 14, Component.literal("-"), pressedButton == UpkeepOrderMenu.BUTTON_AMOUNT_MINUS, mouseX, mouseY);
        drawButton(graphics, 183, 49, 25, 14, Component.literal("+"), pressedButton == UpkeepOrderMenu.BUTTON_AMOUNT_PLUS, mouseX, mouseY);
        drawCenteredFitted(graphics, Component.literal(String.format(Locale.ROOT, "%.2f", entry.upkeepAmount() / 1200.0F)), 210, 49, 24, 14, GREEN);
    }

    private void drawFoodTarget(GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack food = menu.getFoodTarget();
        graphics.fill(leftPos + 8, topPos + 78, leftPos + PANEL_WIDTH - 8, topPos + 112, 0xFF121212);
        drawSlot(graphics, 14, 86);
        if (food.isEmpty()) {
            graphics.renderFakeItem(new ItemStack(Items.BREAD), leftPos + 15, topPos + 87);
            drawFitted(graphics, Component.translatable("guistrings.npc.upkeep_order.any_food"), 38, 88, 100, MUTED);
        } else {
            graphics.renderFakeItem(food, leftPos + 15, topPos + 87);
            graphics.renderItemDecorations(font, food, leftPos + 15, topPos + 87);
            drawFitted(graphics, Component.translatable("guistrings.npc.upkeep_order.food_target", food.getHoverName(), food.getCount()), 38, 88, 100, TEXT);
        }
        drawButton(graphics, 145, 86, 25, 14, Component.literal("-"), pressedButton == UpkeepOrderMenu.BUTTON_FOOD_MINUS, mouseX, mouseY);
        drawButton(graphics, 172, 86, 25, 14, Component.literal("+"), pressedButton == UpkeepOrderMenu.BUTTON_FOOD_PLUS, mouseX, mouseY);
        drawButton(graphics, 201, 86, 34, 14, Component.translatable("guistrings.npc.upkeep_order.food_plus"),
                pressedButton == UpkeepOrderMenu.BUTTON_FOOD_SLOT, mouseX, mouseY);
    }

    private void drawPlayerInventory(GuiGraphics graphics) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) drawSlot(graphics, PLAYER_X + col * 18, PLAYER_Y + row * 18);
        for (int col = 0; col < 9; col++) drawSlot(graphics, PLAYER_X + col * 18, PLAYER_Y + 58);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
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

    private void drawFitted(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        drawCenteredFitted(graphics, text, x, y, width, font.lineHeight, color);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int clicked = getButtonAt((int) mouseX - leftPos, (int) mouseY - topPos);
            if (clicked >= 0) {
                pressedButton = clicked;
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, clicked);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        pressedButton = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private int getButtonAt(int x, int y) {
        if (inside(x, y, 156, 15, 78, 14)) return UpkeepOrderMenu.BUTTON_CYCLE_SIDE;
        if (inside(x, y, 14, 49, 66, 14)) return UpkeepOrderMenu.BUTTON_CLEAR;
        if (inside(x, y, 156, 49, 25, 14)) return UpkeepOrderMenu.BUTTON_AMOUNT_MINUS;
        if (inside(x, y, 183, 49, 25, 14)) return UpkeepOrderMenu.BUTTON_AMOUNT_PLUS;
        if (inside(x, y, 14, 86, 18, 18)) return UpkeepOrderMenu.BUTTON_FOOD_SLOT;
        if (inside(x, y, 145, 86, 25, 14)) return UpkeepOrderMenu.BUTTON_FOOD_MINUS;
        if (inside(x, y, 172, 86, 25, 14)) return UpkeepOrderMenu.BUTTON_FOOD_PLUS;
        if (inside(x, y, 201, 86, 34, 14)) return UpkeepOrderMenu.BUTTON_FOOD_SLOT;
        return -1;
    }

    private ItemStack blockStack(BlockPos pos) {
        if (minecraft == null || minecraft.level == null) return new ItemStack(Items.BARRIER);
        return new ItemStack(minecraft.level.getBlockState(pos).getBlock());
    }

    private String formatPos(BlockPos pos) {
        return "X: " + pos.getX() + "  Y: " + pos.getY() + "  Z: " + pos.getZ();
    }

    private boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }
}
