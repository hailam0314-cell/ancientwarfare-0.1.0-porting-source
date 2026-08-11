package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.AnimalFarmControlMenu;

public class AnimalFarmControlScreen extends AbstractContainerScreen<AnimalFarmControlMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final int TEXT_COLOR = 0xFFFFFF;

    public AnimalFarmControlScreen(AnimalFarmControlMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        for (int row = 0; row < AnimalFarmControlMenu.ROWS_PER_PAGE; row++) {
            int y = topPos + 24 + row * 16;
            addLimitButton(leftPos + 106, y - 2, "-", row * 2);
            addLimitButton(leftPos + 148, y - 2, "+", row * 2 + 1);
        }
        addRenderableWidget(Button.builder(Component.literal("<"), button -> clickButton(AnimalFarmControlMenu.PREV_PAGE))
                .bounds(leftPos + 50, topPos + 154, 24, 20)
                .build());
        addRenderableWidget(Button.builder(Component.literal(">"), button -> clickButton(AnimalFarmControlMenu.NEXT_PAGE))
                .bounds(leftPos + 102, topPos + 154, 24, 20)
                .build());
    }

    private void addLimitButton(int x, int y, String label, int id) {
        addRenderableWidget(Button.builder(Component.literal(label), button -> clickButton(id))
                .bounds(x, y, 18, 14)
                .build());
    }

    private void clickButton(int id) {
        menu.previewButton(id);
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, Component.translatable("guistrings.automation.animal_limits"), 8, 8, TEXT_COLOR, false);
        for (int row = 0; row < AnimalFarmControlMenu.ROWS_PER_PAGE; row++) {
            ResourceLocation animalType = menu.getAnimalType(row);
            if (animalType == null) {
                continue;
            }
            int y = 24 + row * 16;
            graphics.drawString(font, Component.translatable("entity.minecraft." + animalType.getPath()), 8, y, TEXT_COLOR, false);
            String limit = Integer.toString(menu.getAnimalLimit(row));
            graphics.drawString(font, limit, 134 - font.width(limit) / 2, y, TEXT_COLOR, false);
        }
        graphics.drawString(font, Component.literal((menu.getPage() + 1) + "/" + menu.getPageCount()), 82, 160, TEXT_COLOR, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
