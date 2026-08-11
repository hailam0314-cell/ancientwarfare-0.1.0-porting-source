package net.shadowmage.ancientwarfare.core.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.forge.AWCoreNetwork;
import net.shadowmage.ancientwarfare.core.menu.StructureScannerMenu;

public class StructureScannerScreen extends AbstractContainerScreen<StructureScannerMenu> {
    private EditBox name;
    private EditBox deleteName;
    public StructureScannerScreen(StructureScannerMenu menu, Inventory inventory, Component title){super(menu,inventory,title);imageWidth=300;imageHeight=194;}
    @Override protected void init(){super.init();name=new EditBox(font,leftPos+24,topPos+78,252,20,Component.translatable("gui.ancientwarfare.structure_scanner.name"));name.setTextColor(0xFFFFFFFF);name.setValue("My Structure");addRenderableWidget(name);addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.structure_scanner.save"),b->AWCoreNetwork.sendSaveStructureScan(menu.pos(),name.getValue())).bounds(leftPos+84,topPos+104,132,20).build());
        deleteName=new EditBox(font,leftPos+24,topPos+146,174,20,Component.translatable("gui.ancientwarfare.structure_scanner.delete"));deleteName.setTextColor(0xFFFFFFFF);addRenderableWidget(deleteName);
        addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.structure_scanner.delete"),b->AWCoreNetwork.sendManageStructureTemplate(menu.pos(),deleteName.getValue(),true)).bounds(leftPos+204,topPos+146,72,20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.structure_scanner.reset"),b->AWCoreNetwork.sendManageStructureTemplate(menu.pos(),"",false)).bounds(leftPos+84,topPos+170,132,20).build());}
    @Override protected void renderBg(GuiGraphics graphics,float partial,int mouseX,int mouseY){graphics.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xF0181B20);graphics.fill(leftPos+8,topPos+28,leftPos+imageWidth-8,topPos+imageHeight-8,0xFF252A31);graphics.renderOutline(leftPos,topPos,imageWidth,imageHeight,0xFF9A7440);}
    private String coords(net.minecraft.core.BlockPos p){return p==null?"-":p.getX()+", "+p.getY()+", "+p.getZ();}
    @Override protected void renderLabels(GuiGraphics graphics,int mouseX,int mouseY){graphics.drawString(font,title,12,10,0xFFF4E6C8,false);graphics.drawString(font,Component.translatable("gui.ancientwarfare.structure_scanner.help"),16,28,0xFFD8D8D8,false);graphics.drawString(font,"First: "+coords(menu.firstPos()),16,42,0xFFE8E8E8,false);graphics.drawString(font,"Second: "+coords(menu.secondPos()),16,54,0xFFE8E8E8,false);graphics.drawString(font,"Origin: "+coords(menu.buildOrigin()),16,66,0xFFE8E8E8,false);if(menu.firstPos()!=null&&menu.secondPos()!=null){int x=Math.abs(menu.firstPos().getX()-menu.secondPos().getX())+1,y=Math.abs(menu.firstPos().getY()-menu.secondPos().getY())+1,z=Math.abs(menu.firstPos().getZ()-menu.secondPos().getZ())+1;graphics.drawString(font,"Size: "+x+" x "+y+" x "+z+" ("+(long)x*y*z+")",16,116,0xFFF4E6C8,false);}graphics.drawString(font,"Templates: "+menu.templateNames().size(),16,136,0xFFC8C8C8,false);}
    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partial){renderBackground(graphics);super.render(graphics,mouseX,mouseY,partial);renderTooltip(graphics,mouseX,mouseY);}
}
