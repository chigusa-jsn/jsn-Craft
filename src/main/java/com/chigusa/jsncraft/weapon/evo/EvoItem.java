package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/** 分岐ツリーの武器（刀・大盾・騎士剣・三叉槍）に共通 */
public interface EvoItem {
    EvoTree.Node node();

    /** 説明の1行目：「剣士の刀（5段目・剛・火）」など */
    static Component head(String who, EvoTree.Node n) {
        String kind = switch (n.kind()) {
            case MU -> "無";
            case KIWAMI -> "極";
            case ELEM -> Affinity.name(n.elem());
            default -> "";
        };
        String s = who + "（" + n.tier() + "段目" + (n.style().isEmpty() ? "" : "・" + n.style()) + (kind.isEmpty() ? "" : "・" + kind) + "）";
        return Component.literal(s).withStyle(ChatFormatting.DARK_AQUA);
    }

    /** 進化台で見せる性能の1行 */
    static String stats(EvoTree.Node n) {
        return switch (n.w()) {
            case KATANA -> "攻撃力 " + n.damage() + "・攻撃速度 " + String.format("%.2f", n.speed());
            case SWORD -> {
                var s = EvoSwordItem.spec(n);
                yield "攻撃力 " + s.damage() + "・攻撃速度 " + String.format("%.2f", s.speed());
            }
            case SHIELD -> {
                var s = EvoShieldItem.spec(n);
                double r = EvoShieldItem.reflect(n);
                yield "防御力 +" + (int) s.armor() + "・受けるダメージ -" + Math.round(s.dr() * 100) + "%" + (r > 0 ? "・反撃 " + Math.round(r * 100) + "%" : "");
            }
            case AXE -> {
                var s = EvoAxeItem.spec(n);
                yield "攻撃力 " + s.damage() + "・攻撃速度 " + String.format("%.2f", s.speed());
            }
            case SPEAR -> {
                var s = EvoSpearItem.spec(n);
                yield "攻撃力 " + s.damage() + "・攻撃速度 " + String.format("%.2f", s.speed());
            }
            case DAGGER -> {
                var s = EvoDaggerItem.spec(n);
                yield "攻撃力 " + s.damage() + "・攻撃速度 " + String.format("%.2f", s.speed());
            }
            case GAUNTLET -> {
                var s = EvoGauntletItem.spec(n);
                yield "パンチ +" + s.punch() + (s.armor() > 0 ? "・防御力 +" + (int) s.armor() : "");
            }
            case WHIP -> {
                var s = EvoWhipItem.spec(n);
                yield "攻撃力 " + s.damage() + "・リーチ +" + s.reach();
            }
            case CARDS -> {
                var s = EvoCardsItem.spec(n);
                yield "攻撃力 " + s.damage() + "・運 +" + s.luck();
            }
            case BOW -> {
                var s = EvoBowItem.spec(n);
                yield "矢のダメージ ×" + s.damage() + "・矢の速さ ×" + s.speed();
            }
            case STAFF, GRIMOIRE, HOLY -> {
                var s = EvoMagic.tier(n);
                yield "魔法の威力 +" + Math.round(s.magic() * 100) + "%・最大マナ +" + s.mana()
                        + (EvoMagic.boost(n) > 0 ? "・" + com.chigusa.jsncraft.combat.Affinity.name(EvoMagic.elem(n)) + "の魔法 +" + Math.round(EvoMagic.boost(n) * 100) + "%" : "");
            }
            case SCYTHE -> {
                var s = EvoScytheItem.spec(n);
                yield "攻撃力 " + s.damage() + "・攻撃速度 " + String.format("%.2f", s.speed()) + "・最大マナ +" + EvoScytheItem.mana(n);
            }
            case TRIDENT -> {
                var s = EvoTridentItem.spec(n);
                yield "攻撃力 " + s.melee() + "・投げ ×" + s.throwMult();
            }
        };
    }

    /** 効果と「進化台で次へ」の行 */
    static void tail(EvoTree.Node n, List<Component> lines, String effect) {
        if (effect != null) lines.add(Component.literal(effect).withStyle(ChatFormatting.GOLD));
        if (n.tier() < 7) lines.add(Component.literal("進化台で次の" + n.w().label + "へ（魔紋と強化はそのまま）").withStyle(ChatFormatting.DARK_GRAY));
    }
}
