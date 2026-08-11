package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.ChestPushcartMenu;

public class ChestPushcartScreen extends AbstractContainerScreen<ChestPushcartMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT_COLOR = 0xFFFFFF;
    private Button upButton;
    private Button downButton;

    public ChestPushcartScreen(ChestPushcartMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 195;
        this.imageHeight = 212;
        this.titleLabelX = 8;
        this.titleLabelY = 8;
        this.inventoryLabelY = 116;
    }

    @Override
    protected void init() {
        super.init();
        upButton = addRenderableWidget(Button.builder(Component.literal("-"), button -> {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ChestPushcartMenu.scrollUpButtonId());
            menu.scrollStorageRows(-1);
            updateScrollButtons();
        }).bounds(leftPos + 171, topPos + 33, 16, 16).build());
        downButton = addRenderableWidget(Button.builder(Component.literal("+"), button -> {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ChestPushcartMenu.scrollDownButtonId());
            menu.scrollStorageRows(1);
            updateScrollButtons();
        }).bounds(leftPos + 171, topPos + 71, 16, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("guistrings.vehicle.pack"), button -> {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ChestPushcartMenu.packButtonId());
            minecraft.player.closeContainer();
        }).bounds(leftPos + 8, topPos + 91, 45, 18).build());
        updateScrollButtons();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawNineSlice(graphics, BACKGROUND, 0, 0, imageWidth, imageHeight, 0, 0, 256, 240);
        drawSlotGrid(graphics, 8, 34, 9, menu.getVisibleStorageRows());
        drawSlotGrid(graphics, 62, 92, 6, 1);
        drawSlotGrid(graphics, 8, 128, 9, 3);
        drawSlotGrid(graphics, 8, 186, 9, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        if (menu.getStorageRows() > menu.getVisibleStorageRows()) {
            graphics.drawString(font, Component.translatable("guistrings.vehicle.storage_rows", menu.getTopStorageRow() + 1, menu.getStorageRows()), 8, 23, TEXT_COLOR, false);
        }
        graphics.drawString(font, Component.translatable("guistrings.automation.upgrades"), 62, 82, TEXT_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, TEXT_COLOR, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void updateScrollButtons() {
        if (upButton != null) {
            upButton.visible = menu.getStorageRows() > menu.getVisibleStorageRows();
            upButton.active = upButton.visible && menu.canScrollUp();
        }
        if (downButton != null) {
            downButton.visible = menu.getStorageRows() > menu.getVisibleStorageRows();
            downButton.active = downButton.visible && menu.canScrollDown();
        }
    }

    private void drawSlotGrid(GuiGraphics graphics, int x, int y, int columns, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                graphics.blit(WIDGETS, leftPos + x + col * 18 - 1, topPos + y + row * 18 - 1, 152, 120, 18, 18);
            }
        }
    }

    private void drawNineSlice(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height, int u, int v, int texWidth, int texHeight) {
        int halfWidth = width / 2;
        int halfHeight = height / 2;
        graphics.blit(texture, leftPos + x, topPos + y, u, v, halfWidth, halfHeight);
        graphics.blit(texture, leftPos + x + halfWidth, topPos + y, u + texWidth - (width - halfWidth), v, width - halfWidth, halfHeight);
        graphics.blit(texture, leftPos + x, topPos + y + halfHeight, u, v + texHeight - (height - halfHeight), halfWidth, height - halfHeight);
        graphics.blit(texture, leftPos + x + halfWidth, topPos + y + halfHeight, u + texWidth - (width - halfWidth), v + texHeight - (height - halfHeight), width - halfWidth, height - halfHeight);
    }
}