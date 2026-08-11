package net.shadowmage.ancientwarfare.core.client;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.ResearchStationMenu;
import net.shadowmage.ancientwarfare.core.research.ResearchGoal;
import net.shadowmage.ancientwarfare.core.research.ResearchRegistry;

public class ResearchQueueScreen extends AbstractContainerScreen<ResearchStationMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT_COLOR = 0xFFFFFF;
    private int pressedButton = -1;

    public ResearchQueueScreen(ResearchStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 400;
        this.imageHeight = 240;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawNineSlice(graphics, BACKGROUND, 0, 0, imageWidth, imageHeight, 0, 0, 256, 240);
        graphics.fill(leftPos, topPos + 38, leftPos + imageWidth, topPos + 40, 0xFF000000);
        graphics.fill(leftPos + 199, topPos + 40, leftPos + 201, topPos + imageHeight, 0xFF000000);
        drawQueueLabels(graphics);
        drawQueueList(graphics);
        drawLearnableList(graphics);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        renderBg(graphics, partialTick, mouseX, mouseY);
    }


    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void onClose() {
        returnToStationScreen();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256 || minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            returnToStationScreen();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void returnToStationScreen() {
        minecraft.setScreen(new ResearchStationScreen(menu, minecraft.player.getInventory(), title));
    }
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int localX = (int) mouseX - leftPos;
            int localY = (int) mouseY - topPos;
            int removeIndex = getRemoveButtonAt(localX, localY);
            if (removeIndex >= 0) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 100 + removeIndex);
                pressedButton = 100 + removeIndex;
                playClick();
                return true;
            }
            int addIndex = getAddButtonAt(localX, localY);
            if (addIndex >= 0) {
                ResearchGoal goal = menu.getLearnableResearch().get(addIndex);
                int registryIndex = getRegistryIndex(goal);
                if (registryIndex >= 0) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, registryIndex);
                    pressedButton = registryIndex;
                    playClick();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        pressedButton = -1;
        return false;
    }

    private void drawQueueLabels(GuiGraphics graphics) {
        graphics.drawString(font, Component.literal("Queued Research"), leftPos + 8, topPos + 8, TEXT_COLOR, false);
        graphics.drawString(font, Component.literal("Learnable Research"), leftPos + 248, topPos + 8, TEXT_COLOR, false);
    }

    private void drawQueueList(GuiGraphics graphics) {
        List<String> queued = menu.getQueuedResearch();
        for (int i = 0; i < queued.size() && i < 14; i++) {
            ResearchGoal goal = menu.getQueuedGoal(i);
            int y = 48 + i * 14;
            graphics.drawString(font, Component.literal(goal == null ? queued.get(i) : goal.displayName()), leftPos + 8, topPos + y + 2, TEXT_COLOR, false);
            drawTinyButton(graphics, 168, y, Component.literal("-"), pressedButton == 100 + i);
        }
    }

    private void drawLearnableList(GuiGraphics graphics) {
        List<ResearchGoal> learnable = menu.getLearnableResearch();
        for (int i = 0; i < learnable.size() && i < 14; i++) {
            ResearchGoal goal = learnable.get(i);
            int y = 48 + i * 14;
            graphics.drawString(font, Component.literal(goal.displayName()), leftPos + 208, topPos + y + 2, TEXT_COLOR, false);
            drawTinyButton(graphics, 368, y, Component.literal("+"), pressedButton == getRegistryIndex(goal));
        }
    }

    private int getRemoveButtonAt(int x, int y) {
        List<String> queued = menu.getQueuedResearch();
        for (int i = 0; i < queued.size() && i < 14; i++) {
            if (inside(x, y, 168, 48 + i * 14, 12, 12)) {
                return i;
            }
        }
        return -1;
    }

    private int getAddButtonAt(int x, int y) {
        List<ResearchGoal> learnable = menu.getLearnableResearch();
        for (int i = 0; i < learnable.size() && i < 14; i++) {
            if (inside(x, y, 368, 48 + i * 14, 12, 12)) {
                return i;
            }
        }
        return -1;
    }

    private int getRegistryIndex(ResearchGoal goal) {
        int index = 0;
        for (ResearchGoal candidate : ResearchRegistry.all()) {
            if (candidate.id().equals(goal.id())) {
                return index;
            }
            index++;
        }
        return -1;
    }

    private boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    private void playClick() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void drawTinyButton(GuiGraphics graphics, int x, int y, Component label, boolean pressed) {
        drawNineSlice(graphics, WIDGETS, x, y, 12, 12, 0, pressed ? 80 : 40, 256, 40);
        int textWidth = font.width(label);
        graphics.drawString(font, label, leftPos + x + (12 - textWidth) / 2, topPos + y + 2, TEXT_COLOR, false);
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