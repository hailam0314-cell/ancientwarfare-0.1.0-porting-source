package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.menu.NpcInventoryMenu;

public class NpcInventoryScreen extends AbstractContainerScreen<NpcInventoryMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibackgroundlarge.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int MUTED_TEXT_COLOR = 0xFFE8E8E8;
    // Coordinates copied from the 1.12 GuiNpcInventory.
    private static final int PLAYER_INV_TOP = 124;
    private static final int BUTTON_X = 84;
    private static final int BUTTON_WIDTH = 75;
    private static final int SKIN_BUTTON_X = 75;
    private static final int SKIN_BUTTON_WIDTH = 95;
    private static final int BUTTON_HEIGHT = 12;
    private static final int BUTTON_SKIN = -100;

    private int pressedButton = -1;

    public NpcInventoryScreen(NpcInventoryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 178;
        // The hotbar starts at y=182 and its 18px slot frame ends at y=200.
        // Keep a small bottom margin so the background fully encloses it.
        this.imageHeight = 202;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 10000;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        drawDecorativeSlot(graphics, 8, 8);
        drawDecorativeSlot(graphics, 8, 26);
        drawDecorativeSlot(graphics, 8, 44);
        drawDecorativeSlot(graphics, 8, 62);
        drawDecorativeSlot(graphics, 8, 80);
        drawDecorativeSlot(graphics, 8, 98);
        drawDecorativeSlot(graphics, 44, 44);
        drawDecorativeSlot(graphics, 44, 62);
        drawDecorativeSlot(graphics, 44, 80);
        drawLegacySlotHints(graphics);
        drawPlayerInventorySlots(graphics);

        // The old name editor occupied x=75..170, y=8..20.
        graphics.fill(leftPos + 75, topPos + 8, leftPos + 170, topPos + 20, 0xFF000000);

        drawTexturedButton(graphics, SKIN_BUTTON_X, 20, SKIN_BUTTON_WIDTH, BUTTON_HEIGHT, menu.getSkinButtonLabel(), pressedButton == BUTTON_SKIN);
        drawTexturedButton(graphics, BUTTON_X, 36, BUTTON_WIDTH, BUTTON_HEIGHT, Component.translatable("guistrings.npc.togglefollow"), pressedButton == NpcInventoryMenu.BUTTON_TOGGLE_FOLLOW);
        drawTexturedButton(graphics, BUTTON_X, 48, BUTTON_WIDTH, BUTTON_HEIGHT, Component.translatable("guistrings.npc.set_home"), pressedButton == NpcInventoryMenu.BUTTON_SET_HOME);
        drawTexturedButton(graphics, BUTTON_X, 60, BUTTON_WIDTH, BUTTON_HEIGHT, Component.translatable("guistrings.npc.clear_home"), pressedButton == NpcInventoryMenu.BUTTON_CLEAR_HOME);
        if (menu.isBard()) {
            drawTexturedButton(graphics, BUTTON_X, 72, BUTTON_WIDTH, BUTTON_HEIGHT, Component.translatable("guistrings.npc.advanced_gui"), pressedButton == NpcInventoryMenu.BUTTON_ADVANCED_GUI);
        }
        if (menu.canRepack(minecraft.player)) {
            drawTexturedButton(graphics, BUTTON_X, 84, BUTTON_WIDTH, BUTTON_HEIGHT, Component.translatable("guistrings.npc.repack"), pressedButton == NpcInventoryMenu.BUTTON_REPACK);
        }
        if (menu.canOpenCreativeGui(minecraft.player)) {
            drawTexturedButton(graphics, BUTTON_X, 96, BUTTON_WIDTH, BUTTON_HEIGHT, Component.translatable("guistrings.npc.creative_gui"), pressedButton == NpcInventoryMenu.BUTTON_CREATIVE_GUI);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, Component.translatable("guistrings.npc.npc_name"), 48, 9, TEXT_COLOR, false);
        drawFittedString(graphics, menu.getNpcDisplayName(), 77, 9, 91);
        graphics.drawString(font, Component.translatable("guistrings.npc.npc_texture"), 48, 21, TEXT_COLOR, false);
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
            if (clicked == BUTTON_SKIN) {
                pressedButton = clicked;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                minecraft.setScreen(new NpcSkinSelectionScreen(this, menu.getNpcEntityId(), menu.getSkinName(), menu.isAlexModel()));
                return true;
            }
            if (clicked >= 0) {
                pressedButton = clicked;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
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

    private int getButtonAt(int x, int y) {
        if (inside(x, y, SKIN_BUTTON_X, 20, SKIN_BUTTON_WIDTH, BUTTON_HEIGHT)) {
            return BUTTON_SKIN;
        }
        if (inside(x, y, BUTTON_X, 36, BUTTON_WIDTH, BUTTON_HEIGHT)) {
            return NpcInventoryMenu.BUTTON_TOGGLE_FOLLOW;
        }
        if (inside(x, y, BUTTON_X, 48, BUTTON_WIDTH, BUTTON_HEIGHT)) {
            return NpcInventoryMenu.BUTTON_SET_HOME;
        }
        if (inside(x, y, BUTTON_X, 60, BUTTON_WIDTH, BUTTON_HEIGHT)) {
            return NpcInventoryMenu.BUTTON_CLEAR_HOME;
        }
        if (menu.canRepack(minecraft.player) && inside(x, y, BUTTON_X, 84, BUTTON_WIDTH, BUTTON_HEIGHT)) {
            return NpcInventoryMenu.BUTTON_REPACK;
        }
        if (menu.isBard() && inside(x, y, BUTTON_X, 72, BUTTON_WIDTH, BUTTON_HEIGHT)) {
            return NpcInventoryMenu.BUTTON_ADVANCED_GUI;
        }
        if (menu.canOpenCreativeGui(minecraft.player) && inside(x, y, BUTTON_X, 96, BUTTON_WIDTH, BUTTON_HEIGHT)) {
            return NpcInventoryMenu.BUTTON_CREATIVE_GUI;
        }
        return -1;
    }

    private boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    private void drawPlayerInventorySlots(GuiGraphics graphics) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawDecorativeSlot(graphics, 8 + col * 18, PLAYER_INV_TOP + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawDecorativeSlot(graphics, 8 + col * 18, PLAYER_INV_TOP + 58);
        }
    }

    private void drawLegacySlotHints(GuiGraphics graphics) {
        ItemStack toolOrWeapon = new ItemStack(menu.isCombatNpc() ? Items.IRON_SWORD : Items.IRON_PICKAXE);
        drawHintItem(graphics, toolOrWeapon, 26, 8);
        drawHintItem(graphics, new ItemStack(AWCoreItems.WOODEN_SHIELD.get()), 26, 26);
        drawHintItem(graphics, new ItemStack(Items.IRON_HELMET), 26, 44);
        drawHintItem(graphics, new ItemStack(Items.IRON_CHESTPLATE), 26, 62);
        drawHintItem(graphics, new ItemStack(Items.IRON_LEGGINGS), 26, 80);
        drawHintItem(graphics, new ItemStack(Items.IRON_BOOTS), 26, 98);
        drawHintItem(graphics, new ItemStack(AWCoreItems.ROUTING_ORDER.get()), 64, 44);
        drawHintItem(graphics, new ItemStack(AWCoreItems.UPKEEP_ORDER.get()), 64, 62);
        drawHintItem(graphics, new ItemStack(Items.BREAD), 64, 80);
    }

    private void drawHintItem(GuiGraphics graphics, ItemStack stack, int x, int y) {
        graphics.renderItem(stack, leftPos + x, topPos + y);
    }

    private void drawDecorativeSlot(GuiGraphics graphics, int x, int y) {
        graphics.blit(WIDGETS, leftPos + x - 1, topPos + y - 1, 152, 120, 18, 18);
    }

    private void drawTexturedButton(GuiGraphics graphics, int x, int y, int width, int height, Component label, boolean pressed) {
        drawNineSlice(graphics, x, y, width, height, 0, pressed ? 80 : 40, 256, 40);
        int textWidth = font.width(label);
        if (textWidth <= width - 6) {
            graphics.drawString(font, label, leftPos + x + (width - textWidth) / 2, topPos + y + (height - 8) / 2, TEXT_COLOR, false);
            return;
        }

        float scale = (float) (width - 6) / textWidth;
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + x + 3, topPos + y + 4, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, label, 0, 0, TEXT_COLOR, false);
        graphics.pose().popPose();
    }

    private void drawFittedString(GuiGraphics graphics, Component text, int x, int y, int maxWidth) {
        int textWidth = font.width(text);
        if (textWidth <= maxWidth) {
            graphics.drawString(font, text, x, y, TEXT_COLOR, false);
            return;
        }
        float scale = (float) maxWidth / textWidth;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + 1, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, TEXT_COLOR, false);
        graphics.pose().popPose();
    }

    private void drawSmallLabel(GuiGraphics graphics, Component text, int x, int y, int maxWidth) {
        int textWidth = font.width(text);
        float scale = textWidth <= maxWidth ? 0.65F : Math.min(0.65F, (float) maxWidth / textWidth);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, MUTED_TEXT_COLOR, false);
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
