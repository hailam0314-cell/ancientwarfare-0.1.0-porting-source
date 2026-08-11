package net.shadowmage.ancientwarfare.core.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.common.npc.BardTrack;
import net.shadowmage.ancientwarfare.core.forge.AWCoreNetwork;
import net.shadowmage.ancientwarfare.core.menu.BardMusicMenu;

/** Compact, self-drawn bard track editor with non-overlapping controls. */
public class BardMusicScreen extends AbstractContainerScreen<BardMusicMenu> {
    private static final int PANEL_WIDTH = 320;
    private static final int PANEL_HEIGHT = 240;
    private static final int LIST_X = 7;
    private static final int LIST_Y = 24;
    private static final int LIST_WIDTH = 306;
    private static final int LIST_HEIGHT = 164;
    private static final int CARD_HEIGHT = 76;
    private static final int CARD_GAP = 4;
    private static final int TEXT = 0xFFF3F3F3;
    private static final int MUTED = 0xFFB8B8B8;
    private static final int GREEN = 0xFFB9E58A;
    private static final int RED = 0xFFE09A9A;

    private final List<MutableTrack> tracks = new ArrayList<>();
    private final List<EditBox> fields = new ArrayList<>();
    private int scrollOffset;
    private int expandedFileRow = -1;
    private int pressedButton = -1;

    public BardMusicScreen(BardMusicMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = PANEL_WIDTH;
        imageHeight = PANEL_HEIGHT;
        titleLabelX = 10000;
        titleLabelY = 10000;
        inventoryLabelX = 10000;
        inventoryLabelY = 10000;
        for (BardTrack track : menu.getTracks()) {
            tracks.add(new MutableTrack(track));
        }
    }

    @Override
    protected void init() {
        super.init();
        rebuildFields();
    }

    private void rebuildFields() {
        clearWidgets();
        fields.clear();
        int visible = visibleRows();
        for (int row = 0; row < visible; row++) {
            int index = scrollOffset + row;
            if (index >= tracks.size()) break;
            MutableTrack track = tracks.get(index);
            int y = topPos + LIST_Y + row * (CARD_HEIGHT + CARD_GAP);
            addTextField(track, index, leftPos + 42, y + 16, 145, track.fileName, value -> track.fileName = value);
            addTextField(track, index, leftPos + 42, y + 40, 145, track.displayName, value -> track.displayName = value);
            addNumberField(leftPos + 220, y + 16, 35, track.durationSeconds, value -> track.durationSeconds = value);
            addNumberField(leftPos + 220, y + 36, 35, track.introSilenceSeconds, value -> track.introSilenceSeconds = value);
            addNumberField(leftPos + 220, y + 56, 35, track.outroSilenceSeconds, value -> track.outroSilenceSeconds = value);
            addNumberField(leftPos + 264, y + 16, 40, track.loops, value -> track.loops = value);
        }
    }

    private void addTextField(MutableTrack track, int index, int x, int y, int width, String value, StringSetter setter) {
        EditBox box = new EditBox(font, x, y, width, 16, Component.empty());
        box.setMaxLength(128);
        box.setValue(value);
        box.setResponder(setter::set);
        addRenderableWidget(box);
        fields.add(box);
    }

