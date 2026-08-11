package net.shadowmage.ancientwarfare.core.client;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.TownHallMenu;
import net.shadowmage.ancientwarfare.core.tile.TownHallBlockEntity;

public class TownHallScreen extends AbstractContainerScreen<TownHallMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT_COLOR = 0xFFFFFF;

    public TownHallScreen(TownHallMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 230;
        this.imageHeight = 174;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 80;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        drawSlotGrid(graphics, 8, 22, 9, 3);
        drawSlotGrid(graphics, 8, 92, 9, 3);
        drawSlotGrid(graphics, 8, 150, 9, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, TEXT_COLOR, false);
        List<TownHallBlockEntity.NpcDeathEntry> deaths = menu.getDeathNotices();
        graphics.drawString(font, Component.translatable("guistrings.npc.town_hall.deaths", deaths.size()), 178, 22, TEXT_COLOR, false);
        for (int i = 0; i < Math.min(5, deaths.size()); i++) {
            TownHallBlockEntity.NpcDeathEntry entry = deaths.get(deaths.size() - 1 - i);
            String name = entry.npcName().isBlank() ? entry.npcType() : entry.npcName();
            graphics.drawString(font, Component.literal(name), 178, 36 + i * 12, TEXT_COLOR, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void drawSlotGrid(GuiGraphics graphics, int x, int y, int columns, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                graphics.blit(WIDGETS, leftPos + x + col * 18 - 1, topPos + y + row * 18 - 1, 152, 120, 18, 18);
            }
        }
    }
}
