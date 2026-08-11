package net.shadowmage.ancientwarfare.core.client;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.common.npc.RoutingOrderData;
import net.shadowmage.ancientwarfare.core.menu.RoutingOrderMenu;
import net.shadowmage.ancientwarfare.core.tile.BasicWorksiteBlockEntity;

/** A compact, readable route editor. The data and button protocol remain unchanged. */
public class RoutingOrderScreen extends AbstractContainerScreen<RoutingOrderMenu> {
    private static final int PANEL_WIDTH = 256;
    private static final int PANEL_HEIGHT = 240;
    private static final int LIST_X = 7;
    private static final int LIST_Y = 12;
    private static final int LIST_WIDTH = 242;
    private static final int LIST_HEIGHT = 142;
    private static final int CARD_HEIGHT = 44;
    private static final int CARD_GAP = 2;
    private static final int TEXT = 0xFFF3F3F3;
    private static final int MUTED = 0xFFB8B8B8;
    private static final int GREEN = 0xFFB9E58A;
    private static final int PLAYER_X = 47;
    private static final int PLAYER_Y = 156;
    private int pressedButton = -1;
    private int scrollPixels;

    public RoutingOrderScreen(RoutingOrderMenu menu, Inventory playerInventory, Component title) {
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
        drawHeader(graphics);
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
        graphics.fill(leftPos + PLAYER_X - 5, topPos + PLAYER_Y - 5, leftPos + PLAYER_X + 167, topPos + PLAYER_Y + 77, 0xFF1A1A1A);
    }

    private void drawHeader(GuiGraphics graphics) {
    }

    private void drawEntries(GuiGraphics graphics, int mouseX, int mouseY) {
        List<RoutingOrderData.RouteEntry> entries = menu.getEntries();
        int max = maxScroll(entries.size());
        scrollPixels = Math.min(scrollPixels, max);
        graphics.enableScissor(leftPos + LIST_X, topPos + LIST_Y, leftPos + LIST_X + LIST_WIDTH, topPos + LIST_Y + LIST_HEIGHT);
        if (entries.isEmpty()) {
            graphics.drawString(font, Component.translatable("guistrings.npc.routing_order.empty"), leftPos + LIST_X + 10, topPos + LIST_Y + 12, MUTED, false);
        }
        for (int i = 0; i < entries.size(); i++) {
            int y = LIST_Y + i * (CARD_HEIGHT + CARD_GAP) - scrollPixels;
            if (y + CARD_HEIGHT < LIST_Y || y > LIST_Y + LIST_HEIGHT) continue;
            drawCard(graphics, entries.get(i), i, y, mouseX, mouseY);
        }
        graphics.disableScissor();
    }

    private void drawCard(GuiGraphics graphics, RoutingOrderData.RouteEntry entry, int index, int y, int mouseX, int mouseY) {
        int cardX = LIST_X + 2;
        int cardW = LIST_WIDTH - 6;
        graphics.fill(leftPos + cardX, topPos + y, leftPos + cardX + cardW, topPos + y + CARD_HEIGHT, 0xFF303030);
        graphics.fill(leftPos + cardX, topPos + y, leftPos + cardX + 3, topPos + y + CARD_HEIGHT, 0xFF6F8B54);
        drawFitted(graphics, blockName(entry), cardX + 10, y + 2, 102, TEXT);
        drawFitted(graphics, Component.literal(formatPos(entry.pos())), cardX + 116, y + 2, 102, TEXT);

        drawButton(graphics, cardX + 4, y + 13, 55, 12, sideLabel(entry), pressedButton == RoutingOrderMenu.sideButton(index), mouseX, mouseY);
        drawButton(graphics, cardX + 61, y + 13, 79, 12, routeTypeLabel(entry), pressedButton == RoutingOrderMenu.typeButton(index), mouseX, mouseY);
        drawButton(graphics, cardX + 142, y + 13, 38, 12, damageLabel(entry), pressedButton == RoutingOrderMenu.ignoreDamageButton(index), mouseX, mouseY);
        drawButton(graphics, cardX + 182, y + 13, 38, 12, tagLabel(entry), pressedButton == RoutingOrderMenu.ignoreTagButton(index), mouseX, mouseY);

        for (int slot = 0; slot < RoutingOrderData.FILTER_SLOTS; slot++) {
            int sx = 9 + slot * 18;
            drawFilterSlot(graphics, cardX + sx, y + 26, entry.filters().get(slot));
        }
        drawButton(graphics, cardX + 227, y + 1, 12, 9, Component.literal("X"), pressedButton == RoutingOrderMenu.removeButton(index), mouseX, mouseY);
        drawButton(graphics, cardX + 227, y + 14, 12, 12, Component.literal("^"), pressedButton == RoutingOrderMenu.moveUpButton(index), mouseX, mouseY);
        drawButton(graphics, cardX + 227, y + 29, 12, 12, Component.literal("v"), pressedButton == RoutingOrderMenu.moveDownButton(index), mouseX, mouseY);
    }

