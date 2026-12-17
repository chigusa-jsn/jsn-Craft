package com.chigusa.jsncraft.casino;

import com.chigusa.jsncraft.job.JobService;
import com.chigusa.jsncraft.skill.SkillDefinition;
import com.chigusa.jsncraft.skill.SkillService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * 遊び人の「カジノの勝負勘」と、カジノで遊んだときの経験値。
 *  edge：0〜0.1 くらい。スロット・パチンコは当たりやすく、テーブルは負けた分が少しもどる。
 */
public final class CasinoLuck {

    public static double edge(ServerPlayer p) {
        double e = 0;
        for (String k : new String[]{"gad_casino_1", "gad_casino_2", "gad_casino_3"}) {
            SkillDefinition s = SkillService.passive(p, k);
            if (s != null) e += s.power();
        }
        e += com.chigusa.jsncraft.saisen.Saisen.casinoBonus(p);   // 賽銭のおみくじの御利益
        return Math.min(0.2, e);
    }

    /** カジノの台を開いたとき：いまのツキを画面下に出す（ある人だけ） */
    public static void announce(ServerPlayer p) {
        double skill = 0;
        for (String k : new String[]{"gad_casino_1", "gad_casino_2", "gad_casino_3"}) {
            SkillDefinition s = SkillService.passive(p, k);
            if (s != null) skill += s.power();
        }
        double shrine = com.chigusa.jsncraft.saisen.Saisen.casinoBonus(p);
        double total = edge(p);
        if (total <= 0) return;
        String pct = String.format("%.1f", total * 100);
        StringBuilder sb = new StringBuilder("§d🍀 カジノのツキ +" + pct + "%");
        if (skill > 0 && shrine > 0) sb.append(" §7（勝負勘 " + String.format("%.1f", skill * 100) + "%・おみくじ " + String.format("%.1f", shrine * 100) + "%）");
        else if (shrine > 0) sb.append(" §7（おみくじの御利益）");
        else sb.append(" §7（遊び人の勝負勘）");
        sb.append(" §8当たりやすさ+" + pct + "%／テーブルは負けた分の" + pct + "%がもどる");
        p.displayClientMessage(Component.literal(sb.toString()), true);
    }

    /** 負けたチップのうち、勝負勘の分だけもどす（テーブルゲーム） */
    public static void refund(ServerPlayer p, long lost) {
        if (lost <= 0) return;
        long back = (long) Math.floor(lost * edge(p));
        if (back <= 0 && lost >= 5 && p.getRandom().nextDouble() < lost * edge(p)) back = 1;
        if (back <= 0) return;
        Chips.give(p, back);
        p.displayClientMessage(Component.literal("§d遊び人のツキ：チップ " + back + " 枚がもどってきた"), false);
    }

    /** カジノで遊んだ：かけた枚数と、もどってきた枚数で経験値（遊び人のルール "casino_play" / "casino_jackpot"） */
    public static void played(ServerPlayer p, long bet, long won) {
        if (bet <= 0) return;
        com.chigusa.jsncraft.compat.PhoneBridge.casinoPlayed(p, bet, won);
        if (won >= bet * 20 && won >= 200)
            com.chigusa.jsncraft.compat.PhoneBridge.news(p, p.getName().getString() + " がカジノでチップ " + won + " 枚の大当たり！", "casino");
        double mult = Math.max(1, Math.min(20, bet / 5.0));
        JobService.onAction(p, r -> r.action().equals("casino_play"), mult);
        if (won >= bet * 10 && won >= 50) JobService.onAction(p, r -> r.action().equals("casino_jackpot"));
    }

    private CasinoLuck() {}
}
