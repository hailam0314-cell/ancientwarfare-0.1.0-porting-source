package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteRelativeSide;
import net.shadowmage.ancientwarfare.core.menu.WorksiteSideConfigMenu;

public class WorksiteSideConfigScreen extends AbstractContainerScreen<WorksiteSideConfigMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final int TEXT_COLOR = 0xFFFFFF;

    public WorksiteSideConfigScreen(WorksiteSideConfigMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 144;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        int y = topPos + 24;
        for (WorksiteRelativeSide side : WorksiteRelativeSide.values()) {
            addRenderableWidget(Button.builder(accessText(side), button -> {
                        menu.previewButton(side.ordinal());
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, side.ordinal());
                        button.setMessage(accessText(side));
                    })
                    .bounds(leftPos + 82, y - 4, 82, 18)
                    .build());
            y += 18;
        }
    }

    private Component accessText(WorksiteRelativeSide side) {
        return Component.translatable(menu.getSideAccess(side).translationKey());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        int y = 24;
        for (WorksiteRelativeSide side : WorksiteRelativeSide.values()) {
            graphics.drawString(font, Component.translatable(side.translationKey()), 12, y, TEXT_COLOR, false);
            y += 18;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
