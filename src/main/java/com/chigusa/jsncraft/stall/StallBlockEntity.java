package com.chigusa.jsncraft.stall;

import com.chigusa.jsncraft.casino.Money;
import com.chigusa.jsncraft.casino.table.CardTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 露店の帳場。OP が家賃と日数を決め、プレイヤーが借りる（1人1つまで）。
 * 店主は手に持ったアイテムを商品にして値段をつけ、いないあいだも売れる。売上は帳場にたまる。
 * 看板（文字＋ドット絵）もここに持っていて、近くの看板ブロックが描く。
 */
public class StallBlockEntity extends BlockEntity implements CardTable {
    public static final int PIX_W = 32, PIX_H = 16, MAX_PRICE = 10_000_000;
    public static final long DAY_MS = 24L * 60 * 60 * 1000;
    /** 看板の文字の位置と大きさ（看板のドット単位） */
    public static final float LINE1_Y = 2.5F, LINE1_SCALE = 0.55F, LINE2_Y = 10.5F, LINE2_SCALE = 0.4F;
    /** 看板の16色（染料の色の順） */
    public static final int[] PALETTE = {0xFFF9FFFE, 0xFFF9801D, 0xFFC74EBD, 0xFF3AB3DA, 0xFFFED83D, 0xFF80C71F, 0xFFF38BAA, 0xFF474F52,
            0xFF9D9D97, 0xFF169C9C, 0xFF8932B8, 0xFF3C44AA, 0xFF835432, 0xFF5E7C16, 0xFFB02E26, 0xFF1D1D21};

    public static final class Product {
        ItemStack sample = ItemStack.EMPTY;   // 1回で買える分（数もふくむ）
        int price, stock;                     // stock：入っているアイテムの数
    }

    // ---- OP が決める ----
    int rentPrice = 0, rentDays = 30;
    // ---- 借りている人 ----
    UUID owner;
    String ownerName = "";
    long until;
    /** OP（管理者）が借りた屋台：何個でも借りられる・家賃なし・期限なし */
    boolean opShop;
    long earnings;
    final List<Product> products = new ArrayList<>();
    // ---- 看板 ----
    String line1 = "", line2 = "";
    int bg = 14, fg = 0;   // 色（染料の番号 0〜15）
    byte[] pixels = new byte[PIX_W * PIX_H];   // 0 = すき間（背景色）、1〜16 = 染料の色

    public StallBlockEntity(BlockPos pos, BlockState state) {
        super(ModStall.COUNTER_BE.get(), pos, state);
    }

    public int capacity() {
        return getBlockState().getBlock() instanceof StallBlock b ? b.slots : 9;
    }

    public boolean rented() {
        return owner != null;
    }

    // 看板ブロックが読む
    public String line1() { return line1; }
    public String line2() { return line2; }
    public int bg() { return bg; }
    public int fg() { return fg; }
    public byte[] pixels() { return pixels; }

