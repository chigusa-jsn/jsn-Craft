package com.chigusa.jsncraft.npc;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.Money;
import com.chigusa.jsncraft.casino.game.GamePayloads;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * ショップのNPC。OP が名前・見た目（プレイヤー名のスキン）・売る品物・買い取る品物を決める。
 * お客さんはお金で買ったり、決められたアイテムを売ってお金にしたりできる。倒れない・動かない。
 */
public class ShopNpcEntity extends ReceptionistEntity {
    public static final int MAX = 27, MAX_PRICE = 10_000_000;
    private static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(ShopNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> SLIM = SynchedEntityData.defineId(ShopNpcEntity.class, EntityDataSerializers.BOOLEAN);

    static final class Offer {
        ItemStack item = ItemStack.EMPTY;
        int price, stock = -1;   // stock：-1 は無限（買い取りでは使わない）
    }

    final List<Offer> sell = new ArrayList<>(), buy = new ArrayList<>();

    public ShopNpcEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setCustomName(Component.literal("お店の人"));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(SKIN, "");
        b.define(SLIM, false);
    }

    public String skin() {
        return entityData.get(SKIN);
    }

    public boolean slim() {
        return entityData.get(SLIM);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) {
            CompoundTag v = view(sp);
            v.putBoolean("open", true);
            PacketDistributor.sendToPlayer(sp, new GamePayloads.State(CasinoGame.NPC_SHOP.ordinal(), v));
            playSound(SoundEvents.VILLAGER_TRADE, 0.6F, 1.3F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ================= 操作 =================
    public void act(ServerPlayer p, CompoundTag d) {
        String op = d.getString("op");
        int i = d.getInt("i");
        boolean isOp = p.hasPermissions(2);
        switch (op) {
            case "buy" -> buyFromNpc(p, i, Math.max(1, Math.min(999, d.contains("n") ? d.getInt("n") : 1)));
            case "sell" -> sellToNpc(p, i, false);
            case "sellAll" -> sellToNpc(p, i, true);
            case "setSell", "setBuy" -> {
                if (!isOp) return;
                List<Offer> l = op.equals("setSell") ? sell : buy;
                ItemStack hand = p.getMainHandItem();
                if (d.contains("item")) {   // 一覧から選んだ
                    var id = net.minecraft.resources.ResourceLocation.tryParse(d.getString("item"));
                    var it = id == null ? null : net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(id).orElse(null);
                    if (it == null || it == net.minecraft.world.item.Items.AIR) return;
                    hand = new ItemStack(it, Math.max(1, Math.min(64, d.getInt("count"))));
                }
                if (hand.isEmpty()) {
                    p.displayClientMessage(Component.literal("アイテムを手に持ってね"), true);
                    return;
                }
                Offer o = new Offer();
                o.item = hand.copy();
                o.price = clampPrice(d.getInt("price"));
                o.stock = d.getInt("stock") < 0 ? -1 : Math.min(99999, d.getInt("stock"));
                if (i >= 0 && i < l.size()) l.set(i, o);
                else if (l.size() < MAX) l.add(o);
            }
            case "editSell", "editBuy" -> {
                if (!isOp) return;
                List<Offer> l = op.equals("editSell") ? sell : buy;
                if (i < 0 || i >= l.size()) return;
                l.get(i).price = clampPrice(d.getInt("price"));
                l.get(i).stock = d.getInt("stock") < 0 ? -1 : Math.min(99999, d.getInt("stock"));
            }
            case "delSell", "delBuy" -> {
                if (!isOp) return;
                List<Offer> l = op.equals("delSell") ? sell : buy;
                if (i >= 0 && i < l.size()) l.remove(i);
            }
            case "look" -> {
                if (!isOp) return;
                String name = d.getString("name").replace('§', ' ').trim();
                if (!name.isEmpty()) setCustomName(Component.literal(name.length() > 32 ? name.substring(0, 32) : name));
                String skin = d.getString("skin").trim().replace('§', ' ');
                // プレイヤー名 / preset:（ほかのNPCの見た目）/ file:（サーバーのスキン画像）
                boolean ok = skin.matches("[A-Za-z0-9_]{0,16}") || skin.matches("preset:[a-z_]{1,32}") || skin.startsWith("file:") && skin.length() <= 48;
                entityData.set(SKIN, ok ? skin : "");
                entityData.set(SLIM, d.getBoolean("slim"));
            }
            case "preset" -> {
                if (isOp) FestivalFoods.preset(this);
            }
            default -> {}
        }
    }

    private static int clampPrice(int v) {
        return Math.max(1, Math.min(MAX_PRICE, v));
    }

    void addSell(ItemStack item, int price) {
        if (sell.size() >= MAX) return;
        Offer o = new Offer();
        o.item = item;
        o.price = price;
        sell.add(o);
    }

    /** n 回ぶんまとめて買う（在庫があればその数まで） */
    private void buyFromNpc(ServerPlayer p, int i, int n) {
        if (i < 0 || i >= sell.size()) return;
        Offer o = sell.get(i);
        if (o.stock == 0) {
            p.displayClientMessage(Component.literal("§c売り切れです"), true);
            return;
        }
        if (o.stock > 0) n = Math.min(n, o.stock);
        long total = (long) o.price * n;
        if (!Money.pay(p, total)) {
            p.displayClientMessage(Component.literal("§cお金が足りません（" + Money.text(total) + "）"), true);
            return;
        }
        int items = o.item.getCount() * n;
        for (int left = items; left > 0; ) {   // スタックの上限ごとに分けて渡す
            ItemStack give = o.item.copyWithCount(Math.min(left, o.item.getMaxStackSize()));
            left -= give.getCount();
            if (!p.getInventory().add(give)) p.drop(give, false);
        }
        if (o.stock > 0) o.stock -= n;
        playSound(SoundEvents.VILLAGER_YES, 0.6F, 1.3F);
        p.displayClientMessage(Component.literal("§a" + o.item.getHoverName().getString() + " ×" + items + " を買った（" + Money.text(total) + "）"), true);
    }

    static int count(Inventory inv, ItemStack like) {
        int n = 0;
        for (int s = 0; s < inv.getContainerSize(); s++) {
            ItemStack st = inv.getItem(s);
            if (!st.isEmpty() && ItemStack.isSameItemSameComponents(st, like)) n += st.getCount();
        }
        return n;
    }

    private void sellToNpc(ServerPlayer p, int i, boolean all) {
        if (i < 0 || i >= buy.size()) return;
        Offer o = buy.get(i);
        int per = Math.max(1, o.item.getCount()), have = count(p.getInventory(), o.item);
        int sets = all ? have / per : Math.min(1, have / per);
        if (sets <= 0) {
            p.displayClientMessage(Component.literal("§c" + o.item.getHoverName().getString() + " が " + per + "個 必要です"), true);
            return;
        }
        int take = sets * per;
        Inventory inv = p.getInventory();
        for (int s = 0; s < inv.getContainerSize() && take > 0; s++) {
            ItemStack st = inv.getItem(s);
            if (!st.isEmpty() && ItemStack.isSameItemSameComponents(st, o.item)) {
                int t = Math.min(take, st.getCount());
                st.shrink(t);
                take -= t;
            }
        }
        long money = (long) o.price * sets;
        Money.give(p, money);
        playSound(SoundEvents.VILLAGER_YES, 0.6F, 1.3F);
        p.displayClientMessage(Component.literal("§a" + o.item.getHoverName().getString() + " ×" + sets * per + " を売った（" + Money.text(money) + "）"), true);
    }

    // ================= 画面に送る様子 =================
    public CompoundTag view(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        t.putInt("eid", getId());
        t.putBoolean("op", p.hasPermissions(2));
        t.putString("name", getCustomName() == null ? "" : getCustomName().getString());
        t.putString("skin", skin());
        t.putBoolean("slim", slim());
        t.putString("wallet", Money.text(Money.walletInChips(p)));
        t.put("sell", save(sell, p.registryAccess(), null));
        t.put("buy", save(buy, p.registryAccess(), p.getInventory()));
        return t;
    }

    private static ListTag save(List<Offer> l, HolderLookup.Provider reg, Inventory inv) {
        ListTag out = new ListTag();
        for (Offer o : l) {
            CompoundTag c = new CompoundTag();
            { CompoundTag it = com.chigusa.jsncraft.util.SafeItems.save(o.item, reg); if (it != null) c.put("item", it); }
            c.putInt("price", o.price);
            c.putString("priceText", Money.text(o.price));
            c.putInt("stock", o.stock);
            if (inv != null) c.putInt("have", count(inv, o.item));
            out.add(c);
        }
        return out;
    }

    private static void load(List<Offer> l, ListTag t, HolderLookup.Provider reg) {
        l.clear();
        for (Tag x : t) {
            CompoundTag c = (CompoundTag) x;
            Offer o = new Offer();
            o.item = com.chigusa.jsncraft.util.SafeItems.parse(reg, c.getCompound("item"));
            o.price = c.getInt("price");
            o.stock = c.contains("stock") ? c.getInt("stock") : -1;
            if (!o.item.isEmpty()) l.add(o);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Skin", skin());
        tag.putBoolean("Slim", slim());
        tag.put("Sell", save(sell, registryAccess(), null));
        tag.put("Buy", save(buy, registryAccess(), null));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SKIN, tag.getString("Skin"));
        entityData.set(SLIM, tag.getBoolean("Slim"));
        load(sell, tag.getList("Sell", Tag.TAG_COMPOUND), registryAccess());
        load(buy, tag.getList("Buy", Tag.TAG_COMPOUND), registryAccess());
    }
}
