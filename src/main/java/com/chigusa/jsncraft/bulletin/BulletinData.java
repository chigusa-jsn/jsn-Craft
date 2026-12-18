package com.chigusa.jsncraft.bulletin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 掲示板の中身（ワールドに保存）。
 *  requests：貼られている依頼（報酬は貼った時点で預かっている）
 *  pickups：受け取り待ち（届いた品物・期限切れで戻った報酬・チップ）
 *  notices：オフラインのあいだに起きたことのお知らせ（次にログインしたときに出す）
 */
public final class BulletinData extends SavedData {

    public static final class Request {
        public long id;
        public UUID poster;
        public String posterName = "";
        public ItemStack wanted = ItemStack.EMPTY;
        public int count;
        public List<ItemStack> rewards = new ArrayList<>();
        public long chips;
        public long expires;
        public String note = "";
    }

    public static final class Pickup {
        public List<ItemStack> items = new ArrayList<>();
        public long chips;

        public boolean isEmpty() {
            return items.isEmpty() && chips <= 0;
        }
    }

    public final List<Request> requests = new ArrayList<>();
    public final Map<UUID, Pickup> pickups = new HashMap<>();
    public final Map<UUID, List<String>> notices = new HashMap<>();
    public long nextId = 1;

    public static BulletinData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(BulletinData::new, BulletinData::load), "jsn_bulletin");
    }

    public Pickup pickup(UUID id) {
        return pickups.computeIfAbsent(id, k -> new Pickup());
    }

    public void notice(UUID id, String text) {
        List<String> l = notices.computeIfAbsent(id, k -> new ArrayList<>());
        l.add(text);
        while (l.size() > 20) l.remove(0);
        setDirty();
    }

    public Request find(long id) {
        for (Request r : requests) if (r.id == id) return r;
        return null;
    }

    private static ListTag items(List<ItemStack> list, HolderLookup.Provider reg) {
        ListTag l = new ListTag();
        for (ItemStack s : list) { CompoundTag st = com.chigusa.jsncraft.util.SafeItems.save(s, reg); if (st != null) l.add(st); }
        return l;
    }

    private static List<ItemStack> items(ListTag l, HolderLookup.Provider reg) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < l.size(); i++) {
            ItemStack s = com.chigusa.jsncraft.util.SafeItems.parse(reg, l.getCompound(i));
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    private static BulletinData load(CompoundTag tag, HolderLookup.Provider reg) {
        BulletinData d = new BulletinData();
        d.nextId = Math.max(1, tag.getLong("next"));
        ListTag rl = tag.getList("requests", Tag.TAG_COMPOUND);
        for (int i = 0; i < rl.size(); i++) {
            CompoundTag t = rl.getCompound(i);
            Request r = new Request();
            r.id = t.getLong("id");
            r.poster = t.getUUID("poster");
            r.posterName = t.getString("name");
            r.wanted = com.chigusa.jsncraft.util.SafeItems.parse(reg, t.getCompound("wanted"));
            r.count = t.getInt("count");
            r.rewards = items(t.getList("rewards", Tag.TAG_COMPOUND), reg);
            r.chips = t.getLong("chips");
            r.expires = t.getLong("expires");
            r.note = t.getString("note");
            if (!r.wanted.isEmpty()) d.requests.add(r);
        }
        CompoundTag pt = tag.getCompound("pickups");
        for (String k : pt.getAllKeys()) {
            try {
                CompoundTag t = pt.getCompound(k);
                Pickup p = new Pickup();
                p.items = items(t.getList("items", Tag.TAG_COMPOUND), reg);
                p.chips = t.getLong("chips");
                if (!p.isEmpty()) d.pickups.put(UUID.fromString(k), p);
            } catch (Exception ignored) {
            }
        }
        CompoundTag nt = tag.getCompound("notices");
        for (String k : nt.getAllKeys()) {
            try {
                List<String> l = new ArrayList<>();
                ListTag lt = nt.getList(k, Tag.TAG_STRING);
                for (int i = 0; i < lt.size(); i++) l.add(lt.getString(i));
                if (!l.isEmpty()) d.notices.put(UUID.fromString(k), l);
            } catch (Exception ignored) {
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        tag.putLong("next", nextId);
        ListTag rl = new ListTag();
        for (Request r : requests) {
            CompoundTag t = new CompoundTag();
            t.putLong("id", r.id);
            t.putUUID("poster", r.poster);
            t.putString("name", r.posterName);
            { CompoundTag wt = com.chigusa.jsncraft.util.SafeItems.save(r.wanted, reg); if (wt != null) t.put("wanted", wt); }
            t.putInt("count", r.count);
            t.put("rewards", items(r.rewards, reg));
            t.putLong("chips", r.chips);
            t.putLong("expires", r.expires);
            t.putString("note", r.note);
            rl.add(t);
        }
        tag.put("requests", rl);
        CompoundTag pt = new CompoundTag();
        for (Map.Entry<UUID, Pickup> e : pickups.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            CompoundTag t = new CompoundTag();
            t.put("items", items(e.getValue().items, reg));
            t.putLong("chips", e.getValue().chips);
            pt.put(e.getKey().toString(), t);
        }
        tag.put("pickups", pt);
        CompoundTag nt = new CompoundTag();
        for (Map.Entry<UUID, List<String>> e : notices.entrySet()) {
            ListTag l = new ListTag();
            for (String s : e.getValue()) l.add(StringTag.valueOf(s));
            if (!l.isEmpty()) nt.put(e.getKey().toString(), l);
        }
        tag.put("notices", nt);
        return tag;
    }
}
