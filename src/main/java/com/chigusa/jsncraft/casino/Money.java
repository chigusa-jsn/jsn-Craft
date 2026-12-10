package com.chigusa.jsncraft.casino;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * お金の出入り口（jsn-Craft の中で、お金にさわるのはここだけ）。
 * Lightman's Currency が入っていれば、そのコイン（銅・鉄・金・エメラルド・ダイヤ・ネザライト、10枚で1つ上）を使う。
 * 入っていなければ、エメラルド（1個＝チップ10枚）で代わりにする。
 * 値段は「チップの枚数」で数える。チップ1枚 ＝ 鉄コイン1枚（銅コイン10枚）。
 */
public final class Money {

    private static final String LC = "lightmanscurrency";
    /** ライトマンのコイン（銅コインいくつ分か） */
    private static final String[] COINS = {"coin_copper", "coin_iron", "coin_gold", "coin_emerald", "coin_diamond", "coin_netherite"};
    private static final long[] COIN_VALUE = {1, 10, 100, 1_000, 10_000, 100_000};
    /** チップ1枚 ＝ 銅コイン10枚 */
    public static final long COPPER_PER_CHIP = 10;
    /** ライトマンがないとき：エメラルド1個 ＝ チップ10枚 */
    public static final int CHIPS_PER_EMERALD = 10;

    private static final String[] COIN_NAME = {"銅", "鉄", "金", "エメラルド", "ダイヤ", "ネザライト"};

    /** チップ chips 枚分の金額をコインで書く（例：30 → 「金コイン3枚」、25 → 「金コイン2枚・鉄コイン5枚」）。大きいほうから2種類まで */
    public static String text(long chips) {
        if (!hasLightman()) return "エメラルド" + Math.max(1, (chips + CHIPS_PER_EMERALD - 1) / CHIPS_PER_EMERALD) + "個";
        long c = Math.max(0, chips) * COPPER_PER_CHIP;
        if (c == 0) return "0";
        StringBuilder sb = new StringBuilder();
        int parts = 0;
        for (int i = COIN_VALUE.length - 1; i >= 0 && parts < 2; i--) {
            long n = c / COIN_VALUE[i];
            if (n == 0) { if (parts > 0) break; continue; }
            if (parts > 0) sb.append("・");
            sb.append(COIN_NAME[i]).append("コイン").append(n).append("枚");
            c -= n * COIN_VALUE[i];
            parts++;
            if (c == 0) break;
        }
        return sb.toString();
    }

