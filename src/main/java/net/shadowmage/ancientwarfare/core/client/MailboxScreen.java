package net.shadowmage.ancientwarfare.core.client;
import net.minecraft.client.gui.GuiGraphics; import net.minecraft.client.gui.components.*; import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen; import net.minecraft.network.chat.Component; import net.minecraft.resources.ResourceLocation; import net.minecraft.world.entity.player.Inventory; import net.shadowmage.ancientwarfare.core.AncientWarfareCore; import net.shadowmage.ancientwarfare.core.forge.AWCoreNetwork; import net.shadowmage.ancientwarfare.core.menu.MailboxMenu;
public class MailboxScreen extends AbstractContainerScreen<MailboxMenu>{
 private static final int GUI_W=178, GUI_H=240, SLOT_X=8, GRID_W=162, ROW_H=18;
 private static final int RECEIVE_Y=28, SEND_Y=80, PLAYER_Y=124, HOTBAR_Y=182;
 private static final int BUTTON_X=95, BUTTON_W=75, BUTTON_H=12;
 private static final ResourceLocation BG=new ResourceLocation(AncientWarfareCore.MOD_ID,"textures/gui/guibackgroundlarge.png"); private static final ResourceLocation W=new ResourceLocation(AncientWarfareCore.MOD_ID,"textures/gui/guibuttons1.png");
 public MailboxScreen(MailboxMenu m,Inventory i,Component t){super(m,i,t);imageWidth=GUI_W;imageHeight=GUI_H;titleLabelX=1000;inventoryLabelY=1000;}
 @Override protected void init(){super.init(); int h=imageHeight;
  addRenderableWidget(Button.builder(Component.translatable("guistrings.automation.mailbox_name_select"),b->openNames(false)).bounds(leftPos+BUTTON_X,topPos+8,BUTTON_W,BUTTON_H).build());
  addRenderableWidget(Button.builder(Component.translatable("guistrings.automation.mailbox_target_select"),b->openNames(true)).bounds(leftPos+BUTTON_X,topPos+64,BUTTON_W,BUTTON_H).build());
  addRenderableWidget(Button.builder(Component.translatable("guistrings.inventory.setsides"),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,MailboxMenu.SIDES_BUTTON);}).bounds(leftPos+BUTTON_X,topPos+GUI_H-32,BUTTON_W,BUTTON_H).build());
 }
 private void openNames(boolean target){minecraft.setScreen(target?new MailboxTargetScreen(this,menu.box):new MailboxNameSelectScreen(this,menu.box));}
  @Override protected void renderBg(GuiGraphics g,float pt,int x,int y){g.blit(BG,leftPos,topPos,0,0,imageWidth,imageHeight,256,256); drawGrid(g,RECEIVE_Y,2); drawGrid(g,SEND_Y,2); drawGrid(g,PLAYER_Y,3); drawGrid(g,HOTBAR_Y,1);}
  private void drawGrid(GuiGraphics g,int y,int rows){for(int row=0;row<rows;row++)for(int col=0;col<9;col++)g.blit(W,leftPos+SLOT_X-1+col*ROW_H,topPos+y-1+row*ROW_H,152,120,18,18,256,256);}
 @Override protected void renderLabels(GuiGraphics g,int x,int y){g.drawString(font,Component.literal(menu.box.getMailboxName()),8,8,0x404040,false);g.drawString(font,Component.literal(menu.box.getTargetName()),8,64,0x404040,false);}
}
