package net.shadowmage.ancientwarfare.core.forge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.common.npc.BardTrack;
import net.shadowmage.ancientwarfare.core.item.CombatOrderItem;
import net.shadowmage.ancientwarfare.core.item.WorkOrderItem;
import net.shadowmage.ancientwarfare.core.item.RoutingOrderItem;
import net.shadowmage.ancientwarfare.core.item.UpkeepOrderItem;
import net.shadowmage.ancientwarfare.core.entity.BallistaMobileEntity;
import net.shadowmage.ancientwarfare.core.entity.BatteringRamEntity;
import net.shadowmage.ancientwarfare.core.entity.ChestPushcartEntity;
import net.shadowmage.ancientwarfare.core.entity.CatapultMobileEntity;
import net.shadowmage.ancientwarfare.core.entity.CatapultTurretStandEntity;
import net.shadowmage.ancientwarfare.core.entity.CannonMobileEntity;
import net.shadowmage.ancientwarfare.core.entity.CannonTurretStandEntity;
import net.shadowmage.ancientwarfare.core.entity.HwachaEntity;
import net.shadowmage.ancientwarfare.core.entity.PlayerOwnedNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.BardNpcEntity;
import net.shadowmage.ancientwarfare.core.menu.WarehouseControlMenu;
import net.shadowmage.ancientwarfare.core.tile.AdvancedSpawnerBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseInterfaceBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseStockViewerBlockEntity;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.menu.StructureScannerMenu;
import net.shadowmage.ancientwarfare.core.structure.PlayerStructureTemplateData;
import net.shadowmage.ancientwarfare.core.tile.DraftingStationBlockEntity;

