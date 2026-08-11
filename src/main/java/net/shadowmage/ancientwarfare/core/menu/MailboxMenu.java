package net.shadowmage.ancientwarfare.core.menu;
import net.minecraft.world.entity.player.*; import net.minecraft.world.inventory.*; import net.minecraft.world.item.ItemStack; import net.shadowmage.ancientwarfare.core.common.registry.*; import net.shadowmage.ancientwarfare.core.tile.MailboxBlockEntity;
public class MailboxMenu extends AbstractContainerMenu { public final MailboxBlockEntity box;
 public static final int SIDES_BUTTON=0;
 public MailboxMenu(int id,Inventory inv,MailboxBlockEntity b){super(AWCoreRegistryAccess.menu(AWCoreIds.MAILBOX),id);box=b;
  for(int i=0;i<18;i++)addSlot(new Slot(b.sendContainer(),i,8+(i%9)*18,28+(i/9)*18));
  for(int i=0;i<18;i++)addSlot(new Slot(b.receivedContainer(),i,8+(i%9)*18,80+(i/9)*18));
  for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(new Slot(inv,c+r*9+9,8+c*18,124+r*18)); for(int c=0;c<9;c++)addSlot(new Slot(inv,c,8+c*18,182)); }
 @Override public boolean clickMenuButton(Player p,int id){if(id==SIDES_BUTTON&&!p.level().isClientSide){net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform.openMenu(p,new net.minecraft.world.SimpleMenuProvider((cid,inv,pl)->new WorksiteSideConfigMenu(cid,inv,box.getBlockPos()),net.minecraft.network.chat.Component.translatable("container.ancientwarfare.worksite_side_config")),buf->buf.writeBlockPos(box.getBlockPos()));return true;}return super.clickMenuButton(p,id);}
 public boolean stillValid(Player p){return box.stillValid(p);} public ItemStack quickMoveStack(Player p,int i){if(i<0||i>=slots.size()||!slots.get(i).hasItem())return ItemStack.EMPTY; ItemStack original=slots.get(i).getItem().copy(); ItemStack st=slots.get(i).getItem(); if(i<36){if(!moveItemStackTo(st,36,slots.size(),true))return ItemStack.EMPTY;}else if(!moveItemStackTo(st,0,36,false))return ItemStack.EMPTY; slots.get(i).setChanged();return original;}}
