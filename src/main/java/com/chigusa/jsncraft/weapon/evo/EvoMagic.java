package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.weapon.StaffItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Rarity;

import java.util.List;

/**
 * 分岐ツリーの魔法の武器（杖・魔導書・聖杖）。
 * 剛＝魔法の威力（聖杖は回復の力）、迅＝マナと連射。属性があれば、同じ属性の魔法が強くなり、右クリックの弾もその属性になる。極は「星」。
 */
public interface EvoMagic extends EvoItem {

    /** 魔法の属性（極は星） */
    static Elem elem(EvoTree.Node n) {
        return n.kind() == EvoTree.Kind.KIWAMI ? Elem.STAR : n.elem();
    }

    /** 同じ属性の魔法の強さ +○ */
    static double boost(EvoTree.Node n) {
        if (elem(n) == Elem.NONE || n.kind() == EvoTree.Kind.START) return 0;
        return 0.08 + 0.025 * (n.tier() - 2);
    }

    /** 聖杖の剛：回復の力 +○ */
    static double heal(EvoTree.Node n) {
        return n.w() == EvoTree.W.HOLY && n.gou() && n.kind() != EvoTree.Kind.START ? 0.05 + 0.02 * n.tier() : 0;
    }

    static int color(EvoTree.Node n) {
        return switch (elem(n)) {
            case FIRE -> 0xFF6A30;
            case LIGHT -> 0xFFF0A0;
            case EARTH -> 0xC09060;
            case DARK -> 0xA070E0;
            case WATER -> 0x60B0FF;
            case ICE -> 0xC8F0FF;
            case WIND -> 0x80F0C0;
            case THUNDER -> 0xFFF060;
            case STAR -> 0xFFE070;
            default -> n.w() == EvoTree.W.HOLY ? 0xFFF0B0 : n.w() == EvoTree.W.GRIMOIRE ? 0x7AE0C0 : 0x9AD8FF;
        };
    }

    static StaffItem.Tier tier(EvoTree.Node n) {
        int t = n.tier();
        double magic = new double[]{0, 0.05, 0.10, 0.16, 0.22, 0.26, 0.30, 0.40}[t];
        int mana = new int[]{0, 10, 20, 30, 40, 48, 55, 70}[t];
        float bolt = new float[]{0, 4F, 5F, 6.5F, 8F, 9F, 10F, 12.5F}[t];
        float melee = new float[]{0, 2F, 2.5F, 3F, 3.5F, 3.75F, 4F, 4.5F}[t];
        int dur = new int[]{0, 200, 400, 800, 1800, 2200, 2500, 3200}[t];
        if (n.gou()) {
            magic += n.w() == EvoTree.W.HOLY ? 0.01 : 0.03 + 0.005 * t;
            bolt += 1F;
        } else mana += 10 + 2 * t;
        if (n.kind() == EvoTree.Kind.KIWAMI) magic += 0.03;
        Rarity r = n.rarity();
        return new StaffItem.Tier(t, n.id(), n.name(), dur, melee, Math.round(magic * 1000) / 1000.0, mana, bolt, r, color(n), t >= 4);
    }

    /** 右クリックの弾の間隔（迅は速い） */
    static int cooldown(EvoTree.Node n) {
        return 14 - Math.min(6, n.tier()) - (n.gou() ? 0 : 2);
    }

    static void lines(EvoTree.Node n, StaffItem.Tier t, String who, String bolt, List<Component> lines) {
        lines.add(EvoItem.head(who, n));
        lines.add(Component.literal("右クリック：" + bolt + "（ダメージ " + t.bolt() + "・マナ 3）" + (elem(n) != Elem.NONE ? "・" + Affinity.name(elem(n)) + "属性" : ""))
                .withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal("持つと 魔法の威力 +" + Math.round(t.magic() * 100) + "%・最大マナ +" + t.mana()).withStyle(ChatFormatting.BLUE));
        if (heal(n) > 0) lines.add(Component.literal("回復の力 +" + Math.round(heal(n) * 100) + "%").withStyle(ChatFormatting.BLUE));
        if (!n.gou()) lines.add(Component.literal("弾を撃つ間隔が短い").withStyle(ChatFormatting.BLUE));
        String eff = boost(n) > 0 ? Affinity.name(elem(n)) + "の魔法 +" + Math.round(boost(n) * 100) + "%" : null;
        EvoItem.tail(n, lines, eff);
    }
}
