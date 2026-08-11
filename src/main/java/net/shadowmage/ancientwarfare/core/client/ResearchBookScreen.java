package net.shadowmage.ancientwarfare.core.client;

import java.util.ArrayList;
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
import net.shadowmage.ancientwarfare.core.common.engineering.EngineeringRecipe;
import net.shadowmage.ancientwarfare.core.common.engineering.EngineeringRecipeRegistry;
import net.shadowmage.ancientwarfare.core.item.ResearchBookItem;
import net.shadowmage.ancientwarfare.core.menu.ResearchBookMenu;
import net.shadowmage.ancientwarfare.core.research.ResearchGoal;
import net.shadowmage.ancientwarfare.core.research.ResearchRegistry;

public class ResearchBookScreen extends AbstractContainerScreen<ResearchBookMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int LEFT_PANEL_X = 0;
    private static final int RIGHT_PANEL_X = 200;
    private static final int PANEL_Y = 40;
    private static final int PANEL_WIDTH = 200;
    private static final int PANEL_HEIGHT = 200;

    private final List<ResearchGoal> goals = new ArrayList<>(ResearchRegistry.all());
    private boolean researchMode = true;
    private int selectedIndex = 0;
    private int pressedButton = -1;

    public ResearchBookScreen(ResearchBookMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 400;
        this.imageHeight = 240;
        this.titleLabelX = 8;
        this.titleLabelY = 8;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawBackground(graphics);
        drawCheckbox(graphics, 8, 8, researchMode);
        drawPanelSeparator(graphics);
        drawResearchList(graphics);
        drawDetails(graphics);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, Component.literal(researchMode ? "Research Mode" : "Research/Item View"), 28, 12, TEXT_COLOR, false);
        String researcherName = menu.getResearcherName();
        graphics.drawString(font, Component.literal(researcherName.isEmpty() ? "No Researcher" : researcherName), 220, 12, TEXT_COLOR, false);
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
            if (inside(localX, localY, 8, 8, 16, 16)) {
                researchMode = !researchMode;
                playClick();
                return true;
            }
            if (inside(localX, localY, RIGHT_PANEL_X + 8, 210, 160, 12) && canStartSelectedResearch()) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selectedIndex);
                playClick();
                return true;
            }
            int listIndex = getGoalButtonAt(localX, localY);
            if (listIndex >= 0) {
                selectedIndex = listIndex;
                pressedButton = listIndex;
                playClick();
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

    private void drawBackground(GuiGraphics graphics) {
        drawNineSlice(graphics, BACKGROUND, 0, 0, imageWidth, imageHeight, 0, 0, 256, 240);
    }

    private void drawPanelSeparator(GuiGraphics graphics) {
        graphics.fill(leftPos, topPos + PANEL_Y - 2, leftPos + imageWidth, topPos + PANEL_Y, 0xFF000000);
        graphics.fill(leftPos + RIGHT_PANEL_X - 1, topPos + PANEL_Y, leftPos + RIGHT_PANEL_X + 1, topPos + imageHeight, 0xFF000000);
    }

    private void drawResearchList(GuiGraphics graphics) {
        int visible = Math.min(goals.size(), 13);
        for (int i = 0; i < visible; i++) {
            ResearchGoal goal = goals.get(i);
            int y = 48 + i * 14;
            boolean selected = i == selectedIndex;
            drawTexturedButton(graphics, LEFT_PANEL_X + 8, y, 160, 12, Component.literal(goal.displayName()), selected || pressedButton == i);
        }
    }

    private void drawDetails(GuiGraphics graphics) {
        if (goals.isEmpty()) {
            drawTexturedButton(graphics, RIGHT_PANEL_X + 8, 48, 160, 12, Component.literal("No Selection"), false);
            return;
        }
        ResearchGoal goal = goals.get(Math.max(0, Math.min(selectedIndex, goals.size() - 1)));
        ItemStack book = menu.getResearchBook();
        boolean completed = ResearchBookItem.getCompletedResearch(book).contains(goal.id());
        boolean queued = ResearchBookItem.getQueuedResearch(book).contains(goal.id());
        String current = ResearchBookItem.getCurrentResearch(book);
        boolean currentGoal = goal.id().equals(current);

        int x = RIGHT_PANEL_X + 8;
        int y = 48;
        drawTexturedButton(graphics, x, y, 160, 12, Component.literal(goal.displayName()), true);
        y += 24;
        graphics.drawString(font, Component.literal("Status: " + (completed ? "Completed" : currentGoal ? "In Progress" : queued ? "Queued" : goal.canResearch(ResearchBookItem.getCompletedResearch(book)) ? "Available" : "Locked")), leftPos + x, topPos + y, TEXT_COLOR, false);
        y += 14;
        if (currentGoal) {
            graphics.drawString(font, Component.literal("Progress: " + ResearchBookItem.getCurrentProgress(book) + "/" + goal.time()), leftPos + x, topPos + y, TEXT_COLOR, false);
            y += 14;
        }
        if (!goal.dependencies().isEmpty()) {
            graphics.drawString(font, Component.literal("Requires:"), leftPos + x, topPos + y, TEXT_COLOR, false);
            y += 12;
            for (String dep : goal.dependencies()) {
                ResearchGoal dependency = ResearchRegistry.get(dep);
                graphics.drawString(font, Component.literal(dependency == null ? dep : dependency.displayName()), leftPos + x + 8, topPos + y, TEXT_COLOR, false);
                y += 12;
            }
        }
        graphics.drawString(font, Component.literal("Resources:"), leftPos + x, topPos + y, TEXT_COLOR, false);
        y += 14;
        List<ItemStack> resources = goal.resources();
        for (int i = 0; i < resources.size() && i < 9; i++) {
            int slotX = x + (i % 3) * 18;
            int slotY = y + (i / 3) * 18;
            drawDecorativeSlot(graphics, slotX, slotY);
            graphics.renderItem(resources.get(i), leftPos + slotX, topPos + slotY);
            graphics.renderItemDecorations(font, resources.get(i), leftPos + slotX, topPos + slotY);
        }
        y += ((Math.min(resources.size(), 9) + 2) / 3) * 18 + 10;
        drawUnlocks(graphics, goal, x, y);
        if (canStartSelectedResearch()) {
            drawTexturedButton(graphics, RIGHT_PANEL_X + 8, 210, 160, 12, Component.literal("Queue Research"), false);
        }
    }

    private void drawUnlocks(GuiGraphics graphics, ResearchGoal goal, int x, int y) {
        List<EngineeringRecipe> unlocks = EngineeringRecipeRegistry.recipesForResearch(goal.id());
        if (unlocks.isEmpty() || y > 188) {
            return;
        }
        graphics.drawString(font, Component.literal("Unlocks:"), leftPos + x, topPos + y, TEXT_COLOR, false);
        y += 14;
        int max = Math.min(unlocks.size(), 8);
        for (int i = 0; i < max; i++) {
            ItemStack result = unlocks.get(i).result();
            int slotX = x + (i % 4) * 18;
            int slotY = y + (i / 4) * 18;
            drawDecorativeSlot(graphics, slotX, slotY);
            graphics.renderItem(result, leftPos + slotX, topPos + slotY);
            graphics.renderItemDecorations(font, result, leftPos + slotX, topPos + slotY);
        }
        if (unlocks.size() > max) {
            graphics.drawString(font, Component.literal("+" + (unlocks.size() - max) + " more"), leftPos + x + 78, topPos + y + 22, TEXT_COLOR, false);
        }
    }
    private boolean canStartSelectedResearch() {
        if (goals.isEmpty()) {
            return false;
        }
        ResearchGoal goal = goals.get(Math.max(0, Math.min(selectedIndex, goals.size() - 1)));
        ItemStack book = menu.getResearchBook();
        return ResearchBookItem.getCurrentResearch(book) == null
                && !ResearchBookItem.getCompletedResearch(book).contains(goal.id())
                && !ResearchBookItem.getQueuedResearch(book).contains(goal.id())
                && goal.canResearch(ResearchBookItem.getCompletedResearch(book));
    }

    private int getGoalButtonAt(int x, int y) {
        for (int i = 0; i < goals.size() && i < 13; i++) {
            if (inside(x, y, LEFT_PANEL_X + 8, 48 + i * 14, 160, 12)) {
                return i;
            }
        }
        return -1;
    }

    private boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    private void playClick() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void drawTexturedButton(GuiGraphics graphics, int x, int y, int width, int height, Component label, boolean pressed) {
        drawNineSlice(graphics, WIDGETS, x, y, width, height, 0, pressed ? 80 : 40, 256, 40);
        int textWidth = font.width(label);
        graphics.drawString(font, label, leftPos + x + (width - textWidth) / 2, topPos + y + (height - 8) / 2, TEXT_COLOR, false);
    }

    private void drawCheckbox(GuiGraphics graphics, int x, int y, boolean checked) {
        drawNineSlice(graphics, WIDGETS, x, y, 16, 16, checked ? 40 : 0, 160, 40, 40);
    }

    private void drawDecorativeSlot(GuiGraphics graphics, int x, int y) {
        graphics.blit(WIDGETS, leftPos + x - 1, topPos + y - 1, 152, 120, 18, 18);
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