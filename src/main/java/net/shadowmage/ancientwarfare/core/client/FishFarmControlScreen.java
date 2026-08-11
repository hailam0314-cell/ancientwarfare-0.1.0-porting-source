package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.FishFarmControlMenu;

public class FishFarmControlScreen extends AbstractContainerScreen<FishFarmControlMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final int TEXT_COLOR = 0xFFFFFF;

    public FishFarmControlScreen(FishFarmControlMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 96;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        addToggle(leftPos + 28, topPos + 28, FishFarmControlMenu.TOGGLE_FISH);
        addToggle(leftPos + 28, topPos + 52, FishFarmControlMenu.TOGGLE_INK);
    }

    private void addToggle(int x, int y, int id) {
        addRenderableWidget(Button.builder(toggleText(id), button -> {
                    menu.previewButton(id);
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
                    button.setMessage(toggleText(id));
                })
                .bounds(x, y, 120, 20)
                .build());
    }

    private Component toggleText(int id) {
        boolean enabled = id == FishFarmControlMenu.TOGGLE_FISH ? menu.harvestFish() : menu.harvestInk();
        String key = id == FishFarmControlMenu.TOGGLE_FISH ? "guistrings.automation.harvest_fish" : "guistrings.automation.harvest_ink";
        return Component.translatable(key).append(": ").append(Component.translatable(enabled ? "guistrings.automation.enabled" : "guistrings.automation.disabled"));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