    public static boolean hasLightman() {
        return BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(LC, COINS[0]));
    }

    private static Item coin(int i) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(LC, COINS[i]));
    }

    // ================= ライトマンのお金の窓口（財布の中のコインも数える） =================
    // コンパイル時にライトマンがなくても動くように、名前で呼び出す

    private static final String API = "io.github.lightman314.lightmanscurrency.api.money.MoneyAPI";
    private static final String COIN_VALUE_CLASS = "io.github.lightman314.lightmanscurrency.api.money.value.builtin.CoinValue";
    private static boolean lcBroken;

    private static final String HANDLER = "io.github.lightman314.lightmanscurrency.api.capability.money.IMoneyHandler";
    private static final String VIEWER = "io.github.lightman314.lightmanscurrency.api.money.value.holder.IMoneyViewer";
    private static final String MONEY_VALUE = "io.github.lightman314.lightmanscurrency.api.money.value.MoneyValue";
    private static final String MONEY_VIEW = "io.github.lightman314.lightmanscurrency.api.money.value.MoneyView";

    // メソッドは公開されている型（インターフェースや親クラス）から取る。中身のクラスが非公開だと呼べないため
    private static Object holder(ServerPlayer p) throws Exception {
        Class<?> apiClass = Class.forName(API);
        Object api = apiClass.getMethod("getApi").invoke(null);
        return apiClass.getMethod("GetPlayersMoneyHandler", net.minecraft.world.entity.player.Player.class).invoke(api, p);
    }

    private static Object value(long copper) throws Exception {
        return Class.forName(COIN_VALUE_CLASS).getMethod("fromNumber", String.class, long.class).invoke(null, "main", copper);
    }

    private static long coreValue(Object moneyValue) throws Exception {
        return (long) Class.forName(MONEY_VALUE).getMethod("getCoreValue").invoke(moneyValue);
    }

    private static boolean isEmpty(Object moneyValue) throws Exception {
        return (boolean) Class.forName(MONEY_VALUE).getMethod("isEmpty").invoke(moneyValue);
    }

    private static java.lang.reflect.Method handlerMethod(String name) throws Exception {
        return Class.forName(HANDLER).getMethod(name, Class.forName(MONEY_VALUE), boolean.class);
    }

    /** 持ち物＋財布のお金（銅コインいくつ分か）。うまくいかなければ -1 */
    private static long lcCopper(ServerPlayer p) {
        if (lcBroken) return -1;
        try {
            Object h = holder(p);
            Object view = Class.forName(VIEWER).getMethod("getStoredMoney").invoke(h);
            Object one = value(1);
            String unique = (String) Class.forName(MONEY_VALUE).getMethod("getUniqueName").invoke(one);
            Object v = Class.forName(MONEY_VIEW).getMethod("valueOf", String.class).invoke(view, unique);
            return coreValue(v);
        } catch (Throwable e) {
            lcBroken = true;
            com.chigusa.jsncraft.JsnCraft.LOGGER.warn("[jsn-Craft] ライトマンの財布が読めないので、持ち物のコインだけ使います: {}", e.toString());
            return -1;
        }
    }

    /** 持ち物＋財布から払う。0: 払えた、1: 足りない、-1: 窓口が使えない */
    private static int lcPay(ServerPlayer p, long copper) {
        if (lcBroken) return -1;
        try {
            Object h = holder(p);
            java.lang.reflect.Method extract = handlerMethod("extractMoney");
            if (!isEmpty(extract.invoke(h, value(copper), true))) return 1;
            Object rest = extract.invoke(h, value(copper), false);
            return isEmpty(rest) ? 0 : 1;
        } catch (Throwable e) {
            lcBroken = true;
            com.chigusa.jsncraft.JsnCraft.LOGGER.warn("[jsn-Craft] ライトマンの財布から払えないので、持ち物のコインだけ使います: {}", e.toString());
            return -1;
        }
    }

    /** 財布から払えるか（払わずに確かめる）。0: 払える、1: 足りない、-1: 窓口が使えない */
    private static int lcCanPay(ServerPlayer p, long copper) {
        if (lcBroken) return -1;
        try {
            Object h = holder(p);
            return isEmpty(handlerMethod("extractMoney").invoke(h, value(copper), true)) ? 0 : 1;
        } catch (Throwable e) {
            return -1;
        }
    }

    private static void takeAllCoins(Inventory inv) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            for (int c = 0; c < COINS.length; c++) if (!s.isEmpty() && s.is(coin(c))) inv.setItem(i, ItemStack.EMPTY);
        }
    }

    /** 持ち物か財布に入れる（入りきらなければ足元に落とす）。うまくいけば true */
    private static boolean lcGive(ServerPlayer p, long copper) {
        if (lcBroken) return false;
        try {
            Object h = holder(p);
            Object rest = handlerMethod("insertMoney").invoke(h, value(copper), false);
            long left = coreValue(rest);
            if (left > 0) giveCopperItems(p, left);
            return true;
        } catch (Throwable e) {
            lcBroken = true;
            com.chigusa.jsncraft.JsnCraft.LOGGER.warn("[jsn-Craft] ライトマンの財布に入れられないので、持ち物にコインで渡します: {}", e.toString());
            return false;
        }
    }

    /** 持っているお金（チップの枚数で。ライトマンなら銅コインの端数は切り捨て）。持ち物のコイン＋財布の中 */
    public static long walletInChips(ServerPlayer p) {
        if (hasLightman()) {
            long c = lcCopper(p);   // ライトマンの窓口は財布の中だけを数えるので、持ち物のコインは別に足す
            return (Math.max(0, c) + copper(p.getInventory())) / COPPER_PER_CHIP;
        }
        return (long) p.getInventory().countItem(Items.EMERALD) * CHIPS_PER_EMERALD;
    }

    private static long copper(Inventory inv) {
        long sum = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            for (int c = 0; c < COINS.length; c++) if (!s.isEmpty() && s.is(coin(c))) sum += COIN_VALUE[c] * s.getCount();
        }
        return sum;
    }

    /** チップ chips 枚分のお金を払う。足りなければ何もせず false */
    public static boolean pay(ServerPlayer p, long chips) {
        if (chips <= 0) return true;
        Inventory inv = p.getInventory();
        if (hasLightman()) {
            long cost = chips * COPPER_PER_CHIP, have = copper(inv);
            if (have < cost) {
                // 持ち物のコインで足りない分は財布から（先に払えるか確かめる）
                long rest = cost - have;
                if (lcCanPay(p, rest) != 0 || lcPay(p, rest) != 0) return false;
                takeAllCoins(inv);
                return true;
            }
            // 持ち物のコインで払う：いったん全部とって、おつりを大きいコインから返す
            takeAllCoins(inv);
            giveCopperItems(p, have - cost);
            return true;
        }
        if (chips % CHIPS_PER_EMERALD != 0) return false;
        int need = (int) (chips / CHIPS_PER_EMERALD);
        if (inv.countItem(Items.EMERALD) < need) return false;
        for (int i = 0; i < inv.getContainerSize() && need > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(Items.EMERALD)) {
                int t = Math.min(need, s.getCount());
                s.shrink(t);
                need -= t;
            }
        }
        return true;
    }

    /** チップ chips 枚分のお金を渡す（ライトマンがないときは10枚単位） */
    public static boolean give(ServerPlayer p, long chips) {
        if (chips <= 0) return true;
        if (hasLightman()) {
            if (!lcGive(p, chips * COPPER_PER_CHIP)) giveCopperItems(p, chips * COPPER_PER_CHIP);
            return true;
        }
        if (chips % CHIPS_PER_EMERALD != 0) return false;
        giveItems(p, Items.EMERALD, chips / CHIPS_PER_EMERALD);
        return true;
    }

    private static void giveCopperItems(ServerPlayer p, long copper) {
        for (int c = COINS.length - 1; c >= 0 && copper > 0; c--) {
            long n = copper / COIN_VALUE[c];
            if (n > 0) {
                giveItems(p, coin(c), n);
                copper -= n * COIN_VALUE[c];
            }
        }
    }

    static void giveItems(ServerPlayer p, Item item, long count) {
        while (count > 0) {
            int n = (int) Math.min(count, item.getDefaultMaxStackSize());
            ItemStack s = new ItemStack(item, n);
            if (!p.getInventory().add(s)) p.drop(s, false);
            count -= n;
        }
    }

    // ================= ライトマンの銀行口座（ATM） =================
    private static final String BANK = "io.github.lightman314.lightmanscurrency.api.money.bank.";

    private static Object bankAccount(ServerPlayer p) throws Exception {
        Object ref = Class.forName(BANK + "reference.builtin.PlayerBankReference").getMethod("of", java.util.UUID.class).invoke(null, p.getUUID());
        return ref == null ? null : Class.forName(BANK + "reference.BankReference").getMethod("get").invoke(ref);
    }

    /** 口座の残高（銅コインの枚数ぶん）。口座が使えなければ -1 */
    public static long bankCopper(ServerPlayer p) {
        if (!hasLightman()) return -1;
        try {
            Object acc = bankAccount(p);
            if (acc == null) return -1;
            Object st = Class.forName(BANK + "IBankAccount").getMethod("getMoneyStorage").invoke(acc);
            String unique = (String) Class.forName(MONEY_VALUE).getMethod("getUniqueName").invoke(value(1));
            Object v = st.getClass().getMethod("valueOf", String.class).invoke(st, unique);
            return coreValue(v);
        } catch (Throwable t) {
            return -1;
        }
    }

    /** 口座から copper 引き出して消す（足りなければ何もせず false） */
    public static boolean bankTake(ServerPlayer p, long copper) {
        if (copper <= 0) return true;
        if (bankCopper(p) < copper) return false;
        try {
            Object acc = bankAccount(p);
            Object got = Class.forName(BANK + "IBankAccount").getMethod("withdrawMoney", Class.forName(MONEY_VALUE)).invoke(acc, value(copper));
            return got != null && !isEmpty(got) && coreValue(got) >= copper;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 口座に copper 入れる */
    public static boolean bankGive(ServerPlayer p, long copper) {
        if (copper <= 0) return true;
        try {
            Object acc = bankAccount(p);
            if (acc == null) return false;
            Class.forName(BANK + "IBankAccount").getMethod("depositMoney", Class.forName(MONEY_VALUE)).invoke(acc, value(copper));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 両替1回で動かせるチップの単位（ライトマンがないときはエメラルド1個＝10枚） */
    public static int unit() {
        return hasLightman() ? 1 : CHIPS_PER_EMERALD;
    }

    private Money() {}
}
