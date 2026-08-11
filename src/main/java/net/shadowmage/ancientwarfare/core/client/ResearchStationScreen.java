package net.shadowmage.ancientwarfare.core.client;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.ResearchStationMenu;

public class ResearchStationScreen extends AbstractContainerScreen<ResearchStationMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int PLAYER_INV_TOP = 156;
    private static final String[] DIRECTIONS = {"N", "E", "S", "W"};

    private boolean adjacentInventory;
    private int inventoryDirection;
    private int inventorySide;
    private int pressedButton = -1;

    public ResearchStationScreen(ResearchStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 178;
        this.imageHeight = 240;
        this.titleLabelX = 8;
        this.titleLabelY = 8;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        drawDecorativeSlot(graphics, 8, 22);
        drawDecorativeSlotGrid(graphics, 26, 98);
        drawDecorativeSlotGrid(graphics, 98, 98);
        drawPlayerInventorySlots(graphics);

        drawTexturedButton(graphics, 30, 24, 24, 12, Component.translatable("guistrings.research.info"), pressedButton == 0);
        drawTexturedButton(graphics, 60, 24, 110, 12, Component.translatable("guistrings.research.research_queue"), pressedButton == 1);
        drawCheckbox(graphics, 8, 68, adjacentInventory);
        drawTexturedButton(graphics, 80, 68, 40, 16, Component.literal(DIRECTIONS[inventoryDirection]), pressedButton == 3);
        drawTexturedButton(graphics, 120, 68, 40, 16, Component.literal(DIRECTIONS[inventorySide]), pressedButton == 4);
        drawProgressBar(graphics, 70, 56, 100, 12, menu.getProgressRatio());
        drawNeededResources(graphics);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        String researcherName = menu.getResearcherName();
        graphics.drawString(font, researcherName.isEmpty() ? Component.translatable("guistrings.research.no_researcher") : Component.literal(researcherName), 8, 8, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.research.current_goal").append(":"), 8, 44, TEXT_COLOR, false);
        String currentResearch = menu.getCurrentResearchName();
        graphics.drawString(font, currentResearch.isEmpty() ? Component.translatable("guistrings.research.no_research") : Component.literal(currentResearch), 80, 44, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.research.progress"), 8, 57, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.research.adj_inv"), 26, 72, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.research.input"), 26, 84, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.research.needed"), 98, 84, TEXT_COLOR, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int localX = (int) mouseX - leftPos;
            int localY = (int) mouseY - topPos;
            int clicked = getButtonAt(localX, localY);
            if (clicked >= 0) {
                pressedButton = clicked;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                handleButtonClick(clicked);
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
        if (inside(x, y, 30, 24, 24, 12)) {
            return 0;
        }
        if (inside(x, y, 60, 24, 110, 12)) {
            return 1;
        }
        if (inside(x, y, 8, 68, 16, 16)) {
            return 2;
        }
        if (inside(x, y, 80, 68, 40, 16)) {
            return 3;
        }
        if (inside(x, y, 120, 68, 40, 16)) {
            return 4;
        }
        return -1;
    }

    private void handleButtonClick(int clicked) {
        if (clicked == 2) {
            adjacentInventory = !adjacentInventory;
        } else if (clicked == 3) {
            inventoryDirection = (inventoryDirection + 1) % DIRECTIONS.length;
        } else if (clicked == 4) {
            inventorySide = (inventorySide + 1) % DIRECTIONS.length;
        } else if (clicked == 1) {
            minecraft.setScreen(new ResearchQueueScreen(menu, minecraft.player.getInventory(), title));
        }
    }

    private boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    private void drawNeededResources(GuiGraphics graphics) {
        List<ItemStack> resources = menu.getCurrentResearchResources();
        for (int i = 0; i < resources.size() && i < 9; i++) {
            int x = leftPos + 98 + (i % 3) * 18;
            int y = topPos + 98 + (i / 3) * 18;
            graphics.renderItem(resources.get(i), x, y);
            graphics.renderItemDecorations(font, resources.get(i), x, y);
        }
    }

    private void drawDecorativeSlotGrid(GuiGraphics graphics, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                drawDecorativeSlot(graphics, x + col * 18, y + row * 18);
            }
        }
    }

    private void drawPlayerInventorySlots(GuiGraphics graphics) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawDecorativeSlot(graphics, 8 + col * 18, PLAYER_INV_TOP + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawDecorativeSlot(graphics, 8 + col * 18, PLAYER_INV_TOP + 4 + 3 * 18);
        }
    }

    private void drawDecorativeSlot(GuiGraphics graphics, int x, int y) {
        graphics.blit(WIDGETS, leftPos + x - 1, topPos + y - 1, 152, 120, 18, 18);
    }

    private void drawTexturedButton(GuiGraphics graphics, int x, int y, int width, int height, Component label, boolean pressed) {
        drawNineSlice(graphics, x, y, width, height, 0, pressed ? 80 : 40, 256, 40);
        int textWidth = font.width(label);
        graphics.drawString(font, label, leftPos + x + (width - textWidth) / 2, topPos + y + (height - 8) / 2, TEXT_COLOR, false);
    }

    private void drawNineSlice(GuiGraphics graphics, int x, int y, int width, int height, int u, int v, int texWidth, int texHeight) {
        int halfWidth = width / 2;
        int halfHeight = height / 2;
        graphics.blit(WIDGETS, leftPos + x, topPos + y, u, v, halfWidth, halfHeight);
        graphics.blit(WIDGETS, leftPos + x + halfWidth, topPos + y, u + texWidth - (width - halfWidth), v, width - halfWidth, halfHeight);
        graphics.blit(WIDGETS, leftPos + x, topPos + y + halfHeight, u, v + texHeight - (height - halfHeight), halfWidth, height - halfHeight);
        graphics.blit(WIDGETS, leftPos + x + halfWidth, topPos + y + halfHeight, u + texWidth - (width - halfWidth), v + texHeight - (height - halfHeight), width - halfWidth, height - halfHeight);
    }

    private void drawCheckbox(GuiGraphics graphics, int x, int y, boolean checked) {
        drawNineSlice(graphics, x, y, 16, 16, checked ? 40 : 0, 160, 40, 40);
    }

    private void drawProgressBar(GuiGraphics graphics, int x, int y, int width, int height, float progress) {
        graphics.fill(leftPos + x, topPos + y, leftPos + x + width, topPos + y + height, 0xFF000000);
        graphics.fill(leftPos + x + 1, topPos + y + 1, leftPos + x + width - 1, topPos + y + height - 1, 0xFFE0E0E0);
        int fillWidth = Math.max(0, Math.min(width - 4, Math.round((width - 4) * progress)));
        if (fillWidth > 0) {
            graphics.fill(leftPos + x + 2, topPos + y + 2, leftPos + x + 2 + fillWidth, topPos + y + height - 2, 0xFF8CC060);
        }
    }
}