    private String key() {
        return level.dimension().location() + "|" + worldPosition.getX() + "," + worldPosition.getY() + "," + worldPosition.getZ();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    // ================= 操作 =================
    @Override
    public void act(ServerPlayer p, CompoundTag d) {
        if (!(level instanceof ServerLevel sl)) return;
        expireIfDue(sl);
        String op = d.getString("op");
        boolean isOwner = owner != null && owner.equals(p.getUUID());
        boolean isOp = p.hasPermissions(2);
        switch (op) {
            case "rent" -> rent(p, sl);
            case "buy" -> buy(p, d.getInt("i"));
            case "add" -> {
                if (isOwner) add(p, d.getInt("price"), d.getInt("bundle"));
            }
            case "refill" -> {
                if (isOwner) refill(p, d.getInt("i"));
            }
            case "price" -> {
                if (isOwner && valid(d.getInt("i"))) {
                    products.get(d.getInt("i")).price = Math.max(1, Math.min(MAX_PRICE, d.getInt("price")));
                    changed();
                }
            }
            case "take" -> {
                if (isOwner) take(p, d.getInt("i"), false);
            }
            case "remove" -> {
                if (isOwner) take(p, d.getInt("i"), true);
            }
            case "collect" -> {
                if (isOwner && earnings > 0) {
                    Money.give(p, earnings);
                    p.displayClientMessage(Component.literal("§a売上 " + Money.text(earnings) + " を受け取った"), true);
                    earnings = 0;
                    changed();
                }
            }
            case "sign" -> {
                if (isOwner) sign(d);
            }
            case "cancel" -> {
                if (isOwner) evict(sl, "解約した");
            }
            case "config" -> {
                if (isOp) {
                    rentPrice = Math.max(0, Math.min(MAX_PRICE, d.getInt("rent")));
                    rentDays = Math.max(1, Math.min(365, d.getInt("days")));
                    changed();
                }
            }
            case "evict" -> {
                if (isOp && owner != null) evict(sl, "管理者が終わらせた");
            }
            default -> {}
        }
    }

    private boolean valid(int i) {
        return i >= 0 && i < products.size();
    }

    void rent(ServerPlayer p, ServerLevel sl) {
        if (owner != null) return;
        StallBank b = StallBank.get(sl.getServer());
        if (p.hasPermissions(2)) {   // OP は制限なし
            owner = p.getUUID();
            ownerName = p.getName().getString();
            opShop = true;
            until = Long.MAX_VALUE;
            earnings = 0;
            products.clear();
            line1 = ownerName + "の店";
            line2 = "";
            pixels = new byte[PIX_W * PIX_H];
            p.displayClientMessage(Component.literal("§a屋台を借りた！（管理者：何個でも・家賃なし・期限なし）"), true);
            sl.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6F, 1.4F);
            changed();
            return;
        }
        String had = b.rented.get(p.getUUID());
        if (had != null && !had.equals(key())) {
            p.displayClientMessage(Component.literal("§c露店は1人1つまでです（もう借りている屋台があります）"), true);
            return;
        }
        if (rentPrice > 0 && !Money.pay(p, rentPrice)) {
            p.displayClientMessage(Component.literal("§cお金が足りません（家賃 " + Money.text(rentPrice) + "）"), true);
            return;
        }
        owner = p.getUUID();
        ownerName = p.getName().getString();
        opShop = false;
        until = System.currentTimeMillis() + rentDays * DAY_MS;
        earnings = 0;
        products.clear();
        line1 = ownerName + "の店";
        line2 = "";
        pixels = new byte[PIX_W * PIX_H];
        b.rented.put(owner, key());
        b.setDirty();
        p.displayClientMessage(Component.literal("§a屋台を借りた！（" + rentDays + "日間）"), true);
        sl.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6F, 1.4F);
        changed();
    }

    void buy(ServerPlayer p, int i) {
        if (!valid(i) || owner == null) return;
        Product pr = products.get(i);
        int n = pr.sample.getCount();
        if (pr.stock < n) {
            p.displayClientMessage(Component.literal("§c売り切れです"), true);
            return;
        }
        if (owner.equals(p.getUUID())) {
            p.displayClientMessage(Component.literal("§7自分の店の商品は買えません"), true);
            return;
        }
        if (!Money.pay(p, pr.price)) {
            p.displayClientMessage(Component.literal("§cお金が足りません（" + Money.text(pr.price) + "）"), true);
            return;
        }
        ItemStack give = pr.sample.copy();
        if (!p.getInventory().add(give)) p.drop(give, false);
        pr.stock -= n;
        earnings += pr.price;
        level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.7F, 1.7F);
        p.displayClientMessage(Component.literal("§a" + pr.sample.getHoverName().getString() + " ×" + n + " を買った（" + Money.text(pr.price) + "）"), true);
        if (level instanceof ServerLevel sl) {
            ServerPlayer o = sl.getServer().getPlayerList().getPlayer(owner);
            if (o != null) o.displayClientMessage(Component.literal("§e🏮 露店で " + pr.sample.getHoverName().getString() + " が売れた！（" + Money.text(pr.price) + "）"), false);
        }
        changed();
    }

    /** 手に持っているアイテムを商品にする（同じ商品があれば補充） */
    void add(ServerPlayer p, int price, int bundle) {
        ItemStack hand = p.getMainHandItem();
        if (hand.isEmpty()) {
            p.displayClientMessage(Component.literal("§c売りたいアイテムを手に持ってね"), true);
            return;
        }
        for (int i = 0; i < products.size(); i++)
            if (ItemStack.isSameItemSameComponents(products.get(i).sample, hand)) {
                refill(p, i);
                return;
            }
        if (products.size() >= capacity()) {
            p.displayClientMessage(Component.literal("§cこの屋台に並べられるのは " + capacity() + " 種類までです"), true);
            return;
        }
        Product pr = new Product();
        pr.sample = hand.copyWithCount(Math.max(1, Math.min(hand.getMaxStackSize(), bundle)));
        pr.price = Math.max(1, Math.min(MAX_PRICE, price));
        pr.stock = hand.getCount();
        hand.setCount(0);
        products.add(pr);
        changed();
    }

    void refill(ServerPlayer p, int i) {
        if (!valid(i)) return;
        Product pr = products.get(i);
        int moved = 0;
        // 持ち物から、同じアイテムを全部入れる
        var inv = p.getInventory();
        for (int s = 0; s < inv.getContainerSize(); s++) {
            ItemStack st = inv.getItem(s);
            if (!st.isEmpty() && ItemStack.isSameItemSameComponents(st, pr.sample)) {
                moved += st.getCount();
                pr.stock += st.getCount();
                inv.setItem(s, ItemStack.EMPTY);
            }
        }
        p.displayClientMessage(Component.literal(moved > 0 ? "§a" + moved + "個 補充した" : "§7同じアイテムを持っていません"), true);
        changed();
    }

    /** 在庫を引き取る（remove なら商品ごと消す） */
    void take(ServerPlayer p, int i, boolean remove) {
        if (!valid(i)) return;
        Product pr = products.get(i);
        for (ItemStack s : stacks(pr)) if (!p.getInventory().add(s)) p.drop(s, false);
        pr.stock = 0;
        if (remove) products.remove(i);
        changed();
    }

    static List<ItemStack> stacks(Product pr) {
        List<ItemStack> out = new ArrayList<>();
        int left = pr.stock, max = pr.sample.getMaxStackSize();
        while (left > 0) {
            int n = Math.min(left, max);
            out.add(pr.sample.copyWithCount(n));
            left -= n;
        }
        return out;
    }

    void sign(CompoundTag d) {
        line1 = clip(d.getString("l1"), 24);
        line2 = clip(d.getString("l2"), 32);
        bg = Math.floorMod(d.getInt("bg"), 16);
        fg = Math.floorMod(d.getInt("fg"), 16);
        byte[] px = d.getByteArray("px");
        if (px.length == PIX_W * PIX_H) {
            for (int i = 0; i < px.length; i++) px[i] = (byte) Math.max(0, Math.min(16, px[i]));
            pixels = px;
        }
        changed();
    }

    private static String clip(String s, int n) {
        s = s.replace('§', ' ');
        return s.length() > n ? s.substring(0, n) : s;
    }

    /** レンタルを終わらせる：品物と売上は持ち主へ */
    void evict(ServerLevel sl, String why) {
        if (owner == null) return;
        List<ItemStack> back = new ArrayList<>();
        for (Product pr : products) back.addAll(stacks(pr));
        StallBank.giveBack(sl.getServer(), owner, back, earnings, why);
        StallBank b = StallBank.get(sl.getServer());
        if (key().equals(b.rented.get(owner))) b.rented.remove(owner);
        b.setDirty();
        owner = null;
        ownerName = "";
        opShop = false;
        until = 0;
        earnings = 0;
        products.clear();
        line1 = "";
        line2 = "";
        pixels = new byte[PIX_W * PIX_H];
        changed();
    }

    void expireIfDue(ServerLevel sl) {
        if (owner != null && !opShop && System.currentTimeMillis() > until) evict(sl, "レンタルの期限が来た");
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StallBlockEntity be) {
        if (level.getGameTime() % 200 == 0 && level instanceof ServerLevel sl) be.expireIfDue(sl);
    }

    /** 屋台がこわれたとき：品物と売上を返す */
    public void broken() {
        if (level instanceof ServerLevel sl) evict(sl, "屋台がこわされた");
    }

    // ================= 画面に送る様子 =================
    @Override
    public CompoundTag view(ServerPlayer p) {
        if (level instanceof ServerLevel sl) expireIfDue(sl);
        CompoundTag t = new CompoundTag();
        t.putBoolean("rented", owner != null);
        t.putBoolean("owner", owner != null && owner.equals(p.getUUID()));
        t.putBoolean("op", p.hasPermissions(2));
        t.putString("ownerName", ownerName);
        t.putLong("left", owner == null ? 0 : opShop ? -1 : Math.max(0, until - System.currentTimeMillis()));
        t.putInt("rent", rentPrice);
        t.putString("rentText", rentPrice == 0 ? "無料" : Money.text(rentPrice));
        t.putInt("days", rentDays);
        t.putInt("cap", capacity());
        t.putLong("earnings", earnings);
        t.putString("earningsText", Money.text(earnings));
        t.putLong("wallet", Money.walletInChips(p));
        ListTag l = new ListTag();
        for (Product pr : products) {
            CompoundTag c = new CompoundTag();
            { CompoundTag it = com.chigusa.jsncraft.util.SafeItems.save(pr.sample, p.registryAccess()); if (it != null) c.put("item", it); }
            c.putInt("price", pr.price);
            c.putString("priceText", Money.text(pr.price));
            c.putInt("stock", pr.stock);
            l.add(c);
        }
        t.put("products", l);
        writeSign(t);
        return t;
    }

    private void writeSign(CompoundTag t) {
        t.putString("l1", line1);
        t.putString("l2", line2);
        t.putInt("bg", bg);
        t.putInt("fg", fg);
        t.putByteArray("px", pixels);
    }

    private void readSign(CompoundTag t) {
        line1 = t.getString("l1");
        line2 = t.getString("l2");
        bg = t.getInt("bg");
        fg = t.getInt("fg");
        byte[] px = t.getByteArray("px");
        pixels = px.length == PIX_W * PIX_H ? px : new byte[PIX_W * PIX_H];
    }

    // ================= 保存と同期 =================
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putInt("rentPrice", rentPrice);
        tag.putInt("rentDays", rentDays);
        if (owner != null) {
            tag.putUUID("owner", owner);
            tag.putString("ownerName", ownerName);
            tag.putLong("until", until);
            tag.putBoolean("opShop", opShop);
            tag.putLong("earnings", earnings);
        }
        ListTag l = new ListTag();
        for (Product pr : products) {
            CompoundTag c = new CompoundTag();
            { CompoundTag it = com.chigusa.jsncraft.util.SafeItems.save(pr.sample, reg); if (it != null) c.put("item", it); }
            c.putInt("price", pr.price);
            c.putInt("stock", pr.stock);
            l.add(c);
        }
        tag.put("products", l);
        writeSign(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        rentPrice = tag.contains("rentPrice") ? tag.getInt("rentPrice") : 0;
        rentDays = tag.contains("rentDays") ? tag.getInt("rentDays") : 30;
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        ownerName = tag.getString("ownerName");
        until = tag.getLong("until");
        opShop = tag.getBoolean("opShop");
        earnings = tag.getLong("earnings");
        products.clear();
        for (Tag x : tag.getList("products", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            Product pr = new Product();
            pr.sample = com.chigusa.jsncraft.util.SafeItems.parse(reg, c.getCompound("item"));
            pr.price = c.getInt("price");
            pr.stock = c.getInt("stock");
            if (!pr.sample.isEmpty()) products.add(pr);
        }
        readSign(tag);
    }

    /** 画面側には看板・店主名・商品の見本（帳場の上に浮かべる）だけ送る */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
        CompoundTag t = new CompoundTag();
        writeSign(t);
        t.putString("ownerName", ownerName);
        ListTag l = new ListTag();
        if (owner != null) for (Product pr : products) if (pr.stock >= pr.sample.getCount()) l.add(pr.sample.copyWithCount(1).save(reg));
        t.put("show", l);
        return t;
    }

    /** 画面側：帳場の上に浮かべる商品 */
    public final List<ItemStack> shown = new ArrayList<>();

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider reg) {
        readSign(tag);
        ownerName = tag.getString("ownerName");
        shown.clear();
        for (Tag x : tag.getList("show", Tag.TAG_COMPOUND)) {
            ItemStack s = com.chigusa.jsncraft.util.SafeItems.parse(reg, x);
            if (!s.isEmpty()) shown.add(s);
        }
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider reg) {
        handleUpdateTag(pkt.getTag(), reg);
    }

    public String ownerName() {
        return ownerName;
    }
}
