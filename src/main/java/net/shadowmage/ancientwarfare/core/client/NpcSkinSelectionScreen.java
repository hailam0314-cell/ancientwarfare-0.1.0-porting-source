package net.shadowmage.ancientwarfare.core.client;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.shadowmage.ancientwarfare.core.entity.NpcBaseEntity;
import net.shadowmage.ancientwarfare.core.forge.AWCoreNetwork;

public class NpcSkinSelectionScreen extends Screen {
    private static final int PANEL_WIDTH = 352;
    private static final int PANEL_HEIGHT = 196;
    private static final int PREVIEW_X = 16;
    private static final int PREVIEW_Y = 42;
    private static final int PREVIEW_WIDTH = 130;
    private static final int PREVIEW_HEIGHT = 112;
    private static final int LIST_X = 162;
    private static final int LIST_Y = 56;
    private static final int LIST_WIDTH = 172;
    private static final int LIST_HEIGHT = 108;
    private static final int ROW_HEIGHT = 12;
    private static final int SCROLLBAR_WIDTH = 8;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int MUTED_TEXT_COLOR = 0xFFBDBDBD;

    private final NpcInventoryScreen parent;
    private final int npcEntityId;
    private final String initialSkinName;
    private boolean alexModel;
    private EditBox skinNameBox;
    private int scrollOffset;
    private boolean draggingScrollbar;

    public NpcSkinSelectionScreen(NpcInventoryScreen parent, int npcEntityId, String initialSkinName, boolean alexModel) {
        super(Component.translatable("container.ancientwarfare.npc_skin"));
        this.parent = parent;
        this.npcEntityId = npcEntityId;
        this.initialSkinName = initialSkinName == null ? "" : initialSkinName;
        this.alexModel = alexModel;
    }

    @Override
    protected void init() {
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - PANEL_HEIGHT) / 2;
        skinNameBox = new EditBox(font, left + LIST_X, top + 31, LIST_WIDTH, 18, Component.translatable("guistrings.npc.skin_search"));
        skinNameBox.setMaxLength(128);
        skinNameBox.setValue(initialSkinName);
        addRenderableWidget(skinNameBox);
        setInitialFocus(skinNameBox);

