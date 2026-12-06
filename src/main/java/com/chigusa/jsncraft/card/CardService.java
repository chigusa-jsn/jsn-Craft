package com.chigusa.jsncraft.card;

import com.chigusa.jsncraft.casino.CasinoBlock;
import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.CasinoLuck;
import com.chigusa.jsncraft.casino.Money;
import com.chigusa.jsncraft.compat.PhoneBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** カードマシンでパックを買う・アルバムとバインダーの出し入れ */
public final class CardService {
    /** パック：値段（チップ＝鉄コイン）と、レア度の確率、最後の1枚の最低レア度 */
    public static final int[] PRICE = {20, 100};
    public static final String[] PACK = {"ノーマルパック", "プレミアムパック"};
    static final double[][] RATES = {{64, 26, 8.3, 1.5, 0.2}, {0, 56, 35, 7.8, 1.2}};
    /** ダブったノーマル何枚で、ノーマルパック1つと交換できるか */
    public static final int DUPE_COST = 50;
    /** ダブり交換のポイント（100でノーマルパック1つ）：ノーマル50枚・レア25枚・スーパーレア10枚・ウルトラレア4枚・レジェンド1枚 */
    public static final int[] TRADE_POINT = {2, 4, 10, 25, 100, 0};
    public static final int TRADE_PACK = 100, TRADE_MAX_PACKS = 3;

