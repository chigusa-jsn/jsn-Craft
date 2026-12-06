package com.chigusa.jsncraft.bulletin;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.casino.Chips;
import com.chigusa.jsncraft.compat.PhoneBridge;
import com.chigusa.jsncraft.cooking.ModCooking;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 掲示板クエスト：誰でも「〇〇を□個ほしい」と依頼を貼れる。貼るときに報酬（アイテム・チップ）を預ける。
 * ほかの人が品物を納品すると、その場で報酬がもらえて、品物は依頼した人のスマホチェスト（なければ掲示板の受け取り）に届く。
 * 期限が来たら、報酬は依頼した人の受け取りに戻る。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class Bulletin {
    public static final int MAX_PER_PLAYER = 5, MAX_TOTAL = 200, MAX_COUNT = 9 * 64;
    public static final int[] DAYS = {1, 3, 7};
    private static final long DAY_MS = 24L * 60 * 60 * 1000;

    public static final DeferredBlock<BulletinBlock> BLOCK = ModCooking.BLOCKS.register("bulletin_board",
            () -> new BulletinBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<BlockItem> ITEM = ModEntities.ITEMS.registerSimpleBlockItem(BLOCK);
    public static final DeferredHolder<MenuType<?>, MenuType<BulletinMenu>> MENU = ModCooking.MENUS.register("bulletin",
            () -> new MenuType<>(BulletinMenu::new, FeatureFlags.VANILLA_SET));

    public static void init() {}

    // ---------------- 開く・送る ----------------
    public static void open(ServerPlayer p, BlockPos pos) {
        expire(p.server);
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new BulletinMenu(id, inv, ContainerLevelAccess.create(p.level(), pos)),
                Component.literal("掲示板")));
        p.level().playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8F, 1.0F);
        send(p, "", false);
    }

    static void send(ServerPlayer p, String msg, boolean error) {
        BulletinData d = BulletinData.get(p.server);
        long now = System.currentTimeMillis();
        List<BulletinPayloads.View> views = new ArrayList<>();
        int mine = 0;
        for (BulletinData.Request r : d.requests) {
            boolean m = r.poster.equals(p.getUUID());
            if (m) mine++;
            views.add(new BulletinPayloads.View(r.id, r.posterName, m, r.wanted, r.count, r.rewards, r.chips, Math.max(0, r.expires - now), r.note));
        }
        BulletinData.Pickup pk = d.pickups.get(p.getUUID());
        PacketDistributor.sendToPlayer(p, new BulletinPayloads.State(views, pk == null ? List.of() : pk.items, pk == null ? 0 : pk.chips,
                Chips.count(p), mine, MAX_PER_PLAYER, msg, error));
    }

    /** 掲示板を開いている人みんなに、今の様子を送り直す */
    static void refreshAll(MinecraftServer server, ServerPlayer except) {
        for (ServerPlayer o : server.getPlayerList().getPlayers()) {
            if (o != except && o.containerMenu instanceof BulletinMenu) send(o, "", false);
        }
    }

    // ---------------- 操作 ----------------
    public static void handle(ServerPlayer p, BulletinPayloads.Action a) {
        if (!(p.containerMenu instanceof BulletinMenu menu) || !menu.stillValid(p)) return;
        expire(p.server);
        switch (a.action()) {
            case BulletinPayloads.POST -> post(p, menu, a);
            case BulletinPayloads.DELIVER -> deliver(p, a.id());
            case BulletinPayloads.CANCEL -> cancel(p, a.id());
            case BulletinPayloads.COLLECT -> collect(p);
            default -> send(p, "", false);
        }
    }

    /** 比べるときに気にしない部分（耐久・名前・修理の回数）を消したもの */
    private static ItemStack plain(ItemStack s) {
        ItemStack c = s.copyWithCount(1);
        c.remove(DataComponents.DAMAGE);
        c.remove(DataComponents.CUSTOM_NAME);
        c.remove(DataComponents.REPAIR_COST);
        return c;
    }

    public static boolean matches(ItemStack want, ItemStack have) {
        return !have.isEmpty() && have.is(want.getItem()) && ItemStack.isSameItemSameComponents(plain(want), plain(have));
    }

    private static void post(ServerPlayer p, BulletinMenu menu, BulletinPayloads.Action a) {
        BulletinData d = BulletinData.get(p.server);
        ItemStack want = a.wanted().isEmpty() ? ItemStack.EMPTY : plain(a.wanted());
        if (want.isEmpty()) { send(p, "ほしい物を決めてね（アイテムを持って枠をクリック）", true); return; }
        int count = a.count();
        if (count < 1 || count > MAX_COUNT) { send(p, "個数は 1〜" + MAX_COUNT + " だよ", true); return; }
        int days = 0;
        for (int dd : DAYS) if (dd == a.days()) days = dd;
        if (days == 0) { send(p, "期限をえらんでね", true); return; }
        long chips = Math.max(0, Math.min(1_000_000_000L, a.chips()));
        List<ItemStack> rewards = new ArrayList<>();
        for (int i = 0; i < menu.rewards.getContainerSize(); i++) if (!menu.rewards.getItem(i).isEmpty()) rewards.add(menu.rewards.getItem(i).copy());
        if (rewards.isEmpty() && chips <= 0) { send(p, "報酬をつけてね（アイテムかチップ）", true); return; }
        long mine = d.requests.stream().filter(r -> r.poster.equals(p.getUUID())).count();
        if (mine >= MAX_PER_PLAYER) { send(p, "依頼は1人 " + MAX_PER_PLAYER + " 件までだよ", true); return; }
        if (d.requests.size() >= MAX_TOTAL) { send(p, "掲示板がいっぱいだよ", true); return; }
        if (chips > 0 && !Chips.take(p, chips)) { send(p, "チップが足りないよ", true); return; }
        menu.rewards.clearContent();
        BulletinData.Request r = new BulletinData.Request();
        r.id = d.nextId++;
        r.poster = p.getUUID();
        r.posterName = p.getName().getString();
        r.wanted = want;
        r.count = count;
        r.rewards = rewards;
        r.chips = chips;
        r.expires = System.currentTimeMillis() + days * DAY_MS;
        r.note = a.note() == null ? "" : a.note().replace('§', '&').trim();
        if (r.note.length() > 40) r.note = r.note.substring(0, 40);
        d.requests.add(r);
        d.setDirty();
        p.containerMenu.broadcastChanges();
        p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.8F, 1.2F);
        String what = want.getHoverName().getString() + " ×" + count;
        PhoneBridge.news(p, "📌 " + r.posterName + " さんが掲示板に依頼を出しました：" + what, "item");
        send(p, "依頼を貼ったよ：" + what, false);
        refreshAll(p.server, p);
    }

    private static void deliver(ServerPlayer p, long id) {
        BulletinData d = BulletinData.get(p.server);
        BulletinData.Request r = d.find(id);
        if (r == null) { send(p, "その依頼はもうないよ", true); return; }
        if (r.poster.equals(p.getUUID())) { send(p, "自分の依頼には納品できないよ", true); return; }
        Inventory inv = p.getInventory();
        int have = 0;
        for (int i = 0; i < inv.items.size(); i++) if (matches(r.wanted, inv.items.get(i))) have += inv.items.get(i).getCount();
        if (have < r.count) { send(p, "品物が足りないよ（" + have + "/" + r.count + "）", true); return; }
        // 持ち物から取る（取った物はそのまま届ける）
        List<ItemStack> taken = new ArrayList<>();
        int left = r.count;
        for (int i = 0; i < inv.items.size() && left > 0; i++) {   // 防具・オフハンドからは取らない
            ItemStack s = inv.items.get(i);
            if (!matches(r.wanted, s)) continue;
            int n = Math.min(left, s.getCount());
            taken.add(s.split(n));
            left -= n;
        }
        d.requests.remove(r);
        // 依頼した人へ：スマホチェスト → 入りきらなければ掲示板の受け取り
        boolean allPhone = true;
        for (ItemStack s : taken) {
            ItemStack rest = PhoneBridge.deposit(p.server, r.poster, s);
            if (!rest.isEmpty()) {
                d.pickup(r.poster).items.add(rest);
                allPhone = false;
            }
        }
        // 納品した人へ：報酬
        for (ItemStack s : r.rewards) giveOrDrop(p, s.copy());
        if (r.chips > 0) Chips.give(p, r.chips);
        com.chigusa.jsncraft.bingo.Bingo.event(p, "bulletin");
        d.setDirty();
        p.containerMenu.broadcastChanges();
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.4F);
        String what = r.wanted.getHoverName().getString() + " ×" + r.count;
        String where = allPhone && PhoneBridge.hasPhone() ? "スマホのチェストに届いたよ" : "掲示板の「受け取り」に届いたよ";
        ServerPlayer poster = p.server.getPlayerList().getPlayer(r.poster);
        String text = p.getName().getString() + " さんが「" + what + "」を納品してくれたよ！ " + where;
        if (poster != null) {
            poster.sendSystemMessage(Component.literal("📌 " + text).withStyle(ChatFormatting.GOLD));
            PhoneBridge.notify(poster, "📌 納品されました", text);
            poster.level().playSound(null, poster.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.5F);
            if (poster.containerMenu instanceof BulletinMenu) send(poster, "", false);
        } else {
            d.notice(r.poster, text);
        }
        send(p, "納品したよ！ 報酬をどうぞ" + (r.chips > 0 ? "（チップ " + r.chips + " 枚）" : ""), false);
        refreshAll(p.server, p);
    }

    private static void cancel(ServerPlayer p, long id) {
        BulletinData d = BulletinData.get(p.server);
        BulletinData.Request r = d.find(id);
        if (r == null) { send(p, "その依頼はもうないよ", true); return; }
        boolean op = p.hasPermissions(2);
        if (!r.poster.equals(p.getUUID()) && !op) { send(p, "自分の依頼だけ取り下げられるよ", true); return; }
        d.requests.remove(r);
        if (r.poster.equals(p.getUUID())) {
            for (ItemStack s : r.rewards) giveOrDrop(p, s.copy());
            if (r.chips > 0) Chips.give(p, r.chips);
        } else {
            // OP が消したときは、報酬は依頼した人の受け取りへ
            BulletinData.Pickup pk = d.pickup(r.poster);
            for (ItemStack s : r.rewards) pk.items.add(s.copy());
            pk.chips += r.chips;
            d.notice(r.poster, "掲示板の依頼「" + r.wanted.getHoverName().getString() + "」が運営によって取り下げられました。報酬は掲示板の「受け取り」にあります");
        }
        d.setDirty();
        p.containerMenu.broadcastChanges();
        send(p, "依頼を取り下げたよ", false);
        refreshAll(p.server, p);
    }

    private static void collect(ServerPlayer p) {
        BulletinData d = BulletinData.get(p.server);
        BulletinData.Pickup pk = d.pickups.remove(p.getUUID());
        if (pk == null || pk.isEmpty()) { send(p, "受け取る物はないよ", true); return; }
        for (ItemStack s : pk.items) giveOrDrop(p, s);
        if (pk.chips > 0) Chips.give(p, pk.chips);
        d.setDirty();
        p.containerMenu.broadcastChanges();
        p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 1.0F);
        send(p, "受け取ったよ", false);
    }

    private static void giveOrDrop(ServerPlayer p, ItemStack s) {
        while (!s.isEmpty()) {
            ItemStack part = s.split(s.getMaxStackSize());
            if (!p.getInventory().add(part)) p.drop(part, false);
        }
    }

    // ---------------- 期限切れ・お知らせ ----------------
    static void expire(MinecraftServer server) {
        BulletinData d = BulletinData.get(server);
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (BulletinData.Request r : new ArrayList<>(d.requests)) {
            if (r.expires > now) continue;
            d.requests.remove(r);
            BulletinData.Pickup pk = d.pickup(r.poster);
            for (ItemStack s : r.rewards) pk.items.add(s.copy());
            pk.chips += r.chips;
            String text = "掲示板の依頼「" + r.wanted.getHoverName().getString() + " ×" + r.count + "」は期限切れになりました。報酬は掲示板の「受け取り」に戻っています";
            ServerPlayer poster = server.getPlayerList().getPlayer(r.poster);
            if (poster != null) {
                poster.sendSystemMessage(Component.literal("📌 " + text).withStyle(ChatFormatting.YELLOW));
                PhoneBridge.notify(poster, "📌 依頼の期限切れ", text);
            } else d.notice(r.poster, text);
            changed = true;
        }
        if (changed) {
            d.setDirty();
            refreshAll(server, null);
        }
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) {
        if (e.getServer().getTickCount() % 1200 == 0) expire(e.getServer());
    }

    @SubscribeEvent
    static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        BulletinData d = BulletinData.get(p.server);
        List<String> list = d.notices.remove(p.getUUID());
        if (list != null) {
            for (String s : list) p.sendSystemMessage(Component.literal("📌 " + s).withStyle(ChatFormatting.GOLD));
            d.setDirty();
        }
        BulletinData.Pickup pk = d.pickups.get(p.getUUID());
        if (pk != null && !pk.isEmpty())
            p.sendSystemMessage(Component.literal("📌 掲示板に受け取り待ちの物があるよ").withStyle(ChatFormatting.YELLOW));
    }


    private Bulletin() {}
}
