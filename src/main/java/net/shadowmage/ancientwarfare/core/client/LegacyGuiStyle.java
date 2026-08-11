package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;

/** Shared renderer for the 1.20 Ancient Warfare GUI style. */
public final class LegacyGuiStyle {
    public static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    public static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");

    private LegacyGuiStyle() {}

    public static void background(GuiGraphics graphics, int left, int top, int width, int height) {
        graphics.fill(left, top, left + width, top + height, 0xFFC6C6C6);
        graphics.blit(BACKGROUND, left, top, 0, 0, width, Math.min(height, 240), 256, 240);
    }

    public static void slot(GuiGraphics graphics, int left, int top, int x, int y) {
        graphics.blit(WIDGETS, left + x - 1, top + y - 1, 152, 120, 18, 18, 256, 256);
    }

    public static void slots(GuiGraphics graphics, int left, int top, int x, int y, int columns, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                slot(graphics, left, top, x + col * 18, y + row * 18);
            }
        }
    }

    public static void arrow(GuiGraphics graphics, int left, int top, int x, int y, boolean right) {
        graphics.blit(WIDGETS, left + x, top + y, right ? 200 : 170, 121, 10, 16, 256, 256);
    }

    public static void button(GuiGraphics graphics, int left, int top, int x, int y, int width, int height, int mouseX, int mouseY) {
        int u = mouseX >= left + x && mouseX < left + x + width && mouseY >= top + y && mouseY < top + y + height ? 80 : 40;
        nineSlice(graphics, left, top, x, y, width, height, 0, u, 256, 40);
    }

    public static void buttonWithText(GuiGraphics graphics, Font font, int left, int top, int x, int y, int width, int height, Component label, int mouseX, int mouseY) {
        button(graphics, left, top, x, y, width, height, mouseX, mouseY);
        int textWidth = font.width(label);
        float scale = textWidth <= width - 4 ? 1.0F : (float) (width - 4) / textWidth;
        graphics.pose().pushPose();
        graphics.pose().translate(left + x + (scale == 1.0F ? (width - textWidth) / 2.0F : 2.0F), top + y + Math.max(1.0F, (height - 8.0F) / 2.0F), 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, label, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popPose();
    }

    public static void nineSlice(GuiGraphics graphics, int left, int top, int x, int y, int width, int height, int u, int v, int textureWidth, int textureHeight) {
        int halfWidth = width / 2;
        int halfHeight = height / 2;
        int rightWidth = width - halfWidth;
        int bottomHeight = height - halfHeight;
        int rightU = u + textureWidth - rightWidth;
        int bottomV = v + textureHeight - bottomHeight;
        graphics.blit(WIDGETS, left + x, top + y, u, v, halfWidth, halfHeight, 256, 256);
        graphics.blit(WIDGETS, left + x + halfWidth, top + y, rightU, v, rightWidth, halfHeight, 256, 256);
        graphics.blit(WIDGETS, left + x, top + y + halfHeight, u, bottomV, halfWidth, bottomHeight, 256, 256);
        graphics.blit(WIDGETS, left + x + halfWidth, top + y + halfHeight, rightU, bottomV, rightWidth, bottomHeight, 256, 256);
    }
}