    /** 持っている数（持ち物のカード＋持ち物にあるアルバムの中） */
    public static Map<String, Integer> owned(net.minecraft.world.entity.player.Player p) {
        Map<String, Integer> m = new java.util.HashMap<>();
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            CardList.Card c = CardItem.def(s);
            if (c != null) m.merge(c.id(), s.getCount(), Integer::sum);
            if (s.getItem() instanceof CardAlbumItem) CardAlbumItem.cards(s).forEach((k, v) -> m.merge(k, v, Integer::sum));
        }
        return m;
    }

    /** ダブったカードをパックと交換（各カード1枚は残す） */
    public static void trade(ServerPlayer p, CardPayloads.Trade req) {
        if (p.blockPosition().distSqr(req.pos()) > 64 || !(p.level().getBlockState(req.pos()).getBlock() instanceof CasinoBlock b) || b.game != CasinoGame.CARD) return;
        Map<String, Integer> want = new java.util.HashMap<>();
        for (String id : req.ids()) want.merge(id, 1, Integer::sum);
        Map<String, Integer> have = owned(p);
        int points = 0;
        for (var e : want.entrySet()) {
            CardList.Card c = Cards.get(e.getKey());
            if (c == null || c.special() || e.getValue() > have.getOrDefault(e.getKey(), 0) - 1) {
                p.displayClientMessage(Component.literal("§cダブっていないカードがまざっているよ"), true);
                PacketDistributor.sendToPlayer(p, new CardPayloads.Pack(List.of(), Money.walletInChips(p)));
                return;
            }
            points += TRADE_POINT[c.rarity()] * e.getValue();
        }
        int packs = Math.min(TRADE_MAX_PACKS, points / TRADE_PACK);
        if (packs <= 0) {
            p.displayClientMessage(Component.literal("§cポイントが足りないよ（" + points + " / " + TRADE_PACK + "）"), true);
            PacketDistributor.sendToPlayer(p, new CardPayloads.Pack(List.of(), Money.walletInChips(p)));
            return;
        }
        for (var e : want.entrySet()) removeCards(p, e.getKey(), e.getValue());
        List<String> got = new ArrayList<>();
        for (int k = 0; k < packs; k++) {
            for (CardList.Card c : roll(p, 0)) {
                got.add(c.id());
                give(p, CardItem.of(c.id()));
            }
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1F, 1.2F);
        PacketDistributor.sendToPlayer(p, new CardPayloads.Pack(got, Money.walletInChips(p)));
    }

    /** カードを n 枚とる（持ち物のカードから先に、次にアルバムから） */
    private static void removeCards(ServerPlayer p, String id, int n) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && n > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof CardItem && CardItem.id(s).equals(id)) {
                int t = Math.min(n, s.getCount());
                s.shrink(t);
                n -= t;
            }
        }
        for (int i = 0; i < inv.getContainerSize() && n > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!(s.getItem() instanceof CardAlbumItem)) continue;
            Map<String, Integer> m = CardAlbumItem.cards(s);
            int t = Math.min(n, m.getOrDefault(id, 0));
            if (t <= 0) continue;
            m.merge(id, -t, Integer::sum);
            CardAlbumItem.setCards(s, m);
            n -= t;
        }
    }
    static final int[] LAST_MIN = {1, 2};
    public static final int PER_PACK = 5;

    public static void buy(ServerPlayer p, CardPayloads.Buy req) {
        if (p.blockPosition().distSqr(req.pos()) > 64 || !(p.level().getBlockState(req.pos()).getBlock() instanceof CasinoBlock b) || b.game != CasinoGame.CARD) return;
        int k = req.pack() == 1 ? 1 : 0;
        List<String> got = new ArrayList<>();
        if (Money.pay(p, PRICE[k])) {
            for (CardList.Card c : roll(p, k)) {
                got.add(c.id());
                ItemStack s = CardItem.of(c.id());
                if (!p.getInventory().add(s)) p.drop(s, false);
            }
            CasinoLuck.played(p, PRICE[k], 0);
            p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1F, 1.2F);
        } else {
            p.displayClientMessage(Component.literal("お金が足りないよ"), true);
        }
        PacketDistributor.sendToPlayer(p, new CardPayloads.Pack(got, Money.walletInChips(p)));
    }

    /** パックの確率（表示用） */
    public static double[] rates(int k) {
        return RATES[k].clone();
    }

    /** パック1つ分（5枚）を引く */
    static List<CardList.Card> roll(ServerPlayer p, int k) {
        double luck = CasinoLuck.edge(p);
        List<CardList.Card> out = new ArrayList<>();
        for (int i = 0; i < PER_PACK; i++) {
            int r = rarity(p, RATES[k], luck);
            if (i == PER_PACK - 1) r = Math.max(r, LAST_MIN[k]);
            final int rr = r;
            List<CardList.Card> pool = CardList.COLLECT.stream().filter(c -> c.rarity() == rr).toList();
            CardList.Card c = pool.get(p.getRandom().nextInt(pool.size()));
            out.add(c);
            if (c.rarity() >= 2) com.chigusa.jsncraft.bingo.Bingo.event(p, "card_rare");
            if (c.rarity() >= 3)
                PhoneBridge.news(p, p.getName().getString() + " がカードパックから" + CardStats.RARITY[c.rarity()] + "「" + CardItem.name(c).getString() + "」を当てた！", "casino");
        }
        com.chigusa.jsncraft.bingo.Bingo.event(p, "cardpack");
        return out;
    }

    /** アルバムの中の、ダブっているノーマルの枚数（1枚は残す） */
    public static int spareNormals(Map<String, Integer> album) {
        int n = 0;
        for (var e : album.entrySet()) {
            CardList.Card c = Cards.get(e.getKey());
            if (c != null && c.rarity() == 0) n += Math.max(0, e.getValue() - 1);
        }
        return n;
    }

    private static int rarity(ServerPlayer p, double[] rates, double luck) {
        double[] w = rates.clone();
        for (int i = 2; i < 5; i++) w[i] *= 1 + luck * 2;
        double sum = 0;
        for (double v : w) sum += v;
        double x = p.getRandom().nextDouble() * sum;
        for (int i = 0; i < 5; i++) {
            x -= w[i];
            if (x < 0) return i;
        }
        return 0;
    }

    public static void action(ServerPlayer p, CardPayloads.Action a) {
        InteractionHand hand = a.hand() == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack held = a.hand() == 2 ? equippedBinder(p) : p.getItemInHand(hand);
        var inv = p.getInventory();
        switch (a.kind()) {
            case 0 -> {   // アルバムに全部しまう
                if (!(held.getItem() instanceof CardAlbumItem)) return;
                Map<String, Integer> m = CardAlbumItem.cards(held);
                int n = 0;
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack s = inv.getItem(i);
                    CardList.Card c = CardItem.def(s);
                    if (c == null) continue;
                    m.merge(c.id(), s.getCount(), Integer::sum);
                    n += s.getCount();
                    inv.setItem(i, ItemStack.EMPTY);
                }
                CardAlbumItem.setCards(held, m);
                if (n > 0) p.displayClientMessage(Component.literal("カードを " + n + " 枚しまったよ"), true);
            }
            case 1 -> {   // アルバムから1枚出す
                if (!(held.getItem() instanceof CardAlbumItem)) return;
                Map<String, Integer> m = CardAlbumItem.cards(held);
                if (m.getOrDefault(a.card(), 0) <= 0) return;
                m.merge(a.card(), -1, Integer::sum);
                CardAlbumItem.setCards(held, m);
                give(p, CardItem.of(a.card()));
            }
            case 2 -> {   // バインダーに入れる（持ち物か、持っているアルバムから）
                if (!(held.getItem() instanceof CardBinderItem) || Cards.get(a.card()) == null) return;
                List<String> cs = new ArrayList<>(CardBinderItem.cards(held));
                if (cs.size() >= CardBinderItem.SLOTS || cs.contains(a.card())) return;
                if (!takeOne(p, a.card())) return;
                cs.add(a.card());
                CardBinderItem.setCards(held, cs);
            }
            case 3 -> {   // バインダーから出す
                if (!(held.getItem() instanceof CardBinderItem)) return;
                List<String> cs = new ArrayList<>(CardBinderItem.cards(held));
                if (!cs.remove(a.card())) return;
                CardBinderItem.setCards(held, cs);
                give(p, CardItem.of(a.card()));
            }
            case 4 -> {   // ダブったノーマル50枚で、ノーマルパック1つ（アルバムに直接入る）
                if (!(held.getItem() instanceof CardAlbumItem)) return;
                Map<String, Integer> m = CardAlbumItem.cards(held);
                if (spareNormals(m) < DUPE_COST) {
                    p.displayClientMessage(Component.literal("§cダブったノーマルが " + DUPE_COST + " 枚いるよ（いま " + spareNormals(m) + " 枚）"), true);
                    return;
                }
                int need = DUPE_COST;
                while (need > 0) {   // たくさんダブっているカードから使う
                    String best = null;
                    int bestN = 1;
                    for (var e : m.entrySet()) {
                        CardList.Card c = Cards.get(e.getKey());
                        if (c != null && c.rarity() == 0 && e.getValue() > bestN) {
                            best = e.getKey();
                            bestN = e.getValue();
                        }
                    }
                    if (best == null) break;
                    m.merge(best, -1, Integer::sum);
                    need--;
                }
                StringBuilder sb = new StringBuilder();
                for (CardList.Card c : roll(p, 0)) {
                    m.merge(c.id(), 1, Integer::sum);
                    if (sb.length() > 0) sb.append("、");
                    sb.append(CardStats.FMT[c.rarity()]).append(CardItem.name(c).getString()).append("§f");
                }
                CardAlbumItem.setCards(held, m);
                p.sendSystemMessage(Component.literal("§eダブったノーマル " + DUPE_COST + " 枚でパックを開けた！ §f" + sb + " §7（アルバムに入ったよ）"));
                p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1F, 1.2F);
            }
            case 5 -> {   // バインダーのプリセットを切り替える
                if (!(held.getItem() instanceof CardBinderItem)) return;
                try {
                    CardBinderItem.switchTo(held, Integer.parseInt(a.card()));
                } catch (NumberFormatException ignored) {
                }
            }
            case 6 -> {   // コンプリートしたアルバムで、スティーブと交換（1人1回）
                if (!(held.getItem() instanceof CardAlbumItem)) return;
                Map<String, Integer> m = CardAlbumItem.cards(held);
                for (CardList.Card c : CardList.COLLECT) if (m.getOrDefault(c.id(), 0) <= 0) {
                    p.displayClientMessage(Component.literal("§cアルバムをコンプリートすると交換できるよ"), true);
                    return;
                }
                if (!SpecialCards.claim(p)) {
                    p.displayClientMessage(Component.literal("§cスティーブとの交換は1人1回までだよ"), true);
                    return;
                }
                for (CardList.Card c : CardList.COLLECT) m.merge(c.id(), -1, Integer::sum);   // 全種類1枚ずつと交換
                CardAlbumItem.setCards(held, m);
                give(p, CardItem.of("steve"));
                p.sendSystemMessage(Component.literal("§b§l✦ アルバムコンプリート！ §f全種類1枚ずつと交換で、特別なカード「スティーブ」をもらった！ §7（全能力 +10%）"));
                PhoneBridge.news(p, p.getName().getString() + " がカードアルバムをコンプリートして「スティーブ」を手に入れた！", "casino");
                p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1F, 1F);
            }
            default -> {}
        }
    }

    /** Curios の「カードバインダー」の枠につけているバインダー（なければ空） */
    public static ItemStack equippedBinder(net.minecraft.world.entity.LivingEntity e) {
        return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(e)
                .flatMap(h -> h.findFirstCurio(st -> st.getItem() instanceof CardBinderItem))
                .map(top.theillusivec4.curios.api.SlotResult::stack).orElse(ItemStack.EMPTY);
    }

    private static boolean takeOne(ServerPlayer p, String id) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof CardItem && CardItem.id(s).equals(id)) {
                s.shrink(1);
                return true;
            }
        }
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof CardAlbumItem) {
                Map<String, Integer> m = CardAlbumItem.cards(s);
                if (m.getOrDefault(id, 0) > 0) {
                    m.merge(id, -1, Integer::sum);
                    CardAlbumItem.setCards(s, m);
                    return true;
                }
            }
        }
        return false;
    }

    private static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) p.drop(s, false);
    }

    private CardService() {}
}