    private void drawFilterSlot(GuiGraphics graphics, int x, int y, ItemStack stack) {
        graphics.fill(leftPos + x, topPos + y, leftPos + x + 17, topPos + y + 17, 0xFF101010);
        graphics.fill(leftPos + x + 1, topPos + y + 1, leftPos + x + 16, topPos + y + 16, 0xFF5C5C5C);
        if (!stack.isEmpty()) {
            graphics.renderFakeItem(stack, leftPos + x + 1, topPos + y + 1);
            graphics.renderItemDecorations(font, stack, leftPos + x + 1, topPos + y + 1);
        }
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
        boolean hovered = inBounds(mouseX, mouseY, leftPos + x, topPos + y, width, height);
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
        int width = font.width(text);
        if (width <= maxWidth) {
            graphics.drawString(font, text, leftPos + x, topPos + y, color, false);
            return;
        }
        float scale = (float) maxWidth / width;
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + x, topPos + y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    private Component blockName(RoutingOrderData.RouteEntry entry) {
        if (minecraft == null || minecraft.level == null || !minecraft.level.hasChunkAt(entry.pos())) return Component.translatable("guistrings.npc.routing_order.unknown_block");
        BlockState state = minecraft.level.getBlockState(entry.pos());
        return state.getBlock().getName();
    }

    private Component sideLabel(RoutingOrderData.RouteEntry entry) {
        Component worldSide = Component.translatable("guistrings.inventory.direction." + entry.side().getName());
        if (minecraft != null && minecraft.level != null
                && minecraft.level.getBlockEntity(entry.pos()) instanceof BasicWorksiteBlockEntity worksite) {
            Component relativeSide = Component.translatable(worksite.getRelativeSide(entry.side()).translationKey());
            Component access = Component.translatable(worksite.getSideAccess(worksite.getRelativeSide(entry.side())).translationKey());
            return worldSide.copy().append(" / ").append(relativeSide).append(" / ").append(access);
        }
        return worldSide;
    }

    private Component routeTypeLabel(RoutingOrderData.RouteEntry entry) {
        boolean containerToCourier = switch (entry.routeType()) {
            case FILL_COURIER_TO, WITHDRAW_ALL_OF, WITHDRAW_ALL_EXCEPT, WITHDRAW_RATIO,
                 WITHDRAW_EXACT, TAKE_MINIMUM -> true;
            default -> false;
        };
        String direction = containerToCourier ? "C > NPC: " : "NPC > C: ";
        return Component.literal(direction).append(Component.translatable(entry.routeType().translationKey()));
    }

    private Component damageLabel(RoutingOrderData.RouteEntry entry) {
        return Component.translatable(entry.ignoreDamage() ? "guistrings.npc.routing_order.damage_off" : "guistrings.npc.routing_order.damage_on");
    }

    private Component tagLabel(RoutingOrderData.RouteEntry entry) {
        return Component.translatable(entry.ignoreTag() ? "guistrings.npc.routing_order.tag_off" : "guistrings.npc.routing_order.tag_on");
    }

    private String formatPos(net.minecraft.core.BlockPos pos) {
        return "X: " + pos.getX() + "  Y: " + pos.getY() + "  Z: " + pos.getZ();
    }

    private int maxScroll(int size) {
        return Math.max(0, size * (CARD_HEIGHT + CARD_GAP) - CARD_GAP - LIST_HEIGHT);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            pressedButton = getButtonAt(mouseX, mouseY);
            if (pressedButton >= 0) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, pressedButton);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (inBounds(mouseX, mouseY, leftPos + LIST_X, topPos + LIST_Y, LIST_WIDTH, LIST_HEIGHT)) {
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

    private int getButtonAt(double mouseX, double mouseY) {
        List<RoutingOrderData.RouteEntry> entries = menu.getEntries();
        for (int i = 0; i < entries.size(); i++) {
            int y = LIST_Y + i * (CARD_HEIGHT + CARD_GAP) - scrollPixels;
            if (y + CARD_HEIGHT < LIST_Y || y > LIST_Y + LIST_HEIGHT) continue;
            int cardX = LIST_X + 2;
            if (inBounds(mouseX, mouseY, leftPos + cardX + 4, topPos + y + 13, 55, 12)) return RoutingOrderMenu.sideButton(i);
            if (inBounds(mouseX, mouseY, leftPos + cardX + 61, topPos + y + 13, 79, 12)) return RoutingOrderMenu.typeButton(i);
            if (inBounds(mouseX, mouseY, leftPos + cardX + 142, topPos + y + 13, 38, 12)) return RoutingOrderMenu.ignoreDamageButton(i);
            if (inBounds(mouseX, mouseY, leftPos + cardX + 182, topPos + y + 13, 38, 12)) return RoutingOrderMenu.ignoreTagButton(i);
            if (inBounds(mouseX, mouseY, leftPos + cardX + 227, topPos + y + 1, 12, 9)) return RoutingOrderMenu.removeButton(i);
            if (inBounds(mouseX, mouseY, leftPos + cardX + 227, topPos + y + 14, 12, 12)) return RoutingOrderMenu.moveUpButton(i);
            if (inBounds(mouseX, mouseY, leftPos + cardX + 227, topPos + y + 29, 12, 12)) return RoutingOrderMenu.moveDownButton(i);
            for (int slot = 0; slot < RoutingOrderData.FILTER_SLOTS; slot++) {
                if (inBounds(mouseX, mouseY, leftPos + cardX + 9 + slot * 18, topPos + y + 26, 17, 17)) return RoutingOrderMenu.filterSlotButton(i, slot);
            }
        }
        return -1;
    }

    private static boolean inBounds(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }
}
