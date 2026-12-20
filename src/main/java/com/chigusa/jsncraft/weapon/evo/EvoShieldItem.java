package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.weapon.TowerShieldItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 分岐ツリーの大盾（盾騎士）。堅は守りがとても高く、反は防いだときに相手へダメージを返す。
 * 属性の効果は、盾で防いだときに相手に出る（EvoEffects）。
 */
public class EvoShieldItem extends TowerShieldItem implements EvoItem {
    private final EvoTree.Node node;

    public EvoShieldItem(EvoTree.Node n) {
        super(spec(n));
        this.node = n;
    }

    public static Spec spec(EvoTree.Node n) {
        int t = n.tier();
        double armor = new int[]{0, 1, 2, 3, 4, 4, 5, 6}[t];
        double kb = new double[]{0, 0.1, 0.15, 0.2, 0.3, 0.32, 0.35, 0.4}[t];
        double dr = new double[]{0, 0.02, 0.03, 0.05, 0.07, 0.08, 0.09, 0.12}[t];
        if (n.gou()) {
            armor += 1;
            kb += 0.05;
            dr += 0.02;
        }
        if (n.kind() == EvoTree.Kind.MU && t >= 5) dr -= 0.01;
        if (n.kind() == EvoTree.Kind.KIWAMI) {
            armor += 1;
            dr += 0.01;
        }
        int uses = new int[]{0, 400, 700, 1600, 2200, 2500, 2800, 3600}[t];
        return new Spec(t, n.id(), n.name(), uses, armor, Math.min(kb, 1), dr, n.rarity(), t >= 4);
    }

    /** 反：防いだダメージの何割を返すか（堅は 0、極は少しだけ） */
    public static double reflect(EvoTree.Node n) {
        if (n.kind() == EvoTree.Kind.START) return 0;
        double r = n.gou() ? 0 : 0.1 + 0.03 * n.tier();
        if (n.kind() == EvoTree.Kind.KIWAMI) r += n.gou() ? 0.15 : 0.1;
        return r;
    }

    @Override
    public EvoTree.Node node() {
        return node;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        Spec sp = spec();
        lines.add(EvoItem.head("盾騎士の大盾", node));
        lines.add(Component.literal("持っているだけで 防御力 +" + (int) sp.armor() + "・ノックバック耐性 +" + Math.round(sp.kb() * 100)
                + "%・受けるダメージ -" + Math.round(sp.dr() * 100) + "%").withStyle(ChatFormatting.BLUE));
        double r = reflect(node);
        if (r > 0) lines.add(Component.literal("盾で防ぐと、防いだダメージの " + Math.round(r * 100) + "% を相手に返す").withStyle(ChatFormatting.BLUE));
        lines.add(Component.literal("盾騎士のパッシブ「見通しの大盾」：自分の目からは盾が半透明に見える").withStyle(ChatFormatting.AQUA));
        String eff = EvoEffects.describe(node);
        EvoItem.tail(node, lines, eff == null ? null : "防いだとき→" + eff);
    }
}