        addRenderableWidget(Button.builder(Component.translatable("guistrings.npc.skin_custom"), button -> setSearchPrefix("custom"))
                .bounds(left + 16, top + 160, 58, 20)
                .build());
        addRenderableWidget(Button.builder(alexButtonLabel(), button -> {
                    alexModel = !alexModel;
                    button.setMessage(alexButtonLabel());
                })
                .bounds(left + 80, top + 160, 58, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("guistrings.npc.skin_apply"), button -> applySkin(skinNameBox.getValue()))
                .bounds(left + 162, top + 169, 52, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("guistrings.npc.skin_default"), button -> applySkin(""))
                .bounds(left + 220, top + 169, 52, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("guistrings.npc.back"), button -> minecraft.setScreen(parent))
                .bounds(left + 278, top + 169, 52, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - PANEL_HEIGHT) / 2;
        List<String> matches = filteredSkins();
        clampScroll(matches);

        drawPanel(graphics, left, top);
        graphics.drawString(font, title, left + 10, top + 10, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.npc.skin_preview"), left + PREVIEW_X, top + 28, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("guistrings.npc.skin_search"), left + LIST_X, top + 21, TEXT_COLOR, false);

        drawPreview(graphics, left, top, previewSkin(matches), mouseX, mouseY);
        drawSkinList(graphics, left, top, matches, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (!skinNameBox.getValue().isBlank() && !NpcSkinRegistry.hasSkin(skinNameBox.getValue()) && matches.isEmpty()) {
            graphics.drawString(font, Component.translatable("guistrings.npc.skin_unknown"), left + LIST_X, top + 44, 0xFFFF7777, false);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            applySkin(skinNameBox.getValue());
            return true;
        }
        boolean handled = super.keyPressed(keyCode, scanCode, modifiers);
        clampScroll(filteredSkins());
        return handled;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        boolean handled = super.charTyped(codePoint, modifiers);
        scrollOffset = 0;
        return handled;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - PANEL_HEIGHT) / 2;
        if (button == 0 && isInside(mouseX, mouseY, scrollbarX(left), scrollbarY(top), SCROLLBAR_WIDTH, scrollbarHeight())) {
            draggingScrollbar = true;
            List<String> matches = filteredSkins();
            updateScrollFromMouse(mouseY, matches);
            return true;
        }
        if (isInside(mouseX, mouseY, left + LIST_X, top + LIST_Y, LIST_WIDTH - SCROLLBAR_WIDTH - 2, LIST_HEIGHT)) {
            List<String> matches = filteredSkins();
            int index = scrollOffset + ((int) mouseY - (top + LIST_Y)) / ROW_HEIGHT;
            if (index >= 0 && index < matches.size()) {
                skinNameBox.setValue(matches.get(index));
                scrollOffset = Math.min(scrollOffset, Math.max(0, matches.size() - visibleRows()));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && draggingScrollbar) {
            updateScrollFromMouse(mouseY, filteredSkins());
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingScrollbar) {
            draggingScrollbar = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - PANEL_HEIGHT) / 2;
        if (isInside(mouseX, mouseY, left + LIST_X, top + LIST_Y, LIST_WIDTH, LIST_HEIGHT)) {
            List<String> matches = filteredSkins();
            scrollOffset -= (int) Math.signum(delta);
            clampScroll(matches);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void drawPanel(GuiGraphics graphics, int left, int top) {
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xDD1F1F1F);
        graphics.fill(left + 1, top + 1, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, 0xDD4B4B4B);
        graphics.fill(left + 3, top + 3, left + PANEL_WIDTH - 3, top + PANEL_HEIGHT - 3, 0xDD2B2B2B);
        graphics.fill(left + PREVIEW_X, top + PREVIEW_Y, left + PREVIEW_X + PREVIEW_WIDTH, top + PREVIEW_Y + PREVIEW_HEIGHT, 0xAA121212);
        graphics.fill(left + LIST_X, top + LIST_Y, left + LIST_X + LIST_WIDTH, top + LIST_Y + LIST_HEIGHT, 0xAA121212);
    }

    private void drawSkinList(GuiGraphics graphics, int left, int top, List<String> matches, int mouseX, int mouseY) {
        int rows = visibleRows();
        String selected = skinNameBox.getValue().trim();
        if (matches.isEmpty()) {
            graphics.drawString(font, Component.translatable("guistrings.npc.skin_no_matches"), left + LIST_X + 5, top + LIST_Y + 5, MUTED_TEXT_COLOR, false);
            return;
        }
        int listRight = left + LIST_X + LIST_WIDTH;
        for (int row = 0; row < rows; row++) {
            int index = scrollOffset + row;
            if (index >= matches.size()) {
                break;
            }
            String skinName = matches.get(index);
            int rowX = left + LIST_X + 2;
            int rowY = top + LIST_Y + row * ROW_HEIGHT;
            boolean hovered = isInside(mouseX, mouseY, rowX, rowY, LIST_WIDTH - 9, ROW_HEIGHT);
            boolean active = skinName.equals(selected);
            if (hovered || active) {
                graphics.fill(rowX, rowY, listRight - 8, rowY + ROW_HEIGHT, active ? 0xAA5F744D : 0x665F744D);
            }
            graphics.drawString(font, font.plainSubstrByWidth(skinName, LIST_WIDTH - 17), rowX + 2, rowY + 2, active ? 0xFFE6FFB0 : TEXT_COLOR, false);
        }
        drawScrollbar(graphics, left, top, matches.size());
    }

    private void drawScrollbar(GuiGraphics graphics, int left, int top, int totalRows) {
        int trackX = scrollbarX(left);
        int trackY = scrollbarY(top);
        int trackHeight = scrollbarHeight();
        graphics.fill(trackX, trackY, trackX + 4, trackY + trackHeight, 0xFF383838);
        int maxScroll = Math.max(0, totalRows - visibleRows());
        int thumbHeight = maxScroll == 0 ? trackHeight : Math.max(14, trackHeight * visibleRows() / totalRows);
        int thumbY = maxScroll == 0 ? trackY : trackY + (trackHeight - thumbHeight) * scrollOffset / maxScroll;
        graphics.fill(trackX, thumbY, trackX + 4, thumbY + thumbHeight, 0xFFB6B6B6);
    }

    private void drawPreview(GuiGraphics graphics, int left, int top, String skinName, int mouseX, int mouseY) {
        int centerX = left + PREVIEW_X + PREVIEW_WIDTH / 2;
        int centerY = top + PREVIEW_Y + PREVIEW_HEIGHT - 18;
        if (minecraft.level != null) {
            net.minecraft.world.entity.Entity entity = minecraft.level.getEntity(npcEntityId);
            if (entity instanceof NpcBaseEntity npc) {
                String oldSkin = npc.getSkinName();
                boolean oldAlex = npc.isAlexModel();
                npc.setSkinName(skinName == null ? "" : skinName);
                npc.setAlexModel(alexModel);
                try {
                    InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, centerX, centerY, 28,
                            centerX - mouseX, mouseY - centerY, npc);
                } finally {
                    npc.setSkinName(oldSkin);
                    npc.setAlexModel(oldAlex);
                }
                graphics.drawString(font, font.plainSubstrByWidth(skinName == null ? "" : skinName, PREVIEW_WIDTH - 10),
                        left + PREVIEW_X + 5, top + PREVIEW_Y + PREVIEW_HEIGHT - 12, TEXT_COLOR, false);
                return;
            }
        }
        graphics.drawString(font, Component.translatable("guistrings.npc.skin_preview_empty"),
                left + PREVIEW_X + 12, top + PREVIEW_Y + 48, MUTED_TEXT_COLOR, false);
    }

    private List<String> filteredSkins() {
        String query = skinNameBox == null ? "" : skinNameBox.getValue().trim().toLowerCase(Locale.ROOT);
        List<String> names = NpcSkinRegistry.skinNames();
        if (query.isEmpty()) {
            return names;
        }
        return names.stream()
                .filter(name -> name.toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    private String previewSkin(List<String> matches) {
        String selected = skinNameBox.getValue().trim();
        if (NpcSkinRegistry.hasSkin(selected)) {
            return selected;
        }
        return matches.isEmpty() ? "" : matches.get(0);
    }

    private int visibleRows() {
        return LIST_HEIGHT / ROW_HEIGHT;
    }

    private void clampScroll(List<String> matches) {
        int maxScroll = Math.max(0, matches.size() - visibleRows());
        if (scrollOffset < 0) {
            scrollOffset = 0;
        } else if (scrollOffset > maxScroll) {
            scrollOffset = maxScroll;
        }
    }

    private boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    private void applySkin(String skinName) {
        AWCoreNetwork.sendSetNpcSkin(npcEntityId, skinName, alexModel);
        minecraft.setScreen(parent);
    }

    private void setSearchPrefix(String prefix) {
        skinNameBox.setValue(prefix);
        scrollOffset = 0;
    }

    private Component alexButtonLabel() {
        return Component.translatable(alexModel ? "guistrings.npc.skin_alex_on" : "guistrings.npc.skin_alex_off");
    }

    private int scrollbarX(int left) {
        return left + LIST_X + LIST_WIDTH - 8;
    }

    private int scrollbarY(int top) {
        return top + LIST_Y + 2;
    }

    private int scrollbarHeight() {
        return LIST_HEIGHT - 4;
    }

    private void updateScrollFromMouse(double mouseY, List<String> matches) {
        int maxScroll = Math.max(0, matches.size() - visibleRows());
        if (maxScroll == 0) {
            scrollOffset = 0;
            return;
        }
        int top = (height - PANEL_HEIGHT) / 2;
        int trackY = scrollbarY(top);
        int trackHeight = scrollbarHeight();
        int thumbHeight = Math.max(14, trackHeight * visibleRows() / matches.size());
        double ratio = (mouseY - trackY - thumbHeight / 2.0D) / Math.max(1, trackHeight - thumbHeight);
        scrollOffset = (int) Math.round(Math.max(0.0D, Math.min(1.0D, ratio)) * maxScroll);
    }
}
