package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Second-level structure picker for the drafting station. */
public class DraftingStationSelectScreen extends Screen {
    private final DraftingStationScreen parent;
    private int scroll;

    public DraftingStationSelectScreen(DraftingStationScreen parent) {
        super(Component.translatable("gui.ancientwarfare.drafting.select"));
        this.parent = parent;
    }

    @Override protected void init() { rebuildButtons(); }

    private void rebuildButtons() {
        clearWidgets();
        int total = parent.getMenu().templateCount();
        int visible = Math.min(12, Math.max(0, total - scroll));
        for (int i = 0; i < visible; i++) {
            int index = scroll + i;
            addRenderableWidget(Button.builder(Component.literal(parent.getMenu().templateNames().get(index)), button -> {
                parent.chooseTemplate(index);
                minecraft.setScreen(parent);
            }).bounds((width - 400) / 2 + 28, 36 + i * 22, 344, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.drafting.back"), button -> minecraft.setScreen(parent))
                .bounds((width - 400) / 2 + 28, 300, 100, 20).build());
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int max = Math.max(0, parent.getMenu().templateCount() - 12);
        int next = Math.max(0, Math.min(max, scroll - (int) Math.signum(delta)));
        if (next != scroll) { scroll = next; rebuildButtons(); }
        return true;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = (width - 400) / 2;
        graphics.fill(left, 14, left + 400, 330, 0xF0181C23);
        graphics.renderOutline(left, 14, 400, 316, 0xFF657386);
        graphics.drawString(font, title, left + 28, 26, 0xFFF2F4F7, false);
        graphics.drawString(font, Component.literal((scroll + 1) + " - " + Math.min(scroll + 12, parent.getMenu().templateCount()) + " / " + parent.getMenu().templateCount()), left + 250, 26, 0xFFAAB4C0, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
