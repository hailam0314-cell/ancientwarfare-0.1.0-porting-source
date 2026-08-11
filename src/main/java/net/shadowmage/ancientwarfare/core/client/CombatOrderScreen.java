package net.shadowmage.ancientwarfare.core.client;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.common.npc.CombatOrderData;
import net.shadowmage.ancientwarfare.core.menu.CombatOrderMenu;

public class CombatOrderScreen extends AbstractContainerScreen<CombatOrderMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int ENTRY_TOP = 8;
    private static final int ENTRY_HEIGHT = 12;

    private int pressedButton = -1;

    public CombatOrderScreen(CombatOrderMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 256;
        this.imageHeight = 220;
        this.titleLabelX = 8;
        this.titleLabelY = 8;
        this.inventoryLabelY = 10000;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        List<BlockPos> entries = menu.getEntries();
        graphics.enableScissor(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight);
        for (int i = 0; i < entries.size(); i++) drawEntry(graphics, entries.get(i), i);
        graphics.disableScissor();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        if (menu.getEntries().isEmpty()) {
            graphics.drawString(font, Component.translatable("guistrings.npc.combat_order.empty"), 8, ENTRY_TOP + 2, TEXT_COLOR, false);
        }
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
                CombatOrderData.removeEntry(menu.getCombatOrderStack(), clicked - 10);
                if (minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, clicked);
                }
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

    private void drawEntry(GuiGraphics graphics, BlockPos pos, int index) {
        int y = ENTRY_TOP + index * ENTRY_HEIGHT;
        ItemStack blockStack = blockStack(pos);
        graphics.drawString(font, Component.literal("X:" + pos.getX() + " Y:" + pos.getY() + " Z:" + pos.getZ()), leftPos + 8, topPos + y + 1, TEXT_COLOR, false);
        drawTexturedButton(graphics, 120, y, 12, 12, Component.literal("+"), false);
        drawTexturedButton(graphics, 132, y, 12, 12, Component.literal("-"), false);
        drawTexturedButton(graphics, 144, y, 60, 12, Component.translatable("guistrings.npc.remove_work_point"), pressedButton == CombatOrderMenu.removeButton(index));
    }

    private int getButtonAt(int x, int y) {
        int entryCount = menu.getEntries().size();
        for (int i = 0; i < entryCount; i++) {
            int entryY = ENTRY_TOP + i * ENTRY_HEIGHT;
            if (inside(x, y, 144, entryY, 60, 12)) {
                return CombatOrderMenu.removeButton(i);
            }
        }
        return -1;
    }

    private ItemStack blockStack(BlockPos pos) {
        if (minecraft == null || minecraft.level == null) {
            return new ItemStack(Blocks.GRASS_BLOCK);
        }
        ItemStack stack = new ItemStack(minecraft.level.getBlockState(pos).getBlock());
        return stack.isEmpty() ? new ItemStack(Blocks.BARRIER) : stack;
    }

    private boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    private void drawDecorativeSlot(GuiGraphics graphics, int x, int y) {
        graphics.blit(WIDGETS, leftPos + x - 1, topPos + y - 1, 152, 120, 18, 18);
    }

    private void drawTexturedButton(GuiGraphics graphics, int x, int y, int width, int height, Component label, boolean pressed) {
        drawNineSlice(graphics, x, y, width, height, 0, pressed ? 80 : 40, 256, 40);
        int textWidth = font.width(label);
        float scale = textWidth <= width - 4 ? 1.0F : (float) (width - 4) / textWidth;
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + x + (scale == 1.0F ? (width - textWidth) / 2.0F : 2.0F), topPos + y + 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, label, 0, 0, TEXT_COLOR, false);
        graphics.pose().popPose();
    }

    private void drawNineSlice(GuiGraphics graphics, int x, int y, int width, int height, int u, int v, int texWidth, int texHeight) {
        int halfWidth = width / 2;
        int halfHeight = height / 2;
        graphics.blit(WIDGETS, leftPos + x, topPos + y, u, v, halfWidth, halfHeight);
        graphics.blit(WIDGETS, leftPos + x + halfWidth, topPos + y, u + texWidth - (width - halfWidth), v, width - halfWidth, halfHeight);
        graphics.blit(WIDGETS, leftPos + x, topPos + y + halfHeight, u, v + texHeight - (height - halfHeight), halfWidth, height - halfHeight);
        graphics.blit(WIDGETS, leftPos + x + halfWidth, topPos + y + halfHeight, u + texWidth - (width - halfWidth), v + texHeight - (height - halfHeight), width - halfWidth, height - halfHeight);
    }
}
