package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.weapon.SeaTridentItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 分岐ツリーの三叉槍（槍兵）。剛は近くで強く、迅は投げて強い。投げて当てても属性の効果が出る */
public class EvoTridentItem extends SeaTridentItem implements Affinity.Elemental, EvoItem {
    private final EvoTree.Node node;

    public EvoTridentItem(EvoTree.Node n) {
        super(spec(n));
        this.node = n;
    }

    public static Spec spec(EvoTree.Node n) {
        int t = n.tier();
        float melee = new float[]{0, 0, 0, 9.5F, 10.5F, 11.25F, 12F, 14F}[t];
        double thr = new double[]{0, 0, 0, 1.3, 1.5, 1.6, 1.75, 2.0}[t];
        if (n.gou()) melee += 1;
        else thr += 0.15;
        if (n.kind() == EvoTree.Kind.MU && t >= 5) melee -= 0.5F;
        if (n.kind() == EvoTree.Kind.KIWAMI) {
            melee += 1;
            thr += 0.1;
        }
        int uses = new int[]{0, 0, 0, 600, 2100, 2400, 2600, 3200}[t];
        return new Spec(t, n.id(), n.name(), uses, melee, Math.round(thr * 100) / 100.0, n.rarity(), t >= 4);
    }

    @Override
    public EvoTree.Node node() {
        return node;
    }

    @Override
    public Elem element(ItemStack stack) {
        return node.elem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(EvoItem.head("海神の三叉槍", node));
        lines.add(Component.literal("投げたときのダメージ ×" + spec().throwMult() + "、当たると敵を濡らす").withStyle(ChatFormatting.BLUE));
        lines.add(Component.literal("雨の中で当てると雷が落ちる").withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        String eff = EvoEffects.describe(node);
        EvoItem.tail(node, lines, eff == null ? null : eff + "（投げて当てても）");
    }
}
