package com.chigusa.jsncraft.casino;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * カジノチップ（1・10・100・1000・10000・100000）を数える・払う・渡す。
 * スマホの中のチップ（{@link ChipBank}）も合わせて数え、払うときはスマホの中から先に使う。
 */
public final class Chips {

    public static long count(ServerPlayer p) {
        return itemCount(p) + ChipBank.get(p.server).balance(p.getUUID());
    }

    /** 持ち物の実物のチップだけ */
    public static long itemCount(ServerPlayer p) {
        Inventory inv = p.getInventory();
        long sum = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof ChipItem c) sum += (long) c.value * s.getCount();
        }
        return sum;
    }

    /** n 枚ぶん払う（大きいチップはくずして、おつりを返す）。足りなければ false */
    public static boolean take(ServerPlayer p, long n) {
        if (n <= 0) return true;
        if (count(p) < n) return false;
        ChipBank bank = ChipBank.get(p.server);
        long inBank = bank.balance(p.getUUID());
        long fromBank = Math.min(inBank, n);
        bank.set(p.getUUID(), inBank - fromBank);
        n -= fromBank;
        if (n <= 0) return true;
        long have = itemCount(p);
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof ChipItem) inv.setItem(i, ItemStack.EMPTY);
        }
        giveItems(p, have - n);
        return true;
    }

    /**
     * ゲームで勝ったとき：payout（かけた分ふくむ）を渡す。博徒の「ツキ」は、勝った分（payout − stake）だけが 5% で2倍。
     * 両替・返金・預かりの返却などは give を使う（ツキはかからない）
     */
    public static void win(ServerPlayer p, long payout, long stake) {
        if (payout <= 0) return;
        long profit = payout - Math.max(0, stake);
        if (profit > 0 && com.chigusa.jsncraft.skill.SkillService.passive(p, "gamble_lucky") != null && p.getRandom().nextDouble() < 0.05) {
            payout += profit;
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("§6§l★ ツキが来た！ 勝ち分2倍 §f+" + profit + " 枚"), false);
        }
        give(p, payout);
    }

    /** 渡す。「勝ったチップはスマホに入れる」にしている人はスマホの中へ（ツキはかからない） */
    public static void give(ServerPlayer p, long n) {
        if (n <= 0) return;
        ChipBank bank = ChipBank.get(p.server);
        if (bank.auto(p.getUUID())) {
            bank.set(p.getUUID(), bank.balance(p.getUUID()) + n);
            return;
        }
        giveItems(p, n);
    }

    /** 持ち物のチップを全部スマホに入れる。入れた枚数を返す */
    public static long charge(ServerPlayer p) {
        long have = itemCount(p);
        if (have <= 0) return 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof ChipItem) inv.setItem(i, ItemStack.EMPTY);
        }
        ChipBank bank = ChipBank.get(p.server);
        bank.set(p.getUUID(), bank.balance(p.getUUID()) + have);
        return have;
    }

    /** スマホの中から n 枚を実物にする */
    public static boolean withdraw(ServerPlayer p, long n) {
        ChipBank bank = ChipBank.get(p.server);
        long b = bank.balance(p.getUUID());
        if (n <= 0 || n > b) return false;
        bank.set(p.getUUID(), b - n);
        giveItems(p, n);
        return true;
    }

    /** 実物のチップで渡す（大きいチップから） */
    public static void giveItems(ServerPlayer p, long n) {
        for (int i = ModCasino.CHIPS.size() - 1; i >= 0 && n > 0; i--) {
            ChipItem c = ModCasino.CHIPS.get(i).get();
            long k = n / c.value;
            if (k > 0) {
                Money.giveItems(p, c, k);
                n -= k * c.value;
            }
        }
    }

    private Chips() {}
}
