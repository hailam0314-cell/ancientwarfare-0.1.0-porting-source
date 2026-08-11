package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/** Instant, name-addressed mailbox registry. Delivery delay is intentionally disabled. */
public class MailboxData extends SavedData {
    private final Map<String, Set<MailboxBlockEntity>> receivers = new HashMap<>();
    public record MailboxInfo(String name, String owner, net.minecraft.core.BlockPos pos) {}
    private final Map<String, Set<MailboxBlockEntity>> privateReceivers = new HashMap<>();
    private final Map<String, List<ItemStack>> pending = new HashMap<>();
    private final Set<String> publicNames = new TreeSet<>();
    private final Map<String, Set<String>> privateNames = new HashMap<>();

    public static MailboxData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(MailboxData::load, MailboxData::new, "ancientwarfare_mailboxes");
    }
    public MailboxData() {}
    public static MailboxData load(CompoundTag tag) {
        MailboxData data = new MailboxData();
        for (Tag t : tag.getList("PublicNames", Tag.TAG_STRING)) data.publicNames.add(t.getAsString());
        CompoundTag priv = tag.getCompound("PrivateNames");
        for (String owner : priv.getAllKeys()) {
            Set<String> names = new TreeSet<>();
            for (Tag t : priv.getList(owner, Tag.TAG_STRING)) names.add(t.getAsString());
            data.privateNames.put(owner, names);
        }
        CompoundTag pend=tag.getCompound("Pending"); for(String key:pend.getAllKeys()){List<ItemStack> list=new ArrayList<>(); for(Tag x:pend.getList(key,Tag.TAG_COMPOUND)) list.add(ItemStack.of((CompoundTag)x)); data.pending.put(key,list);}
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag pub = new ListTag(); publicNames.forEach(n -> pub.add(net.minecraft.nbt.StringTag.valueOf(n))); tag.put("PublicNames", pub);
        CompoundTag priv = new CompoundTag(); privateNames.forEach((owner,names) -> { ListTag list=new ListTag(); names.forEach(n->list.add(net.minecraft.nbt.StringTag.valueOf(n))); priv.put(owner,list); }); tag.put("PrivateNames",priv);
        CompoundTag pend=new CompoundTag(); pending.forEach((key,list)->{ListTag l=new ListTag(); for(ItemStack st:list)if(!st.isEmpty())l.add(st.save(new CompoundTag())); pend.put(key,l);}); tag.put("Pending",pend); return tag;
    }
    public Set<String> names(String owner, boolean isPrivate) { return isPrivate ? privateNames.getOrDefault(owner, Set.of()) : publicNames; }
    public boolean addName(String owner, boolean isPrivate, String name) { if (name==null||name.isBlank()) return false; boolean c=(isPrivate?privateNames.computeIfAbsent(owner,k->new TreeSet<>()):publicNames).add(name); if(c)setDirty(); return c; }
    public boolean removeName(String owner, boolean isPrivate, String name) { Set<String> s=isPrivate?privateNames.get(owner):publicNames; boolean c=s!=null&&s.remove(name); if(c)setDirty(); return c; }
    public void register(MailboxBlockEntity box) { unregister(box); String key=box.addressKey(); if(key==null)return; (box.isPrivateBox()?privateReceivers:receivers).computeIfAbsent(key,k->new HashSet<>()).add(box); flushPending(key,box); }
    private void flushPending(String key, MailboxBlockEntity box){List<ItemStack> list=pending.get(key); if(list==null)return; for(int i=0;i<list.size();){ItemStack rem=box.insertReceived(list.get(i)); if(rem.isEmpty())list.remove(i); else {list.set(i,rem); break;}} if(list.isEmpty())pending.remove(key); setDirty();}
    public List<MailboxInfo> knownMailboxes() { List<MailboxInfo> out=new ArrayList<>(); receivers.forEach((k,set)->{for(MailboxBlockEntity b:set) out.add(new MailboxInfo(b.getMailboxName(),b.getOwnerNamePublic(),b.getBlockPos()));}); return out; }
    public void unregister(MailboxBlockEntity box) { receivers.values().forEach(s->s.remove(box)); privateReceivers.values().forEach(s->s.remove(box)); }
    public ItemStack deliver(MailboxBlockEntity from, String target, ItemStack stack) {
        if (target==null||target.isBlank()||stack.isEmpty()) return stack;
        Set<MailboxBlockEntity> set=(from.isPrivateBox()?privateReceivers:receivers).get(from.keyFor(target));
        if(set==null){pending.computeIfAbsent(from.keyFor(target),k->new ArrayList<>()).add(stack.copy()); setDirty(); return ItemStack.EMPTY;}
        for(MailboxBlockEntity box:new ArrayList<>(set)) {
            stack=box.insertReceived(stack);
            if(stack.isEmpty()) break;
        }
        setDirty(); return stack;
    }
}
