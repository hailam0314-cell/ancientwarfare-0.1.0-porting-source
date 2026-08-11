package net.shadowmage.ancientwarfare.core.client;

import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.DraftingStationMenu;

public class DraftingStationScreen extends AbstractContainerScreen<DraftingStationMenu> {
    private static final int TEXT_COLOR = 0xF2F4F7;
    private static final int MUTED_COLOR = 0xAAB4C0;
    private static final int PANEL_COLOR = 0xF0181C23;
    private static final int INNER_COLOR = 0xFF242B34;
    private static final ResourceLocation WIDGETS = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/guibuttons1.png");
    private static final int PLAYER_INV_TOP = 156;
    private int selected;
    private int materialScroll;

    public DraftingStationScreen(DraftingStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 430; imageHeight = 248;
        titleLabelX = 1000; inventoryLabelX = 1000; inventoryLabelY = 1000;
        selected = 0;
    }

    @Override protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.drafting.select"), b -> {
            minecraft.setScreen(new DraftingStationSelectScreen(this));
        }).bounds(leftPos + 14, topPos + 64, 60, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.drafting.start"), b -> {
            if (menu.templateCount() > 0) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 1000);
        }).bounds(leftPos + 104, topPos + 64, 60, 20).build());
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, PANEL_COLOR);
        graphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, 0xFF657386);
        graphics.fill(leftPos + 8, topPos + 8, leftPos + 174, topPos + 84, INNER_COLOR);
        graphics.fill(leftPos + 182, topPos + 8, leftPos + imageWidth - 8, topPos + 228, INNER_COLOR);
        graphics.fill(leftPos + 8, topPos + 88, leftPos + 174, topPos + 152, INNER_COLOR);
        drawSlotGrid(graphics, 8, 94, 9, 3); drawSlot(graphics, 80, 60);
        drawSlotGrid(graphics, 8, PLAYER_INV_TOP, 9, 3); drawSlotGrid(graphics, 8, 214, 9, 1);
        drawMaterials(graphics);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, Component.translatable("gui.ancientwarfare.drafting.title"), 14, 10, TEXT_COLOR, false);
        String name = menu.templateNames().isEmpty() ? Component.translatable("gui.ancientwarfare.drafting.none").getString() : menu.templateNames().get(Math.min(selected, menu.templateNames().size() - 1));
        graphics.drawString(font, Component.translatable("gui.ancientwarfare.drafting.selected"), 14, 26, MUTED_COLOR, false);
        graphics.drawString(font, Component.literal(name.length() > 22 ? name.substring(0, 22) : name), 14, 40, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("gui.ancientwarfare.drafting.output"), 104, 42, MUTED_COLOR, false);
        graphics.drawString(font, Component.translatable("gui.ancientwarfare.drafting.input"), 14, 84, MUTED_COLOR, false);
        graphics.drawString(font, Component.translatable("gui.ancientwarfare.drafting.materials"), 190, 16, TEXT_COLOR, false);
    }

    private void drawMaterials(GuiGraphics graphics) {
        List<DraftingStationMenu.MaterialSummary> materials = menu.materials(selected);
        int maxScroll = Math.max(0, materials.size() - 12); materialScroll = Math.min(materialScroll, maxScroll);
        for (int i = 0; i < 12 && i + materialScroll < materials.size(); i++) {
            var material = materials.get(i + materialScroll); int x = leftPos + 190 + (i % 2) * 112; int y = topPos + 34 + (i / 2) * 28;
            ItemStack stack = material.stack(); graphics.renderItem(stack, x, y); graphics.renderItemDecorations(font, stack, x, y, Integer.toString(material.count()));
            String label = stack.getHoverName().getString(); graphics.drawString(font, label.length() > 13 ? label.substring(0, 13) : label, x + 20, y + 5, TEXT_COLOR, false);
        }
    }
    private void drawSlotGrid(GuiGraphics g, int x, int y, int cols, int rows) { for (int r=0;r<rows;r++) for (int c=0;c<cols;c++) drawSlot(g,x+c*18,y+r*18); }
    private void drawSlot(GuiGraphics g, int x, int y) { g.fill(leftPos+x-1, topPos+y-1, leftPos+x+17, topPos+y+17, 0xFF101419); g.renderOutline(leftPos+x-1, topPos+y-1, 18, 18, 0xFF7B8794); }
    private void clickSound(){minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK,1.0F));}

    public void chooseTemplate(int index) { if (index >= 0 && index < menu.templateCount()) { selected = index; materialScroll = 0; minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index); } }
    public int selectedIndex() { return selected; }
    public DraftingStationMenu getMenu() { return menu; }
    @Override public boolean mouseScrolled(double mouseX,double mouseY,double delta){if(mouseX>=leftPos+182&&mouseY>=topPos+8&&mouseY<topPos+228){materialScroll=Math.max(0,Math.min(Math.max(0,menu.materials(selected).size()-12),materialScroll-(int)Math.signum(delta)));return true;}return super.mouseScrolled(mouseX,mouseY,delta);}
    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partialTick){renderBackground(graphics);super.render(graphics,mouseX,mouseY,partialTick);renderTooltip(graphics,mouseX,mouseY);}
}
