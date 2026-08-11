package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.menu.AutoCraftingMenu;

public class AutoCraftingScreen extends AbstractContainerScreen<AutoCraftingMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT = 0xFFFFFFFF;

    public AutoCraftingScreen(AutoCraftingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 216;
        titleLabelX = 10000;
        inventoryLabelX = 10000;
        titleLabelY = 10000;
        inventoryLabelY = 10000;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawBackground(graphics);
        drawSlotGrid(graphics, 62, 8, 3, 3);
        drawSlotGrid(graphics, 8, 66, 9, 1);
        drawSlotGrid(graphics, 8, 84, 9, 2);
        drawSlotGrid(graphics, 8, 132, 9, 3);
        drawSlotGrid(graphics, 8, 190, 9, 1);
        drawSlot(graphics, 8, 26);
        drawSlot(graphics, 134, 26);
        graphics.renderItem(new ItemStack(AWCoreItems.RESEARCH_BOOK.get()), leftPos + 8, topPos + 8);
        drawArrow(graphics, 122, 26, 170, 121);
        drawArrow(graphics, 152, 26, 200, 121);
        drawButton(graphics, 125, 44, 36, 12, Component.translatable("guistrings.automation.craft"), mouseX, mouseY);
    }

    private void drawBackground(GuiGraphics graphics) {
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFFC6C6C6);
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, 1, 256, 240);
        graphics.blit(BACKGROUND, leftPos, topPos + imageHeight - 1, 0, 239, imageWidth, 1, 256, 240);
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, 1, imageHeight, 256, 240);
        graphics.blit(BACKGROUND, leftPos + imageWidth - 1, topPos, 255, 0, 1, imageHeight, 256, 240);
    }

    private void drawSlotGrid(GuiGraphics graphics, int x, int y, int columns, int rows) {
        for (int row = 0; row < rows; row++) for (int col = 0; col < columns; col++) drawSlot(graphics, x + col * 18, y + row * 18);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.blit(WIDGETS, leftPos + x - 1, topPos + y - 1, 152, 120, 18, 18, 256, 256);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int width, int height, Component label, int mouseX, int mouseY) {
        boolean hovered = mouseX >= leftPos + x && mouseX < leftPos + x + width && mouseY >= topPos + y && mouseY < topPos + y + height;
        drawNineSlice(graphics, x, y, width, height, 0, hovered ? 80 : 40);
        int textWidth = font.width(label);
        float scale = textWidth <= width - 4 ? 1.0F : (float) (width - 4) / textWidth;
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + x + (scale == 1.0F ? (width - textWidth) / 2.0F : 2.0F), topPos + y + 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, label, 0, 0, TEXT, false);
        graphics.pose().popPose();
    }

    private void drawArrow(GuiGraphics graphics, int x, int y, int u, int v) {
        graphics.blit(WIDGETS, leftPos + x, topPos + y, u, v, 10, 16, 256, 256);
    }

    private void drawNineSlice(GuiGraphics graphics, int x, int y, int width, int height, int u, int v) {
        int halfWidth = width / 2;
        int halfHeight = height / 2;
        graphics.blit(WIDGETS, leftPos + x, topPos + y, u, v, halfWidth, halfHeight, 256, 256);
        graphics.blit(WIDGETS, leftPos + x + halfWidth, topPos + y, u + 256 - (width - halfWidth), v, width - halfWidth, halfHeight, 256, 256);
        graphics.blit(WIDGETS, leftPos + x, topPos + y + halfHeight, u, v + 40 - (height - halfHeight), halfWidth, height - halfHeight, 256, 256);
        graphics.blit(WIDGETS, leftPos + x + halfWidth, topPos + y + halfHeight, u + 256 - (width - halfWidth), v + 40 - (height - halfHeight), width - halfWidth, height - halfHeight, 256, 256);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {}
    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= leftPos + 125 && mouseX < leftPos + 161 && mouseY >= topPos + 44 && mouseY < topPos + 56) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AutoCraftingMenu.CRAFT_BUTTON);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) { renderBackground(graphics); super.render(graphics, mouseX, mouseY, partialTick); renderTooltip(graphics, mouseX, mouseY); }
}