    private void addNumberField(int x, int y, int width, int value, IntSetter setter) {
        EditBox box = new EditBox(font, x, y, width, 16, Component.empty());
        box.setMaxLength(4);
        box.setValue(Integer.toString(value));
        box.setResponder(valueText -> {
            try {
                setter.set(Integer.parseInt(valueText));
            } catch (NumberFormatException ignored) {
                // Keep the editable value while the user is typing.
            }
        });
        addRenderableWidget(box);
        fields.add(box);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawPanel(graphics);
        drawHeader(graphics);
        drawCards(graphics, mouseX, mouseY);
        drawFooter(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (expandedFileRow >= scrollOffset && expandedFileRow < scrollOffset + visibleRows()) {
            drawFileList(graphics, expandedFileRow, mouseX, mouseY);
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void drawPanel(GuiGraphics graphics) {
        graphics.fill(leftPos, topPos, leftPos + PANEL_WIDTH, topPos + PANEL_HEIGHT, 0xFF171717);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + PANEL_WIDTH - 1, topPos + PANEL_HEIGHT - 1, 0xFF474747);
        graphics.fill(leftPos + 3, topPos + 3, leftPos + PANEL_WIDTH - 3, topPos + PANEL_HEIGHT - 3, 0xFF292929);
        graphics.fill(leftPos + LIST_X, topPos + LIST_Y, leftPos + LIST_X + LIST_WIDTH, topPos + LIST_Y + LIST_HEIGHT, 0xFF111111);
        graphics.fill(leftPos + 6, topPos + 194, leftPos + PANEL_WIDTH - 6, topPos + 232, 0xFF202020);
    }

    private void drawHeader(GuiGraphics graphics) {
        drawCenteredFitted(graphics, Component.translatable("container.ancientwarfare.bard_music"), 8, 8, 304, 12, TEXT);
    }

    private void drawCards(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.enableScissor(leftPos + LIST_X, topPos + LIST_Y, leftPos + LIST_X + LIST_WIDTH, topPos + LIST_Y + LIST_HEIGHT);
        if (tracks.isEmpty()) {
            drawCenteredFitted(graphics, Component.literal("No tracks"), LIST_X + 4, LIST_Y + 65, LIST_WIDTH - 8, 14, MUTED);
        }
        for (int row = 0; row < visibleRows(); row++) {
            int index = scrollOffset + row;
            if (index >= tracks.size()) break;
            int y = LIST_Y + row * (CARD_HEIGHT + CARD_GAP);
            MutableTrack track = tracks.get(index);
            graphics.fill(leftPos + LIST_X + 2, topPos + y, leftPos + LIST_X + LIST_WIDTH - 4, topPos + y + CARD_HEIGHT, 0xFF303030);
            graphics.fill(leftPos + LIST_X + 2, topPos + y, leftPos + LIST_X + 5, topPos + y + CARD_HEIGHT, 0xFF6F8B54);
            drawLabel(graphics, "#" + (index + 1), LIST_X + 10, y + 7, TEXT);
            drawLabel(graphics, "FILE", 10, y + 20, MUTED);
            drawLabel(graphics, "NAME", 10, y + 44, MUTED);
            drawLabel(graphics, "DUR", 190, y + 20, MUTED);
            drawLabel(graphics, "IN", 194, y + 40, MUTED);
            drawLabel(graphics, "OUT", 190, y + 60, MUTED);
            drawLabel(graphics, "LOOP", 264, y + 7, MUTED);
            drawButton(graphics, 264, y + 40, 18, 16, Component.literal("X"), pressedButton == removeButton(index), mouseX, mouseY, RED);
            drawButton(graphics, 284, y + 40, 20, 16, Component.literal("..."), pressedButton == fileButton(index), mouseX, mouseY, TEXT);
        }
        graphics.disableScissor();
    }

    private void drawFileList(GuiGraphics graphics, int index, int mouseX, int mouseY) {
        int row = index - scrollOffset;
        int x = LIST_X + 38;
        int y = LIST_Y + row * (CARD_HEIGHT + CARD_GAP) + 12;
        List<String> files = BardMusicLibrary.availableTracks();
        int height = Math.min(6, files.size()) * 18 + 4;
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 200.0F);
        graphics.fill(leftPos + x - 3, topPos + y - 3, leftPos + x + 190, topPos + y + height, 0xFF050505);
        for (int i = 0; i < Math.min(6, files.size()); i++) {
            String file = files.get(i);
            int rowY = y + i * 18;
            boolean hovered = inside(mouseX - leftPos, mouseY - topPos, x, rowY, 184, 17);
            graphics.fill(leftPos + x, topPos + rowY, leftPos + x + 184, topPos + rowY + 17,
                    pressedButton == fileChoiceButton(index, i) ? 0xFF66834D : hovered ? 0xFF526B42 : 0xFF474747);
            drawCenteredFitted(graphics, Component.literal(font.plainSubstrByWidth(file, 176)), x + 3, rowY + 1, 178, 15, TEXT);
        }
        if (files.isEmpty()) {
            drawCenteredFitted(graphics, Component.literal("No audio files"), x, y, 184, 17, MUTED);
        }
        graphics.pose().popPose();
    }

    private void drawFooter(GuiGraphics graphics, int mouseX, int mouseY) {
        drawButton(graphics, 10, 204, 82, 18, Component.literal("Add track"), pressedButton == ADD_BUTTON, mouseX, mouseY, TEXT);
        drawButton(graphics, 178, 204, 62, 18, Component.literal("Save"), pressedButton == SAVE_BUTTON, mouseX, mouseY, GREEN);
        drawButton(graphics, 244, 204, 66, 18, Component.literal("Back"), pressedButton == BACK_BUTTON, mouseX, mouseY, TEXT);
        drawCenteredFitted(graphics, Component.literal("Mouse wheel: browse tracks"), 10, 224, 300, 8, MUTED);
    }

    private void drawLabel(GuiGraphics graphics, String text, int x, int y, int color) {
        graphics.drawString(font, text, leftPos + x, topPos + y, color, false);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int width, int height, Component label, boolean pressed,
                            int mouseX, int mouseY, int textColor) {
        boolean hovered = inside(mouseX - leftPos, mouseY - topPos, x, y, width, height);
        int fill = pressed ? 0xFF66834D : hovered ? 0xFF526B42 : 0xFF474747;
        graphics.fill(leftPos + x, topPos + y, leftPos + x + width, topPos + y + height, 0xFF111111);
        graphics.fill(leftPos + x + 1, topPos + y + 1, leftPos + x + width - 1, topPos + y + height - 1, fill);
        drawCenteredFitted(graphics, label, x + 2, y + 1, width - 4, height - 2, textColor);
    }

    private void drawCenteredFitted(GuiGraphics graphics, Component text, int x, int y, int width, int height, int color) {
        int textWidth = font.width(text);
        float scale = textWidth <= width ? 1.0F : (float) width / textWidth;
        int scaledWidth = Math.round(textWidth * scale);
        int scaledHeight = Math.round(font.lineHeight * scale);
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + x + (width - scaledWidth) / 2.0F, topPos + y + (height - scaledHeight) / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int id = buttonAt(mouseX - leftPos, mouseY - topPos);
        if (id < 0) return super.mouseClicked(mouseX, mouseY, button);
        pressedButton = id;
        if (id == ADD_BUTTON) {
            tracks.add(new MutableTrack(BardTrack.blank()));
            scrollOffset = Math.max(0, tracks.size() - visibleRows());
            rebuildFields();
        } else if (id == SAVE_BUTTON) {
            save();
        } else if (id == BACK_BUTTON) {
            onClose();
        } else if (id >= FILE_CHOICE_BASE) {
            int index = (id - FILE_CHOICE_BASE) / FILE_CHOICE_STRIDE;
            int choice = (id - FILE_CHOICE_BASE) % FILE_CHOICE_STRIDE;
            List<String> files = BardMusicLibrary.availableTracks();
            if (index >= 0 && index < tracks.size() && choice >= 0 && choice < files.size()) {
                tracks.get(index).fileName = files.get(choice);
                if (tracks.get(index).displayName.isBlank()) tracks.get(index).displayName = stripExtension(files.get(choice));
            }
            expandedFileRow = -1;
            rebuildFields();
        } else if (id >= FILE_BUTTON_BASE) {
            expandedFileRow = id - FILE_BUTTON_BASE == expandedFileRow ? -1 : id - FILE_BUTTON_BASE;
            rebuildFields();
        } else if (id >= REMOVE_BUTTON_BASE) {
            int index = id - REMOVE_BUTTON_BASE;
            if (index >= 0 && index < tracks.size()) tracks.remove(index);
            expandedFileRow = -1;
            scrollOffset = Math.min(scrollOffset, Math.max(0, tracks.size() - visibleRows()));
            rebuildFields();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (inside((int) mouseX - leftPos, (int) mouseY - topPos, LIST_X, LIST_Y, LIST_WIDTH, LIST_HEIGHT)) {
            scrollOffset = Math.max(0, Math.min(Math.max(0, tracks.size() - visibleRows()), scrollOffset - (int) Math.signum(delta)));
            expandedFileRow = -1;
            rebuildFields();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        pressedButton = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private int buttonAt(double x, double y) {
        if (inside((int) x, (int) y, 10, 204, 82, 18)) return ADD_BUTTON;
        if (inside((int) x, (int) y, 178, 204, 62, 18)) return SAVE_BUTTON;
        if (inside((int) x, (int) y, 244, 204, 66, 18)) return BACK_BUTTON;
        for (int row = 0; row < visibleRows(); row++) {
            int index = scrollOffset + row;
            if (index >= tracks.size()) break;
            int y0 = LIST_Y + row * (CARD_HEIGHT + CARD_GAP);
            if (inside((int) x, (int) y, 264, y0 + 40, 18, 16)) return REMOVE_BUTTON_BASE + index;
            if (inside((int) x, (int) y, 284, y0 + 40, 20, 16)) return fileButton(index);
            if (expandedFileRow == index) {
                int fileY = y0 + 12;
                for (int choice = 0; choice < Math.min(6, BardMusicLibrary.availableTracks().size()); choice++) {
                    if (inside((int) x, (int) y, LIST_X + 38, fileY + choice * 18, 184, 17)) return fileChoiceButton(index, choice);
                }
            }
        }
        return -1;
    }

    private static final int ADD_BUTTON = 1;
    private static final int SAVE_BUTTON = 2;
    private static final int BACK_BUTTON = 3;
    private static final int REMOVE_BUTTON_BASE = 100;
    private static final int FILE_BUTTON_BASE = 200;
    private static final int FILE_CHOICE_BASE = 1000;
    private static final int FILE_CHOICE_STRIDE = 16;

    private int removeButton(int index) { return REMOVE_BUTTON_BASE + index; }
    private int fileButton(int index) { return FILE_BUTTON_BASE + index; }
    private int fileChoiceButton(int index, int choice) { return FILE_CHOICE_BASE + index * FILE_CHOICE_STRIDE + choice; }

    private int visibleRows() { return 2; }

    private void save() {
        AWCoreNetwork.sendSetBardTracks(menu.getBardEntityId(), tracks.stream().map(MutableTrack::toTrack).toList());
        onClose();
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot <= 0 ? name : name.substring(0, dot);
    }

    private boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    private interface IntSetter { void set(int value); }
    private interface StringSetter { void set(String value); }

    private static class MutableTrack {
        private String fileName;
        private String displayName;
        private int durationSeconds;
        private int introSilenceSeconds;
        private int outroSilenceSeconds;
        private int loops;

        private MutableTrack(BardTrack track) {
            fileName = track.fileName();
            displayName = track.displayName();
            durationSeconds = track.durationSeconds();
            introSilenceSeconds = track.introSilenceSeconds();
            outroSilenceSeconds = track.outroSilenceSeconds();
            loops = track.loops();
        }

        private BardTrack toTrack() {
            return new BardTrack(fileName, displayName, durationSeconds, introSilenceSeconds, outroSilenceSeconds, loops);
        }
    }
}