public final class AWCoreNetwork {
    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AncientWarfareCore.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private AWCoreNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(AddWorkOrderPointPacket.class, 0)
                .encoder(AddWorkOrderPointPacket::encode)
                .decoder(AddWorkOrderPointPacket::decode)
                .consumerMainThread(AddWorkOrderPointPacket::handle)
                .add();
        CHANNEL.messageBuilder(SetWarehouseInterfaceFilterPacket.class, 1)
                .encoder(SetWarehouseInterfaceFilterPacket::encode)
                .decoder(SetWarehouseInterfaceFilterPacket::decode)
                .consumerMainThread(SetWarehouseInterfaceFilterPacket::handle)
                .add();
        CHANNEL.messageBuilder(SetWarehouseSearchPacket.class, 2)
                .encoder(SetWarehouseSearchPacket::encode)
                .decoder(SetWarehouseSearchPacket::decode)
                .consumerMainThread(SetWarehouseSearchPacket::handle)
                .add();
        CHANNEL.messageBuilder(SetWarehouseStockFilterPacket.class, 3)
                .encoder(SetWarehouseStockFilterPacket::encode)
                .decoder(SetWarehouseStockFilterPacket::decode)
                .consumerMainThread(SetWarehouseStockFilterPacket::handle)
                .add();
        CHANNEL.messageBuilder(SetNpcSkinPacket.class, 4)
                .encoder(SetNpcSkinPacket::encode)
                .decoder(SetNpcSkinPacket::decode)
                .consumerMainThread(SetNpcSkinPacket::handle)
                .add();
        CHANNEL.messageBuilder(SetBardTracksPacket.class, 5)
                .encoder(SetBardTracksPacket::encode)
                .decoder(SetBardTracksPacket::decode)
                .consumerMainThread(SetBardTracksPacket::handle)
                .add();
        CHANNEL.messageBuilder(SetAdvancedSpawnerConfigPacket.class, 6)
                .encoder(SetAdvancedSpawnerConfigPacket::encode)
                .decoder(SetAdvancedSpawnerConfigPacket::decode)
                .consumerMainThread(SetAdvancedSpawnerConfigPacket::handle)
                .add();
        CHANNEL.messageBuilder(VehicleInputPacket.class, 7)
                .encoder(VehicleInputPacket::encode)
                .decoder(VehicleInputPacket::decode)
                .consumerMainThread(VehicleInputPacket::handle)
                .add();
        CHANNEL.messageBuilder(AdjustBallistaTurretPacket.class, 8)
                .encoder(AdjustBallistaTurretPacket::encode)
                .decoder(AdjustBallistaTurretPacket::decode)
                .consumerMainThread(AdjustBallistaTurretPacket::handle)
                .add();
        CHANNEL.messageBuilder(FireBallistaPacket.class, 9)
                .encoder(FireBallistaPacket::encode)
                .decoder(FireBallistaPacket::decode)
                .consumerMainThread(FireBallistaPacket::handle)
                .add();
        CHANNEL.messageBuilder(SaveStructureScanPacket.class, 10)
                .encoder(SaveStructureScanPacket::encode).decoder(SaveStructureScanPacket::decode)
                .consumerMainThread(SaveStructureScanPacket::handle).add();
        CHANNEL.messageBuilder(SelectDraftingTemplatePacket.class, 11)
                .encoder(SelectDraftingTemplatePacket::encode).decoder(SelectDraftingTemplatePacket::decode)
                .consumerMainThread(SelectDraftingTemplatePacket::handle).add();
        CHANNEL.messageBuilder(ManageStructureTemplatePacket.class, 12)
                .encoder(ManageStructureTemplatePacket::encode).decoder(ManageStructureTemplatePacket::decode)
                .consumerMainThread(ManageStructureTemplatePacket::handle).add();
        CHANNEL.messageBuilder(MailboxConfigPacket.class, 13)
                .encoder(MailboxConfigPacket::encode).decoder(MailboxConfigPacket::decode)
                .consumerMainThread(MailboxConfigPacket::handle).add();
        CHANNEL.messageBuilder(MailboxListPacket.class, 14).encoder(MailboxListPacket::encode).decoder(MailboxListPacket::decode).consumerMainThread(MailboxListPacket::handle).add();
    }

    public static void sendAddWorkOrderPoint(BlockPos pos, Direction side) {
        CHANNEL.sendToServer(new AddWorkOrderPointPacket(pos, side));
    }

    public static void sendSetWarehouseInterfaceFilter(BlockPos pos, int index, ItemStack stack) {
        CHANNEL.sendToServer(new SetWarehouseInterfaceFilterPacket(pos, index, stack));
    }

    public static void sendSetWarehouseSearch(String search) {
        CHANNEL.sendToServer(new SetWarehouseSearchPacket(search));
    }

    public static void sendSetWarehouseStockFilter(BlockPos pos, int index, ItemStack stack) {
        CHANNEL.sendToServer(new SetWarehouseStockFilterPacket(pos, index, stack));
    }

    public static void sendSetNpcSkin(int entityId, String skinName) {
        sendSetNpcSkin(entityId, skinName, false);
    }

    public static void sendSetNpcSkin(int entityId, String skinName, boolean alexModel) {
        CHANNEL.sendToServer(new SetNpcSkinPacket(entityId, skinName, alexModel));
    }

    public static void sendSetBardTracks(int entityId, List<BardTrack> tracks) {
        CHANNEL.sendToServer(new SetBardTracksPacket(entityId, tracks));
    }

    public static void sendSetAdvancedSpawnerConfig(BlockPos pos, AdvancedSpawnerBlockEntity.AdvancedSpawnerConfig config) {
        CHANNEL.sendToServer(new SetAdvancedSpawnerConfigPacket(pos, config));
    }

    public static void sendVehicleInput(float forward, float turn) {
        CHANNEL.sendToServer(new VehicleInputPacket(forward, turn));
    }

    public static void sendAdjustBallistaTurret(float pitchDelta, float yawDelta) {
        CHANNEL.sendToServer(new AdjustBallistaTurretPacket(pitchDelta, yawDelta));
    }

    public static void sendFireBallista() {
        CHANNEL.sendToServer(new FireBallistaPacket());
    }
    public static void sendSaveStructureScan(BlockPos pos, String name) { CHANNEL.sendToServer(new SaveStructureScanPacket(pos, name)); }
    public static void sendSelectDraftingTemplate(BlockPos pos, String name, boolean start) { CHANNEL.sendToServer(new SelectDraftingTemplatePacket(pos, name, start)); }
    public static void sendManageStructureTemplate(BlockPos pos, String name, boolean delete) {
        CHANNEL.sendToServer(new ManageStructureTemplatePacket(pos, name, delete));
    }

    public static void sendMailboxConfig(BlockPos pos, int action, String value, boolean flag) {
        CHANNEL.sendToServer(new MailboxConfigPacket(pos, action, value == null ? "" : value, flag));
    }
    public static void requestMailboxList(BlockPos pos) { CHANNEL.sendToServer(new MailboxListPacket(pos, List.of())); }

    public record MailboxConfigPacket(BlockPos pos, int action, String value, boolean flag) {
        private static void encode(MailboxConfigPacket p, FriendlyByteBuf b) { b.writeBlockPos(p.pos); b.writeVarInt(p.action); b.writeUtf(p.value, 128); b.writeBoolean(p.flag); }
        private static MailboxConfigPacket decode(FriendlyByteBuf b) { return new MailboxConfigPacket(b.readBlockPos(), b.readVarInt(), b.readUtf(128), b.readBoolean()); }
        private static void handle(MailboxConfigPacket p, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context c=sup.get(); c.enqueueWork(() -> { if(c.getSender()==null || !(c.getSender().level().getBlockEntity(p.pos) instanceof net.shadowmage.ancientwarfare.core.tile.MailboxBlockEntity box) || !box.stillValid(c.getSender())) return;
                String owner=c.getSender().getGameProfile().getName();
                net.shadowmage.ancientwarfare.core.tile.MailboxData data=net.shadowmage.ancientwarfare.core.tile.MailboxData.get((net.minecraft.server.level.ServerLevel)c.getSender().level());
                switch(p.action){case 0->box.setMailboxName(p.value); case 1->box.setTargetName(p.value); case 2->box.setPrivateBox(p.flag); case 3->box.setAutoExport(p.flag); case 4->data.addName(owner,p.flag,p.value); case 5->data.removeName(owner,p.flag,p.value);}
                data.register(box); box.setChanged(); box.setChanged(); }); c.setPacketHandled(true);
        }
    }
    public record MailboxListPacket(BlockPos pos, List<String> entries) {
        private static void encode(MailboxListPacket p,FriendlyByteBuf b){b.writeBlockPos(p.pos);b.writeVarInt(Math.min(256,p.entries.size()));for(String s:p.entries.stream().limit(256).toList())b.writeUtf(s,256);}
        private static MailboxListPacket decode(FriendlyByteBuf b){BlockPos pos=b.readBlockPos();int n=b.readVarInt();List<String> e=new ArrayList<>();for(int i=0;i<n;i++)e.add(b.readUtf(256));return new MailboxListPacket(pos,e);}
        private static void handle(MailboxListPacket p,Supplier<NetworkEvent.Context> sup){NetworkEvent.Context c=sup.get();c.enqueueWork(()->{if(c.getSender()!=null&&p.entries.isEmpty()&&c.getSender().level() instanceof net.minecraft.server.level.ServerLevel sl){List<String> list=net.shadowmage.ancientwarfare.core.tile.MailboxData.get(sl).knownMailboxes().stream().map(i->i.name()+" @ "+i.pos().toShortString()).toList();CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(c::getSender),new MailboxListPacket(p.pos,list));}else if(c.getSender()==null){net.shadowmage.ancientwarfare.core.client.MailboxTargetScreen.receive(p.entries);}});c.setPacketHandled(true);}
    }

    public record SaveStructureScanPacket(BlockPos pos, String name) {
        private static void encode(SaveStructureScanPacket packet, FriendlyByteBuf buffer){buffer.writeBlockPos(packet.pos);buffer.writeUtf(packet.name,48);}
        private static SaveStructureScanPacket decode(FriendlyByteBuf buffer){return new SaveStructureScanPacket(buffer.readBlockPos(),buffer.readUtf(48));}
        private static void handle(SaveStructureScanPacket packet,Supplier<NetworkEvent.Context> supplier){var context=supplier.get();context.enqueueWork(()->{
            var player=context.getSender(); if(player==null||!(player.containerMenu instanceof StructureScannerMenu menu)||!menu.pos().equals(packet.pos))return;
            ItemStack scanner=player.getMainHandItem().is(AWCoreItems.STRUCTURE_SCANNER.get())?player.getMainHandItem():player.getOffhandItem();
            if(!scanner.is(AWCoreItems.STRUCTURE_SCANNER.get())||!scanner.hasTag()||!scanner.getTag().contains("FirstPos")||!scanner.getTag().contains("SecondPos")){player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.ancientwarfare.structure_scan.incomplete"),false);return;}
            BlockPos first=BlockPos.of(scanner.getTag().getLong("FirstPos")); BlockPos second=BlockPos.of(scanner.getTag().getLong("SecondPos")); BlockPos origin=scanner.getTag().contains("BuildOrigin")?BlockPos.of(scanner.getTag().getLong("BuildOrigin")):packet.pos.above();
            var result=PlayerStructureTemplateData.get(player.serverLevel()).capture(player.serverLevel(),packet.name,first,second,origin);
            if (result.success()) {
                scanner.getTag().remove("FirstPos");
                scanner.getTag().remove("SecondPos");
                scanner.getTag().remove("BuildOrigin");
            }
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(result.messageKey(),result.blockCount()),false);
        });context.setPacketHandled(true);}
    }
    public record SelectDraftingTemplatePacket(BlockPos pos,String name,boolean start){
        private static void encode(SelectDraftingTemplatePacket packet,FriendlyByteBuf buffer){buffer.writeBlockPos(packet.pos);buffer.writeUtf(packet.name,48);buffer.writeBoolean(packet.start);}
        private static SelectDraftingTemplatePacket decode(FriendlyByteBuf buffer){return new SelectDraftingTemplatePacket(buffer.readBlockPos(),buffer.readUtf(48),buffer.readBoolean());}
        private static void handle(SelectDraftingTemplatePacket packet,Supplier<NetworkEvent.Context> supplier){var context=supplier.get();context.enqueueWork(()->{var player=context.getSender();if(player!=null&&player.level().getBlockEntity(packet.pos) instanceof DraftingStationBlockEntity station){station.selectTemplate(packet.name);if(packet.start)station.start();}});context.setPacketHandled(true);}
    }

    public record ManageStructureTemplatePacket(BlockPos pos, String name, boolean delete) {
        private static void encode(ManageStructureTemplatePacket packet, FriendlyByteBuf buffer) {
            buffer.writeBlockPos(packet.pos); buffer.writeUtf(packet.name, 48); buffer.writeBoolean(packet.delete);
        }
        private static ManageStructureTemplatePacket decode(FriendlyByteBuf buffer) {
            return new ManageStructureTemplatePacket(buffer.readBlockPos(), buffer.readUtf(48), buffer.readBoolean());
        }
        private static void handle(ManageStructureTemplatePacket packet, Supplier<NetworkEvent.Context> supplier) {
            var context = supplier.get(); context.enqueueWork(() -> {
                var player = context.getSender();
                if (player == null || !(player.containerMenu instanceof StructureScannerMenu menu)
                        || !menu.pos().equals(packet.pos)) return;
                ItemStack scanner = player.getMainHandItem().is(AWCoreItems.STRUCTURE_SCANNER.get())
                        ? player.getMainHandItem() : player.getOffhandItem();
                if (!scanner.is(AWCoreItems.STRUCTURE_SCANNER.get())) return;
                if (packet.delete) {
                    boolean removed = PlayerStructureTemplateData.get(player.serverLevel()).remove(packet.name);
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable(removed
                            ? "message.ancientwarfare.structure_scan.deleted"
                            : "message.ancientwarfare.structure_scan.not_found", packet.name), false);
                } else {
                    scanner.getOrCreateTag().remove("FirstPos");
                    scanner.getTag().remove("SecondPos");
                    scanner.getTag().remove("BuildOrigin");
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                            "message.ancientwarfare.structure_scan.reset"), false);
                }
            }); context.setPacketHandled(true);
        }
    }


    public record FireBallistaPacket() {
        private static void encode(FireBallistaPacket packet, FriendlyByteBuf buffer) {
        }

        private static FireBallistaPacket decode(FriendlyByteBuf buffer) {
            return new FireBallistaPacket();
        }

        private static void handle(FireBallistaPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                if (context.getSender() != null && context.getSender().getVehicle() instanceof BallistaMobileEntity ballista) {
                    ballista.tryFire();
                } else if (context.getSender() != null && context.getSender().getVehicle() instanceof CatapultMobileEntity catapult) {
                    catapult.tryFire();
                } else if (context.getSender() != null && context.getSender().getVehicle() instanceof CannonTurretStandEntity cannon) {
                    cannon.tryFire();
                } else if (context.getSender() != null && context.getSender().getVehicle() instanceof HwachaEntity hwacha) {
                    hwacha.tryFire();
                } else if (context.getSender() != null && context.getSender().getVehicle() instanceof BatteringRamEntity ram) {
                    ram.tryAttack();
                }
            });
            context.setPacketHandled(true);
        }
    }
    public record VehicleInputPacket(float forward, float turn) {
        private static void encode(VehicleInputPacket packet, FriendlyByteBuf buffer) {
            buffer.writeFloat(packet.forward);
            buffer.writeFloat(packet.turn);
        }

        private static VehicleInputPacket decode(FriendlyByteBuf buffer) {
            return new VehicleInputPacket(buffer.readFloat(), buffer.readFloat());
        }

        private static void handle(VehicleInputPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                if (context.getSender() != null && context.getSender().getVehicle() instanceof CannonMobileEntity cannonMobile) {
                    cannonMobile.setVehicleInput(packet.forward, packet.turn);
                } else if (context.getSender() != null && context.getSender().getVehicle() instanceof CatapultTurretStandEntity catapult) {
                    catapult.applyStandInput(packet.forward, packet.turn);
                } else if (context.getSender() != null && context.getSender().getVehicle() instanceof CannonTurretStandEntity cannon) {
                    cannon.applyStandInput(packet.forward, packet.turn);
                } else if (context.getSender() != null && context.getSender().getVehicle() instanceof ChestPushcartEntity cart) {
                    cart.setVehicleInput(packet.forward, packet.turn);
                }
            });
            context.setPacketHandled(true);
        }
    }
    public record AdjustBallistaTurretPacket(float pitchDelta, float yawDelta) {
        private static void encode(AdjustBallistaTurretPacket packet, FriendlyByteBuf buffer) {
            buffer.writeFloat(packet.pitchDelta);
            buffer.writeFloat(packet.yawDelta);
        }

        private static AdjustBallistaTurretPacket decode(FriendlyByteBuf buffer) {
            return new AdjustBallistaTurretPacket(buffer.readFloat(), buffer.readFloat());
        }

        private static void handle(AdjustBallistaTurretPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                if (context.getSender() == null) {
                    return;
                }
                if (context.getSender().getVehicle() instanceof CannonMobileEntity cannonMobile) {
                    cannonMobile.applyStandInput(packet.pitchDelta, 0.0F);
                } else if (context.getSender().getVehicle() instanceof BallistaMobileEntity ballista) {
                    ballista.adjustTurret(packet.pitchDelta, packet.yawDelta);
                } else if (context.getSender().getVehicle() instanceof CatapultMobileEntity catapult) {
                    catapult.adjustTurret(packet.yawDelta);
                    catapult.adjustLaunchVelocity(packet.pitchDelta * 0.01F);
                }
            });
            context.setPacketHandled(true);
        }
    }
    public record AddWorkOrderPointPacket(BlockPos pos, Direction side) {
        private static void encode(AddWorkOrderPointPacket packet, FriendlyByteBuf buffer) {
            buffer.writeBlockPos(packet.pos);
            buffer.writeEnum(packet.side);
        }

        private static AddWorkOrderPointPacket decode(FriendlyByteBuf buffer) {
            return new AddWorkOrderPointPacket(buffer.readBlockPos(), buffer.readEnum(Direction.class));
        }

        private static void handle(AddWorkOrderPointPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                if (context.getSender() != null) {
                    if (!CombatOrderItem.handleTargetedBlock(context.getSender(), packet.pos)
                            && !UpkeepOrderItem.setTargetedBlock(context.getSender(), packet.pos, packet.side)
                            && !RoutingOrderItem.addTargetedBlock(context.getSender(), packet.pos, packet.side)) {
                        WorkOrderItem.addTargetedBlock(context.getSender(), packet.pos);
                    }
                }
            });
            context.setPacketHandled(true);
        }
    }

    public record SetWarehouseInterfaceFilterPacket(BlockPos pos, int index, ItemStack stack) {
        private static void encode(SetWarehouseInterfaceFilterPacket packet, FriendlyByteBuf buffer) {
            buffer.writeBlockPos(packet.pos);
            buffer.writeVarInt(packet.index);
            buffer.writeItem(packet.stack);
        }

        private static SetWarehouseInterfaceFilterPacket decode(FriendlyByteBuf buffer) {
            return new SetWarehouseInterfaceFilterPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readItem());
        }

        private static void handle(SetWarehouseInterfaceFilterPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                if (context.getSender() != null
                        && context.getSender().level().getBlockEntity(packet.pos) instanceof WarehouseInterfaceBlockEntity warehouseInterface) {
                    warehouseInterface.setFilterItem(packet.index, packet.stack);
                }
            });
            context.setPacketHandled(true);
        }
    }

    public record SetWarehouseSearchPacket(String search) {
        private static void encode(SetWarehouseSearchPacket packet, FriendlyByteBuf buffer) {
            buffer.writeUtf(packet.search, 64);
        }

        private static SetWarehouseSearchPacket decode(FriendlyByteBuf buffer) {
            return new SetWarehouseSearchPacket(buffer.readUtf(64));
        }

        private static void handle(SetWarehouseSearchPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                if (context.getSender() != null && context.getSender().containerMenu instanceof WarehouseControlMenu menu) {
                    menu.setSearch(packet.search);
                }
            });
            context.setPacketHandled(true);
        }
    }

    public record SetWarehouseStockFilterPacket(BlockPos pos, int index, ItemStack stack) {
        private static void encode(SetWarehouseStockFilterPacket packet, FriendlyByteBuf buffer) {
            buffer.writeBlockPos(packet.pos);
            buffer.writeVarInt(packet.index);
            buffer.writeItem(packet.stack);
        }

        private static SetWarehouseStockFilterPacket decode(FriendlyByteBuf buffer) {
            return new SetWarehouseStockFilterPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readItem());
        }

        private static void handle(SetWarehouseStockFilterPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                if (context.getSender() != null
                        && context.getSender().level().getBlockEntity(packet.pos) instanceof WarehouseStockViewerBlockEntity viewer) {
                    viewer.setFilterItem(packet.index, packet.stack);
                }
            });
            context.setPacketHandled(true);
        }
    }

    public record SetNpcSkinPacket(int entityId, String skinName, boolean alexModel) {
        private static void encode(SetNpcSkinPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.entityId);
            buffer.writeUtf(packet.skinName, 128);
            buffer.writeBoolean(packet.alexModel);
        }

        private static SetNpcSkinPacket decode(FriendlyByteBuf buffer) {
            return new SetNpcSkinPacket(buffer.readVarInt(), buffer.readUtf(128), buffer.readBoolean());
        }

        private static void handle(SetNpcSkinPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                if (context.getSender() == null) {
                    return;
                }
                Entity entity = context.getSender().level().getEntity(packet.entityId);
                if (entity instanceof PlayerOwnedNpcEntity npc && npc.hasCommandPermission(context.getSender())) {
                    npc.setSkinName(packet.skinName);
                    npc.setAlexModel(packet.alexModel);
                }
            });
            context.setPacketHandled(true);
        }
    }

    public record SetBardTracksPacket(int entityId, List<BardTrack> tracks) {
        private static void encode(SetBardTracksPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.entityId);
            buffer.writeVarInt(Math.min(32, packet.tracks.size()));
            for (BardTrack track : packet.tracks.stream().limit(32).toList()) {
                track.toNetwork(buffer);
            }
        }

        private static SetBardTracksPacket decode(FriendlyByteBuf buffer) {
            int entityId = buffer.readVarInt();
            int count = Math.min(32, buffer.readVarInt());
            List<BardTrack> tracks = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                tracks.add(BardTrack.fromNetwork(buffer));
            }
            return new SetBardTracksPacket(entityId, tracks);
        }

        private static void handle(SetBardTracksPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                if (context.getSender() == null) {
                    return;
                }
                Entity entity = context.getSender().level().getEntity(packet.entityId);
                if (entity instanceof BardNpcEntity bard && bard.hasCommandPermission(context.getSender())) {
                    bard.setBardTracks(packet.tracks);
                }
            });
            context.setPacketHandled(true);
        }
    }

    public record SetAdvancedSpawnerConfigPacket(BlockPos pos, AdvancedSpawnerBlockEntity.AdvancedSpawnerConfig config) {
        private static void encode(SetAdvancedSpawnerConfigPacket packet, FriendlyByteBuf buffer) {
            buffer.writeBlockPos(packet.pos);
            buffer.writeUtf(packet.config.entityId(), 128);
            buffer.writeUtf(packet.config.factionName(), 64);
            buffer.writeUtf(packet.config.entityNbt(), 2048);
            buffer.writeVarInt(packet.config.minToSpawn());
            buffer.writeVarInt(packet.config.maxToSpawn());
            buffer.writeVarInt(packet.config.spawnDelay());
            buffer.writeVarInt(packet.config.playerRange());
            buffer.writeVarInt(packet.config.mobRange());
            buffer.writeVarInt(packet.config.spawnRange());
            buffer.writeVarInt(packet.config.maxNearby());
            buffer.writeInt(packet.config.spawnYOffset());
            buffer.writeBoolean(packet.config.lightSensitive());
            buffer.writeBoolean(packet.config.redstoneSensitive());
            buffer.writeBoolean(packet.config.redstoneMode());
            buffer.writeBoolean(packet.config.transparent());
            buffer.writeBoolean(packet.config.debugMode());
        }

        private static SetAdvancedSpawnerConfigPacket decode(FriendlyByteBuf buffer) {
            BlockPos pos = buffer.readBlockPos();
            AdvancedSpawnerBlockEntity.AdvancedSpawnerConfig config = new AdvancedSpawnerBlockEntity.AdvancedSpawnerConfig(
                    buffer.readUtf(128),
                    buffer.readUtf(64),
                    buffer.readUtf(2048),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readInt(),
                    buffer.readBoolean(),
                    buffer.readBoolean(),
                    buffer.readBoolean(),
                    buffer.readBoolean(),
                    buffer.readBoolean());
            return new SetAdvancedSpawnerConfigPacket(pos, config);
        }

        private static void handle(SetAdvancedSpawnerConfigPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                if (context.getSender() != null
                        && context.getSender().level().getBlockEntity(packet.pos) instanceof AdvancedSpawnerBlockEntity spawner) {
                    spawner.applyConfig(packet.config);
                    context.getSender().displayClientMessage(spawner.statusMessage(), true);
                }
            });
            context.setPacketHandled(true);
        }
    }
}


